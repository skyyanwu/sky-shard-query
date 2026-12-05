package com.guangyu.stonequery

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            // 开机后恢复常驻通知
            if (Prefs.isOngoingNotifyEnabled(context)) {
                ShardForegroundService.start(context)
            }
            // 开机后恢复定时提醒
            if (Prefs.isNotifyEnabled(context)) {
                ShardScheduler.scheduleNext(context)
            }
        }
    }
}
