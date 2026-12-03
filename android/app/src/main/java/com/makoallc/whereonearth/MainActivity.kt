package com.makoallc.whereonearth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.maps.model.LatLng
import com.makoallc.whereonearth.crash.CrashHandler
import com.makoallc.whereonearth.ui.GameScreen
import com.makoallc.whereonearth.ui.GameUiState
import com.makoallc.whereonearth.ui.GameViewModel
import com.makoallc.whereonearth.ui.RoundResultScreen
import com.makoallc.whereonearth.ui.SummaryScreen

/**
 * Launcher activity.
 *
 * First job on every start: if the previous run crashed, hand over to the
 * crash screen before anything else is shown. Otherwise this hosts the
 * game flow (home -> playing -> round result -> summary), driven by
 * [GameViewModel]'s single UI state.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.makoallc.whereonearth.log.AppLogger.i("Main", "MainActivity onCreate")

        val pendingCrash = CrashHandler.hasPendingCrash(this)
        com.makoallc.whereonearth.log.AppLogger.i("Main", "pending crash from previous run: $pendingCrash")
        if (pendingCrash) {
            startActivity(CrashHandler.crashActivityIntent(this))
            finish()
            return
        }

        // DIAG (issue #12): heartbeat proves whether the main thread stays
        // responsive after onCreate. If this line is missing from the log,
        // the main thread is blocked before the delay elapses.
        android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
            com.makoallc.whereonearth.log.AppLogger.i("Diag", "heartbeat: main thread alive 3s after onCreate")
        }, 3_000)

        com.makoallc.whereonearth.log.AppLogger.i("Diag", "calling setContent")
        setContent {
            com.makoallc.whereonearth.log.AppLogger.i("Diag", "content lambda invoked")
            MaterialTheme {
                // DIAG bisection (issue #12): separate "MaterialTheme never
                // called its content" from "viewModel() never returned".
                com.makoallc.whereonearth.log.AppLogger.i("Diag", "inside MaterialTheme content")
                com.makoallc.whereonearth.log.AppLogger.i("Diag", "calling viewModel()")
                val vm = viewModel<GameViewModel>()
                com.makoallc.whereonearth.log.AppLogger.i("Diag", "viewModel() returned")
                WhereOnEarthApp(vm)
            }
            com.makoallc.whereonearth.log.AppLogger.i("Diag", "content lambda finished")
        }
        com.makoallc.whereonearth.log.AppLogger.i("Diag", "setContent returned")
    }

    override fun onStart() {
        super.onStart()
        com.makoallc.whereonearth.log.AppLogger.i("Diag", "MainActivity onStart")
    }

    override fun onResume() {
        super.onResume()
        com.makoallc.whereonearth.log.AppLogger.i("Diag", "MainActivity onResume")
    }

    override fun onPause() {
        com.makoallc.whereonearth.log.AppLogger.i("Diag", "MainActivity onPause")
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        com.makoallc.whereonearth.log.AppLogger.i("Diag", "window focus changed: $hasFocus")
    }
}

@Composable
private fun WhereOnEarthApp(gameViewModel: GameViewModel) {
    // DIAG (issue #12): first line of the root composable's body, plain —
    // if this line is absent while "viewModel() returned" is present, the
    // stall is between the call and the body.
    com.makoallc.whereonearth.log.AppLogger.i("Diag", "WhereOnEarthApp body entered")
    val diagLogged = androidx.compose.runtime.remember { booleanArrayOf(false) }
    if (!diagLogged[0]) {
        diagLogged[0] = true
        com.makoallc.whereonearth.log.AppLogger.i("Diag", "WhereOnEarthApp body composing (first time)")
    }
    val state by gameViewModel.state.collectAsState()
    androidx.compose.runtime.LaunchedEffect(state) {
        com.makoallc.whereonearth.log.AppLogger.i("Main", "ui state: ${state.javaClass.simpleName}")
    }

    when (val current = state) {
        GameUiState.Home -> HomeScreen(onPlay = gameViewModel::startGame)

        is GameUiState.Playing -> {
            val target = gameViewModel.currentTarget()
            if (target == null) {
                // Defensive: a Playing state without a live game should
                // never happen; fall back home instead of crashing.
                HomeScreen(onPlay = gameViewModel::startGame)
            } else {
                GameScreen(
                    state = current,
                    target = LatLng(target.first, target.second),
                    onPlacePin = gameViewModel::placePin,
                    onSubmitGuess = gameViewModel::submitGuess,
                    onQuit = gameViewModel::quitToHome,
                )
            }
        }

        is GameUiState.RoundResultShown -> RoundResultScreen(
            state = current,
            onNext = gameViewModel::next,
        )

        is GameUiState.Finished -> SummaryScreen(
            state = current,
            onPlayAgain = gameViewModel::startGame,
            onHome = gameViewModel::quitToHome,
        )
    }
}

@Composable
private fun HomeScreen(onPlay: () -> Unit) {
    // DIAG (issue #12): proves the home screen itself composed.
    com.makoallc.whereonearth.log.AppLogger.i("Diag", "HomeScreen body entered")
    val diagLogged = androidx.compose.runtime.remember { booleanArrayOf(false) }
    if (!diagLogged[0]) {
        diagLogged[0] = true
        com.makoallc.whereonearth.log.AppLogger.i("Diag", "HomeScreen body composing (first time)")
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("WhereOnEarth", style = MaterialTheme.typography.headlineLarge)
        Text("Five rounds. Five places somewhere on Earth. How close can you get?")
        Button(onClick = onPlay) { Text("Play") }
        // The diagnostic log lives in the app's external files dir; showing
        // the path here means it can always be found and sent (issue #10).
        val logPath = com.makoallc.whereonearth.log.AppLogger.filePath
        if (logPath != null) {
            Text(
                "Log file: $logPath",
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}
