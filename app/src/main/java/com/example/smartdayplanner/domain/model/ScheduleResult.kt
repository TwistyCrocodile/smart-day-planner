package com.example.smartdayplanner.domain.model

data class ScheduleResult(
    val dayPlan: DayPlan,
    val unscheduledTasks: List<TaskItem>,
    val warnings: List<String>
)
