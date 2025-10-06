package com.example.autonotify.ui

import android.annotation.SuppressLint
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.tasks.CancellationTokenSource
import com.example.autonotify.Data.AppDatabase
import com.example.autonotify.Data.model.Place
import com.example.autonotify.Data.model.Contact
import com.example.autonotify.util.GeofenceHelper
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
// 🛑 REMOVED: Since it causes an Unresolved Reference error in this environment
// import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException


/**
 * Data class representing the state of the automatically fetched location.
 */
data class CurrentLocationState(
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val isFetching: Boolean = false,
    val error: String? = null
)

data class PlaceUiState(
    val id: String = "",
    val title: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val radius: Float = 0f,
    val enterMessage: String = "",
    val exitMessage: String = "",
    val contacts: List<Contact> = emptyList()
)

class LocationViewModel(
    private val db: AppDatabase,
    private val geofenceHelper: GeofenceHelper,
    // ✅ ADDED: Fused Location Provider Client
    private val fusedLocationClient: FusedLocationProviderClient
) : ViewModel() {

    private val TAG = "LocationViewModel"

    // ✅ ADDED: State flow for the current location
    private val _currentLocation = MutableStateFlow(CurrentLocationState())
    val currentLocation: StateFlow<CurrentLocationState> = _currentLocation.asStateFlow()

    // State flow holding the list of all places and their contacts for the UI
    val uiState: StateFlow<List<PlaceUiState>> = db.placeDao().getAllPlacesFlow()
        .map { places ->
            places.map { place ->
                // Note: getContactsForPlace is suspend and Room will handle the query efficiently
                val contacts = db.contactDao().getContactsForPlace(place.id)
                PlaceUiState(
                    id = place.id,
                    title = place.title,
                    latitude = place.latitude,
                    longitude = place.longitude,
                    radius = place.radius,
                    enterMessage = place.enterMessage,
                    exitMessage = place.exitMessage,
                    contacts = contacts
                )
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun resetCurrentLocation() {
        _currentLocation.value = CurrentLocationState()
    }

    /**
     * ✅ ADDED: Requests the current location from the Fused Location Provider Client.
     * Rewritten to use suspendCancellableCoroutine to resolve the 'await' reference error.
     */
    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation() = viewModelScope.launch {
        if (_currentLocation.value.isFetching) return@launch

        _currentLocation.value = CurrentLocationState(isFetching = true)

        try {
            // New way to safely get the location without the external .await() library
            val location = suspendCancellableCoroutine<android.location.Location?> { continuation ->
                val task = fusedLocationClient.getCurrentLocation(
                    LocationRequest.PRIORITY_HIGH_ACCURACY,
                    CancellationTokenSource().token
                )

                task.addOnSuccessListener { loc ->
                    continuation.resume(loc)
                }
                task.addOnFailureListener { exception ->
                    continuation.resumeWithException(exception)
                }

                // If the coroutine is cancelled, we can optionally cancel the task
                continuation.invokeOnCancellation {
                    // No direct cancellation method on FusedLocationProviderClient task needed here
                }
            }


            if (location != null) {
                Log.d(TAG, "Location fetched: ${location.latitude}, ${location.longitude}")
                _currentLocation.value = CurrentLocationState(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    isFetching = false
                )
            } else {
                Log.w(TAG, "Location was null.")
                _currentLocation.value = CurrentLocationState(
                    isFetching = false,
                    error = "Could not get current location. Try again."
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Location permission denied.", e)
            _currentLocation.value = CurrentLocationState(
                isFetching = false,
                error = "Location permission is required."
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching location.", e)
            _currentLocation.value = CurrentLocationState(
                isFetching = false,
                error = "Failed to fetch location: ${e.message}"
            )
        }
    }


    /**
     * Adds a new place and its associated contacts, then registers the geofence.
     */
    fun addPlaceAndContacts(
        title: String,
        lat: Double,
        lon: Double,
        phoneNumbers: List<String>,
        enterMessage: String,
        exitMessage: String,
        radius: Float // ✅ CHANGED: Radius is now passed explicitly (100m from UI)
    ) = viewModelScope.launch {
        // Create new Place with both enter and exit messages
        val newPlace = Place(
            title = title,
            latitude = lat,
            longitude = lon,
            radius = radius, // Use the provided radius (100m)
            enterMessage = enterMessage,
            exitMessage = exitMessage
        )
        db.placeDao().insert(newPlace)

        phoneNumbers.forEach { phone ->
            if (phone.isNotBlank()) {
                db.contactDao().insert(Contact(
                    name = "Recipient", // Simplified name
                    phone = phone,
                    message = enterMessage,
                    placeId = newPlace.id
                ))
            }
        }

        // Register the geofence
        geofenceHelper.addGeofence(
            place = newPlace
        )
    }

    /**
     * Deletes a place, its contacts, and removes the geofence.
     */
    fun deletePlace(placeId: String) = viewModelScope.launch {
        val placeToDelete = db.placeDao().getPlace(placeId)
        if (placeToDelete != null) {
            // Remove from Location Services
            geofenceHelper.removeGeofence(placeToDelete.id)
            // Delete from Room
            db.contactDao().deleteContactsByPlaceId(placeId)
            db.placeDao().delete(placeToDelete)
        }
    }
}
