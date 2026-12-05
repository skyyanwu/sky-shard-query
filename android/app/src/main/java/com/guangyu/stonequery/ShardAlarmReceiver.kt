package com.guangyu.stonequery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import java.time.LocalDate

class ShardAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val today = LocalDate.now()
        val type = ShardRule.typeOf(today)
        if (type == StoneType.NONE) return

        val typeName = if (type == StoneType.RED) "红石雨" else "黑石雨"
        val location = ShardRule.locationOf(today).ifBlank { "未知位置" }
        val sessions = ShardRule.sessionsOf(today)

        if (sessions.isNotEmpty()) {
            val firstStart = sessions[0].startText()

            // 启动全屏闹钟Activity
            val alarmIntent = Intent(context, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                putExtra("type", typeName)
                putExtra("location", location)
                putExtra("time", firstStart)
            }
            context.startActivity(alarmIntent)

            // 同时发一条通知
            NotificationHelper.sendShardNotification(
                context,
                "$typeName 10分钟后开启",
                "📍 $location · 第一场 $firstStart"
            )

            // 自动续上明天的提醒，无需再打开APP
            ShardScheduler.scheduleNextDay(context)
        }
    }
}
