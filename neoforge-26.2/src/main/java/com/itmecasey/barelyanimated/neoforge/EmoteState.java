package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.EmotePoses;
import com.itmecasey.barelyanimated.KeyframeClip;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Tracks active built-in or custom keyframe emotes per player UUID on both server and client. */
public final class EmoteState {
    public record Active(String id, @Nullable Emote builtin, @Nullable KeyframeClip custom, long startNanos) {
        public float elapsedSeconds() {
            return Math.max(0.0F, (System.nanoTime() - startNanos) / 1.0e9F);
        }

        public boolean looping() {
            return builtin != null ? builtin.looping() : (custom != null && custom.looping());
        }

        public boolean cancelOnMove() {
            return builtin != null ? builtin.cancelOnMove() : (custom != null && custom.cancelOnMove());
        }

        public float durationSeconds() {
            return builtin != null ? builtin.durationSeconds() : (custom != null ? custom.durationSeconds() : 0.0F);
        }

        public boolean isSleep() {
            return builtin == Emote.SLEEP;
        }

        public EmotePoses.Pose sample() {
            float elapsed = elapsedSeconds();
            if (builtin != null) {
                return EmotePoses.sample(builtin, elapsed);
            }
            if (custom != null) {
                return custom.sample(elapsed);
            }
            return EmotePoses.Pose.ZERO;
        }
    }

    private static final Map<UUID, Active> SERVER = new ConcurrentHashMap<>();
    private static final Map<UUID, Active> CLIENT = new ConcurrentHashMap<>();

    private EmoteState() {
    }

    public static @Nullable Active resolve(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        Emote builtin = Emote.byId(rawId).orElse(null);
        if (builtin != null) {
            return new Active(builtin.id(), builtin, null, System.nanoTime());
        }
        KeyframeClip custom = CustomEmoteRegistry.get(rawId).orElse(null);
        if (custom != null) {
            return new Active(custom.id(), null, custom, System.nanoTime());
        }
        return null;
    }

    public static void setServerEmote(ServerPlayer player, @Nullable Emote emote) {
        setServerEmoteById(player, emote == null ? null : emote.id());
    }

    public static boolean setServerEmoteById(ServerPlayer player, @Nullable String id) {
        if (id == null || id.isBlank()) {
            SERVER.remove(player.getUUID());
            return true;
        }
        Active active = resolve(id);
        if (active == null) {
            return false;
        }
        SERVER.put(player.getUUID(), active);
        return true;
    }

    public static @Nullable Active serverEmote(UUID playerId) {
        return SERVER.get(playerId);
    }

    public static void clearServer(UUID playerId) {
        SERVER.remove(playerId);
    }

    public static void clearAllServer() {
        SERVER.clear();
    }

    public static Map<UUID, Active> allServerEmotes() {
        return SERVER;
    }

    public static void setClientEmote(UUID playerId, @Nullable Emote emote) {
        setClientEmoteById(playerId, emote == null ? null : emote.id());
    }

    public static void setClientEmoteById(UUID playerId, @Nullable String id) {
        if (id == null || id.isBlank()) {
            CLIENT.remove(playerId);
            return;
        }
        Active prev = CLIENT.get(playerId);
        if (prev != null && prev.id().equalsIgnoreCase(id) && prev.elapsedSeconds() < 0.5F) {
            return;
        }
        Active active = resolve(id);
        if (active != null) {
            CLIENT.put(playerId, active);
        }
    }

    public static @Nullable Active clientEmote(UUID playerId) {
        Active active = CLIENT.get(playerId);
        if (active == null) {
            return null;
        }
        if (!active.looping() && active.elapsedSeconds() >= active.durationSeconds()) {
            CLIENT.remove(playerId);
            return null;
        }
        return active;
    }

    public static void clearAllClient() {
        CLIENT.clear();
    }
}
