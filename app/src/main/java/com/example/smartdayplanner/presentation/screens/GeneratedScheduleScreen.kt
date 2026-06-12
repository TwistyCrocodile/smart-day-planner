package com.example.smartdayplanner.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import java.time.format.DateTimeFormatter

@Composable
fun GeneratedScheduleScreen(
    dayPlan: ScheduleResult,
    onBack: () -> Unit
) {
    val plan = dayPlan.dayPlan
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Generated schedule", style = MaterialTheme.typography.headlineMedium)
        Text(plan.date.format(DateTimeFormatter.ISO_DATE))
        Text("Calculated wake-up: ${plan.wakeUpTime.asDateTimeText()}")

        if (dayPlan.warnings.isNotEmpty()) {
            Text("Warnings", style = MaterialTheme.typography.titleLarge)
            dayPlan.warnings.forEach { warning ->
                Text(warning, color = MaterialTheme.colorScheme.error)
            }
        }

        Text("Blocks", style = MaterialTheme.typography.titleLarge)
        if (plan.blocks.isEmpty()) {
            Text("No schedule blocks yet.")
        } else {
            plan.blocks.forEach { block ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(block.title, style = MaterialTheme.typography.titleMedium)
                        Text("${block.start.asDateTimeText()} - ${block.end.asDateTimeText()}")
                        Text(block.type.label())
                    }
                }
            }
        }

        if (dayPlan.unscheduledTasks.isNotEmpty()) {
            Text("Unscheduled tasks", style = MaterialTheme.typography.titleLarge)
            dayPlan.unscheduledTasks.forEach { task ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        Text("${task.durationMinutes} min - ${task.date.asDateText()}")
                    }
                }
            }
        }

        Text("Planned alarms", style = MaterialTheme.typography.titleLarge)
        if (plan.plannedAlarms.isEmpty()) {
            Text("No planned alarms.")
        } else {
            plan.plannedAlarms.forEach { alarm ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(alarm.title)
                    Text(alarm.time.asDateTimeText())
                }
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

private fun ScheduleBlockType.label(): String {
    return when (this) {
        ScheduleBlockType.WAKE_UP -> "Wake-up"
        ScheduleBlockType.MORNING_ROUTINE -> "Morning routine"
        ScheduleBlockType.TASK -> "Task"
        ScheduleBlockType.BREAK -> "Break"
        ScheduleBlockType.FIXED_EVENT -> "Fixed event"
    }
}
