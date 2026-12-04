package com.makoallc.whereonearth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.gms.maps.model.PolylineOptions
import com.makoallc.whereonearth.game.RoundResult
import java.util.Locale

/** Formats a distance for the result screens: miles first, km alongside. */
fun formatDistance(distanceKm: Double): String {
    val miles = distanceKm * 0.621371
    return String.format(Locale.US, "%,.1f mi (%,.0f km)", miles, distanceKm)
}

/**
 * Round result (GeoGuessr-style, issue #16): the result map on top, then
 * a score panel — big points number with a points bar out of 5,000, the
 * place name and distance — and a wide accent button to continue.
 */
@Composable
fun RoundResultScreen(
    state: GameUiState.RoundResultShown,
    onNext: () -> Unit,
) {
    val result = state.result
    val actual = remember(result) {
        LatLng(result.location.latitude, result.location.longitude)
    }
    val guess = remember(result) { LatLng(result.guessLatitude, result.guessLongitude) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            "Round ${result.roundNumber} result",
            style = MaterialTheme.typography.headlineSmall,
        )
        GoogleMapView(
            modifier = Modifier
                .fillMaxWidth()
                .height(320.dp)
                .clip(RoundedCornerShape(16.dp)),
            onMapReady = { map ->
                map.clear()
                map.addMarker(
                    MarkerOptions().position(actual).title(result.location.name)
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN))
                )
                map.addMarker(
                    MarkerOptions().position(guess).title("Your guess")
                        .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED))
                )
                map.addPolyline(PolylineOptions().add(guess, actual).width(6f))
                val bounds = LatLngBounds.builder().include(actual).include(guess).build()
                map.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, 80))
            },
        )
        Text(
            "${result.points} points",
            style = MaterialTheme.typography.displaySmall,
        )
        LinearProgressIndicator(
            progress = { result.points / 5000f },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
        )
        Text("It was: ${result.location.name}, ${result.location.country}")
        // Wording mirrors GeoGuessr's own result string in the 13.4
        // binary (general_game_guess_distance): "You guessed %s away
        // from the correct location".
        Text("You guessed ${formatDistance(result.distanceKm)} away from the correct location")
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Text(
                if (state.isLastRound) "See final results" else "Next round",
                style = MaterialTheme.typography.titleLarge,
            )
        }
    }
}

/** End-of-game summary: big total, one card per round, play again / home. */
@Composable
fun SummaryScreen(
    state: GameUiState.Finished,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Game over", style = MaterialTheme.typography.headlineMedium)
        Text(
            "${state.totalPoints} points",
            style = MaterialTheme.typography.displayMedium,
        )
        for (result in state.results) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Round ${result.roundNumber}: ${result.location.name}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            formatDistance(result.distanceKm),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        "${result.points} pts",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
        Button(
            onClick = onPlayAgain,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Text("Play again", style = MaterialTheme.typography.titleLarge)
        }
        OutlinedButton(
            onClick = onHome,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
        ) {
            Text("Back to home")
        }
    }
}
