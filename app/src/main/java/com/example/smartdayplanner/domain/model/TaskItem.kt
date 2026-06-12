package com.example.smartdayplanner.domain.model

import java.time.LocalDate

data class TaskItem(
    val id: String,
    val title: String,
    val durationMinutes: Int,
    val date: LocalDate
)
