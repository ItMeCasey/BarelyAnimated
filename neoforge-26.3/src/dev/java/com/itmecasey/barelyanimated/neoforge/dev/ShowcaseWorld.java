package com.itmecasey.barelyanimated.neoforge.dev;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * Dev-only showcase world builder (only compiled with -PdevTools and enabled when BA_SHOWCASE is set).
 * Automatically creates/opens a flat creative world on TitleScreen, builds the plaza, and equips the hotbar.
 */
public final class ShowcaseWorld {
    private static final String WORLD_ID = "BarelyAnimatedShowcase";
    private static boolean autoOpened;
    private static boolean built;

    private ShowcaseWorld() {
    }

    public static void install() {
        BarelyCoreEvents.playerJoin(ShowcaseWorld::onJoin);
        if (FMLEnvironment.getDist().isClient()) {
            BarelyCoreClient.tick(ShowcaseWorld::onClientTick);
        }
    }

    private static void onClientTick(Minecraft mc) {
        if (autoOpened || mc.level != null) {
            return;
        }
        if (!(mc.gui.screen() instanceof TitleScreen)) {
            return;
        }
        autoOpened = true;
        Path worldDir = mc.gameDirectory.toPath().resolve("saves").resolve(WORLD_ID);
        if (Files.isDirectory(worldDir)) {
            mc.createWorldOpenFlows().openWorld(WORLD_ID, () -> {});
        } else {
            LevelSettings settings = new LevelSettings(
                    "Barely Animated Showcase",
                    GameType.CREATIVE,
                    new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false),
                    true,
                    WorldDataConfiguration.DEFAULT
            );
            mc.createWorldOpenFlows().createFreshLevel(
                    WORLD_ID,
                    settings,
                    new WorldOptions(0L, false, false),
                    registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                            .getOrThrow(WorldPresets.FLAT)
                            .value()
                            .createWorldDimensions(),
                    mc.gui.screen()
            );
        }
    }

    private static void onJoin(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) {
            return;
        }
        ServerLevel level = player.level();
        CommandSourceStack src = server.createCommandSourceStack().withSuppressedOutput();
        if (!built && !level.getBlockState(new BlockPos(-8, -59, -9)).is(Blocks.STONE_BRICKS)) {
            built = true;
            buildPlaza(server, src);
        }
        equipPlayer(server, src, player);
    }

    private static void buildPlaza(MinecraftServer server, CommandSourceStack src) {
        cmd(server, src, "time set noon");
        cmd(server, src, "weather clear");
        cmd(server, src, "difficulty normal");
        cmd(server, src, "fill -18 -60 -40 24 -60 6 minecraft:smooth_stone");
        cmd(server, src, "fill -18 -59 -40 24 -46 6 minecraft:air");

        // Ladder tower on the left
        cmd(server, src, "fill -8 -59 -10 -7 -48 -9 minecraft:stone_bricks");
        cmd(server, src, "fill -9 -48 -11 -6 -48 -8 minecraft:oak_planks");
        cmd(server, src, "fill -9 -47 -11 -6 -47 -8 minecraft:oak_fence");
        cmd(server, src, "fill -8 -47 -10 -7 -47 -9 minecraft:air");
        for (int y = -59; y <= -48; y++) {
            cmd(server, src, "setblock -8 " + y + " -8 minecraft:ladder[facing=south]");
        }

        // Swimming pool on the right
        cmd(server, src, "fill 5 -63 -12 12 -60 -5 minecraft:quartz_block");
        cmd(server, src, "fill 6 -62 -11 11 -60 -6 minecraft:water");

        // 3 rows of mob pens
        int[] xs = {-15, -10, -5, 0, 5, 10, 15, 20};
        for (int x : xs) {
            int x2 = x + 4;
            cmd(server, src, "fill " + x + " -59 -22 " + x2 + " -59 -17 minecraft:oak_fence");
            cmd(server, src, "fill " + (x + 1) + " -59 -21 " + (x2 - 1) + " -59 -18 minecraft:air");
            cmd(server, src, "fill " + x + " -59 -30 " + x2 + " -59 -25 minecraft:oak_fence");
            cmd(server, src, "fill " + (x + 1) + " -59 -29 " + (x2 - 1) + " -59 -26 minecraft:air");
            cmd(server, src, "fill " + x + " -59 -38 " + x2 + " -59 -33 minecraft:oak_fence");
            cmd(server, src, "fill " + (x + 1) + " -59 -37 " + (x2 - 1) + " -59 -34 minecraft:air");
        }
        cmd(server, src, "fill -15 -56 -22 24 -56 -17 minecraft:stone_brick_slab");

        // Row 1: Humanoids (elbows, knees, head-first stare)
        cmd(server, src, "summon minecraft:zombie -13 -59 -19.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:husk -8 -59 -19.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:drowned -3 -59 -19.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:skeleton 2 -59 -19.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:stray 7 -59 -19.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:wither_skeleton 12 -59 -19.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:piglin 17 -59 -19.5 {PersistenceRequired:1b,IsImmuneToZombification:1b}");
        cmd(server, src, "summon minecraft:zombified_piglin 22 -59 -19.5 {PersistenceRequired:1b}");

        // Row 2: Quadrupeds (breathing, grazing dips, head-first stare, knees)
        cmd(server, src, "summon minecraft:cow -13 -59 -27.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:mooshroom -8 -59 -27.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:pig -3 -59 -27.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:sheep 2 -59 -27.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:goat 7 -59 -27.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:polar_bear 12 -59 -27.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:panda 17 -59 -27.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:turtle 22 -59 -27.5 {PersistenceRequired:1b}");

        // Row 3: Standalone models (wolf, chicken, horse, villager, pillager, iron golem, creeper, spider)
        cmd(server, src, "summon minecraft:wolf -13 -59 -35.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:chicken -8 -59 -35.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:horse -3 -59 -35.5 {PersistenceRequired:1b,Tame:1b}");
        cmd(server, src, "summon minecraft:villager 2 -59 -35.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:pillager 7 -59 -35.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:iron_golem 12 -59 -35.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:creeper 17 -59 -35.5 {PersistenceRequired:1b}");
        cmd(server, src, "summon minecraft:spider 22 -59 -35.5 {PersistenceRequired:1b}");

        cmd(server, src, "setworldspawn 0 -59 0 180");
    }

    private static void equipPlayer(MinecraftServer server, CommandSourceStack src, ServerPlayer player) {
        String name = player.getScoreboardName();
        cmd(server, src, "gamemode creative " + name);
        cmd(server, src, "tp " + name + " 0 -59 0 180 0");
        cmd(server, src, "item replace entity " + name + " hotbar.0 with minecraft:iron_sword");
        cmd(server, src, "item replace entity " + name + " hotbar.1 with minecraft:torch 64");
        cmd(server, src, "item replace entity " + name + " hotbar.2 with minecraft:lantern 16");
        cmd(server, src, "item replace entity " + name + " hotbar.3 with minecraft:cooked_beef 64");
        cmd(server, src, "item replace entity " + name + " hotbar.4 with minecraft:milk_bucket");
        cmd(server, src, "item replace entity " + name + " hotbar.5 with minecraft:shield");
    }

    private static void cmd(MinecraftServer server, CommandSourceStack src, String command) {
        server.getCommands().performPrefixedCommand(src, command);
    }
}
