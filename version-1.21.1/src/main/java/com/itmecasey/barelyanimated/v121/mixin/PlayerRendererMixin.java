package com.itmecasey.barelyanimated.v121.mixin;

import com.itmecasey.barelyanimated.AnimMath;
import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.v121.BaConfig;
import com.itmecasey.barelyanimated.v121.EmoteState;
import com.itmecasey.barelyanimated.v121.client.BaFirstPersonHandModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Body rotations for death falls / Lay Down / swimming / flying, plus first-person hand reset (1.21.1). */
@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Inject(
            method = "renderHand(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/model/geom/ModelPart;Lnet/minecraft/client/model/geom/ModelPart;)V",
            at = @At("HEAD")
    )
    private void ba$resetHand(PoseStack ps, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player, ModelPart arm, ModelPart sleeve, CallbackInfo info) {
        PlayerModel<?> model = ((PlayerRenderer) (Object) this).getModel();
        if (model instanceof BaFirstPersonHandModel fp) {
            fp.ba$resetHandForFirstPerson(arm, sleeve.visible);
        }
    }

    @Inject(
            method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V",
            at = @At("TAIL")
    )
    private void ba$bodyRotation(AbstractClientPlayer player, PoseStack poseStack, float bob, float yBodyRot, float partialTick, float scale, CallbackInfo info) {
        if (BaConfig.flinchAndDeath.get() && player.deathTime > 0) {
            float progress = DeathAnim.progress(player.deathTime + partialTick);
            DeathAnim.Pose dp = DeathAnim.sample(player.getUUID().hashCode(), progress);
            poseStack.translate(0.0F, -dp.bodyDrop() * 0.15F, 0.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(dp.bodyYawDeg()));
            poseStack.mulPose(Axis.XP.rotationDegrees(dp.bodyPitchDeg()));
            poseStack.mulPose(Axis.ZP.rotationDegrees(dp.bodyRollDeg()));
            return;
        }
        EmoteState.Active active = BaConfig.emotes.get() ? EmoteState.clientEmote(player.getUUID()) : null;
        if (active != null && active.builtin() == Emote.SLEEP) {
            float env = AnimMath.smoothStep(0.0F, 0.28F, active.elapsedSeconds());
            poseStack.translate(0.0F, 0.12F * env, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90.0F * env));
            poseStack.translate(0.0F, -0.95F * env, 0.0F);
            return;
        }
        if (BaConfig.playerMovement.get() && active == null) {
            float intensity = BaConfig.intensityFactor();
            float speed = player.walkAnimation.speed(partialTick);
            boolean flying = player.isFallFlying() || (player.getAbilities().flying && !player.onGround());
            boolean swimming = player.isSwimming() || player.isInWater();
            if (flying && speed > 0.08F && !player.isFallFlying()) {
                poseStack.mulPose(Axis.XP.rotationDegrees(-52.0F * Math.min(1.0F, speed * 1.4F) * intensity));
            } else if (swimming && speed > 0.08F && !player.isVisuallySwimming()) {
                poseStack.mulPose(Axis.XP.rotationDegrees(-72.0F * Math.min(1.0F, speed * 1.5F) * intensity));
            }
        }
    }
}
