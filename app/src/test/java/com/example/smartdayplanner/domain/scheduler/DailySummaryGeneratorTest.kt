package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.ActiveDayState
import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.TaskOutcome
import com.example.smartdayplanner.domain.model.TaskOutcomeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class DailySummaryGeneratorTest {
    private val generator = DailySummaryGenerator()
    private val date = LocalDate.of(2026, 6, 15)

    @Test
    fun calculatesCompletionPercentage() {
        val summary = generator.generate(
            state(
                blocks = listOf(
                    taskBlock("task-3", "English", "10:00", "11:00")
                ),
                outcomes = listOf(
                    outcome("task-1", "Java", 90, TaskOutcome.COMPLETED),
                    outcome("task-2", "German", 60, TaskOutcome.SKIPPED)
                )
            )
        )

        assertEquals(3, summary.totalTaskCount)
        assertEquals(1, summary.completedTaskCount)
        assertEquals(33, summary.completionPercentage)
    }

    @Test
    fun calculatesPlannedAndCompletedMinutes() {
        val summary = generator.generate(
            state(
                blocks = listOf(
                    taskBlock("task-3", "English", "10:00", "11:00")
                ),
                outcomes = listOf(
                    outcome("task-1", "Java", 90, TaskOutcome.COMPLETED),
                    outcome("task-2", "German", 60, TaskOutcome.SKIPPED)
                ),
                unscheduledTasks = listOf(task("task-4", "Math", 30))
            )
        )

        assertEquals(240, summary.plannedMinutes)
        assertEquals(90, summary.completedMinutes)
    }

    @Test
    fun generatesSummaryWithCompletedSkippedAndUnfinishedTasks() {
        val summary = generator.generate(
            state(
                blocks = listOf(
                    taskBlock("task-3", "English", "10:00", "11:00")
                ),
                outcomes = listOf(
                    outcome("task-1", "Java", 90, TaskOutcome.COMPLETED),
                    outcome("task-2", "German", 60, TaskOutcome.SKIPPED)
                ),
                unscheduledTasks = listOf(task("task-4", "Math", 30))
            )
        )

        assertEquals(listOf("Java"), summary.completedTasks.map { it.title })
        assertEquals(listOf("German"), summary.skippedTasks.map { it.title })
        assertEquals(listOf("English", "Math"), summary.unfinishedTasks.map { it.title })
        assertEquals(1, summary.completedTaskCount)
        assertEquals(1, summary.skippedTaskCount)
        assertEquals(2, summary.unfinishedTaskCount)
    }

    @Test
    fun shouldGenerateAfterLastScheduledBlockEnds() {
        val state = state(
            blocks = listOf(taskBlock("task-1", "Java", "08:00", "09:00"))
        )

        assertFalse(generator.shouldGenerate(state, LocalDateTime.of(date, LocalTime.of(8, 59))))
        assertTrue(generator.shouldGenerate(state, LocalDateTime.of(date, LocalTime.of(9, 0))))
    }

    private fun state(
        blocks: List<ScheduleBlock>,
        outcomes: List<TaskOutcomeRecord> = emptyList(),
        unscheduledTasks: List<TaskItem> = emptyList()
    ): ActiveDayState {
        return ActiveDayState(
            planningDate = date,
            scheduleResult = ScheduleResult(
                dayPlan = DayPlan(
                    date = date,
                    wakeUpTime = LocalDateTime.of(date, LocalTime.of(7, 0)),
                    blocks = blocks,
                    plannedAlarms = emptyList()
                ),
                unscheduledTasks = unscheduledTasks,
                warnings = emptyList()
            ),
            completedBlockIds = outcomes.filter { it.outcome == TaskOutcome.COMPLETED }.map { it.blockId },
            skippedBlockIds = outcomes.filter { it.outcome == TaskOutcome.SKIPPED }.map { it.blockId },
            taskOutcomes = outcomes,
            sourceFingerprint = "fingerprint",
            lastUpdated = Instant.parse("2026-06-15T00:00:00Z")
        )
    }

    private fun taskBlock(
        sourceId: String,
        title: String,
        start: String,
        end: String
    ): ScheduleBlock {
        return ScheduleBlock(
            title = title,
            start = LocalDateTime.of(date, LocalTime.parse(start)),
            end = LocalDateTime.of(date, LocalTime.parse(end)),
            type = ScheduleBlockType.TASK,
            sourceId = sourceId
        )
    }

    private fun task(id: String, title: String, minutes: Int): TaskItem {
        return TaskItem(
            id = id,
            title = title,
            durationMinutes = minutes,
            date = date
        )
    }

    private fun outcome(
        blockId: String,
        title: String,
        minutes: Int,
        outcome: TaskOutcome
    ): TaskOutcomeRecord {
        return TaskOutcomeRecord(
            blockId = blockId,
            title = title,
            minutes = minutes,
            outcome = outcome
        )
    }
}
