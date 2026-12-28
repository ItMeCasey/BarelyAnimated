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
import java.util.stream.Stream;

/** Loads custom JSON keyframe emotes from {@code config/barelyanimated/emotes/}. */
public final class CustomEmoteLoader {
    private CustomEmoteLoader() {
    }

    public static Path emotesDir() {
        return BarelyCoreMods.gameDir().resolve("config").resolve(ModInfo.ID).resolve("emotes");
    }

    public static int reload() {
        CustomEmoteRegistry.clear();
        Path dir = emotesDir();
        try {
            Files.createDirectories(dir);
        } catch (IOException e) {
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
                    KeyframeClip clip = KeyframeJson.parse(json);
                    CustomEmoteRegistry.register(clip);
                    loaded++;
                } catch (Exception e) {
                    System.err.println("[BarelyAnimated] Failed to load emote " + file.getFileName() + ": " + e.getMessage());
                }
            }
        } catch (IOException ignored) {
        }
        return loaded;
    }
}
