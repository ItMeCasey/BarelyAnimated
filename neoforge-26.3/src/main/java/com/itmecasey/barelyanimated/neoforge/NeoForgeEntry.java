package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        BaConfig.register();
        EmotePayloads.register();
        EmoteCommand.register();
        BarelyCoreEvents.playerJoin(player -> EmoteState.allServerEmotes().forEach((id, active) -> {
            if (active.emote().looping() || active.elapsedSeconds() < active.emote().durationSeconds()) {
                com.itmecasey.barelycore.api.network.BarelyCorePayloads.sendToPlayer(
                        player,
                        new EmotePayloads.SyncEmote(id, active.emote().id())
                );
            }
        }));
        BarelyCoreEvents.playerLeave(player -> EmoteState.clearServer(player.getUUID()));
        BarelyCoreEvents.serverStopping(ignored -> EmoteState.clearAllServer());

        if (FMLEnvironment.getDist().isClient()) {
            try {
                Class.forName("com.itmecasey.barelyanimated.neoforge.client.BaClient")
                        .getMethod("install")
                        .invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Failed to initialize Barely Animated client", e);
            }
        }

        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.barelyanimated.neoforge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
