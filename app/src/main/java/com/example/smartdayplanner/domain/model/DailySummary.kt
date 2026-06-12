package com.example.smartdayplanner.domain.model

import java.time.Instant
import java.time.LocalDate

data class DailySummary(
    val planningDate: LocalDate,
    val totalTaskCount: Int,
    val completedTaskCount: Int,
    val skippedTaskCount: Int,
    val unfinishedTaskCount: Int,
    val completionPercentage: Int,
    val plannedMinutes: Int,
    val completedMinutes: Int,
    val completedTasks: List<TaskOutcomeRecord>,
    val skippedTasks: List<TaskOutcomeRecord>,
    val unfinishedTasks: List<TaskOutcomeRecord>,
    val generatedAt: Instant
)
