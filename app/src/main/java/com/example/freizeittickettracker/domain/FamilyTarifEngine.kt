package com.example.freizeittickettracker.domain

import com.example.freizeittickettracker.data.TarifCategory
import com.example.freizeittickettracker.data.model.PersonProfile
import java.time.LocalDate

object FamilyTarifEngine {

    /**
     * Tarifkategorie nach Jahrgang. Die Grenzen entsprechen den Jahrgängen in [TarifCategory]
     * (Saison 2025/2026: Kinder ab 2011, Jugend 2008–2010, U23 2003–2007, Erwachsene 1962–2002,
     * Senioren bis 1961) und verschieben sich jede Saison um ein Jahr.
     *
     * Gerechnet wird mit "Alter am Saisonbeginn" = Startjahr der Saison − Jahrgang.
     */
    fun resolveCategory(birthYear: Int, season: String): TarifCategory {
        val startYear = season.split("/").firstOrNull()?.trim()?.toIntOrNull() ?: LocalDate.now().year
        val age = startYear - birthYear

        return when {
            age <= 14 -> TarifCategory.CHILD
            age <= 17 -> TarifCategory.YOUTH
            age <= 22 -> TarifCategory.U23
            age >= 64 -> TarifCategory.SENIOR
            else -> TarifCategory.ADULT
        }
    }

    /**
     * Ticketpreis einer Person. Mit Familienpreis (gemeinsamer Kauf mit einem Elternteil) gelten für
     * Kinder, Jugend und U23 die reduzierten Familientarife.
     */
    fun calculateTicketPrice(person: PersonProfile, season: String): Double {
        person.customTicketPrice?.let { return it }

        val cat = resolveCategory(person.birthYear, season)
        if (person.isFamilyPackageApplied) {
            val family = if (person.isEarlyBird) cat.familyEarlyBirdPrice else cat.familyNormalPrice
            if (family != null) return family
        }
        return if (person.isEarlyBird) cat.earlyBirdPrice else cat.normalPrice
    }
}
