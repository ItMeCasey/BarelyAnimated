package com.itmecasey.barelyanimated;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

final class AnimationMathTest {
    @Test
    void animMathHandlesNonFiniteInputs() {
        assertEquals(0.0F, AnimMath.finite(Float.NaN));
        assertEquals(0.0F, AnimMath.finite(Float.POSITIVE_INFINITY));
        assertEquals(0.0F, AnimMath.clamp01(Float.NaN));
        assertEquals(1.0F, AnimMath.clamp01(5.0F));
        assertEquals(0.0F, AnimMath.smoothStep(-1.0F));
        assertEquals(1.0F, AnimMath.smoothStep(2.0F));
        assertTrue(AnimMath.wrapPhase(-123.45, 0.295) >= 0.0);
        assertTrue(AnimMath.wrapPhase(-123.45, 0.295) < 1.0);
    }

    @Test
    void idleAnimFadesOutWhenMovingAndStaysFinite() {
        IdleAnim.Offsets moving = IdleAnim.sample(5.0, 1.0F, false, false);
        assertEquals(IdleAnim.Offsets.ZERO, moving);

        IdleAnim.Offsets still = IdleAnim.sample(0.85, 0.0F, false, false);
        assertTrue(still.isFinite());
        assertTrue(Math.abs(still.chestPitch()) > 0.0F || Math.abs(still.headYaw()) > 0.0F);

        IdleAnim.Offsets crouch = IdleAnim.sample(0.85, 0.0F, true, true);
        assertTrue(crouch.isFinite());
        assertTrue(Math.abs(crouch.fpBobY()) <= Math.abs(still.fpBobY()) + 1.0e-6F);
    }

    @Test
    void jointSolverStaysWithinAnatomicalBounds() {
        JointSolver.Angles walk = JointSolver.sampleLocomotion(1.2F, 0.9F, false, false, false, false);
        assertTrue(walk.isFinite());
        assertTrue(walk.rightElbowX() <= 0.2F && walk.rightElbowX() >= -1.8F);
        assertTrue(walk.rightKneeX() >= 0.0F && walk.rightKneeX() <= 1.9F);

        JointSolver.Angles crouch = JointSolver.sampleLocomotion(0.0F, 0.0F, true, false, false, false);
        JointSolver.Angles stand = JointSolver.sampleLocomotion(0.0F, 0.0F, false, false, false, false);
        assertTrue(crouch.rightKneeX() > stand.rightKneeX());

        JointSolver.Angles nan = JointSolver.sampleLocomotion(Float.NaN, Float.NaN, false, true, false, true);
        assertTrue(nan.isFinite());
    }

    @Test
    void movementPosesMirrorAndHandleZeroSpeed() {
        assertEquals(MovementPoses.Pose.ZERO, MovementPoses.climb(1.0F, 0.0F));
        assertTrue(MovementPoses.climb(1.2F, 0.8F).isFinite());
        assertTrue(MovementPoses.consume(5.0F, false).isFinite());
        assertTrue(MovementPoses.consume(5.0F, true).isFinite());
        MovementPoses.Pose right = MovementPoses.holdLight(true);
        MovementPoses.Pose left = right.mirror();
        assertEquals(right.rightArmX(), left.leftArmX());
        assertEquals(right.rightElbowX(), left.leftElbowX());
        assertTrue(MovementPoses.stridePolish(0.7F, 1.0F, true, false).bodyX() > 0.0F);
    }

    @Test
    void impactAndDeathAnimsProduceAllVariantsSafely() {
        assertEquals(ImpactAnim.NEUTRAL, ImpactAnim.sample(1, 0, 0.0F));
        ImpactAnim.Pose hit = ImpactAnim.sample(42, 1, 8.0F);
        assertTrue(hit.isFinite());
        assertTrue(Math.abs(hit.torsoX()) > 0.0F);

        for (int v = 0; v < DeathAnim.VARIANT_COUNT; v++) {
            assertEquals(v, DeathAnim.variant(v));
            DeathAnim.Pose start = DeathAnim.sample(v, 0.0F);
            DeathAnim.Pose mid = DeathAnim.sample(v, 0.5F);
            DeathAnim.Pose end = DeathAnim.sample(v, 1.0F);
            assertEquals(DeathAnim.NEUTRAL, start);
            assertTrue(mid.isFinite());
            assertTrue(end.isFinite());
            assertTrue(end.bodyDrop() < 0.0F);
        }
    }

