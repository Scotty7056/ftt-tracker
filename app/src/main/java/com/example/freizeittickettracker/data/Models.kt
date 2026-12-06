package com.example.freizeittickettracker.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.LocalDate

fun Double.formatEuro(): String = "%.2f €".format(this)

/**
 * Saison, zu der ein Datum gehört. Die Freizeitticket-Saison läuft vom 1. Oktober bis 30. September.
 * Format: "2025/2026" (so wird sie auch in der Datenbank gespeichert).
 */
fun getSeasonForDate(date: LocalDate): String {
    val year = date.year
    return if (date.monthValue >= 10) "$year/${year + 1}" else "${year - 1}/$year"
}

fun determineSeason(date: LocalDate): String = getSeasonForDate(date)

enum class VenueCategory(val displayName: String, val iconLabel: String) {
    SKI("Skigebiet / Bergbahn", "⛷️ Ski"),
    SLED("Rodelbahn", "🛷 Rodeln"),
    ICE("Eislaufen / Eissport", "⛸️ Eislaufen"),
    POOL("Hallenbad / Badesee", "🏊 Bäder"),
    CULTURE("Kultur & Sehenswürdigkeit", "🏛️ Kultur")
}

data class Venue(
    val id: String,
    val name: String,
    val category: VenueCategory,
    val latitude: Double,
    val longitude: Double,
    val normalTicketPrice: Double,
    val geofenceRadiusMeters: Int = 1000,
    val subtitle: String = ""
)

/**
 * Preise Saison 2026/27 laut freizeitticket.at/ticket/preise (Stand 12/2026).
 * familyNormalPrice/familyEarlyBirdPrice: Familienpreis beim gemeinsamen Kauf mit einem Elternteil (Erwachsenenticket).
 */
enum class TarifCategory(
    val label: String,
    val normalPrice: Double,
    val earlyBirdPrice: Double,
    val familyNormalPrice: Double? = null,
    val familyEarlyBirdPrice: Double? = null
) {
    ADULT("Erwachsene (1962–2002)", 908.0, 789.0),
    U23("U23 (2003–2007)", 817.0, 710.0, 588.0, 511.0),
    YOUTH("Jugend (2008–2010)", 726.0, 631.0, 447.0, 389.0),
    CHILD("Kinder (ab 2011)", 472.0, 410.0, 178.0, 155.0),
    SENIOR("Senioren (bis 1961)", 862.0, 750.0),
    HANDICAPPED("Menschen mit Behinderung", 681.0, 592.0)
}

data class TicketConfig(
    val category: TarifCategory = TarifCategory.U23,
    val isEarlyBird: Boolean = true
) {
    fun getPrice(): Double = if (isEarlyBird) category.earlyBirdPrice else category.normalPrice
    fun toEntity(): TicketConfigEntity = TicketConfigEntity(
        id = 1,
        categoryName = category.name,
        isEarlyBird = isEarlyBird
    )
}

@Entity(tableName = "ticket_config")
data class TicketConfigEntity(
    @PrimaryKey val id: Int = 1,
    val categoryName: String,
    val isEarlyBird: Boolean
) {
    fun toModel(): TicketConfig {
        val cat = try {
            TarifCategory.valueOf(categoryName)
        } catch (_: Exception) {
            TarifCategory.U23
        }
        return TicketConfig(category = cat, isEarlyBird = isEarlyBird)
    }
}

@Entity(tableName = "visits")
@Serializable
data class VisitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val venueId: String,
    val venueName: String,
    val category: String,
    @Serializable(with = LocalDateSerializer::class)
    val date: LocalDate,
    val savedAmount: Double,
    val notes: String = "",
    val season: String = determineSeason(date)
)

data class DashboardStats(
    val season: String = determineSeason(LocalDate.now()),
    val tarifTitle: String = "U23 (Vorverkauf)",
    val purchasePrice: Double = 710.0,
    val totalValueSaved: Double = 0.0,
    val remainingToAmortize: Double = 710.0,
    val netSavings: Double = 0.0,
    val amortizationProgress: Float = 0f,
    val isAmortized: Boolean = false,
    val totalVisits: Int = 0,
    val availableSeasons: List<String> = listOf(determineSeason(LocalDate.now()))
)

data class CategoryShareStat(
    val category: VenueCategory,
    val count: Int,
    val totalSaved: Double,
    val percentage: Float
)

data class VenueTopStat(
    val venueName: String,
    val count: Int,
    val totalSaved: Double
)