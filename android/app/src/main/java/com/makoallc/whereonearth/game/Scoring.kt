package com.makoallc.whereonearth.game

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * WhereOnEarth's own scoring.
 *
 * A guess earns up to [MAX_ROUND_POINTS] points, decaying exponentially
 * with the distance between the guess and the true location:
 *
 *     points = 5000 * exp(-10 * distanceKm / mapSizeKm)
 *
 * [mapSizeKm] is the characteristic size of the area being played (for the
 * world map, the reference value below), so the same formula stays fair on
 * smaller maps: a guess 1% of the map size away always earns the same
 * score. This formula is our design decision (see docs/PLAN.md); it is
 * computed on our backend for ranked play so clients cannot fake scores.
 */
object Scoring {

    const val MAX_ROUND_POINTS = 5000

    /** Reference map size for world games, in kilometres. */
    const val WORLD_MAP_SIZE_KM = 14916.862

    private const val EARTH_RADIUS_KM = 6371.0

    /** Great-circle distance between two coordinates, in kilometres. */
    fun distanceKm(
        lat1: Double, lng1: Double,
        lat2: Double, lng2: Double,
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2).pow(2)
        return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
    }

    /**
     * Points for a guess [distanceKm] away on a map of [mapSizeKm].
     * Exact guesses earn the maximum; the score rounds to a whole point
     * and never goes below zero.
     */
    fun pointsForDistance(distanceKm: Double, mapSizeKm: Double = WORLD_MAP_SIZE_KM): Int {
        require(mapSizeKm > 0) { "mapSizeKm must be positive" }
        if (distanceKm <= 0) return MAX_ROUND_POINTS
        val raw = MAX_ROUND_POINTS * exp(-10.0 * distanceKm / mapSizeKm)
        return raw.toInt().coerceIn(0, MAX_ROUND_POINTS)
    }
}
