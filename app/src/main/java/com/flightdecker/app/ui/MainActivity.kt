package com.flightdecker.app.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import com.flightdecker.app.FlightDeckerApp
import com.flightdecker.app.alarm.FlightAlarmScheduler
import com.flightdecker.app.data.Flight
import com.flightdecker.app.data.FlightApiProvider
import com.flightdecker.app.data.FlightDatabase
import com.flightdecker.app.data.FlightPreferences
import com.flightdecker.app.data.HotelDatabase
import com.flightdecker.app.data.HotelStay
import com.flightdecker.app.network.FlightLookupResult
import com.flightdecker.app.network.FlightStatusClient
import com.flightdecker.app.ui.components.AboutAppDialog
import com.flightdecker.app.ui.components.FlightStayLogoBadge
import com.flightdecker.app.ui.components.FlightCard
import com.flightdecker.app.ui.components.FlightDetailSheet
import com.flightdecker.app.ui.components.FlightEditorSheet
import com.flightdecker.app.ui.components.GoogleHotelCard
import com.flightdecker.app.ui.components.GoogleStyleFlightCard
import com.flightdecker.app.ui.components.HotelDetailSheet
import com.flightdecker.app.ui.components.HotelEditorSheet
import com.flightdecker.app.ui.theme.FlightDeckerTheme
import com.flightdecker.app.ui.theme.StatusAmber
import com.flightdecker.app.ui.theme.StatusGreen
import com.flightdecker.app.util.FlightTimeUtils
import com.flightdecker.app.util.ParsedHotelResult
import com.flightdecker.app.util.ParsedItineraryResult
import com.flightdecker.app.util.TicketImportHelper
import com.flightdecker.app.util.TicketImportOutcome
import com.flightdecker.app.util.TripType
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var pendingImport by mutableStateOf<Pair<Uri, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        captureImportIntent(intent)
        val app = application as FlightDeckerApp
        setContent {
            FlightDeckerTheme {
                FlightDeckerRoot(
                    database = app.database,
                    hotelDatabase = app.hotelDatabase,
                    preferences = app.preferences,
                    pendingImport = pendingImport,
                    onConsumeImport = { pendingImport = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureImportIntent(intent)
    }

    private fun captureImportIntent(intent: Intent?) {
        if (intent == null) return
        val mime = intent.type.orEmpty().lowercase()
        val uri: Uri? = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> {
                @Suppress("DEPRECATION")
                intent.getParcelableExtra(Intent.EXTRA_STREAM)
            }
            else -> null
        }
        if (uri != null && (mime.contains("pdf") || mime.startsWith("image/") || uri.toString().lowercase().endsWith(".pdf"))) {
            pendingImport = uri to mime
        }
    }
}

private enum class DeckTab(val label: String) {
    BOARD("Flights"),
    HOTELS("Hotels"),
    SEARCH("Live Search"),
    SETTINGS("Settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlightDeckerRoot(
    database: FlightDatabase,
    hotelDatabase: HotelDatabase,
    preferences: FlightPreferences,
    pendingImport: Pair<Uri, String>?,
    onConsumeImport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val allFlights by database.flights.collectAsState()
    val allHotels by hotelDatabase.hotels.collectAsState()

    var currentTab by remember { mutableIntStateOf(0) }
    var boardSubTab by remember { mutableIntStateOf(0) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val todayIsoDate = remember(nowMillis) {
        com.flightdecker.app.util.FlightTimeUtils.todayIsoDateKey(nowMillis)
    }
    var selectedBoardDate by remember { mutableStateOf(todayIsoDate) }
    var showAllDates by remember { mutableStateOf(false) }

    var use24HourClock by remember { mutableStateOf(preferences.use24HourClock) }
    var apiProvider by remember { mutableStateOf(preferences.apiProvider) }
    var apiKey by remember { mutableStateOf(preferences.apiKey) }

    var selectedFlight by remember { mutableStateOf<Flight?>(null) }
    var isRefreshingDetail by remember { mutableStateOf(false) }
    var showEditor by remember { mutableStateOf(false) }
    var editingFlight by remember { mutableStateOf<Flight?>(null) }
    var selectedHotel by remember { mutableStateOf<HotelStay?>(null) }
    var showHotelEditor by remember { mutableStateOf(false) }
    var editingHotel by remember { mutableStateOf<HotelStay?>(null) }
    var isImporting by remember { mutableStateOf(false) }
    var importedItinerary by remember { mutableStateOf<ParsedItineraryResult?>(null) }
    var importedHotel by remember { mutableStateOf<ParsedHotelResult?>(null) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val handleImportUri: (Uri, String) -> Unit = { uri, mime ->
        isImporting = true
        scope.launch {
            val isPdf = mime.contains("pdf") || uri.toString().lowercase().endsWith(".pdf")
            val outcome = if (isPdf) {
                TicketImportHelper.importFromPdf(context, uri)
            } else {
                TicketImportHelper.importFromImage(context, uri)
            }
            isImporting = false
            when (outcome) {
                is TicketImportOutcome.SuccessFlight -> importedItinerary = outcome.itinerary
                is TicketImportOutcome.SuccessHotel -> importedHotel = outcome.hotel
                is TicketImportOutcome.Error -> snackbarHostState.showSnackbar(
                    outcome.message,
                    duration = SnackbarDuration.Long
                )
            }
        }
    }

    LaunchedEffect(pendingImport) {
        if (pendingImport != null) {
            val (uri, mime) = pendingImport
            onConsumeImport()
            handleImportUri(uri, mime)
        }
    }

    val pdfPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            handleImportUri(uri, "application/pdf")
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            handleImportUri(uri, "image/*")
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {}

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val upcoming = remember(allFlights, nowMillis) {
        allFlights.filter { it.isUpcoming(nowMillis) }.sortedBy { it.effectiveDepartureMillis }
    }
    val past = remember(allFlights, nowMillis) {
        allFlights.filterNot { it.isUpcoming(nowMillis) }.sortedByDescending { it.effectiveDepartureMillis }
    }
    val hasSamples = remember(allFlights) { allFlights.any { it.isSample } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(
                    selected = currentTab == 0,
                    onClick = { currentTab = 0 },
                    icon = { Icon(Icons.Rounded.AirplanemodeActive, contentDescription = null) },
                    label = { Text(DeckTab.BOARD.label) }
                )
                NavigationBarItem(
                    selected = currentTab == 1,
                    onClick = { currentTab = 1 },
                    icon = { Icon(Icons.Rounded.Hotel, contentDescription = null) },
                    label = { Text(DeckTab.HOTELS.label) }
                )
                NavigationBarItem(
                    selected = currentTab == 2,
                    onClick = { currentTab = 2 },
                    icon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    label = { Text(DeckTab.SEARCH.label) }
                )
                NavigationBarItem(
                    selected = currentTab == 3,
                    onClick = { currentTab = 3 },
                    icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
                    label = { Text(DeckTab.SETTINGS.label) }
                )
            }
        },
        floatingActionButton = {
            when (currentTab) {
                0 -> ExtendedFloatingActionButton(
                    onClick = {
                        editingFlight = null
                        showEditor = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Add Flight", fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
                1 -> ExtendedFloatingActionButton(
                    onClick = {
                        editingHotel = null
                        showHotelEditor = true
                    },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text("Add Hotel", fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                0 -> FlightBoardScreen(
                    allFlights = allFlights,
                    upcoming = upcoming,
                    past = past,
                    selectedDate = selectedBoardDate,
                    todayIsoDate = todayIsoDate,
                    showAllDates = showAllDates,
                    onSelectDate = { iso ->
                        selectedBoardDate = iso
                        showAllDates = false
                    },
                    onSelectAllDates = { showAllDates = true },
                    selectedSubTab = boardSubTab,
                    onSelectSubTab = { boardSubTab = it },
                    nowMillis = nowMillis,
                    use24HourClock = use24HourClock,
                    hasSamples = hasSamples,
                    onClearSamples = {
                        allFlights.filter { it.isSample }.forEach { FlightAlarmScheduler.cancelForFlight(context, it.id) }
                        database.deleteSampleFlights()
                        scope.launch { snackbarHostState.showSnackbar("Removed demo flights") }
                    },
                    onFlightClick = { selectedFlight = it },
                    onAddFlightClick = {
                        editingFlight = null
                        showEditor = true
                    },
                    onImportPdf = {
                        pdfPickerLauncher.launch(arrayOf("application/pdf"))
                    },
                    onScanImage = {
                        imagePickerLauncher.launch("image/*")
                    },
                    onAboutClick = { showAboutDialog = true }
                )

                1 -> HotelsBoardScreen(
                    hotels = allHotels,
                    todayIsoDate = todayIsoDate,
                    onHotelClick = { selectedHotel = it },
                    onAddHotelClick = {
                        editingHotel = null
                        showHotelEditor = true
                    },
                    onImportPdf = {
                        pdfPickerLauncher.launch(arrayOf("application/pdf"))
                    },
                    onScanImage = {
                        imagePickerLauncher.launch("image/*")
                    },
                    onAboutClick = { showAboutDialog = true }
                )

                2 -> LiveSearchScreen(
                    provider = apiProvider,
                    apiKey = apiKey,
                    todayIsoDate = todayIsoDate,
                    nowMillis = nowMillis,
                    use24HourClock = use24HourClock,
                    onOpenSettings = { currentTab = 3 },
                    onSaveFlight = { flight ->
                        val saved = database.insert(flight)
                        FlightAlarmScheduler.scheduleForFlight(context, saved)
                        selectedBoardDate = saved.departureIsoDate()
                        showAllDates = false
                        currentTab = 0
                        boardSubTab = 0
                        scope.launch {
                            snackbarHostState.showSnackbar("Saved ${saved.flightNumber} for ${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(saved.departureIsoDate())}")
                        }
                    }
                )

                3 -> SettingsScreen(
                    apiProvider = apiProvider,
                    apiKey = apiKey,
                    use24HourClock = use24HourClock,
                    preferences = preferences,
                    onProviderChange = {
                        apiProvider = it
                        preferences.apiProvider = it
                    },
                    onApiKeyChange = {
                        apiKey = it
                        preferences.apiKey = it
                    },
                    onClockFormatChange = {
                        use24HourClock = it
                        preferences.use24HourClock = it
                    },
                    onSendTestAlert = {
                        FlightAlarmScheduler.scheduleTestAlert(context, delaySeconds = 5)
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                "Test flight alert will fire in 5 seconds!",
                                duration = SnackbarDuration.Short
                            )
                        }
                    },
                    onReloadSamples = {
                        Flight.sampleFlights().forEach { s ->
                            val saved = database.insert(s)
                            FlightAlarmScheduler.scheduleForFlight(context, saved)
                        }
                        currentTab = 0
                        scope.launch { snackbarHostState.showSnackbar("Added sample flights to your board") }
                    },
                    onRequestNotifications = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onAboutClick = { showAboutDialog = true }
                )
            }
        }
    }

    if (showAboutDialog) {
        AboutAppDialog(onDismiss = { showAboutDialog = false })
    }

    selectedFlight?.let { flight ->
        val related = remember(allFlights, flight) {
            if (flight.pnr.isNotBlank()) {
                allFlights.filter { it.id != flight.id && it.pnr.equals(flight.pnr, ignoreCase = true) }
                    .sortedBy { it.effectiveDepartureMillis }
            } else {
                emptyList()
            }
        }
        FlightDetailSheet(
            flight = flight,
            nowMillis = nowMillis,
            use24HourClock = use24HourClock,
            isRefreshing = isRefreshingDetail,
            relatedFlights = related,
            onOpenFlight = { target ->
                selectedFlight = target
                selectedBoardDate = target.departureIsoDate()
            },
            onRefreshLive = {
                if (apiKey.isBlank()) {
                    selectedFlight = null
                    currentTab = 3
                    scope.launch {
                        snackbarHostState.showSnackbar("Add a free AirLabs or Aviationstack API key in Settings for live updates.")
                    }
                } else {
                    isRefreshingDetail = true
                    scope.launch {
                        when (
                            val res = FlightStatusClient.lookupFlight(
                                flightNumberRaw = flight.flightNumber,
                                provider = apiProvider,
                                apiKey = apiKey,
                                targetIsoDate = flight.departureIsoDate()
                            )
                        ) {
                            is FlightLookupResult.Success -> {
                                val merged = flight.copy(
                                    departureTimeMillis = res.flight.departureTimeMillis,
                                    departureDelayMinutes = res.flight.departureDelayMinutes,
                                    arrivalTimeMillis = res.flight.arrivalTimeMillis,
                                    arrivalDelayMinutes = res.flight.arrivalDelayMinutes,
                                    terminalDep = res.flight.terminalDep.ifBlank { flight.terminalDep },
                                    gateDep = res.flight.gateDep.ifBlank { flight.gateDep },
                                    terminalArr = res.flight.terminalArr.ifBlank { flight.terminalArr },
                                    gateArr = res.flight.gateArr.ifBlank { flight.gateArr },
                                    baggageBelt = res.flight.baggageBelt.ifBlank { flight.baggageBelt },
                                    status = res.flight.status
                                )
                                val updated = database.update(merged)
                                FlightAlarmScheduler.scheduleForFlight(context, updated)
                                selectedFlight = updated
                                snackbarHostState.showSnackbar("Updated live status for ${updated.flightNumber}")
                            }
                            is FlightLookupResult.NotFound ->
                                snackbarHostState.showSnackbar("No live record found for ${res.query}")
                            is FlightLookupResult.MissingApiKey ->
                                snackbarHostState.showSnackbar("Add an API key in Settings first.")
                            is FlightLookupResult.Error ->
                                snackbarHostState.showSnackbar(res.message)
                        }
                        isRefreshingDetail = false
                    }
                }
            },
            onToggleAlert = { c24, l3, b45 ->
                val updated = database.update(
                    flight.copy(
                        remindCheckIn24h = c24,
                        remindLeave3h = l3,
                        remindBoarding45m = b45
                    )
                )
                FlightAlarmScheduler.scheduleForFlight(context, updated)
                selectedFlight = updated
            },
            onEdit = {
                editingFlight = flight
                selectedFlight = null
                showEditor = true
            },
            onDelete = {
                FlightAlarmScheduler.cancelForFlight(context, flight.id)
                database.delete(flight.id)
                selectedFlight = null
                scope.launch { snackbarHostState.showSnackbar("Removed ${flight.flightNumber}") }
            },
            onDismiss = { selectedFlight = null }
        )
    }

    if (showEditor) {
        FlightEditorSheet(
            editingFlight = editingFlight,
            onDismiss = {
                showEditor = false
                editingFlight = null
            },
            onSave = { flight ->
                val saved = if (flight.id == 0L) database.insert(flight) else database.update(flight)
                FlightAlarmScheduler.scheduleForFlight(context, saved)
                showEditor = false
                editingFlight = null
                boardSubTab = 0
                scope.launch {
                    snackbarHostState.showSnackbar(
                        "Saved ${saved.flightNumber} (${saved.originCode} → ${saved.destCode})"
                    )
                }
            }
        )
    }

    selectedHotel?.let { hotel ->
        val matchingFlights = remember(allFlights, hotel) {
            allFlights.filter { f ->
                val cityMatches = hotel.city.isNotBlank() &&
                    (f.destCity.equals(hotel.city, ignoreCase = true) ||
                        f.originCity.equals(hotel.city, ignoreCase = true))
                val dateMatches = hotel.overlapsDate(f.departureIsoDate()) ||
                    f.departureIsoDate() == FlightTimeUtils.addDaysToIsoDate(hotel.checkInDateIso, -1) ||
                    f.departureIsoDate() == hotel.checkOutDateIso
                cityMatches && dateMatches
            }.sortedBy { it.effectiveDepartureMillis }
        }
        HotelDetailSheet(
            hotel = hotel,
            relatedFlights = matchingFlights,
            use24HourClock = use24HourClock,
            onOpenFlight = { target ->
                selectedHotel = null
                selectedFlight = target
                selectedBoardDate = target.departureIsoDate()
                currentTab = 0
            },
            onEdit = {
                editingHotel = hotel
                selectedHotel = null
                showHotelEditor = true
            },
            onDelete = {
                hotelDatabase.delete(hotel.id)
                selectedHotel = null
                scope.launch { snackbarHostState.showSnackbar("Removed ${hotel.hotelName}") }
            },
            onDismiss = { selectedHotel = null }
        )
    }

    if (showHotelEditor) {
        HotelEditorSheet(
            editingHotel = editingHotel,
            onDismiss = {
                showHotelEditor = false
                editingHotel = null
            },
            onSave = { stay ->
                val saved = if (stay.id == 0L) hotelDatabase.insert(stay) else hotelDatabase.update(stay)
                showHotelEditor = false
                editingHotel = null
                currentTab = 1
                scope.launch { snackbarHostState.showSnackbar("Saved ${saved.hotelName}") }
            }
        )
    }

    if (isImporting) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Reading ticket or hotel voucher...", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }

    importedHotel?.let { result ->
        ModalBottomSheet(
            onDismissRequest = { importedHotel = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Imported ${result.sourceLabel}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Extracted offline — review your hotel stay before saving.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "HOTEL",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                GoogleHotelCard(hotel = result.hotel, footerLabel = "Offline preview · ${result.sourceLabel}")

                if (result.detectedFields.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        result.detectedFields.forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusGreen.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "✓ $tag",
                                    color = StatusGreen,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (result.warnings.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            result.warnings.forEach { note ->
                                Text(
                                    text = "• $note",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            editingHotel = result.hotel
                            importedHotel = null
                            showHotelEditor = true
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Text("Edit Details")
                    }
                    Button(
                        onClick = {
                            val saved = hotelDatabase.insert(result.hotel)
                            importedHotel = null
                            currentTab = 1
                            scope.launch {
                                snackbarHostState.showSnackbar("Saved ${saved.hotelName} to Hotels")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f).height(50.dp)
                    ) {
                        Text("Save Hotel", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    importedItinerary?.let { itinerary ->
        val selectedIndices = remember(itinerary) {
            mutableStateOf(itinerary.segments.indices.toSet())
        }
        val checkedSet = selectedIndices.value

        ModalBottomSheet(
            onDismissRequest = { importedItinerary = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (itinerary.segments.size > 1) {
                                "${itinerary.tripType.label} • ${itinerary.segments.size} Flights Found"
                            } else {
                                "Imported from ${itinerary.sourceLabel}"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (itinerary.segments.size > 1) {
                                "Extracted offline from ${itinerary.sourceLabel} — tap legs to include or exclude."
                            } else {
                                "Review your flight card below before saving."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (itinerary.tripType != TripType.ONE_WAY) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = itinerary.tripType.label.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                itinerary.segments.forEachIndexed { idx, segment ->
                    val isSelected = idx in checkedSet

                    // Layover banner between connecting legs
                    if (segment.layoverMinutesBefore != null && segment.layoverAirportCode != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = StatusAmber.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, StatusAmber.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "Layover: ${FlightTimeUtils.formatDurationMinutes(segment.layoverMinutesBefore)} in ${segment.layoverAirportCode}",
                                    color = StatusAmber,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // Leg header with selection toggle and Edit button
                    if (itinerary.segments.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    selectedIndices.value = if (isSelected) {
                                        checkedSet - idx
                                    } else {
                                        checkedSet + idx
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (isSelected) "✓ ${segment.roleLabel}" else segment.roleLabel,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            )
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(
                                onClick = {
                                    editingFlight = segment.flight
                                    importedItinerary = null
                                    showEditor = true
                                }
                            ) {
                                Text("Edit")
                            }
                        }
                    }

                    GoogleStyleFlightCard(
                        flight = segment.flight,
                        nowMillis = nowMillis,
                        use24HourClock = use24HourClock,
                        footerLabel = "Local airport times · ${segment.roleLabel} · ${itinerary.sourceLabel}"
                    )

                    if (segment.detectedFields.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            segment.detectedFields.forEach { tag ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StatusGreen.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "✓ $tag",
                                        color = StatusGreen,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (segment.warnings.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                segment.warnings.forEach { note ->
                                    Text(
                                        text = "• $note",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                            }
                        }
                    }

                    if (idx < itinerary.segments.lastIndex) {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                val saveCount = checkedSet.size
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (itinerary.segments.size == 1) {
                        OutlinedButton(
                            onClick = {
                                editingFlight = itinerary.segments.first().flight
                                importedItinerary = null
                                showEditor = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text("Edit Details")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { importedItinerary = null },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(50.dp)
                        ) {
                            Text("Cancel")
                        }
                    }
                    Button(
                        enabled = saveCount > 0,
                        onClick = {
                            val toSave = itinerary.segments
                                .filterIndexed { i, _ -> i in checkedSet }
                                .map { it.flight }
                            val savedList = toSave.map { f ->
                                val saved = database.insert(f)
                                FlightAlarmScheduler.scheduleForFlight(context, saved)
                                saved
                            }
                            importedItinerary = null
                            val firstSaved = savedList.firstOrNull()
                            if (firstSaved != null) {
                                selectedBoardDate = firstSaved.departureIsoDate()
                                // When importing a round trip or connecting itinerary, show All so every leg is immediately visible
                                showAllDates = savedList.size > 1
                            }
                            currentTab = 0
                            boardSubTab = 0
                            scope.launch {
                                val msg = if (savedList.size == 1) {
                                    "Saved ${savedList.first().flightNumber} for ${FlightTimeUtils.formatIsoDateShort(savedList.first().departureIsoDate())}"
                                } else {
                                    "Saved ${savedList.size} ${itinerary.tripType.label.lowercase()} flights & scheduled alerts!"
                                }
                                snackbarHostState.showSnackbar(msg)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.4f).height(50.dp)
                    ) {
                        Text(
                            text = when {
                                saveCount == 1 -> "Save Flight"
                                else -> "Save All $saveCount Flights"
                            },
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HotelsBoardScreen(
    hotels: List<HotelStay>,
    todayIsoDate: String,
    onHotelClick: (HotelStay) -> Unit,
    onAddHotelClick: () -> Unit,
    onImportPdf: () -> Unit,
    onScanImage: () -> Unit,
    onAboutClick: () -> Unit
) {
    val ordered = remember(hotels, todayIsoDate) {
        val upcoming = hotels.filter { it.isUpcomingOrActive(todayIsoDate) }.sortedBy { it.checkInDateIso }
        val past = hotels.filterNot { it.isUpcomingOrActive(todayIsoDate) }.sortedByDescending { it.checkOutDateIso }
        upcoming + past
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlightStayLogoBadge(size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hotels",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (ordered.isNotEmpty()) {
                        "${ordered.size} saved ${if (ordered.size == 1) "stay" else "stays"} · offline voucher details"
                    } else {
                        "Import any hotel voucher PDF or add manually"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onAboutClick) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "About Flight & Stay Decker",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // One-tap Import Hotel Voucher PDF / Scan Screenshot bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onImportPdf,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import PDF", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onScanImage,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan Image", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        if (ordered.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Hotel,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("No hotel stays yet", style = MaterialTheme.typography.titleLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Upload a hotel voucher PDF — Flight & Stay Decker auto-detects check-in, check-out, room, address, booking #, cancellation & price.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = onImportPdf, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Import Voucher")
                    }
                    OutlinedButton(onClick = onAddHotelClick, shape = RoundedCornerShape(14.dp)) {
                        Text("Add Manually")
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(ordered, key = { it.id }) { stay ->
                    GoogleHotelCard(
                        hotel = stay,
                        onClick = { onHotelClick(stay) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FlightBoardScreen(
    allFlights: List<Flight>,
    upcoming: List<Flight>,
    past: List<Flight>,
    selectedDate: String,
    todayIsoDate: String,
    showAllDates: Boolean,
    onSelectDate: (String) -> Unit,
    onSelectAllDates: () -> Unit,
    selectedSubTab: Int,
    onSelectSubTab: (Int) -> Unit,
    nowMillis: Long,
    use24HourClock: Boolean,
    hasSamples: Boolean,
    onClearSamples: () -> Unit,
    onFlightClick: (Flight) -> Unit,
    onAddFlightClick: () -> Unit,
    onImportPdf: () -> Unit,
    onScanImage: () -> Unit,
    onAboutClick: () -> Unit
) {
    val datesWithFlights = remember(allFlights) {
        allFlights.map { it.departureIsoDate() }.toSet()
    }
    val flightsOnSelectedDate = remember(allFlights, selectedDate) {
        allFlights.filter { it.isOnDate(selectedDate) }.sortedBy { it.effectiveDepartureMillis }
    }
    val nextUpcomingFlight = upcoming.firstOrNull()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FlightStayLogoBadge(size = 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Flight & Stay Decker",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = when {
                        !showAllDates && flightsOnSelectedDate.isNotEmpty() ->
                            "${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(selectedDate)} • ${flightsOnSelectedDate.size} ${if (flightsOnSelectedDate.size == 1) "flight" else "flights"}"
                        !showAllDates ->
                            "${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(selectedDate)} • No flights"
                        upcoming.isNotEmpty() ->
                            "${upcoming.first().flightNumber} • ${upcoming.first().countdownHeadline(nowMillis)}"
                        else -> "Your flight times, gates & alerts"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (hasSamples) {
                TextButton(onClick = onClearSamples) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Clear demo")
                }
            }
            IconButton(onClick = onAboutClick) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = "About Flight & Stay Decker",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // One-tap Import Ticket PDF / Scan Screenshot bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onImportPdf,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Import PDF", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
            OutlinedButton(
                onClick = onScanImage,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(44.dp)
            ) {
                Icon(Icons.Rounded.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Scan Image", fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }

        // Google-style Date Tab Strip (defaults to Today; shows only the chosen date)
        com.flightdecker.app.ui.components.DateTabStrip(
            selectedIsoDate = selectedDate,
            todayIsoDate = todayIsoDate,
            datesWithFlights = datesWithFlights,
            showAllChip = true,
            allSelected = showAllDates,
            onSelectDate = onSelectDate,
            onSelectAll = onSelectAllDates
        )

        if (showAllDates) {
            TabRow(selectedTabIndex = selectedSubTab, containerColor = MaterialTheme.colorScheme.background) {
                Tab(
                    selected = selectedSubTab == 0,
                    onClick = { onSelectSubTab(0) },
                    text = { Text(if (upcoming.isNotEmpty()) "Upcoming (${upcoming.size})" else "Upcoming") }
                )
                Tab(
                    selected = selectedSubTab == 1,
                    onClick = { onSelectSubTab(1) },
                    text = { Text(if (past.isNotEmpty()) "Past (${past.size})" else "Past") }
                )
            }
        }

        val list = when {
            !showAllDates -> flightsOnSelectedDate
            selectedSubTab == 0 -> upcoming
            else -> past
        }

        if (list.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier.size(80.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Flight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(38.dp))
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = if (!showAllDates) {
                        "No flights on ${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(selectedDate)}"
                    } else if (selectedSubTab == 0) {
                        "No upcoming flights"
                    } else {
                        "No past flights yet"
                    },
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Only flights for the selected date are shown here.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!showAllDates && nextUpcomingFlight != null) {
                    val nextDate = nextUpcomingFlight.departureIsoDate()
                    if (nextDate != selectedDate) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { onSelectDate(nextDate) },
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("Jump to ${nextUpcomingFlight.flightNumber} (${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(nextDate)})")
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(onClick = onAddFlightClick, shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Flight")
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(list, key = { it.id }) { flight ->
                    FlightCard(
                        flight = flight,
                        nowMillis = nowMillis,
                        use24HourClock = use24HourClock,
                        highlighted = flight.id == list.firstOrNull()?.id,
                        onClick = { onFlightClick(flight) }
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveSearchScreen(
    provider: FlightApiProvider,
    apiKey: String,
    todayIsoDate: String,
    nowMillis: Long,
    use24HourClock: Boolean,
    onOpenSettings: () -> Unit,
    onSaveFlight: (Flight) -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(todayIsoDate) }
    var searching by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<FlightLookupResult?>(null) }

    val runSearch: (String, String) -> Unit = { input, isoDate ->
        val cleaned = input.trim()
        query = cleaned
        selectedDate = isoDate
        if (cleaned.isNotEmpty()) {
            searching = true
            result = null
            scope.launch {
                val res = FlightStatusClient.lookupFlight(
                    flightNumberRaw = cleaned,
                    provider = provider,
                    apiKey = apiKey,
                    targetIsoDate = isoDate
                )
                result = if (res is FlightLookupResult.MissingApiKey) {
                    val preview = FlightStatusClient.buildPreviewFlight(cleaned, targetIsoDate = isoDate)
                    if (preview != null) FlightLookupResult.Success(preview, isPreview = true) else res
                } else {
                    res
                }
                searching = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 16.dp)
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Text("Live Flight Search", style = MaterialTheme.typography.headlineMedium)
            Text(
                text = if (apiKey.isNotBlank()) {
                    "Showing live info only for ${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(selectedDate)}"
                } else {
                    "Pick a date & flight number to preview that day only."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it.uppercase() },
                label = { Text("Flight number (e.g. AI 919, 6E 2041)") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Search
                ),
                keyboardActions = KeyboardActions(onSearch = { runSearch(query, selectedDate) }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Exact Google-style Date Tab Strip filtering Live Search strictly to one date
        com.flightdecker.app.ui.components.DateTabStrip(
            selectedIsoDate = selectedDate,
            todayIsoDate = todayIsoDate,
            onSelectDate = { newDate ->
                selectedDate = newDate
                if (query.trim().length >= 3) {
                    runSearch(query, newDate)
                }
            }
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { runSearch(query, selectedDate) },
                enabled = !searching && query.trim().length >= 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                if (searching) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Checking ${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(selectedDate)}...")
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Check Status (${com.flightdecker.app.util.FlightTimeUtils.formatIsoDateShort(selectedDate)})", fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text("Quick lookups", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("AI 919", "6E 2041", "AI 101", "EK 541", "SQ 423").forEach { code ->
                    FilterChip(
                        selected = query.equals(code, ignoreCase = true),
                        onClick = { runSearch(code, selectedDate) },
                        label = { Text(code) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

        when (val r = result) {
            is FlightLookupResult.Success -> {
                if (r.isPreview) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Preview data — add a free API key in Settings for real-time updates.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenSettings) { Text("Setup") }
                        }
                    }
                }
                GoogleStyleFlightCard(
                    flight = r.flight,
                    nowMillis = nowMillis,
                    use24HourClock = use24HourClock,
                    footerLabel = if (r.isPreview) "Showing local airport times · Preview data" else "Showing local airport times · Live API"
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { onSaveFlight(r.flight) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Save to My Flights & Set Alerts", fontWeight = FontWeight.SemiBold)
                }
            }
            is FlightLookupResult.MissingApiKey -> {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("API key needed for live lookup", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Paste a free API key from ${r.provider.website} in Settings to search any live flight worldwide, or tap one of the quick lookup chips above to preview.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(onClick = onOpenSettings, shape = RoundedCornerShape(12.dp)) {
                            Text("Open Settings")
                        }
                    }
                }
            }
            is FlightLookupResult.NotFound -> {
                Text("No active flight found for ${r.query}.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            is FlightLookupResult.Error -> {
                Text(r.message, color = MaterialTheme.colorScheme.error)
            }
            null -> {}
        }
        }
    }
}

@Composable
private fun SettingsScreen(
    apiProvider: FlightApiProvider,
    apiKey: String,
    use24HourClock: Boolean,
    preferences: FlightPreferences,
    onProviderChange: (FlightApiProvider) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onClockFormatChange: (Boolean) -> Unit,
    onSendTestAlert: () -> Unit,
    onReloadSamples: () -> Unit,
    onRequestNotifications: () -> Unit,
    onAboutClick: () -> Unit
) {
    val context = LocalContext.current
    var showKey by remember { mutableStateOf(false) }
    var alarmSound by remember { mutableStateOf(preferences.alarmSoundEnabled) }

    val exactOk = FlightAlarmScheduler.canScheduleExactAlarms(context)
    val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)
        Text(
            text = "Configure live flight API, clock display, and reliable alarm alerts.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(18.dp))

        Text("Live Flight API (Optional)", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Use a free key from airlabs.co (HTTPS) or aviationstack.com to fetch real-time delays, terminals, and gates.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FlightApiProvider.entries.forEach { prov ->
                FilterChip(
                    selected = apiProvider == prov,
                    onClick = { onProviderChange(prov) },
                    label = { Text(if (prov == FlightApiProvider.AIRLABS) "AirLabs" else "Aviationstack") }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedTextField(
            value = apiKey,
            onValueChange = onApiKeyChange,
            label = { Text("${apiProvider.website} API key") },
            placeholder = { Text("Paste API key here") },
            leadingIcon = { Icon(Icons.Rounded.CloudDone, contentDescription = null) },
            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = {
                TextButton(onClick = { showKey = !showKey }) {
                    Text(if (showKey) "Hide" else "Show")
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(16.dp))

        Text("Alerts & Reliability", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))

        StatusRow(
            title = "Notifications",
            ok = notifOk,
            actionText = "Allow",
            onAction = onRequestNotifications
        )
        Spacer(modifier = Modifier.height(8.dp))
        StatusRow(
            title = "Exact Alarms",
            ok = exactOk,
            actionText = "Enable",
            onAction = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                            data = Uri.parse("package:${context.packageName}")
                        }
                    )
                }
            }
        )

        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onSendTestAlert,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Send Test Flight Alert (5 sec)", fontWeight = FontWeight.SemiBold)
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("24-hour clock", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("Show times like 18:45 instead of 6:45 PM", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = use24HourClock, onCheckedChange = onClockFormatChange)
        }

        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Alarm tone for alerts", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Text("Uses your device alarm sound", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = alarmSound,
                onCheckedChange = {
                    alarmSound = it
                    preferences.alarmSoundEnabled = it
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
            onClick = onReloadSamples,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {
            Text("Add Sample Flights (Demo)")
        }

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(16.dp))

        Text("Home Screen Widgets", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Pin a Google-style dark flight status card (BOM → DXB, terminals, gates, times & live progress) directly to your Android home screen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val ok = com.flightdecker.app.widget.FlightWidgetHelper.requestPinWidget(context, compact = false)
                    if (!ok) {
                        android.widget.Toast.makeText(
                            context,
                            "Long-press your home screen → Widgets → Flight & Stay Decker",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text("Add Full Card", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = {
                    val ok = com.flightdecker.app.widget.FlightWidgetHelper.requestPinWidget(context, compact = true)
                    if (!ok) {
                        android.widget.Toast.makeText(
                            context,
                            "Long-press your home screen → Widgets → Flight & Stay Decker",
                            android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Text("Compact Strip")
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(modifier = Modifier.height(16.dp))

        Text("About", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Surface(
            onClick = onAboutClick,
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlightStayLogoBadge(size = 40.dp)
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Flight & Stay Decker",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Version ${com.flightdecker.app.BuildConfig.VERSION_NAME} · Created by Smit Bakori",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = "Info →",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    ok: Boolean,
    actionText: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, if (ok) StatusGreen.copy(alpha = 0.35f) else StatusAmber.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (ok) StatusGreen else StatusAmber,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (ok) {
                Text("Active", color = StatusGreen, style = MaterialTheme.typography.labelLarge)
            } else {
                TextButton(onClick = onAction) { Text(actionText, fontWeight = FontWeight.Bold) }
            }
        }
    }
}
