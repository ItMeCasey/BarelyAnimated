package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.model.animal.equine.AbstractEquineModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EquineRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing, head tilt, stride bounce, grazing dips, and tail sway to horses, donkeys, and mules. */
@Mixin(AbstractEquineModel.class)
abstract class AbstractEquineModelMixin {
    @Shadow
    @Final
    protected ModelPart body;
    @Shadow
    @Final
    protected ModelPart headParts;
    @Shadow
    @Final
    private ModelPart tail;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/EquineRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateEquine(EquineRenderState state, CallbackInfo info) {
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
        headParts.xRot += (off.headPitch() * 0.65F + MobAnimMath.sampleGrazingDip(state.ageInTicks, state.walkAnimationSpeed, ms.seed()) * 0.65F) * intensity;
        headParts.zRot += off.headRoll() * 0.65F * intensity;
        body.xRot += off.bodyPitch() * 0.55F * intensity;
        body.y += off.bodyBobY() * 0.55F * intensity;
        headParts.y += off.bodyBobY() * 0.55F * intensity;
        tail.yRot += MobAnimMath.sampleTailWag(state.ageInTicks, state.walkAnimationSpeed, ms.seed()) * 0.7F * intensity;
    }
}
