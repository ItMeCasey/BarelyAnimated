package com.itmecasey.barelyanimated.v121.dev;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelyanimated.v121.BaConfig;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.minecraft.server.MinecraftServer;

/** Headless self test run when MOD_SELFTEST is set (only compiled with -PdevTools). */
public final class SelfTest {
    private static int ticks;
    private static boolean ran;
    private static int failures;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverTick(SelfTest::tick);
    }

    private static void tick(MinecraftServer server) {
        if (ran || ++ticks < 10) {
            return;
        }
        ran = true;
        failures = 0;
        try {
            check("server started with " + ModInfo.ID + " loaded", server.overworld() != null);
            check("12 emotes registered", Emote.values().length == 12);
            check("barelycore config entries registered", !BarelyCoreConfigs.entries(ModInfo.ID).isEmpty());
            check("/emote command registered", server.getCommands().getDispatcher().getRoot().getChild("emote") != null);
            check("limbStyle config exists", BaConfig.limbStyle != null);
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }

    private static void check(String label, boolean ok) {
        System.out.println((ok ? "PASS: " : "FAIL: ") + label);
        if (!ok) {
            failures++;
        }
    }
}
