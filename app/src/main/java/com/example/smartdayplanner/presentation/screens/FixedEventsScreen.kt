package com.example.smartdayplanner.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartdayplanner.domain.model.FixedEvent
import java.time.DayOfWeek
import java.util.UUID

@Composable
@OptIn(ExperimentalLayoutApi::class)
fun FixedEventsScreen(
    fixedEvents: List<FixedEvent>,
    onBack: () -> Unit,
    onAddFixedEvent: (FixedEvent) -> Unit,
    onDeleteFixedEvent: (FixedEvent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedDay by remember { mutableStateOf(DayOfWeek.MONDAY) }
    var startTime by remember { mutableStateOf("09:00") }
    var endTime by remember { mutableStateOf("10:00") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Fixed events", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Event title") },
            modifier = Modifier.fillMaxWidth()
        )
        Text("Day of week", style = MaterialTheme.typography.titleSmall)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DayOfWeek.entries.forEach { day ->
                FilterChip(
                    selected = selectedDay == day,
                    onClick = { selectedDay = day },
                    label = { Text(day.name.take(3).lowercase().replaceFirstChar { it.uppercase() }) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = startTime,
                onValueChange = { startTime = it },
                label = { Text("Start HH:mm") },
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = endTime,
                onValueChange = { endTime = it },
                label = { Text("End HH:mm") },
                modifier = Modifier.weight(1f)
            )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = {
                val parsedStart = parseTimeOrNull(startTime)
                val parsedEnd = parseTimeOrNull(endTime)
                if (title.isBlank() || parsedStart == null || parsedEnd == null) {
                    error = "Enter a title and valid start/end times."
                    return@Button
                }
                if (!parsedEnd.isAfter(parsedStart)) {
                    error = "End time must be after start time."
                    return@Button
                }
                val overlapsExisting = fixedEvents.any {
                    it.dayOfWeek == selectedDay &&
                        parsedStart < it.endTime &&
                        parsedEnd > it.startTime
                }
                if (overlapsExisting) {
                    error = "This event overlaps another fixed event on ${selectedDay.displayName()}."
                    return@Button
                }
                onAddFixedEvent(
                    FixedEvent(
                        id = UUID.randomUUID().toString(),
                        title = title.trim(),
                        dayOfWeek = selectedDay,
                        startTime = parsedStart,
                        endTime = parsedEnd
                    )
                )
                title = ""
                startTime = "09:00"
                endTime = "10:00"
                error = null
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add fixed event")
        }

        if (fixedEvents.isEmpty()) {
            Text("No fixed weekly events added yet.")
        } else {
            fixedEvents.forEach { event ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(event.title, style = MaterialTheme.typography.titleMedium)
                            Text("${event.dayOfWeek.displayName()} ${event.startTime.asTimeText()}-${event.endTime.asTimeText()}")
                        }
                        OutlinedButton(onClick = { onDeleteFixedEvent(event) }) {
                            Text("Delete")
                        }
                    }
                }
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}
