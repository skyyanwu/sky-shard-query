package com.guangyu.stonequery.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Switch
import com.guangyu.stonequery.Prefs
import com.guangyu.stonequery.ShardForegroundService
import com.guangyu.stonequery.ShardScheduler
import com.guangyu.stonequery.DayShardInfo
import com.guangyu.stonequery.SessionStatus
import com.guangyu.stonequery.ShardRule
import com.guangyu.stonequery.ShardSession
import com.guangyu.stonequery.StoneType
import com.guangyu.stonequery.ui.theme.BlackStone
import com.guangyu.stonequery.ui.theme.BlackStoneDeep
import com.guangyu.stonequery.ui.theme.Gold
import com.guangyu.stonequery.ui.theme.GoldDeep
import com.guangyu.stonequery.ui.theme.GoldLight
import com.guangyu.stonequery.ui.theme.RedStone
import com.guangyu.stonequery.ui.theme.RedStoneDeep
import com.guangyu.stonequery.ui.theme.Sky
import com.guangyu.stonequery.ui.theme.SkyLight
import com.guangyu.stonequery.ui.theme.TextSubLight
import com.guangyu.stonequery.ui.theme.WarmBgDark
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

private val WEEKDAY_CN = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")

internal fun weekdayCn(date: LocalDate): String = WEEKDAY_CN[date.dayOfWeek.value - 1]

internal fun dateText(date: LocalDate): String =
    "${date.year}年${date.monthValue}月${date.dayOfMonth}日"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenRules: () -> Unit,
) {
    val info = remember(selectedDate) { ShardRule.dayInfo(selectedDate) }
    val today = remember { LocalDate.now() }
    var now by remember { mutableStateOf(LocalTime.now()) }
    var showDatePicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(30_000)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { onDateSelected(today) },
                icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                text = { Text("回到今日", fontWeight = FontWeight.SemiBold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HomeTopBar(
                    selectedDate = selectedDate,
                    onClickDate = { showDatePicker = true },
                    onOpenCalendar = onOpenCalendar,
                    onOpenRules = onOpenRules,
                )
            }
            item { TypeCard(info) }
            if (info.type != StoneType.NONE) {
                items(info.sessions.size) { i ->
                    SessionCard(session = info.sessions[i], index = i + 1, now = now)
                }
                item { LocationCard(info) }
            } else {
                item { NoShardCard() }
            }
            item { NotifySettingCard() }
            item { RewardTip() }
        }
    }

    if (showDatePicker) {
        val utcMillis = selectedDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val state = rememberDatePickerState(initialSelectedDateMillis = utcMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { ms ->
                        onDateSelected(LocalDate.ofEpochDay(ms / 86_400_000L))
                    }
                    showDatePicker = false
                }) { Text("确定") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("取消") }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
private fun HomeTopBar(
    selectedDate: LocalDate,
    onClickDate: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenRules: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onClickDate),
        ) {
            Text(
                text = dateText(selectedDate),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = weekdayCn(selectedDate),
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        TextButton(onClick = onOpenCalendar) {
            Icon(
                Icons.Filled.DateRange,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
            Text("整月预览", fontWeight = FontWeight.Medium)
        }
        IconButton(onClick = onOpenRules) {
            Icon(
                Icons.Filled.Info,
                contentDescription = "规则说明",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun TypeCard(info: DayShardInfo) {
    val isRed = info.type == StoneType.RED
    val isBlack = info.type == StoneType.BLACK
    val title: String
    val sub: String
    val bg: Color
    val fg: Color = Color.White
    when {
        isRed -> {
            title = "红石雨"
            sub = "奖励：升华蜡烛"
            bg = RedStone
        }
        isBlack -> {
            title = "黑石雨"
            sub = "奖励：普通蜡烛"
            bg = BlackStone
        }
        else -> {
            title = "今日无落石"
            sub = "可以安心跑图休息"
            bg = WarmBgDark
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = sub,
                fontSize = 15.sp,
                color = fg.copy(alpha = 0.9f),
            )
        }
    }
}

@Composable
private fun SessionCard(session: ShardSession, index: Int, now: LocalTime) {
    val status = session.status(now)
    val (statusText, statusColor) = when (status) {
        SessionStatus.NOT_STARTED -> "未开始" to MaterialTheme.colorScheme.onSurfaceVariant
        SessionStatus.ONGOING -> "进行中" to GoldDeep
        SessionStatus.ENDED -> "已结束" to MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (status == SessionStatus.ONGOING)
                MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface,
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "$index",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "第 $index 场",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${session.startText()} — ${session.endText()}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = statusText,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
            )
        }
    }
}

@Composable
private fun LocationCard(info: DayShardInfo) {
    val placeholder = info.location.startsWith(ShardRule.LOCATION_PLACEHOLDER)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = SkyLight.copy(alpha = 0.35f),
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Sky.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text("📍", fontSize = 16.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = "今日落石点位",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (placeholder) "点位待实测补充（后续版本更新）" else info.location,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "点位基于实测数据整理，仅供参考",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
            }
        }
    }
}

@Composable
private fun NoShardCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "今日不刷新落石",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "周一、周四及无落石日不开启",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RewardTip() {
    Text(
        text = "提示：每日首次参与落石可获得奖励，重复参与无额外收益。\n规则基于国服现行标准，若官方调整请以最新版本为准。",
        fontSize = 12.sp,
        lineHeight = 18.sp,
        color = TextSubLight,
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
    )
}

@Composable
private fun NotifySettingCard() {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 开关1：落石提醒
        SettingSwitchCard(
            icon = "🔔",
            title = "落石提醒",
            subtitle = "红石/黑石开始前10分钟通知",
            checked = Prefs.isNotifyEnabled(androidx.compose.ui.platform.LocalContext.current),
            onCheckedChange = { context, newValue ->
                Prefs.setNotifyEnabled(context, newValue)
                if (newValue) {
                    ShardScheduler.scheduleNext(context)
                } else {
                    ShardScheduler.cancelAll(context)
                }
            }
        )

        // 开关2：通知栏常驻
        SettingSwitchCard(
            icon = "📌",
            title = "通知栏常驻",
            subtitle = "在通知栏常驻显示今日落石信息",
            checked = Prefs.isOngoingNotifyEnabled(androidx.compose.ui.platform.LocalContext.current),
            onCheckedChange = { context, newValue ->
                Prefs.setOngoingNotifyEnabled(context, newValue)
                if (newValue) {
                    ShardForegroundService.start(context)
                } else {
                    ShardForegroundService.stop(context)
                }
            }
        )

        // 开关3：隐藏后台卡片
        SettingSwitchCard(
            icon = "🙈",
            title = "隐藏后台卡片",
            subtitle = "从最近任务列表中隐藏本应用",
            checked = Prefs.isHideRecentsEnabled(androidx.compose.ui.platform.LocalContext.current),
            onCheckedChange = { context, newValue ->
                Prefs.setHideRecentsEnabled(context, newValue)
            }
        )
    }
}

@Composable
private fun SettingSwitchCard(
    icon: String,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Context, Boolean) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var enabled by remember { mutableStateOf(checked) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(Gold.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(icon, fontSize = 16.sp)
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = enabled,
                onCheckedChange = { newValue ->
                    enabled = newValue
                    onCheckedChange(context, newValue)
                }
            )
        }
    }
}
