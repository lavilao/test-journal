package com.example.ui.screens

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.BatteryManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SubdirectoryArrowRight
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.AsyncImage
import com.example.contacts.ContactsHelper
import com.example.data.DeviceCalendarEvent
import com.example.data.model.EntryWithRelations
import com.example.data.model.JournalEntry
import com.example.habit.HabitEngine
import com.example.habit.HabitMiners
import com.example.rss.RssArticle
import com.example.semantic.JournalInsights
import com.example.telemetry.ForecastData
import com.example.telemetry.RealWeatherData
import com.example.telemetry.WeatherCity
import com.example.ui.components.CityPickerModal
import com.example.ui.components.GlassLabel
import com.example.ui.components.GlassRing
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.RssOfflineReaderModal
import com.example.ui.theme.AmberNode
import com.example.ui.theme.NowBriefNewsBlue
import com.example.ui.theme.NowBriefVitalsGreen
import com.example.ui.theme.tabular
import com.example.viewmodel.JournalViewModel
import com.example.viewmodel.MainNavTab
import com.example.wallpaper.SunCycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class WorkspaceTab {
    PAGINAS,
    TABLERO,
    NOTICIAS
}

private val WORKSPACE_STATUS_FILTERS = listOf("Todas", "Inbox", "En curso", "Listo", "Archivado")
private val KANBAN_LANES = listOf("Inbox", "En curso", "Listo")

