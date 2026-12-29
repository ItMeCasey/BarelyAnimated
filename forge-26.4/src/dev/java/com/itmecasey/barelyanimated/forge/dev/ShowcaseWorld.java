package com.itmecasey.barelyanimated.forge.dev;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.forge.BaConfig;
import com.itmecasey.barelyanimated.forge.EmoteState;
import com.itmecasey.barelyanimated.forge.client.SegmentedLimbs;
import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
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
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

/**
 * Dev-only showcase world builder (only compiled with -PdevTools).
 * When BA_CAPTURE_COMPARE=1 is set on a hidden desktop run, captures Cut (SEGMENTED) vs Bend (SMOOTH_BEND)
 * comparison screenshots for Sit, Cheer, and Wave, then exits cleanly.
 */
public final class ShowcaseWorld {
    private static final String WORLD_ID = "BarelyAnimatedShowcase";
    private static final boolean CAPTURE = System.getenv("BA_CAPTURE_COMPARE") != null;
    private static boolean autoOpened;
    private static boolean built;
    private static int tickCounter;
    private static int stepIndex;

    private record Shot(String name, BaConfig.LimbStyle style, Emote emote, int waitTicks, float camYaw, float bodyYaw, float pitch) {
    }

    private static final Shot[] SHOTS = {
            new Shot("cut_sit.png", BaConfig.LimbStyle.SEGMENTED, Emote.SIT, 70, 180.0F, 115.0F, 14.0F),
            new Shot("bend_sit.png", BaConfig.LimbStyle.SMOOTH_BEND, Emote.SIT, 16, 180.0F, 115.0F, 14.0F),
            new Shot("cut_cheer.png", BaConfig.LimbStyle.SEGMENTED, Emote.CHEER, 16, 180.0F, 130.0F, 8.0F),
            new Shot("bend_cheer.png", BaConfig.LimbStyle.SMOOTH_BEND, Emote.CHEER, 16, 180.0F, 130.0F, 8.0F),
            new Shot("cut_wave.png", BaConfig.LimbStyle.SEGMENTED, Emote.WAVE, 16, 180.0F, 125.0F, 8.0F),
            new Shot("bend_wave.png", BaConfig.LimbStyle.SMOOTH_BEND, Emote.WAVE, 16, 180.0F, 125.0F, 8.0F),
    };

    private ShowcaseWorld() {
    }

    public static void install() {
        BarelyCoreEvents.playerJoin(ShowcaseWorld::onJoin);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            BarelyCoreClient.tick(ShowcaseWorld::onClientTick);
        }
    }

    private static void onClientTick(Minecraft mc) {
        if (!autoOpened && mc.level == null && mc.gui.screen() instanceof TitleScreen) {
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
            return;
        }
        if (!CAPTURE || mc.level == null || mc.player == null) {
            return;
        }
        if (stepIndex >= SHOTS.length) {
            SegmentedLimbs.setDevOverride(null);
            mc.stop();
            return;
        }
        Shot shot = SHOTS[stepIndex];
        if (tickCounter == 0) {
            if (!mc.gui.hud.isHidden()) {
                mc.gui.hud.toggle();
            }
            mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            SegmentedLimbs.setDevOverride(shot.style());
            EmoteState.setClientEmote(mc.player.getUUID(), shot.emote());
        }
        mc.player.setYRot(shot.camYaw());
        mc.player.yRotO = shot.camYaw();
        mc.player.setYBodyRot(shot.bodyYaw());
        mc.player.yBodyRotO = shot.bodyYaw();
        mc.player.setYHeadRot(shot.bodyYaw());
        mc.player.yHeadRotO = shot.bodyYaw();
        mc.player.setXRot(shot.pitch());
        mc.player.xRotO = shot.pitch();
        tickCounter++;
        if (tickCounter == shot.waitTicks()) {
            Screenshot.grab(mc.gameDirectory, shot.name(), mc.gameRenderer.mainRenderTarget(), 1, msg -> {});
            System.out.println("[BarelyAnimated] CAPTURED " + shot.name());
            stepIndex++;
            tickCounter = 0;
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
        cmd(server, src, "setworldspawn 0 -59 0 180");
    }

    private static void equipPlayer(MinecraftServer server, CommandSourceStack src, ServerPlayer player) {
        String name = player.getScoreboardName();
        cmd(server, src, "gamemode creative " + name);
        cmd(server, src, "tp " + name + " 0 -59 0 180 0");
    }

    private static void cmd(MinecraftServer server, CommandSourceStack src, String command) {
        server.getCommands().performPrefixedCommand(src, command);
    }
}
