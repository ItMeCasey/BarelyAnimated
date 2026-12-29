package com.itmecasey.barelyanimated.v120.mixin;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.EmotePoses;
import com.itmecasey.barelyanimated.IdleAnim;
import com.itmecasey.barelyanimated.ImpactAnim;
import com.itmecasey.barelyanimated.JointSolver;
import com.itmecasey.barelyanimated.KeyframeClip;
import com.itmecasey.barelyanimated.MovementPoses;
import com.itmecasey.barelyanimated.v120.BaConfig;
import com.itmecasey.barelyanimated.v120.EmoteState;
import com.itmecasey.barelyanimated.v120.client.BaClient;
import com.itmecasey.barelyanimated.v120.client.BaFirstPersonHandModel;
import com.itmecasey.barelyanimated.v120.client.SegmentedLimbs;
import com.itmecasey.barelyanimated.v120.client.SmoothLimbBender;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Procedural breathing, movement, emotes, flinch, death falls, and cut/smooth-bend joints on 1.21.1. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin<T extends LivingEntity> implements BaFirstPersonHandModel {
    @Unique
    private boolean ba$jointsBuilt;
    @Unique
    private BaConfig.LimbStyle ba$activeStyle = BaConfig.LimbStyle.CLASSIC;
    @Unique
    private List<ModelPart.Cube> ba$origRA, ba$origLA, ba$origRL, ba$origLL;
    @Unique
    private List<ModelPart.Cube> ba$origRS, ba$origLS, ba$origRP, ba$origLP;
    @Unique
    private SegmentedLimbs.Split ba$spRA, ba$spLA, ba$spRL, ba$spLL;
    @Unique
    private SegmentedLimbs.Split ba$spRS, ba$spLS, ba$spRP, ba$spLP;
    @Unique
    private ModelPart ba$rf, ba$lf, ba$rs, ba$ls, ba$rsl, ba$lsl, ba$rpl, ba$lpl;
    @Unique
    private SmoothLimbBender.Chain ba$smRA, ba$smLA, ba$smRL, ba$smLL;
    @Unique
    private List<ModelPart.Cube> ba$smOvRA, ba$smOvLA, ba$smOvRL, ba$smOvLL;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ba$animate(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!(entity instanceof Player player)) {
            return;
        }
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        float intensity = BaConfig.intensityFactor();
        boolean oaLoaded = SegmentedLimbs.oaLoaded();
        EmoteState.Active active = BaConfig.emotes.get() ? EmoteState.clientEmote(player.getUUID()) : null;
        boolean hasEmote = active != null;
        float deathTime = player.deathTime;
        float hurtTime = player.hurtTime;
        boolean sprinting = player.isSprinting();
        boolean crouching = player.isCrouching();
        boolean airborne = !player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger();
        boolean swimming = player.isSwimming() || player.isInWater();
        boolean inWaterIdle = swimming && !player.onGround() && limbSwingAmount <= 0.06F;
        boolean flying = player.isFallFlying() || (player.getAbilities().flying && !player.onGround());
        boolean riding = player.isPassenger();
        boolean climbing = player.onClimbable() && !player.onGround();

        float extraRE = 0.0F, extraLE = 0.0F, extraRK = 0.0F, extraLK = 0.0F;

        if (!oaLoaded && BaConfig.playerMovement.get() && intensity > 0.001F && deathTime <= 0.0F) {
            float move = Mth.clamp(limbSwingAmount * 2.5F, 0.0F, 1.0F);
            IdleAnim.Offsets idle = IdleAnim.sample(ageInTicks / 20.0, move, crouching, player.isUsingItem());
            model.body.xRot += idle.chestPitch() * intensity;
            model.head.yRot += idle.headYaw() * intensity;
            model.rightArm.y += idle.armDrop() * intensity;
            model.leftArm.y += idle.armDrop() * intensity;

            MovementPoses.Pose stride = MovementPoses.stridePolish(limbSwing, limbSwingAmount, sprinting, crouching);
            model.body.xRot += stride.bodyX() * intensity;
            model.body.yRot += stride.bodyY() * intensity;
            model.body.zRot += stride.bodyZ() * intensity;
            model.head.xRot += stride.headX() * intensity;
            model.head.yRot += stride.headY() * intensity;
            model.rightArm.zRot += stride.rightArmZ() * intensity;
            model.leftArm.zRot += stride.leftArmZ() * intensity;

            float ls = BaClient.landingSquashFor(player.getUUID(), player.onGround(), (float) player.getDeltaMovement().y);
            if (ls > 0.01F && !hasEmote) {
                MovementPoses.Pose p = MovementPoses.landSquash(ls);
                model.body.xRot += p.bodyX() * intensity;
                model.rightArm.xRot += p.rightArmX() * intensity;
                model.leftArm.xRot += p.leftArmX() * intensity;
                model.rightLeg.xRot += p.rightLegX() * intensity;
                model.leftLeg.xRot += p.leftLegX() * intensity;
                extraRE += p.rightElbowX() * intensity;
                extraLE += p.leftElbowX() * intensity;
                extraRK += p.rightKneeX() * intensity;
                extraLK += p.leftKneeX() * intensity;
            }

            if (riding && !hasEmote) {
                MovementPoses.Pose r = MovementPoses.ridingPose(ageInTicks / 20.0F);
                model.body.xRot += r.bodyX() * intensity;
                model.rightLeg.xRot = Mth.lerp(intensity, model.rightLeg.xRot, r.rightLegX());
                model.leftLeg.xRot = Mth.lerp(intensity, model.leftLeg.xRot, r.leftLegX());
                extraRK += r.rightKneeX() * intensity;
                extraLK += r.leftKneeX() * intensity;
            } else if (inWaterIdle && !hasEmote) {
                MovementPoses.Pose tw = MovementPoses.treadWater(ageInTicks / 20.0F);
                float w = 0.85F * intensity;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, tw.rightArmX());
                model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, tw.rightArmZ());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, tw.leftArmX());
                model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, tw.leftArmZ());
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, tw.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, tw.leftLegX());
                extraRE += tw.rightElbowX() * w;
                extraLE += tw.leftElbowX() * w;
                extraRK += tw.rightKneeX() * w;
                extraLK += tw.leftKneeX() * w;
            } else if (flying && !hasEmote) {
                MovementPoses.Pose f = MovementPoses.fly(ageInTicks / 20.0F, Math.max(0.4F, limbSwingAmount * 1.2F));
                float w = 0.90F * intensity;
                model.head.xRot += f.headX() * w;
                model.body.zRot += f.bodyZ() * w;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, f.rightArmX());
                model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, f.rightArmZ());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, f.leftArmX());
                model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, f.leftArmZ());
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, f.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, f.leftLegX());
                extraRE += f.rightElbowX() * w;
                extraLE += f.leftElbowX() * w;
                extraRK += f.rightKneeX() * w;
                extraLK += f.leftKneeX() * w;
            } else if (swimming && !hasEmote && limbSwingAmount > 0.05F) {
                MovementPoses.Pose sw = MovementPoses.swim(ageInTicks * 0.28F, Math.min(1.0F, limbSwingAmount * 1.8F));
                float w = 0.90F * intensity;
                model.body.yRot += sw.bodyY() * w;
                model.body.zRot += sw.bodyZ() * w;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, sw.rightArmX());
                model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, sw.rightArmZ());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, sw.leftArmX());
                model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, sw.leftArmZ());
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, sw.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, sw.leftLegX());
                extraRE += sw.rightElbowX() * w;
                extraLE += sw.leftElbowX() * w;
                extraRK += sw.rightKneeX() * w;
                extraLK += sw.leftKneeX() * w;
            }

            if (climbing && !player.isUsingItem() && !hasEmote) {
                float cSpeed = Math.min(1.0F, (float) Math.abs(player.getDeltaMovement().y) * 8.0F);
                MovementPoses.Pose c = MovementPoses.climb((float) (player.getY() * 4.5), cSpeed);
                float w = Mth.clamp(cSpeed, 0.0F, 1.0F) * intensity;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, c.rightArmX());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, c.leftArmX());
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, c.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, c.leftLegX());
                extraRE += c.rightElbowX() * intensity;
                extraLE += c.leftElbowX() * intensity;
                extraRK += c.rightKneeX() * intensity;
                extraLK += c.leftKneeX() * intensity;
            } else if (!hasEmote) {
                ItemStack main = player.getItemInHand(InteractionHand.MAIN_HAND);
                ItemStack off = player.getItemInHand(InteractionHand.OFF_HAND);
                if (BaClient.isLight(main)) {
                    MovementPoses.Pose l = MovementPoses.holdLight(true);
                    model.rightArm.xRot = Mth.lerp(0.85F * intensity, model.rightArm.xRot, l.rightArmX());
                    model.rightArm.yRot += l.rightArmY() * intensity;
                    model.rightArm.zRot += l.rightArmZ() * intensity;
                    extraRE += l.rightElbowX() * intensity;
                }
                if (BaClient.isLight(off)) {
                    MovementPoses.Pose l = MovementPoses.holdLight(false);
                    model.leftArm.xRot = Mth.lerp(0.85F * intensity, model.leftArm.xRot, l.leftArmX());
                    model.leftArm.yRot += l.leftArmY() * intensity;
                    model.leftArm.zRot += l.leftArmZ() * intensity;
                    extraLE += l.leftElbowX() * intensity;
                }
                if (player.isUsingItem()) {
                    UseAnim anim = player.getUseItem().getUseAnimation();
                    if (anim == UseAnim.EAT || anim == UseAnim.DRINK) {
                        boolean rightHand = (player.getUsedItemHand() == InteractionHand.MAIN_HAND) == (player.getMainArm() == HumanoidArm.RIGHT);
                        MovementPoses.Pose c = MovementPoses.consume(player.getTicksUsingItem(), anim == UseAnim.DRINK);
                        if (!rightHand) c = c.mirror();
                        float w = 0.85F * intensity;
                        if (rightHand) {
                            model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, c.rightArmX());
                            extraRE += c.rightElbowX() * intensity;
                        } else {
                            model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, c.leftArmX());
                            extraLE += c.leftElbowX() * intensity;
                        }
                        model.head.xRot += c.headX() * intensity;
                    }
                }
            }
        }

        if (hasEmote && deathTime <= 0.0F) {
            EmotePoses.Pose ep;
            if (active.builtin() != null) {
                ep = EmotePoses.sample(active.builtin(), active.elapsedSeconds());
            } else {
                KeyframeClip clip = CustomEmoteRegistry.get(active.id()).orElse(null);
                ep = clip != null ? clip.sample(active.elapsedSeconds()) : EmotePoses.Pose.ZERO;
            }
            float dy = ep.bodyYOffset();
            model.head.y += dy;
            model.body.y += dy;
            model.rightArm.y += dy;
            model.leftArm.y += dy;
            model.rightLeg.y += dy;
            model.leftLeg.y += dy;
            model.head.xRot += ep.headX();
            model.head.yRot += ep.headY();
            model.head.zRot += ep.headZ();
            model.body.xRot += ep.bodyX();
            model.body.yRot += ep.bodyY();
            model.body.zRot += ep.bodyZ();
            if (ep.rightArmX() != 0.0F || ep.rightArmY() != 0.0F || ep.rightArmZ() != 0.0F) {
                model.rightArm.xRot = ep.rightArmX();
                model.rightArm.yRot = ep.rightArmY();
                model.rightArm.zRot = ep.rightArmZ();
            }
            if (ep.leftArmX() != 0.0F || ep.leftArmY() != 0.0F || ep.leftArmZ() != 0.0F) {
                model.leftArm.xRot = ep.leftArmX();
                model.leftArm.yRot = ep.leftArmY();
                model.leftArm.zRot = ep.leftArmZ();
            }
            if (ep.rightLegX() != 0.0F || ep.rightLegZ() != 0.0F) {
                model.rightLeg.xRot = ep.rightLegX();
                model.rightLeg.zRot = ep.rightLegZ();
            }
            if (ep.leftLegX() != 0.0F || ep.leftLegZ() != 0.0F) {
                model.leftLeg.xRot = ep.leftLegX();
                model.leftLeg.zRot = ep.leftLegZ();
            }
            extraRE += ep.rightElbowX();
            extraLE += ep.leftElbowX();
            extraRK += ep.rightKneeX();
            extraLK += ep.leftKneeX();
        }

        if (BaConfig.flinchAndDeath.get() && intensity > 0.001F) {
            int seed = player.getUUID().hashCode();
            if (deathTime > 0.0F) {
                DeathAnim.Pose dp = DeathAnim.sample(seed, DeathAnim.progress(deathTime));
                model.head.xRot = dp.headX();
                model.head.yRot = dp.headY();
                model.leftArm.xRot = dp.leftArmX();
                model.leftArm.zRot = dp.leftArmZ();
                model.rightArm.xRot = dp.rightArmX();
                model.rightArm.zRot = dp.rightArmZ();
                model.leftLeg.xRot = dp.leftLegX();
                model.leftLeg.zRot = dp.leftLegZ();
                model.rightLeg.xRot = dp.rightLegX();
                model.rightLeg.zRot = dp.rightLegZ();
            } else if (hurtTime > 0.0F && !oaLoaded) {
                ImpactAnim.Pose ip = ImpactAnim.sample(seed, (int) Math.floor(ageInTicks / 10.0F), hurtTime);
                model.body.xRot += ip.torsoX() * intensity;
                model.body.yRot += ip.torsoY() * intensity;
                model.head.xRot += ip.headX() * intensity;
                model.head.yRot += ip.headY() * intensity;
                model.leftArm.xRot += ip.leftArmX() * intensity;
                model.leftArm.zRot += ip.leftArmZ() * intensity;
                model.rightArm.xRot += ip.rightArmX() * intensity;
                model.rightArm.zRot += ip.rightArmZ() * intensity;
            }
        }

        ba$updateJoints(model, player, hasEmote, limbSwing, limbSwingAmount, crouching, sprinting, swimming, airborne, intensity, extraRE, extraLE, extraRK, extraLK);
    }

    @Unique
    private void ba$updateJoints(PlayerModel<?> model, Player player, boolean hasEmote, float limbSwing, float limbSwingAmount,
                                 boolean crouching, boolean sprinting, boolean swimming, boolean airborne,
                                 float intensity, float extraRE, float extraLE, float extraRK, float extraLK) {
        BaConfig.LimbStyle style = SegmentedLimbs.effectiveStyle();
        if (style == BaConfig.LimbStyle.CLASSIC && !ba$jointsBuilt) return;
        if (!ba$jointsBuilt) ba$initJoints(model);
        if (style != ba$activeStyle) ba$applyStyle(model, style);
        if (style == BaConfig.LimbStyle.CLASSIC) return;

        boolean show = !player.isSpectator();
        JointSolver.Angles a = (hasEmote ? JointSolver.Angles.ZERO : JointSolver.sampleLocomotion(limbSwing, limbSwingAmount, crouching, sprinting, swimming, airborne)).scale(intensity);
        float rEX = Mth.clamp(a.rightElbowX() + extraRE, -2.0F, 0.35F);
        float lEX = Mth.clamp(a.leftElbowX() + extraLE, -2.0F, 0.35F);
        float rKX = Mth.clamp(a.rightKneeX() + extraRK, 0.0F, 2.0F);
        float lKX = Mth.clamp(a.leftKneeX() + extraLK, 0.0F, 2.0F);

        if (style == BaConfig.LimbStyle.SMOOTH_BEND) {
            ba$smRA.setVisible(show, model.rightSleeve.visible);
            ba$smLA.setVisible(show, model.leftSleeve.visible);
            ba$smRL.setVisible(show, model.rightPants.visible);
            ba$smLL.setVisible(show, model.leftPants.visible);
            ba$smRA.setBend(rEX, a.rightElbowY(), a.rightElbowZ());
            ba$smLA.setBend(lEX, a.leftElbowY(), a.leftElbowZ());
            ba$smRL.setBend(rKX, 0.0F, 0.0F);
            ba$smLL.setBend(lKX, 0.0F, 0.0F);
        } else {
            ba$rf.visible = show;
            ba$lf.visible = show;
            ba$rs.visible = show;
            ba$ls.visible = show;
            ba$rsl.visible = model.rightSleeve.visible;
            ba$lsl.visible = model.leftSleeve.visible;
            ba$rpl.visible = model.rightPants.visible;
            ba$lpl.visible = model.leftPants.visible;
            ba$rf.setRotation(rEX, a.rightElbowY(), a.rightElbowZ());
            ba$lf.setRotation(lEX, a.leftElbowY(), a.leftElbowZ());
            ba$rs.setRotation(rKX, 0.0F, 0.0F);
            ba$ls.setRotation(lKX, 0.0F, 0.0F);
        }
    }

    @Unique
    private void ba$initJoints(PlayerModel<?> model) {
        ba$origRA = ((ModelPartAccessor) (Object) model.rightArm).ba$cubes();
        ba$origLA = ((ModelPartAccessor) (Object) model.leftArm).ba$cubes();
        ba$origRL = ((ModelPartAccessor) (Object) model.rightLeg).ba$cubes();
        ba$origLL = ((ModelPartAccessor) (Object) model.leftLeg).ba$cubes();
        ba$origRS = ((ModelPartAccessor) (Object) model.rightSleeve).ba$cubes();
        ba$origLS = ((ModelPartAccessor) (Object) model.leftSleeve).ba$cubes();
        ba$origRP = ((ModelPartAccessor) (Object) model.rightPants).ba$cubes();
        ba$origLP = ((ModelPartAccessor) (Object) model.leftPants).ba$cubes();

        ba$spRA = SegmentedLimbs.splitCubes(ba$origRA, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$spLA = SegmentedLimbs.splitCubes(ba$origLA, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$spRL = SegmentedLimbs.splitCubes(ba$origRL, SegmentedLimbs.KNEE_PIVOT_Y);
        ba$spLL = SegmentedLimbs.splitCubes(ba$origLL, SegmentedLimbs.KNEE_PIVOT_Y);
        ba$spRS = SegmentedLimbs.splitCubes(ba$origRS, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$spLS = SegmentedLimbs.splitCubes(ba$origLS, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$spRP = SegmentedLimbs.splitCubes(ba$origRP, SegmentedLimbs.KNEE_PIVOT_Y);
        ba$spLP = SegmentedLimbs.splitCubes(ba$origLP, SegmentedLimbs.KNEE_PIVOT_Y);

        ba$rsl = SegmentedLimbs.createJoint(ba$spRS.lower(), Map.of(), 0.0F);
        ba$lsl = SegmentedLimbs.createJoint(ba$spLS.lower(), Map.of(), 0.0F);
        ba$rpl = SegmentedLimbs.createJoint(ba$spRP.lower(), Map.of(), 0.0F);
        ba$lpl = SegmentedLimbs.createJoint(ba$spLP.lower(), Map.of(), 0.0F);
        ba$rf = SegmentedLimbs.createJoint(ba$spRA.lower(), Map.of(SegmentedLimbs.RIGHT_SLEEVE_LOWER, ba$rsl), SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$lf = SegmentedLimbs.createJoint(ba$spLA.lower(), Map.of(SegmentedLimbs.LEFT_SLEEVE_LOWER, ba$lsl), SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$rs = SegmentedLimbs.createJoint(ba$spRL.lower(), Map.of(SegmentedLimbs.RIGHT_PANTS_LOWER, ba$rpl), SegmentedLimbs.KNEE_PIVOT_Y);
        ba$ls = SegmentedLimbs.createJoint(ba$spLL.lower(), Map.of(SegmentedLimbs.LEFT_PANTS_LOWER, ba$lpl), SegmentedLimbs.KNEE_PIVOT_Y);

        ba$smRA = SmoothLimbBender.build(ba$origRA, ba$origRS, SegmentedLimbs.ELBOW_PIVOT_Y, 2.0F, "ba_sm_ra");
        ba$smLA = SmoothLimbBender.build(ba$origLA, ba$origLS, SegmentedLimbs.ELBOW_PIVOT_Y, 2.0F, "ba_sm_la");
        ba$smRL = SmoothLimbBender.build(ba$origRL, ba$origRP, SegmentedLimbs.KNEE_PIVOT_Y, 2.2F, "ba_sm_rl");
        ba$smLL = SmoothLimbBender.build(ba$origLL, ba$origLP, SegmentedLimbs.KNEE_PIVOT_Y, 2.2F, "ba_sm_ll");
        ba$smOvRA = SmoothLimbBender.overlayUpper(ba$origRS, SegmentedLimbs.ELBOW_PIVOT_Y, 2.0F);
        ba$smOvLA = SmoothLimbBender.overlayUpper(ba$origLS, SegmentedLimbs.ELBOW_PIVOT_Y, 2.0F);
        ba$smOvRL = SmoothLimbBender.overlayUpper(ba$origRP, SegmentedLimbs.KNEE_PIVOT_Y, 2.2F);
        ba$smOvLL = SmoothLimbBender.overlayUpper(ba$origLP, SegmentedLimbs.KNEE_PIVOT_Y, 2.2F);

        ba$attach(model.rightArm, SegmentedLimbs.RIGHT_FOREARM, ba$rf);
        ba$attach(model.leftArm, SegmentedLimbs.LEFT_FOREARM, ba$lf);
        ba$attach(model.rightLeg, SegmentedLimbs.RIGHT_SHIN, ba$rs);
        ba$attach(model.leftLeg, SegmentedLimbs.LEFT_SHIN, ba$ls);
        ba$attach(model.rightArm, "ba_sm_ra_root", ba$smRA.joints().get(0));
        ba$attach(model.leftArm, "ba_sm_la_root", ba$smLA.joints().get(0));
        ba$attach(model.rightLeg, "ba_sm_rl_root", ba$smRL.joints().get(0));
        ba$attach(model.leftLeg, "ba_sm_ll_root", ba$smLL.joints().get(0));
        ba$jointsBuilt = true;
    }

    @Unique
    private void ba$applyStyle(PlayerModel<?> model, BaConfig.LimbStyle style) {
        boolean seg = style == BaConfig.LimbStyle.SEGMENTED;
        boolean sm = style == BaConfig.LimbStyle.SMOOTH_BEND;
        ((ModelPartAccessor) (Object) model.rightArm).ba$setCubes(sm ? ba$smRA.upper() : (seg ? ba$spRA.upper() : ba$origRA));
        ((ModelPartAccessor) (Object) model.leftArm).ba$setCubes(sm ? ba$smLA.upper() : (seg ? ba$spLA.upper() : ba$origLA));
        ((ModelPartAccessor) (Object) model.rightLeg).ba$setCubes(sm ? ba$smRL.upper() : (seg ? ba$spRL.upper() : ba$origRL));
        ((ModelPartAccessor) (Object) model.leftLeg).ba$setCubes(sm ? ba$smLL.upper() : (seg ? ba$spLL.upper() : ba$origLL));
        ((ModelPartAccessor) (Object) model.rightSleeve).ba$setCubes(sm ? ba$smOvRA : (seg ? ba$spRS.upper() : ba$origRS));
        ((ModelPartAccessor) (Object) model.leftSleeve).ba$setCubes(sm ? ba$smOvLA : (seg ? ba$spLS.upper() : ba$origLS));
        ((ModelPartAccessor) (Object) model.rightPants).ba$setCubes(sm ? ba$smOvRL : (seg ? ba$spRP.upper() : ba$origRP));
        ((ModelPartAccessor) (Object) model.leftPants).ba$setCubes(sm ? ba$smOvLL : (seg ? ba$spLP.upper() : ba$origLP));
        ba$rf.visible = seg; ba$lf.visible = seg; ba$rs.visible = seg; ba$ls.visible = seg;
        ba$rsl.visible = seg; ba$lsl.visible = seg; ba$rpl.visible = seg; ba$lpl.visible = seg;
        if (!seg) {
            ba$rf.setRotation(0, 0, 0); ba$lf.setRotation(0, 0, 0);
            ba$rs.setRotation(0, 0, 0); ba$ls.setRotation(0, 0, 0);
        }
        ba$smRA.setVisible(sm, sm); ba$smLA.setVisible(sm, sm);
        ba$smRL.setVisible(sm, sm); ba$smLL.setVisible(sm, sm);
        if (!sm) {
            ba$smRA.reset(); ba$smLA.reset(); ba$smRL.reset(); ba$smLL.reset();
        }
        ba$activeStyle = style;
    }

    @Override
    public void ba$resetHandForFirstPerson(ModelPart arm, boolean hasSleeve) {
        if (!ba$jointsBuilt || ba$activeStyle == BaConfig.LimbStyle.CLASSIC) return;
        PlayerModel<?> model = (PlayerModel<?>) (Object) this;
        boolean seg = ba$activeStyle == BaConfig.LimbStyle.SEGMENTED;
        if (arm == model.rightArm) {
            if (seg) { ba$rf.visible = true; ba$rf.setRotation(0, 0, 0); ba$rsl.visible = hasSleeve; }
            else { ba$smRA.setVisible(true, hasSleeve); ba$smRA.reset(); }
        } else if (arm == model.leftArm) {
            if (seg) { ba$lf.visible = true; ba$lf.setRotation(0, 0, 0); ba$lsl.visible = hasSleeve; }
            else { ba$smLA.setVisible(true, hasSleeve); ba$smLA.reset(); }
        }
    }

    @Unique
    private static void ba$attach(ModelPart parent, String name, ModelPart child) {
        ModelPartAccessor acc = (ModelPartAccessor) (Object) parent;
        Map<String, ModelPart> next = new HashMap<>(acc.ba$children());
        next.put(name, child);
        acc.ba$setChildren(next);
    }
}
