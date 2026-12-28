package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extracts hurtTime, deathTime, and deterministic seed, and applies procedural death-fall rotations to mobs. */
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

    @Inject(
            method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL")
    )
    private void ba$mobDeathRotation(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo info) {
        if (state instanceof AvatarRenderState || !BaConfig.flinchAndDeath.get()) {
            return;
        }
        BaRenderData.MobAnimState ms = state.getRenderData(BaRenderData.MOB_STATE);
        if (ms == null || ms.deathTime() <= 0.0F) {
            return;
        }
        float progress = DeathAnim.progress(ms.deathTime());
        DeathAnim.Pose dp = DeathAnim.sample(ms.seed(), progress);
        poseStack.translate(0.0F, -dp.bodyDrop() * 0.12F, 0.0F);
        poseStack.rotateDegrees(Axis.YP, dp.bodyYawDeg() * 0.45F);
        poseStack.rotateDegrees(Axis.XP, dp.bodyPitchDeg() * 0.25F);
        poseStack.rotateDegrees(Axis.ZP, dp.bodyRollDeg() * 0.25F);
    }
}
