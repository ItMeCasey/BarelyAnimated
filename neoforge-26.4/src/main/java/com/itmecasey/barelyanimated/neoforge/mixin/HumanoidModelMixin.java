package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.JointSolver;
import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import com.itmecasey.barelyanimated.neoforge.client.SegmentedLimbs;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds smooth procedural breathing, stride bounce, hurt recoil, and segmented elbows/knees to humanoid mobs. */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Unique
    private boolean ba$mobJointsBuilt;
    @Unique
    private boolean ba$mobJointsActive;
    @Unique
    private List<ModelPart.Cube> ba$mOrigRA, ba$mOrigLA, ba$mOrigRL, ba$mOrigLL;
    @Unique
    private SegmentedLimbs.Split ba$mSplitRA, ba$mSplitLA, ba$mSplitRL, ba$mSplitLL;
    @Unique
    private ModelPart ba$mRF, ba$mLF, ba$mRS, ba$mLS;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateBiped(HumanoidRenderState state, CallbackInfo info) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        // Skip player models (handled by PlayerModelMixin); keep plain HumanoidModel helmets synced to head turn
        if (model instanceof PlayerModel) {
            return;
        }
        if (model.getClass() == HumanoidModel.class) {
            if (BaConfig.mobAnimations.get()) {
                BaRenderData.MobAnimState ms = state.getRenderDataOrDefault(BaRenderData.MOB_STATE, BaRenderData.MobAnimState.EMPTY);
                model.head.yRot += ms.bodyLagDeg() * ((float) Math.PI / 180.0F);
            }
            return;
        }
        float intensity = BaConfig.intensityFactor();
        boolean animOn = BaConfig.mobAnimations.get() && intensity > 0.001F;
        if (animOn) {
            BaRenderData.MobAnimState ms = state.getRenderDataOrDefault(BaRenderData.MOB_STATE, BaRenderData.MobAnimState.EMPTY);
            MobAnimMath.Offsets off = MobAnimMath.sampleBiped(
                    state.ageInTicks,
                    state.walkAnimationPos,
                    state.walkAnimationSpeed,
                    BaConfig.flinchAndDeath.get() ? ms.hurtTime() : 0.0F,
                    ms.seed()
            );
            model.head.xRot += off.headPitch() * intensity;
            model.head.yRot += ms.bodyLagDeg() * ((float) Math.PI / 180.0F);
            model.head.zRot += off.headRoll() * intensity;
            model.body.xRot += off.bodyPitch() * intensity;
            model.body.yRot += off.bodyYaw() * intensity;
            model.body.zRot += off.bodyRoll() * intensity;
            model.body.y += off.bodyBobY() * intensity;
            model.head.y += off.bodyBobY() * intensity;
            model.rightArm.zRot += off.armSwayZ() * intensity;
            model.leftArm.zRot -= off.armSwayZ() * intensity;
        }

        ba$updateMobJoints(model, state, intensity);
    }

    @Unique
    private void ba$updateMobJoints(HumanoidModel<?> model, HumanoidRenderState state, float intensity) {
        boolean want = BaConfig.playerJoints.get() && BaConfig.mobAnimations.get() && intensity > 0.001F;
        if (!want && !ba$mobJointsBuilt) {
            return;
        }
        if (!ba$mobJointsBuilt) {
            ba$mOrigRA = ((ModelPartAccessor) (Object) model.rightArm).ba$cubes();
            ba$mOrigLA = ((ModelPartAccessor) (Object) model.leftArm).ba$cubes();
            ba$mOrigRL = ((ModelPartAccessor) (Object) model.rightLeg).ba$cubes();
            ba$mOrigLL = ((ModelPartAccessor) (Object) model.leftLeg).ba$cubes();
            if (ba$mOrigRA.isEmpty() || ba$mOrigRL.isEmpty()) {
                ba$mobJointsBuilt = true;
                return;
            }
            ModelPart.Cube armSample = ba$mOrigRA.get(0);
            ModelPart.Cube legSample = ba$mOrigRL.get(0);
            float elbowY = (armSample.minY + armSample.maxY) * 0.5F;
            float kneeY = (legSample.minY + legSample.maxY) * 0.5F;
            ba$mSplitRA = SegmentedLimbs.splitCubes(ba$mOrigRA, elbowY);
            ba$mSplitLA = SegmentedLimbs.splitCubes(ba$mOrigLA, elbowY);
            ba$mSplitRL = SegmentedLimbs.splitCubes(ba$mOrigRL, kneeY);
            ba$mSplitLL = SegmentedLimbs.splitCubes(ba$mOrigLL, kneeY);
            ba$mRF = SegmentedLimbs.createJoint(ba$mSplitRA.lower(), Map.of(), elbowY);
            ba$mLF = SegmentedLimbs.createJoint(ba$mSplitLA.lower(), Map.of(), elbowY);
            ba$mRS = SegmentedLimbs.createJoint(ba$mSplitRL.lower(), Map.of(), kneeY);
            ba$mLS = SegmentedLimbs.createJoint(ba$mSplitLL.lower(), Map.of(), kneeY);
            ba$attach(model.rightArm, "ba_mob_rf", ba$mRF);
            ba$attach(model.leftArm, "ba_mob_lf", ba$mLF);
            ba$attach(model.rightLeg, "ba_mob_rs", ba$mRS);
            ba$attach(model.leftLeg, "ba_mob_ls", ba$mLS);
            ba$mobJointsBuilt = true;
        }
        if (ba$mRF == null) {
            return;
        }
        if (want != ba$mobJointsActive) {
            ((ModelPartAccessor) (Object) model.rightArm).ba$setCubes(want ? ba$mSplitRA.upper() : ba$mOrigRA);
            ((ModelPartAccessor) (Object) model.leftArm).ba$setCubes(want ? ba$mSplitLA.upper() : ba$mOrigLA);
            ((ModelPartAccessor) (Object) model.rightLeg).ba$setCubes(want ? ba$mSplitRL.upper() : ba$mOrigRL);
            ((ModelPartAccessor) (Object) model.leftLeg).ba$setCubes(want ? ba$mSplitLL.upper() : ba$mOrigLL);
            ba$mRF.visible = want;
            ba$mLF.visible = want;
            ba$mRS.visible = want;
            ba$mLS.visible = want;
            if (!want) {
                ba$mRF.setRotation(0.0F, 0.0F, 0.0F);
                ba$mLF.setRotation(0.0F, 0.0F, 0.0F);
                ba$mRS.setRotation(0.0F, 0.0F, 0.0F);
                ba$mLS.setRotation(0.0F, 0.0F, 0.0F);
            }
            ba$mobJointsActive = want;
        }
        if (!want) {
            return;
        }
        JointSolver.Angles a = JointSolver.sampleLocomotion(
                state.walkAnimationPos,
                state.walkAnimationSpeed,
                false, false, false, false
        ).scale(intensity);
        ba$mRF.setRotation(Math.clamp(a.rightElbowX(), -1.6F, 0.2F), 0.0F, 0.0F);
        ba$mLF.setRotation(Math.clamp(a.leftElbowX(), -1.6F, 0.2F), 0.0F, 0.0F);
        ba$mRS.setRotation(Math.clamp(a.rightKneeX(), 0.0F, 1.8F), 0.0F, 0.0F);
        ba$mLS.setRotation(Math.clamp(a.leftKneeX(), 0.0F, 1.8F), 0.0F, 0.0F);
    }

    @Unique
    private static void ba$attach(ModelPart parent, String name, ModelPart child) {
        ModelPartAccessor acc = (ModelPartAccessor) (Object) parent;
        Map<String, ModelPart> next = new HashMap<>(acc.ba$children());
        next.put(name, child);
        acc.ba$setChildren(next);
    }
}
