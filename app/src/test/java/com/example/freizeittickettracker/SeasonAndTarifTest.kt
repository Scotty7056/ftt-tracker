package com.example.freizeittickettracker

import com.example.freizeittickettracker.data.TarifCategory
import com.example.freizeittickettracker.data.getSeasonForDate
import com.example.freizeittickettracker.data.model.PersonProfile
import com.example.freizeittickettracker.domain.FamilyTarifEngine
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class SeasonAndTarifTest {

    @Test
    fun seasonStartsInOctober() {
        assertEquals("2025/2026", getSeasonForDate(LocalDate.of(2025, 10, 1)))
        assertEquals("2025/2026", getSeasonForDate(LocalDate.of(2026, 9, 30)))
        assertEquals("2024/2025", getSeasonForDate(LocalDate.of(2025, 9, 30)))
    }

    @Test
    fun categoriesMatchBirthYearRangesForSeason2025() {
        val season = "2025/2026"
        assertEquals(TarifCategory.CHILD, FamilyTarifEngine.resolveCategory(2011, season))
        assertEquals(TarifCategory.YOUTH, FamilyTarifEngine.resolveCategory(2010, season))
        assertEquals(TarifCategory.YOUTH, FamilyTarifEngine.resolveCategory(2008, season))
        assertEquals(TarifCategory.U23, FamilyTarifEngine.resolveCategory(2007, season))
        assertEquals(TarifCategory.U23, FamilyTarifEngine.resolveCategory(2003, season))
        assertEquals(TarifCategory.ADULT, FamilyTarifEngine.resolveCategory(2002, season))
        assertEquals(TarifCategory.ADULT, FamilyTarifEngine.resolveCategory(1962, season))
        assertEquals(TarifCategory.SENIOR, FamilyTarifEngine.resolveCategory(1961, season))
    }

    @Test
    fun categoriesShiftWithSeason() {
        assertEquals(TarifCategory.CHILD, FamilyTarifEngine.resolveCategory(2012, "2026/2027"))
        assertEquals(TarifCategory.YOUTH, FamilyTarifEngine.resolveCategory(2011, "2026/2027"))
    }

    @Test
    fun customPriceWinsAndFourthChildIsFree() {
        val custom = PersonProfile(name = "A", birthYear = 1990, customTicketPrice = 123.0)
        assertEquals(123.0, FamilyTarifEngine.calculateTicketPrice(custom, "2025/2026"), 0.001)

        val child = PersonProfile(name = "K", birthYear = 2015, isFamilyPackageApplied = true, isEarlyBird = false)
        assertEquals(TarifCategory.CHILD.normalPrice, FamilyTarifEngine.calculateTicketPrice(child, "2025/2026", 0), 0.001)
        assertEquals(0.0, FamilyTarifEngine.calculateTicketPrice(child, "2025/2026", 3), 0.001)
    }
}
