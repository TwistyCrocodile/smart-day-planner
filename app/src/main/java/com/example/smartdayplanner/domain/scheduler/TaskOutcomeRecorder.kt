package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.TaskOutcome
import com.example.smartdayplanner.domain.model.TaskOutcomeRecord
import java.time.Duration

class TaskOutcomeRecorder {
    fun record(
        currentOutcomes: List<TaskOutcomeRecord>,
        block: ScheduleBlock,
        outcome: TaskOutcome
    ): List<TaskOutcomeRecord> {
        if (block.type != ScheduleBlockType.TASK) return currentOutcomes

        val updated = TaskOutcomeRecord(
            blockId = block.blockId,
            title = block.title,
            minutes = Duration.between(block.start, block.end).toMinutes().toInt(),
            outcome = outcome
        )
        return currentOutcomes.filterNot { it.blockId == block.blockId } + updated
    }
}
