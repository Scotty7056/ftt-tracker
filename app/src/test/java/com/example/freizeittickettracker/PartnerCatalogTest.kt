package com.example.freizeittickettracker

import com.example.freizeittickettracker.data.VenueCatalog
import com.example.freizeittickettracker.data.VisitEntity
import com.example.freizeittickettracker.data.countedSaving
import com.example.freizeittickettracker.data.isPartnerVisit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PartnerCatalogTest {

    private fun visit(venueId: String) = VisitEntity(
        venueId = venueId, venueName = venueId, category = "SKI",
        date = LocalDate.of(2026, 1, 10), savedAmount = 50.0
    )

    @Test
    fun venueIdsAreUnique() {
        val ids = VenueCatalog.venues.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun formerNonPartnerDoesNotCount() {
        val v = visit("ski_soelden")
        assertFalse(v.isPartnerVisit)
        assertEquals(0.0, v.countedSaving, 0.001)
    }

    @Test
    fun partnerCountsFullAmount() {
        val v = visit("ski_nordkette")
        assertTrue(v.isPartnerVisit)
        assertEquals(50.0, v.countedSaving, 0.001)
    }
}
