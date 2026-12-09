package com.example.freizeittickettracker.ui






import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import com.example.freizeittickettracker.domain.FamilyTarifEngine

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter


import com.example.freizeittickettracker.ui.components.FamilyCheckInSelector
import com.example.freizeittickettracker.data.AutoBackupSettings
import com.example.freizeittickettracker.data.model.PersonProfile


import androidx.compose.foundation.BorderStroke
import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.preference.PreferenceManager
import com.example.freizeittickettracker.data.*
import com.example.freizeittickettracker.BuildConfig
import com.example.freizeittickettracker.receiver.AppGeofenceManager
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.YearMonth
import java.util.Locale

/** Hell/Dunkel folgt der Systemeinstellung; ein Wechsel erzeugt die Activity neu. */
object AppPalette {
    @Volatile var isDark: Boolean = false
}

val DeepNight = Color(0xFF0F1E2E)
val AlpineNavy = Color(0xFF1B2E4B)
val GlacierBlue = Color(0xFF0077B6)
val FrostTeal = Color(0xFF00B4D8)
val EmeraldGain = Color(0xFF10B981)
val CoralWarning = Color(0xFFE53935)

/** Haupttextfarbe */
val AlpineDark: Color get() = if (AppPalette.isDark) Color(0xFFE6EDF5) else DeepNight
/** Hintergrund von Dialogen und Flächen */
val CardSurface: Color get() = if (AppPalette.isDark) Color(0xFF111C27) else Color(0xFFF8FAFC)
/** Hintergrund von Karten */
val CardBg: Color get() = if (AppPalette.isDark) Color(0xFF1A2836) else Color.White
/** Abschnitte in Dialogen */
val SectionBg: Color get() = if (AppPalette.isDark) Color(0xFF15222F) else Color(0xFFEEF3F8)
/** Nebentexte */
val MutedText: Color get() = if (AppPalette.isDark) Color(0xFF9AA8B6) else Color.Gray
/** Akzent-Text (Buttons in Dialogen) */
val AccentText: Color get() = if (AppPalette.isDark) FrostTeal else AlpineNavy
/** Hintergrund von Fortschrittsbalken */
val TrackBg: Color get() = if (AppPalette.isDark) Color(0xFF2A3A4A) else Color(0xFFE2E8F0)

private const val PREF_LOCATION_DECLINED = "location_disclosure_declined"
private const val PREF_BACKGROUND_DECLINED = "background_location_declined"

@Serializable
data class OpenMeteoResponse(val current: CurrentWeather? = null)

@Serializable
data class CurrentWeather(
    val temperature_2m: Double = 0.0,
    val relative_humidity_2m: Double = 0.0,
    val apparent_temperature: Double = 0.0,
    val weather_code: Int = 0,
    val wind_speed_10m: Double = 0.0
)

class MainActivity : ComponentActivity() {
    private val viewModel: TrackerViewModel by viewModels()
    private val venueToOpenFromIntent = mutableStateOf<Venue?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val osmConfig = Configuration.getInstance()
        osmConfig.load(this, PreferenceManager.getDefaultSharedPreferences(this))
        osmConfig.userAgentValue = "FTTTracker/${BuildConfig.VERSION_NAME} (Android; +https://github.com/Scotty7056/ftt-tracker)"

        val osmCacheDir = File(cacheDir, "osm_topo_tiles")
        if (!osmCacheDir.exists()) osmCacheDir.mkdirs()
        osmConfig.osmdroidBasePath = osmCacheDir
        osmConfig.osmdroidTileCache = osmCacheDir

        extractVenueFromIntent(intent)

