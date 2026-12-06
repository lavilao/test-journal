package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.model.AudioRecordItem
import com.example.data.model.EntityItem
import com.example.data.model.EntityType
import com.example.data.DeskCardCatalog
import com.example.data.DeskLayout
import com.example.data.DeskLayoutPreferences
import com.example.data.DeskTaskBoard
import com.example.data.DeskTaskCompletion
import com.example.data.DeskTaskItem
import com.example.data.DeskShortcuts
import com.example.data.model.EntryWithRelations
import com.example.data.model.JournalEntry
import com.example.media.PlaybackState
import com.example.media.RecordingState
import com.example.semantic.BriefEntry
import com.example.semantic.DeskBrief
import com.example.semantic.DeskBriefEngine
import com.example.semantic.DeskConnectionEngine
import com.example.tts.NoteNarrator
import com.example.ui.components.GlassLabel
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.AmberNode
import com.example.ui.theme.NowBriefNewsBlue
import com.example.ui.theme.NowBriefVitalsGreen
import com.example.ui.theme.SoftSage
import com.example.ui.theme.TerracottaAccent
import com.example.viewmodel.JournalViewModel
import com.example.viewmodel.MainNavTab
import com.example.widget.WidgetConfig
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Home desk, in the Artefact bento language: your whole second brain as cards
 * on a desk — a thought to start from, the latest note, open tasks you can
 * tick right here, voice memories, people you write about, and what happened
 * on this day.
 *
 * Capture is the interface, as in Artefact: one + and one mic float at the
 * bottom. Both open a quick-capture panel right here, so a thought is saved
 * without leaving the desk; the mic starts dictating into that panel and the
 * assistant moved to a long press (and to the panel) instead of being a
 * destination of its own.
 */
private enum class DeskShelf(val label: String) {
    TODO("Todo"),
    NOTAS("Notas"),
    TAREAS("Tareas"),
    VOZ("Voz"),
    PERSONAS("Personas")
}

