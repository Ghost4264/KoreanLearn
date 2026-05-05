package com.example.koreanlearn.data

import java.util.Locale

internal fun normalizeAnswer(value: String): String {
    return value
        .trim()
        .lowercase(Locale.ROOT)
        .replace(Regex("[\\p{Punct}]"), "")
        .replace(Regex("\\s+"), " ")
}

internal fun isAnswerCorrect(userAnswer: String, word: WordItem): Boolean {
    val normalizedUser = normalizeAnswer(userAnswer)
    if (normalizedUser.isBlank()) return false
    val accepted = listOf(word.translation) + word.alternatives
    return accepted.any { normalizeAnswer(it) == normalizedUser }
}

internal fun buildOptions(word: WordItem, words: List<WordItem>): List<String> {
    val distractors = words
        .map { it.translation }
        .filter { it != word.translation }
        .shuffled()
        .take(2)
    return (distractors + word.translation).shuffled()
}
