package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.model.animal.wolf.WolfModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing, stride bounce, head tilt, hurt recoil, and lively tail wag to wolves. */
@Mixin(WolfModel.class)
abstract class WolfModelMixin {
    @Shadow
    @Final
    protected ModelPart head;
    @Shadow
    @Final
    protected ModelPart body;
    @Shadow
    @Final
    protected ModelPart tail;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/WolfRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateWolf(WolfRenderState state, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get()) {
            return;
        }
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) {
            return;
        }
        BaRenderData.MobAnimState ms = state.getRenderDataOrDefault(BaRenderData.MOB_STATE, BaRenderData.MobAnimState.EMPTY);
        MobAnimMath.Offsets off = MobAnimMath.sampleQuadruped(
                state.ageInTicks, state.walkAnimationPos, state.walkAnimationSpeed,
                BaConfig.flinchAndDeath.get() ? ms.hurtTime() : 0.0F, ms.seed()
        );
        head.xRot += off.headPitch() * 0.85F * intensity;
        head.zRot += off.headRoll() * 0.85F * intensity;
        body.xRot += off.bodyPitch() * 0.8F * intensity;
        body.y += off.bodyBobY() * 0.7F * intensity;
        head.y += off.bodyBobY() * 0.7F * intensity;
        tail.yRot += MobAnimMath.sampleTailWag(state.ageInTicks, state.walkAnimationSpeed, ms.seed()) * intensity;
    }
}
