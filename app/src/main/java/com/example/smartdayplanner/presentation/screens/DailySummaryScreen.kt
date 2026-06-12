package com.example.smartdayplanner.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import com.example.smartdayplanner.domain.model.DailySummary
import com.example.smartdayplanner.domain.model.TaskOutcomeRecord
import java.time.format.DateTimeFormatter

@Composable
fun DailySummaryScreen(
    summary: DailySummary?,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Daily summary", style = MaterialTheme.typography.headlineMedium)
        if (summary == null) {
            Text("Summary not found.")
        } else {
            Text(summary.planningDate.format(DateTimeFormatter.ISO_DATE))
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Completion: ${summary.completionPercentage}%")
                    Text("Tasks: ${summary.completedTaskCount}/${summary.totalTaskCount} completed")
                    Text("Skipped: ${summary.skippedTaskCount}")
                    Text("Unfinished: ${summary.unfinishedTaskCount}")
                    Text("Planned minutes: ${summary.plannedMinutes}")
                    Text("Completed minutes: ${summary.completedMinutes}")
                }
            }
            OutcomeSection("Completed tasks", summary.completedTasks)
            OutcomeSection("Skipped tasks", summary.skippedTasks)
            OutcomeSection("Unfinished tasks", summary.unfinishedTasks)
        }
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

@Composable
private fun OutcomeSection(title: String, tasks: List<TaskOutcomeRecord>) {
    Text(title, style = MaterialTheme.typography.titleLarge)
    if (tasks.isEmpty()) {
        Text("None")
    } else {
        tasks.forEach { task ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                    Text("${task.minutes} min")
                }
            }
        }
    }
}
