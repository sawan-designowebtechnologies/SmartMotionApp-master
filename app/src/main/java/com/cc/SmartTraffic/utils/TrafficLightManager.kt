package com.cc.SmartTraffic.utils

import android.util.Log
import com.cc.SmartTraffic.data.model.LocationCoordinates
import com.cc.SmartTraffic.data.model.TrafficLight
import com.cc.SmartTraffic.data.model.TrafficLightState
import com.cc.SmartTraffic.data.model.VehicleTrackingData
import kotlin.math.*

/**
 * Traffic Light Manager
 * Handles traffic light generation, state management, and clearance logic
 */
object TrafficLightManager {

    private const val TAG = "TrafficLightManager"

    // Configuration constants
    private const val TRAFFIC_LIGHT_INTERVAL_KM = 1.0 // 1 traffic light per km
    private const val CLEARANCE_DISTANCE_KM = 2.0 // Clear lights 2km ahead
    private const val MIN_CLEARANCE_DISTANCE_KM = 0.5 // Minimum distance to start clearing
    private const val AVERAGE_SPEED_KMH = 60.0 // Average emergency vehicle speed
    private const val CLEARANCE_BUFFER_SECONDS = 30 // Extra time buffer for clearance

    /**
     * ALGORITHM: Generate traffic lights along a route
     *
     * Steps:
     * 1. Calculate total route distance
     * 2. Determine number of traffic lights (distance / interval)
     * 3. Distribute lights evenly along the path
     * 4. Generate unique IDs for each light
     * 5. Set initial state (all RED)
     */
    fun generateTrafficLightsAlongRoute(
        start: LocationCoordinates,
        destination: LocationCoordinates,
        routePath: List<LocationCoordinates> = emptyList()
    ): List<TrafficLight> {
        val lights = mutableListOf<TrafficLight>()

        // Use provided route path or create straight line
        val path = if (routePath.isNotEmpty()) routePath else listOf(start, destination)

        // Calculate total distance
        val totalDistance = calculateTotalPathDistance(path)
        Log.d(TAG, "Total route distance: ${"%.2f".format(totalDistance)} km")

        // Calculate number of traffic lights
        val numberOfLights = max(1, (totalDistance / TRAFFIC_LIGHT_INTERVAL_KM).toInt())
        Log.d(TAG, "Generating $numberOfLights traffic lights")

        // Generate lights at intervals along the path
        val intervalDistance = totalDistance / (numberOfLights + 1)
        var accumulatedDistance = 0.0
        var currentSegmentIndex = 0
        var segmentProgress = 0.0

        for (i in 1..numberOfLights) {
            val targetDistance = intervalDistance * i

            // Find position along path for this traffic light
            while (currentSegmentIndex < path.size - 1) {
                val segmentStart = path[currentSegmentIndex]
                val segmentEnd = path[currentSegmentIndex + 1]
                val segmentLength = calculateDistance(segmentStart, segmentEnd)

                if (accumulatedDistance + segmentLength >= targetDistance) {
                    // Traffic light is in this segment
                    val remainingDistance = targetDistance - accumulatedDistance
                    segmentProgress = remainingDistance / segmentLength

                    val lightPosition = interpolatePosition(
                        segmentStart,
                        segmentEnd,
                        segmentProgress
                    )

                    lights.add(
                        TrafficLight(
                            id = "TL_${System.currentTimeMillis()}_$i",
                            position = lightPosition,
                            state = TrafficLightState.RED,
                            distanceFromVehicle = 0.0,
                            isCleared = false
                        )
                    )
                    break
                }

                accumulatedDistance += segmentLength
                currentSegmentIndex++
            }
        }

        Log.d(TAG, "Generated ${lights.size} traffic lights")
        return lights
    }

