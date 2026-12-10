package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.model.PriorityLevel
import com.example.data.model.RepeatMode

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val kind = intent.getStringExtra(AlarmScheduler.EXTRA_KIND) ?: return
        val requestCode = intent.getIntExtra(AlarmScheduler.EXTRA_REQUEST_CODE, 1001)
        val entityId = intent.getStringExtra(AlarmScheduler.EXTRA_ENTITY_ID).orEmpty()
        val title = intent.getStringExtra(AlarmScheduler.EXTRA_TITLE).orEmpty()
        val notes = intent.getStringExtra(AlarmScheduler.EXTRA_NOTES).orEmpty()
        val triggerMillis = intent.getLongExtra(AlarmScheduler.EXTRA_TRIGGER_MILLIS, System.currentTimeMillis())

        when (kind) {
            AlarmScheduler.KIND_REMINDER -> {
                val priority = PriorityLevel.fromRaw(intent.getStringExtra(AlarmScheduler.EXTRA_PRIORITY))
                val repeatMode = RepeatMode.fromRaw(intent.getStringExtra(AlarmScheduler.EXTRA_REPEAT_MODE))
                NotificationHelper.showReminderNotification(
                    context = context,
                    notificationId = requestCode,
                    title = title,
                    notes = notes,
                    priority = priority,
                )
                val nextTrigger = AlarmScheduler.computeNextRepeatMillis(triggerMillis, repeatMode)
                if (nextTrigger != null && nextTrigger > System.currentTimeMillis()) {
                    AlarmScheduler(context).scheduleReminderAlarm(
                        requestCode = requestCode,
                        reminderId = entityId,
                        title = title,
                        notes = notes,
                        priority = priority,
                        repeatMode = repeatMode,
                        triggerAtMillis = nextTrigger,
                    )
                }
            }
            AlarmScheduler.KIND_BIRTHDAY -> {
                val day = intent.getIntExtra(AlarmScheduler.EXTRA_DAY, 1)
                val month = intent.getIntExtra(AlarmScheduler.EXTRA_MONTH, 1)
                val daysBefore = intent.getIntExtra(AlarmScheduler.EXTRA_DAYS_BEFORE, 0)
                NotificationHelper.showBirthdayNotification(
                    context = context,
                    notificationId = requestCode,
                    personName = title,
                    daysBefore = daysBefore,
                    giftIdeas = notes,
                )
                val nextYearTrigger = AlarmScheduler.computeNextBirthdayTriggerMillis(
                    day = day,
                    month = month,
                    daysBefore = daysBefore,
                    nowMillis = System.currentTimeMillis() + 60_000L,
                )
                AlarmScheduler(context).scheduleBirthdayAlarm(
                    requestCode = requestCode,
                    birthdayId = entityId,
                    personName = title,
                    day = day,
                    month = month,
                    daysBefore = daysBefore,
                    giftIdeas = notes,
                    triggerAtMillis = nextYearTrigger,
                )
            }
        }
    }
}
