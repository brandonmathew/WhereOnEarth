package com.makoallc.whereonearth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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

        setContent {
            com.makoallc.whereonearth.ui.theme.WhereOnEarthTheme {
                // NOTE (issue #12): viewModel() is called explicitly here,
                // NOT as a default parameter of WhereOnEarthApp. With the
                // default-parameter form the app grey-screened on device:
                // composition entered this lambda but the root composable's
                // body and the ViewModel were never created — silently, no
                // crash. The explicit call is device-verified working; the
                // internal mechanism was not isolated further. Keep it.
                val vm = viewModel<GameViewModel>()
                androidx.compose.material3.Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    WhereOnEarthApp(vm)
                }
            }
        }
    }
}

@Composable
private fun WhereOnEarthApp(gameViewModel: GameViewModel) {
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        Text(
            "WhereOnEarth",
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
        Text(
            "Five rounds. Five places somewhere on Earth.\nHow close can you get?",
            style = MaterialTheme.typography.bodyLarge,
            color = com.makoallc.whereonearth.ui.theme.WoeTextDim,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
        androidx.compose.foundation.layout.Spacer(Modifier.padding(18.dp))
        Button(
            onClick = onPlay,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
        ) {
            Text("Play", style = MaterialTheme.typography.titleLarge)
        }
        // The diagnostic log lives in the app's external files dir; showing
        // the path here means it can always be found and sent (issue #10).
        // Kept as small print at the bottom of the screen.
        val logPath = com.makoallc.whereonearth.log.AppLogger.filePath
        if (logPath != null) {
            androidx.compose.foundation.layout.Spacer(Modifier.padding(24.dp))
            Text(
                "Log file: $logPath",
                style = MaterialTheme.typography.bodySmall,
                color = com.makoallc.whereonearth.ui.theme.WoeTextDim,
            )
        }
    }
}
