package com.itmecasey.barelyanimated;

/**
 * Pure-Java procedural third-person movement and action poses:
 * climbing, torch/lantern carry, eating/drinking, and sprint/airborne polish.
 */
public final class MovementPoses {
    public record Pose(
            float headX,
            float headY,
            float bodyX,
            float bodyY,
            float bodyZ,
            float rightArmX,
            float rightArmY,
            float rightArmZ,
            float leftArmX,
            float leftArmY,
            float leftArmZ,
            float rightLegX,
            float rightLegZ,
            float leftLegX,
            float leftLegZ,
            float rightElbowX,
            float leftElbowX,
            float rightKneeX,
            float leftKneeX
    ) {
        public static final Pose ZERO = new Pose(
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F
        );

        public Pose mirror() {
            return new Pose(
                    headX, -headY,
                    bodyX, -bodyY, -bodyZ,
                    leftArmX, -leftArmY, -leftArmZ,
                    rightArmX, -rightArmY, -rightArmZ,
                    leftLegX, -leftLegZ, rightLegX, -rightLegZ,
                    leftElbowX, rightElbowX, leftKneeX, rightKneeX
            );
        }

        public boolean isFinite() {
            return Float.isFinite(headX) && Float.isFinite(headY)
                    && Float.isFinite(bodyX) && Float.isFinite(bodyY) && Float.isFinite(bodyZ)
                    && Float.isFinite(rightArmX) && Float.isFinite(rightArmY) && Float.isFinite(rightArmZ)
                    && Float.isFinite(leftArmX) && Float.isFinite(leftArmY) && Float.isFinite(leftArmZ)
                    && Float.isFinite(rightLegX) && Float.isFinite(rightLegZ)
                    && Float.isFinite(leftLegX) && Float.isFinite(leftLegZ)
                    && Float.isFinite(rightElbowX) && Float.isFinite(leftElbowX)
                    && Float.isFinite(rightKneeX) && Float.isFinite(leftKneeX);
        }
    }

    private MovementPoses() {
    }

    /** Ladder climbing pose with contralateral arm reach and knee drive. */
    public static Pose climb(float phase, float speed) {
        if (!Float.isFinite(speed) || speed <= 1.0e-4F) {
            return Pose.ZERO;
        }
        float p = AnimMath.finite(phase);
        float w = AnimMath.smoothStep(AnimMath.clamp01(speed));
        float reach = AnimMath.sin(p);
        float rArmUp = reach;
        float lArmUp = -reach;
        float rLegUp = -reach;
        float lLegUp = reach;

        return new Pose(
                -0.12F * w, 0.0F,
                0.08F * w, 0.06F * reach * w, 0.0F,
                (-1.55F - 0.55F * rArmUp) * w, 0.0F, 0.10F * w,
                (-1.55F - 0.55F * lArmUp) * w, 0.0F, -0.10F * w,
                (-0.28F - 0.52F * rLegUp) * w, 0.0F,
                (-0.28F - 0.52F * lLegUp) * w, 0.0F,
                (-0.35F - 0.25F * Math.max(0.0F, -rArmUp)) * w,
                (-0.35F - 0.25F * Math.max(0.0F, -lArmUp)) * w,
                (0.30F + 0.55F * Math.max(0.0F, rLegUp)) * w,
                (0.30F + 0.55F * Math.max(0.0F, lLegUp)) * w
        );
    }

    /** Raised forearm carry pose for torches/lanterns so they stay clear of the body. */
    public static Pose holdLight(boolean rightHand) {
        Pose right = new Pose(
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                -0.54F, -0.08F, 0.06F,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F,
                -0.46F, 0.0F, 0.0F, 0.0F
        );
        return rightHand ? right : right.mirror();
    }

