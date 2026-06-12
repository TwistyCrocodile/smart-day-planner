package com.example.smartdayplanner.data.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import com.example.smartdayplanner.domain.alarm.AlarmCandidate
import com.example.smartdayplanner.domain.alarm.AlarmPlanBuilder
import com.example.smartdayplanner.domain.alarm.AlarmScheduleInfo
import com.example.smartdayplanner.domain.alarm.AlarmScheduler
import com.example.smartdayplanner.domain.model.ScheduleResult
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

class AndroidAlarmScheduler(
    private val context: Context,
    private val alarmPlanBuilder: AlarmPlanBuilder = AlarmPlanBuilder()
) : AlarmScheduler {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val preferences = context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun scheduleAlarms(scheduleResult: ScheduleResult): AlarmScheduleInfo {
        createNotificationChannel(context)
        cancelAllAlarms()

        val candidates = alarmPlanBuilder.build(scheduleResult)
        candidates.forEach { scheduleCandidate(it) }
        saveScheduledAlarms(candidates)

        return candidates.toInfo()
    }

    override fun cancelAllAlarms() {
        loadScheduledAlarms().forEach { candidate ->
            candidate.pendingIntent(PendingIntent.FLAG_NO_CREATE)?.let { alarmManager.cancel(it) }
        }
        preferences.edit().remove(KEY_SCHEDULED_ALARMS).apply()
    }

    override fun getScheduledAlarmInfo(): AlarmScheduleInfo {
        return loadScheduledAlarms()
            .filter { it.triggerAt > LocalDateTime.now() }
            .toInfo()
    }

    fun removeScheduledAlarm(requestCode: Int) {
        val remainingAlarms = loadScheduledAlarms().filterNot { it.requestCode == requestCode }
        saveScheduledAlarms(remainingAlarms)
    }

    fun rescheduleSavedAlarms() {
        createNotificationChannel(context)
        val futureAlarms = loadScheduledAlarms().filter { it.triggerAt > LocalDateTime.now() }
        futureAlarms.forEach { scheduleCandidate(it) }
        saveScheduledAlarms(futureAlarms)
    }

    private fun scheduleCandidate(candidate: AlarmCandidate) {
        val triggerMillis = candidate.triggerAt
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()
        val pendingIntent = candidate.pendingIntent(PendingIntent.FLAG_UPDATE_CURRENT) ?: return

        if (!exactAlarmsAvailable()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
            return
        }

        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMillis, pendingIntent)
    }

    private fun AlarmCandidate.pendingIntent(extraFlags: Int): PendingIntent? {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_ALARM_TRIGGERED
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_REQUEST_CODE, requestCode)
            putExtra(EXTRA_TRIGGER_AT, triggerAt.toString())
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or extraFlags
        )
    }

    private fun saveScheduledAlarms(candidates: List<AlarmCandidate>) {
        val array = JSONArray()
        candidates.forEach {
            array.put(
                JSONObject()
                    .put("requestCode", it.requestCode)
                    .put("title", it.title)
                    .put("triggerAt", it.triggerAt.toString())
            )
        }
        preferences.edit().putString(KEY_SCHEDULED_ALARMS, array.toString()).apply()
    }

    private fun loadScheduledAlarms(): List<AlarmCandidate> {
        val json = preferences.getString(KEY_SCHEDULED_ALARMS, "[]").orEmpty()
        return runCatching {
            val array = JSONArray(json)
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                AlarmCandidate(
                    requestCode = item.getInt("requestCode"),
                    title = item.getString("title"),
                    triggerAt = LocalDateTime.parse(item.getString("triggerAt"))
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun List<AlarmCandidate>.toInfo(): AlarmScheduleInfo {
        val futureAlarms = filter { it.triggerAt > LocalDateTime.now() }.sortedBy { it.triggerAt }
        val exactAvailable = exactAlarmsAvailable()
        return AlarmScheduleInfo(
            scheduledCount = futureAlarms.size,
            nextAlarmTime = futureAlarms.firstOrNull()?.triggerAt,
            exactAlarmsAvailable = exactAvailable,
            warning = if (exactAvailable) {
                null
            } else {
                "Exact alarms are not available. Android may delay planner alarms."
            }
        )
    }

    private fun exactAlarmsAvailable(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    companion object {
        const val ACTION_ALARM_TRIGGERED = "com.example.smartdayplanner.ALARM_TRIGGERED"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_REQUEST_CODE = "extra_request_code"
        const val EXTRA_TRIGGER_AT = "extra_trigger_at"
        const val CHANNEL_ID = "smart_day_planner_alarms"
        const val CHANNEL_NAME = "Smart Day Planner Alarms"
        private const val PREFERENCES_NAME = "planner_alarms"
        private const val KEY_SCHEDULED_ALARMS = "scheduled_alarms"

        fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

            val alarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val attributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Wake-up and task alarms for Smart Day Planner"
                setSound(alarmSound, attributes)
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }
    }
}
