package com.unciv.ui.nativeui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewPromptTests {
    private val day = 24L * 60 * 60 * 1000
    private val now = 1_000L * day

    @Test
    fun milestoneIsSecondCityTurn25OrWin() {
        assertFalse(ReviewPrompt.reachedMilestone(cities = 1, turn = 24, won = false))
        assertTrue(ReviewPrompt.reachedMilestone(cities = 2, turn = 10, won = false))
        assertTrue(ReviewPrompt.reachedMilestone(cities = 1, turn = 25, won = false))
        assertTrue(ReviewPrompt.reachedMilestone(cities = 0, turn = 3, won = true))
    }

    @Test
    fun neverOnFirstLaunch() {
        assertFalse(ReviewPrompt.eligible(launchCount = 1, lastRequest = 0L, now = now))
        assertTrue(ReviewPrompt.eligible(launchCount = 2, lastRequest = 0L, now = now))
    }

    @Test
    fun ninetyDayCooldown() {
        assertFalse(ReviewPrompt.eligible(launchCount = 5, lastRequest = now - 89 * day, now = now))
        assertTrue(ReviewPrompt.eligible(launchCount = 5, lastRequest = now - 90 * day, now = now))
    }
}
