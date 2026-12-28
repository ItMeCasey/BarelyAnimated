package com.itmecasey.barelyanimated.neoforge.client;

import com.itmecasey.barelyanimated.Emote;
import com.itmecasey.barelyanimated.ModInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextKey;

/** Render-state keys extracted on the client for players and mobs. */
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

    public static final ContextKey<PlayerAnimState> PLAYER_STATE = new ContextKey<>(
            Identifier.fromNamespaceAndPath(ModInfo.ID, "player_anim_state")
    );
    public static final ContextKey<MobAnimState> MOB_STATE = new ContextKey<>(
            Identifier.fromNamespaceAndPath(ModInfo.ID, "mob_anim_state")
    );

    private BaRenderData() {
    }
}
