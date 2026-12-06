package com.example.freizeittickettracker.data

import android.content.Context
import android.util.Log
import androidx.glance.appwidget.updateAll
import androidx.room.withTransaction
import com.example.freizeittickettracker.data.model.VisitPersonCrossRef
import com.example.freizeittickettracker.widget.FttTrackerWidget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/**
 * Einziger Weg, über den Besuche gespeichert, geändert oder gelöscht werden.
 * Dadurch bekommen alle Buchungen (App, Karte, Benachrichtigung, Widget) dieselbe
 * Personen-Zuordnung, denselben Duplikat-Check und eine Widget-Aktualisierung.
 */
class TrackerRepository(context: Context) {
    private val appContext = context.applicationContext
    private val db = AppDatabase.getDatabase(appContext)
    private val visitDao = db.visitDao()
    private val personDao = db.personDao()
    private val ticketConfigDao = db.ticketConfigDao()

    val allVisits: Flow<List<VisitEntity>> = visitDao.getAllVisits()

    val ticketConfigFlow: Flow<TicketConfig> = ticketConfigDao.getConfig().map { entity ->
        entity?.toModel() ?: TicketConfig()
    }

    suspend fun isBooked(venueId: String, date: LocalDate): Boolean =
        visitDao.countVisitsOn(venueId, date) > 0

    /** Personen, die bei Schnellbuchungen (Karte, Benachrichtigung, Widget) automatisch dabei sind. */
    suspend fun defaultPersonIds(): List<Long> {
        val persons = personDao.getAllPersonsSync()
        val defaults = persons.filter { it.isDefaultSelected }.map { it.id }
        return defaults.ifEmpty { persons.take(1).map { it.id } }
    }

    /**
     * Speichert einen neuen oder geänderten Besuch samt Personen in einer Transaktion.
     * @param personIds null = Standardpersonen verwenden
     * @return die ID des Besuchs
     */
    suspend fun saveVisit(visit: VisitEntity, personIds: List<Long>?): Long {
        val normalized = visit.copy(season = getSeasonForDate(visit.date))
        val ids = personIds ?: defaultPersonIds()
        val id = db.withTransaction {
            val visitId = if (normalized.id == 0L) {
                visitDao.insertVisit(normalized)
            } else {
                visitDao.updateVisit(normalized)
                normalized.id
            }
            personDao.deleteCrossRefsForVisit(visitId)
            ids.forEach { personDao.insertVisitPersonCrossRef(VisitPersonCrossRef(visitId, it)) }
            visitId
        }
        refreshWidgets()
        return id
    }

    /**
     * Schnellbuchung für heute. Bucht nicht doppelt.
     * @return true, wenn gebucht wurde; false, wenn der Ort heute schon gebucht war
     */
    suspend fun quickBook(venue: Venue, notes: String, date: LocalDate = LocalDate.now()): Boolean {
        if (isBooked(venue.id, date)) return false
        saveVisit(
            VisitEntity(
                venueId = venue.id,
                venueName = venue.name,
                category = venue.category.name,
                date = date,
                savedAmount = PriceSyncManager.getCustomPrice(appContext, venue.id, venue.normalTicketPrice),
                notes = notes
            ),
            personIds = null
        )
        return true
    }

    suspend fun deleteVisit(visit: VisitEntity) {
        visitDao.deleteVisit(visit)
        refreshWidgets()
    }

    /**
     * Importiert Besuche. Besuche, die es am selben Tag am selben Ort schon gibt, werden übersprungen.
     * @return Anzahl neu importierter Besuche
     */
    /**
     * Legt Profile aus dem Backup an, die es (nach Name) noch nicht gibt.
     * @return Anzahl neu angelegter Profile
     */
    suspend fun importPersons(persons: List<BackupPerson>): Int {
        val existing = personDao.getAllPersonsSync().map { it.name.trim().lowercase() }.toMutableSet()
        var created = 0
        persons.forEachIndexed { index, p ->
            if (existing.add(p.name.trim().lowercase())) {
                personDao.insertPerson(
                    com.example.freizeittickettracker.data.model.PersonProfile(
                        name = p.name.trim(),
                        birthYear = p.birthYear,
                        customTicketPrice = p.customTicketPrice,
                        isEarlyBird = p.isEarlyBird,
                        isFamilyPackageApplied = p.isFamilyPackageApplied,
                        isDefaultSelected = p.isDefaultSelected,
                        sortOrder = index
                    )
                )
                created++
            }
        }
        return created
    }

    suspend fun importVisits(entries: List<BackupEntry>): Int {
        val personsByName = personDao.getAllPersonsSync().associateBy { it.name.trim().lowercase() }
        val defaults = defaultPersonIds()
        val existingByKey = visitDao.getAllVisitsList().associateBy { it.venueId to it.date }.toMutableMap()
        var imported = 0
        db.withTransaction {
            for (entry in entries) {
                val v = entry.visit
                // Teilnehmer aus der Datei; ohne Angabe die Standardpersonen (wie bei Schnellbuchungen)
                val personIds = entry.personNames
                    .mapNotNull { personsByName[it.trim().lowercase()]?.id }
                    .ifEmpty { defaults }

                val existing = existingByKey[v.venueId to v.date]
                if (existing != null) {
                    // Besuch gibt es schon: nur fehlende Personen ergänzen (z. B. Profile erst nach dem ersten Import angelegt)
                    if (personDao.getPersonIdsForVisit(existing.id).isEmpty()) {
                        personIds.forEach { personDao.insertVisitPersonCrossRef(VisitPersonCrossRef(existing.id, it)) }
                    }
                    continue
                }
                val newVisit = v.copy(id = 0, season = getSeasonForDate(v.date))
                val visitId = visitDao.insertVisit(newVisit)
                existingByKey[v.venueId to v.date] = newVisit.copy(id = visitId)
                personIds.forEach { personDao.insertVisitPersonCrossRef(VisitPersonCrossRef(visitId, it)) }
                imported++
            }
        }
        if (imported > 0) refreshWidgets()
        return imported
    }

    suspend fun saveTicketConfig(config: TicketConfig) {
        ticketConfigDao.saveConfig(config.toEntity())
        refreshWidgets()
    }

    suspend fun refreshWidgets() {
        try {
            FttTrackerWidget().updateAll(appContext)
        } catch (e: Exception) {
            Log.w("FTT_WIDGET", "Widget-Aktualisierung fehlgeschlagen", e)
        }
    }
}
