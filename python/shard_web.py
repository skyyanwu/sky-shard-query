#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
光遇落石查询工具（网页版）
Python 后端 + HTML 前端，零依赖，直接运行即可

用法：
  python3 shard_web.py
  然后浏览器打开 http://localhost:8080
"""

import json
import calendar
from datetime import date, timedelta
from http.server import HTTPServer, BaseHTTPRequestHandler
from urllib.parse import urlparse, parse_qs

# ============================================================
# 规则逻辑（和 APP / 命令行版完全一致）
# ============================================================

WEEKDAY_CN = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]

# 7套点位模板（首日星期法），索引0=1号，共31天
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
TEMPLATE_READY = [True, True, True, True, True, True, True]

SESSIONS = {
    1: [("09:08", "10:00"), ("14:08", "15:00"), ("19:08", "20:00")],
    2: [("09:08", "10:00"), ("15:08", "16:00"), ("21:08", "22:00")],
    4: [("11:08", "12:00"), ("17:08", "18:00"), ("23:08", "24:00")],
    5: [("10:08", "11:00"), ("14:08", "15:00"), ("22:08", "23:00")],
    6: [("07:08", "08:00"), ("13:08", "14:00"), ("19:08", "20:00")],
}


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


def get_day_info(y: int, m: int, d: int) -> dict:
    dt = date(y, m, d)
    t = stone_type(dt)
    return {
        "date": dt.isoformat(),
        "weekday": WEEKDAY_CN[dt.weekday()],
        "type": t,
        "location": location_of(dt),
        "sessions": [{"start": s, "end": e} for s, e in sessions_of(dt)],
    }


def get_month_info(y: int, m: int) -> dict:
    cal = calendar.monthcalendar(y, m)
    days = []
    red_count = black_count = 0
    for week in cal:
        for day in week:
            if day == 0:
                days.append(None)
            else:
                dt = date(y, m, day)
                t = stone_type(dt)
                if t == "red": red_count += 1
                elif t == "black": black_count += 1
                days.append({
                    "day": day,
                    "type": t,
                    "weekday": WEEKDAY_CN[dt.weekday()],
                    "location": location_of(dt),
                    "sessions": [{"start": s, "end": e} for s, e in sessions_of(dt)],
                })
    return {
        "year": y, "month": m,
        "weeks": cal,
        "days": days,
        "red_count": red_count,
        "black_count": black_count,
    }


# ============================================================
# 前端 HTML
# ============================================================

HTML_PAGE = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>光遇落石查询</title>
<style>
  * { margin: 0; padding: 0; box-sizing: border-box; }
  body {
    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", "PingFang SC", "Microsoft YaHei", sans-serif;
    background: linear-gradient(135deg, #fbf7ee 0%, #e8f0fa 100%);
    min-height: 100vh;
    padding: 20px;
    color: #2b2b33;
  }
  .container { max-width: 600px; margin: 0 auto; }
  h1 {
    text-align: center;
    font-size: 24px;
    margin-bottom: 20px;
    color: #b98a2e;
  }
  .tabs {
    display: flex;
    gap: 10px;
    margin-bottom: 20px;
  }
  .tab-btn {
    flex: 1;
    padding: 12px;
    border: none;
    border-radius: 12px;
    background: #fff;
    font-size: 15px;
    cursor: pointer;
    box-shadow: 0 2px 8px rgba(0,0,0,0.06);
    transition: all 0.2s;
  }
  .tab-btn.active {
    background: #e8b64c;
    color: #fff;
    font-weight: 600;
  }
  .card {
    background: #fff;
    border-radius: 16px;
    padding: 20px;
    margin-bottom: 16px;
    box-shadow: 0 2px 12px rgba(0,0,0,0.06);
  }
  .month-nav {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 16px;
  }
  .month-title { font-size: 18px; font-weight: 600; }
  .nav-btn {
    width: 36px; height: 36px;
    border: none; border-radius: 50%;
    background: #f5efe2;
    font-size: 18px;
    cursor: pointer;
  }
  .stats { display: flex; gap: 20px; margin-bottom: 16px; font-size: 14px; }
  .stats .red { color: #e05b5b; font-weight: 600; }
  .stats .black { color: #4a4a5e; font-weight: 600; }
  table.cal { width: 100%; border-collapse: collapse; }
  table.cal th {
    font-size: 12px;
    color: #999;
    padding: 6px 0;
    font-weight: 500;
  }
  table.cal td {
    text-align: center;
    padding: 8px 4px;
    font-size: 14px;
    border-radius: 8px;
    cursor: default;
  }
  td.red { background: #fde2e2; color: #c0392b; font-weight: 600; cursor: pointer; }
  td.black { background: #e0e0e8; color: #333; font-weight: 600; cursor: pointer; }
  td.none { color: #ccc; }
  td.empty { color: transparent; }
  .day-type {
    text-align: center;
    padding: 24px;
    border-radius: 12px;
    margin-bottom: 16px;
    color: #fff;
  }
  .day-type.red { background: linear-gradient(135deg, #e05b5b, #b23b3b); }
  .day-type.black { background: linear-gradient(135deg, #4a4a5e, #2a2a3e); }
  .day-type.none { background: #f0f0f0; color: #999; }
  .day-type h2 { font-size: 28px; margin-bottom: 6px; }
  .day-type p { font-size: 14px; opacity: 0.9; }
  .info-row {
    display: flex;
    align-items: center;
    padding: 12px 0;
    border-bottom: 1px solid #f0f0f0;
    font-size: 15px;
  }
  .info-row:last-child { border-bottom: none; }
  .info-label { width: 80px; color: #999; font-size: 14px; }
  .info-value { flex: 1; font-weight: 500; }
  .sessions { margin-top: 8px; }
  .session-item {
    padding: 8px 12px;
    background: #f8f4ec;
    border-radius: 8px;
    margin-bottom: 6px;
    font-size: 14px;
    display: flex;
    justify-content: space-between;
  }
  .input-row {
    display: flex;
    gap: 10px;
    margin-bottom: 16px;
  }
  .input-row input {
    flex: 1;
    padding: 12px;
    border: 1px solid #e0e0e0;
    border-radius: 10px;
    font-size: 15px;
  }
  .input-row button {
    padding: 12px 20px;
    border: none;
    border-radius: 10px;
    background: #e8b64c;
    color: #fff;
    font-size: 15px;
    cursor: pointer;
  }
  .tip {
    font-size: 12px;
    color: #aaa;
    text-align: center;
    margin-top: 20px;
    line-height: 1.6;
  }
</style>
</head>
<body>
<div class="container">
  <h1>🕯️ 光遇落石查询</h1>

  <!-- 月历卡片 -->
  <div class="card">
    <div class="month-nav">
      <button class="nav-btn" onclick="changeMonth(-1)">‹</button>
      <div class="month-title" id="month-title"></div>
      <button class="nav-btn" onclick="changeMonth(1)">›</button>
    </div>
    <div class="stats">
      <span class="red">🔴 红石 <span id="red-count"></span> 天</span>
      <span class="black">⚫ 黑石 <span id="black-count"></span> 天</span>
    </div>
    <table class="cal">
      <thead><tr><th>一</th><th>二</th><th>三</th><th>四</th><th>五</th><th>六</th><th>日</th></tr></thead>
      <tbody id="cal-body"></tbody>
    </table>
  </div>

  <!-- 落石详情列表 -->
  <div class="card" id="month-detail"></div>

  <!-- 选中日详情（点击后显示） -->
  <div id="day-detail" style="display:none"></div>

  <div class="tip">
    规则基于国服现行标准 · 纯离线本地计算<br>
    点位基于实测数据整理，仅供参考
  </div>
</div>

<script>
let curYear = new Date().getFullYear();
let curMonth = new Date().getMonth() + 1;
let selectedDay = null;  // {year, month, day}

async function loadMonth() {
  const res = await fetch(`/api/month?year=${curYear}&month=${curMonth}`);
  const data = await res.json();
  document.getElementById('month-title').textContent = `${data.year}年${data.month}月`;
  document.getElementById('red-count').textContent = data.red_count;
  document.getElementById('black-count').textContent = data.black_count;

  const tbody = document.getElementById('cal-body');
  tbody.innerHTML = '';
  for (let w = 0; w < data.weeks.length; w++) {
    const tr = document.createElement('tr');
    for (let d = 0; d < 7; d++) {
      const dayNum = data.weeks[w][d];
      const td = document.createElement('td');
      if (dayNum === 0) {
        td.className = 'empty';
        td.textContent = '';
      } else {
        const info = data.days.find(x => x && x.day === dayNum);
        td.textContent = dayNum;
        if (info.type === 'red') {
          td.className = 'red';
          td.onclick = () => selectDay(data.year, data.month, dayNum);
        } else if (info.type === 'black') {
          td.className = 'black';
          td.onclick = () => selectDay(data.year, data.month, dayNum);
        } else {
          td.className = 'none';
        }
        // 高亮选中的日期
        if (selectedDay && selectedDay.year === data.year && selectedDay.month === data.month && selectedDay.day === dayNum) {
          td.style.outline = '2px solid #e8b64c';
          td.style.outlineOffset = '-2px';
        }
      }
      tr.appendChild(td);
    }
    tbody.appendChild(tr);
  }

  // 详细列表
  let html = '<div style="font-weight:600;margin-bottom:12px">📋 落石详情（点击查看详情）</div>';
  const dayList = data.days.filter(x => x && x.type !== 'none');
  if (dayList.length === 0) {
    html += '<div style="color:#999;text-align:center;padding:20px">本月无落石</div>';
  } else {
    dayList.forEach(info => {
      const icon = info.type === 'red' ? '🔴' : '⚫';
      const label = info.type === 'red' ? '红石雨' : '黑石雨';
      const timeStr = info.sessions.map(s => s.start).join(' / ');
      html += `<div onclick="selectDay(${data.year}, ${data.month}, ${info.day})" style="padding:12px 0;border-bottom:1px solid #f5f5f5;font-size:14px;cursor:pointer">
        <div style="margin-bottom:4px"><b>${info.day}日</b> ${info.weekday} ${icon} ${label}</div>
        <div style="color:#666;font-size:13px;padding-left:20px">📍 ${info.location}</div>
        <div style="color:#999;font-size:12px;padding-left:20px;margin-top:2px">⏰ ${timeStr}</div>
      </div>`;
    });
  }
  document.getElementById('month-detail').innerHTML = html;
}

function changeMonth(delta) {
  curMonth += delta;
  if (curMonth < 1) { curMonth = 12; curYear--; }
  if (curMonth > 12) { curMonth = 1; curYear++; }
  selectedDay = null;
  document.getElementById('day-detail').style.display = 'none';
  loadMonth();
}

async function selectDay(y, m, d) {
  selectedDay = {year: y, month: m, day: d};
  const res = await fetch(`/api/day?year=${y}&month=${m}&day=${d}`);
  const data = await res.json();

  let html = '';
  if (data.type === 'none') {
    html = `<div class="day-type none"><h2>当日无落石</h2><p>可以安心跑图休息</p></div>`;
  } else {
    const isRed = data.type === 'red';
    const icon = isRed ? '🔴' : '⚫';
    const label = isRed ? '红石雨' : '黑石雨';
    const reward = isRed ? '升华蜡烛' : '普通蜡烛';
    html = `<div class="day-type ${data.type}">
      <h2>${icon} ${label}</h2>
      <p>${y}年${m}月${d}日 ${data.weekday} · 奖励：${reward}</p>
    </div>`;
    html += `<div class="card">
      <div class="info-row"><span class="info-label">点位</span><span class="info-value">📍 ${data.location}</span></div>
      <div class="info-row"><span class="info-label">场次</span><span class="info-value sessions">`;
    data.sessions.forEach((s, i) => {
      html += `<div class="session-item"><span>第${i+1}场</span><span>${s.start} — ${s.end}</span></div>`;
    });
    html += `</span></div></div>`;
    html += `<div style="font-size:12px;color:#aaa;text-align:center;margin-bottom:10px">点位基于实测数据整理，仅供参考</div>`;
  }
  document.getElementById('day-detail').innerHTML = html;
  document.getElementById('day-detail').style.display = 'block';
  // 滚动到详情
  document.getElementById('day-detail').scrollIntoView({behavior: 'smooth', block: 'nearest'});
  // 重新渲染日历以高亮选中日期
  loadMonth();
}

// 初始化：默认选中今天
const today = new Date();
curYear = today.getFullYear();
curMonth = today.getMonth() + 1;
loadMonth().then(() => {
  selectDay(curYear, curMonth, today.getDate());
});
</script>
</body>
</html>"""


