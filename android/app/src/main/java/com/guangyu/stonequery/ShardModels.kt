package com.guangyu.stonequery

import java.time.LocalTime

/** 落石类型 */
enum class StoneType { RED, BLACK, NONE }

/** 单场落石时间段（每场 52 分钟：08 分开始、整点结束） */
data class ShardSession(
    val start: LocalTime,
    val end: LocalTime,
) {
    fun status(now: LocalTime): SessionStatus = when {
        now.isBefore(start) -> SessionStatus.NOT_STARTED
        now.isBefore(end) -> SessionStatus.ONGOING
        else -> SessionStatus.ENDED
    }

    fun startText(): String = "%02d:%02d".format(start.hour, start.minute)
    fun endText(): String = "%02d:%02d".format(end.hour, end.minute)
}

enum class SessionStatus { NOT_STARTED, ONGOING, ENDED }

/** 某一天的完整落石信息 */
data class DayShardInfo(
    val date: java.time.LocalDate,
    val type: StoneType,
    val sessions: List<ShardSession>,
    val location: String,
)
