package com.example.smartdayplanner.domain.alarm

import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import java.time.LocalDateTime

class AlarmPlanBuilder {
    fun build(
        scheduleResult: ScheduleResult,
        now: LocalDateTime = LocalDateTime.now()
    ): List<AlarmCandidate> {
        return scheduleResult.dayPlan.blocks
            .filter { it.type == ScheduleBlockType.WAKE_UP || it.type == ScheduleBlockType.TASK }
            .filter { it.start > now }
            .sortedBy { it.start }
            .map { block ->
                AlarmCandidate(
                    requestCode = block.blockId.hashCode(),
                    title = block.title,
                    triggerAt = block.start
                )
            }
    }
}
