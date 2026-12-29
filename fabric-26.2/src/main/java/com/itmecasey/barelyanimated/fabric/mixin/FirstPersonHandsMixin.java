package com.itmecasey.barelyanimated.fabric.mixin;

import com.itmecasey.barelyanimated.IdleAnim;
import com.itmecasey.barelyanimated.fabric.BaConfig;
import com.itmecasey.barelyanimated.fabric.EmoteState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First-person subtle idle breathing, micro-sway, and main-hand item hiding during emotes. */
@Mixin(ItemInHandRenderer.class)
abstract class FirstPersonHandsMixin {
    @Inject(
            method = "submitArmWithItem(Lnet/minecraft/client/player/AbstractClientPlayer;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void ba$firstPersonPolish(
            AbstractClientPlayer player,
            float partialTicks,
            float pitch,
            InteractionHand hand,
            float swingProgress,
            ItemStack itemStack,
            float equipProgress,
            PoseStack ps,
            SubmitNodeCollector collector,
            int packedLight,
            CallbackInfo info
    ) {
        if (hand == InteractionHand.MAIN_HAND
                && BaConfig.emotes.get()
                && EmoteState.clientEmote(player.getUUID()) != null) {
            info.cancel();
            return;
        }
        if (!BaConfig.firstPersonPolish.get()) {
            return;
        }
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) {
            return;
        }
        float move = Mth.clamp((float) Math.hypot(player.getDeltaMovement().x, player.getDeltaMovement().z) * 7.0F, 0.0F, 1.0F);
        IdleAnim.Offsets idle = IdleAnim.sample((player.tickCount + partialTicks) / 20.0, move, player.isCrouching(), player.isUsingItem());
        if (idle == IdleAnim.Offsets.ZERO) {
            return;
        }
        ps.translate(idle.fpBobX() * intensity, idle.fpBobY() * intensity, 0.0F);
        ps.mulPose(Axis.ZP.rotationDegrees(idle.fpRoll() * intensity));
    }
}
