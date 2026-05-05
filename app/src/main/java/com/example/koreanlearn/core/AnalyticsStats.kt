package com.example.koreanlearn.core

import com.example.koreanlearn.data.CourseLevel

internal fun wordsTouchedInCompletedLessons(completedKeys: Set<String>): Int =
    CourseLevel.entries.sumOf { level ->
        level.lessons.sumOf { lesson ->
            if (completedKeys.contains("${level.name}:${lesson.id}")) lesson.words.size else 0
        }
    }

internal fun courseLevelChartCaption(level: CourseLevel): String =
    when (level) {
        CourseLevel.BEGINNER -> "Начальный"
        CourseLevel.INTERMEDIATE -> "Средний"
        CourseLevel.ADVANCED -> "Продвинутый"
    }