    /**
     * ALGORITHM: Update traffic light states based on vehicle position
     *
     * Steps:
     * 1. Calculate distance from vehicle to each traffic light
     * 2. Identify lights within clearance range
     * 3. Sort by distance (nearest first)
     * 4. Clear lights that are:
     *    - Within CLEARANCE_DISTANCE_KM ahead
     *    - Not yet passed by vehicle
     *    - On the vehicle's path
     * 5. Reset lights that vehicle has passed
     */
    fun updateTrafficLights(
        vehicleTracking: VehicleTrackingData,
        allTrafficLights: List<TrafficLight>
    ): List<TrafficLight> {
        val currentPosition = vehicleTracking.currentPosition
        val routePath = vehicleTracking.routePath

        return allTrafficLights.map { light ->
            // Calculate distance from vehicle to traffic light
            val distance = calculateDistance(currentPosition, light.position)

            // Check if light is on the route path (within threshold)
            val isOnPath = isPointOnPath(light.position, routePath, thresholdKm = 0.1)

            // Check if vehicle has passed this light
            val hasPassed = hasVehiclePassedLight(
                currentPosition,
                vehicleTracking.destination,
                light.position
            )

            // Determine if light should be cleared
            val shouldClear = isOnPath &&
                    !hasPassed &&
                    distance <= CLEARANCE_DISTANCE_KM &&
                    distance >= MIN_CLEARANCE_DISTANCE_KM

            // Update light state
            val newState = when {
                shouldClear -> TrafficLightState.GREEN
                hasPassed -> TrafficLightState.RED
                distance > CLEARANCE_DISTANCE_KM -> TrafficLightState.RED
                else -> light.state
            }

            val isCleared = shouldClear || (light.isCleared && !hasPassed)

            light.copy(
                distanceFromVehicle = distance,
                state = newState,
                isCleared = isCleared,
                clearedForVehicleId = if (isCleared) vehicleTracking.vehicleId else null,
                clearanceTimestamp = if (shouldClear && !light.isCleared) {
                    System.currentTimeMillis()
                } else {
                    light.clearanceTimestamp
                }
            )
        }
    }

    /**
     * ALGORITHM: Calculate optimal route path
     * For simplicity, creates a straight line with intermediate points
     * In production, integrate with routing API (Google Directions, OSRM, etc.)
     */
    fun calculateRoutePath(
        start: LocationCoordinates,
        destination: LocationCoordinates,
        intermediatePoints: Int = 10
    ): List<LocationCoordinates> {
        val path = mutableListOf<LocationCoordinates>()
        path.add(start)

        // Generate intermediate points along straight line
        for (i in 1 until intermediatePoints) {
            val fraction = i.toDouble() / intermediatePoints
            path.add(interpolatePosition(start, destination, fraction))
        }

        path.add(destination)
        return path
    }

    /**
     * Calculate distance between two coordinates using Haversine formula
     * Returns distance in kilometers
     */
    fun calculateDistance(
        from: LocationCoordinates,
        to: LocationCoordinates
    ): Double {
        val earthRadius = 6371.0 // km

        val lat1Rad = Math.toRadians(from.latitude)
        val lat2Rad = Math.toRadians(to.latitude)
        val deltaLat = Math.toRadians(to.latitude - from.latitude)
        val deltaLon = Math.toRadians(to.longitude - from.longitude)

        val a = sin(deltaLat / 2).pow(2) +
                cos(lat1Rad) * cos(lat2Rad) *
                sin(deltaLon / 2).pow(2)

        val c = 2 * atan2(sqrt(a), sqrt(1 - a))

        return earthRadius * c
    }

    /**
     * Calculate total distance of a path
     */
    private fun calculateTotalPathDistance(path: List<LocationCoordinates>): Double {
        var total = 0.0
        for (i in 0 until path.size - 1) {
            total += calculateDistance(path[i], path[i + 1])
        }
        return total
    }

    /**
     * Interpolate position between two coordinates
     */
    private fun interpolatePosition(
        start: LocationCoordinates,
        end: LocationCoordinates,
        fraction: Double
    ): LocationCoordinates {
        val lat = start.latitude + (end.latitude - start.latitude) * fraction
        val lon = start.longitude + (end.longitude - start.longitude) * fraction
        return LocationCoordinates(lat, lon)
    }

    /**
     * Check if a point is on the path (within threshold)
     */
    private fun isPointOnPath(
        point: LocationCoordinates,
        path: List<LocationCoordinates>,
        thresholdKm: Double
    ): Boolean {
        if (path.size < 2) return false

        for (i in 0 until path.size - 1) {
            val distance = distanceFromPointToLineSegment(
                point,
                path[i],
                path[i + 1]
            )
            if (distance <= thresholdKm) {
                return true
            }
        }
        return false
    }

