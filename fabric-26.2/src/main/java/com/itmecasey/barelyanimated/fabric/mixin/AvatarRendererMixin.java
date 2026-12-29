package com.itmecasey.barelyanimated.fabric.mixin;

import com.itmecasey.barelyanimated.AnimMath;
import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.fabric.BaConfig;
import com.itmecasey.barelyanimated.fabric.client.BaFirstPersonHandModel;
import com.itmecasey.barelyanimated.fabric.client.BaRenderData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extracts player animation state, applies whole-body rotations, and resets first-person hand joints. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("RETURN")
    )
    private void ba$extractPlayerState(Avatar avatar, AvatarRenderState state, float partialTicks, CallbackInfo info) {
        com.itmecasey.barelyanimated.fabric.client.BaClient.extractPlayerState(avatar, state, partialTicks);
    }
    @Inject(
            method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;Lnet/minecraft/client/model/geom/ModelPart;Z)V",
            at = @At("HEAD")
    )
    private void ba$resetFirstPersonHand(
            PoseStack poseStack,
            SubmitNodeCollector collector,
            int packedLight,
            Identifier skinTexture,
            ModelPart arm,
            boolean hasSleeve,
            CallbackInfo info
    ) {
        PlayerModel model = ((AvatarRenderer<?>) (Object) this).getModel();
        if (model instanceof BaFirstPersonHandModel fp) {
            fp.ba$resetHandForFirstPerson(arm, hasSleeve);
        }
    }
    @Inject(
            method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL")
    )
    private void ba$bodyRotation(AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo info) {
        BaRenderData.PlayerAnimState ps = BaRenderData.getPlayerState(state);
        if (ps == null) {
            return;
        }
        if (BaConfig.flinchAndDeath.get() && ps.deathTime() > 0.0F) {
            float progress = DeathAnim.progress(ps.deathTime());
            DeathAnim.Pose dp = DeathAnim.sample(ps.seed(), progress);
            poseStack.translate(0.0F, -dp.bodyDrop() * 0.15F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(dp.bodyYawDeg()));
            poseStack.mulPose(Axis.XP.rotationDegrees(dp.bodyPitchDeg()));
            poseStack.mulPose(Axis.ZP.rotationDegrees(dp.bodyRollDeg()));
            return;
        }
        if (BaConfig.emotes.get() && ps.emote() == Emote.SLEEP) {
            float env = AnimMath.smoothStep(0.0F, 0.28F, ps.emoteElapsed());
            poseStack.translate(0.0F, 0.12F * env, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F * env));
            poseStack.translate(0.0F, -0.95F * env, 0.0F);
            return;
        }
        if (BaConfig.playerMovement.get() && !ps.hasEmote()) {
            float intensity = BaConfig.intensityFactor();
            if (ps.flying() && state.walkAnimationSpeed > 0.08F && !state.isFallFlying) {
                float w = Math.min(1.0F, state.walkAnimationSpeed * 1.4F) * intensity;
                poseStack.mulPose(Axis.XP.rotationDegrees(-52.0F * w));
            } else if (ps.swimming() && state.walkAnimationSpeed > 0.08F && !state.isVisuallySwimming) {
                float w = Math.min(1.0F, state.walkAnimationSpeed * 1.5F) * intensity;
                poseStack.mulPose(Axis.XP.rotationDegrees(-72.0F * w));
            }
        }
    }
}
