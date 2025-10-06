package com.example.autonotify.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.autonotify.service.LocationService

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            context.startService(Intent(context, LocationService::class.java))
        }
    }
}
