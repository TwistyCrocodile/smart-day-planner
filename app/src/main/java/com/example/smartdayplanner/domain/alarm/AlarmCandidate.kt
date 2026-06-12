package com.example.smartdayplanner.domain.alarm

import java.time.LocalDateTime

data class AlarmCandidate(
    val requestCode: Int,
    val title: String,
    val triggerAt: LocalDateTime
)
