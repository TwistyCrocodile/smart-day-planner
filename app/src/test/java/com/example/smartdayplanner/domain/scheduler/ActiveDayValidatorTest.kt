package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.ActiveDayState
import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.FixedEvent
import com.example.smartdayplanner.domain.model.ScheduleResult
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.UserSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class ActiveDayValidatorTest {
    private val validator = ActiveDayValidator()
    private val date = LocalDate.of(2026, 6, 15)

    @Test
    fun unchangedDataStateIsValid() {
        val tasks = listOf(task("1", "Java", 90))
        val fixedEvents = listOf(event("Class", "14:00", "15:00"))
        val settings = settings()
        val fingerprint = validator.fingerprint(date, tasks, fixedEvents, settings)
        val state = activeDayState(fingerprint)

        assertTrue(validator.isValid(state, validator.fingerprint(date, tasks, fixedEvents, settings)))
    }

    @Test
    fun taskChangedStateIsInvalid() {
        val oldTasks = listOf(task("1", "Java", 90))
        val newTasks = listOf(task("1", "Java", 120))
        val fixedEvents = listOf(event("Class", "14:00", "15:00"))
        val settings = settings()
        val state = activeDayState(validator.fingerprint(date, oldTasks, fixedEvents, settings))

        assertFalse(validator.isValid(state, validator.fingerprint(date, newTasks, fixedEvents, settings)))
    }

    @Test
    fun fixedEventChangedStateIsInvalid() {
        val tasks = listOf(task("1", "Java", 90))
        val oldEvents = listOf(event("Class", "14:00", "15:00"))
        val newEvents = listOf(event("Class", "15:00", "16:00"))
        val settings = settings()
        val state = activeDayState(validator.fingerprint(date, tasks, oldEvents, settings))

        assertFalse(validator.isValid(state, validator.fingerprint(date, tasks, newEvents, settings)))
    }

    @Test
    fun settingsChangedStateIsInvalid() {
        val tasks = listOf(task("1", "Java", 90))
        val fixedEvents = listOf(event("Class", "14:00", "15:00"))
        val oldSettings = settings()
        val newSettings = settings().copy(breakDurationMinutes = 20)
        val state = activeDayState(validator.fingerprint(date, tasks, fixedEvents, oldSettings))

        assertFalse(validator.isValid(state, validator.fingerprint(date, tasks, fixedEvents, newSettings)))
    }

    private fun activeDayState(fingerprint: String): ActiveDayState {
        return ActiveDayState(
            planningDate = date,
            scheduleResult = ScheduleResult(
                dayPlan = DayPlan(
                    date = date,
                    wakeUpTime = LocalDateTime.of(date, LocalTime.of(7, 0)),
                    blocks = emptyList(),
                    plannedAlarms = emptyList()
                ),
                unscheduledTasks = emptyList(),
                warnings = emptyList()
            ),
            completedBlockIds = emptyList(),
            skippedBlockIds = emptyList(),
            sourceFingerprint = fingerprint,
            lastUpdated = Instant.parse("2026-06-15T00:00:00Z")
        )
    }

    private fun task(id: String, title: String, durationMinutes: Int): TaskItem {
        return TaskItem(
            id = id,
            title = title,
            durationMinutes = durationMinutes,
            date = date
        )
    }

    private fun event(title: String, start: String, end: String): FixedEvent {
        return FixedEvent(
            id = title,
            title = title,
            dayOfWeek = DayOfWeek.MONDAY,
            startTime = LocalTime.parse(start),
            endTime = LocalTime.parse(end)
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
