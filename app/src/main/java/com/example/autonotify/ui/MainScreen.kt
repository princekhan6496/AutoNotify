package com.example.autonotify.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.android.gms.location.FusedLocationProviderClient // ✅ ADDED: Import FLPC
import com.example.autonotify.Data.AppDatabase
import com.example.autonotify.util.GeofenceHelper
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    db: AppDatabase,
    geofenceHelper: GeofenceHelper,
    // ✅ CHANGED: Added Fused Location Client
    fusedLocationClient: FusedLocationProviderClient,
    permissionsGranted: Boolean,
    onRequestPermissions: () -> Unit
) {
    // ✅ CHANGED: Pass FLPC to the Factory
    val viewModel: LocationViewModel = viewModel(
        factory = LocationViewModelFactory(db, geofenceHelper, fusedLocationClient)
    )
    val placesUiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("AutoNotify Geofencing") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (permissionsGranted) {
                // ✅ CHANGED: Pass ViewModel to form
                AddPlaceForm(viewModel = viewModel)
                Spacer(modifier = Modifier.height(24.dp))
                Text(
                    "Registered Places (${placesUiState.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.align(Alignment.Start)
                )
                PlaceList(places = placesUiState, viewModel = viewModel)
            } else {
                PermissionNotGrantedScreen(onRequestPermissions)
            }
        }
    }
}

@Composable
fun PermissionNotGrantedScreen(onRequest: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Permissions Required",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "This app requires Location, Background Location, and SMS permissions to function correctly.",
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRequest) {
            Text("Grant Permissions")
        }
    }
}


// Factory to correctly initialize the ViewModel with dependencies
class LocationViewModelFactory(
    private val db: AppDatabase,
    private val geofenceHelper: GeofenceHelper,
    // ✅ ADDED: Fused Location Client to Factory
    private val fusedLocationClient: FusedLocationProviderClient
) : androidx.lifecycle.ViewModelProvider.Factory {
    override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(LocationViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            // ✅ CHANGED: Pass FLPC to ViewModel constructor
            return LocationViewModel(db, geofenceHelper, fusedLocationClient) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

@Composable
fun AddPlaceForm(viewModel: LocationViewModel) {
    var title by remember { mutableStateOf("") }
    var enterMessage by remember { mutableStateOf("") }
    var exitMessage by remember { mutableStateOf("") }
    val phoneNumbers = remember { mutableStateListOf("") }

    // ✅ ADDED: Collect current location state from ViewModel
    val currentLocation by viewModel.currentLocation.collectAsState()

    // Use fetched location if available, otherwise use manual input state
    var latitudeText by remember(currentLocation.latitude) {
        mutableStateOf(if (currentLocation.latitude != 0.0) String.format(Locale.US, "%.6f", currentLocation.latitude) else "")
    }
    var longitudeText by remember(currentLocation.longitude) {
        mutableStateOf(if (currentLocation.longitude != 0.0) String.format(Locale.US, "%.6f", currentLocation.longitude) else "")
    }

    // Default radius for the auto-fetched location is 100 meters
    val radiusText = "100.0"

    // --- Form Fields ---
    OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Place Title (e.g., Current Spot)") },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(8.dp))

    // ✅ CHANGED: Fetch location button
    Button(
        onClick = { viewModel.fetchCurrentLocation() },
        modifier = Modifier.fillMaxWidth().height(48.dp),
        enabled = !currentLocation.isFetching // Disable while loading
    ) {
        if (currentLocation.isFetching) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text("Fetching Location...")
        } else if (currentLocation.latitude != 0.0) {
            Icon(Icons.Default.LocationOn, contentDescription = "Location Found")
            Spacer(Modifier.width(8.dp))
            Text("Location Fetched! (Radius: ${radiusText}m)")
        } else {
            Icon(Icons.Default.LocationOn, contentDescription = "Fetch Current Location")
            Spacer(Modifier.width(8.dp))
            Text("Fetch Current Location (Radius: ${radiusText}m)")
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = latitudeText, onValueChange = { latitudeText = it },
            label = { Text("Latitude (Auto-filled)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            // ✅ CHANGED: Read-only if location is fetched
            readOnly = currentLocation.latitude != 0.0,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        OutlinedTextField(
            value = longitudeText, onValueChange = { longitudeText = it },
            label = { Text("Longitude (Auto-filled)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            // ✅ CHANGED: Read-only if location is fetched
            readOnly = currentLocation.longitude != 0.0,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = enterMessage, onValueChange = { enterMessage = it },
        label = { Text("Enter SMS Message") },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(8.dp))
    OutlinedTextField(
        value = exitMessage, onValueChange = { exitMessage = it },
        label = { Text("Exit SMS Message") },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(16.dp))

    // ... (Recipients list remains the same) ...
    Text("Recipients", style = MaterialTheme.typography.titleSmall)
    phoneNumbers.forEachIndexed { index, phone ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = phone,
                onValueChange = { phoneNumbers[index] = it },
                label = { Text("Recipient Phone #${index + 1}") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier.weight(1f)
            )
            if (phoneNumbers.size > 1) {
                IconButton(onClick = { phoneNumbers.removeAt(index) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Remove phone number")
                }
            }
        }
    }
    TextButton(
        onClick = { phoneNumbers.add("") },
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(Icons.Default.Add, contentDescription = "Add contact")
        Text("Add another recipient")
    }

    Spacer(modifier = Modifier.height(16.dp))

    Button(
        onClick = {
            val lat = latitudeText.toDoubleOrNull()
            val lon = longitudeText.toDoubleOrNull()
            val validPhones = phoneNumbers.filter { it.isNotBlank() }

            // Fixed radius for the auto-fetched location is 100 meters
            val radius = 100.0f

            if (title.isNotBlank() && lat != null && lon != null && validPhones.isNotEmpty() && enterMessage.isNotBlank() && exitMessage.isNotBlank()) {
                viewModel.addPlaceAndContacts(title, lat, lon, validPhones, enterMessage, exitMessage, radius)

                // Clear the form and reset location state
                title = ""
                enterMessage = ""
                exitMessage = ""
                phoneNumbers.clear()
                phoneNumbers.add("")
                viewModel.resetCurrentLocation() // Reset fetched location
            } else {
                // Show error message
            }
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Add New Geofence Location")
    }
}

@Composable
fun PlaceList(places: List<PlaceUiState>, viewModel: LocationViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        items(places, key = { it.id }) { place ->
            PlaceItem(place = place, onDelete = { viewModel.deletePlace(place.id) })
        }
    }
}

@Composable
fun PlaceItem(place: PlaceUiState, onDelete: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = place.title, style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(8.dp))

                if (place.contacts.isNotEmpty()) {
                    Text("Recipients:", style = MaterialTheme.typography.titleSmall)
                    place.contacts.forEach { contact ->
                        Text(
                            text = "- ${contact.phone}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    Text("No contacts assigned.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Enter: \"${place.enterMessage}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Exit: \"${place.exitMessage}\"",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Lat: ${String.format(Locale.US, "%.4f", place.latitude)}, Lon: ${String.format(Locale.US, "%.4f", place.longitude)} (Radius: ${place.radius.toInt()}m)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete Geofence",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}
