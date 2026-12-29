package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.KeyframeClip;
import com.itmecasey.barelyanimated.KeyframeJson;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Loads custom JSON keyframe emotes from {@code config/barelyanimated/emotes/} and caches bounded raw JSON for sync. */
public final class CustomEmoteLoader {
    public static final int MAX_SYNC_CLIPS = 64;
    public static final int MAX_CLIP_JSON_CHARS = 32767;

    private static volatile List<String> RAW_CLIPS = List.of();

    private CustomEmoteLoader() {
    }

    public static Path emotesDir() {
        return BarelyCoreMods.gameDir().resolve("config").resolve(ModInfo.ID).resolve("emotes");
    }

    public static List<String> rawClips() {
        return RAW_CLIPS;
    }

    public static int reload() {
        CustomEmoteRegistry.clear();
        List<String> synced = new ArrayList<>();
        Path dir = emotesDir();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
            RAW_CLIPS = List.of();
            return 0;
        }
        int loaded = 0;
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.toList()) {
                if (!Files.isRegularFile(file) || !file.getFileName().toString().endsWith(".json")) {
                    continue;
                }
                try {
                    String json = Files.readString(file, StandardCharsets.UTF_8);
                    if (synced.size() >= MAX_SYNC_CLIPS || json.length() > MAX_CLIP_JSON_CHARS) {
                        System.err.println("[BarelyAnimated] Skipping emote " + file.getFileName() + " (exceeds sync limit)");
                        continue;
                    }
                    KeyframeClip clip = KeyframeJson.parse(json);
                    CustomEmoteRegistry.register(clip);
                    synced.add(json);
                    loaded++;
                } catch (Exception e) {
                    System.err.println("[BarelyAnimated] Failed to load emote " + file.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (IOException ignored) {
        }
        RAW_CLIPS = List.copyOf(synced);
        return loaded;
    }
}
