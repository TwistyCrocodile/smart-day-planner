package com.example.smartdayplanner.domain.model

import java.time.LocalDateTime

enum class ScheduleBlockType {
    WAKE_UP,
    MORNING_ROUTINE,
    TASK,
    BREAK,
    FIXED_EVENT
}

data class ScheduleBlock(
    val title: String,
    val start: LocalDateTime,
    val end: LocalDateTime,
    val type: ScheduleBlockType,
    val sourceId: String = title,
    val blockId: String = ScheduleBlockIds.create(
        sourceId = sourceId,
        date = start.toLocalDate().toString(),
        type = type,
        startTime = start.toLocalTime().toString()
    )
)

object ScheduleBlockIds {
    fun create(
        sourceId: String,
        date: String,
        type: ScheduleBlockType,
        startTime: String
    ): String {
        return "$date|${type.name}|$sourceId|$startTime".hashCode().toUInt().toString(16)
    }
}
