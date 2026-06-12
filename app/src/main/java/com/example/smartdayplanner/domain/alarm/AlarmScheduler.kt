package com.example.smartdayplanner.domain.alarm

import com.example.smartdayplanner.domain.model.ScheduleResult
import java.time.LocalDateTime

interface AlarmScheduler {
    fun scheduleAlarms(scheduleResult: ScheduleResult): AlarmScheduleInfo
    fun cancelAllAlarms()
    fun getScheduledAlarmInfo(): AlarmScheduleInfo
}

data class AlarmScheduleInfo(
    val scheduledCount: Int = 0,
    val nextAlarmTime: LocalDateTime? = null,
    val exactAlarmsAvailable: Boolean = true,
    val warning: String? = null
)
