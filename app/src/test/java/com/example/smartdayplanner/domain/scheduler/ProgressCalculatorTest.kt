package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ProgressCalculatorTest {
    private val date = LocalDate.of(2026, 6, 15)
    private val calculator = ProgressCalculator()

    @Test
    fun blockProgressIsCalculatedAndClamped() {
        val block = block("Java", "08:00", "09:00")

        assertEquals(0f, calculator.blockProgress(block, dateTime("07:30")), 0.001f)
        assertEquals(0.5f, calculator.blockProgress(block, dateTime("08:30")), 0.001f)
        assertEquals(1f, calculator.blockProgress(block, dateTime("09:30")), 0.001f)
    }

    @Test
    fun dayProgressUsesWakeUpToLastScheduledBlockEnd() {
        val plan = DayPlan(
            date = date,
            wakeUpTime = dateTime("07:00"),
            blocks = listOf(
                block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
                block("Java", "08:00", "09:00", ScheduleBlockType.TASK),
                block("German", "10:00", "11:00", ScheduleBlockType.TASK)
            ),
            plannedAlarms = emptyList()
        )

        assertEquals(0f, calculator.dayProgress(plan, dateTime("06:30")), 0.001f)
        assertEquals(0.5f, calculator.dayProgress(plan, dateTime("09:00")), 0.001f)
        assertEquals(1f, calculator.dayProgress(plan, dateTime("11:30")), 0.001f)
    }

    @Test
    fun remainingMinutesRoundsUpAndNeverGoesNegative() {
        val block = block("Java", "08:00", "09:00")

        assertEquals(60, calculator.remainingMinutes(block, dateTime("08:00")))
        assertEquals(43, calculator.remainingMinutes(block, dateTime("08:17")))
        assertEquals(1, calculator.remainingMinutes(block, dateTime("08:59:30")))
        assertEquals(0, calculator.remainingMinutes(block, dateTime("09:05")))
    }

    @Test
    fun minutesUntilRoundsUpAndNeverGoesNegative() {
        assertEquals(13, calculator.minutesUntil(dateTime("09:00"), dateTime("08:47")))
        assertEquals(1, calculator.minutesUntil(dateTime("09:00"), dateTime("08:59:30")))
        assertEquals(0, calculator.minutesUntil(dateTime("09:00"), dateTime("09:10")))
    }

    private fun block(
        title: String,
        start: String,
        end: String,
        type: ScheduleBlockType = ScheduleBlockType.TASK
    ): ScheduleBlock {
        return ScheduleBlock(
            title = title,
            start = dateTime(start),
            end = dateTime(end),
            type = type,
            sourceId = title
        )
    }

    private fun dateTime(value: String): LocalDateTime {
        return LocalDateTime.parse("${date}T$value")
    }
}
