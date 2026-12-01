package com.woodimension.studio

import com.woodimension.studio.ui.theme.AnimationStrength
import com.woodimension.studio.ui.theme.DEFAULT_ANIMATION_STRENGTH
import com.woodimension.studio.ui.theme.MAX_ANIMATION_STRENGTH
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationStrengthTest {
    @Test fun theMiddleStepLeavesSpringsAsDesigned() {
        assertEquals(0.45f, AnimationStrength.damped(DEFAULT_ANIMATION_STRENGTH, 0.45f), 0.0001f)
        assertEquals(300f, AnimationStrength.stiffer(DEFAULT_ANIMATION_STRENGTH, 300f), 0.0001f)
    }

    @Test fun theSoftestStepHasNoOvershoot() {
        assertEquals(1f, AnimationStrength.damped(0, 0.45f), 0.0001f)
    }

    @Test fun rougherMeansMoreWobbleAndFasterSprings() {
        var lastDamping = AnimationStrength.damped(DEFAULT_ANIMATION_STRENGTH, 0.6f)
        var lastStiffness = AnimationStrength.stiffer(DEFAULT_ANIMATION_STRENGTH, 300f)
        for (step in DEFAULT_ANIMATION_STRENGTH + 1..MAX_ANIMATION_STRENGTH) {
            val d = AnimationStrength.damped(step, 0.6f); val s = AnimationStrength.stiffer(step, 300f)
            assertTrue(d < lastDamping); assertTrue(s > lastStiffness)
            lastDamping = d; lastStiffness = s
        }
    }

    @Test fun softerStepsNeverBounceLessThanTheOneAbove() {
        for (step in 0 until DEFAULT_ANIMATION_STRENGTH) {
            assertTrue(AnimationStrength.damped(step, 0.6f) >= AnimationStrength.damped(step + 1, 0.6f))
        }
    }

    @Test fun stepsOutsideTheRangeAreClamped() {
        assertEquals(AnimationStrength.damped(0, 0.5f), AnimationStrength.damped(-4, 0.5f), 0.0001f)
        assertEquals(AnimationStrength.damped(MAX_ANIMATION_STRENGTH, 0.5f), AnimationStrength.damped(99, 0.5f), 0.0001f)
    }
}
