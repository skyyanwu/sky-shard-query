# 光遇落石查询 Sky Shard Query

光遇（Sky: Children of the Light）国服红石/黑石雨查询工具，纯离线计算，无联网、无广告、无数据收集。

本仓库包含两部分：

- `android/` — Android 客户端（Kotlin + Jetpack Compose）
- `python/` — Python 脚本（命令行查询、HTTP 接口、网页版、日历图生成）

## 一、落石规则

### 1. 类型判定（公式计算）

- 周一、周四：永久无落石
- 上半月（1~15 日）：周二黑石，周六/周日红石，周三无
- 下半月（16 日~月底）：周三黑石，周五/周日红石，周二/周六无

### 2. 场次时间（每场 52 分钟，08 分开始整点结束）

| 星期 | 第一场 | 第二场 | 第三场 | 第四场 |
|---|---|---|---|---|
| 周二 | 09:08~10:00 | 14:08~15:00 | 19:08~20:00 | — |
| 周三 | 09:08~10:00 | 15:08~16:00 | 21:08~22:00 | — |
| 周五 | 11:08~12:00 | 17:08~18:00 | 21:08~22:00\* | 23:08~24:00 |
| 周六 | 10:08~11:00 | 14:08~15:00 | 19:08~20:00\* | 22:08~23:00 |
| 周日 | 07:08~08:00 | 13:08~14:00 | 19:08~20:00 | 21:08~22:00\* |

\* 新增场次：上半月（1~15 日）周六 19:08；下半月（16 日起）周五 21:08；每周日 21:08。

### 3. 点位判定（首日星期模板法）

共 7 套点位模板，对应「当月 1 号是周一/周二/…/周日」7 种情况。
只要两个月份的 1 号是同一个星期几，这两个月所有对应日期的落石类型、点位、时间完全一致。

- 纯查表，O(1) 查询，无累进误差
- 官方调整时只需更新模板数组

## 二、Android 客户端

功能：

- 今日落石卡片（类型、点位、场次时间、进行中状态）
- 整月日历预览与日期详情查询
- 规则说明页
- 落石提醒：红石/黑石开始前 10 分钟强闹钟（全屏 + 铃声震动），可开关
- 通知栏常驻：常驻显示今日落石信息，跨天/改日期自动刷新，可开关
- 隐藏后台卡片：从最近任务列表隐藏，可开关

### 构建

```bash
# 需要 JDK 17 + Android SDK 34
cd android
./gradlew :app:assembleRelease   # 或直接用 Android Studio 打开
```

签名配置从 `local.properties` 读取（不提交到仓库）：

```properties
sdk.dir=/path/to/Android/Sdk
RELEASE_STORE_FILE=keystore/release.keystore
RELEASE_STORE_PASSWORD=你的密码
RELEASE_KEY_ALIAS=你的别名
RELEASE_KEY_PASSWORD=你的密码
```

## 三、Python 脚本

| 文件 | 用途 |
|---|---|
| `python/shard_query.py` | 命令行查询（月份总览 / 单日详情 / 交互模式） |
| `python/shard_web.py` | 网页版（Python 后端 + HTML 前端） |
| `python/shard_bot_api.py` | HTTP JSON 接口，供 QQ 机器人等调用 |
| `python/shard_calendar_image.py` | 生成日历图（Pillow） |

依赖：`pip install requests pillow`

```bash
# 命令行查询
python python/shard_query.py 2026 11
python python/shard_query.py 2026-11-25

# 网页版
python python/shard_web.py        # 访问 http://localhost:8080

# 机器人接口（默认 8899 端口）
python python/shard_bot_api.py
#   GET /api/today   今日落石
#   GET /api/month   本月所有落石
#   GET /api/next    最近的落石
#   GET /api/query?date=2026-11-25

# 日历图（批量）
python python/shard_calendar_image.py
```

## 四、声明

本软件根据过往历史数据整理编写，基本正确；若官方临时调整，请以游戏内实际为准。

由抖音 **sky言午** 制作，纯免费，不联网，禁止商用，转载请注明出处。
