package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.model.Birthday
import com.example.data.model.PriorityLevel
import com.example.data.model.Reminder
import com.example.data.model.RepeatMode
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

class AlarmScheduler(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun syncAllAlarms(reminders: List<Reminder>, birthdays: List<Birthday>) {
        NotificationHelper.ensureChannels(appContext)
        val cachedIds = readCachedRequestCodes()
        val activeCodes = mutableSetOf<Int>()
        val cacheArray = JSONArray()
        val now = System.currentTimeMillis()

        reminders.forEach { reminder ->
            if (reminder.id.isNotBlank() && reminder.notifyEnabled && !reminder.completed && reminder.dueAtMillis > now) {
                val requestCode = requestCodeFor("rem_${reminder.id}")
                activeCodes.add(requestCode)
                scheduleReminderAlarm(
                    requestCode = requestCode,
                    reminderId = reminder.id,
                    title = reminder.title,
                    notes = reminder.notes,
                    priority = reminder.priorityLevel(),
                    repeatMode = reminder.repeat(),
                    triggerAtMillis = reminder.dueAtMillis,
                )
                cacheArray.put(
                    JSONObject().apply {
                        put("kind", KIND_REMINDER)
                        put("requestCode", requestCode)
                        put("id", reminder.id)
                        put("title", reminder.title)
                        put("notes", reminder.notes)
                        put("priority", reminder.priority)
                        put("repeatMode", reminder.repeatMode)
                        put("triggerAtMillis", reminder.dueAtMillis)
                    }
                )
            }
        }

        birthdays.forEach { birthday ->
            if (birthday.id.isNotBlank() && birthday.notifyEnabled) {
                val triggerAtMillis = computeNextBirthdayTriggerMillis(
                    day = birthday.day,
                    month = birthday.month,
                    daysBefore = birthday.notifyDaysBefore,
                    nowMillis = now,
                )
                if (triggerAtMillis > now) {
                    val requestCode = requestCodeFor("bday_${birthday.id}")
                    activeCodes.add(requestCode)
                    scheduleBirthdayAlarm(
                        requestCode = requestCode,
                        birthdayId = birthday.id,
                        personName = birthday.personName,
                        day = birthday.day,
                        month = birthday.month,
                        daysBefore = birthday.notifyDaysBefore,
                        giftIdeas = birthday.giftIdeas,
                        triggerAtMillis = triggerAtMillis,
                    )
                    cacheArray.put(
                        JSONObject().apply {
                            put("kind", KIND_BIRTHDAY)
                            put("requestCode", requestCode)
                            put("id", birthday.id)
                            put("personName", birthday.personName)
                            put("day", birthday.day)
                            put("month", birthday.month)
                            put("daysBefore", birthday.notifyDaysBefore)
                            put("giftIdeas", birthday.giftIdeas)
                            put("triggerAtMillis", triggerAtMillis)
                        }
                    )
                }
            }
        }

        // Cancel alarms that are no longer active
        cachedIds.filter { it !in activeCodes }.forEach { staleCode ->
            cancelAlarm(staleCode)
        }

        prefs.edit().putString(KEY_ALARMS, cacheArray.toString()).apply()
    }

    fun rescheduleFromCache() {
        val raw = prefs.getString(KEY_ALARMS, null) ?: return
        val now = System.currentTimeMillis()
        try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val triggerAt = obj.optLong("triggerAtMillis", 0L)
                if (triggerAt <= now) continue
                when (obj.optString("kind")) {
                    KIND_REMINDER -> {
                        scheduleReminderAlarm(
                            requestCode = obj.getInt("requestCode"),
                            reminderId = obj.optString("id"),
                            title = obj.optString("title"),
                            notes = obj.optString("notes"),
                            priority = PriorityLevel.fromRaw(obj.optString("priority")),
                            repeatMode = RepeatMode.fromRaw(obj.optString("repeatMode")),
                            triggerAtMillis = triggerAt,
                        )
                    }
                    KIND_BIRTHDAY -> {
                        scheduleBirthdayAlarm(
                            requestCode = obj.getInt("requestCode"),
                            birthdayId = obj.optString("id"),
                            personName = obj.optString("personName"),
                            day = obj.optInt("day", 1),
                            month = obj.optInt("month", 1),
                            daysBefore = obj.optInt("daysBefore", 0),
                            giftIdeas = obj.optString("giftIdeas"),
                            triggerAtMillis = triggerAt,
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to reschedule cached alarms", e)
        }
    }

    fun scheduleReminderAlarm(
        requestCode: Int,
        reminderId: String,
        title: String,
        notes: String,
        priority: PriorityLevel,
        repeatMode: RepeatMode,
        triggerAtMillis: Long,
    ) {
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_KIND, KIND_REMINDER)
            putExtra(EXTRA_REQUEST_CODE, requestCode)
            putExtra(EXTRA_ENTITY_ID, reminderId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_NOTES, notes)
            putExtra(EXTRA_PRIORITY, priority.name)
            putExtra(EXTRA_REPEAT_MODE, repeatMode.name)
            putExtra(EXTRA_TRIGGER_MILLIS, triggerAtMillis)
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        setAlarmSafely(triggerAtMillis, pending)
    }

    fun scheduleBirthdayAlarm(
        requestCode: Int,
        birthdayId: String,
        personName: String,
        day: Int,
        month: Int,
        daysBefore: Int,
        giftIdeas: String,
        triggerAtMillis: Long,
    ) {
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_KIND, KIND_BIRTHDAY)
            putExtra(EXTRA_REQUEST_CODE, requestCode)
            putExtra(EXTRA_ENTITY_ID, birthdayId)
            putExtra(EXTRA_TITLE, personName)
            putExtra(EXTRA_NOTES, giftIdeas)
            putExtra(EXTRA_DAY, day)
            putExtra(EXTRA_MONTH, month)
            putExtra(EXTRA_DAYS_BEFORE, daysBefore)
            putExtra(EXTRA_TRIGGER_MILLIS, triggerAtMillis)
        }
        val pending = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        setAlarmSafely(triggerAtMillis, pending)
    }

    private fun setAlarmSafely(triggerAtMillis: Long, pending: PendingIntent) {
        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending,
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pending,
                )
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Exact alarm denied, falling back to inexact idle alarm", se)
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pending,
            )
        }
    }

    private fun cancelAlarm(requestCode: Int) {
        val intent = Intent(appContext, ReminderAlarmReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pending != null) {
            alarmManager.cancel(pending)
            pending.cancel()
        }
    }

    private fun readCachedRequestCodes(): Set<Int> {
        val raw = prefs.getString(KEY_ALARMS, null) ?: return emptySet()
        return try {
            val array = JSONArray(raw)
            buildSet {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    add(obj.optInt("requestCode"))
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    companion object {
        private const val TAG = "AlarmScheduler"
        private const val PREFS_NAME = "napomni_alarm_cache"
        private const val KEY_ALARMS = "scheduled_alarms_json"

        const val KIND_REMINDER = "reminder"
        const val KIND_BIRTHDAY = "birthday"

        const val EXTRA_KIND = "extra_kind"
        const val EXTRA_REQUEST_CODE = "extra_request_code"
        const val EXTRA_ENTITY_ID = "extra_entity_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_NOTES = "extra_notes"
        const val EXTRA_PRIORITY = "extra_priority"
        const val EXTRA_REPEAT_MODE = "extra_repeat_mode"
        const val EXTRA_DAY = "extra_day"
        const val EXTRA_MONTH = "extra_month"
        const val EXTRA_DAYS_BEFORE = "extra_days_before"
        const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"

        fun requestCodeFor(key: String): Int = (key.hashCode() and 0x7FFFFFFF)

        fun computeNextBirthdayTriggerMillis(
            day: Int,
            month: Int,
            daysBefore: Int,
            nowMillis: Long = System.currentTimeMillis(),
        ): Long {
            val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
            val year = nowCal.get(Calendar.YEAR)

            fun buildForYear(targetYear: Int): Long {
                val cal = Calendar.getInstance().apply {
                    clear()
                    set(Calendar.YEAR, targetYear)
                    set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
                    val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, day.coerceIn(1, maxDay))
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    add(Calendar.DAY_OF_YEAR, -daysBefore)
                }
                return cal.timeInMillis
            }

            val thisYear = buildForYear(year)
            return if (thisYear > nowMillis) thisYear else buildForYear(year + 1)
        }

        fun computeNextRepeatMillis(currentMillis: Long, repeatMode: RepeatMode): Long? {
            if (repeatMode == RepeatMode.NONE) return null
            val cal = Calendar.getInstance().apply { timeInMillis = currentMillis }
            when (repeatMode) {
                RepeatMode.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
                RepeatMode.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
                RepeatMode.MONTHLY -> cal.add(Calendar.MONTH, 1)
                RepeatMode.NONE -> return null
            }
            return cal.timeInMillis
        }
    }
}
