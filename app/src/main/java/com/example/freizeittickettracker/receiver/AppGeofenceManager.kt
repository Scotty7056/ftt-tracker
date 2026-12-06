package com.example.freizeittickettracker.receiver

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.example.freizeittickettracker.data.Venue
import com.example.freizeittickettracker.data.VenueCatalog
import com.example.freizeittickettracker.util.GeoUtils
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

/**
 * Registriert Geofences für die Partner-Orte.
 *
 * Android erlaubt höchstens 100 aktive Geofences pro App. Der Katalog hat mehr Orte,
 * deshalb werden nur die [MAX_GEOFENCES] nächstgelegenen Orte registriert. Bei jedem
 * App-Start, nach dem Booten, nach einem App-Update und bei jedem Geofence-Ereignis
 * wird die Auswahl anhand des aktuellen Standorts neu berechnet.
 */
class AppGeofenceManager(context: Context) {
    private val appContext = context.applicationContext
    private val client = LocationServices.getGeofencingClient(appContext)

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(appContext, GeofenceBroadcastReceiver::class.java)
        PendingIntent.getBroadcast(
            appContext,
            1001,
            intent,
            // Geofencing benötigt einen veränderbaren PendingIntent, damit Play Services die Event-Daten anhängen kann.
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    fun hasRequiredPermissions(): Boolean {
        val fine = ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!fine) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return ContextCompat.checkSelfPermission(appContext, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    /**
     * Ermittelt den letzten bekannten Standort und registriert die nächstgelegenen Orte.
     * Ohne Standort wird um Innsbruck herum registriert.
     */
    @SuppressLint("MissingPermission")
    fun registerAllVenues(onSuccess: () -> Unit = {}, onFailure: (Exception) -> Unit = {}) {
        if (!hasRequiredPermissions()) {
            Log.i(TAG, "Geofences nicht registriert: Standortberechtigung (Hintergrund) fehlt")
            return
        }
        LocationServices.getFusedLocationProviderClient(appContext).lastLocation
            .addOnSuccessListener { loc -> registerNearest(loc, onSuccess, onFailure) }
            .addOnFailureListener { registerNearest(null, onSuccess, onFailure) }
    }

    @SuppressLint("MissingPermission")
    fun registerNearest(location: Location?, onSuccess: () -> Unit = {}, onFailure: (Exception) -> Unit = {}) {
        if (!hasRequiredPermissions()) return

        val lat = location?.latitude ?: DEFAULT_LAT
        val lon = location?.longitude ?: DEFAULT_LON
        val selected = selectNearestVenues(VenueCatalog.venues, lat, lon, MAX_GEOFENCES)

        val geofences = selected.map { venue ->
            Geofence.Builder()
                .setRequestId(venue.id)
                .setCircularRegion(venue.latitude, venue.longitude, venue.geofenceRadiusMeters.toFloat())
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                // Benachrichtigung erst nach 15 Minuten Verweildauer (verhindert Fehlalarme bei Durchfahrt)
                .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_DWELL)
                .setLoiteringDelay(LOITERING_DELAY_MS)
                .build()
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_DWELL)
            .addGeofences(geofences)
            .build()

        // Erst alte Geofences entfernen, damit das Limit nie überschritten wird.
        client.removeGeofences(geofencePendingIntent).addOnCompleteListener {
            client.addGeofences(request, geofencePendingIntent)
                .addOnSuccessListener {
                    Log.i(TAG, "${geofences.size} Geofences registriert")
                    onSuccess()
                }
                .addOnFailureListener { e ->
                    Log.e(TAG, "Geofences konnten nicht registriert werden", e)
                    onFailure(e)
                }
        }
    }

    fun removeAllVenues() {
        client.removeGeofences(geofencePendingIntent)
    }

    companion object {
        private const val TAG = "FTT_GEOFENCE"

        /** Android-Limit ist 100 pro App; etwas Puffer lassen. */
        const val MAX_GEOFENCES = 90
        const val LOITERING_DELAY_MS = 15 * 60 * 1000

        private const val DEFAULT_LAT = 47.2692
        private const val DEFAULT_LON = 11.4041

        fun selectNearestVenues(venues: List<Venue>, lat: Double, lon: Double, max: Int): List<Venue> =
            venues.sortedBy { GeoUtils.distanceKm(lat, lon, it.latitude, it.longitude) }.take(max)
    }
}
