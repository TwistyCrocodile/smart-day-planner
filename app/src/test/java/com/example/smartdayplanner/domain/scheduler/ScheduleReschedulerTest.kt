package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import com.example.smartdayplanner.domain.model.TaskItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ScheduleReschedulerTest {
    private val date = LocalDate.of(2026, 6, 15)
    private val rescheduler = ScheduleRescheduler()

    @Test
    fun addMinutesExtendsCurrentTaskAndShiftsFutureTaskAndBreakBlocks() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Morning routine", "07:00", "08:00", ScheduleBlockType.MORNING_ROUTINE),
            block("Task A", "08:00", "09:00", ScheduleBlockType.TASK),
            block("Break", "09:00", "09:10", ScheduleBlockType.BREAK),
            block("Task B", "09:10", "10:10", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.addMinutesToCurrentBlock(
            result = result,
            currentBlock = result.block("Task A"),
            minutes = 10
        )

        assertBlock(updated, "Task A", "08:00", "09:10")
        assertBlock(updated, "Break", "09:10", "09:20")
        assertBlock(updated, "Task B", "09:20", "10:20")
        assertEquals(emptyList<String>(), updated.warnings)
        assertEquals(emptyList<String>(), updated.unscheduledTasks.map { it.title })
    }

    @Test
    fun addMinutesDoesNotMoveFixedEventsAndMovesFutureWorkAfterConflict() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Morning routine", "07:00", "08:00", ScheduleBlockType.MORNING_ROUTINE),
            block("Task A", "08:00", "09:00", ScheduleBlockType.TASK),
            block("Fixed", "09:15", "10:00", ScheduleBlockType.FIXED_EVENT),
            block("Task B", "09:10", "10:10", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.addMinutesToCurrentBlock(
            result = result,
            currentBlock = result.block("Task A"),
            minutes = 10
        )

        assertBlock(updated, "Task A", "08:00", "09:10")
        assertBlock(updated, "Fixed", "09:15", "10:00")
        assertBlock(updated, "Task B", "10:00", "11:00")
        assertNoTaskFixedEventOverlap(updated)
    }

    @Test
    fun futureTaskThatNoLongerFitsBecomesUnscheduled() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Task A", "22:40", "23:00", ScheduleBlockType.TASK),
            block("Task B", "23:00", "23:55", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.addMinutesToCurrentBlock(
            result = result,
            currentBlock = result.block("Task A"),
            minutes = 10
        )

        assertBlock(updated, "Task A", "22:40", "23:10")
        assertFalse(updated.dayPlan.blocks.any { it.title == "Task B" })
        assertEquals(listOf("Task B"), updated.unscheduledTasks.map { it.title })
        assertTrue(updated.warnings.any { it.contains("Task B") })
    }

    @Test
    fun currentTaskExtensionStopsBeforeNextFixedEvent() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Task A", "08:00", "09:00", ScheduleBlockType.TASK),
            block("Fixed", "09:05", "10:00", ScheduleBlockType.FIXED_EVENT),
            block("Task B", "10:00", "11:00", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.addMinutesToCurrentBlock(
            result = result,
            currentBlock = result.block("Task A"),
            minutes = 20
        )

        assertBlock(updated, "Task A", "08:00", "09:05")
        assertBlock(updated, "Fixed", "09:05", "10:00")
        assertBlock(updated, "Task B", "10:00", "11:00")
        assertTrue(updated.warnings.any { it.contains("Task A") })
        assertNoTaskFixedEventOverlap(updated)
    }

    @Test
    fun completingTaskPullsNextTaskEarlier() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Morning routine", "07:00", "08:00", ScheduleBlockType.MORNING_ROUTINE),
            block("Task A", "08:00", "09:00", ScheduleBlockType.TASK),
            block("Break", "09:00", "09:10", ScheduleBlockType.BREAK),
            block("Task B", "09:10", "10:10", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.completeBlock(result, result.block("Task A"))

        assertFalse(updated.dayPlan.blocks.any { it.title == "Task A" })
        assertBlock(updated, "Break", "08:00", "08:10")
        assertBlock(updated, "Task B", "08:10", "09:10")
    }

    @Test
    fun skippingTaskPullsNextTaskEarlier() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Morning routine", "07:00", "08:00", ScheduleBlockType.MORNING_ROUTINE),
            block("Task A", "08:00", "09:00", ScheduleBlockType.TASK),
            block("Task B", "09:00", "10:00", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.skipBlock(result, result.block("Task A"))

        assertFalse(updated.dayPlan.blocks.any { it.title == "Task A" })
        assertBlock(updated, "Task B", "08:00", "09:00")
    }

    @Test
    fun completingBeforeFixedEventDoesNotMoveTaskIntoFixedEvent() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Morning routine", "07:00", "08:00", ScheduleBlockType.MORNING_ROUTINE),
            block("Task A", "08:00", "08:30", ScheduleBlockType.TASK),
            block("Fixed", "08:45", "09:30", ScheduleBlockType.FIXED_EVENT),
            block("Task B", "09:30", "10:30", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.completeBlock(result, result.block("Task A"))

        assertBlock(updated, "Fixed", "08:45", "09:30")
        assertBlock(updated, "Task B", "09:30", "10:30")
        assertNoTaskFixedEventOverlap(updated)
    }

    @Test
    fun completingEarlyCanFitPreviouslyUnscheduledTask() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Task A", "22:00", "23:00", ScheduleBlockType.TASK),
            block("Task B", "23:00", "23:45", ScheduleBlockType.TASK),
            unscheduledTasks = listOf(task("Task C", 15)),
            warnings = listOf("\"Task C\" could not fit before the end of 2026-06-15.")
        )

        val updated = rescheduler.completeBlock(result, result.block("Task A"))

        assertFalse(updated.dayPlan.blocks.any { it.title == "Task A" })
        assertBlock(updated, "Task B", "22:00", "22:45")
        assertBlock(updated, "Task C", "22:45", "23:00")
        assertEquals(emptyList<String>(), updated.unscheduledTasks.map { it.title })
        assertFalse(updated.warnings.any { it.contains("Task C") })
    }

    @Test
    fun fixedEventsRemainUnchangedAfterComplete() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Task A", "08:00", "09:00", ScheduleBlockType.TASK),
            block("Fixed", "10:00", "11:00", ScheduleBlockType.FIXED_EVENT),
            block("Task B", "11:00", "12:00", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.completeBlock(result, result.block("Task A"))

        assertBlock(updated, "Fixed", "10:00", "11:00")
    }

    @Test
    fun wakeUpAndMorningRoutineRemainUnchangedAfterComplete() {
        val result = scheduleResult(
            block("Wake up", "07:00", "07:00", ScheduleBlockType.WAKE_UP),
            block("Morning routine", "07:00", "08:00", ScheduleBlockType.MORNING_ROUTINE),
            block("Task A", "08:00", "09:00", ScheduleBlockType.TASK),
            block("Task B", "09:00", "10:00", ScheduleBlockType.TASK)
        )

        val updated = rescheduler.completeBlock(result, result.block("Task A"))

        assertBlock(updated, "Wake up", "07:00", "07:00")
        assertBlock(updated, "Morning routine", "07:00", "08:00")
    }

    private fun scheduleResult(
        vararg blocks: ScheduleBlock,
        unscheduledTasks: List<TaskItem> = emptyList(),
        warnings: List<String> = emptyList()
    ): ScheduleResult {
        return ScheduleResult(
            dayPlan = DayPlan(
                date = date,
                wakeUpTime = dateTime("07:00"),
                blocks = blocks.toList(),
                plannedAlarms = emptyList()
            ),
            unscheduledTasks = unscheduledTasks,
            warnings = warnings
        )
    }

    private fun ScheduleResult.block(title: String): ScheduleBlock {
        return dayPlan.blocks.first { it.title == title }
    }

    private fun assertBlock(
        result: ScheduleResult,
        title: String,
        expectedStart: String,
        expectedEnd: String
    ) {
        val block = result.dayPlan.blocks.first { it.title == title }
        assertEquals(dateTime(expectedStart), block.start)
        assertEquals(dateTime(expectedEnd), block.end)
    }

    private fun block(
        title: String,
        start: String,
        end: String,
        type: ScheduleBlockType
    ): ScheduleBlock {
        return ScheduleBlock(
            title = title,
            start = dateTime(start),
            end = dateTime(end),
            type = type
        )
    }

    private fun dateTime(time: String): LocalDateTime {
        return LocalDateTime.parse("${date}T$time")
    }

    private fun task(title: String, durationMinutes: Int): TaskItem {
        return TaskItem(
            id = title,
            title = title,
            durationMinutes = durationMinutes,
            date = date
        )
    }

    private fun assertNoTaskFixedEventOverlap(result: ScheduleResult) {
        val taskBlocks = result.dayPlan.blocks.filter { it.type == ScheduleBlockType.TASK }
        val fixedEventBlocks = result.dayPlan.blocks.filter { it.type == ScheduleBlockType.FIXED_EVENT }

        taskBlocks.forEach { task ->
            fixedEventBlocks.forEach { fixedEvent ->
                assertFalse(
                    "${task.title} overlaps ${fixedEvent.title}",
                    task.start < fixedEvent.end && task.end > fixedEvent.start
                )
            }
        }
    }
}
