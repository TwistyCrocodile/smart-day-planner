package com.example.smartdayplanner.presentation.screens

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val dateFormatter = DateTimeFormatter.ISO_DATE

fun LocalTime.asTimeText(): String = format(timeFormatter)

fun LocalDateTime.asTimeText(): String = toLocalTime().format(timeFormatter)

fun LocalDate.asDateText(): String = format(dateFormatter)

fun LocalDateTime.asDateTimeText(): String = format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))

fun DayOfWeek.displayName(): String {
    return name.lowercase().replaceFirstChar { it.uppercase() }
}

fun parseTimeOrNull(value: String): LocalTime? {
    return runCatching { LocalTime.parse(value.trim()) }.getOrNull()
}

fun parseDateOrNull(value: String): LocalDate? {
    return runCatching { LocalDate.parse(value.trim()) }.getOrNull()
}

fun parsePositiveInt(value: String): Int? {
    return value.trim().toIntOrNull()?.takeIf { it > 0 }
}

fun parseNonNegativeInt(value: String): Int? {
    return value.trim().toIntOrNull()?.takeIf { it >= 0 }
}
