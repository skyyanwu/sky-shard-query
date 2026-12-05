package com.guangyu.stonequery

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/**
 * 核心规则验证测试：
 *  - 2026-08 应 100% 匹配实测：红石 10 天、黑石 4 天
 *  - 2026-11 应 100% 匹配推算：红石 9 天、黑石 4 天
 *  - 点位基准日与 12 天循环
 *  - 周一/周四永久无落石
 */
class RuleVerifyTest {

    private fun countMonth(year: Int, month: Int): Pair<Int, Int> {
        var red = 0
        var black = 0
        val first = LocalDate.of(year, month, 1)
        for (d in 1..first.lengthOfMonth()) {
            when (ShardRule.typeOf(first.withDayOfMonth(d))) {
                StoneType.RED -> red++
                StoneType.BLACK -> black++
                StoneType.NONE -> {}
            }
        }
        return red to black
    }

    @Test
    fun `2026年8月_10红4黑_完全匹配`() {
        assertEquals(10 to 4, countMonth(2026, 8))
    }

    @Test
    fun `2026年11月_9红4黑_完全匹配`() {
        assertEquals(9 to 4, countMonth(2026, 11))
    }

    @Test
    fun `2026年11月_红石日期推算逐日核对`() {
        val expectedRed = listOf(1, 7, 8, 14, 15, 20, 22, 27, 29)
        val expectedBlack = listOf(3, 10, 18, 25)
        for (d in 1..30) {
            val t = ShardRule.typeOf(LocalDate.of(2026, 11, d))
            when {
                d in expectedRed -> assertEquals("11月${d}日应为红石", StoneType.RED, t)
                d in expectedBlack -> assertEquals("11月${d}日应为黑石", StoneType.BLACK, t)
                else -> assertEquals("11月${d}日应无落石", StoneType.NONE, t)
            }
        }
    }

    @Test
    fun `周一与周四_任何月份均无落石`() {
        val start = LocalDate.of(2024, 1, 1)
        val end = LocalDate.of(2028, 12, 31)
        var d = start
        while (!d.isAfter(end)) {
            val wd = d.dayOfWeek.value // 1=周一 ... 7=周日
            if (wd == 1 || wd == 4) {
                assertEquals("$d 周一/周四应无落石", StoneType.NONE, ShardRule.typeOf(d))
            }
            d = d.plusDays(1)
        }
    }

    @Test
    fun `红石基准日_2026-07-04_点位为雨林神殿后花园`() {
        assertEquals(StoneType.RED, ShardRule.typeOf(LocalDate.of(2026, 7, 4)))
        assertEquals("雨林·神殿后花园", ShardRule.locationOf(LocalDate.of(2026, 7, 4)))
    }

    @Test
    fun `黑石基准日_2026-07-07_点位为禁阁星光沙漠`() {
        assertEquals(StoneType.BLACK, ShardRule.typeOf(LocalDate.of(2026, 7, 7)))
        assertEquals("禁阁·星光沙漠", ShardRule.locationOf(LocalDate.of(2026, 7, 7)))
    }

    @Test
    fun `红石点位_12天一循环`() {
        // 2026-07-04(第1位) 之后第12个红石日应回到第1位
        val base = LocalDate.of(2026, 7, 4)
        val first = ShardRule.locationOf(base)
        var count = 1
        var d = base.plusDays(1)
        while (count < 12) {
            if (ShardRule.typeOf(d) == StoneType.RED) count++
            d = d.plusDays(1)
        }
        // 此时 d 是第12个红石日的下一天，再往前推一天
        d = d.minusDays(1)
        val twelfth = ShardRule.locationOf(d)
        val d2 = d.plusDays(1)
        var next = d2
        while (ShardRule.typeOf(next) != StoneType.RED) next = next.plusDays(1)
        val thirteenth = ShardRule.locationOf(next)
        assertEquals(first, thirteenth)
        // 第12个点位应等于第12位（霞谷·圆梦村）
        assertEquals("霞谷·圆梦村", twelfth)
    }

    @Test
    fun `黑石基准日之前_点位反向推算`() {
        // 2026-07-07 为第1位黑石；前一个黑石日（2026-07-03? 非黑石）应推得第12位
        // 2026-07-07 之前最近的黑石日: 7月有 7,14,22,29 均为周二/周三黑
        // 往前: 6月30日(周二,下半月无) 6月28日? 需按规则算,直接断言循环闭合
        val base = LocalDate.of(2026, 7, 7)
        val first = ShardRule.locationOf(base)
        // 往前找第11个黑石日（k=11 → 偏移 = -11 mod 12 = 1 → 表中第2项）
        var count = 1 // 1 代表 base 自身
        var d = base.minusDays(1)
        while (count < 12) {
            if (ShardRule.typeOf(d) == StoneType.BLACK) count++
            d = d.minusDays(1)
        }
        // 此时 d 已多减了一天, 回退一天得到第11个黑石日
        d = d.plusDays(1)
        assertEquals("雨林·荧光森林", ShardRule.locationOf(d))
        // 再往前一个黑石日应回到第1位（循环闭合）
        var prev = d.minusDays(1)
        while (ShardRule.typeOf(prev) != StoneType.BLACK) prev = prev.minusDays(1)
        assertEquals(first, ShardRule.locationOf(prev))
    }

    @Test
    fun `场次时间_按星期正确`() {
        // 2026-11-03 周二 → 09:08, 14:08, 19:08 三场
        val tue = ShardRule.sessionsOf(LocalDate.of(2026, 11, 3))
        assertEquals(3, tue.size)
        assertEquals("09:08", tue[0].startText())
        assertEquals("10:00", tue[0].endText())
        assertEquals("14:08", tue[1].startText())
        assertEquals("19:08", tue[2].startText())
        // 2026-11-06 周五 → 11:08, 17:08, 23:08(跨零点)
        val fri = ShardRule.sessionsOf(LocalDate.of(2026, 11, 6))
        assertEquals("11:08", fri[0].startText())
        assertEquals("17:08", fri[1].startText())
        assertEquals("23:08", fri[2].startText())
        // 周一/周四无场次
        assertEquals(0, ShardRule.sessionsOf(LocalDate.of(2026, 11, 2)).size) // 周一
        assertEquals(0, ShardRule.sessionsOf(LocalDate.of(2026, 11, 5)).size) // 周四
    }

    @Test
    fun `上下半月边界_15与16日`() {
        // 2026-11-15 周日(上半月) 红石
        assertEquals(StoneType.RED, ShardRule.typeOf(LocalDate.of(2026, 11, 15)))
        // 2026-11-16 周一 无
        assertEquals(StoneType.NONE, ShardRule.typeOf(LocalDate.of(2026, 11, 16)))
        // 2026-11-17 周二(下半月) 无
        assertEquals(StoneType.NONE, ShardRule.typeOf(LocalDate.of(2026, 11, 17)))
        // 2026-11-18 周三(下半月) 黑石
        assertEquals(StoneType.BLACK, ShardRule.typeOf(LocalDate.of(2026, 11, 18)))
    }
}
