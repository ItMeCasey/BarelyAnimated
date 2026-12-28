package com.itmecasey.barelyanimated;

/**
 * Pure-Java elbow and knee bend solver for segmented player limbs.
 * Angles are in radians in Minecraft model space:
 * <ul>
 *   <li>Negative {@code xRot} on a forearm bends the elbow forward/upward toward the chest.</li>
 *   <li>Positive {@code xRot} on a shin bends the knee backward (calf toward thigh).</li>
 * </ul>
 */
public final class JointSolver {
    public record Angles(
            float rightElbowX,
            float rightElbowY,
            float rightElbowZ,
            float leftElbowX,
            float leftElbowY,
            float leftElbowZ,
            float rightKneeX,
            float leftKneeX
    ) {
        public static final Angles ZERO = new Angles(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

        public Angles scale(float factor) {
            float f = AnimMath.clamp(factor, 0.0F, 2.0F);
            return new Angles(
                    rightElbowX * f, rightElbowY * f, rightElbowZ * f,
                    leftElbowX * f, leftElbowY * f, leftElbowZ * f,
                    rightKneeX * f, leftKneeX * f
            );
        }

        public Angles add(Angles other) {
            if (other == null) {
                return this;
            }
            return new Angles(
                    AnimMath.clamp(rightElbowX + other.rightElbowX, -2.1F, 0.35F),
                    AnimMath.clamp(rightElbowY + other.rightElbowY, -1.0F, 1.0F),
                    AnimMath.clamp(rightElbowZ + other.rightElbowZ, -1.0F, 1.0F),
                    AnimMath.clamp(leftElbowX + other.leftElbowX, -2.1F, 0.35F),
                    AnimMath.clamp(leftElbowY + other.leftElbowY, -1.0F, 1.0F),
                    AnimMath.clamp(leftElbowZ + other.leftElbowZ, -1.0F, 1.0F),
                    AnimMath.clamp(rightKneeX + other.rightKneeX, 0.0F, 2.1F),
                    AnimMath.clamp(leftKneeX + other.leftKneeX, 0.0F, 2.1F)
            );
        }

        public boolean isFinite() {
            return Float.isFinite(rightElbowX) && Float.isFinite(rightElbowY) && Float.isFinite(rightElbowZ)
                    && Float.isFinite(leftElbowX) && Float.isFinite(leftElbowY) && Float.isFinite(leftElbowZ)
                    && Float.isFinite(rightKneeX) && Float.isFinite(leftKneeX);
        }
    }

    private JointSolver() {
    }

    public static Angles sampleLocomotion(
            float walkPos,
            float walkSpeed,
            boolean crouched,
            boolean sprinting,
            boolean swimming,
            boolean airborne
    ) {
        float pos = AnimMath.finite(walkPos);
        float speed = AnimMath.clamp(walkSpeed, 0.0F, 1.5F);
        float walkWeight = Math.min(1.0F, speed);

        // Clear, natural resting elbow bend (clearly articulated even when standing)
        float rElbowX = -0.28F;
        float lElbowX = -0.28F;

        // Athletic forearm swing bend matching arm stride
        float rArmSwing = Math.max(0.0F, AnimMath.sin(pos));
        float lArmSwing = Math.max(0.0F, -AnimMath.sin(pos));
        float sprintBoost = sprinting ? 0.52F : 0.0F;
        rElbowX -= (0.48F * rArmSwing + sprintBoost) * walkWeight;
        lElbowX -= (0.48F * lArmSwing + sprintBoost) * walkWeight;

        // Contralateral stride knee flexion: calf bends backward crisply during swing/recovery
        float rStride = Math.max(0.0F, AnimMath.sin(pos));
        float lStride = Math.max(0.0F, -AnimMath.sin(pos));
        float kneeAmp = sprinting ? 1.05F : 0.85F;
        float rKneeX = 0.12F + rStride * kneeAmp * walkWeight;
        float lKneeX = 0.12F + lStride * kneeAmp * walkWeight;

        if (crouched) {
            rKneeX += 0.82F;
            lKneeX += 0.82F;
            rElbowX -= 0.24F;
            lElbowX -= 0.24F;
        }

        if (swimming) {
            rElbowX = -0.58F - 0.36F * Math.max(0.0F, AnimMath.cos(pos * 0.85F));
            lElbowX = -0.58F - 0.36F * Math.max(0.0F, -AnimMath.cos(pos * 0.85F));
            rKneeX = 0.32F + 0.48F * Math.max(0.0F, AnimMath.sin(pos * 1.15F));
            lKneeX = 0.32F + 0.48F * Math.max(0.0F, -AnimMath.sin(pos * 1.15F));
        } else if (airborne) {
            // Clear tucked knees and braced elbows while jumping/falling
            rElbowX = -0.62F;
            lElbowX = -0.62F;
            rKneeX = 0.72F;
            lKneeX = 0.46F;
        }

        return new Angles(
                AnimMath.clamp(rElbowX, -1.8F, 0.2F), 0.0F, 0.0F,
                AnimMath.clamp(lElbowX, -1.8F, 0.2F), 0.0F, 0.0F,
                AnimMath.clamp(rKneeX, 0.0F, 1.9F),
                AnimMath.clamp(lKneeX, 0.0F, 1.9F)
        );
    }
}
