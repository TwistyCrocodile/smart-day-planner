package com.example.smartdayplanner.domain.scheduler

import com.example.smartdayplanner.domain.model.ActiveDayState
import com.example.smartdayplanner.domain.model.FixedEvent
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.UserSettings
import java.security.MessageDigest
import java.time.LocalDate

class ActiveDayValidator {
    fun fingerprint(
        planningDate: LocalDate,
        tasks: List<TaskItem>,
        fixedEvents: List<FixedEvent>,
        settings: UserSettings
    ): String {
        val source = buildString {
            append("date=").append(planningDate).append('\n')
            append("settings=")
            append(settings.bedtime).append('|')
            append(settings.sleepDurationMinutes).append('|')
            append(settings.morningRoutineMinutes).append('|')
            append(settings.breakDurationMinutes).append('\n')

            append("tasks\n")
            tasks
                .filter { it.date == planningDate }
                .sortedWith(compareBy<TaskItem> { it.id }.thenBy { it.title })
                .forEach {
                    append(it.id).append('|')
                    append(it.title).append('|')
                    append(it.durationMinutes).append('|')
                    append(it.date).append('\n')
                }

            append("fixedEvents\n")
            fixedEvents
                .sortedWith(compareBy<FixedEvent> { it.dayOfWeek.value }.thenBy { it.startTime }.thenBy { it.id })
                .forEach {
                    append(it.id).append('|')
                    append(it.title).append('|')
                    append(it.dayOfWeek.name).append('|')
                    append(it.startTime).append('|')
                    append(it.endTime).append('\n')
                }
        }

        return source.sha256()
    }

    fun isValid(
        state: ActiveDayState,
        currentFingerprint: String
    ): Boolean {
        return state.sourceFingerprint == currentFingerprint
    }

    private fun String.sha256(): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(toByteArray())
        return bytes.joinToString(separator = "") { "%02x".format(it) }
    }
}
