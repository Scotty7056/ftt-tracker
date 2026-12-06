package com.example.freizeittickettracker.data

import com.example.freizeittickettracker.data.model.PersonProfile
import com.example.freizeittickettracker.data.model.VisitPersonCrossRef

import android.app.Application
import android.location.Location
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    private val db = AppDatabase.getDatabase(application)
    private val repository = TrackerRepository(application)

    private val _currentLocation = MutableStateFlow<Location?>(null)
    val currentLocation: StateFlow<Location?> = _currentLocation.asStateFlow()

    private val fusedLocationClient = LocationServices.getFusedLocationProviderClient(application)

    private val _selectedSeason = MutableStateFlow(getSeasonForDate(LocalDate.now()))
    val selectedSeason: StateFlow<String> = _selectedSeason.asStateFlow()

    private val maintenancePrefs = application.getSharedPreferences("ftt_maintenance", android.content.Context.MODE_PRIVATE)

    init {
        runOneTimeDataMaintenance()
    }

    /**
     * Einmalige Bereinigung alter Daten (frÃ¼her bei jedem Start):
     * 1. Saison-Zuordnungen im einheitlichen Format "2025/2026"
     * 2. Alt-Besuche ohne Person dem Hauptprofil zuordnen
     */
    private fun runOneTimeDataMaintenance() {
        if (maintenancePrefs.getBoolean(KEY_MAINTENANCE_V1, false)) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val allList = db.visitDao().getAllVisitsList()
                for (v in allList) {
                    val correctSeason = getSeasonForDate(v.date)
                    if (v.season != correctSeason) {
                        db.visitDao().updateVisit(v.copy(season = correctSeason))
                    }
                }

                val persons = db.personDao().getAllPersonsSync()
                if (persons.isNotEmpty()) {
                    val defaultPersonId = persons.find { it.isDefaultSelected }?.id ?: persons.first().id
                    val linkedVisitIds = db.personDao().getAllCrossRefsSync().map { it.visitId }.toSet()
                    allList.filter { it.id !in linkedVisitIds }.forEach { uv ->
                        db.personDao().insertVisitPersonCrossRef(VisitPersonCrossRef(uv.id, defaultPersonId))
                    }
                    // Erst als erledigt markieren, wenn es Personen gab; sonst beim nÃ¤chsten Start erneut versuchen.
                    maintenancePrefs.edit().putBoolean(KEY_MAINTENANCE_V1, true).apply()
                }
            } catch (e: Exception) {
                Log.e("FTT_INIT", "Datenbereinigung fehlgeschlagen", e)
            }
        }
    }

    val ticketConfig: Flow<TicketConfig> = repository.ticketConfigFlow

    val allVisits: Flow<List<VisitEntity>> = repository.allVisits

    val availableSeasons: StateFlow<List<String>> = repository.allVisits
        .map { visits ->
            val fromVisits = visits.map { it.season }.filter { it.isNotBlank() }.distinct()
            val currentSeason = getSeasonForDate(LocalDate.now())
            (listOf(currentSeason) + fromVisits).distinct().sortedDescending()
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            listOf(getSeasonForDate(LocalDate.now()))
        )

    val seasonVisits: Flow<List<VisitEntity>> = combine(repository.allVisits, _selectedSeason) { visits, season ->
        visits.filter { getSeasonForDate(it.date) == season }.sortedByDescending { it.date }
    }

    private val tarifStore = SeasonTarifStore(application)

    fun getHistoricalSeasonPrice(season: String, fallbackPrice: Double): Double =
        tarifStore.getHistoricalSeasonPrice(season, fallbackPrice)

    fun getHistoricalSeasonLabel(season: String, fallbackLabel: String): String =
        tarifStore.getHistoricalSeasonLabel(season, fallbackLabel)

    fun saveHistoricalSeasonConfig(season: String, price: Double, label: String) {
        tarifStore.saveHistoricalSeasonConfig(season, price, label)
        _selectedSeason.value = season
        viewModelScope.launch { repository.refreshWidgets() }
    }

    fun getTicketConfigForSeason(season: String, fallback: TicketConfig): TicketConfig =
        tarifStore.getTicketConfigForSeason(season, fallback)

    val dashboardStats: Flow<DashboardStats> = combine(seasonVisits, ticketConfig, _selectedSeason) { visits, baseConfig, season ->
        val currentSeason = getSeasonForDate(LocalDate.now())
        val isHistorical = season != currentSeason
        val config = getTicketConfigForSeason(season, baseConfig)
        val defaultPrice = config.getPrice()
        val purchasePrice = if (isHistorical) getHistoricalSeasonPrice(season, defaultPrice) else defaultPrice
        val defaultLabel = config.category.label + (if (config.isEarlyBird) " (Vorverkauf)" else "")
        val tarifLabel = if (isHistorical) getHistoricalSeasonLabel(season, defaultLabel) else defaultLabel
        val totalValue = visits.sumOf { it.countedSaving }

        DashboardStats(
            season = season,
            totalVisits = visits.size,
            totalValueSaved = totalValue,
            purchasePrice = purchasePrice,
            remainingToAmortize = (purchasePrice - totalValue).coerceAtLeast(0.0),
            netSavings = (totalValue - purchasePrice).coerceAtLeast(0.0),
            amortizationProgress = if (purchasePrice > 0.0) (totalValue / purchasePrice).toFloat() else 0f,
            isAmortized = totalValue >= purchasePrice,
            tarifTitle = tarifLabel
        )
    }

    fun selectSeason(season: String) {
        _selectedSeason.value = season
    }

    fun saveTicketConfig(config: TicketConfig, season: String = _selectedSeason.value) {
        tarifStore.saveTicketConfigForSeason(season, config)
        viewModelScope.launch {
            repository.saveTicketConfig(config)
        }
    }

    /**
     * Schnellbuchung fÃ¼r heute (Karte). Ruft [onResult] mit true auf, wenn gebucht wurde,
     * mit false, wenn der Ort heute schon gebucht war.
     */
    fun quickBookToday(venue: Venue, notes: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            onResult(repository.quickBook(venue, notes))
        }
    }

    fun deleteVisit(visit: VisitEntity) {
        viewModelScope.launch {
            repository.deleteVisit(visit)
        }
    }

    fun importBackup(csvText: String, onComplete: (imported: Int, skipped: Int, personsCreated: Int) -> Unit) {
        viewModelScope.launch {
            val data = kotlinx.coroutines.withContext(Dispatchers.Default) { AutoBackupManager.parseBackup(csvText) }
            // Erst Profile anlegen, damit die Teilnehmer der Besuche zugeordnet werden können
            val personsCreated = repository.importPersons(data.persons)
            val imported = repository.importVisits(data.entries)
            onComplete(imported, data.entries.size - imported, personsCreated)
        }
    }

    fun checkAutoPriceSync() {
        viewModelScope.launch {
            PriceSyncManager.syncPrices(getApplication(), force = false)
        }
    }

    fun manualPriceSync(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = PriceSyncManager.syncPrices(getApplication(), force = true)
            result.onSuccess { count ->
                onResult(true, "$count Tarife erfolgreich aktualisiert!")
            }.onFailure { err ->
                onResult(false, "Fehler beim Laden: ${err.localizedMessage}")
            }
        }
    }

    fun updateLocation() {
        try {
            fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null) {
                    _currentLocation.value = loc
                }
            }
        } catch (_: SecurityException) {}
    }

    // --- Familien- und Mehrpersonen-Verwaltung ---

    val allPersons: Flow<List<PersonProfile>> = db.personDao().getAllPersons()
    val allCrossRefs: Flow<List<VisitPersonCrossRef>> = db.personDao().getAllCrossRefsFlow()

    fun addPerson(name: String, birthYear: Int, isEarlyBird: Boolean = true, customPrice: Double? = null) {
        viewModelScope.launch {
            db.personDao().insertPerson(
                PersonProfile(
                    name = name,
                    birthYear = birthYear,
                    isEarlyBird = isEarlyBird,
                    customTicketPrice = customPrice
                )
            )
        }
    }

    fun updatePerson(person: PersonProfile) {
        viewModelScope.launch {
            db.personDao().updatePerson(person)
            repository.refreshWidgets()
        }
    }

    fun deletePerson(person: PersonProfile) {
        viewModelScope.launch {
            db.personDao().deletePerson(person)
        }
    }

    fun saveVisitWithPersons(visit: VisitEntity, personIds: List<Long>) {
        viewModelScope.launch {
            repository.saveVisit(visit, personIds)
        }
    }

    companion object {
        private const val KEY_MAINTENANCE_V1 = "data_maintenance_v1_done"
    }
}
