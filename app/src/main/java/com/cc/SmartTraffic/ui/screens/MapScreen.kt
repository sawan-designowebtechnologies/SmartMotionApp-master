package com.cc.SmartTraffic.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.graphics.BitmapFactory
import android.location.Location
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.cc.SmartTraffic.R
import com.cc.SmartTraffic.data.model.LocationCoordinates
import com.cc.SmartTraffic.data.model.UiState
import com.cc.SmartTraffic.data.model.VehicleType
import com.cc.SmartTraffic.ui.viewmodel.VehicleViewModel
import com.cc.SmartTraffic.utils.PermissionHelper
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.gson.JsonObject
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

/**
 * Map screen for selecting destination with interactive features
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    viewModel: VehicleViewModel,
    onNavigateBack: () -> Unit,
    onRouteSaved: (
        vehicleId: String,
        vehicleType: VehicleType,
        startLocation: LocationCoordinates,
        destination: LocationCoordinates
    ) -> Unit
) {
    val context = LocalContext.current
    val destination by viewModel.destination.collectAsState()
    val saveVehicleState by viewModel.saveVehicleState.collectAsState()
    val vehicleNumber by viewModel.vehicleNumber.collectAsState()
    val vehicleType by viewModel.vehicleType.collectAsState()

    var mapLoadError by remember { mutableStateOf<String?>(null) }
    var hasLocationPermission by remember {
        mutableStateOf(PermissionHelper.hasLocationPermission(context))
    }
    var currentLocation by remember { mutableStateOf<Location?>(null) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var currentZoomLevel by remember { mutableStateOf(12.0) }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission = permissions.values.all { it }
        if (hasLocationPermission) {
            // Get current location when permission is granted
            getCurrentLocation(fusedLocationClient) { location ->
                currentLocation = location
                location?.let {
                    mapLibreMap?.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(it.latitude, it.longitude),
                            15.0
                        ),
                        1000
                    )
                }
            }
        } else {
            Toast.makeText(
                context,
                "Location permission is required for map features",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(PermissionHelper.LOCATION_PERMISSIONS)
        }
    }

    val mapView = rememberMapViewWithLifecycle()

    LaunchedEffect(mapView, hasLocationPermission) {
        if (mapLoadError != null) return@LaunchedEffect

        mapView.getMapAsync { map ->
            try {
                mapLibreMap = map
                // Use a more detailed map style
                // Option 1: OpenFreeMap (detailed, free, no API key needed)
                val styleUrl = "https://tiles.openfreemap.org/styles/liberty"

                map.setStyle(
                    Style.Builder().fromUri(styleUrl)
                ) { style ->
                    try {
                        // Get and set initial location
                        if (hasLocationPermission) {
                            getCurrentLocation(fusedLocationClient) { location ->
                                currentLocation = location
                                location?.let {
                                    map.cameraPosition = CameraPosition.Builder()
                                        .target(LatLng(it.latitude, it.longitude))
                                        .zoom(15.0)
                                        .build()
                                }
                            }
                        } else {
                            // Default to New York if no permission
                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(40.7128, -74.0060))
                                .zoom(12.0)
                                .build()
                        }

                        // Enable location component if permission granted
                        if (hasLocationPermission) {
                            try {
                                // Activate location component first
                                val locationComponentActivationOptions =
                                    LocationComponentActivationOptions.builder(context, style)
                                        .useDefaultLocationEngine(true)
                                        .build()

                                map.locationComponent.apply {
                                    activateLocationComponent(locationComponentActivationOptions)
                                    isLocationComponentEnabled = true
                                    renderMode = RenderMode.COMPASS
                                    cameraMode = CameraMode.NONE
                                }
                            } catch (e: SecurityException) {
                                Log.e(
                                    "MapScreen",
                                    "Security exception enabling location: ${e.message}"
                                )
                            } catch (e: Exception) {
                                Log.e(
                                    "MapScreen",
                                    "Error enabling location component: ${e.message}",
                                    e
                                )
                            }
                        }

                        // Add camera change listener for zoom-based loading
                        map.addOnCameraIdleListener {
                            val newZoom = map.cameraPosition.zoom
                            if (kotlin.math.abs(newZoom - currentZoomLevel) > 0.5) {
                                currentZoomLevel = newZoom
                                Log.d("MapScreen", "Zoom level changed to: $newZoom")
                                // Map automatically shows more details at higher zoom levels
                            }
                        }

                        // Handle map clicks to drop pin
                        map.addOnMapClickListener { latLng ->
                            try {
                                viewModel.updateDestination(
                                    LocationCoordinates(latLng.latitude, latLng.longitude)
                                )

                                // Update marker on map
                                updateDestinationMarker(style, latLng)

                                Log.d("MapScreen", "Location selected: ${latLng.latitude}, ${latLng.longitude}")
                            } catch (e: Exception) {
                                Log.e("MapScreen", "Error updating destination: ${e.message}")
                            }
                            true
                        }

                        // Add existing destination marker if available
                        destination?.let { dest ->
                            updateDestinationMarker(style, LatLng(dest.latitude, dest.longitude))
                        }

                        Log.d("MapScreen", "Map loaded successfully")
                    } catch (e: Exception) {
                        Log.e("MapScreen", "Error configuring map: ${e.message}", e)
                        mapLoadError = "Failed to configure map: ${e.message}"
                    }
                }
            } catch (e: Exception) {
                Log.e("MapScreen", "Error loading map style: ${e.message}", e)
                mapLoadError = "Failed to load map style. Check internet connection."
            }
        }
    }

    LaunchedEffect(saveVehicleState) {
        when (saveVehicleState) {
            is UiState.Success -> {
                Toast.makeText(
                    context,
                    "Vehicle registered successfully!",
                    Toast.LENGTH_SHORT
                ).show()
                onRouteSaved(
                    vehicleNumber,
                    vehicleType,
                    currentLocation?.let { LocationCoordinates(it.latitude, it.longitude) }
                        ?: LocationCoordinates(0.0, 0.0),
                    destination!!)
            }
            is UiState.Error -> {
                Toast.makeText(
                    context,
                    (saveVehicleState as UiState.Error).message,
                    Toast.LENGTH_LONG
                ).show()
            }
            else -> {}
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                Column {
                        Text(
                            text = stringResource(R.string.select_destination),
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Zoom: ${"%.1f".format(currentZoomLevel)}x",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Current location button
                if (hasLocationPermission) {
                    SmallFloatingActionButton(
                        onClick = {
                            getCurrentLocation(fusedLocationClient) { location ->
                                currentLocation = location
                                location?.let {
                                    mapLibreMap?.animateCamera(
                                        CameraUpdateFactory.newLatLngZoom(
                                            LatLng(it.latitude, it.longitude),
                                            16.0
                                        ),
                                        1000
                                    )
                                    Toast.makeText(
                                        context,
                                        "Current location: ${it.latitude}, ${it.longitude}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ) {
                        Icon(Icons.Default.MyLocation, "Current Location")
                    }
                }

                // Confirm route button
                if (destination != null) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.saveVehicle() },
                        icon = { Icon(Icons.Default.Check, "Confirm") },
                        text = { Text(stringResource(R.string.confirm_route)) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (mapLoadError != null) {
                MapErrorView(error = mapLoadError!!, onNavigateBack = onNavigateBack)
            } else {
                AndroidView({ mapView }, modifier = Modifier.fillMaxSize())
            }

            // Current location info card (top right)
            if (currentLocation != null && mapLoadError == null) {
                Card(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.9f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Your Location",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${"%.4f".format(currentLocation!!.latitude)}, ${
                                    "%.4f".format(
                                        currentLocation!!.longitude
                                    )
                                }",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Destination info card (bottom)
            if (destination != null && mapLoadError == null) {
                DestinationInfoCard(
                    destination = destination!!,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }

            // Instructions card (top center)
            if (destination == null && mapLoadError == null) {
                InstructionsCard(
                    modifier = Modifier.align(Alignment.TopCenter)
                )
            }

            // Loading overlay
            if (saveVehicleState is UiState.Loading) {
                LoadingOverlay()
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun getCurrentLocation(
    fusedLocationClient: FusedLocationProviderClient,
    onLocationReceived: (Location?) -> Unit
) {
    try {
        val cancellationTokenSource = CancellationTokenSource()
        fusedLocationClient.getCurrentLocation(
            Priority.PRIORITY_HIGH_ACCURACY,
            cancellationTokenSource.token
        ).addOnSuccessListener { location ->
            onLocationReceived(location)
        }.addOnFailureListener { exception ->
            Log.e("MapScreen", "Failed to get location: ${exception.message}")
            onLocationReceived(null)
        }
    } catch (e: SecurityException) {
        Log.e("MapScreen", "Security exception getting location: ${e.message}")
        onLocationReceived(null)
    }
}

private fun updateDestinationMarker(style: Style, latLng: LatLng) {
    try {
        // Create GeoJSON feature for the marker
        val markerGeoJson = """
            {
                "type": "FeatureCollection",
                "features": [{
                    "type": "Feature",
                    "geometry": {
                        "type": "Point",
                        "coordinates": [${latLng.longitude}, ${latLng.latitude}]
                    },
                    "properties": {
                        "title": "Destination"
                    }
                }]
            }
        """.trimIndent()

        // Get or create source
        val sourceId = "destination-source"
        var source = style.getSource(sourceId) as? GeoJsonSource

        if (source == null) {
            // Create new source
            source = GeoJsonSource(sourceId, markerGeoJson)
            style.addSource(source)

            // Create and add layer
            val layer = SymbolLayer("destination-layer", sourceId).withProperties(
                PropertyFactory.iconImage("marker-15"),
                PropertyFactory.iconSize(1.5f),
                PropertyFactory.iconAnchor(Property.ICON_ANCHOR_BOTTOM),
                PropertyFactory.iconAllowOverlap(true),
                PropertyFactory.iconIgnorePlacement(true)
            )
            style.addLayer(layer)
        } else {
            // Update existing source
            source.setGeoJson(markerGeoJson)
        }
    } catch (e: Exception) {
        Log.e("MapScreen", "Error updating marker: ${e.message}")
    }
}

@Composable
private fun rememberMapViewWithLifecycle(): MapView {
    val context = LocalContext.current
    val mapView = remember {
        MapView(context).apply {
            id = R.id.map_view
            onCreate(null)
        }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, mapView) {
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> {}
            }
        }
        lifecycle.addObserver(lifecycleObserver)
        onDispose {
            lifecycle.removeObserver(lifecycleObserver)
            mapView.onDestroy()
        }
    }
    return mapView
}

@Composable
private fun MapErrorView(error: String, onNavigateBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.MyLocation,
            contentDescription = null,
            modifier = Modifier.size(64.dp),
            tint = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "Map Loading Error",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = error,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onNavigateBack) {
            Text("Go Back")
        }
    }
}

@Composable
private fun DestinationInfoCard(
    destination: LocationCoordinates,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Selected Destination",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "${stringResource(R.string.latitude)}: ${"%.6f".format(destination.latitude)}",
                style = MaterialTheme.typography.bodyMedium
            )
            Text(
                text = "${stringResource(R.string.longitude)}: ${"%.6f".format(destination.longitude)}",
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
private fun InstructionsCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.tap_map_to_select),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun LoadingOverlay() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Saving vehicle registration...",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        }
    }
}
