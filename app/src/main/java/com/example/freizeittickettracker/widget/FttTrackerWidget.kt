package com.example.freizeittickettracker.widget

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.freizeittickettracker.util.GeoUtils
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.freizeittickettracker.data.*
import com.example.freizeittickettracker.ui.MainActivity
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.LocalDate

class FttTrackerWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = AppDatabase.getDatabase(context)
        val baseConfig = db.ticketConfigDao().getConfig().firstOrNull()?.toModel() ?: TicketConfig()
        // Nur die laufende Saison zÃ¤hlt gegen den Kaufpreis dieser Saison
        val season = getSeasonForDate(LocalDate.now())
        val visits = (db.visitDao().getAllVisits().firstOrNull() ?: emptyList())
            .filter { getSeasonForDate(it.date) == season }

        val purchasePrice = SeasonTarifStore(context).purchasePrice(season, baseConfig)
        val totalSaved = visits.sumOf { it.countedSaving }
        val remaining = (purchasePrice - totalSaved).coerceAtLeast(0.0)
        val progress = if (purchasePrice > 0) (totalSaved / purchasePrice).toFloat().coerceIn(0f, 1f) else 0f
        val isAmortized = totalSaved >= purchasePrice

        provideContent {
            GlanceTheme {
                Box(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color(0xFF0F1E2E))
                        .cornerRadius(20.dp)
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Header mit Klick zur App
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .clickable(actionStartActivity<MainActivity>()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "FTT Tracker",
                                style = TextStyle(
                                    color = ColorProvider(androidx.compose.ui.graphics.Color.White),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = GlanceModifier.defaultWeight())
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = TextStyle(
                                    color = ColorProvider(
                                        if (isAmortized) androidx.compose.ui.graphics.Color(0xFF10B981)
                                        else androidx.compose.ui.graphics.Color(0xFF00B4D8)
                                    ),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }

                        Spacer(modifier = GlanceModifier.height(4.dp))

                        // Betrag und 1-Tap Einbuchen Button
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .clickable(actionStartActivity<MainActivity>())
                            ) {
                                Text(
                                    text = totalSaved.formatEuro(),
                                    style = TextStyle(
                                        color = ColorProvider(androidx.compose.ui.graphics.Color.White),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = if (isAmortized) "ðŸŽ‰ Amortisiert!" else "Noch ${remaining.formatEuro()}",
                                    style = TextStyle(
                                        color = ColorProvider(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f)),
                                        fontSize = 10.sp
                                    )
                                )
                            }

                            // 1-Tap Action Button
                            Box(
                                modifier = GlanceModifier
                                    .background(androidx.compose.ui.graphics.Color(0xFF0077B6))
                                    .cornerRadius(12.dp)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .clickable(actionRunCallback<QuickBookNearbyActionCallback>()),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "âš¡",
                                        style = TextStyle(fontSize = 11.sp)
                                    )
                                    Spacer(modifier = GlanceModifier.width(4.dp))
                                    Text(
                                        text = "+ Einbuchen",
                                        style = TextStyle(
                                            color = ColorProvider(androidx.compose.ui.graphics.Color.White),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }

                        Spacer(modifier = GlanceModifier.height(8.dp))

                        // Fortschrittsbalken
                        LinearProgressIndicator(
                            progress = progress,
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .cornerRadius(3.dp),
                            color = ColorProvider(
                                if (isAmortized) androidx.compose.ui.graphics.Color(0xFF10B981)
                                else androidx.compose.ui.graphics.Color(0xFF00B4D8)
                            ),
                            backgroundColor = ColorProvider(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.2f))
                        )

                        Spacer(modifier = GlanceModifier.height(4.dp))

                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .clickable(actionStartActivity<MainActivity>())
                        ) {
                            Text(
                                text = "${visits.size} erfasste AusflÃ¼ge",
                                style = TextStyle(
                                    color = ColorProvider(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f)),
                                    fontSize = 10.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

class QuickBookNearbyActionCallback : ActionCallback {
    @SuppressLint("MissingPermission")
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val location = try {
            LocationServices.getFusedLocationProviderClient(context).lastLocation.await()
        } catch (_: Exception) {
            null
        }

        // Nur buchen, wenn der Standort aktuell ist und innerhalb eines Partner-Geofences liegt.
        val isFresh = location != null &&
            System.currentTimeMillis() - location.time < MAX_LOCATION_AGE_MS
        val targetVenue = if (isFresh) {
            GeoUtils.venueAt(location!!.latitude, location.longitude, VenueCatalog.venues)
        } else {
            null
        }

        if (targetVenue == null) {
            showToast(context, "Kein Partner in der Nähe erkannt. Bitte in der App einbuchen.")
            val intent = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            return
        }

        val booked = TrackerRepository(context).quickBook(
            targetVenue,
            notes = "1-Tap Schnellbuchung via Homescreen-Widget"
        )
        if (booked) {
            val price = PriceSyncManager.getCustomPrice(context, targetVenue.id, targetVenue.normalTicketPrice)
            showToast(context, "✅ ${targetVenue.name} (+${price.formatEuro()}) eingebucht!")
        } else {
            showToast(context, "${targetVenue.name} wurde heute bereits verbucht!")
        }
    }

    private suspend fun showToast(context: Context, text: String) {
        withContext(Dispatchers.Main) {
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val MAX_LOCATION_AGE_MS = 30 * 60 * 1000L
    }
}


class FttTrackerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FttTrackerWidget()
}
