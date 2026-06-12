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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.smartdayplanner.domain.model.TaskItem
import java.time.LocalDate
import java.util.UUID

@Composable
fun TaskCreationScreen(
    tasks: List<TaskItem>,
    onBack: () -> Unit,
    onAddTask: (TaskItem) -> Unit,
    onDeleteTask: (TaskItem) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf("60") }
    var date by remember { mutableStateOf(LocalDate.now().asDateText()) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Tasks", style = MaterialTheme.typography.headlineMedium)
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Task title") },
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = duration,
            onValueChange = { duration = it },
            label = { Text("Duration minutes") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = date,
            onValueChange = { date = it },
            label = { Text("Task date (yyyy-MM-dd)") },
            modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Button(
            onClick = {
                val parsedDuration = parsePositiveInt(duration)
                val parsedDate = parseDateOrNull(date)
                if (title.isBlank() || parsedDuration == null || parsedDate == null) {
                    error = "Enter a title, positive duration, and valid date."
                    return@Button
                }
                onAddTask(
                    TaskItem(
                        id = UUID.randomUUID().toString(),
                        title = title.trim(),
                        durationMinutes = parsedDuration,
                        date = parsedDate
                    )
                )
                title = ""
                duration = "60"
                date = LocalDate.now().asDateText()
                error = null
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Add task")
        }

        if (tasks.isEmpty()) {
            Text("No tasks added yet.")
        } else {
            tasks.forEach { task ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(task.title, style = MaterialTheme.typography.titleMedium)
                            Text("${task.durationMinutes} min - ${task.date.asDateText()}")
                        }
                        OutlinedButton(onClick = { onDeleteTask(task) }) {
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
