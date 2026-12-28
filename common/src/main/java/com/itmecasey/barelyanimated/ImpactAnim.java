package com.itmecasey.barelyanimated;

/**
 * Pure-Java procedural hit-impact / flinch pose adjustments driven by {@code hurtTime} ({@code 0..10}).
 * Ported from OperatorsTheater so players and mobs react crisply to damage.
 */
public final class ImpactAnim {
    public static final float MAX_HURT_TIME = 10.0F;
    public static final Pose NEUTRAL = new Pose(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

    public record Pose(
            float torsoX,
            float torsoY,
            float headX,
            float headY,
            float leftArmX,
            float leftArmZ,
            float rightArmX,
            float rightArmZ
    ) {
        public boolean isFinite() {
            return Float.isFinite(torsoX) && Float.isFinite(torsoY)
                    && Float.isFinite(headX) && Float.isFinite(headY)
                    && Float.isFinite(leftArmX) && Float.isFinite(leftArmZ)
                    && Float.isFinite(rightArmX) && Float.isFinite(rightArmZ);
        }
    }

    private ImpactAnim() {
    }

    public static Pose sample(int seed, int hurtCycle, float hurtTime) {
        if (!Float.isFinite(hurtTime) || hurtTime <= 0.0F) {
            return NEUTRAL;
        }
        float u = AnimMath.clamp01(hurtTime / MAX_HURT_TIME);
        float env = (float) Math.pow(u, 1.4);
        float dir = (Math.floorMod(seed + hurtCycle, 2) == 0) ? 1.0F : -1.0F;

        return new Pose(
                -0.18F * env,
                0.22F * dir * env,
                -0.30F * env,
                0.26F * dir * env,
                -0.22F * env + 0.14F * dir * env,
                -0.16F * env,
                -0.22F * env - 0.14F * dir * env,
                0.16F * env
        );
    }
}