/**
 * Calm, matte Notion-caliber Workspace Home + collapsible NowBrief.
 * Zero idle animation loops, crisp typography & hairline contrast, nested sub-page
 * tree awareness, Fijadas quick-jump strip, List + Kanban board views, and
 * full semantic/device universal search.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NowBriefHomeScreen(
    viewModel: JournalViewModel,
    onNavigateToNewEntry: () -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    onOpenLens: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenRoutines: () -> Unit = {},
    onOpenNews: () -> Unit = {},
    onBackToDesk: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val entries by viewModel.entries.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val weather by viewModel.realWeather.collectAsState()
    val weatherForecast by viewModel.weatherForecast.collectAsState()
    val rssArticles by viewModel.rssArticles.collectAsState()
    val isRssLoading by viewModel.isRssLoading.collectAsState()
    val calendarEvents by viewModel.upcomingCalendarEvents.collectAsState()
    val nextReminder by viewModel.nextActiveReminder.collectAsState()
    val selectedCity by viewModel.selectedWeatherCity.collectAsState()
    val habitDigest by viewModel.habitDigest.collectAsState()
    val onThisDayMemories by viewModel.onThisDayMemories.collectAsState()
    val deviceFiles by viewModel.deviceFilesResults.collectAsState()
    val deviceContacts by viewModel.deviceContactsResults.collectAsState()
    val semanticSearch by viewModel.semanticSearch.collectAsState()
    val hasStoragePermission by viewModel.hasStoragePermission.collectAsState()
    val writingStats = remember(entries) { JournalInsights.computeWritingStats(entries) }

    var hasContactsPermission by remember {
        mutableStateOf(viewModel.deviceSearchManager.hasContactsPermission())
    }

    var homeSearchQuery by rememberSaveable { mutableStateOf("") }
    var selectedWorkspaceTab by rememberSaveable { mutableStateOf(WorkspaceTab.PAGINAS) }
    var selectedStatusFilter by rememberSaveable { mutableStateOf("Todas") }
    var briefExpanded by rememberSaveable { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }

    var showCityPicker by remember { mutableStateOf(false) }
    var showPhotoChoiceDialog by remember { mutableStateOf(false) }
    var readerArticle by remember { mutableStateOf<RssArticle?>(null) }

    // Multi-select pages (long-press to enter, tap to toggle, batch delete)
    var selectionMode by remember { mutableStateOf(false) }
    var selectedMemoryIds by remember { mutableStateOf(setOf<Long>()) }

    fun exitSelection() {
        selectionMode = false
        selectedMemoryIds = emptySet()
    }

    val deleteSelected: () -> Unit = {
        val ids = selectedMemoryIds.toList()
        if (ids.isNotEmpty()) {
            ids.forEach { viewModel.deleteEntry(it) }
            Toast.makeText(context, "${ids.size} páginas eliminadas", Toast.LENGTH_SHORT).show()
            exitSelection()
        }
    }

    // Runtime permission launchers (contextual to Brief / search)
    val activityPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { viewModel.refreshTelemetry() }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) viewModel.refreshCalendarEvents()
        viewModel.refreshTelemetry()
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.refreshStoragePermission()
        if (homeSearchQuery.isNotBlank()) viewModel.searchDevice(homeSearchQuery)
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (granted && homeSearchQuery.isNotBlank()) viewModel.searchDevice(homeSearchQuery)
    }

    // Gallery Picker & Camera Capture launchers for Search bar camera icon
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val persistentUri = viewModel.repository.persistImageToLocalStorage(uri)
            viewModel.saveEntry(
                id = 0L,
                title = "Foto de Galería",
                body = "Recuerdo visual guardado en el dispositivo.",
                iconEmoji = "🖼️",
                attachedImageUri = Uri.parse(persistentUri),
                onComplete = { newId -> onNavigateToDetail(newId) }
            )
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            try {
                val photoDir = File(context.filesDir, "photos").apply { if (!exists()) mkdirs() }
                val photoFile = File(photoDir, "IMG_${System.currentTimeMillis()}.jpg")
                FileOutputStream(photoFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
                }
                val localUri = Uri.fromFile(photoFile)
                viewModel.saveEntry(
                    id = 0L,
                    title = "Foto de Cámara",
                    body = "Foto capturada con la cámara y guardada en el dispositivo.",
                    iconEmoji = "📷",
                    attachedImageUri = localUri,
                    onComplete = { newId -> onNavigateToDetail(newId) }
                )
                Toast.makeText(context, "Foto guardada en tu espacio", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Error al guardar foto: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Device-wide & semantic note search while typing
    LaunchedEffect(homeSearchQuery) {
        viewModel.searchDevice(homeSearchQuery)
        viewModel.onSemanticSearchChanged(homeSearchQuery)
    }

    // Lifecycle-gated clock ticker: 0 work while paused/backgrounded
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(30_000L)
            }
        }
    }

    val nextAlarmText = remember(nowMillis) {
        try {
            val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            val trigger = am?.nextAlarmClock?.triggerTime
            if (trigger != null && trigger > System.currentTimeMillis()) {
                val f = SimpleDateFormat("EEE d · HH:mm", Locale.getDefault())
                "Alarma ${f.format(Date(trigger))}"
            } else null
        } catch (_: Exception) {
            null
        }
    }
    val lowBatteryText = remember(nowMillis) {
        try {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val capacity = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (capacity in 1..20) "Batería $capacity%" else null
        } catch (_: Exception) {
            null
        }
    }

    val timeFormat = remember { SimpleDateFormat("H:mm", Locale.getDefault()) }
    val dateFormat = remember { SimpleDateFormat("EEEE d MMM", Locale.getDefault()) }

    val isDark = isSystemInDarkTheme()
    val dynamicBgOn = remember(weather.weatherCode) { SunCycle.isDynamicAtmosphereEnabled(context) }
    val skyCoords = remember(nowMillis) { SunCycle.lastCoordinates(context) }
    val skyDaylight = remember(nowMillis, skyCoords) {
        SunCycle.daylightFor(nowMillis, skyCoords?.first, skyCoords?.second)
    }
    val skyPhase = SunCycle.phaseAt(nowMillis, skyDaylight)
    val skyWeather = SunCycle.weatherFromCode(weather.weatherCode ?: SunCycle.lastWeatherCode(context))
    val useLightHeaderText = if (dynamicBgOn) {
        SunCycle.isDarkHeaderBackdrop(skyPhase, skyWeather, isDark)
    } else {
        isDark
    }
    val heroColor = when {
        !dynamicBgOn -> MaterialTheme.colorScheme.onSurface
        useLightHeaderText -> Color.White
        else -> Color(0xFF132033)
    }
    val headerSecondaryColor = when {
        !dynamicBgOn -> MaterialTheme.colorScheme.onSurfaceVariant
        useLightHeaderText -> Color.White.copy(alpha = 0.88f)
        else -> Color(0xFF2D3E52)
    }
    val headerAccentColor = when {
        !dynamicBgOn -> MaterialTheme.colorScheme.primary
        useLightHeaderText -> Color(0xFFFFD8A8)
        else -> Color(0xFFB5511E)
    }

    val greeting = remember(nowMillis) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 6 -> "Buenas noches"
            hour < 12 -> "Buenos días"
            hour < 19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }

    // Derived Workspace hierarchy helpers (memoized on entries)
    val entriesById = remember(entries) { entries.associateBy { it.entry.id } }
    val childCountByParent = remember(entries) {
        entries.mapNotNull { it.entry.parentEntryId }
            .groupingBy { it }
            .eachCount()
    }
    val pinnedEntries = remember(entries) {
        entries.filter { it.entry.isPinned && !it.entry.isArchived }
    }
    val filteredWorkspaceEntries = remember(entries, selectedStatusFilter) {
        when (selectedStatusFilter) {
            "Todas" -> entries.filter { !it.entry.isArchived && it.entry.status != "Archivado" }
            "Archivado" -> entries.filter { it.entry.isArchived || it.entry.status == "Archivado" }
            else -> entries.filter { !it.entry.isArchived && it.entry.status.equals(selectedStatusFilter, ignoreCase = true) }
        }
    }

    val searchResults = semanticSearch.hits
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("nowbrief_home_root")
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing || isRssLoading,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    viewModel.refreshRssFeeds()
                    viewModel.syncNow()
                    delay(450)
                    isRefreshing = false
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = if (statusTop > 0.dp) 6.dp else 10.dp,
                    bottom = navBottom + 104.dp
                ),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. Calm Notion Workspace Header
                item(key = "header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = timeFormat.format(Date(nowMillis)),
                                    style = MaterialTheme.typography.titleLarge.tabular.copy(
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp
                                    ),
                                    color = heroColor
                                )
                                if (homeSearchQuery.isBlank()) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "· $greeting",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 17.sp
                                        ),
                                        color = heroColor.copy(alpha = 0.86f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(bottom = 1.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = dateFormat.format(Date(nowMillis)).replaceFirstChar { it.uppercase() },
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 12.sp
                                    ),
                                    color = headerSecondaryColor
                                )
                                Text(
                                    text = " · ",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = headerSecondaryColor.copy(alpha = 0.7f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { showCityPicker = true }
                                        .padding(vertical = 2.dp, horizontal = 3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = "Cambiar ciudad",
                                        tint = headerAccentColor,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = weather.locationName
                                            ?: selectedCity?.name
                                            ?: "Elige tu ciudad",
                                        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                        color = headerSecondaryColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        if (onBackToDesk != null) {
                            IconButton(
                                onClick = onBackToDesk,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("classic_home_back_to_desk")
                            ) {
                                Icon(
                                    Icons.Default.Home,
                                    contentDescription = "Volver al escritorio",
                                    tint = headerSecondaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = {
                                viewModel.refreshRssFeeds()
                                viewModel.syncNow()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_refresh_btn")
                        ) {
                            if (isRssLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = headerAccentColor
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Actualizar",
                                    tint = headerSecondaryColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.selectTab(MainNavTab.SETTINGS) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("top_settings_avatar")
                        ) {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Ajustes",
                                tint = headerSecondaryColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 2. Matte Hairline Universal Search Pill
                item(key = "universal_search_bar") {
                    GlassUniversalSearchBar(
                        query = homeSearchQuery,
                        onQueryChange = { homeSearchQuery = it },
                        onVoiceClick = onOpenAssistant,
                        onCameraClick = { showPhotoChoiceDialog = true }
                    )
                }

                if (homeSearchQuery.isNotBlank()) {
                    // Contextual file / contacts permission chips if still missing during search
                    if (!hasStoragePermission || !hasContactsPermission) {
                        item(key = "search_permissions") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!hasStoragePermission) {
                                    GlassPermissionPill(
                                        icon = Icons.Default.Folder,
                                        text = "Permitir buscar archivos",
                                        tint = MaterialTheme.colorScheme.primary,
                                        onClick = {
                                            storagePermissionLauncher.launch(
                                                viewModel.requiredStoragePermissions()
                                            )
                                        }
                                    )
                                }
                                if (!hasContactsPermission) {
                                    GlassPermissionPill(
                                        icon = Icons.Default.Contacts,
                                        text = "Permitir contactos",
                                        tint = MaterialTheme.colorScheme.primary,
                                        onClick = {
                                            contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Phone-wide search header + semantic AI indicator
                    item(key = "search_results_header") {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            border = BorderStroke(
                                0.75.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "En este dispositivo",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (semanticSearch.isSearching) {
                                        CircularProgressIndicator(
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = (if (semanticSearch.viaNeedle) NowBriefVitalsGreen else MaterialTheme.colorScheme.primary)
                                            .copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (semanticSearch.viaNeedle) "Semántica · IA local" else "Semántica",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (semanticSearch.viaNeedle) NowBriefVitalsGreen else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    TextButton(onClick = { homeSearchQuery = "" }) {
                                        Text("Limpiar", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (searchResults.isEmpty() && deviceFiles.isEmpty() && deviceContacts.isEmpty()) {
                        item(key = "search_empty") {
                            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "No se encontraron coincidencias para \"$homeSearchQuery\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            viewModel.saveEntry(
                                                id = 0L,
                                                title = homeSearchQuery.replaceFirstChar { it.uppercase() },
                                                body = "",
                                                onComplete = { newId -> onNavigateToDetail(newId) }
                                            )
                                        }
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Crear página con este título")
                                    }
                                }
                            }
                        }
                    }

                    if (searchResults.isNotEmpty()) {
                        item(key = "search_notes_label") {
                            GlassLabel(
                                text = "📄 Páginas y notas (${searchResults.size})",
                                accent = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        items(searchResults, key = { "note_${it.entryId}" }) { hit ->
                            val viaAi = semanticSearch.viaNeedle && hit.entryId in semanticSearch.needleRanking
                            val icon = if (viaAi) Icons.Default.AutoAwesome else Icons.Default.Description
                            val tint = if (viaAi) NowBriefVitalsGreen else MaterialTheme.colorScheme.primary
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                                contentPadding = 12.dp,
                                onClick = { onNavigateToDetail(hit.entryId) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = tint.copy(alpha = 0.12f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hit.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (hit.snippet.isNotBlank()) {
                                            Text(
                                                text = hit.snippet,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = hit.reason,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (viaAi) NowBriefVitalsGreen else MaterialTheme.colorScheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (deviceFiles.isNotEmpty()) {
                        item(key = "search_files_label") {
                            GlassLabel(
                                text = "📁 Archivos del teléfono (${deviceFiles.size})",
                                accent = NowBriefNewsBlue,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        items(deviceFiles.take(12), key = { "file_${it.id}_${it.dateModifiedMs}" }) { deviceFile ->
                            val isImage = deviceFile.mimeType.startsWith("image/")
                            val isAudio = deviceFile.mimeType.startsWith("audio/")
                            val icon = when {
                                isImage -> Icons.Default.Image
                                isAudio -> Icons.Default.AudioFile
                                else -> Icons.Default.Description
                            }
                            val tint = when {
                                isImage -> NowBriefNewsBlue
                                isAudio -> NowBriefVitalsGreen
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                                contentPadding = 12.dp,
                                onClick = { viewModel.openDeviceFile(deviceFile) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = tint.copy(alpha = 0.12f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(19.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = deviceFile.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        val sizeKb = deviceFile.sizeBytes / 1024
                                        Text(
                                            text = "${deviceFile.mimeType.substringAfter('/')} · $sizeKb KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (deviceContacts.isNotEmpty()) {
                        item(key = "search_contacts_label") {
                            GlassLabel(
                                text = "👤 Contactos (${deviceContacts.size})",
                                accent = NowBriefVitalsGreen,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }
                        items(deviceContacts.take(8), key = { "contact_${it.id}_${it.displayName}" }) { contact ->
                            LiquidGlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                cornerRadius = 14.dp,
                                contentPadding = 12.dp,
                                onClick = {
                                    contact.phoneNumber?.let { phone ->
                                        ContactsHelper.dialContact(context, phone)
                                    }
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = NowBriefVitalsGreen.copy(alpha = 0.12f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = contact.displayName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = NowBriefVitalsGreen
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = contact.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        contact.phoneNumber?.let {
                                            Text(
                                                text = it,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // 3. Compact Expandable "Brief del día" Strip
                    item(key = "compact_daily_brief") {
                        CompactBriefStripCard(
                            expanded = briefExpanded,
                            onToggleExpand = { briefExpanded = !briefExpanded },
                            weather = weather,
                            nextEvent = calendarEvents.firstOrNull(),
                            nextReminderTitle = nextReminder?.title,
                            writingStats = writingStats,
                            nextAlarmText = nextAlarmText,
                            lowBatteryText = lowBatteryText,
                            onThisDayCount = onThisDayMemories.size
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                WeatherHeroCard(
                                    weather = weather,
                                    forecast = weatherForecast,
                                    selectedCity = selectedCity,
                                    onChooseCity = { showCityPicker = true },
                                    onOpenWeatherApp = { viewModel.openSystemWeatherApp() }
                                )

                                VitalsGlassCard(
                                    steps = telemetry.todaySteps,
                                    stepGoal = telemetry.stepGoal,
                                    hasStepPermission = telemetry.hasActivityRecognitionPermission,
                                    hasStepSensor = telemetry.isStepSensorAvailable,
                                    screenTimeMinutes = telemetry.screenTimeMinutes,
                                    memoriesCount = entries.size,
                                    onRequestStepPermission = {
                                        activityPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                    }
                                )

                                TodayGlassCard(
                                    nextEvent = calendarEvents.firstOrNull(),
                                    hasCalendarPermission = telemetry.hasCalendarPermission,
                                    reminderTitle = nextReminder?.title,
                                    nextAlarmText = nextAlarmText,
                                    lowBatteryText = lowBatteryText,
                                    onRequestCalendarPermission = {
                                        calendarPermissionLauncher.launch(
                                            viewModel.calendarSyncManager.requiredCalendarPermissions()
                                        )
                                    },
                                    onOpenCalendar = { viewModel.calendarSyncManager.openCalendarApp() },
                                    onOpenReminders = { viewModel.selectTab(MainNavTab.NOTIFICACIONES) }
                                )

                                if (onThisDayMemories.isNotEmpty()) {
                                    OnThisDayGlassCard(
                                        memory = onThisDayMemories.first(),
                                        totalCount = onThisDayMemories.size,
                                        onOpenMemory = { onNavigateToDetail(it.id) }
                                    )
                                }

                                HabitGlassCard(
                                    digest = habitDigest,
                                    writingStats = writingStats,
                                    upcomingEventsCount = calendarEvents.size,
                                    context = context,
                                    onOpenRoutines = onOpenRoutines
                                )
                            }
                        }
                    }

                    // 4. Fijadas (Pinned Workspace Pages)
                    if (pinnedEntries.isNotEmpty()) {
                        item(key = "pinned_pages_section") {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "FIJADAS",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(pinnedEntries, key = { "pin_${it.entry.id}" }) { rel ->
                                        PinnedWorkspaceCard(
                                            entry = rel.entry,
                                            childCount = childCountByParent[rel.entry.id] ?: 0,
                                            onClick = { onNavigateToDetail(rel.entry.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 5. Workspace Switcher: Páginas | Tablero | Noticias
                    item(key = "workspace_switcher") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = selectedWorkspaceTab == WorkspaceTab.PAGINAS,
                                    onClick = { selectedWorkspaceTab = WorkspaceTab.PAGINAS },
                                    leadingIcon = {
                                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text("Páginas (${entries.size})", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedWorkspaceTab == WorkspaceTab.PAGINAS,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    )
                                )

                                FilterChip(
                                    selected = selectedWorkspaceTab == WorkspaceTab.TABLERO,
                                    onClick = {
                                        exitSelection()
                                        selectedWorkspaceTab = WorkspaceTab.TABLERO
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text("Tablero", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                        selectedLabelColor = MaterialTheme.colorScheme.primary,
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedWorkspaceTab == WorkspaceTab.TABLERO,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
                                        selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                    )
                                )

                                FilterChip(
                                    selected = selectedWorkspaceTab == WorkspaceTab.NOTICIAS,
                                    onClick = {
                                        exitSelection()
                                        selectedWorkspaceTab = WorkspaceTab.NOTICIAS
                                    },
                                    leadingIcon = {
                                        Icon(Icons.Default.RssFeed, contentDescription = null, modifier = Modifier.size(15.dp))
                                    },
                                    label = { Text("Noticias", fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NowBriefNewsBlue.copy(alpha = 0.14f),
                                        selectedLabelColor = NowBriefNewsBlue,
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                                        labelColor = MaterialTheme.colorScheme.onSurface
                                    ),
                                    border = FilterChipDefaults.filterChipBorder(
                                        enabled = true,
                                        selected = selectedWorkspaceTab == WorkspaceTab.NOTICIAS,
                                        borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.42f),
                                        selectedBorderColor = NowBriefNewsBlue.copy(alpha = 0.65f)
                                    )
                                )
                            }

                            Spacer(modifier = Modifier.width(6.dp))

                            if (selectedWorkspaceTab == WorkspaceTab.NOTICIAS) {
                                TextButton(
                                    onClick = onOpenNews,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Text(
                                        text = "Todas ›",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = NowBriefNewsBlue
                                    )
                                }
                            } else {
                                TextButton(
                                    onClick = onNavigateToNewEntry,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier.height(36.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = "Nueva",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    }

                    // 6. Tab Content
                    when (selectedWorkspaceTab) {
                        WorkspaceTab.PAGINAS -> {
                            item(key = "status_filter_row") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    WORKSPACE_STATUS_FILTERS.forEach { filter ->
                                        val isActive = selectedStatusFilter == filter
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.10f)
                                            } else {
                                                Color.Transparent
                                            },
                                            border = BorderStroke(
                                                width = 0.75.dp,
                                                color = if (isActive) {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                                } else {
                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                                                }
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { selectedStatusFilter = filter }
                                        ) {
                                            Text(
                                                text = filter,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                color = if (isActive) {
                                                    MaterialTheme.colorScheme.onSurface
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectionMode) {
                                item(key = "memories_selection_bar") {
                                    LiquidGlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        cornerRadius = 14.dp,
                                        contentPadding = 10.dp,
                                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "${selectedMemoryIds.size} seleccionadas",
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .padding(start = 6.dp)
                                            )
                                            TextButton(onClick = {
                                                selectedMemoryIds =
                                                    if (selectedMemoryIds.size == filteredWorkspaceEntries.size) emptySet()
                                                    else filteredWorkspaceEntries.map { it.entry.id }.toSet()
                                            }) {
                                                Text(
                                                    if (selectedMemoryIds.size == filteredWorkspaceEntries.size) "Ninguna" else "Todas",
                                                    fontSize = 12.sp
                                                )
                                            }
                                            Button(
                                                onClick = deleteSelected,
                                                enabled = selectedMemoryIds.isNotEmpty(),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.error
                                                )
                                            ) {
                                                Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Borrar", fontSize = 12.sp)
                                            }
                                            IconButton(onClick = { exitSelection() }) {
                                                Icon(Icons.Default.Close, contentDescription = "Salir de la selección")
                                            }
                                        }
                                    }
                                }
                            }

                            if (filteredWorkspaceEntries.isEmpty()) {
                                item(key = "memories_empty") {
                                    LiquidGlassCard(
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = onNavigateToNewEntry
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 14.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = if (selectedStatusFilter == "Todas") {
                                                    "Tu espacio está vacío"
                                                } else {
                                                    "Sin páginas en \"$selectedStatusFilter\""
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Toca aquí para crear una nueva página con bloques, listas y enlaces.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(filteredWorkspaceEntries, key = { "mem_${it.entry.id}" }) { entryWithRel ->
                                    val parentTitle = entryWithRel.entry.parentEntryId?.let { pid ->
                                        entriesById[pid]?.entry?.let { "${it.iconEmoji} ${it.title.ifBlank { "Sin título" }}" }
                                    }
                                    val subCount = childCountByParent[entryWithRel.entry.id] ?: 0
                                    GlassMemoryCard(
                                        entryWithRelations = entryWithRel,
                                        parentLabel = parentTitle,
                                        childCount = subCount,
                                        selected = selectionMode && entryWithRel.entry.id in selectedMemoryIds,
                                        onTogglePin = {
                                            viewModel.toggleEntryPin(entryWithRel.entry.id, !entryWithRel.entry.isPinned)
                                        },
                                        onLongClick = {
                                            selectionMode = true
                                            selectedMemoryIds = setOf(entryWithRel.entry.id)
                                        },
                                        onClick = {
                                            if (selectionMode) {
                                                selectedMemoryIds =
                                                    if (entryWithRel.entry.id in selectedMemoryIds) {
                                                        selectedMemoryIds - entryWithRel.entry.id
                                                    } else {
                                                        selectedMemoryIds + entryWithRel.entry.id
                                                    }
                                                if (selectedMemoryIds.isEmpty()) selectionMode = false
                                            } else {
                                                onNavigateToDetail(entryWithRel.entry.id)
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        WorkspaceTab.TABLERO -> {
                            item(key = "kanban_board") {
                                KanbanWorkspaceBoard(
                                    entries = entries.filter { !it.entry.isArchived && it.entry.status != "Archivado" },
                                    childCountByParent = childCountByParent,
                                    onOpenEntry = onNavigateToDetail,
                                    onMoveNextStatus = { entry ->
                                        val idx = KANBAN_LANES.indexOfFirst { it.equals(entry.status, ignoreCase = true) }
                                        val next = KANBAN_LANES[((idx.coerceAtLeast(0)) + 1) % KANBAN_LANES.size]
                                        viewModel.updateEntryStatus(entry.id, next)
                                    },
                                    onCreateNew = onNavigateToNewEntry
                                )
                            }
                        }

                        WorkspaceTab.NOTICIAS -> {
                            if (rssArticles.isEmpty()) {
                                item(key = "news_empty") {
                                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = if (isRssLoading) {
                                                "Descargando titulares de tus fuentes…"
                                            } else {
                                                "No hay artículos en caché todavía. Desliza hacia abajo para actualizar."
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            } else {
                                val homeArticles = rssArticles.take(10)
                                items(homeArticles, key = { "news_${it.id}" }) { article ->
                                    GlassDiscoverCard(
                                        article = article,
                                        onClick = { readerArticle = article },
                                        onSaveToJournal = { savedArticle ->
                                            viewModel.saveEntry(
                                                id = 0L,
                                                title = savedArticle.title,
                                                body = "${savedArticle.fullContent}\n\nFuente: ${savedArticle.link}",
                                                iconEmoji = "📰",
                                                onComplete = {
                                                    Toast.makeText(context, "Artículo guardado en tu espacio", Toast.LENGTH_SHORT).show()
                                                }
                                            )
                                        }
                                    )
                                }
                                if (rssArticles.size > homeArticles.size) {
                                    item(key = "news_see_all_footer") {
                                        LiquidGlassCard(
                                            modifier = Modifier.fillMaxWidth(),
                                            cornerRadius = 14.dp,
                                            contentPadding = 14.dp,
                                            onClick = onOpenNews
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Explorar las ${rssArticles.size} noticias",
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                    color = NowBriefNewsBlue
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = null,
                                                    tint = NowBriefNewsBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Notion-style FAB for creating a new page
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 4.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 94.dp)
                .size(56.dp)
        ) {
            IconButton(
                onClick = onNavigateToNewEntry,
                modifier = Modifier
                    .size(56.dp)
                    .testTag("quick_capture_fab")
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Nueva página",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }
        }
    }

    // Smart Camera / Lens Choice Dialog (triggered from Search Pill camera icon)
    if (showPhotoChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoChoiceDialog = false },
            title = { Text("Cámara inteligente") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            showPhotoChoiceDialog = false
                            onOpenLens()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Lens: texto, traducir, códigos", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            showPhotoChoiceDialog = false
                            takePictureLauncher.launch(null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Foto rápida en página nueva", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            showPhotoChoiceDialog = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Elegir de la galería", fontSize = 13.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPhotoChoiceDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showCityPicker) {
        CityPickerModal(
            viewModel = viewModel,
            onDismiss = { showCityPicker = false }
        )
    }

    readerArticle?.let { article ->
        RssOfflineReaderModal(
            article = article,
            onDismiss = { readerArticle = null },
            onSaveToNotes = { savedArticle ->
                viewModel.saveEntry(
                    id = 0L,
                    title = savedArticle.title,
                    body = "${savedArticle.fullContent}\n\nFuente: ${savedArticle.link}",
                    iconEmoji = "📰",
                    onComplete = { newId -> onNavigateToDetail(newId) }
                )
            },
            onFetchFullText = { art ->
                viewModel.rssFeedManager.fetchFullArticleText(art)
            }
        )
    }

    BackHandler(enabled = selectionMode) { exitSelection() }
}

@Composable
private fun CompactBriefStripCard(
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    weather: RealWeatherData,
    nextEvent: DeviceCalendarEvent?,
    nextReminderTitle: String?,
    writingStats: JournalInsights.WritingStats,
    nextAlarmText: String?,
    lowBatteryText: String?,
    onThisDayCount: Int,
    expandedContent: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onToggleExpand)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val weatherChip = weather.temperature?.let { "☀ $it°" } ?: "☀ Clima"
                val contextChip = when {
                    lowBatteryText != null -> lowBatteryText
                    nextEvent != null -> "📅 ${nextEvent.title}"
                    nextReminderTitle != null -> "⏰ $nextReminderTitle"
                    nextAlarmText != null -> nextAlarmText
                    writingStats.streakDays >= 2 -> "🔥 ${writingStats.streakDays}d racha"
                    onThisDayCount > 0 -> "🕰 $onThisDayCount recuerdo"
                    else -> "Brief del día"
                }
                Text(
                    text = "$weatherChip  ·  $contextChip",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (expanded) "Ocultar" else "Brief",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Contraer brief" else "Expandir brief",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            expandedContent()
        }
    }
}

@Composable
private fun PinnedWorkspaceCard(
    entry: JournalEntry,
    childCount: Int,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = entry.iconEmoji.ifBlank { "📄" }, fontSize = 18.sp)
                StatusDotPill(status = entry.status)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.title.ifBlank { "Página sin título" },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (childCount > 0) {
                Text(
                    text = "↳ $childCount sub-pág.",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatusDotPill(status: String) {
    val tint = when {
        status.equals("Listo", ignoreCase = true) -> NowBriefVitalsGreen
        status.equals("En curso", ignoreCase = true) -> NowBriefNewsBlue
        status.equals("Archivado", ignoreCase = true) -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> AmberNode
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = tint.copy(alpha = 0.14f)
    ) {
        Text(
            text = status,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = tint,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun KanbanWorkspaceBoard(
    entries: List<EntryWithRelations>,
    childCountByParent: Map<Long, Int>,
    onOpenEntry: (Long) -> Unit,
    onMoveNextStatus: (JournalEntry) -> Unit,
    onCreateNew: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        KANBAN_LANES.forEach { lane ->
            val laneEntries = entries.filter {
                it.entry.status.equals(lane, ignoreCase = true) ||
                    (lane == "Inbox" && it.entry.status !in KANBAN_LANES && !it.entry.isArchived)
            }
            val laneTint = when (lane) {
                "Listo" -> NowBriefVitalsGreen
                "En curso" -> NowBriefNewsBlue
                else -> AmberNode
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
                modifier = Modifier.width(268.dp)
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = laneTint,
                                modifier = Modifier.size(8.dp)
                            ) {}
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = lane,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${laneEntries.size}",
                            style = MaterialTheme.typography.labelSmall.tabular,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (laneEntries.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onCreateNew)
                        ) {
                            Text(
                                text = "+ Sin páginas en $lane",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    } else {
                        laneEntries.forEach { rel ->
                            val e = rel.entry
                            val subCount = childCountByParent[e.id] ?: 0
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.36f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenEntry(e.id) }
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(e.iconEmoji.ifBlank { "📄" }, fontSize = 15.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = e.title.ifBlank { "Sin título" },
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (e.priority == "Alta") {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                                                ) {
                                                    Text(
                                                        text = "Alta",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                        color = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            if (subCount > 0) {
                                                Text(
                                                    text = "↳$subCount",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            rel.tags.firstOrNull()?.let { tag ->
                                                Text(
                                                    text = "#${tag.name}",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable { onMoveNextStatus(e) }
                                        ) {
                                            Text(
                                                text = "Mover ›",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Crisp Notion matte universal search bar with Mic (Assistant) and Camera (Lens / Photo). */
