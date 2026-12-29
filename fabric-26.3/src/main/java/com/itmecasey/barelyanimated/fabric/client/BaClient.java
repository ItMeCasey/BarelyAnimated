package com.itmecasey.barelyanimated.fabric.client;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelyanimated.fabric.BaConfig;
import com.itmecasey.barelyanimated.fabric.EmotePayloads;
import com.itmecasey.barelyanimated.fabric.EmoteState;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;

/** Client entry point: keybind, config screen, emote auto-cancel, and first-person breathing polish. */
public final class BaClient {
    // core-bypass: KeyMapping.Category for BarelyCoreClient.keyMapping below
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(
            Identifier.fromNamespaceAndPath(ModInfo.ID, "main")
    );
    // core-bypass: registered through BarelyCoreClient.keyMapping below
    public static final KeyMapping EMOTE_WHEEL = new KeyMapping(
            "key.barelyanimated.emote_wheel",
            InputConstants.KEY_B,
            CATEGORY
    );

    private BaClient() {
    }

    public static void install() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.clientLeave(() -> {
            EmoteState.clearAllClient();
            BaRenderData.clear();
            com.itmecasey.barelyanimated.HeadFirstTurn.clear();
            LAND_SQUASH_STATE.clear();
        });
        BarelyCoreClient.keyMapping(EMOTE_WHEEL, mc -> {
            if (!BaConfig.emotes.get() || mc.player == null || mc.gui.screen() != null) {
                return;
            }
            mc.gui.setScreen(new EmoteWheelScreen());
        });
        BarelyCoreClient.tick(BaClient::onClientTick);
    }

    public static void extractPlayerState(Avatar avatar, AvatarRenderState state, float partial) {
                int seed = avatar.getUUID().hashCode();
                float hurtTime = Math.max(0.0F, avatar.hurtTime - partial);
                float deathTime = avatar.deathTime > 0 ? avatar.deathTime + partial : 0.0F;
                boolean sprinting = avatar.isSprinting();
                boolean airborne = !avatar.onGround() && !avatar.isInWater() && !avatar.onClimbable() && !avatar.isPassenger();
                boolean swimming = avatar.isSwimming() || avatar.isInWater();
                boolean inWaterIdle = swimming && !avatar.onGround() && state.walkAnimationSpeed <= 0.06F;
                boolean flying = avatar.isFallFlying() || (avatar instanceof net.minecraft.world.entity.player.Player p && p.getAbilities().flying && !avatar.onGround());
                boolean riding = avatar.isPassenger();
                boolean climbing = avatar.onClimbable() && !avatar.onGround();
                float climbPhase = (float) (avatar.getY() * 4.5);
                float climbSpeed = climbing ? Math.min(1.0F, (float) Math.abs(avatar.getDeltaMovement().y) * 8.0F) : 0.0F;
                float landingSquash = landingSquashFor(avatar.getUUID(), avatar.onGround(), (float) avatar.getDeltaMovement().y);
                float lowHpRatio = 0.0F;
                if (avatar instanceof net.minecraft.world.entity.player.Player hp) {
                    float frac = hp.getHealth() / Math.max(1.0F, hp.getMaxHealth());
                    lowHpRatio = frac < 0.35F ? Math.max(0.0F, Math.min(1.0F, (0.35F - frac) / 0.35F)) : 0.0F;
                }
                float bowDraw = 0.0F;
                if (avatar.isUsingItem() && avatar.getUseItem().getUseAnimation() == ItemUseAnimation.BOW) {
                    bowDraw = Math.min(1.0F, (avatar.getTicksUsingItem() + partial) / 20.0F);
                }
                float attackSwing = avatar.getSwingAnimation(partial);
                float forwardInput = avatar.zza;
                float strafeInput = avatar.xxa;

                ItemStack main = avatar.getItemInHand(InteractionHand.MAIN_HAND);
                ItemStack off = avatar.getItemInHand(InteractionHand.OFF_HAND);
                boolean lightRight = isLight(main);
                boolean lightLeft = isLight(off);

                boolean consuming = false;
                boolean consumeDrink = false;
                boolean consumeRight = true;
                float consumeTicks = 0.0F;
                if (avatar.isUsingItem()) {
                    ItemStack used = avatar.getUseItem();
                    ItemUseAnimation anim = used.getUseAnimation();
                    if (anim == ItemUseAnimation.EAT || anim == ItemUseAnimation.DRINK) {
                        consuming = true;
                        consumeDrink = anim == ItemUseAnimation.DRINK;
                        consumeRight = avatar.getUsedItemHand() == InteractionHand.MAIN_HAND;
                        consumeTicks = avatar.getTicksUsingItem() + partial;
                    }
                }

                EmoteState.Active active = BaConfig.emotes.get() ? EmoteState.clientEmote(avatar.getUUID()) : null;
                if (active != null) {
                    state.getMainHandItemState().clear();
                    if (state.mainArm == net.minecraft.world.entity.HumanoidArm.RIGHT) {
                        state.rightHandItemStack = ItemStack.EMPTY;
                        state.rightArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
                    } else {
                        state.leftHandItemStack = ItemStack.EMPTY;
                        state.leftArmPose = net.minecraft.client.model.HumanoidModel.ArmPose.EMPTY;
                    }
                }
                Emote emote = active != null ? active.builtin() : null;
                String customId = (active != null && active.custom() != null) ? active.id() : "";
                float elapsed = active != null ? active.elapsedSeconds() : 0.0F;

                BaRenderData.setPlayerState(state, new BaRenderData.PlayerAnimState(
                        seed, hurtTime, deathTime,
                        sprinting, airborne, swimming, inWaterIdle, flying, riding,
                        climbing, climbPhase, climbSpeed,
                        landingSquash, lowHpRatio, bowDraw, attackSwing, forwardInput, strafeInput,
                        lightRight, lightLeft,
                        consuming, consumeDrink, consumeRight, consumeTicks,
                        emote, customId, elapsed
                ));
    }

    private static final class LandState {
        boolean wasAirborne;
        float maxFallVy;
        float squash;
        long lastNanos;
    }

    private static final java.util.Map<java.util.UUID, LandState> LAND_SQUASH_STATE = new java.util.concurrent.ConcurrentHashMap<>();

    private static float landingSquashFor(java.util.UUID id, boolean onGround, float vy) {
        long now = System.nanoTime();
        LandState s = LAND_SQUASH_STATE.computeIfAbsent(id, ignored -> new LandState());
        float dt = s.lastNanos == 0L ? 0.0F : Math.min(0.25F, Math.max(0.0F, (now - s.lastNanos) / 1.0e9F));
        s.lastNanos = now;
        float decay = (float) Math.exp(-6.5 * dt);
        if (!onGround) {
            s.wasAirborne = true;
            if (vy < s.maxFallVy) {
                s.maxFallVy = vy;
            }
            s.squash *= decay;
            return s.squash;
        }
        if (s.wasAirborne) {
            if (s.maxFallVy < -0.25F) {
                s.squash = Math.min(1.0F, (-s.maxFallVy - 0.20F) * 1.4F);
            }
            s.wasAirborne = false;
            s.maxFallVy = 0.0F;
        } else {
            s.squash *= decay;
            if (s.squash < 0.02F) {
                s.squash = 0.0F;
            }
        }
        return s.squash;
    }

    private static boolean isLight(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.REDSTONE_TORCH)
                || stack.is(Items.LANTERN) || stack.is(Items.SOUL_LANTERN)) {
            return true;
        }
        return stack.has(DataComponents.BLOCK_STATE) && stack.getHoverName().getString().toLowerCase().contains("lantern");
    }

    private static void onClientTick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        EmoteState.Active active = EmoteState.clientEmote(mc.player.getUUID());
        if (active == null) {
            return;
        }
        if (active.cancelOnMove()) {
            boolean moving = mc.options.keyUp.isDown()
                    || mc.options.keyDown.isDown()
                    || mc.options.keyLeft.isDown()
                    || mc.options.keyRight.isDown()
                    || mc.options.keyJump.isDown()
                    || mc.player.isShiftKeyDown();
            if (moving && active.elapsedSeconds() > 0.35F) {
                EmoteState.setClientEmote(mc.player.getUUID(), null);
                BarelyCorePayloads.sendToServer(new EmotePayloads.RequestEmote(""));
            }
        }
    }
}
