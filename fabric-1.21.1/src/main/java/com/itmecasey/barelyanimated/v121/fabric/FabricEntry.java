package com.itmecasey.barelyanimated.v121.fabric;

import com.itmecasey.barelyanimated.v121.BaConfig;
import com.itmecasey.barelyanimated.v121.CustomEmoteLoader;
import com.itmecasey.barelyanimated.v121.EmoteCommand;
import com.itmecasey.barelyanimated.v121.EmotePayloads;
import com.itmecasey.barelyanimated.v121.EmoteState;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import net.fabricmc.api.ModInitializer;

public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        BaConfig.register();
        CustomEmoteLoader.reload();
        EmotePayloads.register();
        EmoteCommand.register();
        BarelyCoreEvents.playerJoin(player -> {
            EmotePayloads.syncClipsToPlayer(player);
            EmoteState.allServerEmotes().forEach((id, active) -> {
                if (active.looping() || active.elapsedSeconds() < active.durationSeconds()) {
                    BarelyCorePayloads.sendToPlayer(player, new EmotePayloads.SyncEmote(id, active.id()));
                }
            });
        });
        BarelyCoreEvents.playerLeave(player -> EmoteState.clearServer(player.getUUID()));
        BarelyCoreEvents.serverStopping(ignored -> EmoteState.clearAllServer());

        if (System.getenv("MOD_SELFTEST") != null) {
            try { Class.forName("com.itmecasey.barelyanimated.v121.dev.SelfTest").getMethod("install").invoke(null); }
            catch (ReflectiveOperationException e) { throw new IllegalStateException("MOD_SELFTEST set but SelfTest missing (-PdevTools)", e); }
        }
    }
}