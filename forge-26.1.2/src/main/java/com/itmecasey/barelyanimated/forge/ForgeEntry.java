package com.itmecasey.barelyanimated.forge;

import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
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

        if (FMLEnvironment.dist == Dist.CLIENT) {
            try {
                Class.forName("com.itmecasey.barelyanimated.forge.client.BaClient")
                        .getMethod("install")
                        .invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("Failed to initialize Barely Animated client", e);
            }
        }

        if (System.getenv("MOD_SELFTEST") != null) {
            try {
                Class.forName("com.itmecasey.barelyanimated.forge.dev.SelfTest").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("MOD_SELFTEST is set but SelfTest is not in this build (run with -PdevTools)", e);
            }
        }
    }
}
