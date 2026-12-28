package com.itmecasey.barelyanimated;

/**
 * Shared pure-Java easing, clamping, and safety helpers for procedural animations.
 * All functions guarantee finite outputs and handle NaN/infinite inputs cleanly.
 */
public final class AnimMath {
    public static final float PI = (float) Math.PI;
    public static final float TWO_PI = (float) (Math.PI * 2.0);
    public static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    private AnimMath() {
    }

    public static float finite(float v) {
        return Float.isFinite(v) ? v : 0.0F;
    }

    public static double finite(double v) {
        return Double.isFinite(v) ? v : 0.0;
    }

    public static float clamp(float v, float min, float max) {
        if (!Float.isFinite(v)) {
            return min <= 0.0F && max >= 0.0F ? 0.0F : min;
        }
        return v < min ? min : Math.min(max, v);
    }

    public static float clamp01(float v) {
        return clamp(v, 0.0F, 1.0F);
    }

    public static float lerp(float a, float b, float t) {
        float ft = clamp01(t);
        return finite(a) + (finite(b) - finite(a)) * ft;
    }

    public static float smoothStep(float x) {
        float c = clamp01(x);
        return c * c * (3.0F - 2.0F * c);
    }

    public static float smoothStep(float edge0, float edge1, float x) {
        if (edge1 <= edge0) {
            return finite(x) >= edge1 ? 1.0F : 0.0F;
        }
        return smoothStep((finite(x) - edge0) / (edge1 - edge0));
    }

    public static float easeOutCubic(float x) {
        float inv = 1.0F - clamp01(x);
        return 1.0F - inv * inv * inv;
    }

    public static float easeInQuad(float x) {
        float c = clamp01(x);
        return c * c;
    }

    public static float pulse(float x, float start, float end) {
        float fx = finite(x);
        if (fx <= start || fx >= end || end <= start) {
            return 0.0F;
        }
        return (float) Math.sin(((fx - start) / (end - start)) * PI);
    }

    public static float sub(float t, float a, float b) {
        float ft = finite(t);
        if (ft <= a || b <= a) {
            return ft >= b ? 1.0F : 0.0F;
        }
        if (ft >= b) {
            return 1.0F;
        }
        return (ft - a) / (b - a);
    }

    public static float sin(float rad) {
        return (float) Math.sin(finite(rad));
    }

    public static float cos(float rad) {
        return (float) Math.cos(finite(rad));
    }

    /** Wraps a periodic phase to {@code [0, 1)} so long uptimes preserve float precision. */
    public static double wrapPhase(double seconds, double frequencyHz) {
        double p = (finite(seconds) * finite(frequencyHz)) % 1.0;
        return p < 0.0 ? p + 1.0 : p;
    }
}
