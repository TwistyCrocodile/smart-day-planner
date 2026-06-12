package com.example.smartdayplanner.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.UserSettings
import java.time.LocalDate

@Composable
fun HomeScreen(
    settings: UserSettings,
    tasks: List<TaskItem>,
    fixedEvents: List<FixedEvent>,
    planningDate: LocalDate,
    onPlanningDateChange: (LocalDate) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenFixedEvents: () -> Unit,
    onOpenSchedule: () -> Unit,
    onOpenActiveDay: () -> Unit,
    onOpenHistory: () -> Unit
) {
    var planningDateText by remember(planningDate) { mutableStateOf(planningDate.asDateText()) }
    var planningDateError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Smart Day Planner", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Local-first MVP for turning tasks and fixed weekly events into a simple day schedule.",
            style = MaterialTheme.typography.bodyMedium
        )
        OutlinedTextField(
            value = planningDateText,
            onValueChange = {
                planningDateText = it
                val parsedDate = parseDateOrNull(it)
                if (parsedDate == null) {
                    planningDateError = "Use date format yyyy-MM-dd."
                } else {
                    planningDateError = null
                    onPlanningDateChange(parsedDate)
                }
            },
            label = { Text("Planning date (yyyy-MM-dd)") },
            modifier = Modifier.fillMaxWidth()
        )
        planningDateError?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        Button(
            onClick = onOpenSchedule,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Generate today's schedule")
        }
        Button(
            onClick = onOpenActiveDay,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open active day")
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onOpenTasks, modifier = Modifier.weight(1f)) {
                Text("Tasks")
            }
            OutlinedButton(onClick = onOpenFixedEvents, modifier = Modifier.weight(1f)) {
                Text("Events")
            }
        }
        OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Settings")
        }
        OutlinedButton(onClick = onOpenHistory, modifier = Modifier.fillMaxWidth()) {
            Text("History")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Current settings", style = MaterialTheme.typography.titleMedium)
                Text("Planning date: ${planningDate.asDateText()}")
                Text("Bedtime: ${settings.bedtime.asTimeText()}")
                Text("Sleep: ${settings.sleepDurationMinutes / 60}h ${settings.sleepDurationMinutes % 60}m")
                Text("Morning routine: ${settings.morningRoutineMinutes} min")
                Text("Breaks: ${settings.breakDurationMinutes} min")
            }
        }

        SummaryCard(title = "Tasks") {
            if (tasks.isEmpty()) {
                Text("No tasks yet", style = MaterialTheme.typography.bodyMedium)
            } else {
                tasks.forEach {
                    Text("${it.title} - ${it.durationMinutes} min - ${it.date.asDateText()}")
                }
            }
        }

        SummaryCard(title = "Fixed weekly events") {
            if (fixedEvents.isEmpty()) {
                Text("No fixed events yet", style = MaterialTheme.typography.bodyMedium)
            } else {
                fixedEvents.forEach {
                    Text("${it.title} - ${it.dayOfWeek.displayName()} ${it.startTime.asTimeText()}-${it.endTime.asTimeText()}")
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
