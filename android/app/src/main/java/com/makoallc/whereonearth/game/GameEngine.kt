package com.makoallc.whereonearth.game

/** A place a round can be played at. Coordinates are the panorama's home. */
data class GameLocation(
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
)

/** The outcome of one round, after the player submits a guess. */
data class RoundResult(
    val roundNumber: Int, // 1-based, for display
    val location: GameLocation,
    val guessLatitude: Double,
    val guessLongitude: Double,
    val distanceKm: Double,
    val points: Int,
)

/**
 * The pure game state machine for a classic game: a fixed list of rounds,
 * one guess per round, scored with [Scoring].
 *
 * Kept free of Android/UI types so the whole game flow is unit-testable;
 * the ViewModel only translates UI events into these calls.
 */
class GameEngine(
    val rounds: List<GameLocation>,
) {
    init {
        require(rounds.isNotEmpty()) { "a game needs at least one round" }
    }

    private val _results = mutableListOf<RoundResult>()

    /** Results of completed rounds, in play order. */
    val results: List<RoundResult> get() = _results.toList()

    /** 0-based index of the round currently being played. */
    var currentRoundIndex: Int = 0
        private set

    /** The location of the round currently being played. */
    val currentLocation: GameLocation get() = rounds[currentRoundIndex]

    /** True once every round has a submitted guess. */
    val isFinished: Boolean get() = _results.size == rounds.size

    /** Total points across completed rounds. */
    val totalPoints: Int get() = _results.sumOf { it.points }

    /**
     * Scores and records the guess for the current round.
     * Does not advance; call [advance] when the player leaves the result
     * screen, so the UI can show this result while it is "current".
     */
    fun submitGuess(guessLatitude: Double, guessLongitude: Double): RoundResult {
        check(!isFinished) { "game is already finished" }
        check(_results.size == currentRoundIndex) { "current round already has a guess" }
        val location = currentLocation
        val distance = Scoring.distanceKm(
            location.latitude, location.longitude,
            guessLatitude, guessLongitude,
        )
        val result = RoundResult(
            roundNumber = currentRoundIndex + 1,
            location = location,
            guessLatitude = guessLatitude,
            guessLongitude = guessLongitude,
            distanceKm = distance,
            points = Scoring.pointsForDistance(distance),
        )
        _results.add(result)
        return result
    }

    /**
     * Moves to the next round.
     * @return false when the game is finished and there is no next round.
     */
    fun advance(): Boolean {
        if (isFinished) return false
        check(_results.size == currentRoundIndex + 1) { "submit a guess before advancing" }
        currentRoundIndex++
        return true
    }
}
