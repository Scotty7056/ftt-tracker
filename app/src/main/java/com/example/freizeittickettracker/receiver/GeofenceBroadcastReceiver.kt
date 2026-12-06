package com.example.freizeittickettracker.receiver

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.example.freizeittickettracker.R
import com.example.freizeittickettracker.data.PriceSyncManager
import com.example.freizeittickettracker.data.TrackerRepository
import com.example.freizeittickettracker.data.VenueCatalog
import com.example.freizeittickettracker.data.formatEuro
import com.example.freizeittickettracker.ui.MainActivity
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) {
            Log.w(TAG, "Geofence-Fehler: ${event.errorCode}")
            return
        }

        if (event.geofenceTransition != Geofence.GEOFENCE_TRANSITION_DWELL) return

        val venue = event.triggeringGeofences
            ?.mapNotNull { VenueCatalog.findById(it.requestId) }
            ?.firstOrNull() ?: return

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                // Auswahl der registrierten Orte an den neuen Standort anpassen
                event.triggeringLocation?.let { AppGeofenceManager(context).registerNearest(it) }

                val repository = TrackerRepository(context)
                if (repository.isBooked(venue.id, LocalDate.now())) return@launch
                if (wasAlreadyNotifiedToday(context, venue.id)) return@launch

                val price = PriceSyncManager.getCustomPrice(context, venue.id, venue.normalTicketPrice)
                showInteractiveNotification(context, venue.id, venue.name, price)
            } catch (e: Exception) {
                Log.e(TAG, "Geofence-Ereignis konnte nicht verarbeitet werden", e)
            } finally {
                pending.finish()
            }
        }
    }

    private fun showInteractiveNotification(context: Context, venueId: String, venueName: String, price: Double) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Talstation-Erkennung",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Erinnert an das Einbuchen beim Erreichen einer Lift- oder Freizeitstation"
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            putExtra("EXTRA_OPEN_VENUE_ID", venueId)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            venueId.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val bookIntent = Intent(context, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_BOOK_VISIT
            putExtra(NotificationActionReceiver.EXTRA_VENUE_ID, venueId)
        }
        val bookPendingIntent = PendingIntent.getBroadcast(
            context,
            venueId.hashCode(),
            bookIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Bist du bei $venueName?")
            .setContentText("Jetzt Ausflug einbuchen (+${price.formatEuro()} Ersparnis)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppPendingIntent)
            .setAutoCancel(true)
            .addAction(R.drawable.ic_launcher_foreground, "✓ Jetzt einbuchen", bookPendingIntent)
            .build()

        notificationManager.notify(venueId.hashCode(), notification)
    }

    private fun wasAlreadyNotifiedToday(context: Context, venueId: String): Boolean {
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        val todayStr = LocalDate.now().toString()
        val key = "last_notified_$venueId"
        if (prefs.getString(key, null) == todayStr) return true
        prefs.edit().putString(key, todayStr).apply()
        return false
    }

    companion object {
        private const val TAG = "FTT_GEOFENCE"
        private const val CHANNEL_ID = "freizeitticket_geofence"
    }
}
