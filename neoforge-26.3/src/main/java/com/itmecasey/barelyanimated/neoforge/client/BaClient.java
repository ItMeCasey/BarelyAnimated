package com.itmecasey.barelyanimated.neoforge.client;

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
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderHandEvent; // core-bypass: Core has no first-person hand render hook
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

    public static void install() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.clientLeave(EmoteState::clearAllClient);
        BarelyCoreClient.keyMapping(EMOTE_WHEEL, mc -> {
            if (!BaConfig.emotes.get() || mc.player == null || mc.gui.screen() != null) {
                return;
            }
            mc.gui.setScreen(new EmoteWheelScreen());
        });
        BarelyCoreClient.tick(BaClient::onClientTick);
        // core-bypass: Core has no first-person hand render hook
        NeoForge.EVENT_BUS.addListener(BaClient::onRenderHand);
    }

    private static void onClientTick(Minecraft mc) {
        if (mc.player == null) {
            return;
        }
        EmoteState.Active active = EmoteState.clientEmote(mc.player.getUUID());
        if (active == null) {
            return;
        }
        if (active.emote().cancelOnMove()) {
            double hSpeed = Math.hypot(mc.player.getDeltaMovement().x, mc.player.getDeltaMovement().z);
            if (hSpeed > 0.08 || !mc.player.onGround() || mc.player.isShiftKeyDown()) {
                EmoteState.setClientEmote(mc.player.getUUID(), null);
                BarelyCorePayloads.sendToServer(new EmotePayloads.RequestEmote(""));
            }
        }
    }

    private static void onRenderHand(RenderHandEvent event) {
        if (!BaConfig.firstPersonPolish.get()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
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
        ps.rotateDegrees(Axis.ZP, idle.fpRoll() * intensity);
    }
}
