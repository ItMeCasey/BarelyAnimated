package com.itmecasey.barelyanimated;

/**
 * Pure-Java procedural layering offsets for core vanilla biped and quadruped/creature models.
 * Adds subtle breathing, stride bounce, head look smoothing, and hurt recoil without replacing entity meshes.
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

        float headPitch = breath * 0.025F * idleW - 0.24F * flinch;
        float headRoll = AnimMath.sin(t * 0.85F + phaseOffset) * 0.032F * idleW;
        float bodyPitch = breath * 0.022F * idleW + 0.06F * walkW - 0.16F * flinch;
        float bodyYaw = AnimMath.sin(walkPos) * 0.055F * walkW;
        float bodyRoll = AnimMath.cos(walkPos) * 0.025F * walkW;
        float bodyBobY = (-0.35F * bounce * walkW) + (breath * 0.08F * idleW);
        float armSwayZ = breath * 0.035F * idleW;

        return new Offsets(headPitch, headRoll, bodyPitch, bodyYaw, bodyRoll, bodyBobY, armSwayZ);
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

        float headPitch = (breath * 0.10F * idleW) + (AnimMath.cos(walkPos) * 0.08F * walkW) - 0.32F * flinch;
        float headRoll = (sway * 0.14F * idleW) + (AnimMath.sin(walkPos) * 0.06F * walkW);
        float bodyPitch = (breath * 0.055F * idleW) + (AnimMath.cos(walkPos) * 0.06F * walkW) - 0.18F * flinch;
        float bodyYaw = AnimMath.sin(walkPos * 0.5F) * 0.065F * walkW;
        float bodyRoll = (AnimMath.sin(walkPos) * 0.09F * walkW) + (sway * 0.035F * idleW);
        float bodyBobY = (-0.85F * bounce * walkW) + (breath * 0.32F * idleW);

        return new Offsets(headPitch, headRoll, bodyPitch, bodyYaw, bodyRoll, bodyBobY, 0.0F);
    }
}
