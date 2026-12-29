package com.itmecasey.barelyanimated.neoforge.client;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.KeyframeClip;
import com.itmecasey.barelyanimated.neoforge.EmotePayloads;
import com.itmecasey.barelyanimated.neoforge.EmoteState;
import com.itmecasey.barelycore.api.client.MouseKeys;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * Radial picker for all built-in emotes plus any loaded custom JSON/Mixamo/Roblox emotes,
 * styled in the ItMeCasey dark-slate + cyan palette.
 */
// core-bypass: radial emote wheel overlay with custom circular layout
public final class EmoteWheelScreen extends Screen {
    private record Entry(String id, String label) {
    }

    private static final int BG_DIM = 0x7008070F;
    private static final int SLOT_BG = 0xD8181626;
    private static final int SLOT_HOVER = 0xF01F3242;
    private static final int BORDER = 0xFF3A3360;
    private static final int ACCENT = 0xFF2EC4D6;
    private static final int TEXT = 0xFFF4F2FF;
    private static final int MUTED = 0xFFA9A4C8;

    private static final int PAGE_SIZE = 12;
    private static final int RADIUS = 92;
    private static final int PILL_W = 76;
    private static final int PILL_H = 18;

    private final List<Entry> entries = new ArrayList<>();
    private int page;
    private int hoveredIndex = -1;

    public EmoteWheelScreen() {
        super(Component.literal("Emotes"));
        for (Emote e : Emote.values()) {
            entries.add(new Entry(e.id(), e.displayName()));
        }
        for (KeyframeClip clip : CustomEmoteRegistry.all()) {
            entries.add(new Entry(clip.id(), clip.displayName()));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int pageCount() {
        return Math.max(1, (entries.size() + PAGE_SIZE - 1) / PAGE_SIZE);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int mouseX = g.mouseX();
        int mouseY = g.mouseY();
        g.fill(0, 0, width, height, BG_DIM);

        int cx = width / 2;
        int cy = height / 2;
        int start = page * PAGE_SIZE;
        int end = Math.min(entries.size(), start + PAGE_SIZE);
        int count = Math.max(1, end - start);
        hoveredIndex = -1;

        for (int i = 0; i < end - start; i++) {
            Entry e = entries.get(start + i);
            double angle = (i / (double) count) * Math.PI * 2.0 - Math.PI / 2.0;
            int px = cx + (int) Math.round(Math.cos(angle) * RADIUS) - PILL_W / 2;
            int py = cy + (int) Math.round(Math.sin(angle) * RADIUS) - PILL_H / 2;

            boolean hover = mouseX >= px && mouseX <= px + PILL_W && mouseY >= py && mouseY <= py + PILL_H;
            if (hover) {
                hoveredIndex = start + i;
            }
            int bg = hover ? SLOT_HOVER : SLOT_BG;
            int bd = hover ? ACCENT : BORDER;

            g.fill(px, py, px + PILL_W, py + PILL_H, bg);
            g.fill(px, py, px + PILL_W, py + 1, bd);
            g.fill(px, py + PILL_H - 1, px + PILL_W, py + PILL_H, bd);
            g.fill(px, py, px + 1, py + PILL_H, bd);
            g.fill(px + PILL_W - 1, py, px + PILL_W, py + PILL_H, bd);

            String label = e.label();
            int tw = font.width(label);
            g.text(font, label, px + (PILL_W - tw) / 2, py + 5, hover ? ACCENT : TEXT, false);
        }

        // Center hub: click to stop active emote
        boolean centerHover = Math.hypot(mouseX - cx, mouseY - cy) <= 30.0;
        g.fill(cx - 30, cy - 12, cx + 30, cy + 12, centerHover ? SLOT_HOVER : SLOT_BG);
        g.fill(cx - 30, cy - 12, cx + 30, cy - 11, centerHover ? ACCENT : BORDER);
        g.fill(cx - 30, cy + 11, cx + 30, cy + 12, centerHover ? ACCENT : BORDER);
        g.fill(cx - 30, cy - 12, cx - 29, cy + 12, centerHover ? ACCENT : BORDER);
        g.fill(cx + 29, cy - 12, cx + 30, cy + 12, centerHover ? ACCENT : BORDER);
        String centerText = hoveredIndex >= 0 ? entries.get(hoveredIndex).label() : "Stop";
        g.text(font, centerText, cx - font.width(centerText) / 2, cy - 4, centerHover ? ACCENT : MUTED, false);

        if (pageCount() > 1) {
            String pageText = "Scroll: " + (page + 1) + "/" + pageCount();
            g.text(font, pageText, cx - font.width(pageText) / 2, cy + 18, MUTED, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pageCount() > 1 && scrollY != 0.0) {
            int dir = scrollY > 0 ? -1 : 1;
            page = Math.floorMod(page + dir, pageCount());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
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

        int start = page * PAGE_SIZE;
        int end = Math.min(entries.size(), start + PAGE_SIZE);
        int count = Math.max(1, end - start);
        for (int i = 0; i < end - start; i++) {
            double angle = (i / (double) count) * Math.PI * 2.0 - Math.PI / 2.0;
            int px = cx + (int) Math.round(Math.cos(angle) * RADIUS) - PILL_W / 2;
            int py = cy + (int) Math.round(Math.sin(angle) * RADIUS) - PILL_H / 2;
            if (mx >= px && mx <= px + PILL_W && my >= py && my <= py + PILL_H) {
                trigger(entries.get(start + i).id());
                onClose();
                return true;
            }
        }
        if (Math.hypot(mx - cx, my - cy) <= 30.0) {
            stop();
            onClose();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    private static void trigger(String id) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        EmoteState.setClientEmoteById(mc.player.getUUID(), id);
        BarelyCorePayloads.sendToServer(new EmotePayloads.RequestEmote(id));
    }

    private static void stop() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        EmoteState.setClientEmoteById(mc.player.getUUID(), null);
        BarelyCorePayloads.sendToServer(new EmotePayloads.RequestEmote(""));
    }
}
