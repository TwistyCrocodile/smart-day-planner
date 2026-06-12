package com.example.smartdayplanner.domain.model

import java.time.DayOfWeek
import java.time.LocalTime

data class FixedEvent(
    val id: String,
    val title: String,
    val dayOfWeek: DayOfWeek,
    val startTime: LocalTime,
    val endTime: LocalTime
)
