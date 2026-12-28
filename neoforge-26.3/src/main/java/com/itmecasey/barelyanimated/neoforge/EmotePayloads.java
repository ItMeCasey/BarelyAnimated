package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
// core-bypass: CustomPacketPayload is required by BarelyCorePayloads
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/** Multiplayer emote sync payloads routed through Barely Core. */
public final class EmotePayloads {
    private static final String PROTOCOL = "1";

    // core-bypass: CustomPacketPayload is required by BarelyCorePayloads
    public record RequestEmote(String emoteId) implements CustomPacketPayload {
        public static final Type<RequestEmote> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ModInfo.ID, "request_emote"));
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
        public static final Type<SyncEmote> TYPE = new Type<>(Identifier.fromNamespaceAndPath(ModInfo.ID, "sync_emote"));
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

    private EmotePayloads() {
    }

    public static void register() {
        BarelyCorePayloads.protocolVersion(ModInfo.ID, PROTOCOL);
        BarelyCorePayloads.playToServer(RequestEmote.TYPE, RequestEmote.CODEC, EmotePayloads::handleRequest);
        BarelyCorePayloads.optionalPlayToClient(SyncEmote.TYPE, SyncEmote.CODEC, EmotePayloads::handleSync);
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

    public static void broadcast(ServerPlayer source, String emoteId) {
        if (source.level().getServer() == null) {
            return;
        }
        BarelyCorePayloads.sendToAll(source.level().getServer(), new SyncEmote(source.getUUID(), emoteId));
    }
}
