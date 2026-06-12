package com.example.smartdayplanner.domain.model

import java.time.LocalTime

data class UserSettings(
    val bedtime: LocalTime = LocalTime.of(23, 0),
    val sleepDurationMinutes: Int = 8 * 60,
    val morningRoutineMinutes: Int = 45,
    val breakDurationMinutes: Int = 10
)
