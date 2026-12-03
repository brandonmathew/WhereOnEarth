package com.makoallc.whereonearth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
 * Round result: a map with the true location (green), the player's pin
 * (red) and the line between them, plus the distance and points earned.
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
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Round ${result.roundNumber} result",
            style = MaterialTheme.typography.headlineSmall,
        )
        GoogleMapView(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp),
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
        Text("It was: ${result.location.name}, ${result.location.country}")
        Text("Your guess was ${formatDistance(result.distanceKm)} away")
        Text(
            "${result.points} points",
            style = MaterialTheme.typography.headlineMedium,
        )
        Button(onClick = onNext) {
            Text(if (state.isLastRound) "See final results" else "Next round")
        }
    }
}

/** End-of-game summary: total score and every round's outcome. */
@Composable
fun SummaryScreen(
    state: GameUiState.Finished,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Game over", style = MaterialTheme.typography.headlineMedium)
        Text(
            "${state.totalPoints} points",
            style = MaterialTheme.typography.displaySmall,
        )
        for (result in state.results) {
            Text(
                "Round ${result.roundNumber}: ${result.location.name} — " +
                    "${formatDistance(result.distanceKm)}, ${result.points} pts"
            )
        }
        Button(onClick = onPlayAgain) { Text("Play again") }
        Button(onClick = onHome) { Text("Back to home") }
    }
}
