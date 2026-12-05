package com.guangyu.stonequery.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import com.guangyu.stonequery.ShardRule
import com.guangyu.stonequery.StoneType
import com.guangyu.stonequery.ui.theme.BlackStone
import com.guangyu.stonequery.ui.theme.GoldDeep
import com.guangyu.stonequery.ui.theme.RedStone
import com.guangyu.stonequery.ui.theme.RedStoneDeep
import com.guangyu.stonequery.ui.theme.Sky
import com.guangyu.stonequery.ui.theme.TextSubLight
import java.time.LocalDate
import java.time.YearMonth

private val WEEK_HEADERS = listOf("一", "二", "三", "四", "五", "六", "日")

@Composable
fun CalendarScreen(
    anchorMonth: YearMonth,
    onBack: () -> Unit,
    onPickDate: (LocalDate) -> Unit,
    onOpenRules: () -> Unit,
) {
    var month by remember { mutableStateOf(anchorMonth) }
    val today = remember { LocalDate.now() }
    val redCount = remember(month) { ShardRule.redCountInMonth(month.year, month.monthValue) }
    val blackCount = remember(month) { ShardRule.blackCountInMonth(month.year, month.monthValue) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            // 顶部栏（和首页风格一致，不与状态栏重叠）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Text(
                    text = "${month.year}年 ${month.monthValue}月",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(
                        Icons.Filled.KeyboardArrowLeft,
                        contentDescription = "上个月",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(onClick = { month = month.plusMonths(1) }) {
                    Icon(
                        Icons.Filled.KeyboardArrowRight,
                        contentDescription = "下个月",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            // 当月统计
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    LegendDot(RedStone)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "红石雨 $redCount 天",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.width(24.dp))
                    LegendDot(BlackStone)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "黑石雨 $blackCount 天",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 星期表头
            Row(modifier = Modifier.fillMaxWidth()) {
                WEEK_HEADERS.forEach { w ->
                    Text(
                        text = w,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))

            // 日历网格
            val firstOffset = month.atDay(1).dayOfWeek.value - 1 // 周一=0
            val daysInMonth = month.lengthOfMonth()
            val cells = firstOffset + daysInMonth
            val rows = (cells + 6) / 7
            for (r in 0 until rows) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val dayNum = r * 7 + c - firstOffset + 1
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(3.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (dayNum in 1..daysInMonth) {
                                DayCell(
                                    date = month.atDay(dayNum),
                                    isToday = month.atDay(dayNum) == today,
                                    onClick = { onPickDate(month.atDay(dayNum)) },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // 图例
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "图例",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LegendDot(RedStone)
                        Spacer(Modifier.width(8.dp))
                        Text("红石雨", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(20.dp))
                        LegendDot(BlackStone)
                        Spacer(Modifier.width(8.dp))
                        Text("黑石雨", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.width(20.dp))
                        LegendDot(MaterialTheme.colorScheme.primaryContainer)
                        Spacer(Modifier.width(8.dp))
                        Text("无落石", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "点击任意日期可查看当日详情；周一、周四固定无落石。",
                        fontSize = 12.sp,
                        color = TextSubLight,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(onClick = onOpenRules) {
                    Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("查看规则说明", fontWeight = FontWeight.Medium)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun DayCell(date: LocalDate, isToday: Boolean, onClick: () -> Unit) {
    val type = remember(date) { ShardRule.typeOf(date) }
    val bg = when (type) {
        StoneType.RED -> RedStone
        StoneType.BLACK -> BlackStone
        StoneType.NONE -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    }
    val fg = when (type) {
        StoneType.RED, StoneType.BLACK -> Color.White
        StoneType.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg, CircleShape)
            .then(if (isToday) Modifier.border(2.dp, GoldDeep, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${date.dayOfMonth}",
            fontSize = 14.sp,
            fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.Medium,
            color = fg,
        )
    }
}

@Composable
private fun LegendDot(color: Color) {
    Box(
        modifier = Modifier
            .size(12.dp)
            .background(color, CircleShape),
    )
}
