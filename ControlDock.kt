package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.SpeechLanguage
import com.example.model.TimerMode
import com.example.model.VoiceOption
import com.example.ui.theme.LocalExtendedColors

private val SpeedOptions = listOf(0.8f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
fun ControlDock(
    statusMessage: String,
    isRestStatus: Boolean,
    timerMode: TimerMode,
    isPlaying: Boolean,
    hasDocument: Boolean,
    language: SpeechLanguage,
    availableVoices: List<VoiceOption>,
    selectedVoiceName: String?,
    speechRate: Float,
    ttsReady: Boolean,
    onPlayPause: () -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onSkipRest: () -> Unit,
    onLanguageSelected: (SpeechLanguage) -> Unit,
    onVoiceSelected: (String) -> Unit,
    onRateSelected: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val ext = LocalExtendedColors.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp),
        shape = MaterialTheme.shapes.medium,
        color = ext.frostedSurface,
        border = BorderStroke(1.dp, ext.borderLine),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isRestStatus) ext.warning else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (timerMode == TimerMode.REST) {
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        onClick = onSkipRest,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("skip_rest_button"),
                    ) {
                        Text("Davom etish", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Primary Playback Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onPrev,
                    enabled = hasDocument,
                    border = BorderStroke(1.dp, ext.borderLine),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("prev_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SkipPrevious,
                        contentDescription = "Orqaga",
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Orqaga", maxLines = 1)
                }

                Button(
                    onClick = onPlayPause,
                    enabled = timerMode != TimerMode.REST,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("play_button"),
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "To’xtat" else "O’qib ber",
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) "To’xtat" else "O’qib ber",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                    )
                }

                OutlinedButton(
                    onClick = onNext,
                    enabled = hasDocument,
                    border = BorderStroke(1.dp, ext.borderLine),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("next_button"),
                ) {
                    Text("Oldinga", maxLines = 1)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Outlined.SkipNext,
                        contentDescription = "Oldinga",
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            // Language, Voice & Speed Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LanguageDropdown(
                    selected = language,
                    onSelected = onLanguageSelected,
                    borderColor = ext.borderLine,
                    modifier = Modifier.weight(1f),
                )

                VoiceDropdown(
                    voices = availableVoices,
                    selectedName = selectedVoiceName,
                    onSelected = onVoiceSelected,
                    borderColor = ext.borderLine,
                    modifier = Modifier.weight(1.2f),
                )

                SpeedDropdown(
                    rate = speechRate,
                    onSelected = onRateSelected,
                    borderColor = ext.borderLine,
                    modifier = Modifier.weight(0.75f),
                )
            }

            if (ttsReady && availableVoices.isEmpty()) {
                Text(
                    text = "Bu til uchun ovoz qurilmangizda topilmadi. Boshqa tilni tanlang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun LanguageDropdown(
    selected: SpeechLanguage,
    onSelected: (SpeechLanguage) -> Unit,
    borderColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            border = BorderStroke(1.dp, borderColor),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("lang_dropdown"),
        ) {
            Text(
                text = selected.label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Tilni tanlash",
                modifier = Modifier.size(16.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SpeechLanguage.entries.forEach { lang ->
                DropdownMenuItem(
                    text = { Text(lang.label) },
                    onClick = {
                        expanded = false
                        onSelected(lang)
                    },
                )
            }
        }
    }
}

@Composable
private fun VoiceDropdown(
    voices: List<VoiceOption>,
    selectedName: String?,
    onSelected: (String) -> Unit,
    borderColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = voices.find { it.name == selectedName }?.displayName
        ?: if (voices.isEmpty()) "Ovoz yo’q" else voices.first().displayName

    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { if (voices.isNotEmpty()) expanded = true },
            enabled = voices.isNotEmpty(),
            border = BorderStroke(1.dp, borderColor),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("voice_dropdown"),
        ) {
            Text(
                text = selectedLabel,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Ovozni tanlash",
                modifier = Modifier.size(16.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            voices.forEach { voice ->
                DropdownMenuItem(
                    text = { Text(voice.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    onClick = {
                        expanded = false
                        onSelected(voice.name)
                    },
                )
            }
        }
    }
}

@Composable
private fun SpeedDropdown(
    rate: Float,
    onSelected: (Float) -> Unit,
    borderColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val label = if (rate == 1.0f) "1x" else "${rate}x"
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            border = BorderStroke(1.dp, borderColor),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("rate_dropdown"),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = "Tezlikni tanlash",
                modifier = Modifier.size(16.dp),
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            SpeedOptions.forEach { spd ->
                val text = if (spd == 1.0f) "1x" else "${spd}x"
                DropdownMenuItem(
                    text = { Text(text) },
                    onClick = {
                        expanded = false
                        onSelected(spd)
                    },
                )
            }
        }
    }
}
