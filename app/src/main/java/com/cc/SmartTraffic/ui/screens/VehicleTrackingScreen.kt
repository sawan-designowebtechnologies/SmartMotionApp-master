package com.cc.SmartTraffic.ui.screens

import android.annotation.SuppressLint
import android.location.Location
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.cc.SmartTraffic.R
import com.cc.SmartTraffic.data.model.*
import com.cc.SmartTraffic.data.api.RoutingService
import com.cc.SmartTraffic.utils.TrafficLightManager
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.delay
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.location.LocationComponentActivationOptions
import org.maplibre.android.location.modes.CameraMode
import org.maplibre.android.location.modes.RenderMode
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import com.google.gson.JsonParser

/**
 * Vehicle Tracking Screen with real-time traffic light management
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleTrackingScreen(
    vehicleId: String,
    vehicleType: VehicleType,
    startLocation: LocationCoordinates,
    destination: LocationCoordinates,
    onNavigateToHome: () -> Unit
) {
    val context = LocalContext.current
    
    // State management
    var currentLocation by remember { mutableStateOf(startLocation) }
    var mapLibreMap by remember { mutableStateOf<MapLibreMap?>(null) }
    var trafficLights by remember { mutableStateOf<List<TrafficLight>>(emptyList()) }
    var routePath by remember { mutableStateOf<List<LocationCoordinates>>(emptyList()) }
    var isTracking by remember { mutableStateOf(true) }
    var speed by remember { mutableStateOf(0.0) }
    var distanceToDestination by remember { mutableStateOf(0.0) }
    var estimatedTime by remember { mutableStateOf("Calculating...") }
    
    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }
    
    // Initialize route and traffic lights
    LaunchedEffect(Unit) {
        // Use OSRM to get real route through roads
        try {
            val routeResult = RoutingService.getRoute(startLocation, destination)

            routePath = if (routeResult.isSuccess) {
                val coordinates = routeResult.getOrNull() ?: emptyList()
                Log.d("VehicleTracking", "Got OSRM route with ${coordinates.size} points")
                coordinates
            } else {
                Log.e("VehicleTracking", "OSRM failed: ${routeResult.exceptionOrNull()?.message}")
                Log.d("VehicleTracking", "Falling back to straight line route")
                TrafficLightManager.calculateRoutePath(startLocation, destination, 20)
            }
        } catch (e: Exception) {
            Log.e("VehicleTracking", "Routing error: ${e.message}")
            routePath = TrafficLightManager.calculateRoutePath(startLocation, destination, 20)
        }

        trafficLights = TrafficLightManager.generateTrafficLightsAlongRoute(
            startLocation,
            destination,
            routePath
        )
        Log.d(
            "VehicleTracking",
            "Generated ${trafficLights.size} traffic lights along route (${routePath.size} waypoints)"
        )
    }
    
    // Real-time location tracking
    LaunchedEffect(isTracking) {
        while (isTracking) {
            getCurrentLocation(fusedLocationClient) { location ->
                location?.let {
                    currentLocation = LocationCoordinates(it.latitude, it.longitude)
                    speed = (it.speed * 3.6).coerceAtLeast(30.0) // m/s to km/h, min 30 km/h
                    
                    // Update traffic lights based on current position
                    val vehicleTracking = VehicleTrackingData(
                        vehicleId = vehicleId,
                        currentPosition = currentLocation,
                        destination = destination,
                        routePath = routePath,
                        speed = speed
                    )
                    
                    trafficLights = TrafficLightManager.updateTrafficLights(
                        vehicleTracking,
                        trafficLights
                    )
                    
                    // Calculate distance and ETA
                    distanceToDestination = TrafficLightManager.calculateDistance(
                        currentLocation,
                        destination
                    )
                    
                    val eta = (distanceToDestination / speed * 60).toInt()
                    estimatedTime = if (eta > 60) {
                        "${eta / 60}h ${eta % 60}m"
                    } else {
                        "${eta}m"
                    }
                    
                    // Update map view
                    mapLibreMap?.animateCamera(
                        CameraUpdateFactory.newLatLngZoom(
                            LatLng(currentLocation.latitude, currentLocation.longitude),
                            16.0
                        ),
                        1000
                    )
                    
                    Log.d("VehicleTracking", "Position updated: $currentLocation, Speed: $speed km/h")
                }
            }
            delay(1000) // Update every second
        }
    }
    
    val mapView = rememberMapViewWithLifecycle()
    
    // Setup map
    LaunchedEffect(mapView, routePath, trafficLights) {
        if (routePath.isEmpty()) return@LaunchedEffect
        
        mapView.getMapAsync { map ->
            mapLibreMap = map
            map.setStyle(
                Style.Builder().fromUri("https://tiles.openfreemap.org/styles/liberty")
            ) { style ->
                // Enable location component
                @SuppressLint("MissingPermission")
                try {
                    val locationOptions = LocationComponentActivationOptions.builder(context, style)
                        .useDefaultLocationEngine(true)
                        .build()
                    
                    map.locationComponent.apply {
                        activateLocationComponent(locationOptions)
                        isLocationComponentEnabled = true
                        renderMode = RenderMode.COMPASS
                        cameraMode = CameraMode.NONE
                    }
                } catch (e: Exception) {
                    Log.e("VehicleTracking", "Error enabling location: ${e.message}")
                }
                
                // Draw route line
                updateRouteLine(style, routePath)
                
                // Draw traffic lights
                updateTrafficLightsOnMap(style, trafficLights)
                
                // Set initial camera
                map.cameraPosition = org.maplibre.android.camera.CameraPosition.Builder()
                    .target(LatLng(currentLocation.latitude, currentLocation.longitude))
                    .zoom(15.0)
                    .build()
            }
        }
    }
    
    // Update traffic lights on map when they change
    LaunchedEffect(trafficLights) {
        mapLibreMap?.getStyle { style ->
            updateTrafficLightsOnMap(style, trafficLights)
        }
    }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Vehicle Tracking",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${vehicleType.displayName()} - $vehicleId",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    isTracking = false
                    onNavigateToHome()
                },
                containerColor = MaterialTheme.colorScheme.error
            ) {
                Icon(Icons.Default.Close, "End Tracking")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Map
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize()
            )
            
            // Stats cards
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Speed and Distance card
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                    ),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Speed,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${"%.0f".format(speed)} km/h",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Speed",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.Place,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${"%.1f".format(distanceToDestination)} km",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Remaining",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.AccessTime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = estimatedTime,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "ETA",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
                
                // Traffic lights status card
                val clearedLights = trafficLights.count { it.isCleared }
                val totalLights = trafficLights.size
                
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            clearedLights == 0 -> MaterialTheme.colorScheme.errorContainer
                            clearedLights < totalLights -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.primaryContainer
                        }.copy(alpha = 0.9f)
                    ),
                    elevation = CardDefaults.cardElevation(4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Traffic,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Traffic Lights Cleared",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$clearedLights of $totalLights cleared",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    MaterialTheme.colorScheme.primary,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$clearedLights",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
            }
            
            // Legend at bottom
            Card(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                ),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Traffic Lights",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(Color(0xFFFF0000), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Red - Waiting", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .background(Color(0xFF00FF00), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Green - Cleared", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun getCurrentLocation(
    fusedLocationClient: com.google.android.gms.location.FusedLocationProviderClient,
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
            Log.e("VehicleTracking", "Failed to get location: ${exception.message}")
            onLocationReceived(null)
        }
    } catch (e: SecurityException) {
        Log.e("VehicleTracking", "Security exception: ${e.message}")
        onLocationReceived(null)
    }
}

private fun updateRouteLine(style: Style, routePath: List<LocationCoordinates>) {
    try {
        val coordinates = routePath.map { "[${it.longitude}, ${it.latitude}]" }.joinToString(",")
        val routeGeoJson = """
            {
                "type": "Feature",
                "geometry": {
                    "type": "LineString",
                    "coordinates": [$coordinates]
                }
            }
        """.trimIndent()
        
        val sourceId = "route-source"
        var source = style.getSource(sourceId) as? GeoJsonSource
        
        if (source == null) {
            source = GeoJsonSource(sourceId, routeGeoJson)
            style.addSource(source)
            
            val layer = LineLayer("route-layer", sourceId).withProperties(
                PropertyFactory.lineColor(Color(0xFF2196F3).toArgb()),
                PropertyFactory.lineWidth(5f),
                PropertyFactory.lineOpacity(0.8f)
            )
            style.addLayer(layer)
        } else {
            source.setGeoJson(routeGeoJson)
        }
    } catch (e: Exception) {
        Log.e("VehicleTracking", "Error updating route: ${e.message}")
    }
}

private fun updateTrafficLightsOnMap(style: Style, lights: List<TrafficLight>) {
    try {
        val features = lights.map { light ->
            val color = when (light.state) {
                TrafficLightState.RED -> "\"#FF0000\""
                TrafficLightState.GREEN -> "\"#00FF00\""
                TrafficLightState.YELLOW -> "\"#FFFF00\""
            }
            """
                {
                    "type": "Feature",
                    "geometry": {
                        "type": "Point",
                        "coordinates": [${light.position.longitude}, ${light.position.latitude}]
                    },
                    "properties": {
                        "color": $color,
                        "state": "${light.state.name}"
                    }
                }
            """.trimIndent()
        }.joinToString(",")
        
        val lightsGeoJson = """
            {
                "type": "FeatureCollection",
                "features": [$features]
            }
        """.trimIndent()
        
        val sourceId = "traffic-lights-source"
        var source = style.getSource(sourceId) as? GeoJsonSource
        
        if (source == null) {
            source = GeoJsonSource(sourceId, lightsGeoJson)
            style.addSource(source)
            
            val layer = CircleLayer("traffic-lights-layer", sourceId).withProperties(
                PropertyFactory.circleRadius(8f),
                PropertyFactory.circleColor(
                    org.maplibre.android.style.expressions.Expression.get("color")
                ),
                PropertyFactory.circleStrokeWidth(2f),
                PropertyFactory.circleStrokeColor(Color.White.toArgb())
            )
            style.addLayer(layer)
        } else {
            source.setGeoJson(lightsGeoJson)
        }
    } catch (e: Exception) {
        Log.e("VehicleTracking", "Error updating traffic lights: ${e.message}")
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
