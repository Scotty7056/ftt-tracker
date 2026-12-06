package com.example.freizeittickettracker.data

import android.content.Context
import java.time.LocalDate

/** Tarif und Kaufpreis je Saison (gespeichert in SharedPreferences "ftt_season_tarifs"). */
class SeasonTarifStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("ftt_season_tarifs", Context.MODE_PRIVATE)

    fun getTicketConfigForSeason(season: String, fallback: TicketConfig): TicketConfig {
        val catName = prefs.getString("tarif_cat_$season", null)
        val isEarly = prefs.getBoolean("tarif_early_$season", fallback.isEarlyBird)
        val cat = catName?.let { runCatching { TarifCategory.valueOf(it) }.getOrNull() } ?: fallback.category
        return TicketConfig(category = cat, isEarlyBird = isEarly)
    }

    fun saveTicketConfigForSeason(season: String, config: TicketConfig) {
        prefs.edit()
            .putString("tarif_cat_$season", config.category.name)
            .putBoolean("tarif_early_$season", config.isEarlyBird)
            .apply()
    }

    fun getHistoricalSeasonPrice(season: String, fallbackPrice: Double): Double {
        val saved = prefs.getFloat("custom_price_$season", -1f)
        return if (saved >= 0f) saved.toDouble() else fallbackPrice
    }

    fun getHistoricalSeasonLabel(season: String, fallbackLabel: String): String =
        prefs.getString("custom_label_$season", null) ?: fallbackLabel

    fun saveHistoricalSeasonConfig(season: String, price: Double, label: String) {
        prefs.edit()
            .putFloat("custom_price_$season", price.toFloat())
            .putString("custom_label_$season", label)
            .apply()
    }

    /** Kaufpreis der Saison: für vergangene Saisons der eingetragene Preis, sonst der Tarifpreis. */
    fun purchasePrice(season: String, baseConfig: TicketConfig): Double {
        val config = getTicketConfigForSeason(season, baseConfig)
        val isHistorical = season != getSeasonForDate(LocalDate.now())
        return if (isHistorical) getHistoricalSeasonPrice(season, config.getPrice()) else config.getPrice()
    }
}
