package com.example.autonotify.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.example.autonotify.worker.NotifyWorker
import com.google.android.gms.location.GeofenceStatusCodes
import com.google.android.gms.location.GeofencingEvent

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    private val tag = "GeofenceReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        val geofencingEvent = GeofencingEvent.fromIntent(intent)

        if (geofencingEvent == null) {
            Log.e(tag, "Geofencing event is null, ignoring.")
            return
        }

        if (geofencingEvent.hasError()) {
            val errorMessage = GeofenceStatusCodes.getStatusCodeString(geofencingEvent.errorCode)
            Log.e(tag, "Geofencing error: $errorMessage")
            return
        }

        val geofenceTransition = geofencingEvent.geofenceTransition

        // Get the IDs of the geofences that were triggered
        val triggeringGeofenceIds = geofencingEvent.triggeringGeofences
            ?.map { it.requestId }
            ?.joinToString(",") // Convert list of IDs to a single comma-separated string

        if (triggeringGeofenceIds.isNullOrEmpty()) {
            Log.w(tag, "No triggering geofence IDs found.")
            return
        }

        Log.d(tag, "Geofence triggered. IDs: $triggeringGeofenceIds. Transition: $geofenceTransition")

        // 1. Prepare Input Data for the Worker
        val workData = workDataOf(
            NotifyWorker.KEY_PLACE_IDS to triggeringGeofenceIds,
            NotifyWorker.KEY_TRANSITION_TYPE to geofenceTransition
        )

        // 2. Create the Work Request
        val workRequest = OneTimeWorkRequestBuilder<NotifyWorker>()
            .setInputData(workData)
            // Use setExpedited to signal this is time-sensitive work, helping with timely delivery
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        // 3. Enqueue the Work
        WorkManager.getInstance(context).enqueue(workRequest)

        // No need for goAsync() or pendingResult.finish() as WorkManager handles the persistence
        // and background thread execution, allowing the BroadcastReceiver to exit immediately.
        Log.i(tag, "Delegated geofence event to NotifyWorker.")
    }

    // 🛑 The private suspend fun handleEvent(...) is REMOVED to ensure the work is done by the Worker.
}