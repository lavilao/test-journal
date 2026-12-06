package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.semantic.DeskConnectionEngine
import kotlinx.coroutines.delay

/**
 * Shared capture surfaces: the text card, the recorder, the «Esto se conecta
 * con…» block and the floating circle action. They are used by both the
 * classic desk and the v2 composer so that the capture UX and its test tags
 * live in one place; screens only wire state and callbacks.
 */

@Composable
internal fun DeskCapturePanel(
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
internal fun DeskDictationPanel(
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
 * the screen restores the capture panel with the text in place.
 */
@Composable
internal fun DeskConnectionsBlock(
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun DeskCircleAction(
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
        border = BorderStroke(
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
