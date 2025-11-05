package com.cc.SmartTraffic.data.repository

import com.cc.SmartTraffic.data.model.EmergencyVehicle
import com.cc.SmartTraffic.data.model.VehicleStatus
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for emergency vehicle operations
 */
@Singleton
class VehicleRepository @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    companion object {
        private const val VEHICLES_COLLECTION = "emergency_vehicles"
    }

    /**
     * Save emergency vehicle to Firestore
     */
    suspend fun saveVehicle(vehicle: EmergencyVehicle): Result<String> {
        return try {
            val docRef = firestore.collection(VEHICLES_COLLECTION).document()
            val vehicleWithId = vehicle.copy(id = docRef.id)
            docRef.set(vehicleWithId.toMap()).await()
            Result.success(docRef.id)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get all active vehicles as Flow (real-time updates)
     */
    fun getActiveVehicles(): Flow<List<EmergencyVehicle>> = callbackFlow {
        val listener = firestore.collection(VEHICLES_COLLECTION)
            .whereEqualTo("status", VehicleStatus.ACTIVE.name)
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }

                val vehicles = snapshot?.documents?.mapNotNull { doc ->
                    try {
                        doc.toObject(EmergencyVehicle::class.java)
                    } catch (e: Exception) {
                        null
                    }
                } ?: emptyList()

                trySend(vehicles)
            }

        awaitClose { listener.remove() }
    }

    /**
     * Get vehicle by ID
     */
    suspend fun getVehicleById(vehicleId: String): Result<EmergencyVehicle?> {
        return try {
            val document = firestore.collection(VEHICLES_COLLECTION)
                .document(vehicleId)
                .get()
                .await()

            val vehicle = document.toObject(EmergencyVehicle::class.java)
            Result.success(vehicle)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Update vehicle status
     */
    suspend fun updateVehicleStatus(vehicleId: String, status: VehicleStatus): Result<Unit> {
        return try {
            firestore.collection(VEHICLES_COLLECTION)
                .document(vehicleId)
                .update("status", status.name)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Delete vehicle
     */
    suspend fun deleteVehicle(vehicleId: String): Result<Unit> {
        return try {
            firestore.collection(VEHICLES_COLLECTION)
                .document(vehicleId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
