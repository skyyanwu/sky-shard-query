package com.guangyu.stonequery

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/**
 * 光遇国服落石核心规则（纯本地计算，无网络依赖）
 *
 * 一、落石类型判定：公式计算
 *  - 周一、周四：永久无落石
 *  - 上半月（1~15 日）：周二黑石，周六/周日红石，周三无
 *  - 下半月（16 日~月底）：周三黑石，周五/周日红石，周二/周六无
 *
 * 二、场次时间：星期几固定，每场 52 分钟（08 分开始、整点结束）
 *  - 上半月周六、下半月周五、以及每周日，额外多一场
 *
 * 三、点位：首日星期模板法（7套模板，O(1)查表）
 *  - 7套模板对应「1号是周一~周日」7种情况
 *  - 同一首日星期的月份，所有日期点位完全一致
 *  - 模板A(周一首日)、B(周二)、C(周三)、D(周四)、E(周五)、F(周六)、G(周日) 均已由实测日历校对
 */
object ShardRule {

    fun typeOf(date: LocalDate): StoneType {
        val wd = date.dayOfWeek
        if (wd == DayOfWeek.MONDAY || wd == DayOfWeek.THURSDAY) return StoneType.NONE
        return if (date.dayOfMonth <= 15) {
            when (wd) {
                DayOfWeek.TUESDAY -> StoneType.BLACK
                DayOfWeek.SATURDAY, DayOfWeek.SUNDAY -> StoneType.RED
                else -> StoneType.NONE
            }
        } else {
            when (wd) {
                DayOfWeek.WEDNESDAY -> StoneType.BLACK
                DayOfWeek.FRIDAY, DayOfWeek.SUNDAY -> StoneType.RED
                else -> StoneType.NONE
            }
        }
    }

    fun sessionsOf(date: LocalDate): List<ShardSession> {
        val firstHalf = date.dayOfMonth <= 15
        return when (date.dayOfWeek) {
            DayOfWeek.TUESDAY -> listOf(
                ShardSession(LocalTime.of(9, 8), LocalTime.of(10, 0)),
                ShardSession(LocalTime.of(14, 8), LocalTime.of(15, 0)),
                ShardSession(LocalTime.of(19, 8), LocalTime.of(20, 0)),
            )
            DayOfWeek.WEDNESDAY -> listOf(
                ShardSession(LocalTime.of(9, 8), LocalTime.of(10, 0)),
                ShardSession(LocalTime.of(15, 8), LocalTime.of(16, 0)),
                ShardSession(LocalTime.of(21, 8), LocalTime.of(22, 0)),
            )
            DayOfWeek.FRIDAY -> {
                // 下半月周五新增 21:08 场
                val base = mutableListOf(
                    ShardSession(LocalTime.of(11, 8), LocalTime.of(12, 0)),
                    ShardSession(LocalTime.of(17, 8), LocalTime.of(18, 0)),
                    ShardSession(LocalTime.of(23, 8), LocalTime.of(0, 0)),
                )
                if (!firstHalf) {
                    base.add(2, ShardSession(LocalTime.of(21, 8), LocalTime.of(22, 0)))
                }
                base
            }
            DayOfWeek.SATURDAY -> {
                // 上半月周六新增 19:08 场
                val base = mutableListOf(
                    ShardSession(LocalTime.of(10, 8), LocalTime.of(11, 0)),
                    ShardSession(LocalTime.of(14, 8), LocalTime.of(15, 0)),
                    ShardSession(LocalTime.of(22, 8), LocalTime.of(23, 0)),
                )
                if (firstHalf) {
                    base.add(2, ShardSession(LocalTime.of(19, 8), LocalTime.of(20, 0)))
                }
                base
            }
            DayOfWeek.SUNDAY -> listOf(
                ShardSession(LocalTime.of(7, 8), LocalTime.of(8, 0)),
                ShardSession(LocalTime.of(13, 8), LocalTime.of(14, 0)),
                ShardSession(LocalTime.of(19, 8), LocalTime.of(20, 0)),
                ShardSession(LocalTime.of(21, 8), LocalTime.of(22, 0)),
            )
            else -> emptyList()
        }
    }

    // ---------- 点位模板（首日星期法）----------

    // 模板A：1号=周一（6月实测）
    private val TEMPLATE_A = listOf(
        "", "禁阁·星光沙漠", "", "", "",
        "暮土·四龙图", "禁阁·星漠商船图", "", "雨林·荧光森林", "",
        "", "", "云野·幽光山洞", "雨林·秘密花园", "",
        "", "禁阁·星光沙漠", "", "雨林·大树屋", "",
        "暮土·失落方舟", "", "", "雨林·密林遗迹", "",
        "暮土·沉船图", "", "云野·圣岛图", "", "", "暮土·远古战场",
    )

    // 模板B：1号=周二（9月实测）
    private val TEMPLATE_B = listOf(
        "暮土·边陲荒漠", "", "", "", "霞谷·圆梦村",
        "暮土·失落方舟", "", "云野·蝴蝶平原", "", "", "",
        "禁阁·星漠商船图", "云野·圣岛图", "", "霞谷·滑冰场",
        "暮土·远古战场", "", "云野·浮岛图", "", "霞谷·雪隐峰",
        "", "", "云野·仙乡三塔", "", "霞谷·圆梦村",
        "", "禁阁·星漠商船图", "", "", "霞谷·滑冰场",
    )

