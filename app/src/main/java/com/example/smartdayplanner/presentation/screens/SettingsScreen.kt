package com.example.smartdayplanner.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.smartdayplanner.domain.model.UserSettings

@Composable
fun SettingsScreen(
    settings: UserSettings,
    onBack: () -> Unit,
    onSave: (UserSettings) -> Unit
) {
    var bedtime by remember { mutableStateOf(settings.bedtime.asTimeText()) }
    var sleepHours by remember { mutableStateOf((settings.sleepDurationMinutes / 60).toString()) }
    var sleepMinutes by remember { mutableStateOf((settings.sleepDurationMinutes % 60).toString()) }
    var morningRoutine by remember { mutableStateOf(settings.morningRoutineMinutes.toString()) }
    var breakDuration by remember { mutableStateOf(settings.breakDurationMinutes.toString()) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium)

        OutlinedTextField(
            value = bedtime,
            onValueChange = { bedtime = it },
            label = { Text("Bedtime (HH:mm)") },
            modifier = Modifier.fillMaxWidth()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = sleepHours,
                onValueChange = { sleepHours = it },
                label = { Text("Sleep hours") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = sleepMinutes,
                onValueChange = { sleepMinutes = it },
                label = { Text("Sleep minutes") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        OutlinedTextField(
            value = morningRoutine,
            onValueChange = { morningRoutine = it },
            label = { Text("Morning routine minutes") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = breakDuration,
            onValueChange = { breakDuration = it },
            label = { Text("Break minutes") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                Text("Back")
            }
            Button(
                onClick = {
                    val parsedBedtime = parseTimeOrNull(bedtime)
                    val parsedSleepHours = parseNonNegativeInt(sleepHours)
                    val parsedSleepMinutes = parseNonNegativeInt(sleepMinutes)
                    val parsedMorning = parseNonNegativeInt(morningRoutine)
                    val parsedBreak = parseNonNegativeInt(breakDuration)

                    if (
                        parsedBedtime == null ||
                        parsedSleepHours == null ||
                        parsedSleepMinutes == null ||
                        parsedSleepMinutes > 59 ||
                        parsedMorning == null ||
                        parsedBreak == null ||
                        parsedSleepHours * 60 + parsedSleepMinutes <= 0
                    ) {
                        error = "Enter valid times and durations."
                        return@Button
                    }

                    onSave(
                        UserSettings(
                            bedtime = parsedBedtime,
                            sleepDurationMinutes = parsedSleepHours * 60 + parsedSleepMinutes,
                            morningRoutineMinutes = parsedMorning,
                            breakDurationMinutes = parsedBreak
                        )
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Save")
            }
        }
    }
}