    /** Smooth hand-to-mouth bob for eating/drinking (canonical right hand; call {@link Pose#mirror()} for offhand). */
    public static Pose consume(float useTicks, boolean isDrink) {
        if (!Float.isFinite(useTicks) || useTicks <= 1.0e-4F) {
            return Pose.ZERO;
        }
        float ramp = AnimMath.smoothStep(AnimMath.clamp01(useTicks / 4.5F));
        float armX;
        float armY;
        float armZ;
        float elbowX;
        float headX;
        if (isDrink) {
            float sip = AnimMath.sin(useTicks * 0.42F);
            armX = (-1.62F - 0.06F * sip) * ramp;
            armY = -0.40F * ramp;
            armZ = 0.12F * ramp;
            elbowX = (-0.68F - 0.04F * sip) * ramp;
            headX = -0.18F * ramp;
        } else {
            float bob = AnimMath.sin(useTicks * 0.90F);
            armX = (-1.28F - 0.15F * bob) * ramp;
            armY = -0.36F * ramp;
            armZ = 0.06F * ramp;
            elbowX = (-0.56F - 0.12F * bob) * ramp;
            headX = (0.06F * Math.max(0.0F, bob)) * ramp;
        }
        return new Pose(
                headX, 0.0F, 0.0F, 0.0F, 0.0F,
                armX, armY, armZ,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F,
                elbowX, 0.0F, 0.0F, 0.0F
        );
    }

    /** Real freestyle swimming stroke: alternating arm catch/pull, torso roll, and fluttering knee kicks. */
    public static Pose swim(float phase, float speed) {
        float w = AnimMath.smoothStep(AnimMath.clamp01(speed));
        float p = AnimMath.finite(phase);
        float rCycle = AnimMath.sin(p);
        float lCycle = -rCycle;
        float rPull = Math.max(0.0F, AnimMath.cos(p));
        float lPull = Math.max(0.0F, -AnimMath.cos(p));
        float kick = AnimMath.sin(p * 2.4F);

        return new Pose(
                -0.18F * w, 0.10F * rCycle * w,
                0.08F * w, 0.22F * rCycle * w, 0.14F * rCycle * w,
                (-2.15F - 0.95F * rCycle) * w, 0.0F, (-0.36F - 0.24F * rPull) * w,
                (-2.15F - 0.95F * lCycle) * w, 0.0F, (0.36F + 0.24F * lPull) * w,
                (0.28F * kick) * w, 0.08F * w,
                (-0.28F * kick) * w, -0.08F * w,
                (-0.25F - 0.72F * rPull) * w,
                (-0.25F - 0.72F * lPull) * w,
                (0.28F + 0.36F * Math.max(0.0F, kick)) * w,
                (0.28F + 0.36F * Math.max(0.0F, -kick)) * w
        );
    }

    /** Sleek gliding/flying pose: arms swept smoothly back & slightly out, trailing knees fluttering gently. */
    public static Pose fly(float timeSeconds, float speed) {
        float w = AnimMath.smoothStep(AnimMath.clamp01(speed));
        float t = AnimMath.finite(timeSeconds);
        float sway = AnimMath.sin(t * 2.6F);
        float kick = AnimMath.sin(t * 4.2F);

        return new Pose(
                -0.35F * w, 0.0F,
                0.06F * w, 0.0F, 0.05F * sway * w,
                (0.22F + 0.08F * sway) * w, 0.0F, (0.32F + 0.06F * sway) * w,
                (0.22F - 0.08F * sway) * w, 0.0F, (-0.32F - 0.06F * sway) * w,
                (0.18F + 0.14F * kick) * w, 0.06F * w,
                (0.18F - 0.14F * kick) * w, -0.06F * w,
                -0.34F * w, -0.34F * w,
                (0.28F + 0.16F * Math.max(0.0F, kick)) * w,
                (0.28F + 0.16F * Math.max(0.0F, -kick)) * w
        );
    }

    /** Subtle forward torso lean and shoulder counter-twist while walking/sprinting. */
    public static Pose stridePolish(float walkPos, float walkSpeed, boolean sprinting, boolean crouched) {
        float w = AnimMath.clamp01(walkSpeed);
        if (w <= 1.0e-4F || crouched) {
            return Pose.ZERO;
        }
        float swing = AnimMath.sin(walkPos);
        float lean = (sprinting ? 0.14F : 0.045F) * w;
        float twist = swing * (sprinting ? 0.11F : 0.055F) * w;
        float tilt = AnimMath.cos(walkPos) * (sprinting ? 0.032F : 0.014F) * w;
        return new Pose(
                -lean * 0.45F, -twist * 0.35F,
                lean, twist, tilt,
                0.0F, 0.0F, 0.025F * w,
                0.0F, 0.0F, -0.025F * w,
                0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F
        );
    }
}
