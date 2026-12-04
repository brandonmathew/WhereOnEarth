package com.makoallc.whereonearth.ui

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.StreetViewPanoramaView
import com.google.android.gms.maps.model.LatLng
import com.makoallc.whereonearth.log.AppLogger

/**
 * Bridges a legacy Google Maps view's lifecycle into Compose: forwards
 * create/resume/pause/destroy/low-memory from the composition's lifecycle
 * owner, which the maps views require to render and to release the
 * panorama/map resources when the screen goes away.
 */
@Composable
private fun rememberMapsLifecycle(view: android.view.View, onCreateView: (Bundle?) -> Unit) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, view) {
        onCreateView(null)
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> when (view) {
                    is MapView -> view.onResume()
                    is StreetViewPanoramaView -> view.onResume()
                }
                Lifecycle.Event.ON_PAUSE -> when (view) {
                    is MapView -> view.onPause()
                    is StreetViewPanoramaView -> view.onPause()
                }
                Lifecycle.Event.ON_DESTROY -> when (view) {
                    is MapView -> view.onDestroy()
                    is StreetViewPanoramaView -> view.onDestroy()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            when (view) {
                is MapView -> view.onDestroy()
                is StreetViewPanoramaView -> view.onDestroy()
            }
        }
    }
}

/**
 * A full Street View panorama at [target], snapped to the nearest official
 * panorama within [SNAP_RADIUS_METERS]. Full movement (walk, pan, zoom) —
 * rule-set restrictions are issue #2 and apply on top of this.
 *
 * A new [target] repositions the existing panorama instead of recreating
 * the view, so round changes are instant.
 */
@Composable
fun PanoramaView(
    target: LatLng,
    modifier: Modifier = Modifier,
    returnSignal: Int = 0,
) {
    val context = LocalContext.current
    val view = remember {
        AppLogger.i(TAG, "panorama view created")
        StreetViewPanoramaView(context)
    }
    rememberMapsLifecycle(view) {
        AppLogger.i(TAG, "panorama view onCreate forwarded")
        view.onCreate(it)
    }

    // Only reposition when the target actually changes. AndroidView's
    // update block runs on every recomposition (e.g. when the player drops
    // a pin), and re-snapping then would yank the panorama back to the
    // round's start and wipe the player's exploration.
    var positionedFor by remember { mutableStateOf<LatLng?>(null) }
    var panoramaRef by remember {
        mutableStateOf<com.google.android.gms.maps.StreetViewPanorama?>(null)
    }
    var handledReturnSignal by remember { mutableStateOf(0) }
    AndroidView(
        factory = { view },
        modifier = modifier,
        update = { panoramaView ->
            // Return-to-start (issue #18): the playing screen's button bumps
            // returnSignal; reposition to the round's start panorama.
            if (returnSignal != handledReturnSignal) {
                handledReturnSignal = returnSignal
                panoramaRef?.let { panorama ->
                    AppLogger.i(TAG, "panorama: return to start requested")
                    panorama.setPosition(target, SNAP_RADIUS_METERS)
                }
            }
            if (positionedFor != target) {
                positionedFor = target
                AppLogger.i(TAG, "panorama: requesting position $target (radius $SNAP_RADIUS_METERS m)")
                panoramaView.getStreetViewPanoramaAsync { panorama ->
                    panoramaRef = panorama
                    AppLogger.i(TAG, "panorama: ready callback fired")
                    // Issue #18: Brandon reported no panning/moving. The
                    // flags were never set before, so their state was an
                    // assumption — set them explicitly ON and log the
                    // actual values the panorama reports back.
                    panorama.isPanningGesturesEnabled = true
                    panorama.isZoomGesturesEnabled = true
                    panorama.isUserNavigationEnabled = true
                    AppLogger.i(
                        TAG,
                        "panorama gestures: pan=${panorama.isPanningGesturesEnabled} " +
                            "zoom=${panorama.isZoomGesturesEnabled} " +
                            "navigation=${panorama.isUserNavigationEnabled}",
                    )
                    panorama.setOnStreetViewPanoramaChangeListener { location ->
                        if (location != null) {
                            AppLogger.i(
                                TAG,
                                "panorama: loaded pano ${location.panoId} at ${location.position}",
                            )
                        } else {
                            AppLogger.e(TAG, "panorama: change listener reported null location")
                        }
                    }
                    panorama.setPosition(target, SNAP_RADIUS_METERS)
                    panorama.isStreetNamesEnabled = true
                    // Watchdog: if no panorama has loaded 8 s after the
                    // request, say so in the log — that line is the
                    // difference between guessing and knowing (issue #10).
                    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                        if (panorama.location == null) {
                            AppLogger.e(
                                TAG,
                                "panorama: WATCHDOG no panorama loaded 8s after request for $target",
                            )
                        }
                    }, 8_000)
                }
            }
        },
    )
}

/** Metres within which a pool coordinate may snap to a real panorama. */
private const val SNAP_RADIUS_METERS = 150

private const val TAG = "Maps"

/**
 * A Google Map hosted in Compose, configured once via [onMapReady] (the
 * caller keeps the GoogleMap reference to place pins and markers).
 */
@Composable
fun GoogleMapView(
    modifier: Modifier = Modifier,
    onMapReady: (com.google.android.gms.maps.GoogleMap) -> Unit,
) {
    val context = LocalContext.current
    val view = remember { MapView(context) }
    rememberMapsLifecycle(view) { view.onCreate(it) }

    AndroidView(
        factory = { view },
        modifier = modifier,
        update = { mapView ->
            mapView.getMapAsync { map ->
                AppLogger.i(TAG, "map: ready callback fired")
                onMapReady(map)
            }
        },
    )
}
