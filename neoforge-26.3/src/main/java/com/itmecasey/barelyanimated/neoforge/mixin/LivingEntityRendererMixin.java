package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extracts hurtTime, deathTime, and deterministic seed for core vanilla mob animation layering. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("RETURN")
    )
    private void ba$extractMobAnim(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo info) {
        int seed = entity.getUUID().hashCode();
        float hurtTime = Math.max(0.0F, entity.hurtTime - partialTicks);
        float deathTime = entity.deathTime > 0 ? entity.deathTime + partialTicks : 0.0F;
        state.setRenderData(BaRenderData.MOB_STATE, new BaRenderData.MobAnimState(seed, hurtTime, deathTime));
    }
}
