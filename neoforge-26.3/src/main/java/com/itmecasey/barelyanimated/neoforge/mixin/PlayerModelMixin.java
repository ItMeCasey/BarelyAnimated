package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.EmotePoses;
import com.itmecasey.barelyanimated.IdleAnim;
import com.itmecasey.barelyanimated.ImpactAnim;
import com.itmecasey.barelyanimated.JointSolver;
import com.itmecasey.barelyanimated.KeyframeClip;
import com.itmecasey.barelyanimated.MovementPoses;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import com.itmecasey.barelyanimated.neoforge.client.SegmentedLimbs;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Applies procedural breathing, movement polish, emotes, hit flinch, death falls, and elbow/knee joints. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Unique
    private boolean ba$jointsBuilt;
    @Unique
    private boolean ba$jointsActive;
    @Unique
    private List<ModelPart.Cube> ba$origRightArm, ba$origLeftArm, ba$origRightLeg, ba$origLeftLeg;
    @Unique
    private List<ModelPart.Cube> ba$origRightSleeve, ba$origLeftSleeve, ba$origRightPants, ba$origLeftPants;
    @Unique
    private SegmentedLimbs.Split ba$splitRightArm, ba$splitLeftArm, ba$splitRightLeg, ba$splitLeftLeg;
    @Unique
    private SegmentedLimbs.Split ba$splitRightSleeve, ba$splitLeftSleeve, ba$splitRightPants, ba$splitLeftPants;
    @Unique
    private ModelPart ba$rightForearm, ba$leftForearm, ba$rightShin, ba$leftShin;
    @Unique
    private ModelPart ba$rightSleeveLower, ba$leftSleeveLower, ba$rightPantsLower, ba$leftPantsLower;

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
    private void ba$animate(AvatarRenderState state, CallbackInfo info) {
        PlayerModel model = (PlayerModel) (Object) this;
        BaRenderData.PlayerAnimState ps = state.getRenderDataOrDefault(BaRenderData.PLAYER_STATE, BaRenderData.PlayerAnimState.EMPTY);
        float intensity = BaConfig.intensityFactor();
        boolean oaLoaded = SegmentedLimbs.oaLoaded();

        float extraRElbow = 0.0F;
        float extraLElbow = 0.0F;
        float extraRKnee = 0.0F;
        float extraLKnee = 0.0F;

        if (!oaLoaded && BaConfig.playerMovement.get() && intensity > 0.001F && ps.deathTime() <= 0.0F) {
            float move = Mth.clamp(state.walkAnimationSpeed * 2.5F, 0.0F, 1.0F);
            IdleAnim.Offsets idle = IdleAnim.sample(state.ageInTicks / 20.0, move, state.isCrouching, ps.consuming());
            model.body.xRot += idle.chestPitch() * intensity;
            model.head.yRot += idle.headYaw() * intensity;
            model.rightArm.y += idle.armDrop() * intensity;
            model.leftArm.y += idle.armDrop() * intensity;

            MovementPoses.Pose stride = MovementPoses.stridePolish(state.walkAnimationPos, state.walkAnimationSpeed, ps.sprinting(), state.isCrouching);
            model.body.xRot += stride.bodyX() * intensity;
            model.body.yRot += stride.bodyY() * intensity;
            model.body.zRot += stride.bodyZ() * intensity;
            model.head.xRot += stride.headX() * intensity;
            model.head.yRot += stride.headY() * intensity;
            model.rightArm.zRot += stride.rightArmZ() * intensity;
            model.leftArm.zRot += stride.leftArmZ() * intensity;

            MovementPoses.Pose strafe = MovementPoses.strafePolish(ps.forwardInput(), ps.strafeInput(), state.walkAnimationSpeed);
            model.body.xRot += strafe.bodyX() * intensity;
            model.body.yRot += strafe.bodyY() * intensity;
            model.body.zRot += strafe.bodyZ() * intensity;
            model.rightLeg.zRot += strafe.rightLegZ() * intensity;
            model.leftLeg.zRot += strafe.leftLegZ() * intensity;

            if (ps.landingSquash() > 0.01F && !ps.hasEmote()) {
                MovementPoses.Pose ls = MovementPoses.landSquash(ps.landingSquash());
                float w = intensity;
                model.body.xRot += ls.bodyX() * w;
                model.rightArm.xRot += ls.rightArmX() * w;
                model.leftArm.xRot += ls.leftArmX() * w;
                model.rightLeg.xRot += ls.rightLegX() * w;
                model.leftLeg.xRot += ls.leftLegX() * w;
                extraRElbow += ls.rightElbowX() * w;
                extraLElbow += ls.leftElbowX() * w;
                extraRKnee += ls.rightKneeX() * w;
                extraLKnee += ls.leftKneeX() * w;
            }

            if (ps.lowHpRatio() > 0.05F && !ps.hasEmote() && !ps.swimming() && !ps.flying()) {
                MovementPoses.Pose limp = MovementPoses.lowHpLimp(state.walkAnimationPos, state.walkAnimationSpeed, ps.lowHpRatio());
                float w = intensity;
                model.body.xRot += limp.bodyX() * w;
                model.body.yRot += limp.bodyY() * w;
                model.body.zRot += limp.bodyZ() * w;
                model.head.xRot += limp.headX() * w;
                extraRElbow += limp.rightElbowX() * w;
                extraLElbow += limp.leftElbowX() * w;
                extraRKnee += limp.rightKneeX() * w;
                extraLKnee += limp.leftKneeX() * w;
            }

            if (ps.riding() && !ps.hasEmote()) {
                MovementPoses.Pose r = MovementPoses.ridingPose(state.ageInTicks / 20.0F);
                float w = intensity;
                model.body.xRot += r.bodyX() * w;
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, r.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, r.leftLegX());
                extraRKnee += r.rightKneeX() * w;
                extraLKnee += r.leftKneeX() * w;
            } else if (ps.inWaterIdle() && !ps.hasEmote()) {
                MovementPoses.Pose tw = MovementPoses.treadWater(state.ageInTicks / 20.0F);
                float w = 0.85F * intensity;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, tw.rightArmX());
                model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, tw.rightArmZ());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, tw.leftArmX());
                model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, tw.leftArmZ());
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, tw.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, tw.leftLegX());
                extraRElbow += tw.rightElbowX() * w;
                extraLElbow += tw.leftElbowX() * w;
                extraRKnee += tw.rightKneeX() * w;
                extraLKnee += tw.leftKneeX() * w;
            } else if (ps.flying() && !ps.hasEmote()) {
                MovementPoses.Pose f = MovementPoses.fly(state.ageInTicks / 20.0F, Math.max(0.4F, state.walkAnimationSpeed * 1.2F));
                float w = 0.90F * intensity;
                model.head.xRot += f.headX() * w;
                model.body.zRot += f.bodyZ() * w;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, f.rightArmX());
                model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, f.rightArmZ());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, f.leftArmX());
                model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, f.leftArmZ());
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, f.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, f.leftLegX());
                extraRElbow += f.rightElbowX() * w;
                extraLElbow += f.leftElbowX() * w;
                extraRKnee += f.rightKneeX() * w;
                extraLKnee += f.leftKneeX() * w;
            } else if (ps.swimming() && !ps.hasEmote() && state.walkAnimationSpeed > 0.05F) {
                MovementPoses.Pose sw = MovementPoses.swim(state.ageInTicks * 0.28F, Math.min(1.0F, state.walkAnimationSpeed * 1.8F));
                float w = 0.90F * intensity;
                model.body.yRot += sw.bodyY() * w;
                model.body.zRot += sw.bodyZ() * w;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, sw.rightArmX());
                model.rightArm.zRot = Mth.lerp(w, model.rightArm.zRot, sw.rightArmZ());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, sw.leftArmX());
                model.leftArm.zRot = Mth.lerp(w, model.leftArm.zRot, sw.leftArmZ());
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, sw.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, sw.leftLegX());
                extraRElbow += sw.rightElbowX() * w;
                extraLElbow += sw.leftElbowX() * w;
                extraRKnee += sw.rightKneeX() * w;
                extraLKnee += sw.leftKneeX() * w;
            }
            if (!ps.hasEmote() && ps.bowDraw() > 0.01F) {
                boolean rightBow = (state.useItemHand == net.minecraft.world.InteractionHand.MAIN_HAND)
                        == (state.mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT);
                MovementPoses.Pose bd = MovementPoses.bowDraw(ps.bowDraw(), rightBow);
                float w = intensity;
                model.body.yRot += bd.bodyY() * w;
                model.head.yRot += bd.headY() * w;
                extraRElbow += bd.rightElbowX() * w;
                extraLElbow += bd.leftElbowX() * w;
            }
            if (!ps.hasEmote() && ps.attackSwing() > 0.01F) {
                MovementPoses.Pose sw = MovementPoses.swingFollowThrough(ps.attackSwing(), state.attackArm == net.minecraft.world.entity.HumanoidArm.RIGHT);
                float w = intensity;
                model.body.xRot += sw.bodyX() * w;
                model.body.yRot += sw.bodyY() * w;
                model.body.zRot += sw.bodyZ() * w;
                extraRElbow += sw.rightElbowX() * w;
                extraLElbow += sw.leftElbowX() * w;
            }

            if (ps.climbing() && !ps.consuming() && !ps.hasEmote()) {
                MovementPoses.Pose c = MovementPoses.climb(ps.climbPhase(), ps.climbSpeed());
                float w = Mth.clamp(ps.climbSpeed(), 0.0F, 1.0F) * intensity;
                model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, c.rightArmX());
                model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, c.leftArmX());
                model.rightArm.zRot += c.rightArmZ() * intensity;
                model.leftArm.zRot += c.leftArmZ() * intensity;
                model.rightLeg.xRot = Mth.lerp(w, model.rightLeg.xRot, c.rightLegX());
                model.leftLeg.xRot = Mth.lerp(w, model.leftLeg.xRot, c.leftLegX());
                extraRElbow += c.rightElbowX() * intensity;
                extraLElbow += c.leftElbowX() * intensity;
                extraRKnee += c.rightKneeX() * intensity;
                extraLKnee += c.leftKneeX() * intensity;
            } else if (!ps.hasEmote()) {
                if (ps.lightRight() && !(ps.consuming() && ps.consumeRightHand())) {
                    MovementPoses.Pose light = MovementPoses.holdLight(true);
                    model.rightArm.xRot = Mth.lerp(0.85F * intensity, model.rightArm.xRot, light.rightArmX());
                    model.rightArm.yRot += light.rightArmY() * intensity;
                    model.rightArm.zRot += light.rightArmZ() * intensity;
                    extraRElbow += light.rightElbowX() * intensity;
                }
                if (ps.lightLeft() && !(ps.consuming() && !ps.consumeRightHand())) {
                    MovementPoses.Pose light = MovementPoses.holdLight(false);
                    model.leftArm.xRot = Mth.lerp(0.85F * intensity, model.leftArm.xRot, light.leftArmX());
                    model.leftArm.yRot += light.leftArmY() * intensity;
                    model.leftArm.zRot += light.leftArmZ() * intensity;
                    extraLElbow += light.leftElbowX() * intensity;
                }
                if (ps.consuming()) {
                    MovementPoses.Pose c = MovementPoses.consume(ps.consumeTicks(), ps.consumeDrink());
                    if (!ps.consumeRightHand()) {
                        c = c.mirror();
                    }
                    float w = 0.85F * intensity;
                    if (ps.consumeRightHand()) {
                        model.rightArm.xRot = Mth.lerp(w, model.rightArm.xRot, c.rightArmX());
                        model.rightArm.yRot += c.rightArmY() * intensity;
                        model.rightArm.zRot += c.rightArmZ() * intensity;
                        extraRElbow += c.rightElbowX() * intensity;
                    } else {
                        model.leftArm.xRot = Mth.lerp(w, model.leftArm.xRot, c.leftArmX());
                        model.leftArm.yRot += c.leftArmY() * intensity;
                        model.leftArm.zRot += c.leftArmZ() * intensity;
                        extraLElbow += c.leftElbowX() * intensity;
                    }
                    model.head.xRot += c.headX() * intensity;
                }
            }
        }

        // Emotes apply cleanly on top of movement (built-in or custom JSON / Mixamo clip)
        if (BaConfig.emotes.get() && ps.hasEmote() && ps.deathTime() <= 0.0F) {
            EmotePoses.Pose ep;
            if (ps.emote() != null) {
                ep = EmotePoses.sample(ps.emote(), ps.emoteElapsed());
            } else {
                KeyframeClip clip = CustomEmoteRegistry.get(ps.customEmoteId()).orElse(null);
                ep = clip != null ? clip.sample(ps.emoteElapsed()) : EmotePoses.Pose.ZERO;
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
            extraRElbow += ep.rightElbowX();
            extraLElbow += ep.leftElbowX();
            extraRKnee += ep.rightKneeX();
            extraLKnee += ep.leftKneeX();
        }

        // Hit flinch & death poses
        if (BaConfig.flinchAndDeath.get() && intensity > 0.001F) {
            if (ps.deathTime() > 0.0F) {
                DeathAnim.Pose dp = DeathAnim.sample(ps.seed(), DeathAnim.progress(ps.deathTime()));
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
            } else if (ps.hurtTime() > 0.0F && !oaLoaded) {
                int cycle = (int) Math.floor(state.ageInTicks / 10.0F);
                ImpactAnim.Pose ip = ImpactAnim.sample(ps.seed(), cycle, ps.hurtTime());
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

        ba$updateSegmentedLimbs(model, state, ps, intensity, extraRElbow, extraLElbow, extraRKnee, extraLKnee);
    }

    @Unique
    private void ba$updateSegmentedLimbs(
            PlayerModel model,
            AvatarRenderState state,
            BaRenderData.PlayerAnimState ps,
            float intensity,
            float extraRElbow,
            float extraLElbow,
            float extraRKnee,
            float extraLKnee
    ) {
        boolean want = SegmentedLimbs.enabled();
        if (!want && !ba$jointsBuilt) {
            return;
        }
        if (!ba$jointsBuilt) {
            ba$initJoints(model);
        }
        if (want != ba$jointsActive) {
            ba$setSegmented(model, want);
        }
        if (!want) {
            ba$rightForearm.visible = false;
            ba$leftForearm.visible = false;
            ba$rightShin.visible = false;
            ba$leftShin.visible = false;
            return;
        }

        boolean showBody = !state.isSpectator;
        ba$rightForearm.visible = showBody;
        ba$leftForearm.visible = showBody;
        ba$rightShin.visible = showBody;
        ba$leftShin.visible = showBody;
        ba$rightSleeveLower.visible = state.showRightSleeve;
        ba$leftSleeveLower.visible = state.showLeftSleeve;
        ba$rightPantsLower.visible = state.showRightPants;
        ba$leftPantsLower.visible = state.showLeftPants;

        JointSolver.Angles a = (ps.hasEmote() ? JointSolver.Angles.ZERO : JointSolver.sampleLocomotion(
                state.walkAnimationPos,
                state.walkAnimationSpeed,
                state.isCrouching,
                ps.sprinting(),
                ps.swimming(),
                ps.airborne()
        )).scale(intensity);

        ba$rightForearm.setRotation(
                Mth.clamp(a.rightElbowX() + extraRElbow, -2.0F, 0.35F),
                a.rightElbowY(),
                a.rightElbowZ()
        );
        ba$leftForearm.setRotation(
                Mth.clamp(a.leftElbowX() + extraLElbow, -2.0F, 0.35F),
                a.leftElbowY(),
                a.leftElbowZ()
        );
        ba$rightShin.setRotation(Mth.clamp(a.rightKneeX() + extraRKnee, 0.0F, 2.0F), 0.0F, 0.0F);
        ba$leftShin.setRotation(Mth.clamp(a.leftKneeX() + extraLKnee, 0.0F, 2.0F), 0.0F, 0.0F);
    }

    @Unique
    private void ba$initJoints(PlayerModel model) {
        ba$origRightArm = ((ModelPartAccessor) (Object) model.rightArm).ba$cubes();
        ba$origLeftArm = ((ModelPartAccessor) (Object) model.leftArm).ba$cubes();
        ba$origRightLeg = ((ModelPartAccessor) (Object) model.rightLeg).ba$cubes();
        ba$origLeftLeg = ((ModelPartAccessor) (Object) model.leftLeg).ba$cubes();
        ba$origRightSleeve = ((ModelPartAccessor) (Object) model.rightSleeve).ba$cubes();
        ba$origLeftSleeve = ((ModelPartAccessor) (Object) model.leftSleeve).ba$cubes();
        ba$origRightPants = ((ModelPartAccessor) (Object) model.rightPants).ba$cubes();
        ba$origLeftPants = ((ModelPartAccessor) (Object) model.leftPants).ba$cubes();

        ba$splitRightArm = SegmentedLimbs.splitCubes(ba$origRightArm, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$splitLeftArm = SegmentedLimbs.splitCubes(ba$origLeftArm, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$splitRightLeg = SegmentedLimbs.splitCubes(ba$origRightLeg, SegmentedLimbs.KNEE_PIVOT_Y);
        ba$splitLeftLeg = SegmentedLimbs.splitCubes(ba$origLeftLeg, SegmentedLimbs.KNEE_PIVOT_Y);

        ba$splitRightSleeve = SegmentedLimbs.splitCubes(ba$origRightSleeve, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$splitLeftSleeve = SegmentedLimbs.splitCubes(ba$origLeftSleeve, SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$splitRightPants = SegmentedLimbs.splitCubes(ba$origRightPants, SegmentedLimbs.KNEE_PIVOT_Y);
        ba$splitLeftPants = SegmentedLimbs.splitCubes(ba$origLeftPants, SegmentedLimbs.KNEE_PIVOT_Y);

        ba$rightSleeveLower = SegmentedLimbs.createJoint(ba$splitRightSleeve.lower(), Map.of(), 0.0F);
        ba$leftSleeveLower = SegmentedLimbs.createJoint(ba$splitLeftSleeve.lower(), Map.of(), 0.0F);
        ba$rightPantsLower = SegmentedLimbs.createJoint(ba$splitRightPants.lower(), Map.of(), 0.0F);
        ba$leftPantsLower = SegmentedLimbs.createJoint(ba$splitLeftPants.lower(), Map.of(), 0.0F);

        ba$rightForearm = SegmentedLimbs.createJoint(ba$splitRightArm.lower(), Map.of(SegmentedLimbs.RIGHT_SLEEVE_LOWER, ba$rightSleeveLower), SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$leftForearm = SegmentedLimbs.createJoint(ba$splitLeftArm.lower(), Map.of(SegmentedLimbs.LEFT_SLEEVE_LOWER, ba$leftSleeveLower), SegmentedLimbs.ELBOW_PIVOT_Y);
        ba$rightShin = SegmentedLimbs.createJoint(ba$splitRightLeg.lower(), Map.of(SegmentedLimbs.RIGHT_PANTS_LOWER, ba$rightPantsLower), SegmentedLimbs.KNEE_PIVOT_Y);
        ba$leftShin = SegmentedLimbs.createJoint(ba$splitLeftLeg.lower(), Map.of(SegmentedLimbs.LEFT_PANTS_LOWER, ba$leftPantsLower), SegmentedLimbs.KNEE_PIVOT_Y);

        ba$attachChild(model.rightArm, SegmentedLimbs.RIGHT_FOREARM, ba$rightForearm);
        ba$attachChild(model.leftArm, SegmentedLimbs.LEFT_FOREARM, ba$leftForearm);
        ba$attachChild(model.rightLeg, SegmentedLimbs.RIGHT_SHIN, ba$rightShin);
        ba$attachChild(model.leftLeg, SegmentedLimbs.LEFT_SHIN, ba$leftShin);

        ba$jointsBuilt = true;
    }

    @Unique
    private void ba$setSegmented(PlayerModel model, boolean active) {
        ((ModelPartAccessor) (Object) model.rightArm).ba$setCubes(active ? ba$splitRightArm.upper() : ba$origRightArm);
        ((ModelPartAccessor) (Object) model.leftArm).ba$setCubes(active ? ba$splitLeftArm.upper() : ba$origLeftArm);
        ((ModelPartAccessor) (Object) model.rightLeg).ba$setCubes(active ? ba$splitRightLeg.upper() : ba$origRightLeg);
        ((ModelPartAccessor) (Object) model.leftLeg).ba$setCubes(active ? ba$splitLeftLeg.upper() : ba$origLeftLeg);

        ((ModelPartAccessor) (Object) model.rightSleeve).ba$setCubes(active ? ba$splitRightSleeve.upper() : ba$origRightSleeve);
        ((ModelPartAccessor) (Object) model.leftSleeve).ba$setCubes(active ? ba$splitLeftSleeve.upper() : ba$origLeftSleeve);
        ((ModelPartAccessor) (Object) model.rightPants).ba$setCubes(active ? ba$splitRightPants.upper() : ba$origRightPants);
        ((ModelPartAccessor) (Object) model.leftPants).ba$setCubes(active ? ba$splitLeftPants.upper() : ba$origLeftPants);

        if (!active) {
            ba$rightForearm.setRotation(0.0F, 0.0F, 0.0F);
            ba$leftForearm.setRotation(0.0F, 0.0F, 0.0F);
            ba$rightShin.setRotation(0.0F, 0.0F, 0.0F);
            ba$leftShin.setRotation(0.0F, 0.0F, 0.0F);
        }
        ba$jointsActive = active;
    }

    @Unique
    private static void ba$attachChild(ModelPart parent, String name, ModelPart child) {
        ModelPartAccessor acc = (ModelPartAccessor) (Object) parent;
        Map<String, ModelPart> next = new HashMap<>(acc.ba$children());
        next.put(name, child);
        acc.ba$setChildren(next);
    }
}
