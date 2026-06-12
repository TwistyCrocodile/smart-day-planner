package com.example.smartdayplanner.data.local

import android.content.Context
import com.example.smartdayplanner.domain.model.ActiveDayState
import com.example.smartdayplanner.domain.model.DailySummary
import com.example.smartdayplanner.domain.model.DayPlan
import com.example.smartdayplanner.domain.model.FixedEvent
import com.example.smartdayplanner.domain.model.PlannedAlarm
import com.example.smartdayplanner.domain.model.ScheduleBlock
import com.example.smartdayplanner.domain.model.ScheduleBlockType
import com.example.smartdayplanner.domain.model.ScheduleResult
import com.example.smartdayplanner.domain.model.TaskItem
import com.example.smartdayplanner.domain.model.TaskOutcome
import com.example.smartdayplanner.domain.model.TaskOutcomeRecord
import com.example.smartdayplanner.domain.model.UserSettings
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class PlannerRepository(context: Context) {
    private val preferences = context.getSharedPreferences("planner_data", Context.MODE_PRIVATE)

    fun loadTasks(): List<TaskItem> {
        val json = preferences.getString(KEY_TASKS, "[]").orEmpty()
        return runCatching {
            JSONArray(json).toObjectList { item ->
                TaskItem(
                    id = item.getString("id"),
                    title = item.getString("title"),
                    durationMinutes = item.getInt("durationMinutes"),
                    date = item.optString("date").takeIf { it.isNotBlank() }?.let(LocalDate::parse)
                        ?: LocalDate.now()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveTasks(tasks: List<TaskItem>) {
        val array = JSONArray()
        tasks.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("durationMinutes", it.durationMinutes)
                    .put("date", it.date.toString())
            )
        }
        preferences.edit().putString(KEY_TASKS, array.toString()).apply()
    }

    fun loadFixedEvents(): List<FixedEvent> {
        val json = preferences.getString(KEY_FIXED_EVENTS, "[]").orEmpty()
        return runCatching {
            JSONArray(json).toObjectList { item ->
                FixedEvent(
                    id = item.getString("id"),
                    title = item.getString("title"),
                    dayOfWeek = DayOfWeek.valueOf(item.getString("dayOfWeek")),
                    startTime = LocalTime.parse(item.getString("startTime")),
                    endTime = LocalTime.parse(item.getString("endTime"))
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveFixedEvents(events: List<FixedEvent>) {
        val array = JSONArray()
        events.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("title", it.title)
                    .put("dayOfWeek", it.dayOfWeek.name)
                    .put("startTime", it.startTime.toString())
                    .put("endTime", it.endTime.toString())
            )
        }
        preferences.edit().putString(KEY_FIXED_EVENTS, array.toString()).apply()
    }

    fun loadSettings(): UserSettings {
        val json = preferences.getString(KEY_SETTINGS, null) ?: return UserSettings()
        return runCatching {
            val item = JSONObject(json)
            UserSettings(
                bedtime = LocalTime.parse(item.getString("bedtime")),
                sleepDurationMinutes = item.getInt("sleepDurationMinutes"),
                morningRoutineMinutes = item.getInt("morningRoutineMinutes"),
                breakDurationMinutes = item.getInt("breakDurationMinutes")
            )
        }.getOrDefault(UserSettings())
    }

    fun saveSettings(settings: UserSettings) {
        val json = JSONObject()
            .put("bedtime", settings.bedtime.toString())
            .put("sleepDurationMinutes", settings.sleepDurationMinutes)
            .put("morningRoutineMinutes", settings.morningRoutineMinutes)
            .put("breakDurationMinutes", settings.breakDurationMinutes)
        preferences.edit().putString(KEY_SETTINGS, json.toString()).apply()
    }

    fun loadActiveDayState(planningDate: LocalDate): ActiveDayState? {
        val json = preferences.getString(activeDayKey(planningDate), null) ?: return null
        return runCatching {
            val item = JSONObject(json)
            val savedDate = LocalDate.parse(item.getString("planningDate"))
            if (savedDate != planningDate) return null

            val scheduleResult = item.getJSONObject("scheduleResult").toScheduleResult()
            ActiveDayState(
                planningDate = savedDate,
                scheduleResult = scheduleResult,
                completedBlockIds = item.optJSONArray("completedBlockIds")?.toStringList()
                    ?: migrateTitlesToBlockIds(
                        titles = item.optJSONArray("completedBlockTitles")?.toStringList().orEmpty(),
                        blocks = scheduleResult.dayPlan.blocks
                    ),
                skippedBlockIds = item.optJSONArray("skippedBlockIds")?.toStringList()
                    ?: migrateTitlesToBlockIds(
                        titles = item.optJSONArray("skippedBlockTitles")?.toStringList().orEmpty(),
                        blocks = scheduleResult.dayPlan.blocks
                    ),
                taskOutcomes = item.optJSONArray("taskOutcomes")
                    ?.toObjectList { it.toTaskOutcomeRecord() }
                    .orEmpty(),
                sourceFingerprint = item.optString("sourceFingerprint", ""),
                lastUpdated = Instant.parse(item.getString("lastUpdated"))
            )
        }.getOrNull()
    }

    fun saveActiveDayState(state: ActiveDayState) {
        preferences.edit()
            .putString(activeDayKey(state.planningDate), state.toJson().toString())
            .apply()
    }

    fun clearActiveDayState(planningDate: LocalDate) {
        preferences.edit().remove(activeDayKey(planningDate)).apply()
    }

    fun saveDailySummary(summary: DailySummary) {
        val currentDates = loadSummaryDates().toMutableSet()
        currentDates.add(summary.planningDate.toString())
        preferences.edit()
            .putString(dailySummaryKey(summary.planningDate), summary.toJson().toString())
            .putString(KEY_DAILY_SUMMARY_DATES, currentDates.sortedDescending().toJsonArray().toString())
            .apply()
    }

    fun loadDailySummary(planningDate: LocalDate): DailySummary? {
        val json = preferences.getString(dailySummaryKey(planningDate), null) ?: return null
        return runCatching { JSONObject(json).toDailySummary() }.getOrNull()
    }

    fun loadDailySummaries(): List<DailySummary> {
        return loadSummaryDates()
            .mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .mapNotNull { loadDailySummary(it) }
            .sortedByDescending { it.planningDate }
    }

    private fun <T> JSONArray.toObjectList(mapper: (JSONObject) -> T): List<T> {
        return (0 until length()).map { index -> mapper(getJSONObject(index)) }
    }

    private fun ActiveDayState.toJson(): JSONObject {
        return JSONObject()
            .put("planningDate", planningDate.toString())
            .put("scheduleResult", scheduleResult.toJson())
            .put("completedBlockIds", completedBlockIds.toJsonArray())
            .put("skippedBlockIds", skippedBlockIds.toJsonArray())
            .put("taskOutcomes", taskOutcomes.toTaskOutcomeJsonArray())
            .put("sourceFingerprint", sourceFingerprint)
            .put("lastUpdated", lastUpdated.toString())
    }

    private fun DailySummary.toJson(): JSONObject {
        return JSONObject()
            .put("planningDate", planningDate.toString())
            .put("totalTaskCount", totalTaskCount)
            .put("completedTaskCount", completedTaskCount)
            .put("skippedTaskCount", skippedTaskCount)
            .put("unfinishedTaskCount", unfinishedTaskCount)
            .put("completionPercentage", completionPercentage)
            .put("plannedMinutes", plannedMinutes)
            .put("completedMinutes", completedMinutes)
            .put("completedTasks", completedTasks.toTaskOutcomeJsonArray())
            .put("skippedTasks", skippedTasks.toTaskOutcomeJsonArray())
            .put("unfinishedTasks", unfinishedTasks.toTaskOutcomeJsonArray())
            .put("generatedAt", generatedAt.toString())
    }

    private fun JSONObject.toDailySummary(): DailySummary {
        return DailySummary(
            planningDate = LocalDate.parse(getString("planningDate")),
            totalTaskCount = getInt("totalTaskCount"),
            completedTaskCount = getInt("completedTaskCount"),
            skippedTaskCount = getInt("skippedTaskCount"),
            unfinishedTaskCount = getInt("unfinishedTaskCount"),
            completionPercentage = getInt("completionPercentage"),
            plannedMinutes = getInt("plannedMinutes"),
            completedMinutes = getInt("completedMinutes"),
            completedTasks = getJSONArray("completedTasks").toObjectList { it.toTaskOutcomeRecord() },
            skippedTasks = getJSONArray("skippedTasks").toObjectList { it.toTaskOutcomeRecord() },
            unfinishedTasks = getJSONArray("unfinishedTasks").toObjectList { it.toTaskOutcomeRecord() },
            generatedAt = Instant.parse(getString("generatedAt"))
        )
    }

    private fun ScheduleResult.toJson(): JSONObject {
        return JSONObject()
            .put("dayPlan", dayPlan.toJson())
            .put("unscheduledTasks", unscheduledTasks.toTaskJsonArray())
            .put("warnings", warnings.toJsonArray())
    }

    private fun JSONObject.toScheduleResult(): ScheduleResult {
        return ScheduleResult(
            dayPlan = getJSONObject("dayPlan").toDayPlan(),
            unscheduledTasks = getJSONArray("unscheduledTasks").toObjectList { it.toTaskItem() },
            warnings = getJSONArray("warnings").toStringList()
        )
    }

    private fun DayPlan.toJson(): JSONObject {
        return JSONObject()
            .put("date", date.toString())
            .put("wakeUpTime", wakeUpTime.toString())
            .put("blocks", blocks.toScheduleBlockJsonArray())
            .put("plannedAlarms", plannedAlarms.toPlannedAlarmJsonArray())
    }

    private fun JSONObject.toDayPlan(): DayPlan {
        return DayPlan(
            date = LocalDate.parse(getString("date")),
            wakeUpTime = LocalDateTime.parse(getString("wakeUpTime")),
            blocks = getJSONArray("blocks").toObjectList { it.toScheduleBlock() },
            plannedAlarms = getJSONArray("plannedAlarms").toObjectList { it.toPlannedAlarm() }
        )
    }

    private fun ScheduleBlock.toJson(): JSONObject {
        return JSONObject()
            .put("title", title)
            .put("start", start.toString())
            .put("end", end.toString())
            .put("type", type.name)
            .put("sourceId", sourceId)
            .put("blockId", blockId)
    }

    private fun JSONObject.toScheduleBlock(): ScheduleBlock {
        val title = getString("title")
        val start = LocalDateTime.parse(getString("start"))
        val type = ScheduleBlockType.valueOf(getString("type"))
        val sourceId = optString("sourceId", title)
        return ScheduleBlock(
            title = title,
            start = start,
            end = LocalDateTime.parse(getString("end")),
            type = type,
            sourceId = sourceId,
            blockId = optString(
                "blockId",
                com.example.smartdayplanner.domain.model.ScheduleBlockIds.create(
                    sourceId = sourceId,
                    date = start.toLocalDate().toString(),
                    type = type,
                    startTime = start.toLocalTime().toString()
                )
            )
        )
    }

    private fun TaskItem.toJson(): JSONObject {
        return JSONObject()
            .put("id", id)
            .put("title", title)
            .put("durationMinutes", durationMinutes)
            .put("date", date.toString())
    }

    private fun JSONObject.toTaskItem(): TaskItem {
        return TaskItem(
            id = getString("id"),
            title = getString("title"),
            durationMinutes = getInt("durationMinutes"),
            date = LocalDate.parse(getString("date"))
        )
    }

    private fun TaskOutcomeRecord.toJson(): JSONObject {
        return JSONObject()
            .put("blockId", blockId)
            .put("title", title)
            .put("minutes", minutes)
            .put("outcome", outcome.name)
    }

    private fun JSONObject.toTaskOutcomeRecord(): TaskOutcomeRecord {
        return TaskOutcomeRecord(
            blockId = getString("blockId"),
            title = getString("title"),
            minutes = getInt("minutes"),
            outcome = TaskOutcome.valueOf(getString("outcome"))
        )
    }

    private fun PlannedAlarm.toJson(): JSONObject {
        return JSONObject()
            .put("title", title)
            .put("time", time.toString())
    }

    private fun JSONObject.toPlannedAlarm(): PlannedAlarm {
        return PlannedAlarm(
            title = getString("title"),
            time = LocalDateTime.parse(getString("time"))
        )
    }

    private fun List<ScheduleBlock>.toScheduleBlockJsonArray(): JSONArray {
        return JSONArray().also { array -> forEach { array.put(it.toJson()) } }
    }

    private fun List<TaskItem>.toTaskJsonArray(): JSONArray {
        return JSONArray().also { array -> forEach { array.put(it.toJson()) } }
    }

    private fun List<PlannedAlarm>.toPlannedAlarmJsonArray(): JSONArray {
        return JSONArray().also { array -> forEach { array.put(it.toJson()) } }
    }

    private fun List<TaskOutcomeRecord>.toTaskOutcomeJsonArray(): JSONArray {
        return JSONArray().also { array -> forEach { array.put(it.toJson()) } }
    }

    private fun List<String>.toJsonArray(): JSONArray {
        return JSONArray().also { array -> forEach { array.put(it) } }
    }

    private fun JSONArray.toStringList(): List<String> {
        return (0 until length()).map { index -> getString(index) }
    }

    private fun migrateTitlesToBlockIds(
        titles: List<String>,
        blocks: List<ScheduleBlock>
    ): List<String> {
        return titles.mapNotNull { title ->
            val matches = blocks.filter { it.title == title }
            if (matches.size == 1) matches.first().blockId else null
        }
    }

    private fun activeDayKey(planningDate: LocalDate): String {
        return "$KEY_ACTIVE_DAY_PREFIX${planningDate}"
    }

    private fun dailySummaryKey(planningDate: LocalDate): String {
        return "$KEY_DAILY_SUMMARY_PREFIX${planningDate}"
    }

    private fun loadSummaryDates(): List<String> {
        val json = preferences.getString(KEY_DAILY_SUMMARY_DATES, "[]").orEmpty()
        return runCatching { JSONArray(json).toStringList() }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY_TASKS = "tasks"
        const val KEY_FIXED_EVENTS = "fixed_events"
        const val KEY_SETTINGS = "settings"
        const val KEY_ACTIVE_DAY_PREFIX = "active_day_"
        const val KEY_DAILY_SUMMARY_PREFIX = "daily_summary_"
        const val KEY_DAILY_SUMMARY_DATES = "daily_summary_dates"
    }
}
