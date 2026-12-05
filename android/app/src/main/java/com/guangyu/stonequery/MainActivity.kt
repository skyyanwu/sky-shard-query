package com.guangyu.stonequery

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.guangyu.stonequery.ui.AppRoot
import com.guangyu.stonequery.ui.theme.SkyShardTheme
import java.time.LocalDate

class MainActivity : ComponentActivity() {

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // 创建通知渠道
        NotificationHelper.createChannel(this)

        // 请求通知权限（Android 13+）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        // 启动时检查今天有没有落石，有就发个通知提示
        checkTodayShard()

        // 如果用户开了通知开关，调度下一次提醒
        ShardScheduler.scheduleNext(this)

        // 如果开了常驻通知开关，恢复前台服务
        if (Prefs.isOngoingNotifyEnabled(this)) {
            ShardForegroundService.start(this)
        }

        setContent {
            SkyShardTheme {
                AppRoot()
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // 开了"隐藏后台卡片"时，离开应用就从最近任务移除
        if (Prefs.isHideRecentsEnabled(this)) {
            finishAndRemoveTask()
        }
    }

    private fun checkTodayShard() {
        val today = LocalDate.now()
        val type = ShardRule.typeOf(today)

        if (type != StoneType.NONE) {
            val typeName = if (type == StoneType.RED) "红石雨" else "黑石雨"
            val location = ShardRule.locationOf(today).ifBlank { "未知位置" }
            NotificationHelper.sendShardNotification(
                this,
                "今天有$typeName",
                "📍 $location · 点击查看场次时间"
            )
        }
    }
}
