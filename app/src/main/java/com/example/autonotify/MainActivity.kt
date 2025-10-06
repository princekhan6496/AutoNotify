package com.example.autonotify

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices // ✅ ADDED: Import Location Services
import com.example.autonotify.Data.AppDatabase
import com.example.autonotify.ui.MainScreen
import com.example.autonotify.util.GeofenceHelper

class MainActivity : ComponentActivity() {

    private val tag = "PermissionRequest"

    // ✅ ADDED: Fused Location Provider Client (FLPC)
    private val fusedLocationClient by lazy { LocationServices.getFusedLocationProviderClient(this) }

    private val geofenceHelper by lazy { GeofenceHelper(this) }

    // Track permissions
    private val permissionsGranted = mutableStateOf(false)

    // Required permissions
    private val requiredPermissions = mutableListOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.SEND_SMS
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        }
    }.toTypedArray()

    private val requestPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { _ ->
            checkAndRequestPermissions()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                val db = remember { AppDatabase.getDatabase(this) }

                val arePermsGranted by permissionsGranted

                MainScreen(
                    db = db,
                    geofenceHelper = geofenceHelper,
                    // ✅ ADDED: Pass the Fused Location Client
                    fusedLocationClient = fusedLocationClient,
                    permissionsGranted = arePermsGranted,
                    onRequestPermissions = { checkAndRequestPermissions(requestIfMissing = true) }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        checkAndRequestPermissions(requestIfMissing = false)
    }

    private fun checkAndRequestPermissions(requestIfMissing: Boolean = true) {
        val permsToRequest = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }

        if (permsToRequest.isEmpty()) {
            if (!permissionsGranted.value) {
                Log.d(tag, "All permissions have been granted.")
                permissionsGranted.value = true
            }
        } else {
            permissionsGranted.value = false
            Log.w(tag, "Missing permissions: $permsToRequest")
            if (requestIfMissing) {
                requestPermissionLauncher.launch(permsToRequest.toTypedArray())
            }
        }
    }
}
