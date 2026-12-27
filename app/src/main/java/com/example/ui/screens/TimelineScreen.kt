package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DeskShortcuts
import com.example.rss.RssArticle
import com.example.ui.components.CityPickerModal
import com.example.ui.components.GoogleBlue
import com.example.ui.components.GoogleGreen
import com.example.ui.components.GoogleDiscoverCard
import com.example.ui.components.GoogleMemoryCard
import com.example.ui.components.GoogleSearchHubHeader
import com.example.ui.components.RssOfflineReaderModal
import com.example.ui.components.StorypadNewNoteFab
import com.example.ui.components.StorypadNoteType
import com.example.ui.components.VoiceTranscriptionModal
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.NowBriefNewsBlue
import com.example.ui.theme.NowBriefVitalsGreen
import com.example.viewmodel.JournalViewModel
import com.example.viewmodel.MainNavTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelineScreen(
    viewModel: JournalViewModel,
    onNavigateToNewEntry: () -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    onOpenLens: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dockInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 120.dp

    val entries by viewModel.entries.collectAsState()
    val telemetry by viewModel.telemetry.collectAsState()
    val nextReminder by viewModel.nextActiveReminder.collectAsState()
    val realWeather by viewModel.realWeather.collectAsState()
    val glanceSnapshot by viewModel.glanceSnapshot.collectAsState()
    val calendarEvents by viewModel.upcomingCalendarEvents.collectAsState()

    var isRefreshing by remember { mutableStateOf(false) }

    var showQuickDictateModal by remember { mutableStateOf(false) }
    var showPhotoChoiceDialog by remember { mutableStateOf(false) }
    var showCityPicker by remember { mutableStateOf(false) }

    // Multi-select memories: long-press a card to start, tap to toggle,
    // then delete them all at once.
    var selectionMode by remember { mutableStateOf(false) }
    var selectedMemoryIds by remember { mutableStateOf(setOf<Long>()) }

    // One state for the feed so the capture button can step aside while the
    // user reads instead of covering a headline mid-list.
    val feedListState = rememberLazyListState()
    val showCaptureButton by remember {
        derivedStateOf {
            feedListState.firstVisibleItemIndex == 0 &&
                feedListState.firstVisibleItemScrollOffset < 180
        }
    }

    fun exitSelection() {
        selectionMode = false
        selectedMemoryIds = emptySet()
    }

    val deleteSelected: () -> Unit = {
        val ids = selectedMemoryIds.toList()
        if (ids.isNotEmpty()) {
            ids.forEach { viewModel.deleteEntry(it) }
            Toast.makeText(context, "${ids.size} memorias eliminadas", Toast.LENGTH_SHORT).show()
            exitSelection()
        }
    }

    // Calendar: ask for BOTH calendar permissions in one dialog (the old
    // single READ request left WRITE denied, and the hasCalendarPermission
    // check then failed forever -> the calendar looked broken).
    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.any { it }) {
            viewModel.refreshCalendarEvents()
        }
        viewModel.refreshTelemetry()
    }

    // Gallery Picker
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val persistentUri = viewModel.repository.persistImageToLocalStorage(uri)
            viewModel.saveEntry(
                id = 0L,
                title = "Foto de Galería",
                body = "Recuerdo visual guardado en el dispositivo.",
                attachedImageUri = Uri.parse(persistentUri),
                onComplete = { newId -> onNavigateToDetail(newId) }
            )
        }
    }

    // Camera Capture Launcher (Takes real photos)
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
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
                    attachedImageUri = localUri,
                    onComplete = { newId -> onNavigateToDetail(newId) }
                )
                Toast.makeText(context, "Foto guardada en tus recuerdos", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Error al guardar foto: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("timeline_screen_root")
    ) {
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                scope.launch {
                    isRefreshing = true
                    // Full background-style pass: news, weather, calendar
                    // (future-only), due-task notifications and the widget.
                    viewModel.refreshRssFeeds()
                    viewModel.syncNow()
                    delay(500)
                    isRefreshing = false
                }
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                state = feedListState,
                // The sky still reaches the physical top edge, but no row can
                // hide under the status bar or get clipped by it.
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
                contentPadding = PaddingValues(bottom = dockInset + 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GoogleSearchHubHeader(
                        onSearchClick = { viewModel.selectTab(MainNavTab.BUSCAR) },
                        nextReminder = nextReminder,
                        weather = if (glanceSnapshot.hasRealWeather) realWeather else com.example.telemetry.RealWeatherData(),
                        solarLabel = glanceSnapshot.solarLabel,
                        calendarEvent = calendarEvents.firstOrNull(),
                        onVoiceClick = onOpenAssistant,
                        onCameraClick = onOpenLens,
                        onWeatherClick = { viewModel.openSystemWeatherApp() },
                        onChooseCityClick = { showCityPicker = true },
                        onReminderClick = { viewModel.selectTab(MainNavTab.NOTIFICACIONES) },
                        onCalendarClick = {
                            if (telemetry.hasCalendarPermission) {
                                viewModel.calendarSyncManager.openCalendarApp()
                            } else {
                                calendarPermissionLauncher.launch(
                                    viewModel.calendarSyncManager.requiredCalendarPermissions()
                                )
                            }
                        },
                        onSettingsClick = { viewModel.selectTab(MainNavTab.SETTINGS) }
                    )
                }

                if (selectionMode) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = GoogleBlue.copy(alpha = 0.10f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedMemoryIds.size} seleccionadas",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = GoogleBlue,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    // Long-press-free select-all / none
                                    selectedMemoryIds =
                                        if (selectedMemoryIds.size == entries.size) emptySet()
                                        else entries.map { it.entry.id }.toSet()
                                }) {
                                    Text(
                                        if (selectedMemoryIds.size == entries.size) "Ninguna" else "Todas",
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
                if (entries.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "Aún no tienes notas escritas",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Tus reflexiones, notas de voz y fotos aparecerán organizadas aquí.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(entries, key = { it.entry.id }) { entryWithRel ->
                        GoogleMemoryCard(
                            entryWithRelations = entryWithRel,
                            selected = selectionMode && entryWithRel.entry.id in selectedMemoryIds,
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
                            },
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }
            }
        }

        // Capture stays at thumb height and fades out once the user scrolls
        // into the feed, so it never sits on top of a headline.
        AnimatedVisibility(
            visible = showCaptureButton && !selectionMode,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 20.dp, bottom = 92.dp)
        ) {
            StorypadNewNoteFab(
                onTriggerType = { type ->
                    when (type) {
                        StorypadNoteType.TEXT -> onNavigateToNewEntry()
                        StorypadNoteType.AUDIO -> showQuickDictateModal = true
                        StorypadNoteType.IMAGE -> showPhotoChoiceDialog = true
                    }
                }
            )
        }
    }

    if (showPhotoChoiceDialog) {
        AlertDialog(
            onDismissRequest = { showPhotoChoiceDialog = false },
            title = { Text("Nota con foto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            showPhotoChoiceDialog = false
                            takePictureLauncher.launch(null)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Tomar foto", fontSize = 13.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            showPhotoChoiceDialog = false
                            photoPickerLauncher.launch(
                                androidx.activity.result.PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                )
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

    // Voice Dictation & Audio Note Modal
    if (showQuickDictateModal) {
        VoiceTranscriptionModal(
            title = "Dictado de Voz Rápido",
            viewModel = viewModel,
            onDismiss = { showQuickDictateModal = false },
            onSaveTranscript = { text ->
                if (text.isNotBlank()) {
                    viewModel.saveEntry(
                        id = 0L,
                        title = "Nota de Voz",
                        body = text,
                        onComplete = { newId -> onNavigateToDetail(newId) }
                    )
                }
                showQuickDictateModal = false
            }
        )
    }

    // City picker for the weather card
    if (showCityPicker) {
        CityPickerModal(
            viewModel = viewModel,
            onDismiss = { showCityPicker = false }
        )
    }

    BackHandler(enabled = selectionMode) { exitSelection() }
}
