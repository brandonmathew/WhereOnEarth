package com.makoallc.whereonearth.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Scoring is pure math and load-bearing for fairness — keep it pinned. */
class ScoringTest {

    @Test
    fun `exact guess earns maximum points`() {
        assertEquals(Scoring.MAX_ROUND_POINTS, Scoring.pointsForDistance(0.0))
    }

    @Test
    fun `score decays with distance`() {
        val near = Scoring.pointsForDistance(100.0)
        val far = Scoring.pointsForDistance(2_000.0)
        assertTrue(near > far)
        assertTrue(far >= 0)
    }

    @Test
    fun `one percent of the map size earns the same score on any map`() {
        val world = Scoring.pointsForDistance(Scoring.WORLD_MAP_SIZE_KM * 0.01)
        val small = Scoring.pointsForDistance(50.0, mapSizeKm = 5_000.0)
        assertEquals(world, small)
    }

    @Test
    fun `haversine distance is symmetric and zero for same point`() {
        val a = Scoring.distanceKm(21.3099, -157.8581, 40.7128, -74.0060) // Honolulu -> NYC
        val b = Scoring.distanceKm(40.7128, -74.0060, 21.3099, -157.8581)
        assertEquals(a, b, 0.001)
        assertTrue(a > 7_900 && a < 8_100) // roughly 8,000 km
        assertEquals(0.0, Scoring.distanceKm(10.0, 20.0, 10.0, 20.0), 0.0)
    }
}
