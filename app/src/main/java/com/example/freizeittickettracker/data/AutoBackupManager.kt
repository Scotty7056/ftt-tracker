package com.example.freizeittickettracker.data

import java.time.LocalDate

/** Ein Besuch aus einem Backup, mit den Namen der Personen, die dabei waren. */
data class BackupEntry(val visit: VisitEntity, val personNames: List<String>)

/** Ein Familienprofil aus dem Backup. */
data class BackupPerson(
    val name: String,
    val birthYear: Int,
    val isEarlyBird: Boolean = true,
    val customTicketPrice: Double? = null,
    val isFamilyPackageApplied: Boolean = false,
    val isDefaultSelected: Boolean = true
)

/** Vollständiger Inhalt einer Backup-Datei. */
data class BackupData(val entries: List<BackupEntry>, val persons: List<BackupPerson>)

/**
 * CSV-Backup (Semikolon-getrennt, Felder bei Bedarf in Anführungszeichen, UTF-8).
 *
 * Spalten: Datum;GebietID;Gebiet;Kategorie;Ersparnis;Saison;Notizen;Teilnehmer
 * Teilnehmer werden mit ", " getrennt. Der Import erkennt die Spalten am Kopf und liest
 * auch ältere Exporte ohne GebietID-Spalte sowie Dateien ohne Kopfzeile.
 */
object AutoBackupManager {
    private const val DELIMITER = ';'
    private val BOM = 0xFEFF.toChar().toString()
    private val HEADER = listOf("Datum", "GebietID", "Gebiet", "Kategorie", "Ersparnis", "Saison", "Notizen", "Teilnehmer")

    /** Markiert den Abschnitt mit den Familienprofilen am Ende der Datei. */
    private const val PERSONS_MARKER = "#PERSONEN"
    private val PERSON_HEADER = listOf("Name", "Jahrgang", "Fruehbucher", "EigenerPreis", "Familienpaket", "Standard")

    fun exportCsv(
        visits: List<VisitEntity>,
        personsByVisitId: Map<Long, List<String>> = emptyMap(),
        persons: List<com.example.freizeittickettracker.data.model.PersonProfile> = emptyList()
    ): String {
        val sb = StringBuilder()
        sb.append(HEADER.joinToString(DELIMITER.toString())).append("\r\n")
        for (v in visits.sortedBy { it.date }) {
            val row = listOf(
                v.date.toString(),
                v.venueId,
                v.venueName,
                v.category,
                v.savedAmount.toString(),
                v.season,
                v.notes,
                personsByVisitId[v.id].orEmpty().joinToString(", ")
            )
            sb.append(row.joinToString(DELIMITER.toString()) { quote(it) }).append("\r\n")
        }
        if (persons.isNotEmpty()) {
            sb.append("\r\n").append(PERSONS_MARKER).append("\r\n")
            sb.append(PERSON_HEADER.joinToString(DELIMITER.toString())).append("\r\n")
            for (p in persons.sortedBy { it.sortOrder }) {
                val row = listOf(
                    p.name,
                    p.birthYear.toString(),
                    if (p.isEarlyBird) "1" else "0",
                    p.customTicketPrice?.toString().orEmpty(),
                    if (p.isFamilyPackageApplied) "1" else "0",
                    if (p.isDefaultSelected) "1" else "0"
                )
                sb.append(row.joinToString(DELIMITER.toString()) { quote(it) }).append("\r\n")
            }
        }
        return sb.toString()
    }

    fun parseCsv(csvContent: String): List<BackupEntry> = parseBackup(csvContent).entries

    /** Liest Besuche und (falls vorhanden) den Personen-Abschnitt. */
    fun parseBackup(csvContent: String): BackupData {
        val all = csvContent.removePrefix(BOM)
        val lines = all.split("\n")
        val markerLine = lines.indexOfFirst { it.trim() == PERSONS_MARKER }
        if (markerLine < 0) return BackupData(parseVisits(all), emptyList())
        val visitPart = lines.subList(0, markerLine).joinToString("\n")
        val personPart = lines.subList(markerLine + 1, lines.size).joinToString("\n")
        return BackupData(parseVisits(visitPart), parsePersons(personPart))
    }

    private fun parsePersons(section: String): List<BackupPerson> {
        val rows = splitRows(section, DELIMITER).filter { row -> row.any { it.isNotBlank() } }
        return rows.drop(1).mapNotNull { r ->
            val name = r.getOrNull(0)?.trim().orEmpty()
            val year = r.getOrNull(1)?.trim()?.toIntOrNull() ?: return@mapNotNull null
            if (name.isBlank()) return@mapNotNull null
            BackupPerson(
                name = name,
                birthYear = year,
                isEarlyBird = r.getOrNull(2)?.trim() != "0",
                customTicketPrice = r.getOrNull(3)?.trim()?.replace(",", ".")?.toDoubleOrNull(),
                isFamilyPackageApplied = r.getOrNull(4)?.trim() == "1",
                isDefaultSelected = r.getOrNull(5)?.trim() != "0"
            )
        }
    }