    @Test
    void allTwelveEmotesLookupAndSampleCleanly() {
        assertEquals(12, Emote.values().length);
        for (Emote e : Emote.values()) {
            assertTrue(Emote.byId(e.id()).isPresent());
            assertEquals(e, Emote.byId(e.id()).get());
            EmotePoses.Pose p0 = EmotePoses.sample(e, 0.0F);
            EmotePoses.Pose p1 = EmotePoses.sample(e, 0.6F);
            EmotePoses.Pose p2 = EmotePoses.sample(e, 1.2F);
            assertTrue(p0.isFinite());
            assertTrue(p1.isFinite());
            assertTrue(p2.isFinite());
            if (!e.looping()) {
                assertEquals(EmotePoses.Pose.ZERO, EmotePoses.sample(e, e.durationSeconds() + 0.5F));
            }
        }
        assertFalse(Emote.byId("nonexistent_emote").isPresent());
    }

    @Test
    void mobAnimMathIsFiniteForBipedAndQuadruped() {
        MobAnimMath.Offsets biped = MobAnimMath.sampleBiped(40.0F, 1.5F, 0.7F, 4.0F, 7);
        MobAnimMath.Offsets quad = MobAnimMath.sampleQuadruped(40.0F, 1.5F, 0.7F, 4.0F, 13);
        assertTrue(biped.isFinite());
        assertTrue(quad.isFinite());
        assertTrue(MobAnimMath.sampleBiped(Float.NaN, Float.NaN, Float.NaN, Float.NaN, 0).isFinite());
        assertTrue(MobAnimMath.sampleQuadruped(Float.NaN, Float.NaN, Float.NaN, Float.NaN, 0).isFinite());
    }

    @Test
    void swimmingAndFlyingPosesAreFinite() {
        assertTrue(MovementPoses.swim(1.2F, 0.9F).isFinite());
        assertTrue(MovementPoses.fly(2.5F, 0.8F).isFinite());
        assertTrue(MovementPoses.swim(Float.NaN, Float.NaN).isFinite());
        assertTrue(MovementPoses.fly(Float.NaN, Float.NaN).isFinite());
    }

    @Test
    void keyframeJsonAndRegistryWorkCleanly() {
        String sample = """
                {
                  "id": "test_wave",
                  "displayName": "Test Wave",
                  "looping": false,
                  "cancelOnMove": false,
                  "units": "degrees",
                  "duration": 1.0,
                  "keyframes": [
                    { "t": 0.0, "rightArm": [0, 0, 0] },
                    { "t": 0.5, "rightArm": [-150, 0, -25], "rightElbow": -20, "rightKnee": 10 },
                    { "t": 1.0, "rightArm": [0, 0, 0] }
                  ]
                }
                """;
        KeyframeClip clip = KeyframeJson.parse(sample);
        assertEquals("test_wave", clip.id());
        assertEquals(3, clip.keyframes().size());
        EmotePoses.Pose mid = clip.sample(0.5F);
        assertTrue(mid.isFinite());
        assertTrue(mid.rightArmX() < -1.0F);
        assertEquals(EmotePoses.Pose.ZERO, clip.sample(1.5F));

        CustomEmoteRegistry.clear();
        CustomEmoteRegistry.register(clip);
        assertTrue(CustomEmoteRegistry.get("test_wave").isPresent());
        CustomEmoteRegistry.clear();
    }

    @Test
    void headFirstTurnStaresThenCatchesUp() {
        HeadFirstTurn.clear();
        assertEquals(0.0F, HeadFirstTurn.update(1, 0.0F, 0.0F, false));
        float lagStart = HeadFirstTurn.update(1, 45.0F, 2.0F, false);
        assertTrue(lagStart > 35.0F, "body should hold back so head stares first");
        // After stare delay (0.65s = 13 ticks), body smoothly turns toward 45 deg
        float lagLater = lagStart;
        for (int tick = 4; tick <= 34; tick += 2) {
            lagLater = HeadFirstTurn.update(1, 45.0F, tick, false);
        }
        assertTrue(Math.abs(lagLater) < Math.abs(lagStart), "body should catch up after stare");
        HeadFirstTurn.clear();
    }

    @Test
    void extendedMovementAndMobPosesAreFinite() {
        assertTrue(MovementPoses.treadWater(1.2F).isFinite());
        assertTrue(MovementPoses.landSquash(0.75F).isFinite());
        assertTrue(MovementPoses.strafePolish(-0.5F, 0.8F, 0.9F).isFinite());
        assertTrue(MovementPoses.swingFollowThrough(0.45F, true).isFinite());
        assertTrue(MovementPoses.bowDraw(0.85F, true).isFinite());
        assertTrue(MovementPoses.lowHpLimp(1.2F, 0.8F, 0.6F).isFinite());
        assertTrue(MovementPoses.ridingPose(3.0F).isFinite());
        assertTrue(MobAnimMath.sampleStandalone(40.0F, 1.0F, 0.5F, 2.0F, 11).isFinite());
        assertTrue(Float.isFinite(MobAnimMath.sampleGrazingDip(200.0F, 0.0F, 5)));
        assertTrue(Float.isFinite(MobAnimMath.sampleTailWag(40.0F, 0.5F, 9)));
    }
}
