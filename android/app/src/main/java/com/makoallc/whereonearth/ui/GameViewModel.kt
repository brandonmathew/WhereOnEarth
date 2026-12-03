package com.makoallc.whereonearth.ui

import androidx.lifecycle.ViewModel
import com.makoallc.whereonearth.game.GameEngine
import com.makoallc.whereonearth.log.AppLogger
import com.makoallc.whereonearth.game.Locations
import com.makoallc.whereonearth.game.RoundResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the UI is showing at any moment. One state, one screen. */
sealed interface GameUiState {
    /** Home screen: no game in progress. */
    data object Home : GameUiState

    /** Playing round [roundNumber] of [totalRounds]; [guess] is the placed pin, if any. */
    data class Playing(
        val roundNumber: Int,
        val totalRounds: Int,
        val guess: GuessPin?,
        val totalPointsSoFar: Int,
    ) : GameUiState

    /** The just-submitted round's result. */
    data class RoundResultShown(val result: RoundResult, val isLastRound: Boolean) : GameUiState

    /** Game over: all results, in order. */
    data class Finished(val results: List<RoundResult>, val totalPoints: Int) : GameUiState
}

/** A pin the player has placed on the guess map. */
data class GuessPin(val latitude: Double, val longitude: Double)

/**
 * Owns the [GameEngine] and translates UI events into game calls.
 * All rules live in the engine; this class only holds presentation state
 * (the un-submitted pin, which screen is up).
 */
class GameViewModel : ViewModel() {

    companion object {
        const val ROUNDS_PER_GAME = 5
        private const val TAG = "Game"
    }

    init {
        // DIAG (issue #12): viewModel() creation happens inside composition;
        // this line separates "composition never ran" from "ViewModel
        // creation blocked".
        AppLogger.i(TAG, "GameViewModel created")
    }

    private var engine: GameEngine? = null

    private val _state = MutableStateFlow<GameUiState>(GameUiState.Home)
    val state: StateFlow<GameUiState> = _state.asStateFlow()

    /** Starts a fresh game with a new random set of rounds. */
    fun startGame() {
        val newEngine = GameEngine(Locations.sample(ROUNDS_PER_GAME))
        engine = newEngine
        AppLogger.i(
            TAG,
            "game started: " + newEngine.rounds.joinToString { "${it.name} (${it.latitude}, ${it.longitude})" },
        )
        _state.value = GameUiState.Playing(
            roundNumber = 1,
            totalRounds = newEngine.rounds.size,
            guess = null,
            totalPointsSoFar = 0,
        )
    }

    /** Places (or moves) the player's pin for the current round. */
    fun placePin(latitude: Double, longitude: Double) {
        val current = _state.value as? GameUiState.Playing ?: return
        AppLogger.i(TAG, "pin placed round ${current.roundNumber}: ($latitude, $longitude)")
        _state.value = current.copy(guess = GuessPin(latitude, longitude))
    }

    /** Submits the placed pin as this round's guess. No pin, no submit. */
    fun submitGuess() {
        val current = _state.value as? GameUiState.Playing ?: return
        val guess = current.guess ?: return
        val game = engine ?: return
        val result = game.submitGuess(guess.latitude, guess.longitude)
        AppLogger.i(
            TAG,
            "guess submitted round ${result.roundNumber}: distance=${result.distanceKm} km, points=${result.points}",
        )
        _state.value = GameUiState.RoundResultShown(
            result = result,
            isLastRound = game.isFinished,
        )
    }

    /** From the result screen: next round, or the summary on the last one. */
    fun next() {
        val game = engine ?: return
        AppLogger.i(TAG, "advance from round ${game.currentRoundIndex + 1}, finished=${game.isFinished}")
        if (game.isFinished) {
            _state.value = GameUiState.Finished(game.results, game.totalPoints)
            return
        }
        game.advance()
        _state.value = GameUiState.Playing(
            roundNumber = game.currentRoundIndex + 1,
            totalRounds = game.rounds.size,
            guess = null,
            totalPointsSoFar = game.totalPoints,
        )
    }

    /** Abandons any game and returns home. */
    fun quitToHome() {
        AppLogger.i(TAG, "quit to home")
        engine = null
        _state.value = GameUiState.Home
    }

    /** The location the current round's panorama must show. */
    fun currentTarget(): Pair<Double, Double>? {
        val game = engine ?: return null
        if (game.isFinished) return null
        val location = game.currentLocation
        return location.latitude to location.longitude
    }
}
