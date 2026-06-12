package com.example.smartdayplanner.domain.model

import java.time.Instant
import java.time.LocalDate

data class ActiveDayState(
    val planningDate: LocalDate,
    val scheduleResult: ScheduleResult,
    val completedBlockIds: List<String>,
    val skippedBlockIds: List<String>,
    val taskOutcomes: List<TaskOutcomeRecord> = emptyList(),
    val sourceFingerprint: String,
    val lastUpdated: Instant
)
