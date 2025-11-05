package com.cc.SmartTraffic.data.model

import com.google.firebase.firestore.GeoPoint

/**
 * Emergency Vehicle data model
 * Maps to Firestore document structure
 */
data class EmergencyVehicle(
    val id: String = "",
    val vehicleNumber: String = "",
    val vehicleType: VehicleType = VehicleType.AMBULANCE,
    val driverName: String = "",
    val contactNumber: String = "",
    val destination: GeoPoint? = null,
    val destinationAddress: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val status: VehicleStatus = VehicleStatus.ACTIVE
) {
    // No-argument constructor for Firestore
    constructor() : this(
        id = "",
        vehicleNumber = "",
        vehicleType = VehicleType.AMBULANCE,
        driverName = "",
        contactNumber = "",
        destination = null,
        destinationAddress = "",
        timestamp = 0L,
        status = VehicleStatus.ACTIVE
    )

    /**
     * Convert to Map for Firestore
     */
    fun toMap(): Map<String, Any?> {
        return mapOf(
            "id" to id,
            "vehicleNumber" to vehicleNumber,
            "vehicleType" to vehicleType.name,
            "driverName" to driverName,
            "contactNumber" to contactNumber,
            "destination" to destination,
            "destinationAddress" to destinationAddress,
            "timestamp" to timestamp,
            "status" to status.name
        )
    }
}

/**
 * Vehicle types
 */
enum class VehicleType {
    AMBULANCE,
    FIRE_TRUCK,
    POLICE,
    OTHER;

    fun displayName(): String {
        return when (this) {
            AMBULANCE -> "Ambulance"
            FIRE_TRUCK -> "Fire Truck"
            POLICE -> "Police Vehicle"
            OTHER -> "Other Emergency"
        }
    }
}

/**
 * Vehicle status
 */
enum class VehicleStatus {
    ACTIVE,
    COMPLETED,
    CANCELLED
}
