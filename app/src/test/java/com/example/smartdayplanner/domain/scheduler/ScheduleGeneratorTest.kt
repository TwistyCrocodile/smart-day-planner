package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.FixedEvent
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ScheduleGeneratorTest {
    private val generator = ScheduleGenerator()
    private val monday = LocalDate.of(2026, 6, 15)

    @Test
    fun normalScheduleGeneration() {
        val result = generator.generate(
            settings = baseSettings(),
            tasks = listOf(
                task("1", "Java", 90),
                task("2", "German", 60),
                task("3", "English", 60)
            ),
            fixedEvents = emptyList(),
            date = monday
        )

        assertEquals(emptyList<TaskItem>(), result.unscheduledTasks)
        assertEquals(emptyList<String>(), result.warnings)
        assertBlock(result.dayPlan.blocks, "Wake up", "2026-06-15T07:00", "2026-06-15T07:00")
        assertBlock(result.dayPlan.blocks, "Morning routine", "2026-06-15T07:00", "2026-06-15T08:00")
        assertBlock(result.dayPlan.blocks, "Java", "2026-06-15T08:00", "2026-06-15T09:30")
        assertBlock(result.dayPlan.blocks, "German", "2026-06-15T09:40", "2026-06-15T10:40")
        assertBlock(result.dayPlan.blocks, "English", "2026-06-15T10:50", "2026-06-15T11:50")
    }

    @Test
    fun taskOverlappingOneFixedEventMovesAfterEvent() {
        val result = generator.generate(
            settings = baseSettings(),
            tasks = listOf(task("1", "Deep work", 120)),
            fixedEvents = listOf(event("Meeting", DayOfWeek.MONDAY, "09:00", "10:00")),
            date = monday
        )

        assertEquals(emptyList<TaskItem>(), result.unscheduledTasks)
        assertBlock(result.dayPlan.blocks, "Deep work", "2026-06-15T10:00", "2026-06-15T12:00")
        assertNoTaskFixedEventOverlap(result.dayPlan.blocks)
    }

    @Test
    fun severalFixedEventsOnSameDayAreAvoided() {
        val result = generator.generate(
            settings = baseSettings(),
            tasks = listOf(
                task("1", "Task A", 120),
                task("2", "Task B", 90),
                task("3", "Task C", 90)
            ),
            fixedEvents = listOf(
                event("Fixed 1", DayOfWeek.MONDAY, "09:30", "10:00"),
                event("Fixed 2", DayOfWeek.MONDAY, "12:00", "13:00"),
                event("Fixed 3", DayOfWeek.MONDAY, "15:00", "16:00")
            ),
            date = monday
        )

        assertEquals(emptyList<TaskItem>(), result.unscheduledTasks)
        assertBlock(result.dayPlan.blocks, "Task A", "2026-06-15T10:00", "2026-06-15T12:00")
        assertBlock(result.dayPlan.blocks, "Task B", "2026-06-15T13:10", "2026-06-15T14:40")
        assertBlock(result.dayPlan.blocks, "Task C", "2026-06-15T16:00", "2026-06-15T17:30")
        assertNoTaskFixedEventOverlap(result.dayPlan.blocks)
    }

    @Test
    fun noTasksStillCreatesWakeAndRoutine() {
        val result = generator.generate(
            settings = baseSettings(),
            tasks = emptyList(),
            fixedEvents = emptyList(),
            date = monday
        )

        assertEquals(emptyList<TaskItem>(), result.unscheduledTasks)
        assertEquals(listOf("Wake up", "Morning routine"), result.dayPlan.blocks.map { it.title })
    }

    @Test
    fun taskTooLongToFitBecomesUnscheduled() {
        val tooLong = task("1", "Huge task", 600)

        val result = generator.generate(
            settings = baseSettings(),
            tasks = listOf(tooLong),
            fixedEvents = listOf(
                event("Fixed 1", DayOfWeek.MONDAY, "09:00", "10:00"),
                event("Fixed 2", DayOfWeek.MONDAY, "14:00", "15:00")
            ),
            date = monday
        )

        assertEquals(listOf(tooLong), result.unscheduledTasks)
        assertTrue(result.warnings.any { it.contains("Huge task") })
        assertFalse(result.dayPlan.blocks.any { it.title == "Huge task" })
    }

    @Test
    fun fixedEventsDoNotOverlapTasks() {
        val result = generator.generate(
            settings = baseSettings(),
            tasks = listOf(
                task("1", "Task A", 90),
                task("2", "Task B", 120),
                task("3", "Task C", 45)
            ),
            fixedEvents = listOf(
                event("Fixed 1", DayOfWeek.MONDAY, "08:30", "09:30"),
                event("Fixed 2", DayOfWeek.MONDAY, "11:00", "12:00"),
                event("Fixed 3", DayOfWeek.MONDAY, "13:00", "13:30")
            ),
            date = monday
        )

        assertEquals(emptyList<TaskItem>(), result.unscheduledTasks)
        assertNoTaskFixedEventOverlap(result.dayPlan.blocks)
    }

    @Test
    fun onlyTasksForSelectedDateAreScheduled() {
        val selectedDateTask = task("1", "Today task", 60, monday)
        val otherDateTask = task("2", "Tomorrow task", 60, monday.plusDays(1))

        val result = generator.generate(
            settings = baseSettings(),
            tasks = listOf(selectedDateTask, otherDateTask),
            fixedEvents = emptyList(),
            date = monday
        )

        assertTrue(result.dayPlan.blocks.any { it.title == "Today task" })
        assertFalse(result.dayPlan.blocks.any { it.title == "Tomorrow task" })
        assertFalse(result.unscheduledTasks.any { it.title == "Tomorrow task" })
    }

    private fun baseSettings(): UserSettings {
        return UserSettings(
            bedtime = LocalTime.of(22, 0),
            sleepDurationMinutes = 9 * 60,
            morningRoutineMinutes = 60,
            breakDurationMinutes = 10
        )
    }

    private fun task(
        id: String,
        title: String,
        durationMinutes: Int,
        date: LocalDate = monday
    ): TaskItem {
        return TaskItem(
            id = id,
            title = title,
            durationMinutes = durationMinutes,
            date = date
        )
    }

    private fun event(
        title: String,
        dayOfWeek: DayOfWeek,
        start: String,
        end: String
    ): FixedEvent {
        return FixedEvent(
            id = title,
            title = title,
            dayOfWeek = dayOfWeek,
            startTime = LocalTime.parse(start),
            endTime = LocalTime.parse(end)
        )
    }

    private fun assertBlock(
        blocks: List<ScheduleBlock>,
        title: String,
        expectedStart: String,
        expectedEnd: String
    ) {
        val block = blocks.first { it.title == title }
        assertEquals(LocalDateTime.parse(expectedStart), block.start)
        assertEquals(LocalDateTime.parse(expectedEnd), block.end)
    }

    private fun assertNoTaskFixedEventOverlap(blocks: List<ScheduleBlock>) {
        val taskBlocks = blocks.filter { it.type == ScheduleBlockType.TASK }
        val fixedEventBlocks = blocks.filter { it.type == ScheduleBlockType.FIXED_EVENT }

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
