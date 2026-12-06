package com.example.freizeittickettracker

import com.example.freizeittickettracker.data.AutoBackupManager
import com.example.freizeittickettracker.data.VenueCatalog
import com.example.freizeittickettracker.data.VisitEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class AutoBackupManagerTest {

    private val venue = VenueCatalog.venues.first()

    @Test
    fun roundTripKeepsAllFieldsIncludingSpecialCharacters() {
        val visit = VisitEntity(
            id = 7,
            venueId = venue.id,
            venueName = venue.name,
            category = venue.category.name,
            date = LocalDate.of(2026, 1, 15),
            savedAmount = 48.5,
            notes = "Pulver; \"super\" Tag\nmit Zeilenumbruch"
        )
        val csv = AutoBackupManager.exportCsv(listOf(visit), mapOf(7L to listOf("Anna", "Ben")))
        val parsed = AutoBackupManager.parseCsv(csv)

        assertEquals(1, parsed.size)
        val entry = parsed.first()
        assertEquals(venue.id, entry.visit.venueId)
        assertEquals(venue.name, entry.visit.venueName)
        assertEquals(LocalDate.of(2026, 1, 15), entry.visit.date)
        assertEquals("2025/2026", entry.visit.season)
        assertEquals(48.5, entry.visit.savedAmount, 0.001)
        assertEquals(visit.notes, entry.visit.notes)
        assertEquals(listOf("Anna", "Ben"), entry.personNames)
    }

    @Test
    fun importsLegacyFileWithoutHeaderAndGermanDate() {
        val csv = "15.01.26;${venue.name};${venue.category.name};48,50;2025/2026;Notiz\n"
        val parsed = AutoBackupManager.parseCsv(csv)
        assertEquals(1, parsed.size)
        assertEquals(venue.id, parsed.first().visit.venueId)
        assertEquals(48.5, parsed.first().visit.savedAmount, 0.001)
    }

    @Test
    fun skipsRowsWithInvalidDate() {
        val csv = "Datum;Gebiet\nkein-datum;${venue.name}\n2026-02-01;${venue.name}\n"
        val parsed = AutoBackupManager.parseCsv(csv)
        assertEquals(1, parsed.size)
        assertTrue(parsed.all { it.visit.date == LocalDate.of(2026, 2, 1) })
    }

    @Test
    fun handlesUtf8BomAndCommaDelimiter() {
        val csv = "﻿Datum,Gebiet,Ersparnis\n2026-02-01,${venue.name},10.0\n"
        val parsed = AutoBackupManager.parseCsv(csv)
        assertEquals(1, parsed.size)
        assertEquals(10.0, parsed.first().visit.savedAmount, 0.001)
    }
}
