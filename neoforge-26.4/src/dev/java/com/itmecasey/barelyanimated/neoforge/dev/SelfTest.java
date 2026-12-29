package com.itmecasey.barelyanimated.neoforge.dev;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import net.minecraft.server.MinecraftServer;

/** Headless self test: runs on a real server at startup, prints SELFTEST lines and stops the server. */
public final class SelfTest {
    private static int failures;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(SelfTest::run);
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void run(MinecraftServer server) {
        failures = 0;
        try {
            check("server started with " + ModInfo.ID + " loaded", server.overworld() != null);
            check("12 emotes registered", Emote.values().length == 12);
            check("barelycore config entries registered", !BarelyCoreConfigs.entries(ModInfo.ID).isEmpty());
            check("/emote command registered", server.getCommands().parseBox().parse("emote stop", net.minecraft.commands.ParseContext.of(server.createCommandSourceStack())) != null);
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }
}
