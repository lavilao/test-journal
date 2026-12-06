package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.data.DeskTaskBoard
import com.example.data.model.EntryWithRelations
import com.example.semantic.BriefEntry
import com.example.semantic.DeskBrief
import com.example.semantic.DeskBriefEngine
import com.example.viewmodel.JournalViewModel
import com.example.viewmodel.MainNavTab
import kotlinx.coroutines.delay
import java.util.Calendar

/**
 * Mnemosyne, presented as a notebook rather than a dashboard.
 *
 * The first thing on screen is a page you can write on or dictate to: an
 * empty page focuses the field on open, dictation writes the live transcript
 * into it, and both save to the journal with one tap. Below the page, as
 * quiet paper at the bottom of the sheet, live the entry points to memory:
 * recent notes, what Android already knows, open tasks and the day in years
 * past. Nothing here is a row of shortcut links to other screens.
 */
@Composable
fun DeskV2Screen(
    viewModel: JournalViewModel,
    onNavigateToDetail: (Long) -> Unit,
    onOpenLens: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenMemories: () -> Unit = {}
) {
    val context = LocalContext.current
    val entries by viewModel.deskEntries.collectAsState()
    val stats by viewModel.deskStats.collectAsState()
    val memories by viewModel.onThisDayMemories.collectAsState()
    val connections by viewModel.deskConnections.collectAsState()
    val isDictating by viewModel.isDictating.collectAsState()
    val reminders by viewModel.activeReminders.collectAsState()
    val weather by viewModel.realWeather.collectAsState()
    // Only claim weather when there is a real reading; an empty line is better
    // than a placeholder pretending Android knows something it does not.
    val weatherLine = weather.temperature?.let { temp ->
        listOfNotNull(weather.conditionText, "$temp°", weather.locationName)
            .joinToString(" · ")
    }

    val active = remember(entries) { entries.filter { !it.entry.isArchived } }
    val recent = remember(active) { active.sortedByDescending { it.entry.updatedAt } }
    val latest = recent.firstOrNull()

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

    // The page's own text. It lives in the ViewModel so opening a related note
    // and coming back keeps the draft in place.
    val draft by viewModel.quickCaptureText.collectAsState()
    var ownDictation by remember { mutableStateOf(false) }
    // Text that was already on the page when dictation started. The engine
    // reports cumulative text for the current utterance, so each update
    // replaces the previous one instead of being appended to it.
    val dictationBase = remember { StringBuilder() }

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

    fun startDictation() {
        if (ownDictation && isDictating) {
            viewModel.stopDictation()
            ownDictation = false
            return
        }
        dictationBase.clear()
        dictationBase.append(draft.trimEnd())
        ownDictation = true
        viewModel.startDictation(
            onResult = { text ->
                val clean = text.trim()
                if (clean.isNotEmpty()) {
                    val base = dictationBase.toString()
                    val separator = if (base.isBlank() || base.endsWith("\n")) "" else "\n"
                    viewModel.setQuickCaptureText(
                        if (base.isBlank()) clean else "$base$separator$clean"
                    )
                }
            },
            onError = { ownDictation = false }
        )
    }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startDictation() else ownDictation = false
    }

    fun onMicTap() {
        if (ownDictation && isDictating) {
            viewModel.stopDictation()
            ownDictation = false
            return
        }
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) startDictation() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    fun saveDraft() {
        val text = draft.trim()
        if (text.isEmpty()) return
        if (ownDictation) {
            viewModel.stopDictation()
            ownDictation = false
        }
        val title = text.lineSequence().firstOrNull { it.isNotBlank() }?.trim()?.take(80)
            ?: "Nota rápida"
        viewModel.saveEntry(
            title = title,
            body = text,
            iconEmoji = "✍️",
            status = "Inbox",
            onComplete = { viewModel.clearQuickCapture() }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            if (ownDictation) viewModel.stopDictation()
            ownDictation = false
        }
    }

    LaunchedEffect(draft) {
        // Connections are computed from the draft as you write; the ViewModel
        // debounces, so this can be called on every keystroke.
        viewModel.refreshDeskConnections(draft)
    }

    // Opening the app should put the cursor on the page. We only do it when
    // the page is empty: returning from a note you were reading should not
    // pop the keyboard over it.
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (draft.isBlank()) runCatching { focusRequester.requestFocus() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .imePadding()
        ) {
            DeskHeader(
                stats = DeskStatsLine(stats.streakDays, stats.totalNotes),
                weatherLine = weatherLine,
                onSearch = { viewModel.selectTab(MainNavTab.BUSCAR) },
                onSettings = onOpenSettings
            )

            Spacer(modifier = Modifier.height(14.dp))

            DeskPageCard(
                text = draft,
                onTextChange = { viewModel.setQuickCaptureText(it) },
                listening = ownDictation && isDictating,
                connections = connections,
                onOpenConnection = { entryId -> onNavigateToDetail(entryId) },
                onMic = { onMicTap() },
                onScan = onOpenLens,
                onSave = { saveDraft() },
                fieldFocusRequester = focusRequester
            )

            Spacer(modifier = Modifier.height(22.dp))

            DeskStory(brief = brief, latest = latest, onOpen = onNavigateToDetail)

            Spacer(modifier = Modifier.height(18.dp))

            DeskSignalRow(
                stats = stats,
                tasksCount = tasks.size,
                memoriesCount = memories.size,
                onOpenTasks = { viewModel.selectTab(MainNavTab.NOTIFICACIONES) },
                onOpenMemories = onOpenMemories
            )

            Spacer(modifier = Modifier.height(18.dp))

            DeskRecentRow(
                entries = recent.take(5),
                onOpen = onNavigateToDetail
            )

            Spacer(modifier = Modifier.height(120.dp))
        }

        // A quiet "voice notes" affordance: recording is a separate object
        // (audio + live dictation) and lives here instead of the page.
        // The transcript is already written into the page above; the pill only
        // reports that the mic is live and offers the stop action.
        if (ownDictation && isDictating) {
            DictationPill(
                onStop = { stopDictation(viewModel) { ownDictation = false } },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 26.dp)
            )
        }
    }
}

