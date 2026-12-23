package com.freefire.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchScoringTest {
    @Test fun scoreIsBounded() {
        val score = MatchScoring.score(8, 2500, 1, 40)
        assertTrue(score in 0..100)
        assertEquals(100, score)
    }

    @Test fun poorPlacementStillProducesNonNegativeScore() {
        val score = MatchScoring.score(0, 0, 100, 0)
        assertEquals(0, score)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidPlacement() {
        MatchScoring.score(1, 100, 0, 5)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeInputs() {
        MatchScoring.score(-1, 100, 5, 5)
    }
}
