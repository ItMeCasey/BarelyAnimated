package com.itmecasey.barelyanimated;

/**
 * Pure-Java procedural layering offsets for vanilla biped, quadruped, and standalone creature models.
 * Adds subtle breathing, stride bounce, head look smoothing, hurt recoil, grazing dips, and tail wag.
 */
public final class MobAnimMath {
    public record Offsets(
            float headPitch,
            float headRoll,
            float bodyPitch,
            float bodyYaw,
            float bodyRoll,
            float bodyBobY,
            float armSwayZ
    ) {
        public static final Offsets ZERO = new Offsets(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

        public boolean isFinite() {
            return Float.isFinite(headPitch) && Float.isFinite(headRoll)
                    && Float.isFinite(bodyPitch) && Float.isFinite(bodyYaw) && Float.isFinite(bodyRoll)
                    && Float.isFinite(bodyBobY) && Float.isFinite(armSwayZ);
        }
    }

    private MobAnimMath() {
    }

    public static Offsets sampleBiped(float ageInTicks, float walkPos, float walkSpeed, float hurtTime, int seed) {
        float t = AnimMath.finite(ageInTicks) / 20.0F;
        float speed = AnimMath.clamp(walkSpeed, 0.0F, 1.5F);
        float walkW = Math.min(1.0F, speed);
        float idleW = AnimMath.smoothStep(1.0F - walkW);
        float phaseOffset = (Math.floorMod(seed, 97) / 97.0F) * AnimMath.TWO_PI;

        float breath = AnimMath.sin(t * 2.0F + phaseOffset);
        float bounce = Math.abs(AnimMath.sin(walkPos));
        float flinch = hurtTime > 0.0F ? (float) Math.pow(AnimMath.clamp01(hurtTime / 10.0F), 1.4) : 0.0F;

        return new Offsets(
                breath * 0.025F * idleW - 0.24F * flinch,
                AnimMath.sin(t * 0.85F + phaseOffset) * 0.032F * idleW,
                breath * 0.022F * idleW + 0.06F * walkW - 0.16F * flinch,
                AnimMath.sin(walkPos) * 0.055F * walkW,
                AnimMath.cos(walkPos) * 0.025F * walkW,
                -0.35F * bounce * walkW + breath * 0.08F * idleW,
                breath * 0.035F * idleW
        );
    }

    public static Offsets sampleQuadruped(float ageInTicks, float walkPos, float walkSpeed, float hurtTime, int seed) {
        float t = AnimMath.finite(ageInTicks) / 20.0F;
        float speed = AnimMath.clamp(walkSpeed, 0.0F, 1.5F);
        float walkW = Math.min(1.0F, speed);
        float idleW = AnimMath.smoothStep(1.0F - walkW);
        float phaseOffset = (Math.floorMod(seed, 89) / 89.0F) * AnimMath.TWO_PI;

        float breath = AnimMath.sin(t * 2.1F + phaseOffset);
        float sway = AnimMath.sin(t * 0.95F + phaseOffset);
        float bounce = Math.abs(AnimMath.sin(walkPos));
        float flinch = hurtTime > 0.0F ? (float) Math.pow(AnimMath.clamp01(hurtTime / 10.0F), 1.4) : 0.0F;

        return new Offsets(
                breath * 0.10F * idleW + AnimMath.cos(walkPos) * 0.08F * walkW - 0.32F * flinch,
                sway * 0.14F * idleW + AnimMath.sin(walkPos) * 0.06F * walkW,
                breath * 0.055F * idleW + AnimMath.cos(walkPos) * 0.06F * walkW - 0.18F * flinch,
                AnimMath.sin(walkPos * 0.5F) * 0.065F * walkW,
                AnimMath.sin(walkPos) * 0.09F * walkW + sway * 0.035F * idleW,
                -0.85F * bounce * walkW + breath * 0.32F * idleW,
                0.0F
        );
    }

    public static Offsets sampleStandalone(float ageInTicks, float walkPos, float walkSpeed, float hurtTime, int seed) {
        float t = AnimMath.finite(ageInTicks) / 20.0F;
        float speed = AnimMath.clamp(walkSpeed, 0.0F, 1.5F);
        float walkW = Math.min(1.0F, speed);
        float idleW = AnimMath.smoothStep(1.0F - walkW);
        float phaseOffset = (Math.floorMod(seed, 73) / 73.0F) * AnimMath.TWO_PI;

        float breath = AnimMath.sin(t * 2.0F + phaseOffset);
        float sway = AnimMath.sin(t * 0.9F + phaseOffset);
        float bounce = Math.abs(AnimMath.sin(walkPos));
        float flinch = hurtTime > 0.0F ? (float) Math.pow(AnimMath.clamp01(hurtTime / 10.0F), 1.4) : 0.0F;

        return new Offsets(
                breath * 0.08F * idleW + AnimMath.cos(walkPos) * 0.05F * walkW - 0.26F * flinch,
                sway * 0.10F * idleW + AnimMath.sin(walkPos) * 0.05F * walkW,
                breath * 0.035F * idleW + 0.05F * walkW - 0.15F * flinch,
                AnimMath.sin(walkPos) * 0.055F * walkW,
                AnimMath.cos(walkPos) * 0.035F * walkW,
                -0.45F * bounce * walkW + breath * 0.14F * idleW,
                breath * 0.04F * idleW
        );
    }

    /** Periodic gentle head-dip grazing offset for passive quadrupeds while standing still. */
    public static float sampleGrazingDip(float ageInTicks, float walkSpeed, int seed) {
        if (walkSpeed > 0.08F) {
            return 0.0F;
        }
        float t = (AnimMath.finite(ageInTicks) / 20.0F) + (Math.floorMod(seed, 53) * 0.7F);
        float cycle = t % 12.0F;
        if (cycle < 8.5F) {
            return 0.0F;
        }
        return AnimMath.pulse(cycle, 8.5F, 12.0F) * 0.62F;
    }

    /** Smooth tail wag angle (radians) for wolves and quadrupeds. */
    public static float sampleTailWag(float ageInTicks, float speed, int seed) {
        float t = AnimMath.finite(ageInTicks) / 20.0F;
        float phase = (Math.floorMod(seed, 31) / 31.0F) * AnimMath.TWO_PI;
        float freq = 3.2F + AnimMath.clamp01(speed) * 4.5F;
        return AnimMath.sin(t * freq + phase) * (0.25F + AnimMath.clamp01(speed) * 0.30F);
    }
}
