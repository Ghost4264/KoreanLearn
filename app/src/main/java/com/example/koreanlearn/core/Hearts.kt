package com.example.koreanlearn.core

import com.example.koreanlearn.data.ProgressState

internal const val MaxLives = 3
internal const val HeartsRegenChunk = 3
internal val HeartsRegenIntervalMillis: Long = 4L * 60L * 60L * 1000L

internal fun clampLives(value: Int): Int = value.coerceIn(0, MaxLives)

internal fun migrateHeartTiming(state: ProgressState, now: Long): ProgressState {
    var next = state
    if (next.lives in 1 until MaxLives && next.heartsEpochStartMillis == 0L) {
        next = next.copy(heartsEpochStartMillis = now)
    }
    return next
}

/**
 * Passive regen: +3 hearts every 4 real hours while lives are between 1..MaxLives-1.
 * When lives hit 0: pause passive regen and start a 4h cooldown; after cooldown, grant +3 hearts (up to MaxLives).
 */
internal fun refreshHeartMechanics(state: ProgressState, now: Long): ProgressState {
    var lives = clampLives(state.lives)
    var cooldownUntil = state.heartsCooldownUntilMillis
    var epochStart = state.heartsEpochStartMillis

    fun resetEpoch() {
        epochStart = 0L
    }

    fun ensureEpochForPartialRecovery() {
        if (lives in 1 until MaxLives) {
            if (epochStart == 0L) {
                epochStart = now
            }
        } else {
            resetEpoch()
        }
    }

    if (lives <= 0) {
        if (cooldownUntil > 0L && now >= cooldownUntil) {
            lives = clampLives(lives + HeartsRegenChunk)
            cooldownUntil = 0L
            ensureEpochForPartialRecovery()
        }
        return state.copy(
            lives = lives,
            heartsCooldownUntilMillis = cooldownUntil,
            heartsEpochStartMillis = epochStart
        )
    }

    if (cooldownUntil > 0L && now >= cooldownUntil) {
        cooldownUntil = 0L
    }
    if (lives >= MaxLives) {
        resetEpoch()
        return state.copy(
            lives = lives,
            heartsCooldownUntilMillis = cooldownUntil,
            heartsEpochStartMillis = epochStart
        )
    }

    if (epochStart == 0L) {
        epochStart = now
    }

    val elapsed = (now - epochStart).coerceAtLeast(0L)
    val intervals = elapsed / HeartsRegenIntervalMillis
    if (intervals > 0) {
        lives = clampLives(lives + (intervals * HeartsRegenChunk).toInt())
        epochStart += intervals * HeartsRegenIntervalMillis
        if (lives >= MaxLives) {
            lives = MaxLives
            resetEpoch()
        }
    }

    return state.copy(
        lives = lives,
        heartsCooldownUntilMillis = cooldownUntil,
        heartsEpochStartMillis = epochStart
    )
}

internal fun applyLessonHeartDelta(prev: ProgressState, updatedLivesRaw: Int, now: Long): ProgressState {
    val before = clampLives(prev.lives)
    var after = clampLives(updatedLivesRaw)
    var cooldownUntil = prev.heartsCooldownUntilMillis
    var epochStart = prev.heartsEpochStartMillis

    if (before > 0 && after <= 0) {
        cooldownUntil = now + HeartsRegenIntervalMillis
        epochStart = 0L
    }

    if (after >= MaxLives) {
        epochStart = 0L
    } else if (after in 1 until MaxLives) {
        if (epochStart == 0L) {
            epochStart = now
        }
    }

    after = clampLives(after)
    return prev.copy(
        lives = after,
        heartsCooldownUntilMillis = cooldownUntil,
        heartsEpochStartMillis = epochStart
    ).let { refreshHeartMechanics(it, now) }
}

internal fun formatRemainingCountdown(untilMillis: Long, nowMillis: Long): String {
    val remaining = (untilMillis - nowMillis).coerceAtLeast(0L)
    val totalSeconds = ((remaining + 999L) / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return "${hours.toString().padStart(2, '0')}:${minutes.toString().padStart(2, '0')}:${seconds.toString().padStart(2, '0')}"
}
