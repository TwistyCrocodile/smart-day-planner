package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.FixedEvent
import com.example.smartdayplanner.domain.model.PlannedAlarm
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.UserSettings
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

class ScheduleGenerator {
    fun generate(
        settings: UserSettings,
        tasks: List<TaskItem>,
        fixedEvents: List<FixedEvent>,
        date: LocalDate = LocalDate.now()
    ): ScheduleResult {
        val wakeTime = settings.bedtime.plusMinutes(settings.sleepDurationMinutes.toLong())
        val wakeDateTime = LocalDateTime.of(date, wakeTime)
        val dayEnd = date.plusDays(1).atStartOfDay()
        val fixedBlocks = fixedEvents
            .filter { it.dayOfWeek == date.dayOfWeek }
            .map {
                ScheduleBlock(
                    title = it.title,
                    start = LocalDateTime.of(date, it.startTime),
                    end = LocalDateTime.of(date, it.endTime),
                    type = ScheduleBlockType.FIXED_EVENT,
                    sourceId = it.id
                )
            }
            .sortedBy { it.start }
        val candidateTasks = tasks.filter { it.date == date }
        val unscheduledTasks = mutableListOf<TaskItem>()
        val warnings = mutableListOf<String>()

        val generatedBlocks = mutableListOf<ScheduleBlock>()
        generatedBlocks += ScheduleBlock(
            title = "Wake up",
            start = wakeDateTime,
            end = wakeDateTime,
            type = ScheduleBlockType.WAKE_UP,
            sourceId = "wake-up"
        )

        var cursor = wakeDateTime
        val routineEnd = cursor.plusMinutes(settings.morningRoutineMinutes.toLong())
        if (routineEnd > dayEnd) {
            warnings += "Morning routine runs past the end of the planning day."
        }
        generatedBlocks += ScheduleBlock(
            title = "Morning routine",
            start = cursor,
            end = routineEnd,
            type = ScheduleBlockType.MORNING_ROUTINE,
            sourceId = "morning-routine"
        )
        cursor = routineEnd

        candidateTasks.forEachIndexed { index, task ->
            val taskStart = moveAfterConflictingFixedEvent(
                start = cursor,
                end = cursor.plusMinutes(task.durationMinutes.toLong()),
                fixedBlocks = fixedBlocks
            )
            val taskEnd = taskStart.plusMinutes(task.durationMinutes.toLong())

            if (taskStart >= dayEnd || taskEnd > dayEnd) {
                unscheduledTasks += task
                warnings += "\"${task.title}\" could not fit before the end of ${date}."
                return@forEachIndexed
            }

            cursor = taskStart
            generatedBlocks += ScheduleBlock(
                title = task.title,
                start = cursor,
                end = taskEnd,
                type = ScheduleBlockType.TASK,
                sourceId = task.id
            )
            cursor = taskEnd

            if (index < candidateTasks.lastIndex && settings.breakDurationMinutes > 0) {
                val breakStart = moveAfterConflictingFixedEvent(
                    start = cursor,
                    end = cursor.plusMinutes(settings.breakDurationMinutes.toLong()),
                    fixedBlocks = fixedBlocks
                )
                val breakEnd = breakStart.plusMinutes(settings.breakDurationMinutes.toLong())
                if (breakStart >= dayEnd || breakEnd > dayEnd) {
                    warnings += "A break after \"${task.title}\" could not fit before the end of ${date}."
                    cursor = dayEnd
                    return@forEachIndexed
                }
                cursor = breakStart
                generatedBlocks += ScheduleBlock(
                    title = "Break",
                    start = cursor,
                    end = breakEnd,
                    type = ScheduleBlockType.BREAK,
                    sourceId = "break-after-${task.id}"
                )
                cursor = breakEnd
            }
        }

        val allBlocks = (generatedBlocks + fixedBlocks).sortedWith(
            compareBy<ScheduleBlock> { it.start }.thenBy { it.type.ordinal }
        )
        val plannedAlarms = allBlocks
            .filter { it.type == ScheduleBlockType.WAKE_UP || it.type == ScheduleBlockType.TASK }
            .map { PlannedAlarm(title = "Alarm: ${it.title}", time = it.start) }

        return ScheduleResult(
            dayPlan = DayPlan(
                date = date,
                wakeUpTime = wakeDateTime,
                blocks = allBlocks,
                plannedAlarms = plannedAlarms
            ),
            unscheduledTasks = unscheduledTasks,
            warnings = warnings
        )
    }

    private fun moveAfterConflictingFixedEvent(
        start: LocalDateTime,
        end: LocalDateTime,
        fixedBlocks: List<ScheduleBlock>
    ): LocalDateTime {
        var proposedStart = start
        var proposedEnd = end

        while (true) {
            val conflict = fixedBlocks.firstOrNull {
                proposedStart < it.end && proposedEnd > it.start
            } ?: return proposedStart

            proposedStart = conflict.end
            proposedEnd = proposedStart.plusMinutes(Duration.between(start, end).toMinutes())
        }
    }
}
