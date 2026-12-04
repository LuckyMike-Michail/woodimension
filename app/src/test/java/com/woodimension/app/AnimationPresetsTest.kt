package com.woodimension.app

import com.woodimension.app.data.model.UserPreferences
import com.woodimension.app.data.model.PillAnimation
import com.woodimension.app.data.model.DEFAULT_ANIMATION_STRENGTH
import com.woodimension.app.data.model.MAX_ANIMATION_STRENGTH
import com.woodimension.app.data.model.PageTransition
import com.woodimension.app.designsystem.theme.PillMotion
import com.woodimension.app.designsystem.theme.AnimationStrength
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnimationPresetsTest {
    @Test
    fun theThreePillPresetsAreOrderedFromCalmToJelly() {
        val calm = PillMotion.of(PillAnimation.Calm)
        val bouncy = PillMotion.of(PillAnimation.Bouncy)
        val jelly = PillMotion.of(PillAnimation.Jelly)
        assertTrue("calm barely bounces", calm.capsuleDamping >= 0.9f)
        assertTrue(calm.capsuleDamping > bouncy.capsuleDamping && bouncy.capsuleDamping > jelly.capsuleDamping)
        assertTrue("a calm press is a light dip", calm.pressScaleX > bouncy.pressScaleX && bouncy.pressScaleX > jelly.pressScaleX)
        assertTrue("only jelly stretches and pops", calm.stretchPerSpeed == 0f && bouncy.stretchPerSpeed == 0f && jelly.stretchPerSpeed > 0f)
        assertTrue(calm.iconPopFrom == 1f && bouncy.iconPopFrom == 1f && jelly.iconPopFrom < 1f)
        // The pill never ends up smaller than it started: every press scale is a shrink, not a grow.
        PillAnimation.entries.map(PillMotion::of).forEach { assertTrue(it.pressScaleX <= 1f && it.pressScaleY <= 1f) }
    }

    @Test
    fun theStrengthSliderHasTwelveStepsAndTheMiddleKeepsTheAppAsItWas() {
        assertEquals(12, MAX_ANIMATION_STRENGTH + 1)
        assertEquals(0.6f, AnimationStrength.damped(DEFAULT_ANIMATION_STRENGTH, 0.6f), 0f)
        assertEquals(380f, AnimationStrength.stiffer(DEFAULT_ANIMATION_STRENGTH, 380f), 0f)
    }

    @Test
    fun softerNeverOvershootsAndRougherBouncesMore() {
        // The softest step is critically damped (no overshoot) whatever the spring started as.
        listOf(0.3f, 0.6f, 0.8f, 1f).forEach { assertEquals(1f, AnimationStrength.damped(0, it), 0f) }
        // Each step to the right is bouncier (lower damping) and quicker than the one before.
        for (step in 1..MAX_ANIMATION_STRENGTH) {
            assertTrue("damping falls at step $step", AnimationStrength.damped(step, 0.6f) <= AnimationStrength.damped(step - 1, 0.6f))
            assertTrue("speed rises at step $step", AnimationStrength.stiffer(step, 400f) >= AnimationStrength.stiffer(step - 1, 400f))
        }
        assertTrue(AnimationStrength.damped(MAX_ANIMATION_STRENGTH, 0.6f) in 0.3f..0.6f)
        assertTrue("never reaches zero damping", AnimationStrength.damped(MAX_ANIMATION_STRENGTH, 0.35f) >= 0.3f)
        assertTrue(AnimationStrength.usesStandardMotion(0) && !AnimationStrength.usesStandardMotion(DEFAULT_ANIMATION_STRENGTH))
    }

    @Test
    fun defaultsKeepTodaysFeel() {
        val prefs = UserPreferences()
        assertEquals(PillAnimation.Jelly, prefs.pillAnimation)
        assertEquals(DEFAULT_ANIMATION_STRENGTH, prefs.animationStrength)
        assertEquals(PageTransition.Slide, prefs.pageTransition)
        assertEquals(7, PageTransition.entries.size)
        assertEquals(6, PillAnimation.entries.size)
    }
}
