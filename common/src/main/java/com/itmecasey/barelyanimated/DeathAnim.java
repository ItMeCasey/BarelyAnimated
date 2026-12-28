package com.itmecasey.barelyanimated;

/**
 * Pure-Java procedural death animation poses with 4 deterministic seed-keyed fall variations.
 * Ported from OperatorsTheater for players and biped mobs.
 *
 * <p>Body rotations are in degrees; limb rotations are in radians; {@code bodyDrop} is in blocks.
 */
public final class DeathAnim {
    public static final int VARIANT_COUNT = 4;
    public static final float SETTLE_TICKS = 18.0F;
    public static final Pose NEUTRAL = new Pose(
            0.0F, 0.0F, 0.0F, 0.0F,
            0.0F, 0.0F,
            0.0F, 0.0F, 0.0F, 0.0F,
            0.0F, 0.0F, 0.0F, 0.0F
    );

    public record Pose(
            float bodyPitchDeg,
            float bodyYawDeg,
            float bodyRollDeg,
            float bodyDrop,
            float headX,
            float headY,
            float leftArmX,
            float leftArmZ,
            float rightArmX,
            float rightArmZ,
            float leftLegX,
            float leftLegZ,
            float rightLegX,
            float rightLegZ
    ) {
        public boolean isFinite() {
            return Float.isFinite(bodyPitchDeg) && Float.isFinite(bodyYawDeg)
                    && Float.isFinite(bodyRollDeg) && Float.isFinite(bodyDrop)
                    && Float.isFinite(headX) && Float.isFinite(headY)
                    && Float.isFinite(leftArmX) && Float.isFinite(leftArmZ)
                    && Float.isFinite(rightArmX) && Float.isFinite(rightArmZ)
                    && Float.isFinite(leftLegX) && Float.isFinite(leftLegZ)
                    && Float.isFinite(rightLegX) && Float.isFinite(rightLegZ);
        }
    }

    private DeathAnim() {
    }

    public static int variant(int seed) {
        return Math.floorMod(seed, VARIANT_COUNT);
    }

    public static float progress(float deathTime) {
        if (!Float.isFinite(deathTime) || deathTime <= 0.0F) {
            return 0.0F;
        }
        return AnimMath.clamp01(deathTime / SETTLE_TICKS);
    }

    public static Pose sample(int seed, float progress) {
        if (!Float.isFinite(progress) || progress <= 0.0F) {
            return NEUTRAL;
        }
        float t = AnimMath.clamp01(progress);
        float side = ((seed & 4) == 0) ? 1.0F : -1.0F;
        return switch (variant(seed)) {
            case 0 -> staggerBackCollapse(t, side);
            case 1 -> kneelFaceplant(t, side);
            case 2 -> spinSideFold(t, side);
            default -> heavySnapBack(t, side);
        };
    }

    private static Pose staggerBackCollapse(float t, float side) {
        float recoil = AnimMath.easeOutCubic(AnimMath.sub(t, 0.0F, 0.42F));
        float fall = AnimMath.easeInQuad(AnimMath.sub(t, 0.25F, 1.0F));
        float settle = AnimMath.smoothStep(AnimMath.sub(t, 0.45F, 1.0F));
        return new Pose(
                -16.0F * recoil - 74.0F * fall,
                14.0F * side * recoil,
                6.0F * side * settle,
                -0.10F * recoil - 0.72F * fall,
                -0.38F * recoil + 0.12F * settle, 0.18F * side * recoil,
                -0.85F * recoil + 0.35F * settle, -0.78F * settle - 0.25F * recoil,
                -0.75F * recoil + 0.40F * settle, 0.82F * settle + 0.28F * recoil,
                0.22F * recoil - 0.08F * settle, -0.24F * settle,
                -0.18F * recoil + 0.10F * settle, 0.26F * settle
        );
    }

    private static Pose kneelFaceplant(float t, float side) {
        float kneel = AnimMath.smoothStep(AnimMath.sub(t, 0.0F, 0.32F));
        float pitchPhase = AnimMath.easeInQuad(AnimMath.sub(t, 0.32F, 0.92F));
        float splay = AnimMath.smoothStep(AnimMath.sub(t, 0.65F, 1.0F));
        return new Pose(
                10.0F * kneel + 80.0F * pitchPhase,
                6.0F * side * pitchPhase,
                4.0F * side * splay,
                -0.26F * kneel - 0.56F * pitchPhase,
                0.34F * kneel - 0.58F * pitchPhase, 0.24F * side * splay,
                -0.45F * kneel - 1.15F * pitchPhase, -0.46F * pitchPhase - 0.18F * splay,
                -0.42F * kneel - 1.05F * pitchPhase, 0.52F * pitchPhase + 0.20F * splay,
                0.62F * kneel - 0.52F * pitchPhase, -0.14F * splay,
                0.58F * kneel - 0.48F * pitchPhase, 0.16F * splay
        );
    }

    private static Pose spinSideFold(float t, float side) {
        float twist = AnimMath.easeOutCubic(AnimMath.sub(t, 0.0F, 0.48F));
        float crumple = AnimMath.easeInQuad(AnimMath.sub(t, 0.22F, 1.0F));
        float bend = AnimMath.smoothStep(AnimMath.sub(t, 0.18F, 0.85F));
        return new Pose(
                12.0F * crumple,
                68.0F * side * twist + 16.0F * side * crumple,
                86.0F * side * crumple,
                -0.16F * twist - 0.68F * crumple,
                0.22F * crumple, -0.36F * side * twist,
                -0.62F * twist - 0.22F * crumple, -0.58F * side * crumple - 0.20F * twist,
                -0.55F * twist + 0.28F * crumple, 0.62F * side * crumple + 0.18F * twist,
                0.78F * bend, -0.22F * side * bend,
                0.52F * bend, 0.14F * side * bend
        );
    }

    private static Pose heavySnapBack(float t, float side) {
        float snap = AnimMath.easeOutCubic(AnimMath.sub(t, 0.0F, 0.28F));
        float slump = AnimMath.easeInQuad(AnimMath.sub(t, 0.20F, 0.82F));
        float settle = AnimMath.smoothStep(AnimMath.sub(t, 0.70F, 1.0F));
        return new Pose(
                -34.0F * snap - 56.0F * slump,
                -18.0F * side * snap,
                -10.0F * side * slump,
                -0.06F * snap - 0.78F * slump,
                -0.68F * snap + 0.28F * settle, -0.28F * side * snap,
                -0.95F * snap + 0.72F * slump, -0.62F * slump,
                -0.88F * snap + 0.66F * slump, 0.58F * slump,
                -0.30F * snap + 0.34F * slump, -0.16F * settle,
                0.24F * snap - 0.14F * slump, 0.18F * settle
        );
    }
}
