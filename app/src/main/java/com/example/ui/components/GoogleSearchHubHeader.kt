package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DeviceCalendarEvent
import com.example.data.model.LocalReminder
import com.example.telemetry.RealWeatherData

val GoogleBlue = Color(0xFF4285F4)
val GoogleRed = Color(0xFFEA4335)
val GoogleYellow = Color(0xFFFBBC05)
val GoogleGreen = Color(0xFF34A853)

@Composable
fun GoogleSearchHubHeader(
    onSearchClick: () -> Unit,
    nextReminder: LocalReminder?,
    weather: RealWeatherData = RealWeatherData(),
    solarLabel: String = "",
    calendarEvent: DeviceCalendarEvent? = null,
    onVoiceClick: () -> Unit,
    onCameraClick: () -> Unit,
    onWeatherClick: () -> Unit = {},
    onChooseCityClick: () -> Unit = {},
    onReminderClick: () -> Unit = {},
    onCalendarClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("google_search_hub_header")
    ) {
        // Top Bar: minimal header with a single Settings avatar on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Notas", style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface)
            IconButton(onClick = onSettingsClick, modifier = Modifier.testTag("top_settings_avatar")) {
                Icon(Icons.Default.Settings, "Ajustes", tint = MaterialTheme.colorScheme.primary)
            }
        }

        // Pixel-Style "At a Glance" Widget (Transparent & Borderless)
        AtAGlanceBar(
            weather = weather,
            solarLabel = solarLabel,
            nextReminder = nextReminder,
            calendarEvent = calendarEvent,
            onWeatherClick = onWeatherClick,
            onChooseCityClick = onChooseCityClick,
            onReminderClick = onReminderClick,
            onCalendarClick = onCalendarClick,
            modifier = Modifier.padding(bottom = 6.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 1f),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(role = Role.Button, onClick = onSearchClick)
                        .heightIn(min = 48.dp)
                        .padding(horizontal = 12.dp)
                        .testTag("google_pill_search_bar"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(10.dp))
                    Text("Buscar en todo", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = onVoiceClick, modifier = Modifier.testTag("google_voice_search_btn")) {
                    Icon(Icons.Default.Mic, "Asistente de voz", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onCameraClick, modifier = Modifier.testTag("google_lens_btn")) {
                    Icon(Icons.Default.CameraAlt, "Escanear con Lens", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
    }
}
