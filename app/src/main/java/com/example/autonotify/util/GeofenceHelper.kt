package com.example.autonotify.util

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.example.autonotify.Data.model.Place
import com.example.autonotify.receiver.GeofenceBroadcastReceiver

class GeofenceHelper(private val context: Context) {

    private val TAG = "GeofenceHelper"
    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(context)

    fun addGeofence(place: Place) {
        val geofence = Geofence.Builder()
            .setRequestId(place.id)
            .setCircularRegion(place.latitude, place.longitude, place.radius)
            .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
            .setExpirationDuration(Geofence.NEVER_EXPIRE)
            .build()

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofence(geofence)
            .build()

        // FLAG_IMMUTABLE is required for Android 12+
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, place.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // The check for permissions must happen at runtime in MainActivity
        try {
            geofencingClient.addGeofences(request, pendingIntent)
                .addOnSuccessListener {
                    Log.i(TAG, "Geofence added for: ${place.title}")
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Failed to add geofence for ${place.title}", e)
                }
        } catch (e: SecurityException) {
            Log.e(TAG, "Location permission denied for geofencing.", e)
        }
    }

    fun removeGeofence(placeId: String) {
        geofencingClient.removeGeofences(listOf(placeId))
            .addOnSuccessListener {
                Log.i(TAG, "Geofence removed for ID: $placeId")
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Failed to remove geofence for ID: $placeId", e)
            }
    }
}