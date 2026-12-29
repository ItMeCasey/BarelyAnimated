package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.model.animal.golem.IronGolemModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.IronGolemRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds heavy breathing, head tilt, and hurt recoil to iron golems. */
@Mixin(IronGolemModel.class)
abstract class IronGolemModelMixin {
    @Shadow
    @Final
    private ModelPart head;
    @Shadow
    @Final
    private ModelPart rightArm;
    @Shadow
    @Final
    private ModelPart leftArm;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/IronGolemRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateGolem(IronGolemRenderState state, CallbackInfo info) {
        if (!BaConfig.mobAnimations.get()) {
            return;
        }
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) {
            return;
        }
        BaRenderData.MobAnimState ms = state.getRenderDataOrDefault(BaRenderData.MOB_STATE, BaRenderData.MobAnimState.EMPTY);
        MobAnimMath.Offsets off = MobAnimMath.sampleStandalone(
                state.ageInTicks, state.walkAnimationPos, state.walkAnimationSpeed,
                BaConfig.flinchAndDeath.get() ? ms.hurtTime() : 0.0F, ms.seed()
        );
        head.xRot += off.headPitch() * 0.7F * intensity;
        head.zRot += off.headRoll() * 0.7F * intensity;
        rightArm.zRot += off.armSwayZ() * 0.8F * intensity;
        leftArm.zRot -= off.armSwayZ() * 0.8F * intensity;
    }
}
