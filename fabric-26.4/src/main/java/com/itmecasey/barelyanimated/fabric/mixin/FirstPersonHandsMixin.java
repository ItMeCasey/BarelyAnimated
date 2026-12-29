package com.itmecasey.barelyanimated.fabric.mixin;

import com.itmecasey.barelyanimated.IdleAnim;
import com.itmecasey.barelyanimated.fabric.BaConfig;
import com.itmecasey.barelyanimated.fabric.EmoteState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First-person subtle idle breathing, micro-sway, and main-hand item hiding during emotes. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonHandsMixin {
    @Inject(
            method = "submitArmWithItem(Lnet/minecraft/client/renderer/state/level/PlayerRenderState;Lnet/minecraft/client/renderer/state/level/FirstPersonHandsAndItemsRenderState;FFLnet/minecraft/world/InteractionHand;FLnet/minecraft/world/item/ItemStack;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void ba$firstPersonPolish(
            PlayerRenderState playerState,
            FirstPersonHandsAndItemsRenderState handsState,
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
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (hand == InteractionHand.MAIN_HAND
                && BaConfig.emotes.get()
                && EmoteState.clientEmote(mc.player.getUUID()) != null) {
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
        float move = Math.clamp((float) Math.hypot(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().z) * 7.0F, 0.0F, 1.0F);
        IdleAnim.Offsets idle = IdleAnim.sample((mc.player.tickCount + partialTicks) / 20.0, move, mc.player.isCrouching(), mc.player.isUsingItem());
        if (idle == IdleAnim.Offsets.ZERO) {
            return;
        }
        ps.translate(idle.fpBobX() * intensity, idle.fpBobY() * intensity, 0.0F);
        ps.rotateDegrees(Axis.ZP, idle.fpRoll() * intensity);
    }
}
