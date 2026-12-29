package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.neoforged.bus.api.IEventBus; // core-bypass: RegisterRenderStateModifiersEvent lives on the mod event bus
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry(IEventBus modBus) {
        BaConfig.register();
        CustomEmoteLoader.reload();
        EmotePayloads.register();
        EmoteCommand.register();
        BarelyCoreEvents.playerJoin(player -> {
            EmotePayloads.syncClipsToPlayer(player);
            EmoteState.allServerEmotes().forEach((id, active) -> {
                if (active.looping() || active.elapsedSeconds() < active.durationSeconds()) {
                    com.itmecasey.barelycore.api.network.BarelyCorePayloads.sendToPlayer(
                            player,
                            new EmotePayloads.SyncEmote(id, active.id())
                    );
                }
            });
        });
        BarelyCoreEvents.playerLeave(player -> EmoteState.clearServer(player.getUUID()));
        BarelyCoreEvents.serverStopping(ignored -> EmoteState.clearAllServer());

        if (FMLEnvironment.getDist().isClient()) {
            try {
                Class.forName("com.itmecasey.barelyanimated.neoforge.client.BaClient")
                        .getMethod("install", IEventBus.class)
                        .invoke(null, modBus);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Failed to initialize Barely Animated client", e);
            }
        }

        if (System.getenv("BA_SHOWCASE") != null) {
            try {
                Class.forName("com.itmecasey.barelyanimated.neoforge.dev.ShowcaseWorld").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("BA_SHOWCASE is set but ShowcaseWorld is not in this build (run with -PdevTools)", e);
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
