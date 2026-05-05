package com.example.koreanlearn.data

import android.content.Context
import com.example.koreanlearn.core.clampLives
import com.example.koreanlearn.core.decodeIntMap
import com.example.koreanlearn.core.decodeLongMap
import com.example.koreanlearn.core.encodeIntMap
import com.example.koreanlearn.core.encodeLongMap
import com.example.koreanlearn.core.MaxLives

internal class ProgressRepository(context: Context) {
    private val prefs = context.getSharedPreferences("korean_progress", Context.MODE_PRIVATE)

    fun load(): ProgressState {
        val activeCourseName = prefs.getString("active_course", null)
        val activeLessonId = prefs.getString("active_lesson", null)
        val completedRaw = prefs.getString("completed_lessons", "") ?: ""
        val completedLessons = completedRaw
            .split(";")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        val activeCourse = activeCourseName?.let { name ->
            CourseLevel.entries.firstOrNull { it.name == name }
        }
        val xp = prefs.getInt("xp", 0)
        val streakDays = prefs.getInt("streak_days", 0)
        val lives = clampLives(prefs.getInt("lives", MaxLives))
        val heartsCooldownUntilMillis = prefs.getLong("hearts_cooldown_until_ms", 0L)
        val heartsEpochStartMillis = prefs.getLong("hearts_epoch_start_ms", 0L)
        val onboardingCompleted = prefs.getBoolean("onboarding_completed", false)

        return ProgressState(
            activeCourse = activeCourse,
            activeLessonId = activeLessonId,
            completedLessonKeys = completedLessons,
            xp = xp,
            streakDays = streakDays,
            lives = lives,
            heartsCooldownUntilMillis = heartsCooldownUntilMillis,
            heartsEpochStartMillis = heartsEpochStartMillis,
            onboardingCompleted = onboardingCompleted,
            lessonCorrectTotals = decodeIntMap(prefs.getString("lesson_correct_totals", null)),
            lessonWrongTotals = decodeIntMap(prefs.getString("lesson_wrong_totals", null)),
            lessonTimeMillisTotal = decodeLongMap(prefs.getString("lesson_time_ms_totals", null))
        )
    }

    fun save(state: ProgressState) {
        prefs.edit()
            .putString("active_course", state.activeCourse?.name)
            .putString("active_lesson", state.activeLessonId)
            .putString("completed_lessons", state.completedLessonKeys.joinToString(";"))
            .putInt("xp", state.xp)
            .putInt("streak_days", state.streakDays)
            .putInt("lives", state.lives)
            .putLong("hearts_cooldown_until_ms", state.heartsCooldownUntilMillis)
            .putLong("hearts_epoch_start_ms", state.heartsEpochStartMillis)
            .putBoolean("onboarding_completed", state.onboardingCompleted)
            .putString("lesson_correct_totals", encodeIntMap(state.lessonCorrectTotals))
            .putString("lesson_wrong_totals", encodeIntMap(state.lessonWrongTotals))
            .putString("lesson_time_ms_totals", encodeLongMap(state.lessonTimeMillisTotal))
            .apply()
    }
}
