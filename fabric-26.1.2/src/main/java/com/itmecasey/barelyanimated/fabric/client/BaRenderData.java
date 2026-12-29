package com.itmecasey.barelyanimated.fabric.client;

import com.itmecasey.barelyanimated.Emote;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/** Loader-agnostic render-state storage extracted on the client for players and mobs. */
public final class BaRenderData {
    public record PlayerAnimState(
            int seed,
            float hurtTime,
            float deathTime,
            boolean sprinting,
            boolean airborne,
            boolean swimming,
            boolean inWaterIdle,
            boolean flying,
            boolean riding,
            boolean climbing,
            float climbPhase,
            float climbSpeed,
            float landingSquash,
            float lowHpRatio,
            float bowDraw,
            float attackSwing,
            float forwardInput,
            float strafeInput,
            boolean lightRight,
            boolean lightLeft,
            boolean consuming,
            boolean consumeDrink,
            boolean consumeRightHand,
            float consumeTicks,
            Emote emote,
            String customEmoteId,
            float emoteElapsed
    ) {
        public static final PlayerAnimState EMPTY = new PlayerAnimState(
                0, 0.0F, 0.0F,
                false, false, false, false, false, false,
                false, 0.0F, 0.0F,
                0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F,
                false, false,
                false, false, true, 0.0F,
                null, "", 0.0F
        );

        public boolean hasEmote() {
            return emote != null || (customEmoteId != null && !customEmoteId.isEmpty());
        }
    }

    public record MobAnimState(int seed, float hurtTime, float deathTime, float bodyLagDeg) {
        public static final MobAnimState EMPTY = new MobAnimState(0, 0.0F, 0.0F, 0.0F);
    }

    private static final Map<Object, PlayerAnimState> PLAYER_STATES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Object, MobAnimState> MOB_STATES = Collections.synchronizedMap(new WeakHashMap<>());

    public static void setPlayerState(Object state, PlayerAnimState data) {
        PLAYER_STATES.put(state, data);
    }

    public static PlayerAnimState getPlayerState(Object state) {
        return PLAYER_STATES.getOrDefault(state, PlayerAnimState.EMPTY);
    }

    public static void setMobState(Object state, MobAnimState data) {
        MOB_STATES.put(state, data);
    }

    public static MobAnimState getMobState(Object state) {
        return MOB_STATES.getOrDefault(state, MobAnimState.EMPTY);
    }

    public static void clear() {
        PLAYER_STATES.clear();
        MOB_STATES.clear();
    }

    private BaRenderData() {
    }
}
