package com.itmecasey.barelyanimated.neoforge.client;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.IdleAnim;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelyanimated.neoforge.BaConfig;
import com.itmecasey.barelyanimated.neoforge.EmotePayloads;
import com.itmecasey.barelyanimated.neoforge.EmoteState;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientAvatarEntity;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.IEventBus; // core-bypass: RegisterRenderStateModifiersEvent lives on the mod event bus
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent; // core-bypass: Core has no render state modifier hook
import net.neoforged.neoforge.client.event.RenderHandEvent; // core-bypass: Core has no first-person hand render hook
import net.neoforged.neoforge.client.renderstate.AvatarRenderStateModifier; // core-bypass: Core has no render state modifier hook
import net.neoforged.neoforge.common.NeoForge; // core-bypass: Core has no first-person hand render hook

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

    public static void install(IEventBus modBus) {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.clientLeave(() -> {
            EmoteState.clearAllClient();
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
        // core-bypass: Core has no first-person hand render hook
        NeoForge.EVENT_BUS.addListener(BaClient::onRenderHand);
        // core-bypass: Core has no avatar render state modifier hook
        modBus.addListener(RegisterRenderStateModifiersEvent.class, event -> event.registerAvatarEntityModifier(new AvatarRenderStateModifier() {
            @Override
            public <T extends Avatar & ClientAvatarEntity> void accept(T avatar, AvatarRenderState state) {
                float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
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
                float attackSwing = avatar.getAttackAnim(partial);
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

                state.setRenderData(BaRenderData.PLAYER_STATE, new BaRenderData.PlayerAnimState(
                        seed, hurtTime, deathTime,
                        sprinting, airborne, swimming, inWaterIdle, flying, riding,
                        climbing, climbPhase, climbSpeed,
                        landingSquash, lowHpRatio, bowDraw, attackSwing, forwardInput, strafeInput,
                        lightRight, lightLeft,
                        consuming, consumeDrink, consumeRight, consumeTicks,
                        emote, customId, elapsed
                ));
            }
        }));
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

    private static void onRenderHand(RenderHandEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND
                && BaConfig.emotes.get()
                && EmoteState.clientEmote(mc.player.getUUID()) != null) {
            event.setCanceled(true);
            return;
        }
        if (!BaConfig.firstPersonPolish.get()) {
            return;
        }
        float intensity = BaConfig.intensityFactor();
        if (intensity <= 0.001F) {
            return;
        }
        float move = Mth.clamp((float) Math.hypot(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().z) * 7.0F, 0.0F, 1.0F);
        double timeSec = (mc.player.tickCount + event.getPartialTick()) / 20.0;
        IdleAnim.Offsets idle = IdleAnim.sample(timeSec, move, mc.player.isCrouching(), mc.player.isUsingItem());
        if (idle == IdleAnim.Offsets.ZERO) {
            return;
        }
        PoseStack ps = event.getPoseStack();
        ps.translate(idle.fpBobX() * intensity, idle.fpBobY() * intensity, 0.0F);
        ps.mulPose(Axis.ZP.rotationDegrees(idle.fpRoll() * intensity));
    }
}
