package com.itmecasey.barelyanimated;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure-Java per-mob head-first look-at tracker.
 * When a stationary mob turns toward a player or target, its head turns first and stares for a moment
 * before the body smoothly rotates to catch up.
 */
public final class HeadFirstTurn {
    /** Seconds the body waits before turning to catch up after a sharp head turn. */
    public static final float STARE_DELAY_SECONDS = 0.65F;
    /** Minimum yaw difference (degrees) before triggering a stare hold. */
    public static final float TRIGGER_DEG = 14.0F;
    /** Body catch-up speed (degrees per second) after the stare delay expires. */
    public static final float CATCHUP_DEG_PER_SEC = 145.0F;

    private static final class Track {
        float displayedBodyYaw;
        float lastTimeSec;
        float stareTimer;
        boolean initialized;
    }

    private static final Map<Integer, Track> TRACKS = new ConcurrentHashMap<>();

    private HeadFirstTurn() {
    }

    /**
     * Updates the mob's lagged body yaw and returns the yaw lag in degrees ({@code target - displayed}).
     * Positive lag means the body should stay rotated back while the head adds the same angle to stay locked on target.
     */
    public static float update(int entityId, float targetBodyYawDeg, float ageInTicks, boolean moving) {
        if (!Float.isFinite(targetBodyYawDeg) || !Float.isFinite(ageInTicks)) {
            return 0.0F;
        }
        float nowSec = ageInTicks / 20.0F;
        if (TRACKS.size() > 256) {
            TRACKS.entrySet().removeIf(e -> Math.abs(nowSec - e.getValue().lastTimeSec) > 30.0F);
        }
        Track t = TRACKS.computeIfAbsent(entityId, ignored -> new Track());
        if (!t.initialized || nowSec < t.lastTimeSec || (nowSec - t.lastTimeSec) > 2.0F) {
            t.displayedBodyYaw = targetBodyYawDeg;
            t.lastTimeSec = nowSec;
            t.stareTimer = 0.0F;
            t.initialized = true;
            return 0.0F;
        }

        float dt = Math.min(0.2F, Math.max(0.0F, nowSec - t.lastTimeSec));
        t.lastTimeSec = nowSec;

        float diff = wrapDegrees(targetBodyYawDeg - t.displayedBodyYaw);
        if (moving) {
            // While walking, catch up smoothly without freezing the body
            float step = Math.min(Math.abs(diff), CATCHUP_DEG_PER_SEC * 2.2F * dt);
            t.displayedBodyYaw = wrapDegrees(t.displayedBodyYaw + Math.copySign(step, diff));
            t.stareTimer = 0.0F;
        } else if (Math.abs(diff) > TRIGGER_DEG && t.stareTimer < STARE_DELAY_SECONDS) {
            // Head stares first while body holds still for ~0.65s
            t.stareTimer += dt;
        } else if (Math.abs(diff) > 0.25F) {
            // Smoothly turn body to catch up to where the head is staring
            float step = Math.min(Math.abs(diff), CATCHUP_DEG_PER_SEC * dt);
            t.displayedBodyYaw = wrapDegrees(t.displayedBodyYaw + Math.copySign(step, diff));
            if (Math.abs(wrapDegrees(targetBodyYawDeg - t.displayedBodyYaw)) < 2.0F) {
                t.stareTimer = 0.0F;
            }
        } else {
            t.stareTimer = 0.0F;
        }

        return AnimMath.clamp(wrapDegrees(targetBodyYawDeg - t.displayedBodyYaw), -65.0F, 65.0F);
    }

    public static void clear() {
        TRACKS.clear();
    }

    public static float wrapDegrees(float deg) {
        float d = AnimMath.finite(deg) % 360.0F;
        if (d >= 180.0F) {
            d -= 360.0F;
        }
        if (d < -180.0F) {
            d += 360.0F;
        }
        return d;
    }
}
