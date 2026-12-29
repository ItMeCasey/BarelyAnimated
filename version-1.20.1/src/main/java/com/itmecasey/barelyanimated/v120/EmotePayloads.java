package com.itmecasey.barelyanimated.v120;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.KeyframeJson;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Multiplayer emote sync payloads for MC 1.20.1 using Barely Core {@code PayloadCodec}. */
public final class EmotePayloads {
    private static final String PROTOCOL = "1";

    public record RequestEmote(String emoteId) implements BarelyCorePayload {
        public static final PayloadType<RequestEmote> TYPE = new PayloadType<>(ResourceLocation.tryBuild(ModInfo.ID, "request_emote"));
        public static final PayloadCodec<RequestEmote> CODEC = PayloadCodec.of(
                (buf, p) -> buf.writeUtf(p.emoteId(), 32),
                buf -> new RequestEmote(buf.readUtf(32))
        );

        @Override
        public PayloadType<? extends BarelyCorePayload> type() {
            return TYPE;
        }
    }

    public record SyncEmote(UUID playerId, String emoteId) implements BarelyCorePayload {
        public static final PayloadType<SyncEmote> TYPE = new PayloadType<>(ResourceLocation.tryBuild(ModInfo.ID, "sync_emote"));
        public static final PayloadCodec<SyncEmote> CODEC = PayloadCodec.of(
                (buf, p) -> { buf.writeUUID(p.playerId()); buf.writeUtf(p.emoteId(), 32); },
                buf -> new SyncEmote(buf.readUUID(), buf.readUtf(32))
        );

        @Override
        public PayloadType<? extends BarelyCorePayload> type() {
            return TYPE;
        }
    }

    public record SyncCustomClips(List<String> jsonClips) implements BarelyCorePayload {
        public static final PayloadType<SyncCustomClips> TYPE = new PayloadType<>(ResourceLocation.tryBuild(ModInfo.ID, "sync_custom_clips"));
        public static final PayloadCodec<SyncCustomClips> CODEC = PayloadCodec.of(
                (buf, p) -> {
                    int n = Math.min(CustomEmoteLoader.MAX_SYNC_CLIPS, p.jsonClips().size());
                    buf.writeVarInt(n);
                    for (int i = 0; i < n; i++) {
                        buf.writeUtf(p.jsonClips().get(i), CustomEmoteLoader.MAX_CLIP_JSON_CHARS);
                    }
                },
                buf -> {
                    int n = Math.min(CustomEmoteLoader.MAX_SYNC_CLIPS, Math.max(0, buf.readVarInt()));
                    List<String> out = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) {
                        out.add(buf.readUtf(CustomEmoteLoader.MAX_CLIP_JSON_CHARS));
                    }
                    return new SyncCustomClips(out);
                }
        );

        @Override
        public PayloadType<? extends BarelyCorePayload> type() {
            return TYPE;
        }
    }

    private EmotePayloads() {
    }

    public static void register() {
        BarelyCorePayloads.protocolVersion(ModInfo.ID, PROTOCOL);
        BarelyCorePayloads.playToServer(RequestEmote.TYPE, RequestEmote.CODEC, EmotePayloads::handleRequest);
        BarelyCorePayloads.optionalPlayToClient(SyncEmote.TYPE, SyncEmote.CODEC, (p, player) ->
                EmoteState.setClientEmoteById(p.playerId(), p.emoteId().isEmpty() ? null : p.emoteId()));
        BarelyCorePayloads.optionalPlayToClient(SyncCustomClips.TYPE, SyncCustomClips.CODEC, (p, player) -> {
            CustomEmoteRegistry.clear();
            for (String json : p.jsonClips()) {
                try {
                    CustomEmoteRegistry.register(KeyframeJson.parse(json));
                } catch (Exception ignored) {
                }
            }
        });
    }

    private static void handleRequest(RequestEmote payload, ServerPlayer sender) {
        if (!sender.isAlive() || sender.isSpectator()) {
            return;
        }
        String raw = payload.emoteId();
        if (raw == null || raw.isBlank() || "stop".equalsIgnoreCase(raw)) {
            EmoteState.setServerEmoteById(sender, null);
            broadcast(sender, "");
            return;
        }
        if (!EmoteState.setServerEmoteById(sender, raw)) {
            return;
        }
        EmoteState.Active active = EmoteState.serverEmote(sender.getUUID());
        if (active != null) {
            broadcast(sender, active.id());
        }
    }

    public static void broadcast(ServerPlayer sender, String emoteId) {
        MinecraftServer server = sender.getServer();
        if (server != null) {
            BarelyCorePayloads.sendToAll(server, new SyncEmote(sender.getUUID(), emoteId));
        }
    }

    public static void syncClipsToPlayer(ServerPlayer player) {
        BarelyCorePayloads.sendToPlayer(player, new SyncCustomClips(CustomEmoteLoader.rawClips()));
    }

    public static void syncClipsToAll(MinecraftServer server) {
        if (server != null) {
            BarelyCorePayloads.sendToAll(server, new SyncCustomClips(CustomEmoteLoader.rawClips()));
        }
    }
}
