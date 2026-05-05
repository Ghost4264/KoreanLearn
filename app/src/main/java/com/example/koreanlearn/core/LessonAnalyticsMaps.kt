package com.example.koreanlearn.core

import com.example.koreanlearn.data.CourseLevel

internal fun lessonAnalyticsKey(level: CourseLevel, lessonId: String): String =
    "${level.name}:$lessonId"

internal fun mergeIntTotals(map: Map<String, Int>, key: String, delta: Int): Map<String, Int> {
    if (delta == 0) return map
    val next = (map[key] ?: 0) + delta
    return map + (key to next)
}

internal fun mergeLongTotals(map: Map<String, Long>, key: String, delta: Long): Map<String, Long> {
    if (delta <= 0L) return map
    val next = (map[key] ?: 0L) + delta
    return map + (key to next)
}

internal fun encodeIntMap(map: Map<String, Int>): String =
    map.entries.joinToString(";") { "${it.key}=${it.value}" }

internal fun decodeIntMap(raw: String?): Map<String, Int> {
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split(";").mapNotNull { part ->
        val eq = part.indexOf('=')
        if (eq <= 0) null else part.take(eq) to part.drop(eq + 1).toIntOrNull()
    }.filter { it.second != null }.associate { it.first to it.second!! }
}

internal fun encodeLongMap(map: Map<String, Long>): String =
    map.entries.joinToString(";") { "${it.key}=${it.value}" }

internal fun decodeLongMap(raw: String?): Map<String, Long> {
    if (raw.isNullOrBlank()) return emptyMap()
    return raw.split(";").mapNotNull { part ->
        val eq = part.indexOf('=')
        if (eq <= 0) null else part.take(eq) to part.drop(eq + 1).toLongOrNull()
    }.filter { it.second != null }.associate { it.first to it.second!! }
}

internal fun formatStudyDuration(totalMs: Long): String {
    if (totalMs <= 0L) return "ещё нет данных"
    val totalSec = totalMs / 1000L
    val sec = totalSec % 60L
    val min = (totalSec / 60L) % 60L
    val h = totalSec / 3600L
    return buildString {
        if (h > 0L) append("${h} ч ")
        append("${min} мин ")
        append("${sec} с")
    }.trim()
}
