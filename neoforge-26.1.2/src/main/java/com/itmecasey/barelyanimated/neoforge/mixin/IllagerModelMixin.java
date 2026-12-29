package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.monster.illager.IllagerModel;
import net.minecraft.client.renderer.entity.state.IllagerRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing, stride bounce, head tilt, and hurt recoil to pillagers/vindicators/evokers. */
@Mixin(IllagerModel.class)
abstract class IllagerModelMixin {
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
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/IllagerRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateIllager(IllagerRenderState state, CallbackInfo info) {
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
        head.xRot += off.headPitch() * intensity;
        head.zRot += off.headRoll() * intensity;
        head.y += off.bodyBobY() * intensity;
        rightArm.zRot += off.armSwayZ() * intensity;
        leftArm.zRot -= off.armSwayZ() * intensity;
    }
}