# ============================================================
# HTTP 服务器
# ============================================================

class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        parsed = urlparse(self.path)
        params = parse_qs(parsed.query)

        if parsed.path == "/" or parsed.path == "/index.html":
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.end_headers()
            self.wfile.write(HTML_PAGE.encode("utf-8"))

        elif parsed.path == "/api/month":
            y = int(params.get("year", [2026])[0])
            m = int(params.get("month", [7])[0])
            data = get_month_info(y, m)
            self.send_json(data)

        elif parsed.path == "/api/day":
            y = int(params.get("year", [2026])[0])
            m = int(params.get("month", [7])[0])
            d = int(params.get("day", [4])[0])
            data = get_day_info(y, m, d)
            self.send_json(data)

        else:
            self.send_response(404)
            self.end_headers()

    def send_json(self, data):
        self.send_response(200)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.end_headers()
        self.wfile.write(json.dumps(data, ensure_ascii=False).encode("utf-8"))

    def log_message(self, format, *args):
        pass  # 静默


if __name__ == "__main__":
    import sys
    # 支持命令行指定端口：python shard_web.py 9000
    port = int(sys.argv[1]) if len(sys.argv) > 1 else 9527
    host = "127.0.0.1"  # 只监听本机，更安全
    print(f"🕯️  光遇落石查询网页版已启动")
    print(f"   请在浏览器打开: http://localhost:{port}")
    print(f"   按 Ctrl+C 退出")
    try:
        server = HTTPServer((host, port), Handler)
    except OSError as e:
        print(f"❌ 端口 {port} 启动失败：{e}")
        print(f"   试试换个端口运行：python shard_web.py 9000")
        print(f"   或：python shard_web.py 12345")
        sys.exit(1)
    try:
        server.serve_forever()
    except KeyboardInterrupt:
        print("\n再见！")
