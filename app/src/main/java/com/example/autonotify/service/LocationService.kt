package com.example.autonotify.service

import android.Manifest
import android.app.Service
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.IBinder
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.example.autonotify.Data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.google.android.gms.location.*

class LocationService : Service() {

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    companion object {
        private const val MATCHING_RADIUS_METERS = 100.0f // Adjust as needed
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                for (location in result.locations) {
                    handleLocationUpdate(location)
                }
            }
        }

        startLocationUpdates()
    }

    private fun startLocationUpdates() {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY, 10_000L
        ).build()

        if (ActivityCompat.checkSelfPermission(
                this, Manifest.permission.ACCESS_FINE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) return

        fusedLocationClient.requestLocationUpdates(request, locationCallback, mainLooper)
    }

    private fun handleLocationUpdate(currentLocation: Location) {
        CoroutineScope(Dispatchers.IO).launch {
            val db = AppDatabase.getDatabase(applicationContext)
            val storedLocations = db.locationDao().getAll() // ✅ fixed

            for (storedLocation in storedLocations) {
                val distance = FloatArray(1)
                Location.distanceBetween(
                    currentLocation.latitude, currentLocation.longitude,
                    storedLocation.latitude, storedLocation.longitude,
                    distance
                )

                val distanceInMeters = distance[0]
                Log.d("LocationService", "Distance to '${storedLocation.title}': $distanceInMeters meters")

                if (distanceInMeters < MATCHING_RADIUS_METERS) {
                    Log.d("LocationService", "MATCH! Within radius of ${storedLocation.title}. Sending SMS.")
                    sendSms(storedLocation.contacts, "Hello from ${storedLocation.title}!")
                }
            }
        }
    }

    private fun sendSms(phoneNumber: String, message: String) {
        try {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                Log.e("LocationService", "SEND_SMS permission not granted.")
                return
            }

            val smsManager: SmsManager = this.getSystemService(SmsManager::class.java)
            smsManager.sendTextMessage(phoneNumber, null, message, null, null)
            Log.i("LocationService", "SMS sent successfully to $phoneNumber.")
        } catch (e: Exception) {
            Log.e("LocationService", "SMS failed to send.", e)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        fusedLocationClient.removeLocationUpdates(locationCallback)
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
