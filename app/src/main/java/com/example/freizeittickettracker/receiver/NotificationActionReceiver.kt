package com.example.freizeittickettracker.receiver

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.freizeittickettracker.data.TrackerRepository
import com.example.freizeittickettracker.data.VenueCatalog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_BOOK_VISIT) return
        val venueId = intent.getStringExtra(EXTRA_VENUE_ID) ?: return
        val venue = VenueCatalog.findById(venueId) ?: return

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(venueId.hashCode())

        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                TrackerRepository(context).quickBook(venue, notes = "Automatisch per Geotagging erfasst")
            } catch (e: Exception) {
                Log.e("FTT_NOTIFY", "Buchung aus Benachrichtigung fehlgeschlagen", e)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_BOOK_VISIT = "com.example.freizeittickettracker.ACTION_BOOK_VISIT"
        const val EXTRA_VENUE_ID = "EXTRA_VENUE_ID"
    }
}
