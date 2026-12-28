package com.itmecasey.barelyanimated;

/**
 * Pure-Java subtle idle breathing and micro-sway offsets for third-person and first-person views.
 * Ported and expanded from the Operator's series idle animation math.
 */
public final class IdleAnim {
    public record Offsets(
            float chestPitch,
            float armDrop,
            float headYaw,
            float fpBobX,
            float fpBobY,
            float fpRoll
    ) {
        public static final Offsets ZERO = new Offsets(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);

        public boolean isFinite() {
            return Float.isFinite(chestPitch) && Float.isFinite(armDrop) && Float.isFinite(headYaw)
                    && Float.isFinite(fpBobX) && Float.isFinite(fpBobY) && Float.isFinite(fpRoll);
        }
    }

    /** Roughly one calm breath every ~3.4 seconds. */
    public static final float BREATH_FREQ_HZ = 0.295F;
    /** Slow weight-shift / drift so standing idle never looks robotic. */
    public static final float DRIFT_FREQ_HZ = 0.14F;

    private IdleAnim() {
    }

    public static Offsets sample(double timeSeconds, float movingFactor, boolean crouched, boolean usingItem) {
        float move = Float.isFinite(movingFactor) ? AnimMath.clamp01(movingFactor) : 1.0F;
        float idleWeight = AnimMath.smoothStep(1.0F - move);
        float stanceWeight = crouched ? 0.65F : 1.0F;
        float tpWeight = idleWeight * stanceWeight;
        float fpWeight = tpWeight * (usingItem ? 0.35F : 1.0F);

        if (tpWeight <= 1.0e-6F) {
            return Offsets.ZERO;
        }

        double breathPhase = AnimMath.wrapPhase(timeSeconds, BREATH_FREQ_HZ);
        double driftPhase = AnimMath.wrapPhase(timeSeconds, DRIFT_FREQ_HZ);

        float b = (float) Math.sin(breathPhase * AnimMath.TWO_PI);
        float d = (float) Math.sin(driftPhase * AnimMath.TWO_PI + 0.7);
        float d2 = (float) Math.cos(driftPhase * AnimMath.TWO_PI * 1.5 + 1.9);

        float chestPitch = b * 0.024F * tpWeight;
        float armDrop = b * 0.16F * tpWeight;
        float headYaw = (d * 0.048F + d2 * 0.015F) * tpWeight;

        float fpBobX = d * 0.0045F * fpWeight;
        float fpBobY = (b * 0.0068F + d2 * 0.0016F) * fpWeight;
        float fpRoll = (d * 0.38F + b * 0.12F) * fpWeight;

        return new Offsets(chestPitch, armDrop, headYaw, fpBobX, fpBobY, fpRoll);
    }
}