        setContent {
            val dark = androidx.compose.foundation.isSystemInDarkTheme()
            AppPalette.isDark = dark
            MaterialTheme(
                colorScheme = if (dark) {
                    darkColorScheme(
                        primary = FrostTeal,
                        onPrimary = Color.White,
                        secondary = GlacierBlue,
                        surface = CardSurface,
                        surfaceContainerHigh = CardBg,
                        background = Color(0xFF0B141D),
                        onSurface = AlpineDark,
                        onBackground = AlpineDark
                    )
                } else {
                    lightColorScheme(
                        primary = GlacierBlue,
                        secondary = FrostTeal,
                        surface = CardSurface,
                        background = Color(0xFFF1F5F9)
                    )
                }
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainScreen(
                        viewModel = viewModel,
                        initialDetailVenue = venueToOpenFromIntent.value,
                        onClearInitialVenue = { venueToOpenFromIntent.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractVenueFromIntent(intent)
    }

    private fun extractVenueFromIntent(intent: Intent?) {
        val venueId = intent?.getStringExtra("EXTRA_OPEN_VENUE_ID")
        if (!venueId.isNullOrBlank()) {
            VenueCatalog.findById(venueId)?.let { venue ->
                venueToOpenFromIntent.value = venue
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: TrackerViewModel,
    initialDetailVenue: Venue? = null,
    onClearInitialVenue: () -> Unit = {}
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var targetMapVenue by remember { mutableStateOf<Venue?>(null) }
    var selectedDetailVenue by remember { mutableStateOf<Venue?>(null) }

    LaunchedEffect(initialDetailVenue) {
        if (initialDetailVenue != null) {
            selectedDetailVenue = initialDetailVenue
            onClearInitialVenue()
        }
    }

    var showTarifDialog by remember { mutableStateOf(false) }
    var showFamilyDialog by remember { mutableStateOf(false) }
    var visitPendingDeletion by remember { mutableStateOf<VisitEntity?>(null) }
    var visitPendingEdit by remember { mutableStateOf<VisitEntity?>(null) }
    var showBackgroundRationaleDialog by remember { mutableStateOf(false) }
    var showLocationDisclosureDialog by remember { mutableStateOf(false) }
    var pendingInitialPermissions by remember { mutableStateOf<Array<String>>(emptyArray()) }

    val ticketConfig by viewModel.ticketConfig.collectAsState(initial = TicketConfig())
    val selectedSeason by viewModel.selectedSeason.collectAsState()
    val availableSeasons by viewModel.availableSeasons.collectAsState(initial = listOf(selectedSeason))
    val allVisits by viewModel.allVisits.collectAsState(initial = emptyList())
    val allPersons by viewModel.allPersons.collectAsState(initial = emptyList())
        val context = LocalContext.current
    val geofenceManager = remember { AppGeofenceManager(context) }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            geofenceManager.registerAllVenues()
        } else {
            // Abgelehnt oder vom System dauerhaft blockiert: nicht bei jedem Start erneut fragen
            context.getSharedPreferences("ftt_permissions", Context.MODE_PRIVATE)
                .edit().putBoolean(PREF_BACKGROUND_DECLINED, true).apply()
            Toast.makeText(
                context,
                "Automatische Erkennung aus. Aktivieren: App-Info → Berechtigungen → Standort → Immer zulassen",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val basePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            viewModel.updateLocation()
            viewModel.checkAutoPriceSync()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val hasBackground = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED
                if (!hasBackground) showBackgroundRationaleDialog = true else geofenceManager.registerAllVenues()
            } else {
                geofenceManager.registerAllVenues()
            }
        }
    }

    val permissionPrefs = remember { context.getSharedPreferences("ftt_permissions", Context.MODE_PRIVATE) }

    LaunchedEffect(Unit) {
        viewModel.checkAutoPriceSync()

        val permissionsToRequest = mutableListOf<String>()
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (!hasFine && !permissionPrefs.getBoolean(PREF_LOCATION_DECLINED, false)) {
            permissionsToRequest.add(Manifest.permission.ACCESS_FINE_LOCATION)
            permissionsToRequest.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (permissionsToRequest.contains(Manifest.permission.ACCESS_FINE_LOCATION)) {
            // Play-Richtlinie: erst deutlich erklären, wofür der Standort genutzt wird, dann das System fragen.
            pendingInitialPermissions = permissionsToRequest.toTypedArray()
            showLocationDisclosureDialog = true
        } else {
            if (permissionsToRequest.isNotEmpty()) {
                basePermissionLauncher.launch(permissionsToRequest.toTypedArray())
            }
            if (hasFine) {
                viewModel.updateLocation()
                val needsBackground = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION) != PackageManager.PERMISSION_GRANTED
                if (!needsBackground) {
                    geofenceManager.registerAllVenues()
                } else if (!permissionPrefs.getBoolean(PREF_BACKGROUND_DECLINED, false)) {
                    showBackgroundRationaleDialog = true
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(end = 4.dp)
                    ) {
                        Text(
                            "🎿 FTT Tracker",
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        var expandedSeason by remember { mutableStateOf(false) }
                        Box {
                            FilledTonalButton(
                                onClick = { expandedSeason = true },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = CardBg.copy(alpha = 0.22f),
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(selectedSeason, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                            DropdownMenu(expanded = expandedSeason, onDismissRequest = { expandedSeason = false }) {
                                availableSeasons.forEach { s ->
                                    DropdownMenuItem(
                                        text = { Text("Saison $s", fontWeight = if (s == selectedSeason) FontWeight.Bold else FontWeight.Normal) },
                                        onClick = {
                                            viewModel.selectSeason(s)
                                            expandedSeason = false
                                        }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        FilledTonalButton(
                            onClick = { showTarifDialog = true },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CardBg.copy(alpha = 0.22f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("Tarif", fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        FilledTonalButton(
                            onClick = {
                                showFamilyDialog = true
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = CardBg.copy(alpha = 0.22f),
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Einstellungen", modifier = Modifier.size(15.dp))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AlpineNavy)
            )
        },
        bottomBar = {
            NavigationBar(containerColor = CardBg, tonalElevation = 8.dp) {
                val items = listOf(
                    Triple(0, "Dashboard", Icons.Rounded.Dashboard),
                    Triple(1, "Kalender", Icons.Rounded.CalendarMonth),
                    Triple(2, "Statistik", Icons.Rounded.BarChart),
                    Triple(3, "Karte", Icons.Rounded.Map),
                    Triple(4, "Partner", Icons.Rounded.Explore)
                )
                items.forEach { (index, label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal, softWrap = false) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = GlacierBlue,
                            indicatorColor = GlacierBlue.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> DashboardView(
                    viewModel = viewModel,
                    onOpenTarifDialog = { showTarifDialog = true },
                    onRequestEditVisit = { visitPendingEdit = it },
                    onRequestDeleteVisit = { visitPendingDeletion = it }
                )
                1 -> CalendarView(
                    viewModel = viewModel,
                    onRequestEditVisit = { visitPendingEdit = it },
                    onRequestDeleteVisit = { visitPendingDeletion = it }
                )
                2 -> StatisticsView(viewModel = viewModel)
                3 -> OsmMapOverviewView(viewModel = viewModel, focusVenue = targetMapVenue)
                4 -> PartnerListView(
                    viewModel = viewModel,
                    onNavigateToMap = { venue ->
                        targetMapVenue = venue
                        selectedTab = 3
                    },
                    onOpenDetail = { venue ->
                        selectedDetailVenue = venue
                    }
                )
            }
        }

        selectedDetailVenue?.let { venue ->
            VenueDetailBottomSheet(
                venue = venue,
                allPersons = allPersons,
                existingVisits = allVisits,
                onDismiss = { selectedDetailVenue = null },
                onNavigateToMap = {
                    targetMapVenue = venue
                    selectedDetailVenue = null
                    selectedTab = 3
                },
                onBookVisit = { chosenDate, customPrice, note, personIds ->
                    val season = getSeasonForDate(chosenDate)
                    val newVisit = VisitEntity(
                        venueId = venue.id,
                        venueName = venue.name,
                        category = venue.category.name,
                        date = chosenDate,
                        savedAmount = customPrice,
                        season = season,
                        notes = note
                    )
                    viewModel.saveVisitWithPersons(newVisit, personIds)
                    Toast.makeText(
                        context,
                        "✅ ${venue.name} (${chosenDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))}) eingebucht!",
                        Toast.LENGTH_SHORT
                    ).show()
                    selectedDetailVenue = null
                }
            )
        }

        if (showTarifDialog) {
            val seasonConfig = viewModel.getTicketConfigForSeason(selectedSeason, ticketConfig)
            TarifSelectionDialog(
                season = selectedSeason,
                currentConfig = seasonConfig,
                viewModel = viewModel,
                onDismiss = { showTarifDialog = false },
                onSave = { newConfig ->
                    viewModel.saveTicketConfig(newConfig, selectedSeason)
                    showTarifDialog = false
                }
            )
        }

        if (showFamilyDialog) {
            val personsList by viewModel.allPersons.collectAsState(initial = emptyList())
            val currentSeason by viewModel.selectedSeason.collectAsState(initial = "2025/2026")
            FamilySettingsDialog(
                viewModel = viewModel,
                persons = personsList,
                season = currentSeason,
                onDismiss = { showFamilyDialog = false }
            )
        }

        if (showLocationDisclosureDialog) {
            AlertDialog(
                onDismissRequest = { showLocationDisclosureDialog = false },
                icon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = GlacierBlue, modifier = Modifier.size(36.dp)) },
                title = { Text("Standortzugriff für Partner-Check-in", fontWeight = FontWeight.Bold, color = AlpineDark) },
                text = {
                    Text(
                        "FTT Tracker benötigt Zugriff auf deinen Gerätestandort, um dir die Entfernung zu teilnehmenden Bergbahnen und Partnergebieten anzuzeigen und automatische Besuchs-Check-ins zu ermöglichen.\n\n" +
                        "Für den automatischen Check-in erfasst die App deinen Standort optional auch dann, wenn die App geschlossen ist oder nicht aktiv genutzt wird.\n\n" +
                        "Alle Standortdaten werden ausschließlich lokal auf deinem Gerät verarbeitet und nicht an externe Server übertragen."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showLocationDisclosureDialog = false
                            if (pendingInitialPermissions.isNotEmpty()) {
                                basePermissionLauncher.launch(pendingInitialPermissions)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlacierBlue)
                    ) {
                        Text("Verstanden & Weiter")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLocationDisclosureDialog = false }) {
                        Text("Nicht jetzt", color = MutedText)
                    }
                }
            )
        }

        if (showBackgroundRationaleDialog) {
            AlertDialog(
                onDismissRequest = {
                    showBackgroundRationaleDialog = false
                    permissionPrefs.edit().putBoolean(PREF_BACKGROUND_DECLINED, true).apply()
                },
                icon = { Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = GlacierBlue, modifier = Modifier.size(36.dp)) },
                title = { Text("Standorterfassung im Hintergrund", fontWeight = FontWeight.Bold, color = AlpineDark) },
                text = {
                    Text("FTT Tracker erfasst deinen Standort auch dann, wenn die App geschlossen ist oder nicht aktiv genutzt wird, um automatische Besuche an teilnehmenden Bergbahnen und Partnergebieten nach ca. 15 Minuten Verweildauer zu erkennen.\n\nDeine Standortdaten werden ausschließlich lokal auf deinem Gerät verarbeitet und niemals weitergegeben.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showBackgroundRationaleDialog = false
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GlacierBlue)
                    ) {
                        Text("Verstanden & Weiter")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        showBackgroundRationaleDialog = false
                        permissionPrefs.edit().putBoolean(PREF_BACKGROUND_DECLINED, true).apply()
                    }) { Text("Nicht jetzt", color = MutedText) }
                }
            )
        }

        visitPendingEdit?.let { visit ->
            val allPersonsList by viewModel.allPersons.collectAsState(initial = emptyList())
            val crossRefs by viewModel.allCrossRefs.collectAsState(initial = emptyList())
            val initialPersonIds = remember(crossRefs, visit.id) {
                crossRefs.filter { it.visitId == visit.id }.map { it.personId }
            }

            EditVisitDialog(
                visit = visit,
                allPersons = allPersonsList,
                initialPersonIds = initialPersonIds,
                onDismiss = { visitPendingEdit = null },
                onSave = { updatedDate, updatedAmount, updatedNotes, updatedPersonIds ->
                    val updated = visit.copy(
                        date = updatedDate,
                        savedAmount = updatedAmount,
                        notes = updatedNotes
                    )
                    viewModel.saveVisitWithPersons(updated, updatedPersonIds)
                    visitPendingEdit = null
                }
            )
        }

        visitPendingDeletion?.let { visit ->
            AlertDialog(
                onDismissRequest = { visitPendingDeletion = null },
                icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = CoralWarning, modifier = Modifier.size(36.dp)) },
                title = { Text("Eintrag l\u00F6schen?", fontWeight = FontWeight.Bold, color = AlpineDark) },
                text = { Text("Möchtest du '${visit.venueName}' vom ${visit.date.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))} (+${visit.savedAmount.formatEuro()}) wirklich entfernen?") },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteVisit(visit)
                            visitPendingDeletion = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CoralWarning)
                    ) {
                        Text("l\u00F6schen", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { visitPendingDeletion = null }) { Text("Abbrechen", color = AccentText) }
                }
            )
        }
    }
}

// ==========================================
// 1. DASHBOARD
// ==========================================
@Composable
fun DashboardView(
    viewModel: TrackerViewModel,
    onOpenTarifDialog: () -> Unit,
    onRequestEditVisit: (VisitEntity) -> Unit,
    onRequestDeleteVisit: (VisitEntity) -> Unit
) {
    val stats by viewModel.dashboardStats.collectAsState(initial = DashboardStats())
    val visits by viewModel.seasonVisits.collectAsState(initial = emptyList())
    val allPersonsForFilter by viewModel.allPersons.collectAsState(initial = emptyList())
    val crossRefs by viewModel.allCrossRefs.collectAsState(initial = emptyList())
    var selectedPersonFilterId by remember { mutableStateOf<Long?>(null) }
    // null = "Alle" (ganze Familie). Gelöschte Person -> zurück auf "Alle".
    LaunchedEffect(allPersonsForFilter) {
        if (selectedPersonFilterId != null && allPersonsForFilter.none { it.id == selectedPersonFilterId }) {
            selectedPersonFilterId = null
        }
    }

    val displayVisits = remember(visits, crossRefs, selectedPersonFilterId) {
        if (selectedPersonFilterId == null) {
            visits
        } else {
            val matchingVisitIds = crossRefs.filter { it.personId == selectedPersonFilterId }.map { it.visitId }.toSet()
            visits.filter { it.id in matchingVisitIds }
        }
    }

    val selectedPerson = remember(allPersonsForFilter, selectedPersonFilterId) {
        allPersonsForFilter.find { it.id == selectedPersonFilterId }
    }

    val effectiveTicketPrice = remember(selectedPerson, allPersonsForFilter, stats.purchasePrice, stats.season) {
        when {
            selectedPerson != null -> FamilyTarifEngine.calculateTicketPrice(selectedPerson, stats.season)
            allPersonsForFilter.isNotEmpty() -> allPersonsForFilter.sumOf { FamilyTarifEngine.calculateTicketPrice(it, stats.season) }
            else -> stats.purchasePrice
        }
    }

    // Untertitel der Kopfkarte: Tarif der gewählten Person bzw. Anzahl der Personen bei "Alle"
    val effectiveTarifLabel = when {
        selectedPerson != null -> selectedPerson.name + " • " +
            FamilyTarifEngine.resolveCategory(selectedPerson.birthYear, stats.season).label.substringBefore(" (")
        allPersonsForFilter.isNotEmpty() -> "${allPersonsForFilter.size} " + if (allPersonsForFilter.size == 1) "Person" else "Personen"
        else -> stats.tarifTitle
    }

    // "Alle": jeder Besuch zählt einmal pro teilnehmender Person (Summe der Einzelbilanzen).
    val effectiveSavedAmount = remember(displayVisits, crossRefs, selectedPersonFilterId, allPersonsForFilter) {
        if (selectedPersonFilterId == null && allPersonsForFilter.isNotEmpty()) {
            val participants = crossRefs.groupingBy { it.visitId }.eachCount()
            displayVisits.sumOf { it.countedSaving * (participants[it.id] ?: 1) }
        } else {
            displayVisits.sumOf { it.countedSaving }
        }
    }

    val effectiveProgress = remember(effectiveSavedAmount, effectiveTicketPrice) {
        if (effectiveTicketPrice > 0) (effectiveSavedAmount / effectiveTicketPrice).toFloat().coerceIn(0f, 1f) else 0f
    }

    val effectiveRemaining = remember(effectiveSavedAmount, effectiveTicketPrice) {
        (effectiveTicketPrice - effectiveSavedAmount).coerceAtLeast(0.0)
    }

    val effectiveNetGain = remember(effectiveSavedAmount, effectiveTicketPrice) {
        (effectiveSavedAmount - effectiveTicketPrice).coerceAtLeast(0.0)
    }
    val allVisits by viewModel.allVisits.collectAsState(initial = emptyList())
    val allPersons by viewModel.allPersons.collectAsState(initial = emptyList())
    var showAddVisitDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
                if (allPersonsForFilter.isNotEmpty()) {
            item {
                // PersonFilterChipRow
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    
                    item {
                        FilterChip(
                            selected = selectedPersonFilterId == null,
                            onClick = { selectedPersonFilterId = null },
                            label = { Text("Alle", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GlacierBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(allPersonsForFilter) { person ->
                        FilterChip(
                            selected = selectedPersonFilterId == person.id,
                            onClick = {
                                selectedPersonFilterId = person.id
                            },
                            label = { Text(person.name, fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GlacierBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = if (effectiveSavedAmount >= effectiveTicketPrice && effectiveTicketPrice > 0) listOf(Color(0xFF0F3E2E), EmeraldGain)
                                else listOf(DeepNight, AlpineNavy, GlacierBlue)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "SAISON ${stats.season} • ${effectiveTarifLabel.uppercase(Locale.GERMAN)}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.7f),
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Kaufpreis: ${effectiveTicketPrice.formatEuro()}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    softWrap = false
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("EINGEFAHRENER WERT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.75f), letterSpacing = 1.sp)
                                Text(effectiveSavedAmount.formatEuro(), fontSize = 32.sp, fontWeight = FontWeight.Black, color = Color.White, softWrap = false)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (effectiveSavedAmount >= effectiveTicketPrice && effectiveTicketPrice > 0) EmeraldGain else Color.White.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    "${if (effectiveTicketPrice > 0) ((effectiveSavedAmount / effectiveTicketPrice) * 100).toInt() else 0}%",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    fontSize = 14.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { effectiveProgress },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = if (effectiveSavedAmount >= effectiveTicketPrice && effectiveTicketPrice > 0) EmeraldGain else FrostTeal,
                            trackColor = Color.White.copy(alpha = 0.25f)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                if (effectiveSavedAmount >= effectiveTicketPrice && effectiveTicketPrice > 0) "🎉 Ticket amortisiert!" else "Noch offen zum Break-Even:",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (effectiveSavedAmount >= effectiveTicketPrice && effectiveTicketPrice > 0) "+${effectiveNetGain.formatEuro()} Plus" else effectiveRemaining.formatEuro(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = if (effectiveSavedAmount >= effectiveTicketPrice && effectiveTicketPrice > 0) EmeraldGain else Color(0xFFFFD166),
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // Bei "Alle" zählt jeder Teilnehmer eines Ausflugs, passend zum summierten Wert oben
                val isAllMode = selectedPersonFilterId == null && allPersonsForFilter.isNotEmpty()
                val personVisitsCount = if (isAllMode) {
                    val participants = crossRefs.groupingBy { it.visitId }.eachCount()
                    displayVisits.sumOf { participants[it.id] ?: 1 }
                } else {
                    displayVisits.size
                }
                MetricTile(
                    if (isAllMode) "Eintritte" else "Besuche",
                    personVisitsCount.toString(),
                    Icons.Rounded.EventAvailable,
                    GlacierBlue,
                    Modifier.weight(1f).fillMaxHeight()
                )
                // Durchschnittlicher Wert pro Ausflug (bei "Alle" mit allen Teilnehmern), nur Partner-Besuche.
                // Daraus: wie viele Ausflüge noch fehlen – nicht wie viele Einzel-Eintritte.
                val partnerOutings = displayVisits.count { it.isPartnerVisit }
                val avgPerOuting = if (partnerOutings > 0) effectiveSavedAmount / partnerOutings else 0.0
                val (rightTitle, rightValue) = if (effectiveSavedAmount >= effectiveTicketPrice && effectiveTicketPrice > 0) {
                    "Reingewinn" to ("+" + effectiveNetGain.formatEuro())
                } else {
                    val needed = if (avgPerOuting > 0.0) kotlin.math.ceil(effectiveRemaining / avgPerOuting).toInt() else 0
                    "Noch nötig" to (if (needed > 0) "ca. ${needed}×" else "–")
                }
                MetricTile(rightTitle, rightValue, Icons.Rounded.TrendingUp, EmeraldGain, Modifier.weight(1f).fillMaxHeight())
            }
        }

        item {
            Button(
                onClick = { showAddVisitDialog = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GlacierBlue),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
            ) {
                Icon(Icons.Rounded.AddLocationAlt, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Besuch manuell eintragen", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Aktivitäten",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlpineDark
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = GlacierBlue.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "${displayVisits.size}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlacierBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "Saison ${stats.season}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MutedText
                )
            }
        }

        if (displayVisits.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg)
                ) {
                    Column(modifier = Modifier.padding(28.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.Hiking, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Keine Ausflüge in Saison ${stats.season}", fontWeight = FontWeight.SemiBold, color = MutedText)
                    }
                }
            }
        } else {
            items(displayVisits, key = { it.id }) { visit ->
                    ModernVisitCard(visit = visit,
                        onEdit = { onRequestEditVisit(visit) },
                        onDelete = { onRequestDeleteVisit(visit) }
                    )
            }
        }

        item {
            val currentContext = LocalContext.current
            val vName = remember(currentContext) {
                try {
                    currentContext.packageManager.getPackageInfo(currentContext.packageName, 0)?.versionName ?: "1.2"
                } catch (_: Exception) {
                    "1.2"
                }
            }

            Text(
                text = "FTT Tracker v$vName",
                fontSize = 11.sp,
                color = Color.LightGray,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                textAlign = TextAlign.Center
            )
        }
    }

    if (showAddVisitDialog) {
        val allPersonsList by viewModel.allPersons.collectAsState(initial = emptyList())
        ManualVisitDialog(
            venues = VenueCatalog.venues,
            allPersons = allPersonsList,
            existingVisits = allVisits,
            onDismiss = { showAddVisitDialog = false },
            onConfirm = { venue, date, amount, notes, personIds ->
                val season = getSeasonForDate(date)
                val newVisit = VisitEntity(
                    venueId = venue.id,
                    venueName = venue.name,
                    category = venue.category.name,
                    date = date,
                    savedAmount = amount,
                    season = season,
                    notes = notes
                )
                viewModel.saveVisitWithPersons(newVisit, personIds)
                showAddVisitDialog = false
            }
        )
    }
}

// ==========================================
// 2. STATISTIKEN, EXPORT & IMPORT
// ==========================================
enum class StoryTheme(val title: String, val subtitle: String, val categoryTag: String, val resName: String) {
    POSTER_SKI("Ski-Klassiker", "Vintage Alpenplakat", "WINTERSPORT", "story_bg_ski"),
    POSTER_POWDER("Deep Powder", "Epic Freeride-Action", "FREERIDE", "story_bg_powder"),
    POSTER_AURORA("Aurora Magic", "Nordlichter & Gipfel", "KOSMISCH", "story_bg_aurora"),
    POSTER_RODEL("Rodel-Gaudi", "Naturrodelbahn-Spaß", "RODELN", "story_bg_rodel"),
    POSTER_SUMMER("Bergsee-Sommer", "Erfrischendes Abenteuer", "SOMMER", "story_bg_summer")
}

@Composable
fun StatisticsView(viewModel: TrackerViewModel) {
    
    val stats by viewModel.dashboardStats.collectAsState(initial = DashboardStats())
    val visits by viewModel.seasonVisits.collectAsState(initial = emptyList())
    val allPersonsForFilter by viewModel.allPersons.collectAsState(initial = emptyList())
    val crossRefs by viewModel.allCrossRefs.collectAsState(initial = emptyList())
    var selectedPersonFilterId by remember { mutableStateOf<Long?>(null) }
    // null = "Alle" (ganze Familie). Gelöschte Person -> zurück auf "Alle".
    LaunchedEffect(allPersonsForFilter) {
        if (selectedPersonFilterId != null && allPersonsForFilter.none { it.id == selectedPersonFilterId }) {
            selectedPersonFilterId = null
        }
    }
    var showThemeChooserDialog by remember { mutableStateOf(false) }



    val displayVisits = remember(visits, crossRefs, selectedPersonFilterId) {
        if (selectedPersonFilterId == null) {
            visits
        } else {
            val matchingVisitIds = crossRefs.filter { it.personId == selectedPersonFilterId }.map { it.visitId }.toSet()
            visits.filter { it.id in matchingVisitIds }
        }
    }

    val selectedPerson = remember(allPersonsForFilter, selectedPersonFilterId) {
        allPersonsForFilter.find { it.id == selectedPersonFilterId }
    }

    val effectiveTicketPrice = remember(selectedPerson, allPersonsForFilter, stats.purchasePrice, stats.season) {
        when {
            selectedPerson != null -> FamilyTarifEngine.calculateTicketPrice(selectedPerson, stats.season)
            allPersonsForFilter.isNotEmpty() -> allPersonsForFilter.sumOf { FamilyTarifEngine.calculateTicketPrice(it, stats.season) }
            else -> stats.purchasePrice
        }
    }

    // "Alle": jeder Besuch zählt einmal pro teilnehmender Person (Summe der Einzelbilanzen).
    val effectiveSavedAmount = remember(displayVisits, crossRefs, selectedPersonFilterId, allPersonsForFilter) {
        if (selectedPersonFilterId == null && allPersonsForFilter.isNotEmpty()) {
            val participants = crossRefs.groupingBy { it.visitId }.eachCount()
            displayVisits.sumOf { it.countedSaving * (participants[it.id] ?: 1) }
        } else {
            displayVisits.sumOf { it.countedSaving }
        }
    }

    val effectiveProgress = remember(effectiveSavedAmount, effectiveTicketPrice) {
        if (effectiveTicketPrice > 0) (effectiveSavedAmount / effectiveTicketPrice).toFloat().coerceIn(0f, 1f) else 0f
    }

    val effectiveRemaining = remember(effectiveSavedAmount, effectiveTicketPrice) {
        (effectiveTicketPrice - effectiveSavedAmount).coerceAtLeast(0.0)
    }

    val effectiveNetGain = remember(effectiveSavedAmount, effectiveTicketPrice) {
        (effectiveSavedAmount - effectiveTicketPrice).coerceAtLeast(0.0)
    }
        val context = LocalContext.current


    val categoryStats = remember(displayVisits) {
        val total = displayVisits.sumOf { it.countedSaving }
        VenueCategory.entries.mapNotNull { cat ->
            val catVisits = displayVisits.filter { it.category == cat.name }
            if (catVisits.isEmpty()) null
            else {
                val sum = catVisits.sumOf { it.countedSaving }
                val pct = if (total > 0) (sum / total).toFloat() else 0f
                CategoryShareStat(cat, catVisits.size, sum, pct)
            }
        }.sortedByDescending { it.totalSaved }
    }

    val topVenues = remember(displayVisits) { displayVisits.groupBy { it.venueName }
            .map { (name, list) -> VenueTopStat(name, list.size, list.sumOf { it.countedSaving }) }
            .sortedByDescending { it.count }
            .take(3)
    }

    val costPerSkiDay = remember(effectiveTicketPrice, displayVisits) {
        val skiVisits = displayVisits.count { it.category == VenueCategory.SKI.name }
        if (skiVisits > 0) effectiveTicketPrice / skiVisits else 0.0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (allPersonsForFilter.isNotEmpty()) {
            item {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    
                    item {
                        FilterChip(
                            selected = selectedPersonFilterId == null,
                            onClick = { selectedPersonFilterId = null },
                            label = { Text("Alle", fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GlacierBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(allPersonsForFilter) { person ->
                        FilterChip(
                            selected = selectedPersonFilterId == person.id,
                            onClick = { selectedPersonFilterId = person.id },
                            label = { Text(person.name, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GlacierBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("FTT WRAPPED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlacierBlue, letterSpacing = 1.sp)
                            Text("Saison-Rückblick ${stats.season}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AlpineDark)
                        }
                        IconButton(
                        onClick = { showThemeChooserDialog = true },
                            modifier = Modifier.clip(CircleShape).background(GlacierBlue.copy(alpha = 0.1f)).size(40.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = "Teilen", tint = GlacierBlue, modifier = Modifier.size(20.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Rechnerischer Preis pro Skitag:", fontSize = 13.sp, color = MutedText)
                        Text(if (costPerSkiDay > 0) costPerSkiDay.formatEuro() else "–", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AlpineDark)
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Kategorie-Aufteilung", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AlpineDark)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (categoryStats.isEmpty()) {
                        Text("Noch keine Daten für diese Saison.", fontSize = 13.sp, color = MutedText)
                    } else {
                        categoryStats.forEach { stat ->
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${stat.category.iconLabel} (${stat.count}x)", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                    Text("${stat.totalSaved.formatEuro()} (${(stat.percentage * 100).toInt()}%)", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlacierBlue)
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                LinearProgressIndicator(
                                    progress = { stat.percentage },
                                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                    color = when (stat.category) {
                                        VenueCategory.SKI -> GlacierBlue
                                        VenueCategory.SLED -> Color(0xFFE65100)
                                        VenueCategory.ICE -> Color(0xFF7B1FA2)
                                        VenueCategory.POOL -> Color(0xFF00838F)
                                        VenueCategory.CULTURE -> Color(0xFFD84315)
                                    },
                                    trackColor = TrackBg
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = CardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Top Favoriten (${stats.season})", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AlpineDark)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (topVenues.isEmpty()) {
                        Text("Noch keine Gebiete eingetragen.", fontSize = 13.sp, color = MutedText)
                    } else {
                        topVenues.forEachIndexed { idx, venue ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("${idx + 1}. ${venue.venueName}", fontWeight = FontWeight.Medium, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text("${venue.count} Besuche (${venue.totalSaved.formatEuro()})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = EmeraldGain)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showThemeChooserDialog) {
        val pName = selectedPerson?.name ?: ""
        val topVenueLabel = topVenues.firstOrNull()?.let { "${it.venueName} (${it.count}x)" } ?: "Erster Trip steht an"
        val topCategoryLabel = categoryStats.firstOrNull()?.let { "${it.category.iconLabel} (${(it.percentage * 100).toInt()}%)" } ?: "Alle Kategorien"
        StoryPreviewCarouselDialog(
            season = stats.season,
            personName = pName,
            visitsCount = displayVisits.size,
            savedAmount = effectiveSavedAmount,
            ticketPrice = effectiveTicketPrice,
            topVenueLabel = topVenueLabel,
            topCategoryLabel = topCategoryLabel,
            onDismiss = { showThemeChooserDialog = false },
            onShare = { bitmap ->
                showThemeChooserDialog = false
                val imageUri = saveBitmapToCache(context.applicationContext, bitmap)
                if (imageUri != null) {
                    shareStoryImage(context, imageUri)
                } else {
                    android.widget.Toast.makeText(context, "Fehler beim Erstellen der Grafik", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}
// ==========================================
// 3. KALENDER & KARTE
// ==========================================
@Composable
fun CalendarView(
    viewModel: TrackerViewModel,
    onRequestEditVisit: (VisitEntity) -> Unit,
    onRequestDeleteVisit: (VisitEntity) -> Unit
) {
    val visits by viewModel.allVisits.collectAsState(initial = emptyList())
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    val daysInMonth = remember(currentMonth) {
        val firstDay = currentMonth.atDay(1)
        val firstDayOfWeek = firstDay.dayOfWeek.value
        val length = currentMonth.lengthOfMonth()
        val days = mutableListOf<LocalDate?>()
        for (i in 1 until firstDayOfWeek) days.add(null)
        for (i in 1..length) days.add(currentMonth.atDay(i))
        days
    }

    val visitDates = remember(visits) { visits.map { it.date }.toSet() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Zur\u00FCck")
                    }
                    Text(
                        text = currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.GERMAN)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AlpineDark
                    )
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Vor")
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So").forEach {
                        Text(it, fontWeight = FontWeight.SemiBold, color = MutedText, fontSize = 12.sp)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                LazyVerticalGrid(columns = GridCells.Fixed(7), modifier = Modifier.fillMaxWidth()) {
                    items(daysInMonth) { date ->
                        if (date != null) {
                            val hasVisit = visitDates.contains(date)
                            val isSelected = date == selectedDate
                            Box(
                                modifier = Modifier
                                    .aspectRatio(1f)
                                    .padding(3.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> GlacierBlue
                                            hasVisit -> EmeraldGain.copy(alpha = 0.25f)
                                            else -> Color.Transparent
                                        }
                                    )
                                    .clickable { selectedDate = date },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${date.dayOfMonth}",
                                    fontWeight = if (hasVisit || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = when {
                                        isSelected -> Color.White
                                        hasVisit -> EmeraldGain
                                        else -> AlpineDark
                                    },
                                    fontSize = 13.sp
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.aspectRatio(1f))
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Ausflüge am ${selectedDate.format(DateTimeFormatter.ofPattern("EEE, dd.MM.yyyy", Locale.GERMAN))}",
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = AlpineDark
        )

        val selectedVisits = visits.filter { it.date == selectedDate }
        if (selectedVisits.isEmpty()) {
            Text("Kein Ausflug an diesem Tag eingetragen.", color = MutedText, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(selectedVisits, key = { it.id }) { visit ->
                    ModernVisitCard(visit = visit,
                        onEdit = { onRequestEditVisit(visit) },
                        onDelete = { onRequestDeleteVisit(visit) }
                    )
                }
            }
        }
    }
}

@Composable
fun OsmMapOverviewView(
    viewModel: TrackerViewModel,
    focusVenue: Venue? = null
) {
    val venues = VenueCatalog.venues
        val context = LocalContext.current
    val mapView = remember { MapView(context) }
    val markerMap = remember { mutableMapOf<String, Marker>() }
    val userLocation by viewModel.currentLocation.collectAsState(initial = null)
    var userLocationMarker by remember { mutableStateOf<Marker?>(null) }
    val allVisits by viewModel.allVisits.collectAsState(initial = emptyList())
    val today = remember { LocalDate.now() }

    // Duplikat-Prüfung läuft in der Datenbank, nicht gegen eine beim Kartenaufbau eingefrorene Liste.
    val bookFromMap: (Venue, String) -> Unit = { venue, note ->
        viewModel.quickBookToday(venue, note) { booked ->
            val price = PriceSyncManager.getCustomPrice(context, venue.id, venue.normalTicketPrice)
            val msg = if (booked) "⚡ ${venue.name} (+${price.formatEuro()}) eingebucht!"
            else "⚠️ ${venue.name} wurde heute bereits verbucht!"
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
        }
    }
    val visitedVenueIdsToday = remember(allVisits) {
        allVisits.filter { it.date == today }.map { it.venueId }.toSet()
    }

    val openTopoTileSource = remember {
        XYTileSource(
            "OpenTopoMap",
            1,
            17,
            256,
            ".png",
            arrayOf("https://a.tile.opentopomap.org/", "https://b.tile.opentopomap.org/", "https://c.tile.opentopomap.org/"),
            "Kartendaten: © OpenStreetMap-Mitwirkende, SRTM | Darstellung: © OpenTopoMap (CC-BY-SA)"
        )
    }

    DisposableEffect(mapView) {
        mapView.onResume()
        onDispose {
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(focusVenue) {
        focusVenue?.let { v ->
            mapView.controller.animateTo(GeoPoint(v.latitude, v.longitude), 14.0, 1000L)
            markerMap[v.id]?.showInfoWindow()
        }
    }

    LaunchedEffect(userLocation) {
        userLocation?.let { loc ->
            val geoPoint = GeoPoint(loc.latitude, loc.longitude)
            if (userLocationMarker == null) {
                val marker = Marker(mapView).apply {
                    position = geoPoint
                    title = "Mein Standort"
                    icon = createMyLocationMarkerDrawable(context)
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                }
                mapView.overlays.add(marker)
                userLocationMarker = marker
            } else {
                userLocationMarker?.position = geoPoint
            }
            mapView.invalidate()
        }
    }

    LaunchedEffect(visitedVenueIdsToday) {
        venues.forEach { v ->
            markerMap[v.id]?.let { m ->
                val isVisited = visitedVenueIdsToday.contains(v.id)
                val currentPrice = PriceSyncManager.getCustomPrice(context, v.id, v.normalTicketPrice)
                val (pinColor, emoji) = when (v.category) {
                    VenueCategory.SKI -> android.graphics.Color.parseColor("#0077B6") to "⛷️"
                    VenueCategory.SLED -> android.graphics.Color.parseColor("#E65100") to "🛷"
                    VenueCategory.ICE -> android.graphics.Color.parseColor("#7B1FA2") to "⛸️"
                    VenueCategory.POOL -> android.graphics.Color.parseColor("#00838F") to "🏊"
                    VenueCategory.CULTURE -> android.graphics.Color.parseColor("#D84315") to "🏛️"
                }
                m.icon = createOsmMarkerDrawable(context, emoji, pinColor, isVisited)
                m.snippet = if (isVisited) {
                    "${v.category.displayName} • ${currentPrice.formatEuro()}\n✅ Heute bereits erfasst"
                } else {
                    "${v.category.displayName} • ${currentPrice.formatEuro()}\n👉 Pin oder Text gedrückt halten zum Einbuchen"
                }
            }
        }
        mapView.invalidate()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = {
                mapView.apply {
                    setTileSource(openTopoTileSource)
                    setMultiTouchControls(true)
                    controller.setZoom(9.5)
                    controller.setCenter(GeoPoint(47.2692, 11.4041))

                    overlays.clear()
                    markerMap.clear()
                    userLocationMarker = null

                    venues.forEach { venue ->
                        val isVisited = visitedVenueIdsToday.contains(venue.id)
                        val effectivePrice = PriceSyncManager.getCustomPrice(context, venue.id, venue.normalTicketPrice)

                        val marker = object : Marker(this) {
                            override fun onLongPress(event: android.view.MotionEvent?, mapView: MapView?): Boolean {
                                val touched = hitTest(event, mapView)
                                if (touched) {
                                    mapView?.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                                    bookFromMap(venue, "Per Schnellbuchung (Pin) erfasst")
                                    closeInfoWindow()
                                    return true
                                }
                                return super.onLongPress(event, mapView)
                            }
                        }

                        marker.position = GeoPoint(venue.latitude, venue.longitude)
                        marker.title = venue.name
                        marker.snippet = if (isVisited) {
                            "${venue.category.displayName} • ${effectivePrice.formatEuro()}\n✅ Heute bereits erfasst"
                        } else {
                            "${venue.category.displayName} • ${effectivePrice.formatEuro()}\n👉 Pin oder Text gedrückt halten zum Einbuchen"
                        }

                        val (pinColor, emoji) = when (venue.category) {
                            VenueCategory.SKI -> android.graphics.Color.parseColor("#0077B6") to "⛷️"
                            VenueCategory.SLED -> android.graphics.Color.parseColor("#E65100") to "🛷"
                            VenueCategory.ICE -> android.graphics.Color.parseColor("#7B1FA2") to "⛸️"
                            VenueCategory.POOL -> android.graphics.Color.parseColor("#00838F") to "🏊"
                            VenueCategory.CULTURE -> android.graphics.Color.parseColor("#D84315") to "🏛️"
                        }
                        marker.icon = createOsmMarkerDrawable(context, emoji, pinColor, isVisited)
                        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)

                        marker.infoWindow = object : org.osmdroid.views.overlay.infowindow.BasicInfoWindow(
                            org.osmdroid.library.R.layout.bonuspack_bubble,
                            this
                        ) {
                            override fun onOpen(item: Any?) {
                                org.osmdroid.views.overlay.infowindow.InfoWindow.closeAllInfoWindowsOn(this@apply)
                                super.onOpen(item)
                                mView?.isClickable = true
                                mView?.isLongClickable = true

                                val triggerBooking = {
                                    mView?.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                                    bookFromMap(venue, "Per Schnellbuchung (Bubble) erfasst")
                                    close()
                                }

                                mView?.setOnLongClickListener {
                                    triggerBooking()
                                    true
                                }

                                val bubbleText = mView?.findViewById<android.widget.TextView>(org.osmdroid.library.R.id.bubble_description)
                                bubbleText?.isLongClickable = true
                                bubbleText?.setOnLongClickListener {
                                    triggerBooking()
                                    true
                                }
                            }
                        }

                        overlays.add(marker)
                        markerMap[venue.id] = marker
                    }
                    invalidate()
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        FloatingActionButton(
            onClick = {
                val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
                val isGpsEnabled = locationManager?.isProviderEnabled(android.location.LocationManager.GPS_PROVIDER) == true ||
                                   locationManager?.isProviderEnabled(android.location.LocationManager.NETWORK_PROVIDER) == true

                if (!isGpsEnabled) {
                    Toast.makeText(context, "Standortdienste sind deaktiviert. Bitte aktiviere GPS.", Toast.LENGTH_SHORT).show()
                    try {
                        context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    } catch (_: Exception) {}
                    return@FloatingActionButton
                }

                viewModel.updateLocation()
                userLocation?.let { loc ->
                    mapView.controller.animateTo(GeoPoint(loc.latitude, loc.longitude), 13.5, 900L)
                } ?: run {
                    Toast.makeText(context, "Suche GPS-Signal...", Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 24.dp),
            containerColor = CardBg,
            contentColor = GlacierBlue,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
        ) {
            Icon(Icons.Rounded.MyLocation, contentDescription = "Mein Standort", modifier = Modifier.size(24.dp))
        }
    }
}

// ==========================================
// 4. PARTNERLISTE & DETAILS
// ==========================================
@Composable
fun PartnerListView(
    viewModel: TrackerViewModel,
    onNavigateToMap: (Venue) -> Unit,
    onOpenDetail: (Venue) -> Unit
) {
        val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<VenueCategory?>(null) }
    val userLocation by viewModel.currentLocation.collectAsState(initial = null)

    val filteredVenues = remember(searchQuery, selectedCategory) {
        VenueCatalog.venues.filter { venue ->
            (searchQuery.isEmpty() || venue.name.contains(searchQuery, ignoreCase = true) || venue.subtitle.contains(searchQuery, ignoreCase = true)) &&
            (selectedCategory == null || venue.category == selectedCategory)
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text("Gebiet, Bahn, Bad oder Rodelbahn...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = GlacierBlue) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardBg,
                unfocusedContainerColor = CardBg,
                focusedBorderColor = GlacierBlue
            )
        )

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { selectedCategory = null },
                label = { Text("Alle (${VenueCatalog.venues.size})", fontSize = 12.sp, fontWeight = FontWeight.Medium, softWrap = false) },
                shape = RoundedCornerShape(12.dp)
            )
            for (cat in VenueCategory.entries) {
                val count = VenueCatalog.venues.count { it.category == cat }
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text("${cat.iconLabel} ($count)", fontSize = 12.sp, fontWeight = FontWeight.Medium, softWrap = false) },
                    shape = RoundedCornerShape(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(filteredVenues) { venue ->
                val effectivePrice = PriceSyncManager.getCustomPrice(context, venue.id, venue.normalTicketPrice)
                Card(
                    modifier = Modifier.fillMaxWidth().clickable { onOpenDetail(venue) },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardBg),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryBadge(category = venue.category)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(venue.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AlpineDark)
                            }
                            if (venue.subtitle.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(venue.subtitle, fontSize = 11.sp, color = Color.DarkGray)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Regulärer Tarif: ${effectivePrice.formatEuro()}", fontSize = 12.sp, color = MutedText, softWrap = false)
                        }
                        userLocation?.let { loc ->
                            Spacer(modifier = Modifier.width(8.dp))
                            val dist = calculateDistanceKm(loc.latitude, loc.longitude, venue.latitude, venue.longitude)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GlacierBlue.copy(alpha = 0.12f),
                                modifier = Modifier.clickable { onNavigateToMap(venue) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = "Auf Karte zeigen", tint = GlacierBlue, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${"%.0f".format(dist)} km", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlacierBlue, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VenueDetailBottomSheet(
    venue: Venue,
    allPersons: List<PersonProfile> = emptyList(),
    existingVisits: List<VisitEntity> = emptyList(),
    onDismiss: () -> Unit,
    onNavigateToMap: () -> Unit,
    onBookVisit: (LocalDate, Double, String, List<Long>) -> Unit
) {
    val context = LocalContext.current
    val effectivePrice = remember(venue) { PriceSyncManager.getCustomPrice(context, venue.id, venue.normalTicketPrice) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var priceText by remember(effectivePrice) { mutableStateOf(String.format(Locale.US, "%.2f", effectivePrice)) }
    var visitNotes by remember { mutableStateOf("") }
    var showDuplicateWarning by remember { mutableStateOf(false) }
    var selectedPersonIds by remember(allPersons) {
        mutableStateOf(allPersons.filter { it.isDefaultSelected }.map { it.id }.toSet())
    }

    var weatherData by remember { mutableStateOf<CurrentWeather?>(null) }
    var isLoadingWeather by remember { mutableStateOf(true) }

    LaunchedEffect(venue) {
        isLoadingWeather = true
        weatherData = try {
            withContext(Dispatchers.IO) {
                val client = HttpClient(Android) {
                    install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
                }
                val response: OpenMeteoResponse = client.get("https://api.open-meteo.com/v1/forecast") {
                    parameter("latitude", venue.latitude)
                    parameter("longitude", venue.longitude)
                    parameter("current", "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m")
                }.body()
                client.close()
                response.current
            }
        } catch (_: Exception) {
            null
        } finally {
            isLoadingWeather = false
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = CardBg,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Kompakter Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(category = venue.category, size = 38.dp, emojiSize = 19.sp, cornerRadius = 11.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(venue.name, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = AlpineDark)
                    if (venue.subtitle.isNotEmpty()) {
                        Text(venue.subtitle, fontSize = 12.sp, color = MutedText)
                    }
                }
            }

            // 2. Schmale 1-Zeilen-Info (Betrieb + Wetter)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CardSurface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Aktuelles Wetter",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = AlpineDark
                    )
                    if (isLoadingWeather) {
                        CircularProgressIndicator(color = GlacierBlue, modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                    } else if (weatherData != null) {
                        val w = weatherData!!
                        val cond = when (w.weather_code) {
                            0 -> "☀️"
                            1, 2, 3 -> "⛅"
                            45, 48 -> "🌫️"
                            51, 53, 55, 61, 63, 65 -> "🌧️"
                            71, 73, 75, 77, 85, 86 -> "❄️"
                            else -> "☁️"
                        }
                        Text(
                            text = "$cond ${"%.1f".format(w.temperature_2m)}°C • ${"%.0f".format(w.wind_speed_10m)} km/h",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlacierBlue
                        )
                    }
                }
            }

            // 3. Harmonische 50/50-Reihe: Datum & Tarif im identischen OutlinedTextField-Look
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1.1f)) {
                    OutlinedTextField(
                        value = selectedDate.format(DateTimeFormatter.ofPattern("EEE, dd.MM.yy", Locale.GERMAN)),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Datum", fontSize = 11.sp) },
                        leadingIcon = {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, tint = GlacierBlue, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AlpineDark)
                    )
                    // Transparente Klickfläche über dem readOnly TextField öffnet zuverlässig den DatePicker
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDatePicker = true }
                    )
                }

                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        val sanitized = input.replace(',', '.')
                        if (sanitized.isEmpty() || sanitized.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                            priceText = sanitized
                        }
                    },
                    label = { Text("Tarif (€)", fontSize = 11.sp) },
                    trailingIcon = { Text("€", modifier = Modifier.padding(end = 8.dp), fontWeight = FontWeight.Bold, color = GlacierBlue) },
                    modifier = Modifier.weight(0.9f),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    textStyle = LocalTextStyle.current.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AlpineDark)
                )
            }

            if (effectivePrice != (priceText.toDoubleOrNull() ?: 0.0)) {
                Text(
                    text = "Standardtarif wiederherstellen (${effectivePrice.formatEuro()})",
                    fontSize = 11.sp,
                    color = GlacierBlue,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clickable { priceText = String.format(Locale.US, "%.2f", effectivePrice) }
                        .padding(start = 2.dp)
                )
            }

            // 4. Einzeilige Notiz
            OutlinedTextField(
                value = visitNotes,
                onValueChange = { visitNotes = it },
                placeholder = { Text("Optionale Notiz (z. B. Halbtageskarte)", fontSize = 12.sp) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                singleLine = true
            )

            // 5. Personenauswahl (FamilyCheckInSelector)
            if (allPersons.isNotEmpty()) {
                FamilyCheckInSelector(
                    allPersons = allPersons,
                    selectedPersonIds = selectedPersonIds,
                    onTogglePerson = { pId ->
                        selectedPersonIds = if (selectedPersonIds.contains(pId)) {
                            selectedPersonIds - pId
                        } else {
                            selectedPersonIds + pId
                        }
                    }
                )
            }

            val isAlreadyBookedOnDate = existingVisits.any { it.venueId == venue.id && it.date == selectedDate }
            if (isAlreadyBookedOnDate) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CoralWarning.copy(alpha = 0.12f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Warning, contentDescription = null, tint = CoralWarning, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Bereits am ${selectedDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))} eingebucht!",
                            color = CoralWarning,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 6. Aktionsbuttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onNavigateToMap,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.Map, contentDescription = null, tint = GlacierBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Auf Karte", color = GlacierBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }

                Button(
                    onClick = {
                        if (isAlreadyBookedOnDate && !showDuplicateWarning) {
                            showDuplicateWarning = true
                        } else {
                            val finalPrice = priceText.toDoubleOrNull() ?: effectivePrice
                            val finalNote = if (visitNotes.isNotBlank()) visitNotes.trim() else "Über Partneransicht erfasst"
                            onBookVisit(selectedDate, finalPrice, finalNote, selectedPersonIds.toList())
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isAlreadyBookedOnDate && showDuplicateWarning) CoralWarning else GlacierBlue
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isAlreadyBookedOnDate && showDuplicateWarning) "Trotzdem buchen" else "Einbuchen",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        if (showDatePicker) {
            val datePickerState = rememberDatePickerState(
                initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
            )
            DatePickerDialog(
                onDismissRequest = { showDatePicker = false },
                confirmButton = {
                    TextButton(onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                            showDuplicateWarning = false
                        }
                        showDatePicker = false
                    }) { Text("Übernehmen") }
                },
                dismissButton = {
                    TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
                }
            ) {
                DatePicker(state = datePickerState)
            }
        }
    }
}

// ==========================================
// 5. BADGES, CARDS & DIALOGE
// ==========================================
@Composable
fun CategoryBadge(
    category: VenueCategory,
    size: Dp = 28.dp,
    emojiSize: TextUnit = 15.sp,
    cornerRadius: Dp = 8.dp
) {
    val (emoji, bg) = when (category) {
        VenueCategory.SKI -> "⛷️" to Color(0xFFE0F2FE)
        VenueCategory.SLED -> "🛷" to Color(0xFFFFE0B2)
        VenueCategory.ICE -> "⛸️" to Color(0xFFEDE7F6)
        VenueCategory.POOL -> "🏊" to Color(0xFFE0F7FA)
        VenueCategory.CULTURE -> "🏛️" to Color(0xFFFBE9E7)
    }
    Surface(shape = RoundedCornerShape(cornerRadius), color = bg, modifier = Modifier.size(size)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(text = emoji, fontSize = emojiSize, textAlign = TextAlign.Center)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModernVisitCard(
    visit: VisitEntity, persons: List<PersonProfile> = emptyList(),
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    // Nach links wischen = löschen (mit Rückfrage), Antippen = bearbeiten
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) onDelete()
            false // Karte springt zurück; gelöscht wird erst nach Bestätigung
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.35f }
    )
    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(CoralWarning.copy(alpha = 0.9f))
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Löschen", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = Color.White)
                }
            }
        }
    ) {
        val isPartner = visit.isPartnerVisit
        Card(
            modifier = Modifier.fillMaxWidth().clickable { onEdit() },
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CardBg),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(CircleShape).background((if (isPartner) EmeraldGain else MutedText).copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isPartner) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                        contentDescription = null,
                        tint = if (isPartner) EmeraldGain else MutedText,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(visit.venueName, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AlpineDark, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        visit.date.format(DateTimeFormatter.ofPattern("EEE, dd.MM.yyyy", Locale.GERMAN)),
                        fontSize = 12.sp,
                        color = MutedText,
                        maxLines = 1
                    )
                    if (!isPartner) {
                        Text("Kein Freizeitticket-Partner · zählt nicht", fontSize = 11.sp, color = CoralWarning, fontWeight = FontWeight.SemiBold)
                    }
                    if (visit.notes.isNotEmpty()) {
                        Text(visit.notes, fontSize = 12.sp, color = GlacierBlue)
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))
                if (isPartner) {
                    Text("+${visit.savedAmount.formatEuro()}", fontWeight = FontWeight.Black, color = EmeraldGain, fontSize = 15.sp, softWrap = false)
                } else {
                    Text(
                        visit.savedAmount.formatEuro(),
                        fontWeight = FontWeight.Medium,
                        color = MutedText,
                        fontSize = 14.sp,
                        softWrap = false,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough
                    )
                }
            }
        }
    }
}

@Composable
fun MetricTile(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, tint: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.size(40.dp).clip(CircleShape).background(tint.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 11.sp, color = MutedText, fontWeight = FontWeight.Medium, maxLines = 1, softWrap = false)
                Text(value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AlpineDark, softWrap = false)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualVisitDialog(
    venues: List<Venue>,
    allPersons: List<PersonProfile> = emptyList(),
    existingVisits: List<VisitEntity> = emptyList(),
    onDismiss: () -> Unit,
    onConfirm: (Venue, LocalDate, Double, String, List<Long>) -> Unit
) {
    val context = LocalContext.current
    var selectedVenue by remember { mutableStateOf(venues.first()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var priceText by remember {
        val initialEffective = PriceSyncManager.getCustomPrice(context, venues.first().id, venues.first().normalTicketPrice)
        mutableStateOf(String.format(Locale.US, "%.2f", initialEffective))
    }
    var notes by remember { mutableStateOf("") }
    var selectedPersonIds by remember(allPersons) {
        mutableStateOf(allPersons.filter { it.isDefaultSelected }.map { it.id }.toSet())
    }
    var filterText by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDuplicateWarning by remember { mutableStateOf(false) }

    LaunchedEffect(selectedVenue) {
        val effective = PriceSyncManager.getCustomPrice(context, selectedVenue.id, selectedVenue.normalTicketPrice)
        priceText = String.format(Locale.US, "%.2f", effective)
    }

    val displayedVenues = remember(filterText) {
        if (filterText.isEmpty()) venues.take(5)
        else venues.filter { it.name.contains(filterText, ignoreCase = true) || it.subtitle.contains(filterText, ignoreCase = true) }.take(5)
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        showDuplicateWarning = false
                    }
                    showDatePicker = false
                }) { Text("Übernehmen") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Besuch manuell eintragen", fontWeight = FontWeight.Bold, color = AlpineDark) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true },
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = GlacierBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Datum des Ausflugs", fontSize = 11.sp, color = MutedText)
                            Text(selectedDate.format(DateTimeFormatter.ofPattern("EEE, dd.MM.yyyy", Locale.GERMAN)), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AlpineDark)
                            Text("Zugeordnete Saison: ${getSeasonForDate(selectedDate)}", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = GlacierBlue)
                        }
                        Text("ändern", fontSize = 12.sp, color = GlacierBlue, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    placeholder = { Text("Gebiet oder Aktivität suchen...", fontSize = 13.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(6.dp))
                displayedVenues.forEach { v ->
                    val effective = PriceSyncManager.getCustomPrice(context, v.id, v.normalTicketPrice)
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { selectedVenue = v }.padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedVenue.id == v.id, onClick = { selectedVenue = v })
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(v.name, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("${v.category.displayName} • ${effective.formatEuro()}", fontSize = 11.sp, color = MutedText, softWrap = false)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val isAlreadyBooked = existingVisits.any { it.venueId == selectedVenue.id && it.date == selectedDate }
                if (isAlreadyBooked) {
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = CoralWarning.copy(alpha = 0.12f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Warning, contentDescription = null, tint = CoralWarning, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Hinweis: Dieses Ziel wurde am gewählten Tag bereits gebucht!",
                                color = CoralWarning,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                val currentSelectedEffective = PriceSyncManager.getCustomPrice(context, selectedVenue.id, selectedVenue.normalTicketPrice)
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { input ->
                        val sanitized = input.replace(',', '.')
                        if (sanitized.isEmpty() || sanitized.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                            priceText = sanitized
                        }
                    },
                    label = { Text("G\u00FCltiger Tarif (€)") },
                    trailingIcon = { Text("€", modifier = Modifier.padding(end = 12.dp), fontWeight = FontWeight.Bold, color = GlacierBlue) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (currentSelectedEffective != (priceText.toDoubleOrNull() ?: 0.0)) {
                    Text(
                        "Zur\u00FCcksetzen auf Standard (${currentSelectedEffective.formatEuro()})",
                        fontSize = 11.sp,
                        color = GlacierBlue,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable { priceText = String.format(Locale.US, "%.2f", currentSelectedEffective) }.padding(top = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("Optionale Notiz (z. B. 'Halbtageskarte', 'Kaiserwetter')", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                if (allPersons.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    FamilyCheckInSelector(
                        allPersons = allPersons,
                        selectedPersonIds = selectedPersonIds,
                        onTogglePerson = { pId ->
                            selectedPersonIds = if (selectedPersonIds.contains(pId)) {
                                selectedPersonIds - pId
                            } else {
                                selectedPersonIds + pId
                            }
                        }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val alreadyBooked = existingVisits.any { it.venueId == selectedVenue.id && it.date == selectedDate }
                    if (alreadyBooked && !showDuplicateWarning) {
                        showDuplicateWarning = true
                    } else {
                        val currentEffective = PriceSyncManager.getCustomPrice(context, selectedVenue.id, selectedVenue.normalTicketPrice)
                        val finalAmount = priceText.toDoubleOrNull() ?: currentEffective
                        onConfirm(selectedVenue, selectedDate, finalAmount, notes, selectedPersonIds.toList())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (existingVisits.any { it.venueId == selectedVenue.id && it.date == selectedDate } && showDuplicateWarning) CoralWarning else GlacierBlue
                )
            ) {
                Text(if (existingVisits.any { it.venueId == selectedVenue.id && it.date == selectedDate } && showDuplicateWarning) "Trotzdem buchen" else "Jetzt einbuchen")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditVisitDialog(
    visit: VisitEntity,
    allPersons: List<PersonProfile> = emptyList(),
    initialPersonIds: List<Long> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (LocalDate, Double, String, List<Long>) -> Unit
) {
    var editedDate by remember { mutableStateOf(visit.date) }
    var editedNotes by remember { mutableStateOf(visit.notes) }
    var editedPriceText by remember { mutableStateOf(String.format(Locale.US, "%.2f", visit.savedAmount)) }
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedPersonIds by remember(initialPersonIds) {
        mutableStateOf(initialPersonIds.toSet())
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = editedDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        editedDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                    }
                    showDatePicker = false
                }) { Text("Übernehmen", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(GlacierBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = GlacierBlue,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = visit.venueName,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = AlpineDark,
                        maxLines = 1
                    )
                    Text(
                        text = "Eintrag anpassen",
                        fontSize = 12.sp,
                        color = MutedText,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Schlanke Datumskachel in Kurzform
                Surface(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Black.copy(alpha = 0.03f),
                    border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = GlacierBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Datum",
                            fontSize = 12.sp,
                            color = MutedText,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = GlacierBlue.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = editedDate.format(DateTimeFormatter.ofPattern("EEE, dd.MM.yyyy", Locale.GERMAN)),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlacierBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Personen-Auswahl
                if (allPersons.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        
                        FamilyCheckInSelector(
                            allPersons = allPersons,
                            selectedPersonIds = selectedPersonIds,
                            onTogglePerson = { pId ->
                                selectedPersonIds = if (selectedPersonIds.contains(pId)) {
                                    selectedPersonIds - pId
                                } else {
                                    selectedPersonIds + pId
                                }
                            }
                        )
                    }
                }

                // Tarif & Notiz
                OutlinedTextField(
                    value = editedPriceText,
                    onValueChange = { input ->
                        val sanitized = input.replace(',', '.')
                        if (sanitized.isEmpty() || sanitized.matches(Regex("""^\d*(\.\d{0,2})?$"""))) {
                            editedPriceText = sanitized
                        }
                    },
                    label = { Text("Angerechneter Tarif") },
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        Text("€", modifier = Modifier.padding(end = 12.dp), fontWeight = FontWeight.Bold, color = GlacierBlue)
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = editedNotes,
                    onValueChange = { editedNotes = it },
                    label = { Text("Notiz (optional)") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalAmount = editedPriceText.toDoubleOrNull() ?: visit.savedAmount
                    onSave(editedDate, finalAmount, editedNotes, selectedPersonIds.toList())
                },
                colors = ButtonDefaults.buttonColors(containerColor = GlacierBlue),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                Text("Speichern", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Abbrechen", color = MutedText, fontWeight = FontWeight.Medium)
            }
        }
    )
}

@Composable
fun TarifSelectionDialog(
    season: String = getSeasonForDate(LocalDate.now()),
    currentConfig: TicketConfig,
    viewModel: TrackerViewModel,
    onDismiss: () -> Unit,
    onSave: (TicketConfig) -> Unit
) {
    val context = LocalContext.current
    val currentSeasonStr = getSeasonForDate(LocalDate.now())
    val isHistorical = season != currentSeasonStr
    var isEarlyBird by remember { mutableStateOf(currentConfig.isEarlyBird) }
    var selectedCategory by remember { mutableStateOf(currentConfig.category) }
    var syncing by remember { mutableStateOf(false) }

    val defaultPrice = if (currentConfig.isEarlyBird) currentConfig.category.earlyBirdPrice else currentConfig.category.normalPrice
    var customPriceText by remember(season) {
        val initialPrice = viewModel.getHistoricalSeasonPrice(season, defaultPrice)
        mutableStateOf(String.format(java.util.Locale.GERMAN, "%.2f", initialPrice))
    }
    var customLabelText by remember(season) {
        val initialLabel = viewModel.getHistoricalSeasonLabel(
            season,
            currentConfig.category.label + (if (currentConfig.isEarlyBird) " (Vorverkauf)" else "")
        )
        mutableStateOf(initialLabel)
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.94f),
            shape = RoundedCornerShape(28.dp),
            color = CardSurface
        ) {
            Column {
                DialogHeader(
                    icon = Icons.Rounded.ConfirmationNumber,
                    title = if (isHistorical) "Tarif der Saison" else "Mein Ticket",
                    subtitle = "Saison $season",
                    onClose = onDismiss
                ) {
                    if (!isHistorical) {
                        IconButton(
                            onClick = {
                                syncing = true
                                viewModel.manualPriceSync { _, msg ->
                                    syncing = false
                                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                }
                            },
                            enabled = !syncing
                        ) {
                            if (syncing) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Icon(Icons.Rounded.Sync, contentDescription = "Partnerpreise online abgleichen", tint = Color.White)
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isHistorical) {
                        Text(
                            "Für vergangene Saisons gilt Dein damaliger Kaufpreis.",
                            fontSize = 13.sp,
                            color = MutedText
                        )
                        OutlinedTextField(
                            value = customPriceText,
                            onValueChange = { customPriceText = it },
                            label = { Text("Kaufpreis (€)") },
                            leadingIcon = { Icon(Icons.Rounded.Euro, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        OutlinedTextField(
                            value = customLabelText,
                            onValueChange = { customLabelText = it },
                            label = { Text("Bezeichnung (z. B. U23 Vorverkauf)") },
                            leadingIcon = { Icon(Icons.Rounded.Label, contentDescription = null) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                    } else {
                        // Vorverkauf / Normaltarif als Umschalter
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(SectionBg)
                                .padding(4.dp)
                        ) {
                            listOf(true to "Vorverkauf", false to "Normaltarif").forEach { (early, label) ->
                                val selected = isEarlyBird == early
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) GlacierBlue else Color.Transparent)
                                        .clickable { isEarlyBird = early }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        label,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = if (selected) Color.White else AlpineDark
                                    )
                                }
                            }
                        }

                        // Kategorien als Kacheln im Raster
                        TarifCategory.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { cat ->
                                    val isSelected = cat == selectedCategory
                                    val price = if (isEarlyBird) cat.earlyBirdPrice else cat.normalPrice
                                    Surface(
                                        onClick = { selectedCategory = cat },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) GlacierBlue.copy(alpha = 0.16f) else CardBg,
                                        border = BorderStroke(1.5.dp, if (isSelected) GlacierBlue else Color.Transparent),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    tarifCategoryIcon(cat),
                                                    contentDescription = null,
                                                    tint = if (isSelected) GlacierBlue else MutedText,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(modifier = Modifier.weight(1f))
                                                if (isSelected) {
                                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = GlacierBlue, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                cat.label.substringBefore(" ("),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = AlpineDark
                                            )
                                            Text(
                                                cat.label.substringAfter("(", "").removeSuffix(")").ifBlank { "Behindertenpass" },
                                                fontSize = 11.sp,
                                                color = MutedText
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(price.formatEuro(), fontWeight = FontWeight.Black, fontSize = 16.sp, color = GlacierBlue)
                                        }
                                    }
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Abbrechen", color = AlpineDark) }
                        Button(
                            onClick = {
                                if (isHistorical) {
                                    val parsed = customPriceText.replace(",", ".").toDoubleOrNull() ?: defaultPrice
                                    val lbl = customLabelText.ifBlank { "Freizeitticket" }
                                    viewModel.saveHistoricalSeasonConfig(season, parsed, lbl)
                                    onDismiss()
                                } else {
                                    onSave(TicketConfig(category = selectedCategory, isEarlyBird = isEarlyBird))
                                }
                            },
                            modifier = Modifier.weight(1f).height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GlacierBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(14.dp)
                        ) { Text("Speichern", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

private fun tarifCategoryIcon(cat: TarifCategory): androidx.compose.ui.graphics.vector.ImageVector = when (cat) {
    TarifCategory.ADULT -> Icons.Rounded.Person
    TarifCategory.U23 -> Icons.Rounded.School
    TarifCategory.YOUTH -> Icons.Rounded.DirectionsRun
    TarifCategory.CHILD -> Icons.Rounded.ChildCare
    TarifCategory.SENIOR -> Icons.Rounded.Elderly
    TarifCategory.HANDICAPPED -> Icons.Rounded.Accessible
}

/** Einheitlicher Dialog-Kopf mit Verlauf, Symbol und Schließen-Knopf. */
@Composable
fun DialogHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClose: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.linearGradient(listOf(AlpineNavy, GlacierBlue)))
            .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, color = Color.White, fontSize = 17.sp)
            Text(subtitle, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        }
        actions()
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = "Schließen", tint = Color.White)
        }
    }
}

fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double =
    com.example.freizeittickettracker.util.GeoUtils.distanceKm(lat1, lon1, lat2, lon2)

fun createOsmMarkerDrawable(context: Context, emoji: String, backgroundColor: Int, isVisitedToday: Boolean = false): BitmapDrawable {
    val sizePx = 92
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isVisitedToday) android.graphics.Color.parseColor("#10B981") else android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 2f, borderPaint)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = backgroundColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 7f, bgPaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 42f
        textAlign = Paint.Align.CENTER
    }
    val yPos = (canvas.height / 2f - (textPaint.descent() + textPaint.ascent()) / 2f)
    canvas.drawText(emoji, canvas.width / 2f, yPos, textPaint)

    if (isVisitedToday) {
        val badgeRadius = 14f
        val badgeX = sizePx - badgeRadius - 2f
        val badgeY = badgeRadius + 2f

        val badgeBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(badgeX, badgeY, badgeRadius + 2f, badgeBgPaint)

        val checkCirclePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#10B981")
            style = Paint.Style.FILL
        }
        canvas.drawCircle(badgeX, badgeY, badgeRadius, checkCirclePaint)

        val checkTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 18f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val checkY = badgeY - ((checkTextPaint.descent() + checkTextPaint.ascent()) / 2f)
        canvas.drawText("✓", badgeX, checkY, checkTextPaint)
    }

    return BitmapDrawable(context.resources, bitmap)
}

fun createMyLocationMarkerDrawable(context: Context): BitmapDrawable {
    val sizePx = 64
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#330077B6"); style = Paint.Style.FILL }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, sizePx / 2f - 2f, auraPaint)

    val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE; style = Paint.Style.FILL }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, 16f, borderPaint)

    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.parseColor("#0077B6"); style = Paint.Style.FILL }
    canvas.drawCircle(sizePx / 2f, sizePx / 2f, 11f, centerPaint)

    return BitmapDrawable(context.resources, bitmap)
}
@Composable
fun PersonEditDialog(
    person: PersonProfile,
    season: String,
    onDismiss: () -> Unit,
    onSave: (PersonProfile) -> Unit
) {
    var name by remember(person) { mutableStateOf(person.name) }
    var year by remember(person) { mutableStateOf(person.birthYear.toString()) }
    var earlyBird by remember(person) { mutableStateOf(person.isEarlyBird) }
    var useCustomPrice by remember(person) { mutableStateOf(person.customTicketPrice != null) }
    var customPrice by remember(person) { mutableStateOf(person.customTicketPrice?.toString()?.replace(".", ",") ?: "") }
    var familyPackage by remember(person) { mutableStateOf(person.isFamilyPackageApplied) }
    var defaultSelected by remember(person) { mutableStateOf(person.isDefaultSelected) }
    var error by remember { mutableStateOf<String?>(null) }

    val parsedYear = year.toIntOrNull()
    val previewCategory = parsedYear?.let { FamilyTarifEngine.resolveCategory(it, season) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Profil bearbeiten", fontWeight = FontWeight.Bold, color = AlpineDark) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { input -> year = input.filter { it.isDigit() }.take(4); error = null },
                    label = { Text("Jahrgang") },
                    supportingText = previewCategory?.let { { Text("Saison $season: ${it.label}") } },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
                SettingSwitchRow("Vorverkaufspreis (Frühbucher)", earlyBird) { earlyBird = it }
                SettingSwitchRow("Familienpreis (mit Elternteil gekauft)", familyPackage) { familyPackage = it }
                SettingSwitchRow("Bei Schnellbuchung automatisch dabei", defaultSelected) { defaultSelected = it }
                SettingSwitchRow("Eigenen Ticketpreis verwenden", useCustomPrice) { useCustomPrice = it }
                if (useCustomPrice) {
                    OutlinedTextField(
                        value = customPrice,
                        onValueChange = { input -> customPrice = input.filter { it.isDigit() || it == ',' || it == '.' }; error = null },
                        label = { Text("Ticketpreis in €") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }
                error?.let { Text(it, color = CoralWarning, fontSize = 12.sp) }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val price = customPrice.replace(",", ".").toDoubleOrNull()
                    when {
                        trimmed.isBlank() -> error = "Bitte gib einen Namen ein."
                        parsedYear == null || parsedYear !in 1920..java.time.Year.now().value ->
                            error = "Bitte einen gültigen Jahrgang eingeben."
                        useCustomPrice && (price == null || price < 0) -> error = "Bitte einen gültigen Preis eingeben."
                        else -> onSave(
                            person.copy(
                                name = trimmed,
                                birthYear = parsedYear,
                                isEarlyBird = earlyBird,
                                customTicketPrice = if (useCustomPrice) price else null,
                                isFamilyPackageApplied = familyPackage,
                                isDefaultSelected = defaultSelected
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GlacierBlue),
                shape = RoundedCornerShape(12.dp)
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen", color = AccentText) }
        }
    )
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onChange(!checked) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 14.sp, color = AlpineDark, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = GlacierBlue)
        )
    }
}

@Composable
private fun SettingsSectionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    badge: String?,
    subtitle: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SectionBg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(GlacierBlue.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = GlacierBlue, modifier = Modifier.size(17.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AlpineDark)
                    if (subtitle.isNotBlank()) Text(subtitle, fontSize = 12.sp, color = MutedText)
                }
                if (badge != null) {
                    Text(
                        badge,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlacierBlue,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(CardBg)
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun BackupActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    accent: Color,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        color = CardBg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AlpineDark)
        }
    }
}

// ==========================================
// FAMILIENMITGLIEDER & EINSTELLUNGEN DIALOG
// ==========================================
@Composable
fun FamilySettingsDialog(
    viewModel: TrackerViewModel,
    persons: List<PersonProfile>,
    season: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val visits by viewModel.allVisits.collectAsState(initial = emptyList())
    val crossRefs by viewModel.allCrossRefs.collectAsState(initial = emptyList())

    var nameInput by remember { mutableStateOf("") }
    var birthYearInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    var personToDelete by remember { mutableStateOf<PersonProfile?>(null) }
    var personToEdit by remember { mutableStateOf<PersonProfile?>(null) }

    var pendingCsvContent by remember { mutableStateOf<String?>(null) }
    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        uri?.let { targetUri ->
            pendingCsvContent?.let { content ->
                try {
                    context.contentResolver.openOutputStream(targetUri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    }
                    Toast.makeText(context, "\u2705 CSV erfolgreich gespeichert", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "\u274C Fehler beim Speichern", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    var autoBackupFolder by remember { mutableStateOf(AutoBackupSettings.folderUri(context)) }
    val autoBackupLast = remember(autoBackupFolder) { AutoBackupSettings.lastBackupMillis(context) }
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            try {
                AutoBackupSettings.enable(context, uri)
                autoBackupFolder = uri
                Toast.makeText(context, "Automatische Sicherung aktiv", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Ordner kann nicht verwendet werden", Toast.LENGTH_SHORT).show()
            }
        }
    }
    var importRunning by remember { mutableStateOf(false) }
    var importResult by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val text = context.contentResolver.openInputStream(uri)?.use { it.bufferedReader().readText() }.orEmpty()
                importRunning = true
                viewModel.importBackup(text) { imported, skipped, personsCreated ->
                    importRunning = false
                    val personInfo = if (personsCreated > 0) " $personsCreated Profile angelegt." else ""
                    importResult = when {
                        imported == 0 && skipped == 0 && personsCreated == 0 -> false to "Keine gültigen Einträge in der Datei gefunden."
                        skipped > 0 -> true to "$imported Besuche importiert, $skipped waren schon vorhanden.$personInfo"
                        else -> true to "$imported Besuche importiert.$personInfo"
                    }
                }
            } catch (e: Exception) {
                importRunning = false
                importResult = false to "Import fehlgeschlagen: ${e.localizedMessage}"
            }
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(28.dp),
            color = CardSurface
        ) {
            Column {
                DialogHeader(
                    icon = Icons.Rounded.Settings,
                    title = "Einstellungen & Daten",
                    subtitle = "Saison $season",
                    onClose = onDismiss
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ABSCHNITT 1: FAMILIENMITGLIEDER
                    SettingsSectionCard(
                        icon = Icons.Rounded.People,
                        title = "Familie",
                        badge = persons.size.toString(),
                        subtitle = if (persons.isEmpty()) "Lege die Personen an, die ein Freizeitticket haben." else "Zum Bearbeiten antippen"
                    ) {
                        persons.forEach { person ->
                            val tarifPrice = FamilyTarifEngine.calculateTicketPrice(person, season)
                            val category = FamilyTarifEngine.resolveCategory(person.birthYear, season)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CardBg)
                                    .clickable { personToEdit = person }
                                    .padding(start = 10.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(GlacierBlue, FrostTeal))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(person.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(person.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = AlpineDark)
                                    Text(
                                        "${person.birthYear} · ${category.label.substringBefore(" (")}",
                                        fontSize = 12.sp,
                                        color = MutedText
                                    )
                                }
                                Text(tarifPrice.formatEuro(), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = GlacierBlue, softWrap = false)
                                IconButton(onClick = { personToDelete = person }, modifier = Modifier.size(36.dp)) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "${person.name} löschen",
                                        tint = CoralWarning.copy(alpha = 0.8f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = nameInput,
                                onValueChange = { nameInput = it; inputError = null },
                                placeholder = { Text("Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            OutlinedTextField(
                                value = birthYearInput,
                                onValueChange = { input -> birthYearInput = input.filter { it.isDigit() }.take(4); inputError = null },
                                placeholder = { Text("Jahrgang", maxLines = 1, softWrap = false) },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.width(112.dp),
                                shape = RoundedCornerShape(12.dp)
                            )
                            FilledIconButton(
                                onClick = {
                                    val trimmedName = nameInput.trim()
                                    val parsedYear = birthYearInput.trim().toIntOrNull()
                                    when {
                                        trimmedName.isBlank() -> inputError = "Bitte gib einen Namen ein."
                                        parsedYear == null || parsedYear !in 1920..java.time.Year.now().value ->
                                            inputError = "Bitte einen gültigen Jahrgang eingeben (z. B. 2008)."
                                        else -> {
                                            viewModel.addPerson(name = trimmedName, birthYear = parsedYear)
                                            nameInput = ""
                                            birthYearInput = ""
                                            inputError = null
                                        }
                                    }
                                },
                                modifier = Modifier.size(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = GlacierBlue, contentColor = Color.White)
                            ) {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = "Profil anlegen")
                            }
                        }

                        inputError?.let { err ->
                            Text(err, color = CoralWarning, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    // ABSCHNITT 2: DATENSICHERUNG
                    SettingsSectionCard(
                        icon = Icons.Rounded.CloudSync,
                        title = "Datensicherung",
                        badge = null,
                        subtitle = "${visits.size} Besuche und ${persons.size} Profile als CSV"
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackupActionTile(
                                icon = Icons.Rounded.UploadFile,
                                title = "Export",
                                accent = GlacierBlue,
                                enabled = !importRunning,
                                modifier = Modifier.weight(1f)
                            ) {
                                val personNameMap = persons.associate { it.id to it.name }
                                val personsByVisitId = crossRefs
                                    .groupBy { it.visitId }
                                    .mapValues { (_, refs) -> refs.mapNotNull { personNameMap[it.personId] } }
                                pendingCsvContent = AutoBackupManager.exportCsv(visits, personsByVisitId, persons)
                                csvExportLauncher.launch("FTT_Backup_${LocalDate.now()}.csv")
                            }
                            BackupActionTile(
                                icon = Icons.Rounded.Download,
                                title = "Import",
                                accent = EmeraldGain,
                                enabled = !importRunning,
                                modifier = Modifier.weight(1f)
                            ) {
                                importResult = null
                                importLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "text/plain", "*/*"))
                            }
                        }

                        if (importRunning) {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(4.dp)),
                                color = EmeraldGain
                            )
                        }

                        importResult?.let { (ok, message) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background((if (ok) EmeraldGain else CoralWarning).copy(alpha = 0.12f))
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (ok) EmeraldGain else CoralWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(message, fontSize = 12.sp, color = AlpineDark)
                            }
                        }

                        val autoFolder = autoBackupFolder
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(CardBg)
                                .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = EmeraldGain, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Wöchentlich sichern", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = AlpineDark)
                                val last = autoBackupLast
                                Text(
                                    when {
                                        autoFolder == null -> "In einen Ordner Deiner Wahl"
                                        last > 0 -> "Zuletzt " + java.time.Instant.ofEpochMilli(last)
                                            .atZone(java.time.ZoneId.systemDefault())
                                            .format(DateTimeFormatter.ofPattern("dd.MM.yyyy, HH:mm"))
                                        else -> "Erste Sicherung läuft"
                                    },
                                    fontSize = 12.sp,
                                    color = MutedText
                                )
                            }
                            Switch(
                                checked = autoFolder != null,
                                onCheckedChange = { on ->
                                    if (on) {
                                        folderPicker.launch(null)
                                    } else {
                                        AutoBackupSettings.disable(context)
                                        autoBackupFolder = null
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldGain)
                            )
                        }
                    }
                }
            }
        }
    }
    personToEdit?.let { editing ->
        PersonEditDialog(
            person = editing,
            season = season,
            onDismiss = { personToEdit = null },
            onSave = { updated ->
                viewModel.updatePerson(updated)
                personToEdit = null
            }
        )
    }
    if (personToDelete != null) {
        val target = personToDelete!!
        AlertDialog(
            onDismissRequest = { personToDelete = null },
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = "${target.name} entfernen?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AlpineDark
                )
            },
            text = {
                Text(
                    text = "Möchtest du das Profil von \"${target.name}\" wirklich löschen? Die Ausflüge selbst bleiben erhalten, werden dieser Person aber nicht mehr zugerechnet.",
                    fontSize = 13.sp,
                    color = Color.DarkGray
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deletePerson(target)
                        personToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.85f)),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Löschen", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { personToDelete = null }) {
                    Text("Abbrechen", color = MutedText)
                }
            }
        )
    }
}


fun shareStoryImage(context: android.content.Context, uri: android.net.Uri) {
    val sendIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(android.content.Intent.EXTRA_STREAM, uri)
        clipData = android.content.ClipData.newUri(context.contentResolver, "FTT Story", uri)
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = android.content.Intent.createChooser(sendIntent, "Saison-Story teilen").apply {
        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(chooser)
}

fun generateStoryBitmap(
    context: android.content.Context,
    season: String,
    personName: String,
    visitsCount: Int,
    savedAmount: Double,
    ticketPrice: Double,
    theme: StoryTheme,
    topVenueLabel: String = "–",
    topCategoryLabel: String = "–"
): android.graphics.Bitmap {
    val width = 1080
    val height = 1920
    val bitmap = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    // A. Hintergrundbild aus resources laden
    val resId = context.resources.getIdentifier(theme.resName, "drawable", context.packageName)
    var bgLoaded = false
    if (resId != 0) {
        try {
            val options = android.graphics.BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
            val originalBg = android.graphics.BitmapFactory.decodeResource(context.resources, resId, options)
            if (originalBg != null) {
                val destRect = android.graphics.Rect(0, 0, width, height)
                canvas.drawBitmap(originalBg, null, destRect, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG))
                originalBg.recycle()
                bgLoaded = true
            }
        } catch (e: Exception) {
            android.util.Log.e("FTT_STORY", "Fehler beim Laden des Hintergrunds: ${theme.resName}", e)
        }
    }

    // Fallback: Sanfter Gradient, falls das Bild nicht geladen werden konnte
    if (!bgLoaded) {
        val fbGradient = android.graphics.Paint().apply {
            shader = android.graphics.LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                android.graphics.Color.parseColor("#121829"),
                android.graphics.Color.parseColor("#060913"),
                android.graphics.Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fbGradient)
    }

    // Text & Information Overlay
    val isAmortized = ticketPrice > 0 && savedAmount >= ticketPrice
    val percent = if (ticketPrice > 0) ((savedAmount / ticketPrice) * 100).toInt() else 100
    val avgPerDay = if (visitsCount > 0) savedAmount / visitsCount else 0.0
    val cleanVenue = topVenueLabel.replace(Regex("""\s*\(\d+x\)$"""), "").let { if (it.length > 25) it.take(23) + "…" else it }
    val cleanCat = topCategoryLabel.replace(Regex("""^[^\p{L}\p{N}]+\s*"""), "")

    // Farbstile & Lesbarkeits-Schatten (Scrims)
    val textPrimary = android.graphics.Color.WHITE
    val textMuted = android.graphics.Color.parseColor("#94A3B8") // Slate 400
    val accentGold = android.graphics.Color.parseColor("#FBBF24") // Amber 400
    val accentTeal = android.graphics.Color.parseColor("#34D399") // Emerald 400

    // Dunkler Vignette-Verlauf für perfekten Kontrast (oben & unten intensiviert)
    val scrimPaint = android.graphics.Paint().apply {
        shader = android.graphics.LinearGradient(
            0f, 0f, 0f, 650f,
            android.graphics.Color.argb(220, 10, 15, 30),
            android.graphics.Color.TRANSPARENT,
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, width.toFloat(), 650f, scrimPaint)

    val bottomScrim = android.graphics.Paint().apply {
        shader = android.graphics.LinearGradient(
            0f, 1600f, 0f, height.toFloat(),
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.argb(160, 10, 15, 30),
            android.graphics.Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 1600f, width.toFloat(), height.toFloat(), bottomScrim)

    // Schatten-Effekte für Premium-Lesbarkeit
    val textShadow = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        setShadowLayer(14f, 0f, 6f, android.graphics.Color.argb(210, 0, 0, 0))
    }

    // 1. Badge & Header (Oben)
    val brandPaint = android.graphics.Paint(textShadow).apply {
        color = accentGold
        textSize = 28f
        isFakeBoldText = true
        letterSpacing = 0.16f
    }
    canvas.drawText("FREIZEITTICKET WRAPPED  /  $season", 90f, 140f, brandPaint)

    val namePaint = android.graphics.Paint(textShadow).apply {
        textSize = 94f
        isFakeBoldText = true
        letterSpacing = -0.02f
    }
    canvas.drawText(if (personName.isNotBlank()) personName else "Meine Bilanz", 86f, 245f, namePaint)

    // 2. Große Gesamt-Ersparnis (Riesig, plakativ & elegant schattiert)
    val valLabelPaint = android.graphics.Paint(textShadow).apply {
        color = textMuted
        textSize = 28f
        isFakeBoldText = true
        letterSpacing = 0.15f
    }
    canvas.drawText("EINGEFAHRENER GEGENWERT", 90f, 345f, valLabelPaint)

    val valAmountPaint = android.graphics.Paint(textShadow).apply {
        textSize = 152f
        isFakeBoldText = true
        letterSpacing = -0.03f
    }
    canvas.drawText(String.format(java.util.Locale.GERMAN, "%.2f €", savedAmount), 82f, 495f, valAmountPaint)

    // 3. Status & Amortisation
    val statusText = if (isAmortized) {
        val gain = savedAmount - ticketPrice
        "🔥 TICKET AMORTISIERT!  •  +${String.format(java.util.Locale.GERMAN, "%.2f €", gain)} PLUS ($percent%)"
    } else {
        val remain = (ticketPrice - savedAmount).coerceAtLeast(0.0)
        "🚀 $percent% AMORTISIERT  •  NOCH ${String.format(java.util.Locale.GERMAN, "%.2f €", remain)}"
    }
    val statusPaint = android.graphics.Paint(textShadow).apply {
        color = if (isAmortized) accentTeal else accentGold
        textSize = 31f
        isFakeBoldText = true
        letterSpacing = 0.06f
    }
    canvas.drawText(statusText, 90f, 555f, statusPaint)

    // 4. Edle Glassmorphismus-Bento-Karten für Statistiken (Weicher Blur/Overlay-Look)
    val cardPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(165, 12, 18, 38) // Transluzentes Navy-Dunkel
        style = android.graphics.Paint.Style.FILL
    }
    val cardBorder = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.argb(55, 255, 255, 255) // Hauchdünne Glanzkante
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 2.5f
    }

    // Linke Spalte: Ausflüge
    val rectLeft = android.graphics.RectF(90f, 1180f, 510f, 1445f)
    canvas.drawRoundRect(rectLeft, 24f, 24f, cardPaint)
    canvas.drawRoundRect(rectLeft, 24f, 24f, cardBorder)

    // Rechte Spalte: Schnitt pro Tag
    val rectRight = android.graphics.RectF(550f, 1180f, 990f, 1445f)
    canvas.drawRoundRect(rectRight, 24f, 24f, cardPaint)
    canvas.drawRoundRect(rectRight, 24f, 24f, cardBorder)

    // Volle Breite unten: Top-Spot & Favoriten
    val rectFull = android.graphics.RectF(90f, 1485f, 990f, 1720f)
    canvas.drawRoundRect(rectFull, 24f, 24f, cardPaint)
    canvas.drawRoundRect(rectFull, 24f, 24f, cardBorder)

    // Text-Labels und Inhalte auf den Glaskarten
    val labelInCard = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = textMuted
        textSize = 25f
        isFakeBoldText = true
        letterSpacing = 0.08f
    }
    val valueInCardBig = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 76f
        isFakeBoldText = true
        letterSpacing = -0.01f
    }
    val subInCard = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        alpha = 180
        textSize = 28f
    }

    // Linke Karte bespielen
    canvas.drawText("AUSFLÜGE", 130f, 1240f, labelInCard)
    canvas.drawText("$visitsCount", 130f, 1335f, valueInCardBig)
    canvas.drawText("Tage am Berg", 130f, 1395f, subInCard)

    // Rechte Karte bespielen
    canvas.drawText("Ø WERT / TAG", 590f, 1240f, labelInCard)
    canvas.drawText(String.format(java.util.Locale.GERMAN, "%.0f €", avgPerDay), 590f, 1335f, valueInCardBig)
    canvas.drawText("Ersparnis je Trip", 590f, 1395f, subInCard)

    // Untere Großkarte bespielen
    canvas.drawText("TOP-SPOT DER SAISON", 130f, 1540f, labelInCard)

    val spotTitlePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = textPrimary
        textSize = 46f
        isFakeBoldText = true
    }
    canvas.drawText("🏆 $cleanVenue", 130f, 1610f, spotTitlePaint)

    val spotSubPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = accentGold
        textSize = 28f
        isFakeBoldText = true
    }
    canvas.drawText("Hauptkategorie: $cleanCat", 130f, 1675f, spotSubPaint)

    // 5. Footer (Ganz unten)
    val footerPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        alpha = 135
        textSize = 24f
        isFakeBoldText = true
        letterSpacing = 0.1f
    }
    canvas.drawText("🏔️ FREIZEITTICKET TRACKER  •  Saison $season", 90f, 1855f, footerPaint)

    return bitmap
}

fun saveBitmapToCache(context: android.content.Context, bitmap: android.graphics.Bitmap): android.net.Uri? {
    return try {
        val cacheFolder = java.io.File(context.cacheDir, "story_shares").apply { mkdirs() }
        val file = java.io.File(cacheFolder, "ftt_story_${System.currentTimeMillis()}.png")
        val stream = java.io.FileOutputStream(file)
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        stream.close()
        androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    } catch (e: Exception) {
        android.util.Log.e("FTT_SHARE", "Fehler beim Speichern der Story", e)
        null
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun StoryPreviewCarouselDialog(
    season: String,
    personName: String,
    visitsCount: Int,
    savedAmount: Double,
    ticketPrice: Double,
    topVenueLabel: String = "–",
    topCategoryLabel: String = "–",
    onDismiss: () -> Unit,
    onShare: (android.graphics.Bitmap) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val themes = listOf(
        StoryTheme.POSTER_SKI,
        StoryTheme.POSTER_POWDER,
        StoryTheme.POSTER_AURORA,
        StoryTheme.POSTER_RODEL,
        StoryTheme.POSTER_SUMMER
    )

    // Grafiken erst bei Bedarf (aktuelle Seite + Nachbarn) im Hintergrund erzeugen
    val bitmaps = remember(season, personName, visitsCount, savedAmount, ticketPrice, topVenueLabel, topCategoryLabel) {
        androidx.compose.runtime.mutableStateMapOf<Int, android.graphics.Bitmap>()
    }
    fun renderPage(index: Int): android.graphics.Bitmap =
        generateStoryBitmap(context, season, personName, visitsCount, savedAmount, ticketPrice, themes[index], topVenueLabel, topCategoryLabel)

    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { themes.size })
    LaunchedEffect(pagerState.currentPage, bitmaps) {
        val current = pagerState.currentPage
        for (index in listOf(current, current + 1, current - 1)) {
            if (index !in themes.indices || bitmaps.containsKey(index)) continue
            val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { renderPage(index) }
            bitmaps[index] = bmp
        }
    }
    val activeTheme = themes[pagerState.currentPage]

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(24.dp),
            color = AccentText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Story-Design wählen", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text("${activeTheme.categoryTag} • Wische für 5 Motive", fontSize = 12.sp, color = Color.LightGray)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Schließen", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                androidx.compose.foundation.pager.HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val bmp = bitmaps[page]
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                            modifier = Modifier
                                .fillMaxHeight()
                                .aspectRatio(9f / 16f)
                        ) {
                            if (bmp != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = bmp.asImageBitmap(),
                                    contentDescription = themes[page].title,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(color = GlacierBlue)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${activeTheme.title} (${pagerState.currentPage + 1}/${themes.size})",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    repeat(themes.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 10.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) GlacierBlue else Color.White.copy(alpha = 0.3f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = {
                        val page = pagerState.currentPage
                        val chosenBitmap = bitmaps[page] ?: renderPage(page).also { bitmaps[page] = it }
                        onShare(chosenBitmap)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GlacierBlue)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Diese Grafik teilen", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 15.sp)
                }
            }
        }
    }
}
