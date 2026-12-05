package com.guangyu.stonequery

import android.app.NotificationManager
import android.content.Context
import android.media.RingtoneManager
import android.media.Ringtone
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guangyu.stonequery.ui.theme.SkyShardTheme

class AlarmActivity : ComponentActivity() {
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 锁屏也能显示
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }

        val type = intent.getStringExtra("type") ?: "红石雨"
        val location = intent.getStringExtra("location") ?: ""
        val time = intent.getStringExtra("time") ?: ""

        startAlarm()

        setContent {
            SkyShardTheme {
                AlarmScreen(
                    type = type,
                    location = location,
                    time = time,
                    onDismiss = { dismiss() }
                )
            }
        }
    }

    private fun startAlarm() {
        // 震动
        vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(
                longArrayOf(0, 500, 500, 500, 500, 500, 500, 500, 500, 500), 0
            ))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(longArrayOf(0, 500, 500, 500, 500, 500, 500, 500, 500, 500), 0)
        }

        // 铃声
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
        ringtone = RingtoneManager.getRingtone(this, uri)
        ringtone?.play()
    }

    private fun dismiss() {
        ringtone?.stop()
        vibrator?.cancel()

        // 取消通知
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.cancel(1001)

        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        ringtone?.stop()
        vibrator?.cancel()
    }
}

@Composable
private fun AlarmScreen(
    type: String,
    location: String,
    time: String,
    onDismiss: () -> Unit
) {
    val bg = if (type == "红石雨") Color(0xFFC0392B) else Color(0xFF5D6D7E)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(text = "🔔", fontSize = 80.sp)
            Spacer(Modifier.height(24.dp))
            Text(
                text = type,
                fontSize = 40.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "10分钟后开启",
                fontSize = 20.sp,
                color = Color.White.copy(alpha = 0.9f),
            )
            Spacer(Modifier.height(32.dp))
            if (location.isNotBlank()) {
                Text(
                    text = "📍 $location",
                    fontSize = 18.sp,
                    color = Color.White,
                )
                Spacer(Modifier.height(8.dp))
            }
            if (time.isNotBlank()) {
                Text(
                    text = "第一场 $time",
                    fontSize = 16.sp,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }
            Spacer(Modifier.height(48.dp))
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = bg
                ),
                shape = RoundedCornerShape(30.dp),
                modifier = Modifier
                    .fillMaxWidth(0.7f)
                    .padding(horizontal = 40.dp)
            ) {
                Text(
                    text = "我知道了",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }
}
