package com.guangyu.stonequery

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object ShardScheduler {

    private const val REQ_TODAY = 0
    private const val REQ_TOMORROW = 1

    /** 调度今天的提醒（提前10分钟） */
    fun scheduleNext(context: Context) {
        cancelRequest(context, REQ_TODAY)

        if (!Prefs.isNotifyEnabled(context)) return

        val today = LocalDate.now()
        val type = ShardRule.typeOf(today)
        if (type == StoneType.NONE) return

        val sessions = ShardRule.sessionsOf(today)
        if (sessions.isEmpty()) return

        // 取第一场开始时间，往前推10分钟
        val firstStart = sessions[0].start
        val remindTime = LocalDateTime.of(
            today.year, today.monthValue, today.dayOfMonth,
            firstStart.hour, firstStart.minute
        ).minusMinutes(10)

        // 如果提醒时间已经过了，就不设了
        if (remindTime.isBefore(LocalDateTime.now())) return

        setAlarm(context, remindTime, REQ_TODAY)
    }

    /** 调度明天的提醒（今天的闹钟响完后自动续上，无需打开APP） */
    fun scheduleNextDay(context: Context) {
        cancelRequest(context, REQ_TOMORROW)

        if (!Prefs.isNotifyEnabled(context)) return

        val tomorrow = LocalDate.now().plusDays(1)
        val type = ShardRule.typeOf(tomorrow)
        if (type == StoneType.NONE) return

        val sessions = ShardRule.sessionsOf(tomorrow)
        if (sessions.isEmpty()) return

        val firstStart = sessions[0].start
        val remindTime = LocalDateTime.of(
            tomorrow.year, tomorrow.monthValue, tomorrow.dayOfMonth,
            firstStart.hour, firstStart.minute
        ).minusMinutes(10)

        setAlarm(context, remindTime, REQ_TOMORROW)
    }

    private fun setAlarm(context: Context, remindTime: LocalDateTime, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ShardAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val triggerAtMillis = remindTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent
                )
            }
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent
            )
        }
    }

    fun cancelAll(context: Context) {
        cancelRequest(context, REQ_TODAY)
        cancelRequest(context, REQ_TOMORROW)
    }

    private fun cancelRequest(context: Context, requestCode: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ShardAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        alarmManager.cancel(pendingIntent)
    }
}
