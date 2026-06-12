package com.example.smartdayplanner.domain.model

import java.time.LocalDateTime

data class PlannedAlarm(
    val title: String,
    val time: LocalDateTime
)
