package com.example.autonotify.worker

import android.content.Context
import android.telephony.SmsManager
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.google.android.gms.location.Geofence
import com.example.autonotify.Data.AppDatabase

class NotifyWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    private val TAG = "NotifyWorker"

    companion object {
        const val KEY_TRANSITION_TYPE = "transition"
        const val KEY_PLACE_IDS = "placeIds"
    }

    override suspend fun doWork(): Result {
        val ids = inputData.getString(KEY_PLACE_IDS)?.split(",") ?: return Result.failure()
        val transition = inputData.getInt(KEY_TRANSITION_TYPE, 0)

        if (ids.isEmpty() || transition == 0) return Result.failure()

        val db = AppDatabase.getDatabase(applicationContext)
        val placeDao = db.placeDao()
        val contactDao = db.contactDao()

        ids.forEach { placeId ->
            try {
                val place = placeDao.getPlace(placeId)
                val contacts = contactDao.getContactsForPlace(placeId)

                val message = if (transition == Geofence.GEOFENCE_TRANSITION_EXIT) {
                    place.exitMessage
                } else {
                    place.enterMessage
                }

                Log.i(TAG, "Preparing SMS: '$message' for place: ${place.title}")

                contacts.forEach { contact ->
                    sendSMS(contact.phone, message)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error processing place $placeId: ${e.message}")
            }
        }
        return Result.success()
    }

    private fun sendSMS(phone: String, msg: String) {
        try {
            val smsManager: SmsManager =
                applicationContext.getSystemService(SmsManager::class.java)
            smsManager.sendTextMessage(phone, null, msg, null, null)
            Log.i(TAG, "SMS sent successfully to $phone")
        } catch (e: Exception) {
            Log.e(TAG, "SMS failed to send to $phone: ${e.message}")
        }
    }
}
