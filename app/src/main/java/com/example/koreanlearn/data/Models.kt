package com.example.koreanlearn.data

import androidx.compose.ui.graphics.Color
import com.example.koreanlearn.core.MaxLives

internal data class WordItem(
    val korean: String,
    val translation: String,
    val hint: String,
    val alternatives: List<String> = emptyList()
)

internal data class AnswerResult(
    val korean: String,
    val userAnswer: String,
    val correctAnswer: String,
    val isCorrect: Boolean
)

internal data class Lesson(
    val id: String,
    val title: String,
    val description: String,
    val words: List<WordItem>
)

internal data class ProgressState(
    val activeCourse: CourseLevel?,
    val activeLessonId: String?,
    val completedLessonKeys: Set<String>,
    val xp: Int = 0,
    val streakDays: Int = 0,
    val lives: Int = MaxLives,
    val heartsCooldownUntilMillis: Long = 0L,
    val heartsEpochStartMillis: Long = 0L,
    val onboardingCompleted: Boolean = false,
    /** Per-lesson totals across completed sessions (key `LEVEL:lessonId`). */
    val lessonCorrectTotals: Map<String, Int> = emptyMap(),
    val lessonWrongTotals: Map<String, Int> = emptyMap(),
    /** Milliseconds spent on lesson screen (accumulated when leaving the lesson). */
    val lessonTimeMillisTotal: Map<String, Long> = emptyMap()
)

internal enum class QuestionType {
    TEXT_INPUT,
    MULTIPLE_CHOICE
}

internal data class XpRankTier(val title: String, val minXp: Int)

private val XpRankTiers: List<XpRankTier> = listOf(
    XpRankTier("Новичок", 0),
    XpRankTier("Ученик", 60),
    XpRankTier("Практик", 150),
    XpRankTier("Знаток", 320),
    XpRankTier("Мастер", 550)
)

internal fun currentXpTier(xp: Int): XpRankTier =
    XpRankTiers.lastOrNull { xp >= it.minXp } ?: XpRankTiers.first()

internal fun nextXpTier(xp: Int): XpRankTier? =
    XpRankTiers.firstOrNull { it.minXp > xp }

internal fun xpProgressFractionTowardNextTier(xp: Int): Float {
    val cur = currentXpTier(xp)
    val next = nextXpTier(xp) ?: return 1f
    val span = (next.minXp - cur.minXp).coerceAtLeast(1)
    return ((xp - cur.minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
}

internal enum class CourseLevel(
    val title: String,
    val description: String,
    val topics: String,
    val cardColor: Color,
    val lessons: List<Lesson>,
    /** Minimum total XP required to open lessons in this track (beginner is always open). */
    val minXpToUnlock: Int
) {
    BEGINNER(
        title = "Начальный",
        description = "Базовые слова и выражения для старта.",
        topics = "приветствия, семья, еда",
        cardColor = Color(0xFFE9F9DA),
        lessons = listOf(
            Lesson(
                id = "beginner_intro",
                title = "Урок 1: Приветствия",
                description = "Базовые фразы для первого разговора.",
                words = listOf(
                    WordItem("안녕하세요", "привет", "вежливое приветствие"),
                    WordItem("감사합니다", "спасибо", "благодарность"),
                    WordItem("죄송합니다", "извините", "вежливая форма"),
                    WordItem("네", "да", "краткий ответ"),
                    WordItem("아니요", "нет", "краткий ответ")
                )
            ),
            Lesson(
                id = "beginner_daily",
                title = "Урок 2: Бытовые слова",
                description = "Слова для повседневных ситуаций.",
                words = listOf(
                    WordItem("물", "вода", "напиток"),
                    WordItem("밥", "рис", "частый продукт"),
                    WordItem("친구", "друг", "близкий человек"),
                    WordItem("학교", "школа", "место учебы"),
                    WordItem("집", "дом", "место проживания")
                )
            )
        ),
        minXpToUnlock = 0
    ),
    INTERMEDIATE(
        title = "Средний",
        description = "Повседневные диалоги и расширение словаря.",
        topics = "путешествия, работа, город",
        cardColor = Color(0xFFDDF3FF),
        lessons = listOf(
            Lesson(
                id = "inter_city",
                title = "Урок 1: Город",
                description = "Транспорт и ориентирование в городе.",
                words = listOf(
                    WordItem("지하철", "метро", "городской транспорт"),
                    WordItem("지도", "карта", "помогает найти путь"),
                    WordItem("공항", "аэропорт", "путешествия"),
                    WordItem("정류장", "остановка", "автобусная точка"),
                    WordItem("거리", "улица", "часть города")
                )
            ),
            Lesson(
                id = "inter_work",
                title = "Урок 2: Работа",
                description = "Лексика для офиса и деловых диалогов.",
                words = listOf(
                    WordItem("회사", "компания", "место работы"),
                    WordItem("약속", "встреча", "договоренность"),
                    WordItem("경험", "опыт", "навыки и знания"),
                    WordItem("계획", "план", "то, что вы строите"),
                    WordItem("프로젝트", "проект", "рабочая задача")
                )
            )
        ),
        minXpToUnlock = 75
    ),
    ADVANCED(
        title = "Продвинутый",
        description = "Сложные темы и академическая лексика.",
        topics = "культура, обсуждения, аргументация",
        cardColor = Color(0xFFFFF1CF),
        lessons = listOf(
            Lesson(
                id = "adv_discussion",
                title = "Урок 1: Дискуссия",
                description = "Аргументы и формулирование позиции.",
                words = listOf(
                    WordItem("관점", "точка зрения", "позиция в споре"),
                    WordItem("해석", "интерпретация", "объяснение смысла"),
                    WordItem("근거", "обоснование", "подкрепляющий аргумент"),
                    WordItem("주장", "утверждение", "позиция автора"),
                    WordItem("설득", "убеждение", "влияние аргументом")
                )
            ),
            Lesson(
                id = "adv_academic",
                title = "Урок 2: Академический язык",
                description = "Термины для сложных текстов и анализа.",
                words = listOf(
                    WordItem("성과", "результат", "итог работы"),
                    WordItem("지속성", "устойчивость", "длительность эффекта"),
                    WordItem("분석", "анализ", "разбор данных"),
                    WordItem("가설", "гипотеза", "предположение"),
                    WordItem("결론", "вывод", "финальный итог")
                )
            )
        ),
        minXpToUnlock = 210
    )
}

internal enum class AppSection(val label: String) {
    HOME("Главная"),
    COURSES("Курсы"),
    PRACTICE("Практика")
}
