package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun ProfileNameDialog(
    currentName: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var text by remember(currentName) { mutableStateOf(currentName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hisob nomi", style = MaterialTheme.typography.titleMedium) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { if (it.length <= 24) text = it },
                singleLine = true,
                label = { Text("Ismingiz") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("profile_name_input"),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(text)
                    onDismiss()
                },
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Saqlash")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Bekor qilish")
            }
        },
    )
}

@Composable
fun SettingsDialog(
    readMinutes: Int,
    restMinutes: Int,
    goalMinutes: Int,
    themePreference: Int,
    onDismiss: () -> Unit,
    onSave: (readMin: Int, restMin: Int, goalMin: Int, themePref: Int) -> Unit,
) {
    var readText by remember(readMinutes) { mutableStateOf(readMinutes.toString()) }
    var restText by remember(restMinutes) { mutableStateOf(restMinutes.toString()) }
    var goalText by remember(goalMinutes) { mutableStateOf(goalMinutes.toString()) }
    var selectedTheme by remember(themePreference) { mutableIntStateOf(themePreference) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sozlama", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = readText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) readText = it },
                    label = { Text("O’qish (daq.) [1–120]") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("read_min_input"),
                )
                OutlinedTextField(
                    value = restText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 2) restText = it },
                    label = { Text("Dam (daq.) [1–60]") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rest_min_input"),
                )
                OutlinedTextField(
                    value = goalText,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 3) goalText = it },
                    label = { Text("Maqsad (daq.) [5–600]") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_min_input"),
                )

                Text(
                    text = "Mavzu",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val options = listOf(0 to "Tizim", 1 to "Yorug’", 2 to "Tungi")
                    options.forEach { (value, label) ->
                        FilterChip(
                            selected = selectedTheme == value,
                            onClick = { selectedTheme = value },
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val r = readText.toIntOrNull() ?: readMinutes
                    val rest = restText.toIntOrNull() ?: restMinutes
                    val g = goalText.toIntOrNull() ?: goalMinutes
                    onSave(r, rest, g, selectedTheme)
                    onDismiss()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("save_settings_button"),
            ) {
                Text("Saqlash")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
                Text("Bekor qilish")
            }
        },
    )
}
