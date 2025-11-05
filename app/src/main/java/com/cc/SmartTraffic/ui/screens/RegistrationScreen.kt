package com.cc.SmartTraffic.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cc.SmartTraffic.R
import com.cc.SmartTraffic.data.model.VehicleType
import com.cc.SmartTraffic.ui.viewmodel.VehicleViewModel

/**
 * Registration screen for emergency vehicles
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegistrationScreen(
    viewModel: VehicleViewModel,
    onNavigateToMap: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val vehicleNumber by viewModel.vehicleNumber.collectAsState()
    val vehicleType by viewModel.vehicleType.collectAsState()
    val driverName by viewModel.driverName.collectAsState()
    val contactNumber by viewModel.contactNumber.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.register_vehicle),
                        fontWeight = FontWeight.Bold
                    )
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
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Vehicle Information",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = vehicleNumber,
                onValueChange = viewModel::updateVehicleNumber,
                label = { Text(stringResource(R.string.vehicle_number)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Text(
                text = stringResource(R.string.vehicle_type),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )

            VehicleType.values().forEach { type ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectable(
                            selected = vehicleType == type,
                            onClick = { viewModel.updateVehicleType(type) }
                        ),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (vehicleType == type)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surface
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = vehicleType == type,
                            onClick = { viewModel.updateVehicleType(type) }
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = type.displayName(),
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            }

            OutlinedTextField(
                value = driverName,
                onValueChange = viewModel::updateDriverName,
                label = { Text(stringResource(R.string.driver_name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = contactNumber,
                onValueChange = viewModel::updateContactNumber,
                label = { Text(stringResource(R.string.contact_number)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = onNavigateToMap,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp),
                enabled = vehicleNumber.isNotBlank() && driverName.isNotBlank() && contactNumber.isNotBlank()
            ) {
                Text(
                    text = stringResource(R.string.proceed_to_map),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
