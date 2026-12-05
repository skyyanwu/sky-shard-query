#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
光遇落石日历图生成器（独立版，带水印）
运行后输入年月，输出一张和玩家攻略图风格类似的日历 PNG

用法：
  1. 直接运行：python shard_calendar_image.py
  2. 命令行：python shard_calendar_image.py 2026 11
  3. PyCharm 里右键 Run
"""

import sys
import calendar
from datetime import date
from PIL import Image, ImageDraw, ImageFont

# ============================================================
# 落石规则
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


# ============================================================
# 画图
# ============================================================

BG = (255, 255, 255)
RED_BG = (253, 226, 226)
RED_TEXT = (192, 57, 43)
BLACK_BG = (224, 224, 232)
BLACK_TEXT = (50, 50, 60)
HEADER_BG = (255, 235, 59)
GRID = (180, 180, 180)
TITLE_RED = (220, 60, 60)
SUB_GRAY = (100, 100, 100)

def load_font(size, bold=False):
    candidates = [
        ("C:/Windows/Fonts/msyhbd.ttc" if bold else "C:/Windows/Fonts/msyh.ttc"),
        ("C:/Windows/Fonts/simhei.ttf"),
        ("/System/Library/Fonts/PingFang.ttc"),
        ("/System/Library/Fonts/STHeiti Medium.ttc" if bold else "/System/Library/Fonts/STHeiti Light.ttc"),
        "/usr/share/fonts/truetype/wqy/wqy-zenhei.ttc",
        "/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc" if bold else "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
    ]
    for p in candidates:
        try:
            return ImageFont.truetype(p, size)
        except:
            pass
    return ImageFont.load_default()


def wrap_text(text, font, max_width, draw):
    lines, cur = [], ""
    for ch in text:
        if draw.textlength(cur + ch, font=font) > max_width and cur:
            lines.append(cur)
            cur = ch
        else:
            cur += ch
    if cur:
        lines.append(cur)
    return lines


def draw_watermark(img, text="sky言午"):
    """斜向重复水印，和截图里的效果一致"""
    width, height = img.size
    wm_font = load_font(28, bold=False)
    wm_color = (180, 180, 180, 50)  # 很浅的灰色半透明

    # 透明层画水印
    layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
    wd = ImageDraw.Draw(layer)

    step_x = 280
    step_y = 130
    for y in range(-height, height * 2, step_y):
        for x in range(-width, width * 2, step_x):
            wd.text((x, y), text, fill=wm_color, font=wm_font)

    # 旋转
    layer = layer.rotate(25, resample=Image.BICUBIC, expand=False)
    return Image.alpha_composite(img.convert("RGBA"), layer).convert("RGB")


def generate_calendar(year, month, output_path=None):
    W = 1080
    margin = 20
    cell_w = (W - margin * 2) // 7
    header_h = 60
    title_h = 130
    note_h = 70
    weeks = calendar.monthcalendar(year, month)
    rows = len(weeks)
    cell_h = 200
    H = title_h + note_h + header_h + rows * cell_h + margin * 2 + 50

    img = Image.new("RGB", (W, H), BG)
    draw = ImageDraw.Draw(img)

    f_title = load_font(48, bold=True)
    f_note = load_font(18)
    f_header = load_font(24, bold=True)
    f_day_num = load_font(20)
    f_type = load_font(22, bold=True)
    f_loc = load_font(18)
    f_time = load_font(16)

    title = f"{year}年{month}月份红石雨日历"
    tw = draw.textlength(title, font=f_title)
    draw.text(((W - tw) // 2, 15), title, fill=TITLE_RED, font=f_title)

    note1 = "红石：烧黑暗植物-打坐净化（收集碎片），可获得升华蜡烛  |  黑石：烧黑暗植物，可获得普通蜡烛"
    note2 = "黑石和红石在降落日期内一天有三场，去任意一场即可（烛火、红蜡）"
    draw.text((margin, title_h - 55), note1, fill=SUB_GRAY, font=f_note)
    draw.text((margin, title_h - 28), note2, fill=SUB_GRAY, font=f_note)

    y0 = title_h + note_h
    weekdays = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"]
    for i, wd in enumerate(weekdays):
        x = margin + i * cell_w
        draw.rectangle([x, y0, x + cell_w, y0 + header_h], fill=HEADER_BG, outline=GRID)
        tw = draw.textlength(wd, font=f_header)
        draw.text((x + (cell_w - tw) // 2, y0 + 15), wd, fill=(0, 0, 0), font=f_header)

    for ri, week in enumerate(weeks):
        for ci, day in enumerate(week):
            x = margin + ci * cell_w
            y = y0 + header_h + ri * cell_h
            if day == 0:
                draw.rectangle([x, y, x + cell_w, y + cell_h], fill=(245, 245, 245), outline=GRID)
                continue

            dt = date(year, month, day)
            t = stone_type(dt)
            bg = RED_BG if t == "red" else (BLACK_BG if t == "black" else (255, 255, 255))
            tc = RED_TEXT if t == "red" else (BLACK_TEXT if t == "black" else (200, 200, 200))

            draw.rectangle([x, y, x + cell_w, y + cell_h], fill=bg, outline=GRID)
            draw.text((x + 6, y + 4), str(day), fill=tc, font=f_day_num)

            if t == "none":
                continue

            type_name = "红石" if t == "red" else "黑石"
            draw.text((x + 6, y + 30), type_name, fill=tc, font=f_type)

            loc = location_of(dt)
            ly = y + 60
            for line in wrap_text(loc, f_loc, cell_w - 12, draw)[:2]:
                draw.text((x + 6, ly), line, fill=tc, font=f_loc)
                ly += 22

            ty = ly + 4
            draw.text((x + 6, ty), "降落时间：", fill=tc, font=f_time)
            ty += 20
            for s, e in sessions_of(dt):
                draw.text((x + 6, ty), f"{s}~{e}", fill=tc, font=f_time)
                ty += 20

    draw.text((margin, H - 35), "可转载 创作不易 请勿改图  ·  仅供参考", fill=SUB_GRAY, font=f_note)

    # 加斜向水印
    img = draw_watermark(img, "sky言午")

    if output_path is None:
        output_path = f"calendar_{year}-{month:02d}.png"
    img.save(output_path)
    print(f"✅ 已生成: {output_path}")
    return output_path


if __name__ == "__main__":
    print("=== 光遇落石日历生成器 ===")
    print("支持批量生成：输入开始年月和结束年月，自动生成范围内每个月的图")
    try:
        sy = int(input("请输入开始年份："))
        sm = int(input("请输入开始月份："))
        ey = int(input("请输入结束年份："))
        em = int(input("请输入结束月份："))
        if not (1 <= sm <= 12 and 1 <= em <= 12):
            print("月份必须在 1-12 之间")
            input("按回车键退出...")
            sys.exit(1)
        if (ey, em) < (sy, sm):
            print("结束年月不能早于开始年月")
            input("按回车键退出...")
            sys.exit(1)
    except ValueError:
        print("请输入有效的数字")
        input("按回车键退出...")
        sys.exit(1)

    # 循环生成每个月
    y, m = sy, sm
    count = 0
    while (y, m) <= (ey, em):
        print(f"正在生成 {y}年{m}月 ...")
        generate_calendar(y, m)
        count += 1
        m += 1
        if m > 12:
            m = 1
            y += 1

    print(f"\n✅ 全部完成！共生成 {count} 张日历图")
    input("按回车键退出...")
