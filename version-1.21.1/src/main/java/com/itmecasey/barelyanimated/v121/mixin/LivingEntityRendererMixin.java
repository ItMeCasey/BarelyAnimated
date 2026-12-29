package com.itmecasey.barelyanimated.v121.mixin;

import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.HeadFirstTurn;
import com.itmecasey.barelyanimated.v121.BaConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Procedural death falls and head-first stare body lag for mobs (1.21.1). */
@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin<T extends LivingEntity, M extends EntityModel<T>> {
    @Shadow
    public abstract M getModel();

    @Inject(
            method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("TAIL")
    )
    private void ba$mobRotations(T entity, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale, CallbackInfo info) {
        if (entity instanceof Player) {
            return;
        }
        if (BaConfig.flinchAndDeath.get() && entity.deathTime > 0) {
            float progress = DeathAnim.progress(entity.deathTime + partialTick);
            DeathAnim.Pose dp = DeathAnim.sample(entity.getUUID().hashCode(), progress);
            poseStack.translate(0.0F, -dp.bodyDrop() * 0.12F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(dp.bodyYawDeg() * 0.45F));
            poseStack.mulPose(Axis.XP.rotationDegrees(dp.bodyPitchDeg() * 0.25F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(dp.bodyRollDeg() * 0.25F));
            return;
        }
        Object model = getModel();
        if ((model instanceof HumanoidModel || model instanceof QuadrupedModel)
                && BaConfig.mobAnimations.get()
                && !entity.hasPose(Pose.SLEEPING)) {
            boolean moving = entity.walkAnimation.speed(partialTick) > 0.12F;
            float lag = HeadFirstTurn.update(entity.getId(), yBodyRot, entity.tickCount + partialTick, moving);
            if (Math.abs(lag) > 0.1F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(lag));
            }
        }
    }
}
