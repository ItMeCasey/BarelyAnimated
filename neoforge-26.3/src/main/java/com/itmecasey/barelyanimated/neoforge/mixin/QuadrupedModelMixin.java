package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.AnimMath;
import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import com.itmecasey.barelyanimated.neoforge.client.SegmentedLimbs;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds smooth procedural breathing, stride bounce, head tilt, hurt recoil, and knee joints to quadruped mobs. */
@Mixin(QuadrupedModel.class)
abstract class QuadrupedModelMixin {
    @Shadow
    @Final
    protected ModelPart head;
    @Shadow
    @Final
    protected ModelPart body;
    @Shadow
    @Final
    protected ModelPart rightHindLeg;
    @Shadow
    @Final
    protected ModelPart leftHindLeg;
    @Shadow
    @Final
    protected ModelPart rightFrontLeg;
    @Shadow
    @Final
    protected ModelPart leftFrontLeg;

    @Unique
    private boolean ba$qBuilt;
    @Unique
    private boolean ba$qActive;
    @Unique
    private List<ModelPart.Cube> ba$qOrigRH, ba$qOrigLH, ba$qOrigRF, ba$qOrigLF;
    @Unique
    private SegmentedLimbs.Split ba$qSplitRH, ba$qSplitLH, ba$qSplitRF, ba$qSplitLF;
    @Unique
    private ModelPart ba$qRH, ba$qLH, ba$qRF, ba$qLF;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateQuadruped(LivingEntityRenderState state, CallbackInfo info) {
        float intensity = BaConfig.intensityFactor();
        boolean animOn = BaConfig.mobAnimations.get() && intensity > 0.001F;
        if (animOn) {
            BaRenderData.MobAnimState ms = state.getRenderDataOrDefault(BaRenderData.MOB_STATE, BaRenderData.MobAnimState.EMPTY);
            MobAnimMath.Offsets off = MobAnimMath.sampleQuadruped(
                    state.ageInTicks,
                    state.walkAnimationPos,
                    state.walkAnimationSpeed,
                    BaConfig.flinchAndDeath.get() ? ms.hurtTime() : 0.0F,
                    ms.seed()
            );
            head.xRot += (off.headPitch() + MobAnimMath.sampleGrazingDip(state.ageInTicks, state.walkAnimationSpeed, ms.seed())) * intensity;
            head.yRot += ms.bodyLagDeg() * ((float) Math.PI / 180.0F);
            head.zRot += off.headRoll() * intensity;
            body.xRot += off.bodyPitch() * intensity;
            body.yRot += off.bodyYaw() * intensity;
            body.zRot += off.bodyRoll() * intensity;
            body.y += off.bodyBobY() * intensity;
            head.y += off.bodyBobY() * intensity;
        }

        ba$updateQuadJoints(state, intensity);
    }

    @Unique
    private void ba$updateQuadJoints(LivingEntityRenderState state, float intensity) {
        boolean want = BaConfig.playerJoints.get() && BaConfig.mobAnimations.get() && intensity > 0.001F;
        if (!want && !ba$qBuilt) {
            return;
        }
        if (!ba$qBuilt) {
            ba$qOrigRH = ((ModelPartAccessor) (Object) rightHindLeg).ba$cubes();
            ba$qOrigLH = ((ModelPartAccessor) (Object) leftHindLeg).ba$cubes();
            ba$qOrigRF = ((ModelPartAccessor) (Object) rightFrontLeg).ba$cubes();
            ba$qOrigLF = ((ModelPartAccessor) (Object) leftFrontLeg).ba$cubes();
            if (ba$qOrigRH.isEmpty()) {
                ba$qBuilt = true;
                return;
            }
            ModelPart.Cube sample = ba$qOrigRH.get(0);
            float midY = (sample.minY + sample.maxY) * 0.5F;
            ba$qSplitRH = SegmentedLimbs.splitCubes(ba$qOrigRH, midY);
            ba$qSplitLH = SegmentedLimbs.splitCubes(ba$qOrigLH, midY);
            ba$qSplitRF = SegmentedLimbs.splitCubes(ba$qOrigRF, midY);
            ba$qSplitLF = SegmentedLimbs.splitCubes(ba$qOrigLF, midY);
            ba$qRH = SegmentedLimbs.createJoint(ba$qSplitRH.lower(), Map.of(), midY);
            ba$qLH = SegmentedLimbs.createJoint(ba$qSplitLH.lower(), Map.of(), midY);
            ba$qRF = SegmentedLimbs.createJoint(ba$qSplitRF.lower(), Map.of(), midY);
            ba$qLF = SegmentedLimbs.createJoint(ba$qSplitLF.lower(), Map.of(), midY);
            ba$attach(rightHindLeg, "ba_q_rh", ba$qRH);
            ba$attach(leftHindLeg, "ba_q_lh", ba$qLH);
            ba$attach(rightFrontLeg, "ba_q_rf", ba$qRF);
            ba$attach(leftFrontLeg, "ba_q_lf", ba$qLF);
            ba$qBuilt = true;
        }
        if (ba$qRH == null) {
            return;
        }
        if (want != ba$qActive) {
            ((ModelPartAccessor) (Object) rightHindLeg).ba$setCubes(want ? ba$qSplitRH.upper() : ba$qOrigRH);
            ((ModelPartAccessor) (Object) leftHindLeg).ba$setCubes(want ? ba$qSplitLH.upper() : ba$qOrigLH);
            ((ModelPartAccessor) (Object) rightFrontLeg).ba$setCubes(want ? ba$qSplitRF.upper() : ba$qOrigRF);
            ((ModelPartAccessor) (Object) leftFrontLeg).ba$setCubes(want ? ba$qSplitLF.upper() : ba$qOrigLF);
            ba$qRH.visible = want;
            ba$qLH.visible = want;
            ba$qRF.visible = want;
            ba$qLF.visible = want;
            if (!want) {
                ba$qRH.setRotation(0.0F, 0.0F, 0.0F);
                ba$qLH.setRotation(0.0F, 0.0F, 0.0F);
                ba$qRF.setRotation(0.0F, 0.0F, 0.0F);
                ba$qLF.setRotation(0.0F, 0.0F, 0.0F);
            }
            ba$qActive = want;
        }
        if (!want) {
            return;
        }
        float w = Math.min(1.0F, AnimMath.clamp(state.walkAnimationSpeed, 0.0F, 1.5F)) * intensity;
        float pos = state.walkAnimationPos;
        float idleKnee = 0.14F * intensity;
        ba$qRH.setRotation(idleKnee + 0.85F * Math.max(0.0F, AnimMath.sin(pos)) * w, 0.0F, 0.0F);
        ba$qLH.setRotation(idleKnee + 0.85F * Math.max(0.0F, -AnimMath.sin(pos)) * w, 0.0F, 0.0F);
        ba$qRF.setRotation(idleKnee + 0.85F * Math.max(0.0F, -AnimMath.sin(pos)) * w, 0.0F, 0.0F);
        ba$qLF.setRotation(idleKnee + 0.85F * Math.max(0.0F, AnimMath.sin(pos)) * w, 0.0F, 0.0F);
    }

    @Unique
    private static void ba$attach(ModelPart parent, String name, ModelPart child) {
        ModelPartAccessor acc = (ModelPartAccessor) (Object) parent;
        Map<String, ModelPart> next = new HashMap<>(acc.ba$children());
        next.put(name, child);
        acc.ba$setChildren(next);
    }
}
