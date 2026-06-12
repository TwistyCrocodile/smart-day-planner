package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.PlannedAlarm
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockIds
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import com.example.smartdayplanner.domain.model.TaskItem
import java.time.Duration
import java.time.LocalDateTime

class ScheduleRescheduler {
    fun completeBlock(
        result: ScheduleResult,
        currentBlock: ScheduleBlock
    ): ScheduleResult {
        return removeAndRebuildRemainingDay(result, currentBlock)
    }

    fun skipBlock(
        result: ScheduleResult,
        skippedBlock: ScheduleBlock
    ): ScheduleResult {
        return removeAndRebuildRemainingDay(result, skippedBlock)
    }

    fun addMinutesToCurrentBlock(
        result: ScheduleResult,
        currentBlock: ScheduleBlock,
        minutes: Long
    ): ScheduleResult {
        if (minutes <= 0 || currentBlock.type != ScheduleBlockType.TASK) {
            return result
        }

        val dayEnd = result.dayPlan.date.plusDays(1).atStartOfDay()
        val fixedBlocks = result.dayPlan.blocks
            .filter { it.type == ScheduleBlockType.FIXED_EVENT }
            .sortedBy { it.start }
        val nextFixedStart = fixedBlocks
            .filter { it.start >= currentBlock.end }
            .minOfOrNull { it.start }
        val currentLatestEnd = minOfNotNull(nextFixedStart, dayEnd)
        val requestedCurrentEnd = currentBlock.end.plusMinutes(minutes)
        val currentEnd = minOf(requestedCurrentEnd, currentLatestEnd)

        val warnings = result.warnings.toMutableList()
        if (currentEnd < requestedCurrentEnd) {
            warnings += "\"${currentBlock.title}\" could not be extended by the full ${minutes} minutes."
        }

        val updatedCurrent = currentBlock.copy(end = currentEnd)
        val futureMovable = result.dayPlan.blocks
            .filter {
                it.start >= currentBlock.end &&
                    (it.type == ScheduleBlockType.TASK || it.type == ScheduleBlockType.BREAK)
            }
            .sortedBy { it.start }
        val staticBlocks = result.dayPlan.blocks.filter {
            it.type == ScheduleBlockType.FIXED_EVENT ||
                it.type == ScheduleBlockType.WAKE_UP ||
                it.type == ScheduleBlockType.MORNING_ROUTINE ||
                it == currentBlock ||
                ((it.type == ScheduleBlockType.TASK || it.type == ScheduleBlockType.BREAK) && it.start < currentBlock.end)
        }.map {
            if (it == currentBlock) updatedCurrent else it
        }.toMutableList()

        var cursor = currentEnd
        val unscheduled = result.unscheduledTasks.toMutableList()

        futureMovable.forEach { block ->
            val durationMinutes = Duration.between(block.start, block.end).toMinutes()
            val start = moveAfterConflictingFixedEvent(
                start = cursor,
                durationMinutes = durationMinutes,
                fixedBlocks = fixedBlocks
            )
            val end = start.plusMinutes(durationMinutes)

            if (start >= dayEnd || end > dayEnd) {
                if (block.type == ScheduleBlockType.TASK) {
                    unscheduled += block.toTaskItem(result.dayPlan.date)
                    warnings += "\"${block.title}\" no longer fits after rescheduling."
                } else {
                    warnings += "A future break no longer fits after rescheduling."
                }
                cursor = dayEnd
            } else {
                staticBlocks += block.withTiming(start, end)
                cursor = end
            }
        }

        val blocks = staticBlocks.sortedWith(compareBy<ScheduleBlock> { it.start }.thenBy { it.type.ordinal })
        return result.copy(
            dayPlan = result.dayPlan.copy(
                blocks = blocks,
                plannedAlarms = blocks.toPlannedAlarms()
            ),
            unscheduledTasks = unscheduled,
            warnings = warnings
        )
    }

