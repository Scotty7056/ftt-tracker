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

    fun calculateTicketPrice(
        person: PersonProfile,
        season: String,
        childIndexInFamily: Int = 0
    ): Double {
        if (person.customTicketPrice != null) return person.customTicketPrice

        val cat = resolveCategory(person.birthYear, season)
        if (person.isFamilyPackageApplied && cat == TarifCategory.CHILD && childIndexInFamily >= 3) {
            return 0.0
        }

        return if (person.isEarlyBird) cat.earlyBirdPrice else cat.normalPrice
    }
}
