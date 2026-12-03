package com.makoallc.whereonearth.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions

/**
 * The playing screen: full-screen panorama, a small guess map in the
 * bottom-right corner that expands on demand, and the round status on top.
 *
 * The player taps the guess map to place/move their pin, then taps
 * "Make your guess". There is no timer in the classic core (timers and
 * movement rule sets are separate issues).
 */
@Composable
fun GameScreen(
    state: GameUiState.Playing,
    target: LatLng,
    onPlacePin: (Double, Double) -> Unit,
    onSubmitGuess: () -> Unit,
    onQuit: () -> Unit,
) {
    var mapExpanded by remember { mutableStateOf(false) }
    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var pinMarker by remember { mutableStateOf<Marker?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        PanoramaView(target = target, modifier = Modifier.fillMaxSize())

        // Round status bar.
        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp),
        ) {
            Text(
                text = "Round ${state.roundNumber} of ${state.totalRounds}" +
                    "  ·  Score ${state.totalPointsSoFar}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        TextButton(
            onClick = onQuit,
            modifier = Modifier.align(Alignment.TopStart),
        ) { Text("Quit") }

        // Guess map + submit, bottom-right like the genre standard.
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(12.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = if (mapExpanded) {
                    Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                } else {
                    Modifier
                        .width(180.dp)
                        .height(140.dp)
                }
            ) {
                GoogleMapView(
                    modifier = Modifier.fillMaxSize(),
                    onMapReady = { map ->
                        if (googleMap !== map) {
                            googleMap = map
                            map.uiSettings.isZoomControlsEnabled = true
                            map.setOnMapClickListener { latLng ->
                                pinMarker?.remove()
                                pinMarker = map.addMarker(
                                    MarkerOptions().position(latLng)
                                )
                                onPlacePin(latLng.latitude, latLng.longitude)
                            }
                        }
                    },
                )
            }
            TextButton(onClick = { mapExpanded = !mapExpanded }) {
                Text(if (mapExpanded) "Shrink map" else "Expand map")
            }
            Button(
                onClick = onSubmitGuess,
                enabled = state.guess != null,
            ) { Text("Make your guess") }
        }

        if (state.guess == null) {
            Text(
                text = "Place your pin on the map",
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
