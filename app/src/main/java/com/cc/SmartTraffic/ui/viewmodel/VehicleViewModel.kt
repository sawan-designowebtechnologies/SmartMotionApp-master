package com.cc.SmartTraffic.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cc.SmartTraffic.data.model.EmergencyVehicle
import com.cc.SmartTraffic.data.model.LocationCoordinates
import com.cc.SmartTraffic.data.model.UiState
import com.cc.SmartTraffic.data.model.VehicleType
import com.cc.SmartTraffic.data.repository.VehicleRepository
import com.google.firebase.firestore.GeoPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ViewModel for vehicle registration and management
 */
@HiltViewModel
class VehicleViewModel @Inject constructor(
    private val vehicleRepository: VehicleRepository
) : ViewModel() {

    // Registration form state
    private val _vehicleNumber = MutableStateFlow("")
    val vehicleNumber: StateFlow<String> = _vehicleNumber.asStateFlow()

    private val _vehicleType = MutableStateFlow(VehicleType.AMBULANCE)
    val vehicleType: StateFlow<VehicleType> = _vehicleType.asStateFlow()

    private val _driverName = MutableStateFlow("")
    val driverName: StateFlow<String> = _driverName.asStateFlow()

    private val _contactNumber = MutableStateFlow("")
    val contactNumber: StateFlow<String> = _contactNumber.asStateFlow()

    private val _destination = MutableStateFlow<LocationCoordinates?>(null)
    val destination: StateFlow<LocationCoordinates?> = _destination.asStateFlow()

    // Save vehicle state
    private val _saveVehicleState = MutableStateFlow<UiState<String>>(UiState.Idle)
    val saveVehicleState: StateFlow<UiState<String>> = _saveVehicleState.asStateFlow()

    // Active vehicles list state
    private val _activeVehiclesState =
        MutableStateFlow<UiState<List<EmergencyVehicle>>>(UiState.Idle)
    val activeVehiclesState: StateFlow<UiState<List<EmergencyVehicle>>> =
        _activeVehiclesState.asStateFlow()

    /**
     * Update registration form fields
     */
    fun updateVehicleNumber(value: String) {
        _vehicleNumber.value = value
    }

    fun updateVehicleType(value: VehicleType) {
        _vehicleType.value = value
    }

    fun updateDriverName(value: String) {
        _driverName.value = value
    }

    fun updateContactNumber(value: String) {
        _contactNumber.value = value
    }

    fun updateDestination(coordinates: LocationCoordinates) {
        _destination.value = coordinates
    }

    /**
     * Validate registration form
     */
    private fun validateForm(): String? {
        return when {
            _vehicleNumber.value.isBlank() -> "Vehicle number is required"
            _driverName.value.isBlank() -> "Driver name is required"
            _contactNumber.value.isBlank() -> "Contact number is required"
            _destination.value == null -> "Destination is required"
            else -> null
        }
    }

    /**
     * Save emergency vehicle to Firestore
     */
    fun saveVehicle() {
        val validationError = validateForm()
        if (validationError != null) {
            _saveVehicleState.value = UiState.Error(validationError)
            return
        }

        val destination = _destination.value ?: return

        viewModelScope.launch {
            _saveVehicleState.value = UiState.Loading

            val vehicle = EmergencyVehicle(
                vehicleNumber = _vehicleNumber.value,
                vehicleType = _vehicleType.value,
                driverName = _driverName.value,
                contactNumber = _contactNumber.value,
                destination = GeoPoint(destination.latitude, destination.longitude),
                destinationAddress = "${destination.latitude}, ${destination.longitude}"
            )

            val result = vehicleRepository.saveVehicle(vehicle)
            _saveVehicleState.value = if (result.isSuccess) {
                UiState.Success(result.getOrNull() ?: "")
            } else {
                UiState.Error(result.exceptionOrNull()?.message ?: "Failed to save vehicle")
            }
        }
    }

    /**
     * Load active vehicles (for dashboard)
     */
    fun loadActiveVehicles() {
        viewModelScope.launch {
            _activeVehiclesState.value = UiState.Loading
            vehicleRepository.getActiveVehicles()
                .catch { e ->
                    _activeVehiclesState.value =
                        UiState.Error(e.message ?: "Failed to load vehicles")
                }
                .collect { vehicles ->
                    _activeVehiclesState.value = UiState.Success(vehicles)
                }
        }
    }

    /**
     * Reset registration form
     */
    fun resetRegistrationForm() {
        _vehicleNumber.value = ""
        _vehicleType.value = VehicleType.AMBULANCE
        _driverName.value = ""
        _contactNumber.value = ""
        _destination.value = null
        _saveVehicleState.value = UiState.Idle
    }

    /**
     * Reset save state
     */
    fun resetSaveState() {
        _saveVehicleState.value = UiState.Idle
    }
}
