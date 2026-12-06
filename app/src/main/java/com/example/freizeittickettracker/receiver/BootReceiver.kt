package com.example.freizeittickettracker.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Geofences gehen bei Neustart und App-Update verloren und werden hier neu registriert. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val manager = AppGeofenceManager(context)
                if (manager.hasRequiredPermissions()) manager.registerAllVenues()
            }
        }
    }
}
