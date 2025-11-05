package com.cc.SmartTraffic.data.model

import com.google.firebase.firestore.GeoPoint

/**
 * Traffic Light data model
 */
data class TrafficLight(
    val id: String = "",
    val position: LocationCoordinates,
    val state: TrafficLightState = TrafficLightState.RED,
    val distanceFromVehicle: Double = 0.0,
    val isCleared: Boolean = false,
    val clearedForVehicleId: String? = null,
    val clearanceTimestamp: Long? = null
)

/**
 * Traffic light states
 */
enum class TrafficLightState {
    RED,
    YELLOW,
    GREEN;

    fun getColor(): Long {
        return when (this) {
            RED -> 0xFFFF0000
            YELLOW -> 0xFFFFFF00
            GREEN -> 0xFF00FF00
        }
    }
}

/**
 * Vehicle tracking data with real-time position
 */
data class VehicleTrackingData(
    val vehicleId: String,
    val currentPosition: LocationCoordinates,
    val destination: LocationCoordinates,
    val routePath: List<LocationCoordinates>,
    val speed: Double = 0.0, // km/h
    val heading: Double = 0.0, // degrees
    val distanceToDestination: Double = 0.0, // km
    val estimatedTimeToArrival: Long = 0L, // milliseconds
    val nearbyTrafficLights: List<TrafficLight> = emptyList(),
    val clearedTrafficLights: List<String> = emptyList()
)

/**
 * Traffic light clearance request
 */
data class TrafficLightClearanceRequest(
    val vehicleId: String,
    val vehicleType: VehicleType,
    val trafficLightIds: List<String>,
    val expectedArrivalTimes: Map<String, Long>,
    val priority: Int = calculatePriority(vehicleType)
) {
    companion object {
        fun calculatePriority(vehicleType: VehicleType): Int {
            return when (vehicleType) {
                VehicleType.AMBULANCE -> 1
                VehicleType.FIRE_TRUCK -> 2
                VehicleType.POLICE -> 3
                VehicleType.OTHER -> 4
            }
        }
    }
}