    /**
     * Calculate perpendicular distance from point to line segment
     */
    private fun distanceFromPointToLineSegment(
        point: LocationCoordinates,
        lineStart: LocationCoordinates,
        lineEnd: LocationCoordinates
    ): Double {
        val A = point.latitude - lineStart.latitude
        val B = point.longitude - lineStart.longitude
        val C = lineEnd.latitude - lineStart.latitude
        val D = lineEnd.longitude - lineStart.longitude

        val dot = A * C + B * D
        val lenSq = C * C + D * D

        val param = if (lenSq != 0.0) dot / lenSq else -1.0

        val closestPoint = when {
            param < 0 -> lineStart
            param > 1 -> lineEnd
            else -> LocationCoordinates(
                lineStart.latitude + param * C,
                lineStart.longitude + param * D
            )
        }

        return calculateDistance(point, closestPoint)
    }

    /**
     * Check if vehicle has passed a traffic light
     * Uses dot product to determine if light is behind vehicle
     */
    private fun hasVehiclePassedLight(
        vehiclePos: LocationCoordinates,
        destination: LocationCoordinates,
        lightPos: LocationCoordinates
    ): Boolean {
        // Calculate vectors
        val toDestination = Pair(
            destination.latitude - vehiclePos.latitude,
            destination.longitude - vehiclePos.longitude
        )

        val toLight = Pair(
            lightPos.latitude - vehiclePos.latitude,
            lightPos.longitude - vehiclePos.longitude
        )

        // Dot product: if negative, light is behind vehicle
        val dotProduct = toDestination.first * toLight.first +
                toDestination.second * toLight.second

        return dotProduct < 0
    }

    /**
     * Calculate estimated time to reach a traffic light
     */
    fun calculateTimeToReachLight(
        vehiclePos: LocationCoordinates,
        lightPos: LocationCoordinates,
        currentSpeed: Double = AVERAGE_SPEED_KMH
    ): Long {
        val distance = calculateDistance(vehiclePos, lightPos)
        val speed = if (currentSpeed > 0) currentSpeed else AVERAGE_SPEED_KMH
        val timeHours = distance / speed
        val timeMillis = (timeHours * 3600 * 1000).toLong()
        return timeMillis + (CLEARANCE_BUFFER_SECONDS * 1000)
    }

    /**
     * Get traffic lights that need to be cleared (sorted by distance)
     */
    fun getLightsRequiringClearance(
        vehicleTracking: VehicleTrackingData,
        allTrafficLights: List<TrafficLight>
    ): List<TrafficLight> {
        return allTrafficLights
            .filter { light ->
                val distance = calculateDistance(vehicleTracking.currentPosition, light.position)
                distance in MIN_CLEARANCE_DISTANCE_KM..CLEARANCE_DISTANCE_KM &&
                        !hasVehiclePassedLight(
                            vehicleTracking.currentPosition,
                            vehicleTracking.destination,
                            light.position
                        )
            }
            .sortedBy { it.distanceFromVehicle }
    }

    /**
     * Simulate vehicle movement along path (for testing/demo)
     * Returns new position based on speed and time elapsed
     */
    fun simulateVehicleMovement(
        currentPos: LocationCoordinates,
        destination: LocationCoordinates,
        routePath: List<LocationCoordinates>,
        speedKmh: Double,
        elapsedTimeSeconds: Double
    ): LocationCoordinates {
        val distanceTraveled = (speedKmh / 3600.0) * elapsedTimeSeconds // km

        // Find new position along route
        var accumulatedDistance = 0.0
        for (i in 0 until routePath.size - 1) {
            val segmentStart = if (i == 0) currentPos else routePath[i]
            val segmentEnd = routePath[i + 1]
            val segmentLength = calculateDistance(segmentStart, segmentEnd)

            if (accumulatedDistance + segmentLength >= distanceTraveled) {
                val remainingDistance = distanceTraveled - accumulatedDistance
                val fraction = remainingDistance / segmentLength
                return interpolatePosition(segmentStart, segmentEnd, fraction)
            }

            accumulatedDistance += segmentLength
        }

        // Reached destination
        return destination
    }
}
