package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.ScheduleBlock
import java.time.Duration
import java.time.LocalDateTime
import kotlin.math.ceil

class ProgressCalculator {
    fun blockProgress(block: ScheduleBlock, now: LocalDateTime): Float {
        val totalSeconds = Duration.between(block.start, block.end).seconds
        if (totalSeconds <= 0) return 1f

        val elapsedSeconds = Duration.between(block.start, now).seconds
        return (elapsedSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    }

    fun dayProgress(dayPlan: DayPlan, now: LocalDateTime): Float {
        val dayStart = dayPlan.wakeUpTime
        val dayEnd = dayPlan.blocks.maxOfOrNull { it.end } ?: dayStart
        val totalSeconds = Duration.between(dayStart, dayEnd).seconds
        if (totalSeconds <= 0) return 1f

        val elapsedSeconds = Duration.between(dayStart, now).seconds
        return (elapsedSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
    }

    fun remainingMinutes(block: ScheduleBlock, now: LocalDateTime): Long {
        val remainingSeconds = Duration.between(now, block.end).seconds.coerceAtLeast(0)
        return ceil(remainingSeconds / 60.0).toLong()
    }

    fun minutesUntil(start: LocalDateTime, now: LocalDateTime): Long {
        val seconds = Duration.between(now, start).seconds.coerceAtLeast(0)
        return ceil(seconds / 60.0).toLong()
    }
}
