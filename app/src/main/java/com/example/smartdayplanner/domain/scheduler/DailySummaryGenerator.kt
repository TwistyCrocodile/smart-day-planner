package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.ActiveDayState
import com.example.smartdayplanner.domain.model.DailySummary
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.TaskOutcome
import com.example.smartdayplanner.domain.model.TaskOutcomeRecord
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime

class DailySummaryGenerator {
    fun shouldGenerate(state: ActiveDayState, now: LocalDateTime): Boolean {
        val lastBlockEnd = state.scheduleResult.dayPlan.blocks.maxOfOrNull { it.end }
        return now.toLocalDate().isAfter(state.planningDate) ||
            (lastBlockEnd != null && !now.isBefore(lastBlockEnd))
    }

    fun generate(state: ActiveDayState, generatedAt: Instant = Instant.now()): DailySummary {
        val completed = state.taskOutcomes
            .filter { it.outcome == TaskOutcome.COMPLETED }
            .distinctBy { it.blockId }
        val skipped = state.taskOutcomes
            .filter { it.outcome == TaskOutcome.SKIPPED }
            .distinctBy { it.blockId }
        val finishedIds = (completed.map { it.blockId } + skipped.map { it.blockId }).toSet()

        val unfinishedScheduled = state.scheduleResult.dayPlan.blocks
            .filter { it.type == ScheduleBlockType.TASK && it.blockId !in finishedIds }
            .map { it.toOutcomeRecord(TaskOutcome.UNFINISHED) }
        val scheduledSourceIds = state.scheduleResult.dayPlan.blocks
            .filter { it.type == ScheduleBlockType.TASK }
            .map { it.sourceId }
            .toSet()
        val unfinishedUnscheduled = state.scheduleResult.unscheduledTasks
            .filter { it.id !in scheduledSourceIds }
            .map {
                TaskOutcomeRecord(
                    blockId = "unscheduled-${it.id}",
                    title = it.title,
                    minutes = it.durationMinutes,
                    outcome = TaskOutcome.UNFINISHED
                )
            }
        val unfinished = (unfinishedScheduled + unfinishedUnscheduled).distinctBy { it.blockId }

        val totalTaskCount = completed.size + skipped.size + unfinished.size
        val plannedMinutes = (completed + skipped + unfinished).sumOf { it.minutes }
        val completedMinutes = completed.sumOf { it.minutes }
        val completionPercentage = if (totalTaskCount == 0) {
            0
        } else {
            completed.size * 100 / totalTaskCount
        }

        return DailySummary(
            planningDate = state.planningDate,
            totalTaskCount = totalTaskCount,
            completedTaskCount = completed.size,
            skippedTaskCount = skipped.size,
            unfinishedTaskCount = unfinished.size,
            completionPercentage = completionPercentage,
            plannedMinutes = plannedMinutes,
            completedMinutes = completedMinutes,
            completedTasks = completed,
            skippedTasks = skipped,
            unfinishedTasks = unfinished,
            generatedAt = generatedAt
        )
    }

    private fun ScheduleBlock.toOutcomeRecord(outcome: TaskOutcome): TaskOutcomeRecord {
        return TaskOutcomeRecord(
            blockId = blockId,
            title = title,
            minutes = Duration.between(start, end).toMinutes().toInt(),
            outcome = outcome
        )
    }
}
