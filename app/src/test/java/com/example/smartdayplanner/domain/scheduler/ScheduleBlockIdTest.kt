package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class ScheduleBlockIdTest {
    private val date = LocalDate.of(2026, 6, 15)
    private val generator = ScheduleGenerator()

    @Test
    fun duplicateTaskTitlesStillHaveUniqueBlockIds() {
        val result = generator.generate(
            settings = settings(),
            tasks = listOf(
                task("task-1", "Java", 30),
                task("task-2", "Java", 30),
                task("task-3", "Java", 30)
            ),
            fixedEvents = emptyList(),
            date = date
        )

        val javaBlocks = result.dayPlan.blocks.filter { it.title == "Java" }

        assertEquals(3, javaBlocks.size)
        assertEquals(3, javaBlocks.map { it.blockId }.toSet().size)
        assertEquals(listOf("task-1", "task-2", "task-3"), javaBlocks.map { it.sourceId })
    }

    @Test
    fun blockIdsRemainStableAcrossRegeneratedSchedules() {
        val tasks = listOf(
            task("task-1", "Java", 30),
            task("task-2", "German", 30)
        )

        val first = generator.generate(settings(), tasks, emptyList(), date)
        val second = generator.generate(settings(), tasks, emptyList(), date)

        assertEquals(
            first.dayPlan.blocks.map { it.title to it.blockId },
            second.dayPlan.blocks.map { it.title to it.blockId }
        )
    }

    @Test
    fun blockIdChangesWhenStartTimeChanges() {
        val task = task("task-1", "Java", 30)
        val first = generator.generate(
            settings = settings().copy(morningRoutineMinutes = 30),
            tasks = listOf(task),
            fixedEvents = emptyList(),
            date = date
        ).dayPlan.blocks.first { it.type == ScheduleBlockType.TASK }
        val second = generator.generate(
            settings = settings().copy(morningRoutineMinutes = 60),
            tasks = listOf(task),
            fixedEvents = emptyList(),
            date = date
        ).dayPlan.blocks.first { it.type == ScheduleBlockType.TASK }

        assertNotEquals(first.start, second.start)
        assertNotEquals(first.blockId, second.blockId)
    }

    @Test
    fun completedAndSkippedTrackingUsesBlockIds() {
        val result = generator.generate(
            settings = settings(),
            tasks = listOf(
                task("task-1", "Java", 30),
                task("task-2", "Java", 30)
            ),
            fixedEvents = emptyList(),
            date = date
        )
        val javaBlocks = result.dayPlan.blocks.filter { it.title == "Java" }

        val completedBlockIds = listOf(javaBlocks.first().blockId)
        val skippedBlockIds = listOf(javaBlocks.last().blockId)

        assertTrue(completedBlockIds.single() != skippedBlockIds.single())
        assertEquals("task-1", javaBlocks.first { it.blockId == completedBlockIds.single() }.sourceId)
        assertEquals("task-2", javaBlocks.first { it.blockId == skippedBlockIds.single() }.sourceId)
    }

    private fun task(id: String, title: String, durationMinutes: Int): TaskItem {
        return TaskItem(
            id = id,
            title = title,
            durationMinutes = durationMinutes,
            date = date
        )
    }

    private fun settings(): UserSettings {
        return UserSettings(
            bedtime = LocalTime.of(22, 0),
            sleepDurationMinutes = 9 * 60,
            morningRoutineMinutes = 60,
            breakDurationMinutes = 10
        )
    }
}
