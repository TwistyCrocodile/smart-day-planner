package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.TaskOutcome
import com.example.smartdayplanner.domain.model.TaskOutcomeRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class TaskOutcomeRecorderTest {
    private val recorder = TaskOutcomeRecorder()
    private val date = LocalDate.of(2026, 6, 15)

    @Test
    fun recordsTaskBlockOutcome() {
        val block = block("Java", "08:00", "09:30", ScheduleBlockType.TASK)

        val outcomes = recorder.record(emptyList(), block, TaskOutcome.COMPLETED)

        assertEquals(1, outcomes.size)
        assertEquals(block.blockId, outcomes.first().blockId)
        assertEquals("Java", outcomes.first().title)
        assertEquals(90, outcomes.first().minutes)
        assertEquals(TaskOutcome.COMPLETED, outcomes.first().outcome)
    }

    @Test
    fun doesNotRecordNonTaskBlocks() {
        val existing = listOf(
            TaskOutcomeRecord(
                blockId = "existing",
                title = "Existing",
                minutes = 30,
                outcome = TaskOutcome.COMPLETED
            )
        )

        ScheduleBlockType.entries
            .filterNot { it == ScheduleBlockType.TASK }
            .forEach { type ->
                val outcomes = recorder.record(
                    currentOutcomes = existing,
                    block = block(type.name, "08:00", "08:30", type),
                    outcome = TaskOutcome.SKIPPED
                )

                assertEquals(existing, outcomes)
            }
    }

    @Test
    fun replacesExistingOutcomeForSameBlock() {
        val block = block("Java", "08:00", "09:00", ScheduleBlockType.TASK)
        val completed = recorder.record(emptyList(), block, TaskOutcome.COMPLETED)

        val skipped = recorder.record(completed, block, TaskOutcome.SKIPPED)

        assertEquals(1, skipped.size)
        assertTrue(skipped.none { it.outcome == TaskOutcome.COMPLETED })
        assertEquals(TaskOutcome.SKIPPED, skipped.first().outcome)
    }

    private fun block(
        title: String,
        start: String,
        end: String,
        type: ScheduleBlockType
    ): ScheduleBlock {
        return ScheduleBlock(
            title = title,
            start = LocalDateTime.of(date, LocalTime.parse(start)),
            end = LocalDateTime.of(date, LocalTime.parse(end)),
            type = type,
            sourceId = title
        )
    }
}
