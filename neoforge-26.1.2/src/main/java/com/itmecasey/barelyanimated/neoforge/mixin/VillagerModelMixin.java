package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.MobAnimMath;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds breathing, stride bounce, head tilt, and hurt recoil to villagers. */
@Mixin(VillagerModel.class)
abstract class VillagerModelMixin {
    @Shadow
    @Final
    private ModelPart head;
    @Shadow
    @Final
    private ModelPart arms;

    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/VillagerRenderState;)V",
            at = @At("TAIL")
    )
    private void ba$animateVillager(VillagerRenderState state, CallbackInfo info) {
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
        arms.xRot += off.bodyPitch() * intensity;
        arms.y += off.bodyBobY() * intensity;
    }
}
