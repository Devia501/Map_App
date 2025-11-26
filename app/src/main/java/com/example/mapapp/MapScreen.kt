package com.example.mapapp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.maplibre.android.annotations.Marker
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView

private const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

@Composable
fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val mapView = remember {
        MapView(context).apply {
            onCreate(null)
        }
    }

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }

        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDestroy()
        }
    }
    return mapView
}

@Composable
fun MapScreen(viewModel: MapViewModel) {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            val mapView = rememberMapViewWithLifecycle()
            var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
            var userMarker by remember { mutableStateOf<Marker?>(null) }

            val userLocation = viewModel.userLocation

            Box(modifier = Modifier.fillMaxSize()) {
                AndroidView(
                    factory = {
                        mapView.apply {
                            getMapAsync { map ->
                                if (mapLibreMap == null) {
                                    mapLibreMap = map
                                    map.setStyle(STYLE_URL) {
                                        // Set posisi kamera awal: Monas, Jakarta
                                        val jakarta = LatLng(-6.175392, 106.827153)
                                        val cameraPosition = CameraPosition.Builder()
                                            .target(jakarta)
                                            .zoom(10.0)
                                            .build()
                                        map.cameraPosition = cameraPosition

                                        // Listener long click: tambahkan marker baru
                                        map.addOnMapLongClickListener { latLng ->
                                            val options = MarkerOptions()
                                                .position(latLng)
                                                .title("Marker baru")
                                                .snippet("Lat: ${String.format("%.5f", latLng.latitude)}, Lng: ${String.format("%.5f", latLng.longitude)}")
                                            map.addMarker(options)
                                            true
                                        }
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Update marker lokasi pengguna ketika userLocation berubah
                LaunchedEffect(userLocation) {
                    val map = mapLibreMap ?: return@LaunchedEffect
                    val location = userLocation ?: return@LaunchedEffect

                    // Hapus marker lama jika ada
                    userMarker?.let { old ->
                        map.removeMarker(old)
                    }

                    // Tambahkan marker baru "Lokasi Saya"
                    val options = MarkerOptions()
                        .position(location)
                        .title("Lokasi Saya")
                        .snippet("Lat: ${String.format("%.5f", location.latitude)}, Lng: ${String.format("%.5f", location.longitude)}")
                    userMarker = map.addMarker(options)

                    // Animasi kamera ke lokasi pengguna dengan zoom 14
                    map.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(location, 14.0),
                        1000 // durasi animasi dalam ms
                    )
                }

                // Tombol zoom (+ dan -)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FloatingActionButton(onClick = {
                        mapLibreMap?.animateCamera(
                            CameraUpdateFactory.zoomIn(),
                            300
                        )
                    }) {
                        Text("+", style = MaterialTheme.typography.headlineMedium)
                    }
                    FloatingActionButton(onClick = {
                        mapLibreMap?.animateCamera(
                            CameraUpdateFactory.zoomOut(),
                            300
                        )
                    }) {
                        Text("-", style = MaterialTheme.typography.headlineMedium)
                    }
                }

                // Tombol untuk kembali ke lokasi user (jika sudah ada)
                userLocation?.let { location ->
                    FloatingActionButton(
                        onClick = {
                            mapLibreMap?.animateCamera(
                                CameraUpdateFactory.newLatLngZoom(location, 14.0),
                                500
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text("📍")
                    }
                }
            }
        }
    }
}