@Composable
fun HomeDeskScreen(
    viewModel: JournalViewModel,
    onNavigateToNewEntry: () -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    onOpenLens: () -> Unit = {},
    onOpenAssistant: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenNews: () -> Unit = {},
    onOpenRoutines: () -> Unit = {},
    onOpenClassicHome: () -> Unit = {}
) {
    // Bounded window + aggregates from the ViewModel: the home no longer
    // walks the whole journal with all of its relations.
    val entries by viewModel.deskEntries.collectAsState()
    val entities by viewModel.deskEntities.collectAsState()
    val memories by viewModel.onThisDayMemories.collectAsState()
    val weather by viewModel.realWeather.collectAsState()
    val stats by viewModel.deskStats.collectAsState()

    val active = remember(entries) { entries.filter { !it.entry.isArchived } }
    val recent = remember(active) { active.sortedByDescending { it.entry.updatedAt } }
    val latest = recent.firstOrNull()
    val reminders by viewModel.activeReminders.collectAsState()
    // Tasks come from both places: the checkboxes written in a note AND the
    // reminders that Needle/assistant detection created from note text. The
    // card used to scan only `- [ ]`, so real reminders never showed up.
    val tasks = remember(active, reminders) {
        DeskTaskBoard.merge(
            reminders = reminders.map { reminder ->
                DeskTaskBoard.ReminderSource(
                    id = reminder.id,
                    title = reminder.title,
                    category = reminder.category,
                    dueMillis = reminder.dueTimestamp
                )
            },
            checklists = DeskTaskBoard.checklistTasks(
                active.map { item ->
                    DeskTaskBoard.NoteSource(
                        entryId = item.entry.id,
                        title = item.entry.title,
                        body = item.entry.body
                    )
                }
            )
        )
    }
    val voiceNotes = remember(recent) {
        recent.filter { it.audioRecords.isNotEmpty() }.take(4)
    }
    val people = remember(entities) { entities.sortedByDescending { it.mentionCount }.take(6) }
    val memory = memories.firstOrNull()

    // Feature 5: the brief is computed from what is stored today — yesterday's
    // notes, what is still open and the note left unfinished — not a prompt.
    val brief = remember(active, tasks.size) {
        DeskBriefEngine.build(
            entries = active.map { item ->
                BriefEntry(
                    entryId = item.entry.id,
                    title = item.entry.title,
                    body = item.entry.body,
                    journalDate = item.entry.journalDate,
                    updatedAt = item.entry.updatedAt,
                    wordCount = item.entry.wordCount,
                    status = item.entry.status
                )
            },
            openTasks = tasks.size
        )
    }
    // Feature 13: notes shared from other apps carry the "compartido" tag, so
    // the desk shows the same content the share sheet created.
    val shared = remember(active) {
        active.filter { item ->
            item.tags.any { tag -> tag.name.equals("compartido", ignoreCase = true) }
        }
            .sortedByDescending { it.entry.updatedAt }
            .take(3)
    }
    val deskLayout by DeskLayoutPreferences.layout.collectAsState()
    var customizeOpen by rememberSaveable { mutableStateOf(false) }

    var shelfLabel by rememberSaveable { mutableStateOf(DeskShelf.TODO.label) }
    val shelf = DeskShelf.values().firstOrNull { it.label == shelfLabel } ?: DeskShelf.TODO

    val context = LocalContext.current
    val isDictating by viewModel.isDictating.collectAsState()
    val partialTranscript by viewModel.partialTranscript.collectAsState()

    // Feature 9: read the latest note out loud from the desk, hands-free.
    LaunchedEffect(context) { DeskLayoutPreferences.ensureLoaded(context) }
    val narrator = remember { NoteNarrator(context) }
    val narrationState by narrator.state.collectAsState()
    val narrationError by narrator.error.collectAsState()
    DisposableEffect(narrator) {
        onDispose { narrator.close() }
    }
    LaunchedEffect(narrationError) {
        narrationError?.let { message ->
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            narrator.clearError()
        }
    }

    // Quick capture: write or dictate without leaving the desk, and save only
    // when you decide to. The draft lives in the ViewModel, so opening a
    // related note and coming back keeps the capture in progress. ownDictation
    // marks the sessions this screen started, so leaving the desk never kills
    // the assistant's own dictation.
    val captureOpen by viewModel.quickCaptureOpen.collectAsState()
    val captureText by viewModel.quickCaptureText.collectAsState()
    val connections by viewModel.deskConnections.collectAsState()
    var ownDictation by remember { mutableStateOf(false) }
    var voiceCaptureOpen by rememberSaveable { mutableStateOf(false) }
    var voiceEntryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var voiceStartPending by remember { mutableStateOf(false) }
    var dictationPermissionPending by remember { mutableStateOf(false) }
    val playbackState by viewModel.playbackState.collectAsState()
    val playingPath by viewModel.currentPlayingPath.collectAsState()
    val recordingState by viewModel.recordingState.collectAsState()
    val liveVoiceTranscript by viewModel.liveRecordingTranscript.collectAsState()
    val voicePartialTranscript by viewModel.partialTranscript.collectAsState()

    fun startCaptureDictation() {
        ownDictation = true
        viewModel.startDictation(
            onResult = { recognized ->
                val clean = recognized.trim()
                if (clean.isNotEmpty()) {
                    viewModel.setQuickCaptureText(
                        if (captureText.isBlank()) clean else captureText.trimEnd() + "\n" + clean
                    )
                }
            },
            onError = { ownDictation = false }
        )
    }

    fun beginVoiceNote() {
        viewModel.saveEntry(
            title = "Nota de voz",
            body = "",
            iconEmoji = "🎙️",
            status = "Inbox",
            onComplete = { entryId ->
                voiceEntryId = entryId
                runCatching { viewModel.startVoiceRecordingWithDictation() }
                    .onSuccess { voiceStartPending = false }
                    .onFailure {
                        voiceEntryId = null
                        voiceStartPending = false
                        voiceCaptureOpen = false
                        Toast.makeText(context, "No se pudo iniciar la grabación", Toast.LENGTH_SHORT).show()
                    }
            }
        )
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && voiceCaptureOpen && voiceStartPending) {
            beginVoiceNote()
        } else if (granted && dictationPermissionPending) {
            dictationPermissionPending = false
            startCaptureDictation()
        } else {
            voiceStartPending = false
            dictationPermissionPending = false
            voiceCaptureOpen = false
            if (!granted) Toast.makeText(context, "Se necesita permiso de micrófono", Toast.LENGTH_SHORT).show()
        }
    }

    fun stopOwnDictation() {
        if (ownDictation && isDictating) viewModel.stopDictation()
        ownDictation = false
    }

    fun toggleCaptureDictation() {
        if (ownDictation && isDictating) {
            stopOwnDictation()
        } else if (
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            startCaptureDictation()
        } else {
            dictationPermissionPending = true
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openCapture(dictate: Boolean) {
        voiceCaptureOpen = false
        viewModel.setQuickCaptureOpen(true)
        if (dictate) toggleCaptureDictation()
    }

    fun openVoiceCapture() {
        voiceCaptureOpen = true
        voiceStartPending = true
        viewModel.closeQuickCapture()
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            beginVoiceNote()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun finishVoiceCapture() {
        val entryId = voiceEntryId ?: return
        voiceEntryId = null
        viewModel.stopVoiceRecording(entryId, title = "Nota de voz")
        voiceCaptureOpen = false
    }

    DisposableEffect(Unit) {
        onDispose {
            stopOwnDictation()
            if (voiceCaptureOpen) {
                voiceEntryId?.let { viewModel.stopVoiceRecording(it, title = "Nota de voz") }
                voiceEntryId = null
                voiceCaptureOpen = false
            }
        }
    }

    fun toggleDeskTask(task: DeskTaskItem) {
        when (val completion = DeskTaskBoard.completionFor(task)) {
            is DeskTaskCompletion.Reminder -> viewModel.toggleReminder(completion.reminderId, true)
            is DeskTaskCompletion.Checklist ->
                viewModel.toggleChecklistLine(completion.entryId, completion.lineIndex)
        }
    }

    fun openDeskTask(task: DeskTaskItem) {
        if (task.entryId > 0L) onNavigateToDetail(task.entryId)
    }

    // Feature 6: one tap turns a dated checklist line into a system reminder.
    fun remindTask(task: DeskTaskItem) {
        val due = task.dueMillis ?: return
        viewModel.addReminder(
            title = task.text.take(120),
            category = "Tarea",
            dueTimestamp = due
        )
    }

    // Feature 7: the user's own card order drives both columns.
    @Composable
    fun TodoSlot(id: String) {
        when (id) {
            "brief" -> DeskBriefCard(
                brief = brief,
                onOpenEntry = onNavigateToDetail,
                onWrite = onNavigateToNewEntry
            )
            "recent" -> DeskRecentCard(
                item = latest,
                narrating = narrationState != NoteNarrator.State.IDLE,
                onNarrate = {
                    narrator.toggle(
                        listOfNotNull(latest?.entry?.title, latest?.entry?.body)
                            .joinToString(". ")
                    )
                },
                onClick = { latest?.let { onNavigateToDetail(it.entry.id) } }
            )
            "tasks" -> DeskTasksCard(
                tasks = tasks,
                onToggle = { task -> toggleDeskTask(task) },
                onOpen = { task -> openDeskTask(task) },
                onRemind = { task -> remindTask(task) },
                maxVisible = 4
            )
            "voice" -> voiceNotes.firstOrNull()?.let { note ->
                val path = note.audioRecords.first().filePath
                DeskVoiceCard(
                    note = note,
                    playing = playingPath == path && playbackState == PlaybackState.PLAYING,
                    onPlayToggle = {
                        if (playingPath == path && playbackState == PlaybackState.PLAYING) {
                            viewModel.stopAudio()
                        } else {
                            viewModel.playAudio(path)
                        }
                    },
                    onClick = { onNavigateToDetail(note.entry.id) }
                )
            }
            "people" -> if (people.isNotEmpty()) {
                DeskPeopleCard(
                    people = people.take(3),
                    onClick = { entity ->
                        viewModel.selectEntity(entity.id)
                        viewModel.selectTab(MainNavTab.ENTITIES)
                    }
                )
            }
            "onThisDay" -> memory?.let { old ->
                DeskOnThisDayCard(entry = old, onClick = { onNavigateToDetail(old.id) })
            }
            "glance" -> DeskGlanceCard(
                modules = WidgetConfig.enabledModules(context).mapNotNull { moduleId ->
                    WidgetConfig.MODULES.firstOrNull { it.id == moduleId }?.label
                },
                noteTitle = latest?.entry?.title?.takeIf { it.isNotBlank() },
                onClick = onOpenSettings
            )
            "shared" -> if (shared.isNotEmpty()) {
                DeskSharedCard(entries = shared, onClick = onNavigateToDetail)
            }
            "shortcuts" -> DeskShortcutsCard(
                onOpenNews = onOpenNews,
                onOpenNotes = onOpenClassicHome,
                onOpenRoutines = onOpenRoutines,
                onOpenAssistant = onOpenAssistant,
                onOpenSearch = { viewModel.selectTab(MainNavTab.BUSCAR) },
                onOpenSettings = onOpenSettings
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(top = 10.dp)
        ) {
            DeskHeader(
                weatherLine = weather.temperature?.let { temp ->
                    listOfNotNull(weather.conditionText, "$temp°", weather.locationName)
                        .joinToString(" · ")
                },
                onSearch = { viewModel.selectTab(MainNavTab.BUSCAR) },
                onSettings = onOpenSettings,
                onCustomize = { customizeOpen = true }
            )

            Spacer(modifier = Modifier.height(18.dp))

            DeskShelfChips(
                selected = shelf,
                onSelect = { shelfLabel = it.label }
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (shelf) {
                DeskShelf.TODO -> {
                    Text(
                        text = "Mantén pulsado el título para ordenar u ocultar tarjetas.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    val visibleCards = deskLayout.visibleIds()
                    if (visibleCards.isEmpty()) {
                        DeskEmptyCard(
                            title = "Escritorio vacío",
                            body = "Mantén pulsado el título y activa al menos una tarjeta.",
                            onClick = { customizeOpen = true }
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            visibleCards.forEach { id -> TodoSlot(id) }
                        }
                    }
                }

                DeskShelf.NOTAS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DeskRecentCard(
                            item = latest,
                            narrating = narrationState != NoteNarrator.State.IDLE,
                            onNarrate = {
                                narrator.toggle(
                                    listOfNotNull(latest?.entry?.title, latest?.entry?.body)
                                        .joinToString(". ")
                                )
                            },
                            onClick = { latest?.let { onNavigateToDetail(it.entry.id) } }
                        )
                        if (recent.size > 1) {
                            recent.drop(1).take(3).forEach { item ->
                                DeskNoteRow(item = item, onClick = { onNavigateToDetail(item.entry.id) })
                            }
                        }
                        memory?.let { old ->
                            DeskOnThisDayCard(entry = old, onClick = { onNavigateToDetail(old.id) })
                        }
                        DeskStatsCard(
                            totalNotes = stats.totalNotes,
                            streakDays = stats.streakDays,
                            words = stats.words
                        )
                    }
                }

                DeskShelf.TAREAS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DeskTasksCard(
                            tasks = tasks,
                            onToggle = { task -> toggleDeskTask(task) },
                            onOpen = { task -> openDeskTask(task) },
                            onRemind = { task -> remindTask(task) },
                            maxVisible = 12
                        )
                        DeskStatsCard(
                            totalNotes = stats.totalNotes,
                            streakDays = stats.streakDays,
                            words = stats.words
                        )
                    }
                }

                DeskShelf.VOZ -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (voiceNotes.isEmpty()) {
                            DeskEmptyCard(
                                title = "Sin notas de voz todavía",
                                body = "Graba lo que piensas mientras caminas; se transcribe en el teléfono.",
                                onClick = onOpenAssistant
                            )
                        } else {
                            voiceNotes.forEach { note ->
                                val path = note.audioRecords.first().filePath
                                DeskVoiceCard(
                                    note = note,
                                    playing = playingPath == path &&
                                        playbackState == PlaybackState.PLAYING,
                                    onPlayToggle = {
                                        if (playingPath == path &&
                                            playbackState == PlaybackState.PLAYING
                                        ) {
                                            viewModel.stopAudio()
                                        } else {
                                            viewModel.playAudio(path)
                                        }
                                    },
                                    onClick = { onNavigateToDetail(note.entry.id) }
                                )
                            }
                        }
                    }
                }

                DeskShelf.PERSONAS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (people.isEmpty()) {
                            DeskEmptyCard(
                                title = "Aún no hay personas",
                                body = "Escribe sobre alguien y aparecerá aquí para conectar recuerdos.",
                                onClick = onNavigateToNewEntry
                            )
                        } else {
                            DeskPeopleCard(
                                people = people,
                                onClick = { entity ->
                                    viewModel.selectEntity(entity.id)
                                    viewModel.selectTab(MainNavTab.ENTITIES)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(210.dp))
        }

        // Capture cluster, as in Artefact: write and dictate, nothing else.
        // The assistant and the camera stay reachable with a long press.
        if (!captureOpen && !voiceCaptureOpen) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 92.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DeskCircleAction(
                    icon = Icons.Default.Mic,
                    label = "Grabar voz",
                    onClick = { openVoiceCapture() },
                    onLongClick = onOpenAssistant
                )
                DeskCircleAction(
                    icon = Icons.Default.Add,
                    label = "Escribir nota",
                    onClick = { openCapture(dictate = false) },
                    onLongClick = onOpenLens,
                    primary = true
                )
            }
        }

        if (captureOpen && !voiceCaptureOpen) {
            DeskCapturePanel(
                text = captureText,
                onTextChange = { viewModel.setQuickCaptureText(it) },
                listening = ownDictation && isDictating,
                partial = partialTranscript,
                connections = connections,
                onOpenConnection = { entryId ->
                    stopOwnDictation()
                    onNavigateToDetail(entryId)
                },
                onMic = { toggleCaptureDictation() },
                onScan = {
                    stopOwnDictation()
                    onOpenLens()
                },
                onClose = {
                    stopOwnDictation()
                    viewModel.closeQuickCapture()
                },
                onSave = {
                    val text = captureText.trim()
                    if (text.isNotEmpty()) {
                        stopOwnDictation()
                        val title = text.lineSequence()
                            .firstOrNull { it.isNotBlank() }
                            ?.trim()
                            ?.take(80)
                            ?: "Nota rápida"
                        viewModel.saveEntry(
                            title = title,
                            body = text,
                            iconEmoji = "✍️",
                            status = "Inbox"
                        )
                        viewModel.clearQuickCapture()
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 92.dp)
            )
        }

        if (voiceCaptureOpen) {
            DeskDictationPanel(
                transcript = liveVoiceTranscript,
                partial = voicePartialTranscript,
                listening = recordingState == RecordingState.RECORDING || voiceStartPending,
                starting = voiceStartPending,
                onMic = { finishVoiceCapture() },
                onClose = {
                    if (voiceStartPending) {
                        Unit
                    } else if (recordingState == RecordingState.RECORDING) {
                        finishVoiceCapture()
                    } else {
                        voiceCaptureOpen = false
                        voiceStartPending = false
                    }
                },
                onSave = { finishVoiceCapture() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 92.dp)
            )
        }

        if (customizeOpen) {
            DeskLayoutDialog(
                layout = deskLayout,
                onMove = { id, delta -> DeskLayoutPreferences.move(context, id, delta) },
                onToggle = { id, visible -> DeskLayoutPreferences.setHidden(context, id, !visible) },
                onReset = { DeskLayoutPreferences.reset(context) },
                onDismiss = { customizeOpen = false }
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Header and shelves
// ---------------------------------------------------------------------------

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeskHeader(
    weatherLine: String?,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onCustomize: () -> Unit
) {
    val now = remember { Calendar.getInstance() }
    val greeting = when (now.get(Calendar.HOUR_OF_DAY)) {
        in 6..11 -> "Buenos días"
        in 12..19 -> "Buenas tardes"
        else -> "Buenas noches"
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(onClick = {}, onLongClick = onCustomize)
                .testTag("desk_customize_target")
        ) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Tus artefactos",
                style = MaterialTheme.typography.headlineLarge.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 29.sp,
                    lineHeight = 34.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = listOfNotNull(
                    SimpleDateFormat("EEEE d MMMM", Locale.getDefault()).format(Date()),
                    weatherLine?.takeIf { it.isNotBlank() }
                ).joinToString(" · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Settings is a destination of its own and the bottom dock has no
            // slot for it, so the desk keeps the gear here: without it the
            // whole settings screen was impossible to reach from the desk.
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                border = androidx.compose.foundation.BorderStroke(
                    0.75.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.36f)
                ),
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSettings)
                    .testTag("desk_settings_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Ajustes",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                border = androidx.compose.foundation.BorderStroke(
                    0.75.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.36f)
                ),
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSearch)
                    .testTag("desk_search_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = "Buscar",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DeskShelfChips(selected: DeskShelf, onSelect: (DeskShelf) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DeskShelf.values().forEach { shelf ->
            val isSelected = shelf == selected
            Surface(
                shape = RoundedCornerShape(50),
                color = if (isSelected) {
                    AmberNode.copy(alpha = 0.30f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.60f)
                },
                border = androidx.compose.foundation.BorderStroke(
                    if (isSelected) 1.dp else 0.75.dp,
                    if (isSelected) {
                        AmberNode.copy(alpha = 0.75f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                    }
                ),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable { onSelect(shelf) }
                    .testTag("desk_shelf_${shelf.name.lowercase()}")
            ) {
                Text(
                    text = shelf.label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Cards
// ---------------------------------------------------------------------------

@Composable
private fun DeskCard(
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary,
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    LiquidGlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = 16.dp,
        containerColor = accent.copy(alpha = 0.26f),
        borderColor = accent.copy(alpha = 0.42f),
        onClick = onClick,
        content = content
    )
}

@Composable
private fun DeskBriefCard(
    brief: DeskBrief,
    onOpenEntry: (Long) -> Unit,
    onWrite: () -> Unit
) {
    DeskCard(accent = MaterialTheme.colorScheme.primary) {
        GlassLabel(text = "Brief de hoy", accent = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = brief.headline,
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                lineHeight = 26.sp
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))
        brief.lines.forEach { line ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .then(
                        if (line.entryId != null) {
                            Modifier.clickable { onOpenEntry(line.entryId) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.Top
            ) {
                Text(text = line.emoji, fontSize = 13.sp)
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = line.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        TextButton(
            onClick = onWrite,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) {
            Text("Escribir ahora", style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Feature 13: the desk mirrors the widget modules instead of inventing its own. */
@Composable
private fun DeskGlanceCard(modules: List<String>, noteTitle: String?, onClick: () -> Unit) {
    DeskCard(accent = MaterialTheme.colorScheme.tertiary, onClick = onClick) {
        GlassLabel(text = "Tu widget", accent = MaterialTheme.colorScheme.tertiary)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (modules.isEmpty()) "Sin módulos activos" else modules.joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        noteTitle?.let { title ->
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Nota reciente: «$title»",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Mismos datos que el widget At a Glance · toca para configurar",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeskSharedCard(entries: List<EntryWithRelations>, onClick: (Long) -> Unit) {
    DeskCard(accent = SoftSage) {
        GlassLabel(text = "Compartido contigo", accent = SoftSage)
        Spacer(modifier = Modifier.height(6.dp))
        entries.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onClick(item.entry.id) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = item.entry.iconEmoji.ifBlank { "📄" }, fontSize = 15.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entry.title.ifBlank { "Sin título" },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = deskRelative(item.entry.updatedAt),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Keeps the classic app's major destinations one tap away from the redesign. */
@Composable
private fun DeskShortcutsCard(
    onOpenNews: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val actions = listOf(
        DeskShortcuts.NEWS to onOpenNews,
        DeskShortcuts.NOTES to onOpenNotes,
        DeskShortcuts.ROUTINES to onOpenRoutines,
        DeskShortcuts.ASSISTANT to onOpenAssistant,
        DeskShortcuts.SEARCH to onOpenSearch,
        DeskShortcuts.SETTINGS to onOpenSettings
    )
    DeskCard(accent = NowBriefNewsBlue) {
        GlassLabel(text = "Más funciones", accent = NowBriefNewsBlue)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Accesos al espacio completo y a las herramientas de siempre.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        actions.chunked(2).forEach { rowActions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowActions.forEach { (id, action) ->
                    val shortcut = DeskShortcuts.classic.first { it.id == id }
                    TextButton(
                        onClick = action,
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 4.dp,
                            vertical = 6.dp
                        )
                    ) {
                        Text(
                            text = shortcut.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (rowActions.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

/** Feature 7: long press on the title opens this, and every change is saved. */
@Composable
private fun DeskLayoutDialog(
    layout: DeskLayout,
    onMove: (String, Int) -> Unit,
    onToggle: (String, Boolean) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("desk_layout_dialog"),
        title = { Text("Tu escritorio") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Ordénalas con las flechas y apaga las que no uses. El orden se guarda en este teléfono.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                layout.order.forEachIndexed { index, id ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = DeskCardCatalog.label(id),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onMove(id, -1) },
                            enabled = index > 0,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowUp,
                                contentDescription = "Subir ${DeskCardCatalog.label(id)}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { onMove(id, 1) },
                            enabled = index < layout.order.lastIndex,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                Icons.Default.KeyboardArrowDown,
                                contentDescription = "Bajar ${DeskCardCatalog.label(id)}",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Switch(
                            checked = !layout.isHidden(id),
                            onCheckedChange = { visible -> onToggle(id, visible) },
                            modifier = Modifier.testTag("desk_layout_toggle_$id")
                        )
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Listo") } },
        dismissButton = { TextButton(onClick = onReset) { Text("Restablecer") } }
    )
}

/**
 * Quick capture on the desk itself: the text stays here until you save it, and
 * dictation drops into the same field so its mistakes can be fixed by hand.
 */
@Composable
private fun DeskCapturePanel(
    text: String,
    onTextChange: (String) -> Unit,
    listening: Boolean,
    partial: String,
    connections: List<DeskConnectionEngine.Connection>,
    onOpenConnection: (Long) -> Unit,
    onMic: () -> Unit,
    onScan: () -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
        shadowElevation = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp)
            .testTag("desk_capture_panel")
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Nueva nota",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Cerrar captura",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            OutlinedTextField(
                value = text,
                onValueChange = onTextChange,
                placeholder = { Text("Escribe o dicta lo que no quieres perder…") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 92.dp)
                    .testTag("desk_capture_field")
            )
            if (listening) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = partial.ifBlank { "Escuchando…" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            DeskConnectionsBlock(
                connections = connections,
                onOpen = onOpenConnection
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (listening) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    },
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onMic)
                        .testTag("desk_capture_mic")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = if (listening) Icons.Default.Stop else Icons.Default.Mic,
                            contentDescription = if (listening) "Detener dictado" else "Dictar",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (listening) "Detener" else "Dictar",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onScan, enabled = !listening) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Escanear con Lens",
                        modifier = Modifier.size(20.dp)
                    )
                }
                TextButton(onClick = onSave, enabled = text.isNotBlank()) {
                    Text("Guardar")
                }
            }
        }
    }
}

/**
 * A recorder surface, deliberately different from the text capture card:
 * big listening state, waveform and a single stop/save action. The typed card
 * is for writing; this one is for talking.
 */
@Composable
private fun DeskDictationPanel(
    transcript: String,
    partial: String,
    listening: Boolean,
    starting: Boolean,
    onMic: () -> Unit,
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier
) {
    var elapsedSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(listening) {
        elapsedSeconds = 0
        while (listening) {
            delay(1_000)
            elapsedSeconds += 1
        }
    }
    val liveText = partial.ifBlank { transcript }
    val elapsed = "%d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        shadowElevation = 18.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("desk_dictation_panel")
    ) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(
                            if (listening) Color(0xFFE53935)
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            starting -> "Preparando grabación"
                            listening -> "Grabando nota de voz"
                            else -> "Nota de voz"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = when {
                            starting -> "Creando tu nota de voz…"
                            listening -> "Habla con naturalidad · $elapsed"
                            else -> "Revisa y guarda · $elapsed"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onClose, enabled = !starting, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Descartar nota de voz",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(10, 20, 32, 18, 26, 14, 22).forEach { height ->
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 3.dp)
                            .size(width = 4.dp, height = height.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                if (listening) {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                } else {
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                }
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (listening) {
                Text(
                    text = liveText.ifBlank { "Escuchando…" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (liveText.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                )
            } else {
                // Read-only for now: the ViewModel has no live-transcript
                // edit path while the note is still being assembled, so the
                // panel must not offer a field that silently ignores input.
                Text(
                    text = transcript.ifBlank { "Aquí aparecerá lo que dictaste…" },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (transcript.isBlank()) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    minLines = 2,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("desk_dictation_field")
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (listening) "El audio se guarda con la nota" else "Revisa la transcripción antes de guardar",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (starting) {
                    androidx.compose.material3.CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp
                    )
                } else if (listening) {
                    Button(onClick = onMic) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Detener")
                    }
                } else {
                    TextButton(onClick = onClose) { Text("Descartar") }
                    Button(onClick = onSave, enabled = transcript.isNotBlank()) { Text("Guardar nota") }
                }
            }
        }
    }
}

/**
 * «Esto se conecta con…»: related notes from the journal while you capture.
 * Tapping one opens it; the draft stays in the ViewModel, so coming back to
 * the desk restores the capture panel with the text in place.
 */
@Composable
private fun DeskConnectionsBlock(
    connections: List<DeskConnectionEngine.Connection>,
    onOpen: (Long) -> Unit
) {
    Spacer(modifier = Modifier.height(10.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "Esto se conecta con…",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        if (connections.isNotEmpty()) {
            Text(
                text = connections.size.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (connections.isEmpty()) {
        Text(
            text = "Aún no encuentro notas parecidas; seguiré mirando mientras escribes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
        )
    } else {
        connections.forEach { connection ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpen(connection.entryId) }
                    .padding(vertical = 6.dp)
                    .testTag("desk_connection_${connection.entryId}"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = connection.emoji, fontSize = 16.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = connection.title,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = connection.reason,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DeskRecentCard(
    item: EntryWithRelations?,
    narrating: Boolean,
    onNarrate: () -> Unit,
    onClick: () -> Unit
) {
    if (item == null) {
        DeskEmptyCard(
            title = "Tu primera nota",
            body = "Escribe lo que tienes en la cabeza; el resto lo ordena la app.",
            onClick = onClick
        )
        return
    }
    val entry = item.entry
    val photos = item.mediaItems.sortedBy { it.sortOrder }.take(3)
    DeskCard(accent = AmberNode, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = entry.iconEmoji.ifBlank { "📄" }, fontSize = 22.sp)
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                GlassLabel(text = "Nota reciente", accent = AmberNode)
                Text(
                    text = deskRelative(entry.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = entry.title.ifBlank { "Sin título" },
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                lineHeight = 23.sp
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )
        if (entry.body.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entry.body.take(160),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (photos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                photos.forEach { media ->
                    AsyncImage(
                        model = media.uri,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = buildString {
                    append("${entry.wordCount} palabras")
                    if (item.tags.isNotEmpty()) append(" · ${item.tags.size} etiquetas")
                    if (item.pages.isNotEmpty()) append(" · ${item.pages.size} secciones")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            // Feature 9: read this note out loud without opening it.
            TextButton(
                onClick = onNarrate,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    horizontal = 8.dp,
                    vertical = 2.dp
                )
            ) {
                Icon(
                    imageVector = if (narrating) Icons.Default.Stop else Icons.Default.RecordVoiceOver,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (narrating) "Detener" else "Escuchar",
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun DeskNoteRow(item: EntryWithRelations, onClick: () -> Unit) {
    DeskCard(accent = AmberNode, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = item.entry.iconEmoji.ifBlank { "📄" }, fontSize = 18.sp)
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.entry.title.ifBlank { "Sin título" },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = deskRelative(item.entry.updatedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun DeskTasksCard(
    tasks: List<DeskTaskItem>,
    onToggle: (DeskTaskItem) -> Unit,
    onOpen: (DeskTaskItem) -> Unit,
    onRemind: (DeskTaskItem) -> Unit,
    maxVisible: Int
) {
    DeskCard(accent = NowBriefVitalsGreen) {
        GlassLabel(text = "Tareas abiertas", accent = NowBriefVitalsGreen)
        Spacer(modifier = Modifier.height(10.dp))
        if (tasks.isEmpty()) {
            Text(
                text = "Nada pendiente. Escribe «- [ ] algo» o pídele una tarea al asistente y aparecerá aquí.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            var shown = 0
            DeskTaskBoard.group(tasks, System.currentTimeMillis()).forEach { group ->
                if (shown >= maxVisible) return@forEach
                Text(
                    text = group.bucket.label.uppercase(Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                )
                group.tasks.forEach { task ->
                    if (shown < maxVisible) {
                        DeskTaskRow(
                            task = task,
                            onToggle = onToggle,
                            onOpen = onOpen,
                            onRemind = onRemind
                        )
                        shown += 1
                    }
                }
            }
            if (tasks.size > maxVisible) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "+${tasks.size - maxVisible} más",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DeskTaskRow(
    task: DeskTaskItem,
    onToggle: (DeskTaskItem) -> Unit,
    onOpen: (DeskTaskItem) -> Unit,
    onRemind: (DeskTaskItem) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(
                    1.6.dp,
                    NowBriefVitalsGreen.copy(alpha = 0.85f),
                    CircleShape
                )
                .clickable { onToggle(task) }
                .testTag(
                    "desk_toggle_task_" +
                        (task.reminderId?.let { "reminder_$it" } ?: "${task.entryId}_${task.lineIndex}")
                )
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onOpen(task) }
        ) {
            Text(
                text = task.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val caption = listOfNotNull(
                task.sourceTitle.takeIf { it.isNotBlank() },
                task.dueMillis?.let { DeskTaskBoard.dueLabel(it, System.currentTimeMillis()) }
            ).joinToString(" · ")
            if (caption.isNotBlank()) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        // Feature 6: a dated checklist line becomes a real system reminder.
        if (task.reminderId == null && task.dueMillis != null) {
            IconButton(
                onClick = { onRemind(task) },
                modifier = Modifier
                    .size(30.dp)
                    .testTag("desk_remind_task_${task.entryId}_${task.lineIndex}")
            ) {
                Icon(
                    Icons.Default.Alarm,
                    contentDescription = "Crear recordatorio",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DeskVoiceCard(
    note: EntryWithRelations,
    playing: Boolean,
    onPlayToggle: () -> Unit,
    onClick: () -> Unit
) {
    val record: AudioRecordItem = note.audioRecords.first()
    val accent = NowBriefNewsBlue
    DeskCard(accent = accent, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.RecordVoiceOver,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            GlassLabel(text = "Nota de voz", accent = accent)
            Spacer(modifier = Modifier.weight(1f))
            // Feature 9: play the voice note from the card itself.
            IconButton(
                onClick = onPlayToggle,
                modifier = Modifier
                    .size(30.dp)
                    .testTag("desk_play_voice_${note.entry.id}")
            ) {
                Icon(
                    imageVector = if (playing) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = if (playing) "Detener audio" else "Reproducir nota de voz",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = deskDuration(record.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            repeat(26) { index ->
                val barHeight = 5 + ((index * 37 + note.entry.id.toInt()) % 20)
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(barHeight.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent.copy(alpha = 0.55f))
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = record.transcript.ifBlank { note.entry.title.ifBlank { "Sin transcripción" } }
                .take(110),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun DeskPeopleCard(people: List<EntityItem>, onClick: (EntityItem) -> Unit) {
    DeskCard(accent = SoftSage) {
        GlassLabel(text = "En tus notas", accent = SoftSage)
        Spacer(modifier = Modifier.height(8.dp))
        people.forEach { entity ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onClick(entity) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (entity.type == EntityType.PERSON) Icons.Default.Person else Icons.Default.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = entity.displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = entityTypeLabel(entity.type),
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DeskOnThisDayCard(entry: JournalEntry, onClick: () -> Unit) {
    DeskCard(accent = TerracottaAccent, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.CalendarToday,
                contentDescription = null,
                tint = TerracottaAccent,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            GlassLabel(text = "En este día", accent = TerracottaAccent)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = entry.title.ifBlank { "Un recuerdo" },
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = SimpleDateFormat("yyyy", Locale.getDefault()).format(Date(entry.journalDate)),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeskStatsCard(totalNotes: Int, streakDays: Int, words: Int) {
    DeskCard(accent = MaterialTheme.colorScheme.tertiary) {
        GlassLabel(text = "Tu cerebro en números", accent = MaterialTheme.colorScheme.tertiary)
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            DeskStat(value = "${totalNotes}", label = "notas")
            DeskStat(value = "${streakDays}", label = "días seguidos")
            DeskStat(value = deskCompactNumber(words), label = "palabras")
        }
    }
}

@Composable
private fun DeskStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DeskEmptyCard(title: String, body: String, onClick: () -> Unit) {
    DeskCard(accent = MaterialTheme.colorScheme.primary, onClick = onClick) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DeskCircleAction(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    onLongClick: (() -> Unit)? = null
) {
    val size = if (primary) 68.dp else 52.dp
    Surface(
        shape = CircleShape,
        color = if (primary) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
        },
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
        ),
        shadowElevation = if (primary) 10.dp else 5.dp,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .testTag("desk_action_${label.lowercase().replace(' ', '_')}")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(if (primary) 30.dp else 22.dp)
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

private fun deskRelative(millis: Long): String {
    val diffMinutes = ((System.currentTimeMillis() - millis) / 60_000L).coerceAtLeast(0)
    return when {
        diffMinutes < 1 -> "ahora"
        diffMinutes < 60 -> "hace $diffMinutes min"
        diffMinutes < 1_440 -> "hace ${diffMinutes / 60} h"
        diffMinutes < 2_880 -> "ayer"
        diffMinutes < 10_080 -> "hace ${diffMinutes / 1_440} días"
        else -> SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(millis))
    }
}

private fun deskDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000).coerceAtLeast(0)
    return "${totalSeconds / 60}:${String.format(Locale.US, "%02d", totalSeconds % 60)}"
}

private fun deskCompactNumber(value: Int): String = when {
    value >= 100_000 -> "${value / 1_000}k"
    value >= 10_000 -> "${value / 1_000}.${(value % 1_000) / 100}k"
    else -> value.toString()
}

private fun entityTypeLabel(type: EntityType): String = when (type) {
    EntityType.PERSON -> "persona"
    EntityType.PLACE -> "lugar"
    EntityType.ORGANIZATION -> "org"
    EntityType.EVENT -> "evento"
    EntityType.DATE -> "fecha"
    EntityType.TOPIC -> "tema"
    EntityType.URL -> "enlace"
    EntityType.EMAIL -> "email"
    EntityType.PHONE -> "teléfono"
    EntityType.ADDRESS -> "dirección"
    EntityType.MONEY -> "dinero"
    EntityType.PROJECT -> "proyecto"
    EntityType.OTHER -> "otro"
}
