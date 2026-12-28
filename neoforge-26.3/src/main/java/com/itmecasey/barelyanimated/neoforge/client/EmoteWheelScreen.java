package com.itmecasey.barelyanimated.neoforge.client;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.neoforge.EmotePayloads;
import com.itmecasey.barelyanimated.neoforge.EmoteState;
import com.itmecasey.barelycore.api.client.MouseKeys;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Radial picker for all 12 Barely Animated emotes, styled in the ItMeCasey dark-slate + cyan palette.
 */
// core-bypass: radial emote wheel overlay with custom circular layout
public final class EmoteWheelScreen extends Screen {
    private static final int BG_DIM = 0x7008070F;
    private static final int SLOT_BG = 0xD8181626;
    private static final int SLOT_HOVER = 0xF01F3242;
    private static final int BORDER = 0xFF3A3360;
    private static final int ACCENT = 0xFF2EC4D6;
    private static final int TEXT = 0xFFF4F2FF;
    private static final int MUTED = 0xFFA9A4C8;

    private static final Emote[] EMOTES = Emote.values();
    private static final int RADIUS = 92;
    private static final int PILL_W = 70;
    private static final int PILL_H = 18;

    private int hoveredIndex = -1;

    public EmoteWheelScreen() {
        super(Component.literal("Emotes"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, BG_DIM);

        int cx = width / 2;
        int cy = height / 2;
        hoveredIndex = -1;

        for (int i = 0; i < EMOTES.length; i++) {
            double angle = (i / (double) EMOTES.length) * Math.PI * 2.0 - Math.PI / 2.0;
            int px = cx + (int) Math.round(Math.cos(angle) * RADIUS) - PILL_W / 2;
            int py = cy + (int) Math.round(Math.sin(angle) * RADIUS) - PILL_H / 2;

            boolean hover = mouseX >= px && mouseX <= px + PILL_W && mouseY >= py && mouseY <= py + PILL_H;
            if (hover) {
                hoveredIndex = i;
            }
            int bg = hover ? SLOT_HOVER : SLOT_BG;
            int bd = hover ? ACCENT : BORDER;

            g.fill(px, py, px + PILL_W, py + PILL_H, bg);
            g.fill(px, py, px + PILL_W, py + 1, bd);
            g.fill(px, py + PILL_H - 1, px + PILL_W, py + PILL_H, bd);
            g.fill(px, py, px + 1, py + PILL_H, bd);
            g.fill(px + PILL_W - 1, py, px + PILL_W, py + PILL_H, bd);

            String label = EMOTES[i].displayName();
            int tw = font.width(label);
            g.text(font, label, px + (PILL_W - tw) / 2, py + 5, hover ? ACCENT : TEXT, false);
        }

        // Center hub: click to stop active emote
        boolean centerHover = Math.hypot(mouseX - cx, mouseY - cy) <= 28.0;
        g.fill(cx - 28, cy - 12, cx + 28, cy + 12, centerHover ? SLOT_HOVER : SLOT_BG);
        g.fill(cx - 28, cy - 12, cx + 28, cy - 11, centerHover ? ACCENT : BORDER);
        g.fill(cx - 28, cy + 11, cx + 28, cy + 12, centerHover ? ACCENT : BORDER);
        g.fill(cx - 28, cy - 12, cx - 27, cy + 12, centerHover ? ACCENT : BORDER);
        g.fill(cx + 27, cy - 12, cx + 28, cy + 12, centerHover ? ACCENT : BORDER);
        String centerText = hoveredIndex >= 0 ? EMOTES[hoveredIndex].displayName() : "Stop";
        g.text(font, centerText, cx - font.width(centerText) / 2, cy - 4, centerHover ? ACCENT : MUTED, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!MouseKeys.isLeft(event.button())) {
            return super.mouseClicked(event, doubleClick);
        }
        int cx = width / 2;
        int cy = height / 2;
        double mx = event.x();
        double my = event.y();

        for (int i = 0; i < EMOTES.length; i++) {
            double angle = (i / (double) EMOTES.length) * Math.PI * 2.0 - Math.PI / 2.0;
            int px = cx + (int) Math.round(Math.cos(angle) * RADIUS) - PILL_W / 2;
            int py = cy + (int) Math.round(Math.sin(angle) * RADIUS) - PILL_H / 2;
            if (mx >= px && mx <= px + PILL_W && my >= py && my <= py + PILL_H) {
                trigger(EMOTES[i]);
                onClose();
                return true;
            }
        }
        if (Math.hypot(mx - cx, my - cy) <= 28.0) {
            stop();
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static void trigger(Emote emote) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        EmoteState.setClientEmote(mc.player.getUUID(), emote);
        BarelyCorePayloads.sendToServer(new EmotePayloads.RequestEmote(emote.id()));
    }

    private static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        EmoteState.setClientEmote(mc.player.getUUID(), null);
        BarelyCorePayloads.sendToServer(new EmotePayloads.RequestEmote(""));
    }
}