private fun stopDictation(viewModel: JournalViewModel, onDone: () -> Unit) {
    viewModel.stopDictation()
    onDone()
}

// ---------------------------------------------------------------------------
// Header
// ---------------------------------------------------------------------------

private data class DeskStatsLine(val streakDays: Int, val totalNotes: Int)

@Composable
private fun DeskHeader(
    stats: DeskStatsLine,
    weatherLine: String?,
    onSearch: () -> Unit,
    onSettings: () -> Unit
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 6..11 -> "Buenos días"
            in 12..19 -> "Buenas tardes"
            else -> "Buenas noches"
        }
    }
    val contextLine = listOfNotNull(
        stats.takeIf { it.streakDays > 0 }
            ?.let { "${it.streakDays} día(s) escribiendo · ${it.totalNotes} notas" },
        weatherLine?.takeIf { it.isNotBlank() }
    ).joinToString(" · ")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = greeting,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (contextLine.isNotBlank()) {
                Text(
                    text = contextLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        IconButton(onClick = onSearch) {
            Icon(Icons.Default.Search, contentDescription = "Buscar", modifier = Modifier.size(20.dp))
        }
        IconButton(onClick = onSettings) {
            Icon(Icons.Default.Settings, contentDescription = "Ajustes", modifier = Modifier.size(20.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// The page: write and dictate right here
// ---------------------------------------------------------------------------

@Composable
private fun DeskPageCard(
    text: String,
    onTextChange: (String) -> Unit,
    listening: Boolean,
    connections: List<com.example.semantic.DeskConnectionEngine.Connection>,
    onOpenConnection: (Long) -> Unit,
    onMic: () -> Unit,
    onScan: () -> Unit,
    onSave: () -> Unit,
    fieldFocusRequester: FocusRequester
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("desk_v2_page")
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Hoy",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box {
                        if (text.isBlank()) {
                            Text(
                                text = "Escribe, o dicta, lo que no quieres perder…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .focusRequester(fieldFocusRequester)
                    .testTag("desk_v2_page_field")
            )

            // The live transcript is written straight into the field above, so
            // this is only a listening cue — repeating the text here was noise.
            AnimatedVisibility(visible = listening, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53935))
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Escuchando…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (connections.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Se conecta con…",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                connections.take(3).forEach { connection ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenConnection(connection.entryId) }
                            .padding(vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = connection.emoji, fontSize = 13.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = connection.title,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                DeskRoundButton(
                    icon = if (listening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = if (listening) "Detener dictado" else "Dictar",
                    tint = if (listening) Color(0xFFE53935) else MaterialTheme.colorScheme.onSurface,
                    onClick = onMic
                )
                IconButton(onClick = onScan) {
                    Icon(
                        Icons.Default.CameraAlt,
                        contentDescription = "Escanear",
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                SavePageButton(enabled = text.isNotBlank(), onSave = onSave)
            }
        }
    }
}

@Composable
private fun DeskRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.10f),
        modifier = Modifier
            .size(44.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun SavePageButton(enabled: Boolean, onSave: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(50),
        color = if (enabled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onSave)
            .testTag("desk_v2_save")
    ) {
        Text(
            text = "Guardar",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            color = if (enabled) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

// ---------------------------------------------------------------------------
// Memory: a single editorial line, not a dashboard
// ---------------------------------------------------------------------------

@Composable
private fun DeskStory(
    brief: DeskBrief,
    latest: EntryWithRelations?,
    onOpen: (Long) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (brief.lines.isNotEmpty()) {
            brief.lines.take(3).forEach { line ->
                val target = line.entryId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = target != null) {
                            target?.let(onOpen)
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = line.emoji,
                        fontSize = 18.sp,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                CircleShape
                            )
                            .padding(7.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = line.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (target != null) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        } else if (latest != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpen(latest.entry.id) }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = latest.entry.title,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = deskRelative(latest.entry.updatedAt),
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
}

@Composable
private fun DeskSignalRow(
    stats: com.example.viewmodel.DeskStats,
    tasksCount: Int,
    memoriesCount: Int,
    onOpenTasks: () -> Unit,
    onOpenMemories: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        DeskSignal(
            value = tasksCount.toString(),
            label = if (tasksCount == 1) "tarea abierta" else "tareas abiertas",
            onClick = onOpenTasks,
            modifier = Modifier.weight(1f)
        )
        DeskSignal(
            value = memoriesCount.toString(),
            label = "recuerdos de hoy",
            onClick = if (memoriesCount > 0) onOpenMemories else null,
            modifier = Modifier.weight(1f)
        )
        DeskSignal(
            value = deskCompactNumber(stats.words),
            label = "palabras",
            onClick = null,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun DeskSignal(
    value: String,
    label: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DeskRecentRow(
    entries: List<EntryWithRelations>,
    onOpen: (Long) -> Unit
) {
    if (entries.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Reciente",
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.2.sp
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        entries.forEach { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onOpen(item.entry.id) }
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = item.entry.iconEmoji, fontSize = 15.sp)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.entry.title.ifBlank { "Sin título" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = deskRelative(item.entry.updatedAt) +
                            if (item.entry.wordCount > 0) " · ${item.entry.wordCount} palabras" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// A live dictation pill, so the page never has to open a modal to talk
// ---------------------------------------------------------------------------

@Composable
private fun DictationPill(
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    var elapsedSeconds by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            elapsedSeconds += 1
        }
    }
    val elapsed = "%d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
    Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 12.dp,
        modifier = modifier
            .padding(horizontal = 24.dp)
            .testTag("desk_v2_dictation_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFE53935))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Grabando",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.surface
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = elapsed,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .size(30.dp)
                    .clickable(onClick = onStop)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.Stop,
                        contentDescription = "Detener dictado",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
