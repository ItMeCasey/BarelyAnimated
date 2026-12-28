package com.itmecasey.barelyanimated.neoforge.mixin;

import com.itmecasey.barelyanimated.DeathAnim;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.EmoteState;
import com.itmecasey.barelyanimated.neoforge.client.BaRenderData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Extracts player animation inputs into {@link AvatarRenderState} and applies body rotations for death falls. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
    @Inject(
            method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V",
            at = @At("RETURN")
    )
    private void ba$extractPlayerAnim(Avatar entity, AvatarRenderState state, float partialTicks, CallbackInfo info) {
        int seed = entity.getUUID().hashCode();
        float hurtTime = Math.max(0.0F, entity.hurtTime - partialTicks);
        float deathTime = entity.deathTime > 0 ? entity.deathTime + partialTicks : 0.0F;
        boolean sprinting = entity.isSprinting();
        boolean airborne = !entity.onGround() && !entity.isInWater() && !entity.onClimbable() && !entity.isPassenger();
        boolean swimming = entity.isSwimming() || entity.isInWater();
        boolean climbing = entity.onClimbable() && !entity.onGround();
        float climbPhase = (float) (entity.getY() * 4.5);
        float climbSpeed = climbing ? Math.min(1.0F, (float) Math.abs(entity.getDeltaMovement().y) * 8.0F) : 0.0F;

        ItemStack main = entity.getItemInHand(InteractionHand.MAIN_HAND);
        ItemStack off = entity.getItemInHand(InteractionHand.OFF_HAND);
        boolean lightRight = ba$isLight(main);
        boolean lightLeft = ba$isLight(off);

        boolean consuming = false;
        boolean consumeDrink = false;
        boolean consumeRight = true;
        float consumeTicks = 0.0F;
        if (entity.isUsingItem()) {
            ItemStack used = entity.getUseItem();
            ItemUseAnimation anim = used.getUseAnimation();
            if (anim == ItemUseAnimation.EAT || anim == ItemUseAnimation.DRINK) {
                consuming = true;
                consumeDrink = anim == ItemUseAnimation.DRINK;
                consumeRight = entity.getUsedItemHand() == InteractionHand.MAIN_HAND;
                consumeTicks = entity.getTicksUsingItem() + partialTicks;
            }
        }

        EmoteState.Active active = BaConfig.emotes.get() ? EmoteState.clientEmote(entity.getUUID()) : null;
        Emote emote = active != null ? active.emote() : null;
        float elapsed = active != null ? active.elapsedSeconds() : 0.0F;

        state.setRenderData(BaRenderData.PLAYER_STATE, new BaRenderData.PlayerAnimState(
                seed, hurtTime, deathTime,
                sprinting, airborne, swimming,
                climbing, climbPhase, climbSpeed,
                lightRight, lightLeft,
                consuming, consumeDrink, consumeRight, consumeTicks,
                emote, elapsed
        ));
    }

    @Inject(
            method = "setupRotations(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;FF)V",
            at = @At("TAIL")
    )
    private void ba$deathBodyRotation(AvatarRenderState state, PoseStack poseStack, float bodyRot, float entityScale, CallbackInfo info) {
        if (!BaConfig.flinchAndDeath.get()) {
            return;
        }
        BaRenderData.PlayerAnimState ps = state.getRenderData(BaRenderData.PLAYER_STATE);
        if (ps == null || ps.deathTime() <= 0.0F) {
            return;
        }
        float progress = DeathAnim.progress(ps.deathTime());
        DeathAnim.Pose dp = DeathAnim.sample(ps.seed(), progress);
        poseStack.translate(0.0F, -dp.bodyDrop() * 0.15F, 0.0F);
        poseStack.rotateDegrees(Axis.YP, dp.bodyYawDeg());
        poseStack.rotateDegrees(Axis.XP, dp.bodyPitchDeg());
        poseStack.rotateDegrees(Axis.ZP, dp.bodyRollDeg());
    }

    private static boolean ba$isLight(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.REDSTONE_TORCH)
                || stack.is(Items.LANTERN) || stack.is(Items.SOUL_LANTERN)) {
            return true;
        }
        return stack.has(DataComponents.BLOCK_STATE) && stack.getHoverName().getString().toLowerCase().contains("lantern");
    }
}
