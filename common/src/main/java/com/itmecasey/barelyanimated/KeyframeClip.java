package com.itmecasey.barelyanimated;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Pure-Java keyframe animation clip playable on the player model (including elbows and knees).
 * Uses smooth cubic easing between adjacent keyframes and wraps/clamps safely for any input.
 */
public final class KeyframeClip {
    public record Keyframe(float timeSeconds, EmotePoses.Pose pose) {
        public Keyframe {
            timeSeconds = Math.max(0.0F, AnimMath.finite(timeSeconds));
            pose = pose == null ? EmotePoses.Pose.ZERO : pose;
        }
    }

    private final String id;
    private final String displayName;
    private final boolean looping;
    private final boolean cancelOnMove;
    private final float durationSeconds;
    private final List<Keyframe> keyframes;

    public KeyframeClip(
            String id,
            String displayName,
            boolean looping,
            boolean cancelOnMove,
            float durationSeconds,
            List<Keyframe> keyframes
    ) {
        this.id = id == null ? "" : id.trim().toLowerCase();
        this.displayName = (displayName == null || displayName.isBlank()) ? this.id : displayName.trim();
        this.looping = looping;
        this.cancelOnMove = cancelOnMove;

        List<Keyframe> sorted = new ArrayList<>(keyframes == null ? List.of() : keyframes);
        sorted.sort(Comparator.comparingDouble(Keyframe::timeSeconds));
        this.keyframes = List.copyOf(sorted);

        float lastTime = this.keyframes.isEmpty() ? 0.0F : this.keyframes.get(this.keyframes.size() - 1).timeSeconds();
        float dur = Float.isFinite(durationSeconds) && durationSeconds > 0.0F ? durationSeconds : lastTime;
        this.durationSeconds = Math.max(dur, 0.0F);
    }

    public String id() {
        return id;
    }

    public String displayName() {
        return displayName;
    }

    public boolean looping() {
        return looping;
    }

    public boolean cancelOnMove() {
        return cancelOnMove;
    }

    public float durationSeconds() {
        return durationSeconds;
    }

    public List<Keyframe> keyframes() {
        return keyframes;
    }

    public EmotePoses.Pose sample(float elapsedSeconds) {
        if (keyframes.isEmpty() || !Float.isFinite(elapsedSeconds) || elapsedSeconds < 0.0F) {
            return EmotePoses.Pose.ZERO;
        }
        if (!looping && durationSeconds > 1.0e-4F && elapsedSeconds >= durationSeconds) {
            return EmotePoses.Pose.ZERO;
        }
        if (keyframes.size() == 1) {
            float env = envelope(elapsedSeconds);
            return scale(keyframes.get(0).pose(), env);
        }

        float t;
        if (looping && durationSeconds > 1.0e-4F) {
            t = elapsedSeconds % durationSeconds;
        } else if (durationSeconds > 1.0e-4F && elapsedSeconds >= durationSeconds) {
            return EmotePoses.Pose.ZERO;
        } else {
            t = elapsedSeconds;
        }

        Keyframe prev = keyframes.get(0);
        Keyframe next = keyframes.get(keyframes.size() - 1);
        for (int i = 0; i < keyframes.size() - 1; i++) {
            Keyframe a = keyframes.get(i);
            Keyframe b = keyframes.get(i + 1);
            if (t >= a.timeSeconds() && t <= b.timeSeconds()) {
                prev = a;
                next = b;
                break;
            }
        }
        if (t <= keyframes.get(0).timeSeconds()) {
            return scale(keyframes.get(0).pose(), envelope(elapsedSeconds));
        }
        if (t >= keyframes.get(keyframes.size() - 1).timeSeconds()) {
            return scale(keyframes.get(keyframes.size() - 1).pose(), envelope(elapsedSeconds));
        }

        float span = next.timeSeconds() - prev.timeSeconds();
        float alpha = span > 1.0e-5F ? AnimMath.smoothStep((t - prev.timeSeconds()) / span) : 0.0F;
        float env = envelope(elapsedSeconds);
        return scale(lerp(prev.pose(), next.pose(), alpha), env);
    }

    private float envelope(float elapsed) {
        if (looping) {
            return AnimMath.smoothStep(0.0F, 0.22F, elapsed);
        }
        if (durationSeconds <= 0.45F) {
            return 1.0F;
        }
        return AnimMath.smoothStep(0.0F, 0.20F, elapsed)
                * (1.0F - AnimMath.smoothStep(durationSeconds - 0.25F, durationSeconds, elapsed));
    }

    private static EmotePoses.Pose scale(EmotePoses.Pose p, float s) {
        return new EmotePoses.Pose(
                p.bodyYOffset() * s,
                p.headX() * s, p.headY() * s, p.headZ() * s,
                p.bodyX() * s, p.bodyY() * s, p.bodyZ() * s,
                p.rightArmX() * s, p.rightArmY() * s, p.rightArmZ() * s,
                p.leftArmX() * s, p.leftArmY() * s, p.leftArmZ() * s,
                p.rightLegX() * s, p.rightLegZ() * s,
                p.leftLegX() * s, p.leftLegZ() * s,
                p.rightElbowX() * s, p.leftElbowX() * s,
                p.rightKneeX() * s, p.leftKneeX() * s
        );
    }

    private static EmotePoses.Pose lerp(EmotePoses.Pose a, EmotePoses.Pose b, float t) {
        return new EmotePoses.Pose(
                AnimMath.lerp(a.bodyYOffset(), b.bodyYOffset(), t),
                AnimMath.lerp(a.headX(), b.headX(), t),
                AnimMath.lerp(a.headY(), b.headY(), t),
                AnimMath.lerp(a.headZ(), b.headZ(), t),
                AnimMath.lerp(a.bodyX(), b.bodyX(), t),
                AnimMath.lerp(a.bodyY(), b.bodyY(), t),
                AnimMath.lerp(a.bodyZ(), b.bodyZ(), t),
                AnimMath.lerp(a.rightArmX(), b.rightArmX(), t),
                AnimMath.lerp(a.rightArmY(), b.rightArmY(), t),
                AnimMath.lerp(a.rightArmZ(), b.rightArmZ(), t),
                AnimMath.lerp(a.leftArmX(), b.leftArmX(), t),
                AnimMath.lerp(a.leftArmY(), b.leftArmY(), t),
                AnimMath.lerp(a.leftArmZ(), b.leftArmZ(), t),
                AnimMath.lerp(a.rightLegX(), b.rightLegX(), t),
                AnimMath.lerp(a.rightLegZ(), b.rightLegZ(), t),
                AnimMath.lerp(a.leftLegX(), b.leftLegX(), t),
                AnimMath.lerp(a.leftLegZ(), b.leftLegZ(), t),
                AnimMath.lerp(a.rightElbowX(), b.rightElbowX(), t),
                AnimMath.lerp(a.leftElbowX(), b.leftElbowX(), t),
                AnimMath.lerp(a.rightKneeX(), b.rightKneeX(), t),
                AnimMath.lerp(a.leftKneeX(), b.leftKneeX(), t)
        );
    }
}
