package com.guangyu.stonequery

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import java.time.LocalDate

/**
 * 常驻通知前台服务
 * 在通知栏常驻显示今日落石信息（不可滑动删除）
 *
 * 自动更新机制：
 *  - 监听系统时间/日期/时区变化广播，改完立即刷新
 *  - 每分钟 TIME_TICK 兜底检查，防止个别 ROM 不广播
 *  - 被系统杀死后 START_STICKY 自动重启
 */
class ShardForegroundService : Service() {

    companion object {
        private const val CHANNEL_ID = "shard_ongoing"
        private const val NOTIFICATION_ID = 2001
        private const val CHECK_INTERVAL_MS = 60_000L

        fun start(context: Context) {
            val intent = Intent(context, ShardForegroundService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ShardForegroundService::class.java))
        }
    }

    /** 上次通知对应的日期，日期变化才刷新 */
    private var lastNotifiedDate: LocalDate? = null

    /** 应用内自轮询（不依赖系统广播，后台/锁屏也可靠） */
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val checkTask = object : Runnable {
        override fun run() {
            refreshIfDateChanged()
            handler.postDelayed(this, CHECK_INTERVAL_MS)
        }
    }

    /** 系统时间/日期/时区变化广播（能收到时即时刷新，收不到时轮询兜底） */
    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshIfDateChanged()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_TIME_TICK)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(timeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(timeReceiver, filter)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        // 初始化记录今天的日期
        lastNotifiedDate = LocalDate.now()
        // 启动进程内轮询：立即跑一次，之后每60秒检查
        handler.removeCallbacks(checkTask)
        handler.post(checkTask)
        // 被杀后自动重启，保持常驻
        return START_STICKY
    }

    /** 日期变化时才刷新通知和闹钟 */
    private fun refreshIfDateChanged() {
        val today = LocalDate.now()
        if (lastNotifiedDate == today) return
        lastNotifiedDate = today

        // 刷新常驻通知
        updateNotification()
        // 重新调度今天的提醒
        if (Prefs.isNotifyEnabled(this)) {
            ShardScheduler.scheduleNext(this)
        }
    }

    /** 刷新常驻通知内容 */
    private fun updateNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val today = LocalDate.now()
        val type = ShardRule.typeOf(today)

        val (title, content) = when (type) {
            StoneType.RED -> {
                val location = ShardRule.locationOf(today).ifBlank { "未知位置" }
                val times = ShardRule.sessionsOf(today).joinToString(" / ") { it.startText() }
                "🔴 今日红石雨" to "$location · $times"
            }
            StoneType.BLACK -> {
                val location = ShardRule.locationOf(today).ifBlank { "未知位置" }
                val times = ShardRule.sessionsOf(today).joinToString(" / ") { it.startText() }
                "⚫ 今日黑石雨" to "$location · $times"
            }
            else -> "今日无落石" to "可以安心跑图休息"
        }

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(content)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)          // 常驻，不可滑动删除
            .setOnlyAlertOnce(true)    // 只在第一次提醒，之后静默更新
            .setContentIntent(pendingIntent)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "落石常驻信息",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "通知栏常驻显示今日落石信息"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(checkTask)
        runCatching { unregisterReceiver(timeReceiver) }
        super.onDestroy()
        // 如果用户还开着常驻开关但服务被系统销毁，重启
        if (Prefs.isOngoingNotifyEnabled(this)) {
            start(this)
        }
    }
}
