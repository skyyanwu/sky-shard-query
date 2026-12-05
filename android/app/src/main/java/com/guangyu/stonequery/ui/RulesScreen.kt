package com.guangyu.stonequery.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.guangyu.stonequery.ui.theme.TextSubLight

@Composable
fun RulesScreen(onBack: () -> Unit) {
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
                    text = "规则说明",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            SectionCard(title = "一、落石类型判定") {
                Bullet("周一、周四：永久无落石")
                Bullet("上半月（1~15 日）：周二为黑石雨，周六、周日为红石雨，周三无落石")
                Bullet("下半月（16 日~月底）：周三为黑石雨，周五、周日为红石雨，周二、周六无落石")
                Bullet("单日仅存在一种落石类型，全天统一")
            }

            SectionCard(title = "二、每日场次时间") {
                Text(
                    "每天固定 3 场，每场持续约 52 分钟（08 分开始、整点结束），时间仅由星期几决定：",
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(10.dp))
                SessionTable()
            }

            SectionCard(title = "三、奖励机制") {
                Bullet("红石雨：参与可获得升华蜡烛")
                Bullet("黑石雨：参与可获得普通蜡烛")
                Bullet("每日首次参与可获得奖励，重复参与无额外收益")
            }

            SectionCard(title = "四、关于本软件") {
                Bullet("本软件根据过往历史数据整理编写，基本正确")
                Bullet("若官方临时调整，请以游戏内实际为准")
                Bullet("由抖音 sky言午 制作，纯免费，不联网，无广告")
                Bullet("禁止商用，转载请注明出处")
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "光遇落石查询  v2.10.0\n规则更新时间：2026-11",
                fontSize = 12.sp,
                lineHeight = 18.sp,
                textAlign = TextAlign.Center,
                color = TextSubLight,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun Bullet(text: String) {
    Row(modifier = Modifier.padding(vertical = 3.dp)) {
        Text(
            "·  ",
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = text,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SessionTable() {
    val header = listOf("星期", "类型", "第一场", "第二场", "第三场", "第四场")
    val rows = listOf(
        listOf("周二", "黑石", "09:08", "14:08", "19:08", "—"),
        listOf("周三", "黑石", "09:08", "15:08", "21:08", "—"),
        listOf("周五", "红石", "11:08", "17:08", "21:08*", "23:08"),
        listOf("周六", "红石", "10:08", "14:08", "19:08*", "22:08"),
        listOf("周日", "红石", "07:08", "13:08", "19:08", "21:08*"),
    )
    // 标题行
    Row(modifier = Modifier.fillMaxWidth()) {
        header.forEach { h ->
            Text(
                text = h,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    rows.forEachIndexed { i, row ->
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            row.forEachIndexed { j, cell ->
                Text(
                    text = cell,
                    fontSize = 12.sp,
                    fontWeight = if (j <= 1) FontWeight.SemiBold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    Spacer(Modifier.height(8.dp))
    Text(
        "每场开始于 XX:08，结束于整点；周一、周四无落石场次。",
        fontSize = 12.sp,
        color = TextSubLight,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "* 新增场次：上半月（1~15日）周六 19:08；下半月（16日起）周五 21:08；每周日 21:08。",
        fontSize = 12.sp,
        color = TextSubLight,
    )
}
