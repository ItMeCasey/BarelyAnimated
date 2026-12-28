package com.itmecasey.barelyanimated;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Thread-safe registry for custom JSON keyframe emotes (loaded from config or Mixamo exports). */
public final class CustomEmoteRegistry {
    private static final Map<String, KeyframeClip> CLIPS = new ConcurrentHashMap<>();

    private CustomEmoteRegistry() {
    }

    public static void clear() {
        CLIPS.clear();
    }

    public static void register(KeyframeClip clip) {
        if (clip == null || clip.id().isBlank()) {
            return;
        }
        CLIPS.put(clip.id(), clip);
    }

    public static Optional<KeyframeClip> get(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(CLIPS.get(id.trim().toLowerCase()));
    }

    public static Collection<KeyframeClip> all() {
        return Collections.unmodifiableCollection(CLIPS.values());
    }

    public static Set<String> ids() {
        return Collections.unmodifiableSet(CLIPS.keySet());
    }
}
