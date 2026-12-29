package com.itmecasey.barelyanimated.neoforge;

import com.itmecasey.barelyanimated.ModInfo;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import java.util.function.Supplier;

/** Client-side animation settings managed via Barely Core's native config system. */
public final class BaConfig {
    public enum LimbStyle {
        CLASSIC,
        SEGMENTED,
        SMOOTH_BEND
    }

    public static Supplier<Boolean> playerJoints = () -> true;
    public static Supplier<LimbStyle> limbStyle = () -> LimbStyle.SEGMENTED;
    public static Supplier<Boolean> playerMovement = () -> true;
    public static Supplier<Boolean> firstPersonPolish = () -> true;
    public static Supplier<Boolean> mobAnimations = () -> true;
    public static Supplier<Boolean> flinchAndDeath = () -> true;
    public static Supplier<Boolean> emotes = () -> true;
    public static Supplier<Double> intensity = () -> 1.0;

    private static boolean registered;

    private BaConfig() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        BarelyCoreConfigs.Builder b = BarelyCoreConfigs.builder(
                ModInfo.ID,
                BarelyCoreConfigs.Side.CLIENT,
                ModInfo.ID + "-client.toml"
        );
        b.push("animations");
        playerJoints = b.comment("Split player arms and legs into articulated elbow and knee joints.")
                .translation("config.barelyanimated.playerJoints")
                .define("playerJoints", true);
        limbStyle = b.comment("Limb articulation style: CLASSIC (rigid vanilla), SEGMENTED (cut elbow/knee hinges), or SMOOTH_BEND (experimental bend placeholder; currently uses SEGMENTED).")
                .translation("config.barelyanimated.limbStyle")
                .define("limbStyle", LimbStyle.SEGMENTED);
        playerMovement = b.comment("Enable smoother breathing, stride lean, climbing, torch carry, and consume poses.")
                .translation("config.barelyanimated.playerMovement")
                .define("playerMovement", true);
        firstPersonPolish = b.comment("Enable subtle first-person idle breathing and micro-sway.")
                .translation("config.barelyanimated.firstPersonPolish")
                .define("firstPersonPolish", true);
        mobAnimations = b.comment("Enable procedural breathing, stride bounce, and head smoothing on core mobs.")
                .translation("config.barelyanimated.mobAnimations")
                .define("mobAnimations", true);
        flinchAndDeath = b.comment("Enable hurt flinch recoil and 4 procedural death-fall variations.")
                .translation("config.barelyanimated.flinchAndDeath")
                .define("flinchAndDeath", true);
        emotes = b.comment("Enable player emotes via the radial wheel and /emote command.")
                .translation("config.barelyanimated.emotes")
                .define("emotes", true);
        intensity = b.comment("Overall multiplier for procedural animation strength (0.0 to 1.5).")
                .translation("config.barelyanimated.intensity")
                .define("intensity", 1.0, 0.0, 1.5);
        b.pop();
        b.register();
    }

    public static float intensityFactor() {
        double v = intensity.get();
        if (!Double.isFinite(v)) {
            return 1.0F;
        }
        return (float) Math.max(0.0, Math.min(1.5, v));
    }
}
