package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds smooth procedural breathing, stride bounce, head tilt, and hurt recoil to quadruped mobs. */
@Mixin(QuadrupedModel.class)
abstract class QuadrupedModelMixin {
    @Shadow
    @Final
    protected ModelPart head;
    @Shadow
    @Final
    protected ModelPart body;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateQuadruped(LivingEntityRenderState state, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get()) {
            return;
        }
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) {
            return;
        }
        BaRenderData.MobAnimState ms = state.getRenderDataOrDefault(BaRenderData.MOB_STATE, BaRenderData.MobAnimState.EMPTY);
        MobAnimMath.Offsets off = MobAnimMath.sampleQuadruped(
                state.ageInTicks,
                state.walkAnimationPos,
                state.walkAnimationSpeed,
                BaConfig.flinchAndDeath.get() ? ms.hurtTime() : 0.0F,
                ms.seed()
        );
        head.xRot += off.headPitch() * intensity;
        head.zRot += off.headRoll() * intensity;
        body.xRot += off.bodyPitch() * intensity;
        body.yRot += off.bodyYaw() * intensity;
        body.zRot += off.bodyRoll() * intensity;
        body.y += off.bodyBobY() * intensity;
        head.y += off.bodyBobY() * intensity;
    }
}