    private fun removeAndRebuildRemainingDay(
        result: ScheduleResult,
        removedBlock: ScheduleBlock
    ): ScheduleResult {
        if (
            removedBlock.type == ScheduleBlockType.FIXED_EVENT ||
            removedBlock.type == ScheduleBlockType.WAKE_UP ||
            removedBlock.type == ScheduleBlockType.MORNING_ROUTINE
        ) {
            return result
        }

        val dayEnd = result.dayPlan.date.plusDays(1).atStartOfDay()
        val fixedBlocks = result.dayPlan.blocks
            .filter { it.type == ScheduleBlockType.FIXED_EVENT }
            .sortedBy { it.start }
        val staticBlocks = result.dayPlan.blocks
            .filter {
                it.type == ScheduleBlockType.FIXED_EVENT ||
                    it.type == ScheduleBlockType.WAKE_UP ||
                    it.type == ScheduleBlockType.MORNING_ROUTINE ||
                    ((it.type == ScheduleBlockType.TASK || it.type == ScheduleBlockType.BREAK) && it.start < removedBlock.start)
            }
            .toMutableList()
        val futureBlocks = result.dayPlan.blocks
            .filter {
                it != removedBlock &&
                    it.start >= removedBlock.end &&
                    (it.type == ScheduleBlockType.TASK || it.type == ScheduleBlockType.BREAK)
            }
            .sortedBy { it.start }
        val retryBlocks = result.unscheduledTasks.map {
            ScheduleBlock(
                title = it.title,
                start = removedBlock.start,
                end = removedBlock.start.plusMinutes(it.durationMinutes.toLong()),
                type = ScheduleBlockType.TASK,
                sourceId = it.id
            )
        }
        val unscheduledTitles = result.unscheduledTasks.map { it.title }.toSet()
        val warnings = result.warnings
            .filterNot { warning -> unscheduledTitles.any { warning.contains(it) } }
            .toMutableList()
        val unscheduled = mutableListOf<TaskItem>()
        var cursor = removedBlock.start

        (futureBlocks + retryBlocks).forEach { block ->
            val durationMinutes = Duration.between(block.start, block.end).toMinutes()
            val start = moveAfterConflictingFixedEvent(
                start = cursor,
                durationMinutes = durationMinutes,
                fixedBlocks = fixedBlocks
            )
            val end = start.plusMinutes(durationMinutes)

            if (start >= dayEnd || end > dayEnd) {
                if (block.type == ScheduleBlockType.TASK) {
                    unscheduled += block.toTaskItem(result.dayPlan.date)
                    warnings += "\"${block.title}\" could not fit after rebuilding the active day."
                } else {
                    warnings += "A break could not fit after rebuilding the active day."
                }
                cursor = dayEnd
            } else {
                staticBlocks += block.withTiming(start, end)
                cursor = end
            }
        }

        val blocks = staticBlocks.sortedWith(compareBy<ScheduleBlock> { it.start }.thenBy { it.type.ordinal })
        return result.copy(
            dayPlan = result.dayPlan.copy(
                blocks = blocks,
                plannedAlarms = blocks.toPlannedAlarms()
            ),
            unscheduledTasks = unscheduled,
            warnings = warnings
        )
    }

    private fun moveAfterConflictingFixedEvent(
        start: LocalDateTime,
        durationMinutes: Long,
        fixedBlocks: List<ScheduleBlock>
    ): LocalDateTime {
        var proposedStart = start
        var proposedEnd = proposedStart.plusMinutes(durationMinutes)

        while (true) {
            val conflict = fixedBlocks.firstOrNull {
                proposedStart < it.end && proposedEnd > it.start
            } ?: return proposedStart

            proposedStart = conflict.end
            proposedEnd = proposedStart.plusMinutes(durationMinutes)
        }
    }

    private fun ScheduleBlock.toTaskItem(date: java.time.LocalDate): TaskItem {
        return TaskItem(
            id = sourceId,
            title = title,
            durationMinutes = Duration.between(start, end).toMinutes().toInt(),
            date = date
        )
    }

    private fun List<ScheduleBlock>.toPlannedAlarms(): List<PlannedAlarm> {
        return filter { it.type == ScheduleBlockType.WAKE_UP || it.type == ScheduleBlockType.TASK }
            .map { PlannedAlarm(title = "Alarm: ${it.title}", time = it.start) }
    }

    private fun ScheduleBlock.withTiming(start: LocalDateTime, end: LocalDateTime): ScheduleBlock {
        return copy(
            start = start,
            end = end,
            blockId = ScheduleBlockIds.create(
                sourceId = sourceId,
                date = start.toLocalDate().toString(),
                type = type,
                startTime = start.toLocalTime().toString()
            )
        )
    }

    private fun minOfNotNull(first: LocalDateTime?, second: LocalDateTime): LocalDateTime {
        return if (first == null || second < first) second else first
    }
}
