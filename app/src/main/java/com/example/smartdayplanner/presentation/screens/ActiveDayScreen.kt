package com.example.smartdayplanner.presentation.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartdayplanner.domain.alarm.AlarmScheduleInfo
import com.example.smartdayplanner.domain.model.ActiveDayState
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import com.example.smartdayplanner.domain.model.TaskOutcome
import com.example.smartdayplanner.domain.model.TaskOutcomeRecord
import com.example.smartdayplanner.domain.scheduler.ProgressCalculator
import com.example.smartdayplanner.domain.scheduler.ScheduleRescheduler
import com.example.smartdayplanner.domain.scheduler.TaskOutcomeRecorder
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Composable
fun ActiveDayScreen(
    initialState: ActiveDayState,
    rescheduler: ScheduleRescheduler,
    onRebuildSchedule: () -> ActiveDayState,
    onSaveActiveDayState: (ActiveDayState) -> Unit,
    onMaybeSaveDailySummary: (ActiveDayState) -> Unit,
    onResetActiveDay: () -> ActiveDayState,
    initialAlarmInfo: AlarmScheduleInfo,
    notificationPermissionGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onScheduleAlarms: (ScheduleResult) -> AlarmScheduleInfo,
    onCancelAlarms: () -> AlarmScheduleInfo,
    onBack: () -> Unit
) {
    var activeDayState by remember(initialState.planningDate, initialState.lastUpdated) {
        mutableStateOf(initialState)
    }
    val schedule = activeDayState.scheduleResult
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    val progressCalculator = remember { ProgressCalculator() }
    val taskOutcomeRecorder = remember { TaskOutcomeRecorder() }
    val currentBlock = schedule.dayPlan.blocks.currentBlock(now)
    val nextBlock = schedule.dayPlan.blocks
        .filter { it.start > (currentBlock?.start ?: now) }
        .minByOrNull { it.start }
    var alarmInfo by remember { mutableStateOf(initialAlarmInfo) }
    var alarmMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1_000)
        }
    }

    fun syncAlarms(scheduleResult: ScheduleResult): String {
        if (!notificationPermissionGranted) {
            alarmInfo = onCancelAlarms()
            onRequestNotificationPermission()
            return "Alarm sync needs notification permission. Existing alarms canceled."
        }

        alarmInfo = onScheduleAlarms(scheduleResult)
        return if (alarmInfo.scheduledCount == 0) {
            "Alarms synced. No upcoming alarms."
        } else {
            "Alarms synced. Created ${alarmInfo.scheduledCount} alarm(s)."
        }
    }

    fun applyActiveDayState(updatedState: ActiveDayState) {
        activeDayState = updatedState
        onSaveActiveDayState(updatedState)
        onMaybeSaveDailySummary(updatedState)
        alarmMessage = syncAlarms(updatedState.scheduleResult)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Active day", style = MaterialTheme.typography.headlineMedium)
        Text("Planning date: ${schedule.dayPlan.date.formatDate()}")
        Text("Current time: ${now.format(DateTimeFormatter.ofPattern("HH:mm:ss"))}")
        val dayProgress = progressCalculator.dayProgress(schedule.dayPlan, now)
        Text("Day progress: ${dayProgress.asPercentText()} complete")
        LinearProgressIndicator(
            progress = { dayProgress },
            modifier = Modifier.fillMaxWidth()
        )

        BlockCard(
            title = "Current block",
            block = currentBlock,
            emptyText = "No active or upcoming block.",
            now = now,
            progressCalculator = progressCalculator,
            showProgress = true
        )
        BlockCard(
            title = "Next block",
            block = nextBlock,
            emptyText = "No next block.",
            now = now,
            progressCalculator = progressCalculator,
            showProgress = false
        )

        currentBlock?.let { block ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                                if (block.type != ScheduleBlockType.TASK) return@Button
	                            val updatedState = activeDayState.copy(
	                                scheduleResult = rescheduler.completeBlock(schedule, block),
	                                completedBlockIds = activeDayState.completedBlockIds + block.blockId,
	                                taskOutcomes = taskOutcomeRecorder.record(
	                                    currentOutcomes = activeDayState.taskOutcomes,
	                                    block = block,
	                                    outcome = TaskOutcome.COMPLETED
	                                ),
	                                lastUpdated = Instant.now()
	                            )
	                            applyActiveDayState(updatedState)
	                        },
                        enabled = block.type == ScheduleBlockType.TASK,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Complete block")
                    }
                    OutlinedButton(
                        onClick = {
                                if (block.type != ScheduleBlockType.TASK) return@OutlinedButton
	                            val updatedState = activeDayState.copy(
	                                scheduleResult = rescheduler.skipBlock(schedule, block),
	                                skippedBlockIds = activeDayState.skippedBlockIds + block.blockId,
	                                taskOutcomes = taskOutcomeRecorder.record(
	                                    currentOutcomes = activeDayState.taskOutcomes,
	                                    block = block,
	                                    outcome = TaskOutcome.SKIPPED
	                                ),
	                                lastUpdated = Instant.now()
	                            )
	                            applyActiveDayState(updatedState)
	                        },
                        enabled = block.type == ScheduleBlockType.TASK,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Skip block")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
	                            val updatedState = activeDayState.copy(
	                                scheduleResult = rescheduler.addMinutesToCurrentBlock(schedule, block, 10),
	                                lastUpdated = Instant.now()
	                            )
	                            applyActiveDayState(updatedState)
	                        },
                        enabled = block.type == ScheduleBlockType.TASK,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+10 minutes")
                    }
                    OutlinedButton(
                        onClick = {
	                            val updatedState = activeDayState.copy(
	                                scheduleResult = rescheduler.addMinutesToCurrentBlock(schedule, block, 20),
	                                lastUpdated = Instant.now()
	                            )
	                            applyActiveDayState(updatedState)
	                        },
                        enabled = block.type == ScheduleBlockType.TASK,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("+20 minutes")
                    }
                }
            }
        }

        Button(
            onClick = {
                val rebuiltState = onRebuildSchedule()
	                val updatedState = rebuiltState.copy(
	                    completedBlockIds = activeDayState.completedBlockIds,
	                    skippedBlockIds = activeDayState.skippedBlockIds,
	                    taskOutcomes = activeDayState.taskOutcomes,
	                    lastUpdated = Instant.now()
	                )
	                applyActiveDayState(updatedState)
	            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Rebuild schedule")
        }
        OutlinedButton(
            onClick = {
                val resetState = onResetActiveDay()
                applyActiveDayState(resetState)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Reset active day")
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Alarms", style = MaterialTheme.typography.titleMedium)
                Text("Scheduled alarms: ${alarmInfo.scheduledCount}")
                Text("Next alarm: ${alarmInfo.nextAlarmTime?.formatDateTime() ?: "No upcoming alarms"}")
                if (!alarmInfo.exactAlarmsAvailable) {
                    Text(
                        alarmInfo.warning ?: "Exact alarms are not available. Alarms may be delayed.",
                        color = MaterialTheme.colorScheme.error
                    )
                }
                alarmMessage?.let { Text(it) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (!notificationPermissionGranted) {
                                alarmMessage = "Notification permission is required for alarm notifications."
                                onRequestNotificationPermission()
                                return@Button
                            }
                            alarmInfo = onScheduleAlarms(schedule)
                            alarmMessage = if (alarmInfo.scheduledCount == 0) {
                                "No upcoming alarms."
                            } else {
                                "Created ${alarmInfo.scheduledCount} alarm(s)."
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Schedule alarms")
                    }
                    OutlinedButton(
                        onClick = {
                            alarmInfo = onCancelAlarms()
                            alarmMessage = "Canceled alarms."
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Cancel alarms")
                    }
                }
            }
        }

        ProgressCard(
            completedBlockIds = activeDayState.completedBlockIds,
            skippedBlockIds = activeDayState.skippedBlockIds,
            taskOutcomes = activeDayState.taskOutcomes,
            lastUpdated = activeDayState.lastUpdated.toString()
        )

        if (schedule.warnings.isNotEmpty()) {
            Text("Warnings", style = MaterialTheme.typography.titleLarge)
            schedule.warnings.forEach {
                Text(it, color = MaterialTheme.colorScheme.error)
            }
        }

        if (schedule.unscheduledTasks.isNotEmpty()) {
            Text("Unscheduled tasks", style = MaterialTheme.typography.titleLarge)
            schedule.unscheduledTasks.forEach { task ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                        Text("${task.durationMinutes} min - ${task.date.formatDate()}")
                    }
                }
            }
        }

        Text("Full schedule", style = MaterialTheme.typography.titleLarge)
        schedule.dayPlan.blocks.forEach { block ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(block.title, style = MaterialTheme.typography.titleMedium)
                    Text("${block.start.formatDateTime()} - ${block.end.formatDateTime()}")
                    Text(block.type.label())
                }
            }
        }

        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back")
        }
    }
}

