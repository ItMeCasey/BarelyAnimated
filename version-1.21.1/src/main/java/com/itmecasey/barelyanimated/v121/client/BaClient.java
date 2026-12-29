package com.itmecasey.barelyanimated.v121.client;

import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelyanimated.v121.BaConfig;
import com.itmecasey.barelyanimated.v121.EmotePayloads;
import com.itmecasey.barelyanimated.v121.EmoteState;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shared client entry point for Minecraft 1.21.1 (NeoForge, Forge, Fabric). */
public final class BaClient {
    // core-bypass: registered through BarelyCoreClient.keyMapping below
    public static final KeyMapping EMOTE_WHEEL = new KeyMapping(
            "key.barelyanimated.emote_wheel",
            InputConstants.KEY_B,
            "key.categories.barelyanimated"
    );

    private static final class LandState {
        boolean wasAirborne;
        float maxFallVy;
        float squash;
        long lastNanos;
    }

    private static final Map<UUID, LandState> LAND_SQUASH = new ConcurrentHashMap<>();

    private BaClient() {
    }

    public static void install() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.clientLeave(() -> {
            EmoteState.clearAllClient();
            com.itmecasey.barelyanimated.HeadFirstTurn.clear();
            LAND_SQUASH.clear();
        });
        BarelyCoreClient.keyMapping(EMOTE_WHEEL, mc -> {
            if (!BaConfig.emotes.get() || mc.player == null || mc.screen != null) {
                return;
            }
            mc.setScreen(new EmoteWheelScreen());
        });
        BarelyCoreClient.tick(BaClient::onClientTick);
    }

    public static float landingSquashFor(UUID id, boolean onGround, float vy) {
        long now = System.nanoTime();
        LandState s = LAND_SQUASH.computeIfAbsent(id, ignored -> new LandState());
        float dt = s.lastNanos == 0L ? 0.0F : Math.min(0.25F, Math.max(0.0F, (now - s.lastNanos) / 1.0e9F));
        s.lastNanos = now;
        float decay = (float) Math.exp(-6.5 * dt);
        if (!onGround) {
            s.wasAirborne = true;
            if (vy < s.maxFallVy) {
                s.maxFallVy = vy;
            }
            s.squash *= decay;
        } else {
            if (s.wasAirborne && s.maxFallVy < -0.22F) {
                s.squash = Math.min(1.0F, (-s.maxFallVy - 0.15F) * 1.4F);
            }
            s.wasAirborne = false;
            s.maxFallVy = 0.0F;
            s.squash *= decay;
        }
        return s.squash;
    }

    public static boolean isLight(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        return stack.is(Items.TORCH) || stack.is(Items.SOUL_TORCH) || stack.is(Items.REDSTONE_TORCH)
                || stack.is(Items.LANTERN) || stack.is(Items.SOUL_LANTERN);
    }

    private static void onClientTick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        EmoteState.Active active = EmoteState.clientEmote(mc.player.getUUID());
        if (active == null) {
            return;
        }
        float elapsed = active.elapsedSeconds();
        if (!active.looping() && elapsed >= active.durationSeconds()) {
            EmoteState.setClientEmoteById(mc.player.getUUID(), null);
            return;
        }
        if (active.cancelOnMove() && elapsed > 0.35F) {
            boolean moving = mc.options.keyUp.isDown()
                    || mc.options.keyDown.isDown()
                    || mc.options.keyLeft.isDown()
                    || mc.options.keyRight.isDown()
                    || mc.options.keyJump.isDown()
                    || mc.options.keyShift.isDown();
            if (moving) {
                EmoteState.setClientEmoteById(mc.player.getUUID(), null);
                BarelyCorePayloads.sendToServer(new EmotePayloads.RequestEmote(""));
            }
        }
    }
}
