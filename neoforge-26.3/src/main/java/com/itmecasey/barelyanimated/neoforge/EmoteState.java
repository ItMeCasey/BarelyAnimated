package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.Emote;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import org.jspecify.annotations.Nullable;

/** Tracks active emotes per player UUID on both server and client. */
public final class EmoteState {
    public record Active(Emote emote, long startNanos) {
        public float elapsedSeconds() {
            return Math.max(0.0F, (System.nanoTime() - startNanos) / 1.0e9F);
        }
    }

    private static final Map<UUID, Active> SERVER = new ConcurrentHashMap<>();
    private static final Map<UUID, Active> CLIENT = new ConcurrentHashMap<>();

    private EmoteState() {
    }

    public static void setServerEmote(ServerPlayer player, @Nullable Emote emote) {
        if (emote == null) {
            SERVER.remove(player.getUUID());
        } else {
            SERVER.put(player.getUUID(), new Active(emote, System.nanoTime()));
        }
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
        if (emote == null) {
            CLIENT.remove(playerId);
        } else {
            CLIENT.put(playerId, new Active(emote, System.nanoTime()));
        }
    }

    public static @Nullable Active clientEmote(UUID playerId) {
        Active active = CLIENT.get(playerId);
        if (active == null) {
            return null;
        }
        if (!active.emote().looping() && active.elapsedSeconds() >= active.emote().durationSeconds()) {
            CLIENT.remove(playerId);
            return null;
        }
        return active;
    }

    public static void clearAllClient() {
        CLIENT.clear();
    }
}
