#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
光遇落石 QQ机器人 API 接口
启动后提供 HTTP 接口，QQ机器人直接请求 JSON 数据

启动：python3 shard_bot_api.py
默认端口 8899

接口：
  GET /api/today    → 今天的落石信息
  GET /api/month    → 本月所有落石
  GET /api/next     → 距离最近的落石（从今天开始往后找）
  GET /api/query?date=2026-11-25  → 指定日期查询
"""

import json
import calendar
from datetime import date, datetime, timedelta
from http.server import HTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse, parse_qs

# ============================================================
# 规则逻辑（和其他版本完全一致）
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


TEMPLATE_A = [
    "", "禁阁·星光沙漠", "", "", "",
    "暮土·四龙图", "禁阁·星漠商船图", "", "雨林·荧光森林", "",
    "", "", "云野·幽光山洞", "雨林·秘密花园", "",
    "", "禁阁·星光沙漠", "", "雨林·大树屋", "",
    "暮土·失落方舟", "", "", "雨林·密林遗迹", "",
    "暮土·沉船图", "", "云野·圣岛图", "", "", "暮土·远古战场",
]
TEMPLATE_B = [
    "暮土·边陲荒漠", "", "", "", "霞谷·圆梦村",
    "暮土·失落方舟", "", "云野·蝴蝶平原", "", "", "",
    "禁阁·星漠商船图", "云野·圣岛图", "", "霞谷·滑冰场",
    "暮土·远古战场", "", "云野·浮岛图", "", "霞谷·雪隐峰",
    "", "", "云野·仙乡三塔", "", "霞谷·圆梦村",
    "", "禁阁·星漠商船图", "", "", "霞谷·滑冰场",
]
TEMPLATE_C = [
    "", "", "", "雨林·神殿后花园", "霞谷·雪隐峰",
    "", "禁阁·星光沙漠", "", "", "",
    "暮土·四龙图", "禁阁·星漠商船图", "", "雨林·荧光森林",
    "", "", "禁阁·星漠商船图", "", "雨林·秘密花园",
    "", "", "禁阁·星光沙漠", "", "雨林·大树屋",
    "", "暮土·失落方舟", "", "", "雨林·密林遗迹",
    "", "暮土·沉船图",
]
TEMPLATE_D = [
    "", "", "云野·幽光山洞", "雨林·秘密花园", "",
    "暮土·边陲荒漠", "", "", "", "霞谷·圆梦村",
    "暮土·失落方舟", "", "云野·蝴蝶平原", "", "",
    "暮土·沉船图", "", "云野·圣岛图", "", "",
    "暮土·远古战场", "", "云野·浮岛图", "", "霞谷·雪隐峰",
    "", "", "云野·仙乡三塔", "", "霞谷·圆梦村",
]
TEMPLATE_E = [
    "", "禁阁·星光沙漠", "云野·圣岛图", "", "霞谷·滑冰场",
    "", "", "", "雨林·神殿后花园", "霞谷·雪隐峰",
    "", "禁阁·星光沙漠", "", "", "",
    "", "禁阁·星光沙漠", "", "", "霞谷·滑冰场",
    "", "禁阁·星光沙漠", "", "雨林·秘密花园", "",
    "", "禁阁·星光沙漠", "", "雨林·大树屋", "",
    "暮土·失落方舟",
]
TEMPLATE_F = [
    "暮土·四龙图", "禁阁·星漠商船图", "", "雨林·荧光森林", "",
    "", "", "云野·幽光山洞", "雨林·秘密花园", "",
    "暮土·边陲荒漠", "", "", "", "霞谷·圆梦村",
    "暮土·失落方舟", "", "", "雨林·密林遗迹", "",
    "暮土·沉船图", "", "云野·圣岛图", "", "",
    "暮土·远古战场", "", "云野·浮岛图", "", "霞谷·雪隐峰",
    "",
]
TEMPLATE_G = [
    "暮土·失落方舟", "", "云野·蝴蝶平原", "", "", "",
    "禁阁·星漠商船图", "云野·圣岛图", "", "霞谷·滑冰场", "",
    "", "", "雨林·神殿后花园", "霞谷·雪隐峰", "",
    "", "云野·仙乡三塔", "", "霞谷·圆梦村", "",
    "禁阁·星漠商船图", "", "", "霞谷·滑冰场", "",
    "禁阁·星漠商船图", "", "雨林·秘密花园",
]
TEMPLATES = [TEMPLATE_A, TEMPLATE_B, TEMPLATE_C, TEMPLATE_D, TEMPLATE_E, TEMPLATE_F, TEMPLATE_G]

def location_of(d: date) -> str:
    if stone_type(d) == "none":
        return ""
    first_wd = d.replace(day=1).weekday()
    idx = d.day - 1
    if idx >= len(TEMPLATES[first_wd]):
        return ""
    return TEMPLATES[first_wd][idx]


WEEKDAY_CN = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]
TYPE_LABEL = {"red": "红石雨", "black": "黑石雨"}
TYPE_ICON = {"red": "🔴", "black": "⚫"}


def day_info(d: date) -> dict:
    t = stone_type(d)
    return {
        "date": d.isoformat(),
        "weekday": WEEKDAY_CN[d.weekday()],
        "type": t,
        "type_name": TYPE_LABEL.get(t, "无落石"),
        "location": location_of(d),
        "sessions": [{"start": s, "end": e} for s, e in sessions_of(d)],
    }


def find_next_shard(today: date, max_days: int = 30) -> dict:
    """从今天开始往后找最近的有落石的日子"""
    for i in range(max_days):
        d = today + timedelta(days=i)
        info = day_info(d)
        if info["type"] != "none":
            info["days_ahead"] = i
            return info
    return {"error": "30天内无落石"}


# ============================================================
# HTTP 接口
# ============================================================

class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        parsed = urlparse(self.path)
        params = parse_qs(parsed.query)

        if parsed.path == "/api/today":
            self.send_json(day_info(date.today()))

        elif parsed.path == "/api/month":
            today = date.today()
            y, m = today.year, today.month
            days_in_month = calendar.monthrange(y, m)[1]
            result = []
            for day in range(1, days_in_month + 1):
                d = date(y, m, day)
                info = day_info(d)
                if info["type"] != "none":
                    result.append(info)
            self.send_json({"year": y, "month": m, "shards": result})

        elif parsed.path == "/api/next":
            self.send_json(find_next_shard(date.today()))

        elif parsed.path == "/api/query":
            try:
                d = date.fromisoformat(params.get("date", [""])[0])
                self.send_json(day_info(d))
            except:
                self.send_json({"error": "日期格式错误，示例: 2026-11-25"})

        elif parsed.path == "/api/help":
            self.send_json({
                "endpoints": [
                    "/api/today - 今日落石",
                    "/api/month - 本月所有落石",
                    "/api/next - 最近的落石",
                    "/api/query?date=2026-11-25 - 指定日期",
                ]
            })

        else:
            self.send_json({"msg": "光遇落石API", "endpoints": ["/api/today", "/api/month", "/api/next", "/api/query?date=2026-11-25"]})

    def send_json(self, data):
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Access-Control-Allow-Origin", "*")
        self.end_headers()
        self.wfile.write(json.dumps(data, ensure_ascii=False, indent=2).encode("utf-8"))

    def log_message(self, format, *args):
        pass


if __name__ == "__main__":
    port = 8899
    print(f"🕯️  光遇落石 QQ机器人API 已启动")
    print(f"   接口地址: http://localhost:{port}/api/today")
    print(f"   本月落石: http://localhost:{port}/api/month")
    print(f"   最近落石: http://localhost:{port}/api/next")
    print(f"   指定日期: http://localhost:{port}/api/query?date=2026-11-25")
    print(f"   按 Ctrl+C 退出")
    server = HTTPServer(("0.0.0.0", port), Handler)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n再见！")
