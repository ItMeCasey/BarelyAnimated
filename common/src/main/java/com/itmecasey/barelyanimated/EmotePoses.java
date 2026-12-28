package com.itmecasey.barelyanimated;

/**
 * Pure-Java procedural pose curves for all 12 {@link Emote}s.
 * Angles are in radians in Minecraft model space; {@code bodyYOffset} is in model pixels (+Y lowers the body).
 */
public final class EmotePoses {
    public record Pose(
            float bodyYOffset,
            float headX,
            float headY,
            float headZ,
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
                0.0F,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F
        );

        public boolean isFinite() {
            return Float.isFinite(bodyYOffset)
                    && Float.isFinite(headX) && Float.isFinite(headY) && Float.isFinite(headZ)
                    && Float.isFinite(bodyX) && Float.isFinite(bodyY) && Float.isFinite(bodyZ)
                    && Float.isFinite(rightArmX) && Float.isFinite(rightArmY) && Float.isFinite(rightArmZ)
                    && Float.isFinite(leftArmX) && Float.isFinite(leftArmY) && Float.isFinite(leftArmZ)
                    && Float.isFinite(rightLegX) && Float.isFinite(rightLegZ)
                    && Float.isFinite(leftLegX) && Float.isFinite(leftLegZ)
                    && Float.isFinite(rightElbowX) && Float.isFinite(leftElbowX)
                    && Float.isFinite(rightKneeX) && Float.isFinite(leftKneeX);
        }
    }

    private EmotePoses() {
    }

    public static Pose sample(Emote emote, float elapsedSeconds) {
        if (emote == null || !Float.isFinite(elapsedSeconds) || elapsedSeconds < 0.0F) {
            return Pose.ZERO;
        }
        float t = elapsedSeconds;
        float env;
        if (emote.looping()) {
            env = AnimMath.smoothStep(0.0F, 0.25F, t);
        } else {
            float dur = emote.durationSeconds();
            if (t >= dur) {
                return Pose.ZERO;
            }
            env = AnimMath.smoothStep(0.0F, 0.22F, t) * (1.0F - AnimMath.smoothStep(dur - 0.30F, dur, t));
        }

        return switch (emote) {
            case WAVE -> {
                float sway = AnimMath.sin(t * 9.5F);
                yield new Pose(
                        0.0F,
                        -0.05F * env, 0.08F * env, 0.06F * sway * env,
                        0.0F, 0.0F, 0.03F * sway * env,
                        (-2.45F + 0.08F * sway) * env, 0.0F, (0.45F + 0.28F * sway) * env,
                        0.0F, 0.0F, 0.0F,
                        0.0F, 0.0F, 0.0F, 0.0F,
                        (-0.35F - 0.25F * Math.max(0.0F, sway)) * env, 0.0F, 0.0F, 0.0F
                );
            }
            case SIT -> {
                float breath = AnimMath.sin(t * 1.9F);
                yield new Pose(
                        10.2F * env,
                        0.05F * breath * env, 0.0F, 0.0F,
                        (0.08F + 0.02F * breath) * env, 0.0F, 0.0F,
                        -0.42F * env, -0.10F * env, 0.08F * env,
                        -0.42F * env, 0.10F * env, -0.08F * env,
                        -1.52F * env, 0.18F * env,
                        -1.52F * env, -0.18F * env,
                        -0.55F * env, -0.55F * env,
                        1.48F * env, 1.48F * env
                );
            }
            case POINT -> new Pose(
                    0.0F,
                    -0.04F * env, -0.08F * env, 0.0F,
                    0.0F, -0.16F * env, 0.0F,
                    -1.58F * env, -0.06F * env, 0.04F * env,
                    0.12F * env, 0.0F, -0.10F * env,
                    0.0F, 0.0F, 0.0F, 0.0F,
                    -0.06F * env, -0.22F * env, 0.0F, 0.0F
            );
            case CHEER -> {
                float hop = Math.abs(AnimMath.sin(t * 8.0F));
                yield new Pose(
                        -1.8F * hop * env,
                        -0.18F * env, 0.0F, 0.0F,
                        -0.08F * env, 0.0F, 0.0F,
                        (-2.75F - 0.15F * hop) * env, -0.08F * env, 0.34F * env,
                        (-2.75F - 0.15F * hop) * env, 0.08F * env, -0.34F * env,
                        -0.10F * hop * env, 0.08F * env,
                        -0.10F * hop * env, -0.08F * env,
                        -0.18F * env, -0.18F * env,
                        0.28F * hop * env, 0.28F * hop * env
                );
            }
            case CLAP -> {
                float beat = Math.abs(AnimMath.sin(t * 10.5F));
                float in = (1.0F - beat) * 0.22F;
                yield new Pose(
                        0.0F,
                        0.08F * env, 0.0F, 0.0F,
                        0.06F * env, 0.0F, 0.0F,
                        -1.22F * env, (-0.42F - in) * env, (0.08F - beat * 0.14F) * env,
                        -1.22F * env, (0.42F + in) * env, (-0.08F + beat * 0.14F) * env,
                        0.0F, 0.0F, 0.0F, 0.0F,
                        -0.88F * env, -0.88F * env, 0.0F, 0.0F
                );
            }
            case SHRUG -> {
                float lift = AnimMath.sin(t * 2.4F) * 0.08F;
                yield new Pose(
                        0.0F,
                        0.04F * env, 0.0F, 0.20F * env,
                        0.0F, 0.0F, 0.0F,
                        (-0.62F + lift) * env, -0.32F * env, 0.58F * env,
                        (-0.62F + lift) * env, 0.32F * env, -0.58F * env,
                        0.0F, 0.0F, 0.0F, 0.0F,
                        -1.08F * env, -1.08F * env, 0.0F, 0.0F
                );
            }
            case BOW -> {
                float dip = AnimMath.pulse(t, 0.0F, emote.durationSeconds());
                yield new Pose(
                        1.4F * dip,
                        0.45F * dip, 0.0F, 0.0F,
                        0.58F * dip, 0.0F, 0.0F,
                        -0.42F * dip, -0.32F * dip, 0.14F * dip,
                        0.32F * dip, 0.20F * dip, -0.22F * dip,
                        -0.14F * dip, 0.0F,
                        0.12F * dip, 0.0F,
                        -0.85F * dip, -0.45F * dip,
                        0.22F * dip, 0.16F * dip
                );
            }
            case FACEPALM -> {
                float shake = AnimMath.sin(t * 5.2F) * 0.10F;
                yield new Pose(
                        0.0F,
                        0.38F * env, shake * env, 0.0F,
                        0.12F * env, 0.0F, 0.0F,
                        -2.08F * env, -0.48F * env, 0.16F * env,
                        0.08F * env, 0.0F, -0.06F * env,
                        0.0F, 0.0F, 0.0F, 0.0F,
                        -1.22F * env, -0.18F * env, 0.0F, 0.0F
                );
            }
            case DANCE -> {
                float beat = AnimMath.sin(t * 7.2F);
                float half = AnimMath.sin(t * 3.6F);
                float bounce = Math.abs(beat);
                yield new Pose(
                        1.4F * bounce * env,
                        -0.08F * bounce * env, 0.20F * half * env, 0.12F * beat * env,
                        0.08F * env, 0.22F * half * env, 0.14F * beat * env,
                        (-1.95F + 0.55F * beat) * env, -0.18F * env, (0.48F + 0.28F * half) * env,
                        (-1.95F - 0.55F * beat) * env, 0.18F * env, (-0.48F + 0.28F * half) * env,
                        (0.28F * beat) * env, 0.12F * env,
                        (-0.28F * beat) * env, -0.12F * env,
                        (-0.55F - 0.35F * Math.max(0.0F, beat)) * env,
                        (-0.55F - 0.35F * Math.max(0.0F, -beat)) * env,
                        (0.34F * bounce) * env,
                        (0.34F * bounce) * env
                );
            }
            case SLEEP -> {
                float breath = AnimMath.sin(t * 1.6F);
                yield new Pose(
                        15.0F * env,
                        0.0F, 0.12F * env, 0.04F * breath * env,
                        (-1.52F + 0.015F * breath) * env, 0.0F, 0.0F,
                        -0.18F * env, 0.0F, 0.22F * env,
                        -0.18F * env, 0.0F, -0.22F * env,
                        0.04F * env, 0.08F * env,
                        -0.04F * env, -0.08F * env,
                        -0.28F * env, -0.28F * env,
                        0.18F * env, 0.14F * env
                );
            }
            case SALUTE -> new Pose(
                    0.0F,
                    -0.08F * env, 0.0F, 0.0F,
                    -0.04F * env, 0.0F, 0.0F,
                    -2.18F * env, -0.32F * env, 0.62F * env,
                    0.06F * env, 0.0F, -0.04F * env,
                    0.0F, 0.0F, 0.0F, 0.0F,
                    -1.45F * env, -0.08F * env, 0.0F, 0.0F
            );
            case THINK -> {
                float drift = AnimMath.sin(t * 1.7F);
                yield new Pose(
                        0.0F,
                        (0.18F + 0.04F * drift) * env, (0.14F * drift) * env, 0.08F * env,
                        0.06F * env, 0.0F, 0.0F,
                        -1.68F * env, -0.52F * env, 0.14F * env,
                        -0.55F * env, 0.45F * env, -0.10F * env,
                        0.0F, 0.0F, 0.0F, 0.0F,
                        -1.35F * env, -0.95F * env, 0.0F, 0.0F
                );
            }
        };
    }
}
