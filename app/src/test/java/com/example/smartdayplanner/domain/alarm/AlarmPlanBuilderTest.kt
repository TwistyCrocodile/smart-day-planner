package com.example.smartdayplanner.domain.alarm

import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AlarmPlanBuilderTest {
    private val date = LocalDate.of(2026, 6, 15)
    private val builder = AlarmPlanBuilder()

    @Test
    fun createsAlarmsOnlyForWakeUpAndTasks() {
        val result = scheduleResult(
            block("Wake up", "07:00", ScheduleBlockType.WAKE_UP),
            block("Morning routine", "07:00", ScheduleBlockType.MORNING_ROUTINE),
            block("Task A", "08:00", ScheduleBlockType.TASK),
            block("Break", "09:00", ScheduleBlockType.BREAK),
            block("Fixed", "10:00", ScheduleBlockType.FIXED_EVENT),
            block("Task B", "11:00", ScheduleBlockType.TASK)
        )

        val alarms = builder.build(result, now = dateTime("06:00"))

        assertEquals(listOf("Wake up", "Task A", "Task B"), alarms.map { it.title })
    }

    @Test
    fun ignoresPastBlocks() {
        val result = scheduleResult(
            block("Wake up", "07:00", ScheduleBlockType.WAKE_UP),
            block("Task A", "08:00", ScheduleBlockType.TASK),
            block("Task B", "11:00", ScheduleBlockType.TASK)
        )

        val alarms = builder.build(result, now = dateTime("09:00"))

        assertEquals(listOf("Task B"), alarms.map { it.title })
    }

    @Test
    fun returnsNoAlarmsWhenThereAreNoFutureWakeOrTaskBlocks() {
        val result = scheduleResult(
            block("Wake up", "07:00", ScheduleBlockType.WAKE_UP),
            block("Task A", "08:00", ScheduleBlockType.TASK),
            block("Break", "11:00", ScheduleBlockType.BREAK),
            block("Fixed", "12:00", ScheduleBlockType.FIXED_EVENT)
        )

        val alarms = builder.build(result, now = dateTime("09:00"))

        assertEquals(emptyList<AlarmCandidate>(), alarms)
    }

    @Test
    fun requestCodesAreUniqueForDifferentBlocks() {
        val result = scheduleResult(
            block("Wake up", "07:00", ScheduleBlockType.WAKE_UP),
            block("Task A", "08:00", ScheduleBlockType.TASK),
            block("Task A", "09:00", ScheduleBlockType.TASK)
        )

        val alarms = builder.build(result, now = dateTime("06:00"))

        assertEquals(3, alarms.map { it.requestCode }.toSet().size)
        assertTrue(alarms.all { it.requestCode != 0 })
    }

    private fun scheduleResult(vararg blocks: ScheduleBlock): ScheduleResult {
        return ScheduleResult(
            dayPlan = DayPlan(
                date = date,
                wakeUpTime = dateTime("07:00"),
                blocks = blocks.toList(),
                plannedAlarms = emptyList()
            ),
            unscheduledTasks = emptyList(),
            warnings = emptyList()
        )
    }

    private fun block(title: String, start: String, type: ScheduleBlockType): ScheduleBlock {
        val startTime = dateTime(start)
        return ScheduleBlock(
            title = title,
            start = startTime,
            end = startTime.plusMinutes(30),
            type = type
        )
    }

    private fun dateTime(time: String): LocalDateTime {
        return LocalDateTime.parse("${date}T$time")
    }
}
