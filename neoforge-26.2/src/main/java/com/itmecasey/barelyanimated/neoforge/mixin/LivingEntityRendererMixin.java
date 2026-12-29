package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.HeadFirstTurn;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extracts hurtTime/deathTime/seed, head-first stare body lag, and procedural death-fall rotations for mobs. */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    @Shadow
    public abstract net.minecraft.client.model.EntityModel<?> getModel();

    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("RETURN")
    )
    private void ba$extractMobAnim(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo info) {
        int seed = entity.getUUID().hashCode();
        float hurtTime = Math.max(0.0F, entity.hurtTime - partialTicks);
        float deathTime = entity.deathTime > 0 ? entity.deathTime + partialTicks : 0.0F;
        float bodyLagDeg = 0.0F;
        Object model = getModel();
        boolean supportsHeadTurn = model instanceof HumanoidModel || model instanceof QuadrupedModel;
        if (!(state instanceof AvatarRenderState)
                && supportsHeadTurn
                && BaConfig.mobAnimations.get()
                && deathTime <= 0.0F
                && !state.hasPose(Pose.SLEEPING)) {
            boolean moving = state.walkAnimationSpeed > 0.12F;
            bodyLagDeg = HeadFirstTurn.update(entity.getId(), state.bodyRot, state.ageInTicks, moving);
        }
        state.setRenderData(BaRenderData.MOB_STATE, new BaRenderData.MobAnimState(seed, hurtTime, deathTime, bodyLagDeg));
    }

    @Inject(
            method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL")
    )
    private void ba$mobRotations(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo info) {
        if (state instanceof AvatarRenderState) {
            return;
        }
        BaRenderData.MobAnimState ms = state.getRenderData(BaRenderData.MOB_STATE);
        if (ms == null) {
            return;
        }
        if (BaConfig.flinchAndDeath.get() && ms.deathTime() > 0.0F) {
            float progress = DeathAnim.progress(ms.deathTime());
            DeathAnim.Pose dp = DeathAnim.sample(ms.seed(), progress);
            poseStack.translate(0.0F, -dp.bodyDrop() * 0.12F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(dp.bodyYawDeg() * 0.45F));
            poseStack.mulPose(Axis.XP.rotationDegrees(dp.bodyPitchDeg() * 0.25F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(dp.bodyRollDeg() * 0.25F));
            return;
        }
        if (BaConfig.mobAnimations.get() && !state.hasPose(Pose.SLEEPING) && Math.abs(ms.bodyLagDeg()) > 0.1F) {
            // Vanilla applies (180 - targetBodyYaw); adding +lag holds the body at displayedBodyYaw
            poseStack.mulPose(Axis.YP.rotationDegrees(ms.bodyLagDeg()));
        }
    }
}
