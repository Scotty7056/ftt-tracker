package com.example.freizeittickettracker.util

import com.example.freizeittickettracker.data.Venue
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GeoUtils {
    private const val EARTH_RADIUS_KM = 6371.0

    /** Luftlinie zwischen zwei Koordinaten in Kilometern (Haversine). */
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        return EARTH_RADIUS_KM * 2 * atan2(sqrt(a), sqrt(1 - a))
    }

    /** Der nächstgelegene Ort, dessen Geofence-Radius den Standort enthält, sonst null. */
    fun venueAt(lat: Double, lon: Double, venues: List<Venue>): Venue? =
        venues
            .map { it to distanceKm(lat, lon, it.latitude, it.longitude) * 1000.0 }
            .filter { (venue, meters) -> meters <= venue.geofenceRadiusMeters }
            .minByOrNull { it.second }
            ?.first
}
