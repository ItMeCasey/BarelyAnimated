package com.itmecasey.barelyanimated;

import java.util.Locale;
import java.util.Optional;

/**
 * The 12 starter player emotes supported by Barely Animated.
 */
public enum Emote {
    WAVE("wave", "Wave", false, false, 2.6F),
    SIT("sit", "Sit", true, true, 0.0F),
    POINT("point", "Point", false, false, 2.2F),
    CHEER("cheer", "Cheer", false, false, 2.8F),
    CLAP("clap", "Clap", true, false, 0.0F),
    SHRUG("shrug", "Shrug", false, false, 2.0F),
    BOW("bow", "Bow", false, true, 2.4F),
    FACEPALM("facepalm", "Facepalm", false, false, 2.6F),
    DANCE("dance", "Dance", true, true, 0.0F),
    SLEEP("sleep", "Lay Down", true, true, 0.0F),
    SALUTE("salute", "Salute", false, false, 2.4F),
    THINK("think", "Think", true, false, 0.0F);

    private final String id;
    private final String displayName;
    private final boolean looping;
    private final boolean cancelOnMove;
    private final float durationSeconds;

    Emote(String id, String displayName, boolean looping, boolean cancelOnMove, float durationSeconds) {
        this.id = id;
        this.displayName = displayName;
        this.looping = looping;
        this.cancelOnMove = cancelOnMove;
        this.durationSeconds = durationSeconds;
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

    /** Total duration for non-looping emotes, or {@code 0} for looping emotes. */
    public float durationSeconds() {
        return durationSeconds;
    }

    public static Optional<Emote> byId(String raw) {
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String key = raw.trim().toLowerCase(Locale.ROOT);
        for (Emote e : values()) {
            if (e.id.equals(key) || e.name().toLowerCase(Locale.ROOT).equals(key)) {
                return Optional.of(e);
            }
        }
        return Optional.empty();
    }
}