    private fun parseVisits(content: String): List<BackupEntry> {
        val delimiter = detectDelimiter(content)
        val rows = splitRows(content, delimiter).filter { row -> row.any { it.isNotBlank() } }
        if (rows.isEmpty()) return emptyList()

        val headerRow = rows.first().map { it.trim().lowercase() }
        val hasHeader = headerRow.any { it == "datum" || it == "date" || it == "gebiet" || it == "venue" }
        val columns = if (hasHeader) mapColumns(headerRow) else LEGACY_COLUMNS
        val dataRows = if (hasHeader) rows.drop(1) else rows

        return dataRows.mapNotNull { parseRow(it, columns) }
    }

    private val LEGACY_COLUMNS = mapOf("date" to 0, "venue" to 1, "category" to 2, "amount" to 3, "season" to 4, "notes" to 5, "persons" to 6)

    private fun mapColumns(header: List<String>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        header.forEachIndexed { i, name ->
            val key = when (name) {
                "datum", "date" -> "date"
                "gebietid", "venueid" -> "venueId"
                "gebiet", "venue", "ort" -> "venue"
                "kategorie", "category" -> "category"
                "ersparnis", "betrag", "amount", "preis" -> "amount"
                "saison", "season" -> "season"
                "notizen", "notiz", "notes" -> "notes"
                "teilnehmer", "personen", "persons" -> "persons"
                else -> null
            }
            if (key != null && key !in map) map[key] = i
        }
        return map
    }

    private fun parseRow(tokens: List<String>, columns: Map<String, Int>): BackupEntry? {
        fun col(key: String): String? = columns[key]?.let { tokens.getOrNull(it) }?.trim()

        val date = parseDate(col("date") ?: return null) ?: return null
        val venueIdRaw = col("venueId").orEmpty()
        val venueNameRaw = col("venue").orEmpty()
        if (venueIdRaw.isBlank() && venueNameRaw.isBlank()) return null

        val venue = VenueCatalog.findById(venueIdRaw)
            ?: VenueCatalog.venues.firstOrNull { it.name.equals(venueNameRaw, ignoreCase = true) }

        val category = col("category")?.uppercase()
            ?.takeIf { c -> VenueCategory.entries.any { it.name == c } }
            ?: venue?.category?.name
            ?: VenueCategory.SKI.name

        val amount = col("amount")
            ?.replace("€", "")?.replace(",", ".")?.trim()
            ?.toDoubleOrNull()
            ?: venue?.normalTicketPrice
            ?: 0.0

        val venueId = venue?.id ?: venueIdRaw.ifBlank { venueNameRaw.lowercase().replace(" ", "_") }
        val venueName = venue?.name ?: venueNameRaw.ifBlank { venueIdRaw }

        val persons = col("persons").orEmpty()
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        return BackupEntry(
            visit = VisitEntity(
                venueId = venueId,
                venueName = venueName,
                category = category,
                date = date,
                season = getSeasonForDate(date),
                savedAmount = amount,
                notes = col("notes").orEmpty()
            ),
            personNames = persons
        )
    }

    private fun parseDate(raw: String): LocalDate? = try {
        if (raw.contains(".")) {
            val parts = raw.split(".")
            val day = parts[0].padStart(2, '0')
            val month = parts[1].padStart(2, '0')
            val year = if (parts[2].length == 2) "20${parts[2]}" else parts[2]
            LocalDate.parse("$year-$month-$day")
        } else {
            LocalDate.parse(raw)
        }
    } catch (_: Exception) {
        null
    }

    private fun detectDelimiter(content: String): Char {
        val firstLine = content.lineSequence().firstOrNull().orEmpty()
        return if (firstLine.count { it == ';' } >= firstLine.count { it == ',' }) ';' else ','
    }

    private fun quote(value: String): String =
        if (value.any { it == DELIMITER || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    /** Zerlegt CSV nach RFC 4180 (Anführungszeichen, Zeilenumbrüche in Feldern). */
    internal fun splitRows(content: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < content.length) {
            val c = content[i]
            when {
                inQuotes && c == '"' && i + 1 < content.length && content[i + 1] == '"' -> { field.append('"'); i++ }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == delimiter -> { row.add(field.toString()); field.clear() }
                !inQuotes && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && i + 1 < content.length && content[i + 1] == '\n') i++
                    row.add(field.toString()); field.clear()
                    rows.add(row); row = mutableListOf()
                }
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows
    }
}