@Composable
private fun ProgressCard(
    completedBlockIds: List<String>,
    skippedBlockIds: List<String>,
    taskOutcomes: List<TaskOutcomeRecord>,
    lastUpdated: String
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("Progress", style = MaterialTheme.typography.titleMedium)
            Text("Completed: ${completedBlockIds.toDisplayText()}")
            Text("Skipped: ${skippedBlockIds.toDisplayText()}")
            val completedTitles = taskOutcomes
                .filter { it.outcome == TaskOutcome.COMPLETED }
                .joinToString { it.title }
                .ifBlank { "None" }
            val skippedTitles = taskOutcomes
                .filter { it.outcome == TaskOutcome.SKIPPED }
                .joinToString { it.title }
                .ifBlank { "None" }
            Text("Completed tasks: $completedTitles")
            Text("Skipped tasks: $skippedTitles")
            Text("Last updated: $lastUpdated")
        }
    }
}

private fun List<String>.toDisplayText(): String {
    return if (isEmpty()) "None" else joinToString { it.take(8) }
}

@Composable
private fun BlockCard(
    title: String,
    block: ScheduleBlock?,
    emptyText: String,
    now: LocalDateTime,
    progressCalculator: ProgressCalculator,
    showProgress: Boolean
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (block == null) {
                Text(emptyText)
            } else {
                Text(block.title, style = MaterialTheme.typography.titleSmall)
                Text("${block.start.formatDateTime()} - ${block.end.formatDateTime()}")
                if (showProgress) {
                    val blockProgress = progressCalculator.blockProgress(block, now)
                    Text("${progressCalculator.remainingMinutes(block, now)} min remaining")
                    Text("${blockProgress.asPercentText()} complete")
                    LinearProgressIndicator(
                        progress = { blockProgress },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Starts in: ${progressCalculator.minutesUntil(block.start, now)} minutes")
                }
                Text(block.type.label())
            }
        }
    }
}

private fun Float.asPercentText(): String {
    return "${(this * 100).toInt()}%"
}

private fun LocalDate.formatDate(): String {
    return format(DateTimeFormatter.ISO_DATE)
}

private fun LocalDateTime.formatDateTime(): String {
    return format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))
}

private fun List<ScheduleBlock>.currentBlock(now: LocalDateTime): ScheduleBlock? {
    return firstOrNull { block -> now >= block.start && now < block.end }
        ?: filter { it.start >= now }.minByOrNull { it.start }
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