@Composable
private fun GlassUniversalSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onVoiceClick: () -> Unit,
    onCameraClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .testTag("google_pill_search_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = "Buscar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary)
                ),
                decorationBox = { innerTextField ->
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Buscar páginas, archivos, contactos…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("search_files_input")
            )

            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("clear_search_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Limpiar búsqueda",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            IconButton(
                onClick = onVoiceClick,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("google_voice_search_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Asistente de voz",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            IconButton(
                onClick = onCameraClick,
                modifier = Modifier
                    .size(44.dp)
                    .testTag("google_lens_btn")
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = "Lens / Cámara",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun GlassPermissionPill(
    icon: ImageVector,
    text: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(0.75.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = tint
            )
        }
    }
}

/** Rich RSS Discover card styled as a crisp matte editorial card. */
@Composable
private fun GlassDiscoverCard(
    article: RssArticle,
    onSaveToJournal: (RssArticle) -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("discover_card_${article.id}")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!article.imageUrl.isNullOrBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 22.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = NowBriefNewsBlue.copy(alpha = 0.14f),
                            modifier = Modifier.size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = article.sourceTitle.take(1).uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = NowBriefNewsBlue
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = article.sourceTitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (article.pubDate.isNotBlank()) {
                            Text(
                                text = " • ${article.pubDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onSaveToJournal(article) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BookmarkBorder,
                                contentDescription = "Guardar en notas",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val shareIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TITLE, article.title)
                                    putExtra(Intent.EXTRA_TEXT, "${article.title}\n${article.link}")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Compartir artículo"))
                            },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Compartir",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Notion Page row card with emoji, hierarchy indicator, status badge, pin toggle & snippet. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassMemoryCard(
    entryWithRelations: EntryWithRelations,
    parentLabel: String?,
    childCount: Int,
    selected: Boolean,
    onTogglePin: () -> Unit,
    onLongClick: () -> Unit,
    onClick: () -> Unit
) {
    val entry = entryWithRelations.entry
    val hasAudio = entryWithRelations.audioRecords.isNotEmpty()
    val photoUri = entry.imageUri ?: entryWithRelations.mediaItems.firstOrNull()?.uri
    val dateFormatted = remember(entry.journalDate) {
        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(entry.journalDate))
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
        },
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.75.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.42f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("google_memory_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (selected) {
                Checkbox(
                    checked = true,
                    onCheckedChange = { onClick() },
                    modifier = Modifier.padding(end = 6.dp)
                )
            } else {
                Text(
                    text = entry.iconEmoji.ifBlank { "📄" },
                    fontSize = 20.sp,
                    modifier = Modifier.padding(top = 1.dp, end = 10.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                if (parentLabel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SubdirectoryArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = parentLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.title.ifBlank { "Página sin título" },
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = if (entry.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (entry.isPinned) "Desfijar" else "Fijar",
                            tint = if (entry.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                val cleanSnippet = remember(entry.body) {
                    entry.body
                        .replace(Regex("#+\\s*"), "")
                        .replace(Regex("\\[(.*?)\\]\\(.*?\\)"), "$1")
                        .replace(Regex("-\\s+\\[[ xX]\\]\\s+"), "☑ ")
                        .replace(Regex("[*_~`]"), "")
                        .replace("\n", " ")
                        .trim()
                }
                if (cleanSnippet.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = cleanSnippet,
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    StatusDotPill(status = entry.status)

                    if (entry.priority == "Alta") {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "Alta",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    entryWithRelations.tags.firstOrNull()?.let { tag ->
                        Text(
                            text = "#${tag.name}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium, fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    if (childCount > 0) {
                        Text(
                            text = "↳ $childCount sub",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (hasAudio) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "Audio",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(13.dp)
                        )
                    }

                    Text(
                        text = dateFormatted,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (photoUri != null) {
                Spacer(modifier = Modifier.width(10.dp))
                AsyncImage(
                    model = photoUri,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }
    }
}

@Composable
private fun WeatherHeroCard(
    weather: RealWeatherData,
    forecast: ForecastData?,
    selectedCity: WeatherCity?,
    onChooseCity: () -> Unit,
    onOpenWeatherApp: () -> Unit = {}
) {
    val hasWeather = weather.temperature != null
    val icon: ImageVector = when (weather.weatherCode) {
        0 -> Icons.Default.WbSunny
        1, 2 -> Icons.Default.WbCloudy
        3 -> Icons.Default.Cloud
        else -> Icons.Default.WbCloudy
    }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        contentPadding = 14.dp
    ) {
        GlassLabel(text = "🌤 Clima", accent = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(6.dp))
        if (hasWeather) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "${weather.temperature}°",
                    style = MaterialTheme.typography.displayMedium.tabular.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 38.sp,
                        lineHeight = 42.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = weather.conditionText ?: "",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val freshness = weather.lastUpdated?.let {
                        val mins = ((System.currentTimeMillis() - it) / 60_000L).toInt()
                        when {
                            mins <= 1 -> "ahora"
                            mins < 60 -> "hace $mins min"
                            else -> "hace ${mins / 60} h"
                        }
                    }
                    Text(
                        text = listOfNotNull(weather.locationName, freshness).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (selectedCity != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Cloud,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedCity.name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Actualizando el clima…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Elige tu ciudad para ver el clima",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Funciona sin permisos de ubicación",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onChooseCity) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Elegir")
                }
            }
        }

        if (hasWeather) {
            Spacer(modifier = Modifier.height(8.dp))
            if (forecast != null && forecast.buckets.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    forecast.buckets.forEach { bucket ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = bucket.period,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${bucket.temperature}°",
                                style = MaterialTheme.typography.titleMedium.tabular.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (bucket.rainProbable) "🌧 ${bucket.condition}" else bucket.condition,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            if (forecast != null && forecast.daily.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    forecast.daily.drop(1).forEach { day ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val dayName = SimpleDateFormat("EEE", Locale.getDefault())
                                .format(Date(day.dateEpochMs)).replaceFirstChar { it.uppercase() }
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${day.maxTemp}° ${day.minTemp}°",
                                style = MaterialTheme.typography.bodySmall.tabular.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            TextButton(
                onClick = onOpenWeatherApp,
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.WbCloudy, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Abrir app del clima", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun VitalsGlassCard(
    steps: Int,
    stepGoal: Int,
    hasStepPermission: Boolean,
    hasStepSensor: Boolean,
    screenTimeMinutes: Int?,
    memoriesCount: Int,
    onRequestStepPermission: () -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        GlassLabel(text = "💚 Vitales", accent = NowBriefVitalsGreen)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            RingStat(
                progress = if (stepGoal > 0) steps.toFloat() / stepGoal else 0f,
                valueText = if (hasStepPermission && hasStepSensor) "$steps" else "—",
                label = "pasos",
                color = NowBriefVitalsGreen
            )
            VerticalDividerSpacer()
            val screenText = screenTimeMinutes?.let {
                val h = it / 60
                val m = it % 60
                if (h > 0) "${h}h ${m}m" else "${m}m"
            } ?: "—"
            RingStat(
                progress = screenTimeMinutes?.let { (it % 60) / 60f } ?: 0f,
                valueText = screenText,
                label = "pantalla",
                color = NowBriefNewsBlue
            )
            VerticalDividerSpacer()
            RingStat(
                progress = (memoriesCount % 10) / 10f,
                valueText = "$memoriesCount",
                label = "páginas",
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (!hasStepPermission && hasStepSensor) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onRequestStepPermission) {
                Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Activar contador de pasos")
            }
        }
    }
}

@Composable
private fun RingStat(
    progress: Float,
    valueText: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            GlassRing(
                progress = progress,
                ringColor = color,
                modifier = Modifier.size(70.dp)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall.tabular.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 1.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VerticalDividerSpacer() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(58.dp)
            .padding(vertical = 8.dp)
    )
}

@Composable
private fun TodayGlassCard(
    nextEvent: DeviceCalendarEvent?,
    hasCalendarPermission: Boolean,
    reminderTitle: String?,
    nextAlarmText: String?,
    lowBatteryText: String?,
    onRequestCalendarPermission: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenReminders: () -> Unit = {}
) {
    val eventTimeFormat = remember { SimpleDateFormat("H:mm", Locale.getDefault()) }

    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = if (hasCalendarPermission) onOpenCalendar else null
    ) {
        GlassLabel(text = "📅 Hoy", accent = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(8.dp))

        if (!hasCalendarPermission) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Conecta tu calendario",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Verás tus próximos eventos aquí",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onRequestCalendarPermission) { Text("Permitir") }
            }
        } else if (nextEvent != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = eventTimeFormat.format(Date(nextEvent.startMillis)),
                    style = MaterialTheme.typography.titleMedium.tabular.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = nextEvent.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    nextEvent.location?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Text(
                text = "Sin eventos próximos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        reminderTitle?.let {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenReminders)
                    .padding(vertical = 2.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = "Recordatorio",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (nextAlarmText != null || lowBatteryText != null) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                nextAlarmText?.let { alarm ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(alarm, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
                lowBatteryText?.let { batt ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.BatteryAlert, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(13.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(batt, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnThisDayGlassCard(
    memory: JournalEntry,
    totalCount: Int,
    onOpenMemory: (JournalEntry) -> Unit
) {
    val dateLabel = remember(memory.journalDate) {
        SimpleDateFormat("d 'de' MMMM yyyy", Locale.getDefault()).format(Date(memory.journalDate))
    }
    val yearsAgo = remember(memory.journalDate) {
        val nowCal = Calendar.getInstance()
        val memCal = Calendar.getInstance().apply { timeInMillis = memory.journalDate }
        (nowCal.get(Calendar.YEAR) - memCal.get(Calendar.YEAR)).coerceAtLeast(0)
    }
    val badgeText = when {
        yearsAgo >= 2 -> "Hace $yearsAgo años"
        yearsAgo == 1 -> "Hace 1 año"
        else -> dateLabel
    }

    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("on_this_day_card"),
        onClick = { onOpenMemory(memory) }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassLabel(text = "🕰 Un día como hoy", accent = AmberNode)
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = AmberNode.copy(alpha = 0.14f)
            ) {
                Text(
                    text = if (totalCount > 1) "$badgeText · +${totalCount - 1}" else badgeText,
                    style = MaterialTheme.typography.labelSmall.tabular.copy(fontWeight = FontWeight.SemiBold),
                    color = AmberNode,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = memory.title.ifBlank { "Memoria del $dateLabel" },
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val preview = remember(memory.body) {
            memory.body.replace(Regex("[#*_~`]"), "").replace("\n", " ").trim()
        }
        if (preview.isNotBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = preview,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HabitGlassCard(
    digest: HabitMiners.HabitDigest?,
    writingStats: JournalInsights.WritingStats,
    upcomingEventsCount: Int,
    context: Context,
    onOpenRoutines: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val todayKey = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }
    var briefText by remember { mutableStateOf<String?>(null) }
    var briefFromNeedle by remember { mutableStateOf(false) }
    var generatingBrief by remember { mutableStateOf(false) }

    LaunchedEffect(todayKey) {
        val stored = HabitEngine.storedBrief(context)
        if (stored != null && stored.first == todayKey) {
            briefText = stored.second
            briefFromNeedle = stored.third
        }
    }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            GlassLabel(text = "🧠 Brief y rutinas", accent = NowBriefNewsBlue)
            if (writingStats.streakDays >= 2 || writingStats.notesLast7Days > 0) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NowBriefVitalsGreen.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (writingStats.streakDays >= 2) {
                            "${writingStats.streakDays}d racha"
                        } else {
                            "${writingStats.notesLast7Days} notas/7d"
                        },
                        style = MaterialTheme.typography.labelSmall.tabular.copy(fontWeight = FontWeight.SemiBold),
                        color = NowBriefVitalsGreen,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (briefText != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_daily_brief_box")
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = briefText ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (briefFromNeedle) "Brief local · Needle 3" else "Brief local del día",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        val lines = buildList {
            digest?.sleep?.let { s ->
                s.lastNight?.let { n ->
                    add("Anoche dormiste " + HabitMiners.formatDuration((n.endMillis - n.startMillis) / 60_000L))
                }
                if (s.typicalBedMinuteOfDay != null && s.typicalWakeMinuteOfDay != null) {
                    add(
                        "Te acuestas ~" + HabitMiners.formatMinuteOfDay(s.typicalBedMinuteOfDay) +
                            " y despiertas ~" + HabitMiners.formatMinuteOfDay(s.typicalWakeMinuteOfDay)
                    )
                }
                s.sleepDebtMinutes?.takeIf { it > 15 }?.let {
                    add("Deuda de sueño: " + HabitMiners.formatDuration(it.toLong()))
                }
                s.bedtimeDriftMinutesPerNight?.let {
                    val dir = if (it > 0) "más tarde" else "más pronto"
                    add("Tu hora de dormir se mueve ~${abs(it).roundToInt()} min $dir")
                }
            }
            digest?.apps?.let { a ->
                a.predictedNow.firstOrNull()?.let { p ->
                    val conf = a.predictedNowConfidence
                    val label = HabitMiners.appLabel(context, p.pkg)
                    if (conf != null && conf >= 0.55f) {
                        add("A esta hora sueles abrir $label (${(conf * 100).roundToInt()}%)")
                    } else {
                        add("A esta hora sueles abrir $label")
                    }
                }
            }
            digest?.battery?.let { b ->
                b.projectedBedtimeLevel?.let {
                    add("Llegarás a dormir con ~$it% de batería")
                }
            }
        }
        if (briefText == null) {
            if (lines.isEmpty()) {
                Text(
                    text = if (digest == null) "Aprendiendo de tu uso, sueño y lugares…" else "Aprendiendo — necesito un par de días más de datos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                lines.take(4).forEach { line ->
                    Text(
                        text = line,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
            }
        }
        if (writingStats.dominantMood != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = writingStats.summaryLine,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onOpenRoutines) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Ver rutinas")
            }
            if (digest != null) {
                TextButton(
                    enabled = !generatingBrief,
                    onClick = {
                        generatingBrief = true
                        scope.launch {
                            val narrative = try {
                                HabitMiners.generateBriefNarrative(
                                    context = context,
                                    digest = digest,
                                    writingSummary = writingStats.summaryLine,
                                    upcomingEventsCount = upcomingEventsCount
                                )
                            } catch (_: Exception) {
                                null
                            }
                            val text = narrative ?: HabitMiners.templateBrief(
                                digest = digest,
                                writingSummary = writingStats.summaryLine,
                                upcomingEventsCount = upcomingEventsCount
                            )
                            HabitEngine.saveBrief(context, text, fromNeedle = narrative != null)
                            briefFromNeedle = narrative != null
                            briefText = text
                            generatingBrief = false
                        }
                    },
                    modifier = Modifier.testTag("home_generate_brief_btn")
                ) {
                    if (generatingBrief) {
                        CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text(if (briefText == null) "Resumir día" else "Actualizar brief")
                }
            }
        }
    }
}
