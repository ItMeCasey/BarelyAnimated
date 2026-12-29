package com.itmecasey.barelyanimated.v121;

import com.itmecasey.barelyanimated.CustomEmoteRegistry;
import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.KeyframeJson;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
// core-bypass: CustomPacketPayload is required by BarelyCorePayloads
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Multiplayer emote sync payloads routed through Barely Core. */
public final class EmotePayloads {
    private static final String PROTOCOL = "1";

    // core-bypass: CustomPacketPayload is required by BarelyCorePayloads
    public record RequestEmote(String emoteId) implements CustomPacketPayload {
        public static final Type<RequestEmote> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "request_emote"));
        public static final StreamCodec<RegistryFriendlyByteBuf, RequestEmote> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(32), RequestEmote::emoteId,
                RequestEmote::new
        );

        @Override
        // core-bypass: CustomPacketPayload is required by BarelyCorePayloads
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // core-bypass: CustomPacketPayload is required by BarelyCorePayloads
    public record SyncEmote(UUID playerId, String emoteId) implements CustomPacketPayload {
        public static final Type<SyncEmote> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "sync_emote"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncEmote> CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, SyncEmote::playerId,
                ByteBufCodecs.stringUtf8(32), SyncEmote::emoteId,
                SyncEmote::new
        );

        @Override
        // core-bypass: CustomPacketPayload is required by BarelyCorePayloads
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    // core-bypass: CustomPacketPayload is required by BarelyCorePayloads
    public record SyncCustomClips(List<String> jsonClips) implements CustomPacketPayload {
        public static final Type<SyncCustomClips> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "sync_custom_clips"));
        public static final StreamCodec<RegistryFriendlyByteBuf, SyncCustomClips> CODEC = StreamCodec.composite(
                ByteBufCodecs.stringUtf8(CustomEmoteLoader.MAX_CLIP_JSON_CHARS).apply(ByteBufCodecs.list(CustomEmoteLoader.MAX_SYNC_CLIPS)),
                SyncCustomClips::jsonClips,
                SyncCustomClips::new
        );

        @Override
        // core-bypass: CustomPacketPayload is required by BarelyCorePayloads
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    private EmotePayloads() {
    }

    public static void register() {
        BarelyCorePayloads.protocolVersion(ModInfo.ID, PROTOCOL);
        BarelyCorePayloads.playToServer(RequestEmote.TYPE, RequestEmote.CODEC, EmotePayloads::handleRequest);
        BarelyCorePayloads.optionalPlayToClient(SyncEmote.TYPE, SyncEmote.CODEC, EmotePayloads::handleSync);
        BarelyCorePayloads.optionalPlayToClient(SyncCustomClips.TYPE, SyncCustomClips.CODEC, EmotePayloads::handleSyncClips);
    }

    private static void handleRequest(RequestEmote payload, ServerPlayer sender) {
        if (!sender.isAlive() || sender.isSpectator()) {
            return;
        }
        String raw = payload.emoteId() == null ? "" : payload.emoteId();
        if (raw.isBlank()) {
            EmoteState.setServerEmoteById(sender, null);
            broadcast(sender, "");
            return;
        }
        if (EmoteState.setServerEmoteById(sender, raw)) {
            EmoteState.Active active = EmoteState.serverEmote(sender.getUUID());
            if (active != null) {
                broadcast(sender, active.id());
            }
        }
    }

    private static void handleSync(SyncEmote payload, net.minecraft.world.entity.player.Player ignored) {
        String raw = payload.emoteId() == null ? "" : payload.emoteId();
        EmoteState.setClientEmoteById(payload.playerId(), raw.isBlank() ? null : raw);
    }

    private static void handleSyncClips(SyncCustomClips payload, net.minecraft.world.entity.player.Player ignored) {
        CustomEmoteRegistry.clear();
        if (payload.jsonClips() == null) {
            return;
        }
        for (String json : payload.jsonClips()) {
            try {
                CustomEmoteRegistry.register(KeyframeJson.parse(json));
            } catch (Exception ignored2) {
            }
        }
    }

    public static void syncClipsToPlayer(ServerPlayer player) {
        BarelyCorePayloads.sendToPlayer(player, new SyncCustomClips(CustomEmoteLoader.rawClips()));
    }

    public static void syncClipsToAll(net.minecraft.server.MinecraftServer server) {
        if (server == null) {
            return;
        }
        BarelyCorePayloads.sendToAll(server, new SyncCustomClips(CustomEmoteLoader.rawClips()));
    }

    public static void broadcast(ServerPlayer source, String emoteId) {
        if (source.level().getServer() == null) {
            return;
        }
        BarelyCorePayloads.sendToAll(source.level().getServer(), new SyncEmote(source.getUUID(), emoteId));
    }
}
