package com.example.smartdayplanner.domain.model

enum class TaskOutcome {
    COMPLETED,
    SKIPPED,
    UNFINISHED
}

data class TaskOutcomeRecord(
    val blockId: String,
    val title: String,
    val minutes: Int,
    val outcome: TaskOutcome
)
