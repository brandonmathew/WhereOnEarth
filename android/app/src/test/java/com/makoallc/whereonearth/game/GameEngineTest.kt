package com.makoallc.whereonearth.game

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The whole classic game flow, exercised without any Android UI. */
class GameEngineTest {

    private fun engine(rounds: Int = 5) = GameEngine(Locations.sample(rounds, Random(42)))

    @Test
    fun `perfect guesses score maximum and finish the game`() {
        val game = engine()
        repeat(5) { i ->
            val location = game.currentLocation
            val result = game.submitGuess(location.latitude, location.longitude)
            assertEquals(Scoring.MAX_ROUND_POINTS, result.points)
            assertEquals(i + 1, result.roundNumber)
            if (i < 4) assertTrue(game.advance())
        }
        assertTrue(game.isFinished)
        assertEquals(5 * Scoring.MAX_ROUND_POINTS, game.totalPoints)
        assertFalse(game.advance())
    }

    @Test
    fun `sampling never repeats a location within a game`() {
        val sampled = Locations.sample(10, Random(7))
        assertEquals(10, sampled.distinct().size)
    }

    @Test
    fun `a far away guess scores near zero`() {
        val game = engine(1)
        val location = game.currentLocation
        // Guess from the antipode-ish: 10,000+ km away for any pool entry.
        val result = game.submitGuess(-location.latitude, location.longitude + 180.0 - 360.0)
        assertTrue(result.distanceKm > 5_000)
        assertTrue(result.points < 200)
    }
}