    // 模板C：1号=周三（7月/4月实测）
    private val TEMPLATE_C = listOf(
        "", "", "", "雨林·神殿后花园", "霞谷·雪隐峰",
        "", "禁阁·星光沙漠", "", "", "",
        "暮土·四龙图", "禁阁·星漠商船图", "", "雨林·荧光森林",
        "", "", "禁阁·星漠商船图", "", "雨林·秘密花园",
        "", "", "禁阁·星光沙漠", "", "雨林·大树屋",
        "", "暮土·失落方舟", "", "", "雨林·密林遗迹",
        "", "暮土·沉船图",
    )

    // 模板D：1号=周四（1月/10月实测）
    private val TEMPLATE_D = listOf(
        "", "", "云野·幽光山洞", "雨林·秘密花园", "",
        "暮土·边陲荒漠", "", "", "", "霞谷·圆梦村",
        "暮土·失落方舟", "", "云野·蝴蝶平原", "", "",
        "暮土·沉船图", "", "云野·圣岛图", "", "",
        "暮土·远古战场", "", "云野·浮岛图", "", "霞谷·雪隐峰",
        "", "", "云野·仙乡三塔", "", "霞谷·圆梦村",
    )

    // 模板E：1号=周五（5月实测）
    private val TEMPLATE_E = listOf(
        "", "禁阁·星光沙漠", "云野·圣岛图", "", "霞谷·滑冰场",
        "", "", "", "雨林·神殿后花园", "霞谷·雪隐峰",
        "", "禁阁·星光沙漠", "", "", "",
        "", "禁阁·星光沙漠", "", "", "霞谷·滑冰场",
        "", "禁阁·星光沙漠", "", "雨林·秘密花园", "",
        "", "禁阁·星光沙漠", "", "雨林·大树屋", "",
        "暮土·失落方舟",
    )

    // 模板F：1号=周六（8月实测）
    private val TEMPLATE_F = listOf(
        "暮土·四龙图", "禁阁·星漠商船图", "", "雨林·荧光森林", "",
        "", "", "云野·幽光山洞", "雨林·秘密花园", "",
        "暮土·边陲荒漠", "", "", "", "霞谷·圆梦村",
        "暮土·失落方舟", "", "", "雨林·密林遗迹", "",
        "暮土·沉船图", "", "云野·圣岛图", "", "",
        "暮土·远古战场", "", "云野·浮岛图", "", "霞谷·雪隐峰",
        "",
    )

    // 模板G：1号=周日（2月/3月/11月实测）
    private val TEMPLATE_G = listOf(
        "暮土·失落方舟", "", "云野·蝴蝶平原", "", "", "",
        "禁阁·星漠商船图", "云野·圣岛图", "", "霞谷·滑冰场", "",
        "", "", "雨林·神殿后花园", "霞谷·雪隐峰", "",
        "", "云野·仙乡三塔", "", "霞谷·圆梦村", "",
        "禁阁·星漠商船图", "", "", "霞谷·滑冰场", "",
        "禁阁·星漠商船图", "", "雨林·秘密花园",
    )

    // 索引：0=周一 ... 6=周日
    private val TEMPLATES = listOf(TEMPLATE_A, TEMPLATE_B, TEMPLATE_C, TEMPLATE_D, TEMPLATE_E, TEMPLATE_F, TEMPLATE_G)
    private val TEMPLATE_READY = listOf(true, true, true, true, true, true, true)

    const val LOCATION_PLACEHOLDER = "点位待实测"

    fun locationOf(date: LocalDate): String {
        if (typeOf(date) == StoneType.NONE) return ""
        val firstWd = date.withDayOfMonth(1).dayOfWeek.value - 1  // 周一=0
        val idx = date.dayOfMonth - 1
        if (idx >= TEMPLATES[firstWd].size) return ""
        val loc = TEMPLATES[firstWd][idx]
        if (loc.isEmpty()) {
            return if (!TEMPLATE_READY[firstWd]) LOCATION_PLACEHOLDER else ""
        }
        return loc
    }

    fun dayInfo(date: LocalDate): DayShardInfo {
        val type = typeOf(date)
        return DayShardInfo(
            date = date,
            type = type,
            sessions = sessionsOf(date),
            location = if (type == StoneType.NONE) "" else locationOf(date),
        )
    }

    fun redCountInMonth(year: Int, month: Int): Int {
        val first = LocalDate.of(year, month, 1)
        var c = 0
        for (d in 1..first.lengthOfMonth()) {
            if (typeOf(first.withDayOfMonth(d)) == StoneType.RED) c++
        }
        return c
    }

    fun blackCountInMonth(year: Int, month: Int): Int {
        val first = LocalDate.of(year, month, 1)
        var c = 0
        for (d in 1..first.lengthOfMonth()) {
            if (typeOf(first.withDayOfMonth(d)) == StoneType.BLACK) c++
        }
        return c
    }
}
