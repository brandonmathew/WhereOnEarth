package com.makoallc.whereonearth.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.makoallc.whereonearth.ui.theme.WoePillBackground

/**
 * The playing screen (GeoGuessr-style layout, issues #16/#18): full-screen
 * panorama, floating status pills on top, a rounded guess map in the
 * bottom-right corner, and a wide accent guess button along the bottom.
 *
 * Tapping the small guess map expands it (no separate expand button);
 * while expanded, a Shrink pill collapses it again. A Return-to-start
 * pill (bottom-left) repositions the panorama to the round's start —
 * GeoGuessr's own panorama layer has the same control ("Return to
 * start" in the GeoGuessr 13.4 binary's strings; goBackToStartPano in
 * its StreetViewVM).
 *
 * The player taps the guess map to place/move their pin, then taps the
 * guess button. There is no timer in the classic core (timers and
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
    var returnSignal by remember { mutableStateOf(0) }

    Box(modifier = Modifier.fillMaxSize()) {
        PanoramaView(
            target = target,
            modifier = Modifier.fillMaxSize(),
            returnSignal = returnSignal,
        )

        // Round status pill, top centre (below the status bar).
        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = WoePillBackground),
        ) {
            Text(
                text = "Round ${state.roundNumber} of ${state.totalRounds}" +
                    "  ·  Score ${state.totalPointsSoFar}",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }
        // Quit pill, top start.
        Card(
            modifier = Modifier
                .align(Alignment.TopStart)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(12.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = WoePillBackground),
            onClick = onQuit,
        ) {
            Text(
                text = "✕",
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
        }

        // Bottom stack: return pill + guess map row, hint, guess button.
        // Padded for the navigation bar inset (the bar itself is hidden,
        // issue #18, but the inset keeps clear of it when it reappears).
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // Return-to-start pill, bottom-left.
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = WoePillBackground),
                    onClick = { returnSignal++ },
                ) {
                    Text(
                        text = "⟲ Return to start",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = (if (mapExpanded) {
                            Modifier
                                .fillMaxWidth()
                                .height(420.dp)
                        } else {
                            Modifier
                                .width(190.dp)
                                .height(150.dp)
                        }).clip(RoundedCornerShape(16.dp))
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
                        // While small, a tap anywhere on the map expands it
                        // (issue #18) — the overlay takes the tap before
                        // the map can, which is also why the small map is
                        // not pannable: it is a tap target, like GeoGuessr.
                        if (!mapExpanded) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clickable { mapExpanded = true }
                            )
                        }
                    }
                    if (mapExpanded) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = WoePillBackground),
                            onClick = { mapExpanded = false },
                        ) {
                            Text(
                                text = "Shrink map",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }
                }
            }

            if (state.guess == null) {
                Text(
                    text = "Place your pin on the map",
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                )
            }
            Button(
                onClick = onSubmitGuess,
                enabled = state.guess != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
            ) {
                Text("Make your guess", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
