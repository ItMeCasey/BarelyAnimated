package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds smooth procedural breathing, stride bounce, and hurt recoil to humanoid mobs (excludes players). */
@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateBiped(HumanoidRenderState state, CallbackInfo info) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (model instanceof PlayerModel) {
            return;
        }
        if (!BaConfig.mobAnimations.get()) {
            return;
        }
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) {
            return;
        }
        BaRenderData.MobAnimState ms = state.getRenderDataOrDefault(BaRenderData.MOB_STATE, BaRenderData.MobAnimState.EMPTY);
        MobAnimMath.Offsets off = MobAnimMath.sampleBiped(
                state.ageInTicks,
                state.walkAnimationPos,
                state.walkAnimationSpeed,
                BaConfig.flinchAndDeath.get() ? ms.hurtTime() : 0.0F,
                ms.seed()
        );
        model.head.xRot += off.headPitch() * intensity;
        model.head.zRot += off.headRoll() * intensity;
        model.body.xRot += off.bodyPitch() * intensity;
        model.body.yRot += off.bodyYaw() * intensity;
        model.body.zRot += off.bodyRoll() * intensity;
        model.body.y += off.bodyBobY() * intensity;
        model.head.y += off.bodyBobY() * intensity;
        model.rightArm.zRot += off.armSwayZ() * intensity;
        model.leftArm.zRot -= off.armSwayZ() * intensity;
    }
}
