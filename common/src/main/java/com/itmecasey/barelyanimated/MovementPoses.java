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

    /** Relaxed upright treading-water pose with gentle arm sculling when idle in water. */
    public static Pose treadWater(float timeSeconds) {
        float t = AnimMath.finite(timeSeconds);
        float scull = AnimMath.sin(t * 2.4F);
        float kick = AnimMath.sin(t * 3.1F);
        return new Pose(
                0.04F * scull, 0.0F,
                0.05F + 0.03F * scull, 0.0F, 0.03F * scull,
                -0.55F + 0.14F * scull, 0.0F, 0.58F + 0.16F * scull,
                -0.55F - 0.14F * scull, 0.0F, -0.58F + 0.16F * scull,
                0.18F + 0.22F * kick, 0.08F,
                0.18F - 0.22F * kick, -0.08F,
                -0.42F - 0.14F * Math.max(0.0F, scull),
                -0.42F - 0.14F * Math.max(0.0F, -scull),
                0.35F + 0.25F * Math.max(0.0F, kick),
                0.35F + 0.25F * Math.max(0.0F, -kick)
        );
    }

    /** Smooth knee/hip recovery bend when landing from a fall or jumping off a ledge. */
    public static Pose landSquash(float intensity01) {
        float w = AnimMath.smoothStep(AnimMath.clamp01(intensity01));
        if (w <= 1.0e-4F) {
            return Pose.ZERO;
        }
        return new Pose(
                0.14F * w, 0.0F,
                0.28F * w, 0.0F, 0.0F,
                -0.25F * w, 0.0F, 0.22F * w,
                -0.25F * w, 0.0F, -0.22F * w,
                -0.45F * w, 0.06F * w,
                -0.45F * w, -0.06F * w,
                -0.52F * w, -0.52F * w,
                0.88F * w, 0.88F * w
        );
    }

    /** Subtle shoulder tilt and leg angle during strafing or backpedaling. */
    public static Pose strafePolish(float forward, float strafe, float walkSpeed) {
        float w = AnimMath.clamp01(walkSpeed);
        if (w <= 1.0e-4F) {
            return Pose.ZERO;
        }
        float s = AnimMath.clamp(strafe, -1.0F, 1.0F);
        float f = AnimMath.clamp(forward, -1.0F, 1.0F);
        float backLean = f < 0.0F ? -0.10F * (-f) * w : 0.0F;
        return new Pose(
                -backLean * 0.4F, 0.0F,
                backLean, 0.14F * s * w, -0.08F * s * w,
                0.0F, 0.0F, 0.05F * s * w,
                0.0F, 0.0F, 0.05F * s * w,
                0.0F, 0.08F * s * w,
                0.0F, 0.08F * s * w,
                0.0F, 0.0F, 0.0F, 0.0F
        );
    }

    /** Extra torso twist and elbow snap during a melee swing. */
    public static Pose swingFollowThrough(float swingProgress, boolean rightMain) {
        float p = AnimMath.clamp01(swingProgress);
        if (p <= 1.0e-4F || p >= 0.999F) {
            return Pose.ZERO;
        }
        float snap = AnimMath.pulse(p, 0.0F, 1.0F);
        Pose right = new Pose(
                0.0F, -0.18F * snap,
                0.10F * snap, -0.32F * snap, 0.06F * snap,
                -0.38F * snap, -0.22F * snap, 0.12F * snap,
                0.14F * snap, 0.0F, -0.18F * snap,
                0.0F, 0.0F, 0.0F, 0.0F,
                -0.65F * snap, -0.22F * snap, 0.0F, 0.0F
        );
        return rightMain ? right : right.mirror();
    }

    /** Smooth bow/crossbow draw shoulder twist and elbow pullback scaled by charge {@code [0, 1]}. */
    public static Pose bowDraw(float charge01, boolean rightMain) {
        float c = AnimMath.smoothStep(AnimMath.clamp01(charge01));
        if (c <= 1.0e-4F) {
            return Pose.ZERO;
        }
        Pose right = new Pose(
                0.0F, 0.18F * c,
                0.04F * c, 0.24F * c, 0.0F,
                -1.52F * c, -0.12F * c, 0.06F * c,
                -1.46F * c, 0.56F * c, -0.06F * c,
                0.0F, 0.0F, 0.0F, 0.0F,
                -0.08F * c, -1.18F * c, 0.0F, 0.0F
        );
        return rightMain ? right : right.mirror();
    }

    /** Low-HP injured hunch and uneven stride limp scaled by severity {@code [0, 1]}. */
    public static Pose lowHpLimp(float walkPos, float walkSpeed, float severity01) {
        float s = AnimMath.clamp01(severity01);
        if (s <= 1.0e-4F) {
            return Pose.ZERO;
        }
        float w = AnimMath.clamp01(walkSpeed);
        float limp = Math.max(0.0F, AnimMath.sin(walkPos));
        return new Pose(
                0.16F * s, 0.0F,
                0.22F * s, -0.08F * limp * w * s, 0.08F * (0.4F + limp * w) * s,
                -0.32F * s, -0.18F * s, 0.10F * s,
                0.08F * s, 0.0F, -0.12F * s,
                0.0F, 0.0F, 0.0F, 0.0F,
                -0.55F * s, -0.25F * s,
                0.38F * limp * w * s, 0.10F * s
        );
    }

    /** Relaxed seated riding posture for boats, minecarts, horses, and pigs. */
    public static Pose ridingPose(float timeSeconds) {
        float breath = AnimMath.sin(AnimMath.finite(timeSeconds) * 1.8F);
        return new Pose(
                0.04F * breath, 0.0F,
                0.08F + 0.025F * breath, 0.0F, 0.0F,
                -0.52F, -0.14F, 0.08F,
                -0.52F, 0.14F, -0.08F,
                -1.38F, 0.22F,
                -1.38F, -0.22F,
                -0.55F, -0.55F,
                1.18F, 1.18F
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
