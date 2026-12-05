#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
光遇落石查询工具（命令行版 v2.0）
点位采用「首日星期模板法」，100%匹配实测数据

用法：
  python3 shard_query.py                  # 交互模式
  python3 shard_query.py month 2026 10    # 查询 2026年10月总览
  python3 shard_query.py day 2026 10 15   # 查询 2026年10月15日详情
"""

import sys
import calendar
from datetime import date, timedelta

WEEKDAY_CN = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]

# ============================================================
# 一、落石类型判定（公式计算）
# ============================================================

def stone_type(d: date) -> str:
    wd = d.weekday()
    if wd in (0, 3):
        return "none"
    if d.day <= 15:
        if wd == 1: return "black"
        if wd in (5, 6): return "red"
        return "none"
    else:
        if wd == 2: return "black"
        if wd in (4, 6): return "red"
        return "none"


# ============================================================
# 二、场次时间（星期几固定）
# ============================================================

SESSIONS = {
    1: [("09:08", "10:00"), ("14:08", "15:00"), ("19:08", "20:00")],
    2: [("09:08", "10:00"), ("15:08", "16:00"), ("21:08", "22:00")],
    4: [("11:08", "12:00"), ("17:08", "18:00"), ("23:08", "24:00")],
    5: [("10:08", "11:00"), ("14:08", "15:00"), ("22:08", "23:00")],
    6: [("07:08", "08:00"), ("13:08", "14:00"), ("19:08", "20:00")],
}

def sessions_of(d: date):
    wd = d.weekday()
    base = list(SESSIONS.get(wd, []))
    first_half = d.day <= 15
    if wd == 5 and first_half:        # 上半月周六 新增 19:08 场
        base.insert(2, ("19:08", "20:00"))
    elif wd == 4 and not first_half:  # 下半月周五 新增 21:08 场
        base.insert(2, ("21:08", "22:00"))
    elif wd == 6:                     # 每周日 新增 21:08 场
        base.append(("21:08", "22:00"))
    return base


# ============================================================
# 三、点位模板（首日星期法）
# 7套模板，索引0=1号，共31天；无落石存空字符串
# weekday: 0=周一 1=周二 2=周三 3=周四 4=周五 5=周六 6=周日
# ============================================================

# 模板A：1号=周一（来源：6月+2025年12月实测）
TEMPLATE_A = [
    "", "禁阁·星光沙漠",              # 1=一 2=二黑石
    "", "", "",                        # 3-5
    "暮土·四龙图",                    # 6=六红石
    "禁阁·星漠商船图",                # 7=日红石
    "", "雨林·荧光森林",              # 8=一 9=二黑石
    "", "", "",                        # 10-12
    "云野·幽光山洞",                  # 13=六红石
    "雨林·秘密花园",                  # 14=日红石
    "", "", "禁阁·星光沙漠",          # 15=一 16=二 17=三黑石
    "", "雨林·大树屋",                # 18=四 19=五红石
    "", "暮土·失落方舟",              # 20=六 21=日红石
    "", "", "雨林·密林遗迹",          # 22=一 23=二 24=三黑石
    "", "暮土·沉船图",                # 25=四 26=五红石
    "", "云野·圣岛图",                # 27=六 28=日红石
    "", "", "暮土·远古战场",          # 29=一 30=二 31=三黑石
]

# 模板B：1号=周二（来源：9月实测）
TEMPLATE_B = [
    "暮土·边陲荒漠",                  # 1=二黑石
    "", "", "",                        # 2-4
    "霞谷·圆梦村",                    # 5=六红石
    "暮土·失落方舟",                  # 6=日红石
    "", "云野·蝴蝶平原",              # 7=一 8=二黑石
    "", "", "",                        # 9-11
    "禁阁·星漠商船图",                # 12=六红石
    "云野·圣岛图",                    # 13=日红石
    "", "霞谷·滑冰场",                # 14=一 15=二黑石
    "暮土·远古战场",                  # 16=三黑石
    "", "云野·浮岛图",                # 17=四 18=五红石
    "", "霞谷·雪隐峰",                # 19=六 20=日红石
    "", "", "云野·仙乡三塔",          # 21-23
    "", "霞谷·圆梦村",                # 24-25
    "", "禁阁·星漠商船图",            # 26-27
    "", "", "霞谷·滑冰场",            # 28-30
]

# 模板C：1号=周三（来源：7月实测）
TEMPLATE_C = [
    "", "", "",                        # 1-3
    "雨林·神殿后花园",                # 4=六红石
    "霞谷·雪隐峰",                    # 5=日红石
    "", "禁阁·星光沙漠",              # 6=一 7=二黑石
    "", "", "",                        # 8-10
    "暮土·四龙图",                    # 11=六红石
    "禁阁·星漠商船图",                # 12=日红石
    "", "雨林·荧光森林",              # 13=一 14=二黑石
    "", "", "禁阁·星漠商船图",        # 15-17
    "", "雨林·秘密花园",              # 18-19
    "", "", "禁阁·星光沙漠",          # 20-22
    "", "雨林·大树屋",                # 23-24
    "", "暮土·失落方舟",              # 25-26
    "", "", "雨林·密林遗迹",          # 27-29
    "", "暮土·沉船图",                # 30-31
]

# 模板D：1号=周四（来源：10月实测）
TEMPLATE_D = [
    "", "",                            # 1-2
    "云野·幽光山洞",                  # 3=六红石
    "雨林·秘密花园",                  # 4=日红石
    "", "暮土·边陲荒漠",              # 5=一 6=二黑石
    "", "", "",                        # 7-9
    "霞谷·圆梦村",                    # 10=六红石
    "暮土·失落方舟",                  # 11=日红石
    "", "云野·蝴蝶平原",              # 12=一 13=二黑石
    "", "", "暮土·沉船图",            # 14-16
    "", "云野·圣岛图",                # 17-18
    "", "", "暮土·远古战场",          # 19-21
    "", "云野·浮岛图",                # 22-23
    "", "霞谷·雪隐峰",                # 24-25
    "", "", "云野·仙乡三塔",          # 26-28
    "", "霞谷·圆梦村",                # 29-30
]

# 模板E：1号=周五（来源：5月实测）
TEMPLATE_E = [
    "",                                # 1=五
    "禁阁·星光沙漠",                  # 2=六红石
    "云野·圣岛图",                    # 3=日红石
    "", "霞谷·滑冰场",                # 4=一 5=二黑石
    "", "", "",                        # 6-8
    "雨林·神殿后花园",                # 9=六红石
    "霞谷·雪隐峰",                    # 10=日红石
    "", "禁阁·星光沙漠",              # 11=一 12=二黑石
    "", "", "",                        # 13-15
    "", "禁阁·星光沙漠",              # 16-17
    "", "", "霞谷·滑冰场",            # 18-20
    "", "禁阁·星光沙漠",              # 21-22
    "", "雨林·秘密花园",              # 23-24
    "", "", "禁阁·星光沙漠",          # 25-27
    "", "雨林·大树屋",                # 28-29
    "", "暮土·失落方舟",              # 30-31
]

# 模板F：1号=周六（来源：8月实测）
TEMPLATE_F = [
    "暮土·四龙图",                    # 1=六红石
    "禁阁·星漠商船图",                # 2=日红石
    "", "雨林·荧光森林",              # 3=一 4=二黑石
    "", "", "",                        # 5-7
    "云野·幽光山洞",                  # 8=六红石
    "雨林·秘密花园",                  # 9=日红石
    "", "暮土·边陲荒漠",              # 10=一 11=二黑石
    "", "", "",                        # 12-14
    "霞谷·圆梦村",                    # 15=六红石
    "暮土·失落方舟",                  # 16=日红石
    "", "", "雨林·密林遗迹",          # 17-19
    "", "暮土·沉船图",                # 20-21
    "", "云野·圣岛图",                # 22-23
    "", "", "暮土·远古战场",          # 24-26
    "", "云野·浮岛图",                # 27-28
    "", "霞谷·雪隐峰",                # 29-30
    "",                                # 31
]

# 模板G：1号=周日（来源：2月/3月实测）
TEMPLATE_G = [
    "暮土·失落方舟",                  # 1=日红石
    "", "云野·蝴蝶平原",              # 2=一 3=二黑石
    "", "", "",                        # 4-6
    "禁阁·星漠商船图",                # 7=六红石
    "云野·圣岛图",                    # 8=日红石
    "", "霞谷·滑冰场",                # 9=一 10=二黑石
    "", "", "",                        # 11-13
    "雨林·神殿后花园",                # 14=六红石
    "霞谷·雪隐峰",                    # 15=日红石
    "", "", "云野·仙乡三塔",          # 16-18
    "", "霞谷·圆梦村",                # 19-20
    "", "禁阁·星漠商船图",            # 21-22
    "", "", "霞谷·滑冰场",            # 23-25
    "", "禁阁·星漠商船图",            # 26-27
    "", "雨林·秘密花园",              # 28-29
]

TEMPLATES = [TEMPLATE_A, TEMPLATE_B, TEMPLATE_C, TEMPLATE_D, TEMPLATE_E, TEMPLATE_F, TEMPLATE_G]
TEMPLATE_READY = [True, True, True, True, True, True, True]


def location_of(d: date) -> str:
    t = stone_type(d)
    if t == "none":
        return ""
    first_wd = d.replace(day=1).weekday()
    idx = d.day - 1
    if idx >= len(TEMPLATES[first_wd]):
        return ""
    loc = TEMPLATES[first_wd][idx]
    if not loc:
        return "点位待实测" if not TEMPLATE_READY[first_wd] else ""
    return loc


# ============================================================
# 四、输出
# ============================================================

TYPE_LABEL = {"red": "红石雨", "black": "黑石雨"}
TYPE_COLOR = {"red": "🔴", "black": "⚫"}


def query_day(y: int, m: int, d: int):
    dt = date(y, m, d)
    t = stone_type(dt)
    wd = WEEKDAY_CN[dt.weekday()]

    print(f"\n{'='*40}")
    print(f"  {y}年{m}月{d}日  {wd}")
    print(f"{'='*40}")

    if t == "none":
        print(f"  今日无落石")
        print()
        return

    label = TYPE_LABEL[t]
    icon = TYPE_COLOR[t]
    loc = location_of(dt)
    sessions = sessions_of(dt)

    print(f"  {icon} {label}")
    print(f"  📍 点位：{loc}")
    print()
    print(f"  场次时间：")
    for i, (s, e) in enumerate(sessions, 1):
        print(f"    第{i}场  {s} — {e}")
    print()
    print(f"  提示：每日首次参与可获得奖励，重复参与无额外收益")
    print()


def query_month(y: int, m: int):
    cal = calendar.monthcalendar(y, m)
    red_count = sum(1 for d in range(1, calendar.monthrange(y, m)[1]+1)
                    if stone_type(date(y, m, d)) == "red")
    black_count = sum(1 for d in range(1, calendar.monthrange(y, m)[1]+1)
                      if stone_type(date(y, m, d)) == "black")

    print(f"\n{'='*50}")
    print(f"  {y}年{m}月 落石总览")
    print(f"  🔴 红石雨 {red_count} 天   ⚫ 黑石雨 {black_count} 天")
    print(f"{'='*50}")

    weekdays = ["一", "二", "三", "四", "五", "六", "日"]
    print("  " + "  ".join(f"{w:>4}" for w in weekdays))
    for week in cal:
        cells = []
        for day in week:
            if day == 0:
                cells.append("    ")
            else:
                dt = date(y, m, day)
                t = stone_type(dt)
                if t == "red":
                    cells.append(f"🔴{day:2d}")
                elif t == "black":
                    cells.append(f"⚫{day:2d}")
                else:
                    cells.append(f"  {day:2d}")
        print("  " + "  ".join(cells))

    print(f"\n{'─'*50}")
    print(f"  📋 详细列表")
    print(f"{'─'*50}")

    days_in_month = calendar.monthrange(y, m)[1]
    for day in range(1, days_in_month + 1):
        dt = date(y, m, day)
        t = stone_type(dt)
        if t == "none":
            continue
        wd = WEEKDAY_CN[dt.weekday()]
        label = TYPE_LABEL[t]
        icon = TYPE_COLOR[t]
        loc = location_of(dt)
        sessions = sessions_of(dt)
        time_str = " / ".join(f"{s}" for s, _ in sessions)
        print(f"  {day:2d}日 {wd}  {icon} {label}  📍{loc}  ⏰{time_str}")

    print()


def interactive():
    today = date.today()
    print("=" * 40)
    print("  光遇落石查询工具 v2.0")
    print("=" * 40)
    print("  输入示例：")
    print("    2026-10       → 查询10月总览")
    print("    2026-10-15    → 查询10月15日详情")
    print("    today         → 查询今天")
    print("    q / quit      → 退出")
    print("-" * 40)

    while True:
        try:
            s = input("\n请输入 > ").strip()
        except (EOFError, KeyboardInterrupt):
            print("\n再见！")
            break

        if not s:
            continue
        if s.lower() in ("q", "quit", "exit"):
            print("再见！")
            break
        if s.lower() == "today":
            query_day(today.year, today.month, today.day)
            continue

        try:
            parts = s.replace("/", "-").split("-")
            if len(parts) == 2:
                y, m = int(parts[0]), int(parts[1])
                query_month(y, m)
            elif len(parts) == 3:
                y, m, d = int(parts[0]), int(parts[1]), int(parts[2])
                query_day(y, m, d)
            else:
                print("格式错误，示例：2026-10 或 2026-10-15")
        except Exception as e:
            print(f"错误：{e}")


if __name__ == "__main__":
    if len(sys.argv) == 1:
        interactive()
    elif sys.argv[1] == "month" and len(sys.argv) == 4:
        query_month(int(sys.argv[2]), int(sys.argv[3]))
    elif sys.argv[1] == "day" and len(sys.argv) == 5:
        query_day(int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]))
    else:
        print(__doc__)
        sys.exit(1)
