package com.example.smartdayplanner.domain.model

import java.time.LocalDate
import java.time.LocalDateTime

data class DayPlan(
    val date: LocalDate,
    val wakeUpTime: LocalDateTime,
    val blocks: List<ScheduleBlock>,
    val plannedAlarms: List<PlannedAlarm>
)
