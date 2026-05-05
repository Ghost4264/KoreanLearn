package com.example.koreanlearn

import android.os.Build
import android.os.Bundle
import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOut
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import com.example.koreanlearn.ui.theme.KoreanLearnTheme
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

import com.example.koreanlearn.BuildConfig
import com.example.koreanlearn.core.*
import com.example.koreanlearn.data.*
import com.example.koreanlearn.ui.LocalAppUiSounds
import com.example.koreanlearn.ui.ToneAppUiSounds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoLivesAlertDialog(
    progress: ProgressState,
    onNavigateHome: () -> Unit
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (isActive) {
            nowMillis = System.currentTimeMillis()
            delay(250)
        }
    }

    val message = if (progress.heartsCooldownUntilMillis > nowMillis) {
        "Новые уроки временно недоступны. Полное восстановление (+${HeartsRegenChunk} жизни) через ${formatRemainingCountdown(progress.heartsCooldownUntilMillis, nowMillis)}."
    } else {
        "Сейчас восстанавливаем жизни… Если старт всё ещё недоступен, подождите секунду."
    }

    AlertDialog(
        onDismissRequest = onNavigateHome,
        title = {
            Text(
                text = "Жизни закончились",
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        },
        confirmButton = {
            AppPrimaryButton(text = "На главную", onClick = onNavigateHome)
        },
        shape = RoundedCornerShape(CardCorner)
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KoreanLearnTheme {
                KoreanLearningApp()
            }
        }
    }
}

@Composable
private fun KoreanLearningApp() {
    val context = LocalContext.current
    val progressRepository = remember { ProgressRepository(context) }
    var progress by remember {
        mutableStateOf(
            migrateHeartTiming(progressRepository.load(), System.currentTimeMillis())
                .let { refreshHeartMechanics(it, System.currentTimeMillis()) }
        )
    }

    var currentSection by remember { mutableStateOf(AppSection.HOME) }
    var selectedCourse by remember { mutableStateOf(progress.activeCourse) }
    var selectedLessonId by remember { mutableStateOf(progress.activeLessonId) }
    var onboardingCompleted by remember { mutableStateOf(progress.onboardingCompleted) }

    val progressRef = rememberUpdatedState(progress)
    val repoRef = rememberUpdatedState(progressRepository)

    val uiSounds = remember { ToneAppUiSounds(context) }
    DisposableEffect(Unit) {
        onDispose { uiSounds.release() }
    }

    CompositionLocalProvider(LocalAppUiSounds provides uiSounds) {
        LaunchedEffect(Unit) {
            while (isActive) {
                delay(1_000)
                val now = System.currentTimeMillis()
                val latest = progressRef.value
                val refreshed = refreshHeartMechanics(latest, now)
                if (refreshed != latest) {
                    progress = refreshed
                    repoRef.value.save(refreshed)
                }
            }
        }

        Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (!onboardingCompleted) {
                return@Scaffold
            }
            val tabSounds = LocalAppUiSounds.current
            NavigationBar(
                modifier = Modifier,
                tonalElevation = 0.dp,
                containerColor = MaterialTheme.colorScheme.surface,
                windowInsets = NavigationBarDefaults.windowInsets
            ) {
                AppSection.entries.forEach { section ->
                    NavigationBarItem(
                        selected = currentSection == section,
                        onClick = {
                            tabSounds.playButtonTap()
                            currentSection = section
                        },
                        label = { Text(section.label) },
                        icon = { SectionIcon(section = section) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = Color.Transparent
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            color = MaterialTheme.colorScheme.background
        ) {
            if (!onboardingCompleted) {
                OnboardingScreen(
                    onFinish = {
                        onboardingCompleted = true
                        progress = progress.copy(onboardingCompleted = true)
                        progressRepository.save(progress)
                    }
                )
                return@Surface
            }

            when (currentSection) {
                AppSection.HOME -> HomeScreen(
                    progress = progress,
                    onOpenCourses = { currentSection = AppSection.COURSES }
                )

                AppSection.COURSES -> CoursesScreen(
                    onStartLesson = onStartLesson@{ level, lessonId ->
                        val now = System.currentTimeMillis()
                        val refreshed = refreshHeartMechanics(progress, now)
                        if (refreshed.lives <= 0) {
                            progress = refreshed
                            progressRepository.save(refreshed)
                            return@onStartLesson
                        }
                        if (refreshed.xp < level.minXpToUnlock) {
                            return@onStartLesson
                        }
                        selectedCourse = level
                        selectedLessonId = lessonId
                        progress = refreshed.copy(
                            activeCourse = level,
                            activeLessonId = lessonId
                        )
                        progressRepository.save(progress)
                        currentSection = AppSection.PRACTICE
                    },
                    progress = progress,
                    onNavigateHome = { currentSection = AppSection.HOME }
                )

                AppSection.PRACTICE -> {
                    if (selectedCourse == null || selectedLessonId == null) {
                        EmptyPracticeScreen(onGoToCourses = { currentSection = AppSection.COURSES })
                    } else {
                        val lesson = selectedCourse!!.lessons.firstOrNull { it.id == selectedLessonId }
                        if (lesson == null) {
                            EmptyPracticeScreen(onGoToCourses = { currentSection = AppSection.COURSES })
                            return@Surface
                        }
                        val practiceSnapshot =
                            refreshHeartMechanics(progress, System.currentTimeMillis())
                        val blockedByXp = practiceSnapshot.xp < selectedCourse!!.minXpToUnlock
                        val blockedByHearts = practiceSnapshot.lives <= 0

                        Box(modifier = Modifier.fillMaxSize()) {
                            when {
                                blockedByXp ->
                                    EmptyPracticeScreen(onGoToCourses = { currentSection = AppSection.COURSES })

                                blockedByHearts ->
                                    Surface(
                                        modifier = Modifier.fillMaxSize(),
                                        color = MaterialTheme.colorScheme.background
                                    ) {}

                                else ->
                                    LearningScreen(
                                        level = selectedCourse!!,
                                        lesson = lesson,
                                        currentLives = practiceSnapshot.lives,
                                        onChangeLesson = { currentSection = AppSection.COURSES },
                                        onLessonCompleted = { course, lessonId, correct, wrong ->
                                            val now = System.currentTimeMillis()
                                            val baseline = refreshHeartMechanics(progress, now)
                                            val completed = baseline.completedLessonKeys.toMutableSet()
                                            completed.add("${course.name}:$lessonId")
                                            val updatedStreak = if (wrong == 0) baseline.streakDays + 1 else 0
                                            val lifePenalty = if (wrong > 0) 1 else 0
                                            val lifeRecovery = if (wrong == 0) 1 else 0
                                            val updatedLivesRaw = baseline.lives - lifePenalty + lifeRecovery
                                            val heartAdjusted = applyLessonHeartDelta(baseline, updatedLivesRaw, now)
                                            val streakBonus = updatedStreak * 2
                                            val perfectBonus = if (wrong == 0) 15 else 0
                                            val statKey = lessonAnalyticsKey(course, lessonId)
                                            progress = heartAdjusted.copy(
                                                completedLessonKeys = completed,
                                                xp = baseline.xp + (correct * 10) + streakBonus + perfectBonus,
                                                streakDays = updatedStreak,
                                                lessonCorrectTotals = mergeIntTotals(
                                                    baseline.lessonCorrectTotals,
                                                    statKey,
                                                    correct
                                                ),
                                                lessonWrongTotals = mergeIntTotals(
                                                    baseline.lessonWrongTotals,
                                                    statKey,
                                                    wrong
                                                )
                                            )
                                            progressRepository.save(progress)
                                        },
                                        onLessonTimeAccumulated = { lvl, lessonId, millis ->
                                            val key = lessonAnalyticsKey(lvl, lessonId)
                                            val latest = refreshHeartMechanics(progress, System.currentTimeMillis())
                                            progress = latest.copy(
                                                lessonTimeMillisTotal = mergeLongTotals(
                                                    latest.lessonTimeMillisTotal,
                                                    key,
                                                    millis
                                                )
                                            )
                                            progressRepository.save(progress)
                                        }
                                    )
                            }

                            if (blockedByHearts && !blockedByXp) {
                                NoLivesAlertDialog(
                                    progress = practiceSnapshot,
                                    onNavigateHome = { currentSection = AppSection.HOME }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun HomeScreen(progress: ProgressState, onOpenCourses: () -> Unit) {
    val koreaFacts = remember {
        listOf(
            "Факт: корейский алфавит хангыль был создан в 1443 году.",
            "Факт: в корейском языке есть разные уровни вежливости.",
            "Факт: слово \"안녕하세요\" буквально связано с пожеланием спокойствия."
        )
    }
    val factIndex = remember { mutableIntStateOf(0) }
    val welcomeTips = remember {
        listOf(
            "Совет дня: проговаривайте слово вслух 2-3 раза.",
            "Совет дня: учите слова маленькими порциями, но ежедневно.",
            "Совет дня: сначала запомните слово, потом его контекст."
        )
    }

    val homeScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenPadding)
            .padding(top = ScreenPadding, bottom = ScreenPadding),
        verticalArrangement = Arrangement.Top
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(homeScroll)
        ) {
        Text(
            text = "KoreanLearn",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Короткие ежедневные уроки корейского языка в игровом формате.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = SectionSpacing)
        )

        AnimatedVisibility(
            visible = true,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 4 })
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
                shape = RoundedCornerShape(CardCorner),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Общая информация", fontWeight = FontWeight.Bold)
                    Text("Приложение тренирует словарный запас через короткие уроки и тесты.")
                Text("Структура: 3 уровня, в каждом по 2 урока; средний и продвинутый открываются за XP.")
                Text("Практика: перевод слов с итоговой проверкой в конце урока.")
                    Text(koreaFacts[factIndex.intValue])
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SectionSpacing),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SmallMetricCard(
                title = "Версия",
                value = BuildConfig.VERSION_NAME,
                modifier = Modifier.weight(1f)
            )
            SmallMetricCard(
                title = "Серия",
                value = "${progress.streakDays}д",
                modifier = Modifier.weight(1f)
            )
            SmallMetricCard(
                title = "Курсы",
                value = CourseLevel.entries.size.toString(),
                modifier = Modifier.weight(1f)
            )
        }

        XpProgressCard(xp = progress.xp, lives = progress.lives)

        LearningAnalyticsCard(progress = progress)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = SectionSpacing),
            shape = RoundedCornerShape(CardCorner),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Мини-совет", fontWeight = FontWeight.Bold)
                Text(welcomeTips[factIndex.intValue % welcomeTips.size])
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        }

        AppSecondaryButton(
            text = "Открыть курсы",
            onClick = onOpenCourses,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
        )
    }
}

@Composable
private fun CoursesScreen(
    onStartLesson: (CourseLevel, String) -> Unit,
    progress: ProgressState,
    onNavigateHome: () -> Unit
) {
    val levels = remember { CourseLevel.entries }
    val lessonsLocked = progress.lives <= 0

    if (lessonsLocked) {
        NoLivesAlertDialog(progress = progress, onNavigateHome = onNavigateHome)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = ScreenPadding, vertical = ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing)
    ) {
        item {
            Text(
                text = "Курсы",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Выберите уровень и начните занятие.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
            )
            ActiveCourseCard(progress = progress)
        }

        items(levels) { level ->
            CourseCard(
                level = level,
                activeLessonId = if (progress.activeCourse == level) progress.activeLessonId else null,
                completedLessonKeys = progress.completedLessonKeys,
                lessonActionsEnabled = !lessonsLocked,
                playerXp = progress.xp,
                onStartLesson = { lessonId -> onStartLesson(level, lessonId) }
            )
        }
    }
}

@Composable
private fun EmptyPracticeScreen(onGoToCourses: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(ScreenPadding)
    ) {
        Card(
            shape = RoundedCornerShape(CardCorner),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(SectionSpacing)
            ) {
                Text("Практика", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Выберите курс, чтобы начать обучение.")
                AppPrimaryButton(text = "Выбрать курс", onClick = onGoToCourses)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CourseCard(
    level: CourseLevel,
    activeLessonId: String?,
    completedLessonKeys: Set<String>,
    lessonActionsEnabled: Boolean,
    playerXp: Int,
    onStartLesson: (String) -> Unit
) {
    val courseUnlocked = playerXp >= level.minXpToUnlock
    val canStartLesson = lessonActionsEnabled && courseUnlocked
    val lockOverlayInteraction = remember(level) { MutableInteractionSource() }

    val lockedBackdropModifier =
        if (!courseUnlocked) {
            Modifier
                .graphicsLayer { alpha = 0.52f }
                .then(
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Modifier.blur(12.dp)
                    } else {
                        Modifier
                    }
                )
        } else {
            Modifier
        }

    Card(
        modifier = Modifier.animateContentSize(),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = level.cardColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 176.dp)
                    .padding(16.dp)
                    .then(lockedBackdropModifier),
                verticalArrangement = Arrangement.spacedBy(SectionSpacing)
            ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = level.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = level.description,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "Темы: ${level.topics}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Уроки курса",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold
                )
                level.lessons.forEach { lesson ->
                    val key = "${level.name}:${lesson.id}"
                    val isCompleted = completedLessonKeys.contains(key)
                    val isActive = lesson.id == activeLessonId

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lesson.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = lesson.description,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            AppPrimaryButton(
                                text = when {
                                    !courseUnlocked -> if (level.minXpToUnlock > 0) "${level.minXpToUnlock}+ XP" else "Недоступно"
                                    !lessonActionsEnabled -> "Недоступно"
                                    isCompleted -> "Повтор"
                                    isActive -> "Продолжить"
                                    else -> "Начать"
                                },
                                onClick = { onStartLesson(lesson.id) },
                                enabled = canStartLesson,
                                containerColor = if (isCompleted) Color(0xFF46A302) else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            }

            if (!courseUnlocked) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clip(RoundedCornerShape(CardCorner))
                        .clickable(
                            interactionSource = lockOverlayInteraction,
                            indication = null
                        ) { }
                        .background(Color.Black.copy(alpha = 0.32f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 28.dp)
                    ) {
                        Text(text = "🔒", fontSize = 46.sp, color = Color.White)
                        Text(
                            text = "Необходимо ${level.minXpToUnlock} XP",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveCourseCard(progress: ProgressState) {
    val activeCourse = progress.activeCourse
    val activeLesson = activeCourse?.lessons?.firstOrNull { it.id == progress.activeLessonId }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(
            containerColor = if (activeCourse == null) MaterialTheme.colorScheme.surface else activeCourse.cardColor
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .size(12.dp)
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(50),
                color = if (activeCourse == null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
            ) {}
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Активный курс", fontWeight = FontWeight.Bold)
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Курс", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = activeCourse?.title ?: "Пока не выбран",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text("Урок", style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = activeLesson?.title ?: "Не выбран",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingScreen(onFinish: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing)
    ) {
        Spacer(modifier = Modifier.height(24.dp))
        Text("Добро пожаловать в KoreanLearn", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
        Card(
            shape = RoundedCornerShape(CardCorner),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Что вас ждет", fontWeight = FontWeight.Bold)
                Text("• Уроки по уровням: начальный, средний, продвинутый.")
                Text("• Несколько типов заданий: ввод перевода и выбор ответа.")
                Text("• Озвучка корейских слов и итоговый разбор ошибок.")
                Text("• XP открывает более сложные курсы, растёт ваш ранг и мотивирует вместе с серией и жизнями.")
            }
        }
        Spacer(modifier = Modifier.weight(1f))
        AppPrimaryButton(
            text = "Начать обучение",
            onClick = onFinish,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun LearningScreen(
    level: CourseLevel,
    lesson: Lesson,
    currentLives: Int,
    onChangeLesson: () -> Unit,
    onLessonCompleted: (CourseLevel, String, Int, Int) -> Unit,
    onLessonTimeAccumulated: (CourseLevel, String, Long) -> Unit
) {
    DisposableEffect(level.name, lesson.id) {
        val startedAt = System.currentTimeMillis()
        onDispose {
            val elapsed = System.currentTimeMillis() - startedAt
            if (elapsed > 0L) {
                onLessonTimeAccumulated(level, lesson.id, elapsed)
            }
        }
    }

    var index by remember(level, lesson.id) { mutableIntStateOf(0) }
    var answer by remember(level, lesson.id) { mutableStateOf("") }
    var selectedOption by remember(level, lesson.id) { mutableStateOf("") }
    var attemptsCount by remember(level, lesson.id) { mutableIntStateOf(0) }
    var lessonCompleted by remember(level, lesson.id) { mutableStateOf(false) }
    var completionSaved by remember(level, lesson.id) { mutableStateOf(false) }
    val results = remember(level, lesson.id) { mutableStateListOf<AnswerResult>() }
    val lessonFacts = remember {
        listOf(
            "Факт: в корейском языке порядок слов обычно SOV (подлежащее-дополнение-сказуемое).",
            "Факт: частица в корейском показывает роль слова в предложении.",
            "Факт: вежливая форма речи используется чаще в повседневном общении.",
            "Факт: одно и то же слово может звучать по-разному в зависимости от контекста.",
            "Факт: хангыль состоит из блоков, а не отдельных букв в строку."
        )
    }
    var factIndex by remember(level, lesson.id) { mutableIntStateOf((lessonFacts.indices).random()) }

    val words = lesson.words
    val currentWord = words[index]
    val questionType = remember(index) {
        if (index % 2 == 0) QuestionType.TEXT_INPUT else QuestionType.MULTIPLE_CHOICE
    }
    val options = remember(index) { buildOptions(currentWord, words) }
    val ttsHelper = rememberTextToSpeech()
    val uiSounds = LocalAppUiSounds.current
    val progress = (attemptsCount.toFloat() / words.size).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "lessonProgress"
    )

    val interactionsLocked = currentLives <= 0 && !lessonCompleted

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(level.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(lesson.title, style = MaterialTheme.typography.titleMedium)
            }
            AppSecondaryButton(text = "К урокам", onClick = onChangeLesson)
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50)),
        )

        Text("Прогресс: $attemptsCount/${words.size}")
        HeartsBar(lives = currentLives)

        if (lessonCompleted) {
            if (!completionSaved) {
                val correct = results.count { it.isCorrect }
                val wrong = results.size - correct
                onLessonCompleted(level, lesson.id, correct, wrong)
                completionSaved = true
            }
            val correctCount = results.count { it.isCorrect }
            val wrongCount = results.size - correctCount

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        shape = RoundedCornerShape(CardCorner),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                "Урок завершен!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text("Итог: $correctCount верных / $wrongCount неверных.")
                            AppPrimaryButton(
                                text = "Пройти урок снова",
                                enabled = currentLives > 0,
                                onClick = {
                                    index = 0
                                    answer = ""
                                    selectedOption = ""
                                    attemptsCount = 0
                                    lessonCompleted = false
                                    completionSaved = false
                                    results.clear()
                                }
                            )
                        }
                    }
                }

                itemsIndexed(results) { idx, item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Слово ${idx + 1}: ${item.korean}", fontWeight = FontWeight.Bold)
                                Text(
                                    text = if (item.isCorrect) "✓" else "✗",
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (item.isCorrect) Color(0xFF2E7D32) else Color(0xFFC62828)
                                )
                            }
                            Text("Ваш ответ: ${item.userAnswer.ifBlank { "—" }}")
                            if (!item.isCorrect) {
                                Text("Правильный ответ: ${item.correctAnswer}")
                            }
                        }
                    }
                }
            }
            return@Column
        }

        Card(
            shape = RoundedCornerShape(CardCorner),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Переведите слово:", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = currentWord.korean,
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.ExtraBold
                )
                AppSecondaryButton(
                    text = "Озвучить",
                    enabled = !interactionsLocked,
                    onClick = { ttsHelper.speak(currentWord.korean) }
                )
                Text("Подсказка: ${currentWord.hint}")
            }
        }

        if (questionType == QuestionType.TEXT_INPUT) {
            OutlinedTextField(
                value = answer,
                onValueChange = { answer = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !interactionsLocked,
                label = { Text("Ваш перевод") },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Text,
                    imeAction = ImeAction.Done
                ),
                singleLine = true
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Выберите правильный вариант", fontWeight = FontWeight.Bold)
                options.forEach { option ->
                    val isSelected = selectedOption == option
                    Button(
                        onClick = {
                            uiSounds.playButtonTap()
                            selectedOption = option
                        },
                        enabled = !interactionsLocked,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(option)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppPrimaryButton(
                text = if (index == words.lastIndex) "Завершить урок" else "Дальше",
                enabled = !interactionsLocked,
                onClick = {
                    val userAnswer = if (questionType == QuestionType.TEXT_INPUT) answer.trim() else selectedOption
                    val isCorrect = isAnswerCorrect(userAnswer, currentWord)
                    results.add(
                        AnswerResult(
                            korean = currentWord.korean,
                            userAnswer = userAnswer,
                            correctAnswer = currentWord.translation,
                            isCorrect = isCorrect
                        )
                    )
                    attemptsCount++
                    if (index == words.lastIndex) {
                        lessonCompleted = true
                    } else {
                        index += 1
                        answer = ""
                        selectedOption = ""
                        factIndex = (lessonFacts.indices).random()
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(level.cardColor)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BoxMark()
            Text(lessonFacts[factIndex])
        }
    }
}

@Composable
private fun BoxMark() {
    Surface(
        modifier = Modifier.size(16.dp),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primary
    ) {}
}

@Composable
private fun SectionIcon(section: AppSection) {
    val icon = when (section) {
        AppSection.HOME -> Icons.Filled.Home
        AppSection.COURSES -> Icons.Filled.List
        AppSection.PRACTICE -> Icons.Filled.PlayArrow
    }
    Icon(
        imageVector = icon,
        contentDescription = section.label,
        modifier = Modifier.size(18.dp)
    )
}

@Composable
private fun SmallMetricCard(title: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun XpProgressCard(xp: Int, lives: Int, modifier: Modifier = Modifier) {
    val tier = remember(xp) { currentXpTier(xp) }
    val nextTier = remember(xp) { nextXpTier(xp) }
    val targetFrac = remember(xp) { xpProgressFractionTowardNextTier(xp) }
    val animatedFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = tween(durationMillis = 400),
        label = "xpTierProgress"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = SectionSpacing),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Опыт (XP)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = xp.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Text(
                            text = tier.title,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Жизни",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HeartsBar(lives = lives)
                    }
                }
            }

            if (nextTier != null) {
                LinearProgressIndicator(
                    progress = { animatedFrac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                )
                Text(
                    text = "До ранга «${nextTier.title}»: ещё ${nextTier.minXp - xp} XP",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Вы на высшем ранге — продолжайте закреплять материал.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AnalyticsLearningGraph(
    progress: ProgressState,
    totalLessons: Int,
    completedCount: Int,
    animatedOverallFrac: Float,
    modifier: Modifier = Modifier
) {
    val levels = CourseLevel.entries
    val targetFracs = levels.map { level ->
        val done = level.lessons.count { lesson ->
            progress.completedLessonKeys.contains("${level.name}:${lesson.id}")
        }
        if (level.lessons.isEmpty()) 0f else done.toFloat() / level.lessons.size.toFloat()
    }
    val animatedBars = List(levels.size) { i ->
        animateFloatAsState(
            targetValue = targetFracs[i],
            animationSpec = tween(550),
            label = "analyticsBar$i"
        ).value
    }
    val primary = MaterialTheme.colorScheme.primary
    val outlineSoft = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Граф обучения",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Уроков пройдено: $completedCount из $totalLessons",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${(animatedOverallFrac * 100f).toInt()}%",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            LinearProgressIndicator(
                progress = { animatedOverallFrac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(164.dp)
            ) {
                val baseY = size.height - 28.dp.toPx()
                val chartTopPad = 14.dp.toPx()
                val maxBarH = (baseY - chartTopPad).coerceAtLeast(1f)
                val n = levels.size
                val slotW = size.width / n.toFloat()
                val barW = slotW * 0.36f

                drawLine(
                    color = outlineSoft,
                    start = Offset(0f, baseY),
                    end = Offset(size.width, baseY),
                    strokeWidth = 2.dp.toPx()
                )

                val tops = mutableListOf<Offset>()
                levels.forEachIndexed { i, level ->
                    val frac = animatedBars[i]
                    val cx = slotW * i + slotW / 2f
                    val barH = maxBarH * frac
                    val left = cx - barW / 2f
                    val top = baseY - barH
                    drawRoundRect(
                        color = level.cardColor.copy(alpha = 0.92f),
                        topLeft = Offset(left, top),
                        size = Size(barW, barH.coerceAtLeast(0f)),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    tops += Offset(cx, top)
                }

                if (tops.size >= 2) {
                    val path = Path().apply {
                        moveTo(tops.first().x, tops.first().y)
                        for (j in 1 until tops.size) {
                            lineTo(tops[j].x, tops[j].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = primary.copy(alpha = 0.58f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                tops.forEach { p ->
                    drawCircle(
                        color = primary,
                        radius = 5.dp.toPx(),
                        center = p
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                levels.forEach { level ->
                    val done = level.lessons.count { lesson ->
                        progress.completedLessonKeys.contains("${level.name}:${lesson.id}")
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = courseLevelChartCaption(level),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "${done}/${level.lessons.size}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsAnswerRatioStrip(
    correct: Int,
    wrong: Int,
    modifier: Modifier = Modifier
) {
    val total = correct + wrong
    val targetFrac = if (total > 0) correct.toFloat() / total.toFloat() else 0f
    val animatedFrac by animateFloatAsState(
        targetValue = targetFrac,
        animationSpec = tween(420),
        label = "answerRatioStrip"
    )
    val green = Color(0xFF2E7D32)
    val red = Color(0xFFC62828)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = "Граф ответов (выбранный урок)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(RoundedCornerShape(50))
        ) {
            val w = size.width
            val gw = w * animatedFrac
            val r = size.height / 2f
            if (gw > 0f) {
                drawRoundRect(
                    color = green,
                    topLeft = Offset.Zero,
                    size = Size(gw, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
            val rw = w - gw
            if (rw > 0f) {
                drawRoundRect(
                    color = red,
                    topLeft = Offset(gw, 0f),
                    size = Size(rw, size.height),
                    cornerRadius = CornerRadius(r, r)
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Верные · ${(animatedFrac * 100f).roundToInt()}% ($correct)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = green
            )
            Text(
                text = "Неверные · ${((1f - animatedFrac) * 100f).roundToInt()}% ($wrong)",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = red
            )
        }
    }
}

@Composable
private fun LearningAnalyticsCard(progress: ProgressState, modifier: Modifier = Modifier) {
    val totalLessons = CourseLevel.entries.sumOf { it.lessons.size }
    val completedCount = progress.completedLessonKeys.size
    val completionFrac = if (totalLessons > 0) completedCount.toFloat() / totalLessons.toFloat() else 0f
    val animatedCompletion by animateFloatAsState(
        targetValue = completionFrac.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 450),
        label = "analyticsLessonCompletion"
    )
    val wordsStudied = remember(progress.completedLessonKeys) {
        wordsTouchedInCompletedLessons(progress.completedLessonKeys)
    }
    val activeLessonTitle = progress.activeCourse?.lessons
        ?.firstOrNull { it.id == progress.activeLessonId }
        ?.title

    var detailCourse by remember {
        mutableStateOf(progress.activeCourse ?: CourseLevel.BEGINNER)
    }
    var detailLesson by remember {
        mutableStateOf(
            (progress.activeCourse ?: CourseLevel.BEGINNER).lessons.firstOrNull {
                it.id == progress.activeLessonId
            } ?: (progress.activeCourse ?: CourseLevel.BEGINNER).lessons.first()
        )
    }
    var courseMenuExpanded by remember { mutableStateOf(false) }
    var lessonMenuExpanded by remember { mutableStateOf(false) }

    val detailKey = lessonAnalyticsKey(detailCourse, detailLesson.id)
    val ansCorrect = progress.lessonCorrectTotals[detailKey] ?: 0
    val ansWrong = progress.lessonWrongTotals[detailKey] ?: 0
    val ansTotal = ansCorrect + ansWrong
    val lessonMs = progress.lessonTimeMillisTotal[detailKey] ?: 0L

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = SectionSpacing),
        shape = RoundedCornerShape(CardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = CardBorderAlpha)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Аналитика обучения",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold
            )

            AnalyticsLearningGraph(
                progress = progress,
                totalLessons = totalLessons,
                completedCount = completedCount,
                animatedOverallFrac = animatedCompletion
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Детализация по уроку",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        AppSecondaryButton(
                            text = detailCourse.title,
                            onClick = { courseMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = courseMenuExpanded,
                            onDismissRequest = { courseMenuExpanded = false }
                        ) {
                            CourseLevel.entries.forEach { lvl ->
                                DropdownMenuItem(
                                    text = { Text(lvl.title) },
                                    onClick = {
                                        detailCourse = lvl
                                        detailLesson = lvl.lessons.first()
                                        courseMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        AppSecondaryButton(
                            text = detailLesson.title,
                            onClick = { lessonMenuExpanded = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        DropdownMenu(
                            expanded = lessonMenuExpanded,
                            onDismissRequest = { lessonMenuExpanded = false }
                        ) {
                            detailCourse.lessons.forEach { ls ->
                                DropdownMenuItem(
                                    text = { Text(ls.title) },
                                    onClick = {
                                        detailLesson = ls
                                        lessonMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                if (ansTotal > 0) {
                    AnalyticsAnswerRatioStrip(correct = ansCorrect, wrong = ansWrong)
                } else {
                    Text(
                        text = "Пока нет ответов для этого урока — завершите урок хотя бы один раз.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Время на уроке",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatStudyDuration(lessonMs),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Суммируется за все заходы на экран урока до выхода (в другую вкладку или список курсов).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Показатели",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                AnalyticsStatRow(label = "Слов в пройденных уроках", value = wordsStudied.toString())
                AnalyticsStatRow(
                    label = "Серия без ошибок",
                    value = "${progress.streakDays} дн."
                )
                AnalyticsStatRow(
                    label = "Жизни",
                    value = "${progress.lives} / $MaxLives"
                )
                AnalyticsStatRow(
                    label = "Активный урок",
                    value = activeLessonTitle ?: "не выбран"
                )
            }
        }
    }
}

@Composable
private fun AnalyticsStatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun HeartsBar(lives: Int, maxLives: Int = MaxLives) {
    val uiSounds = LocalAppUiSounds.current
    var stablePrevLives by remember { mutableIntStateOf(lives) }
    var pulseTarget by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(lives) {
        if (lives != stablePrevLives) {
            if (lives < stablePrevLives) {
                uiSounds.playHeartLost()
            }
            pulseTarget = 1f
            delay(520)
            pulseTarget = 0f
            stablePrevLives = lives
        }
    }

    val pulse by animateFloatAsState(
        targetValue = pulseTarget,
        animationSpec = tween(durationMillis = 520, easing = EaseInOut),
        label = "heartPulse"
    )

    val idle = rememberInfiniteTransition(label = "heartIdle")
    val idlePulse by idle.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idlePulse"
    )

    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(maxLives) { index ->
            val isFilled = index < lives
            val tint by animateColorAsState(
                targetValue = if (isFilled) Color(0xFFD32F2F) else Color(0xFFBDBDBD),
                animationSpec = tween(durationMillis = 220),
                label = "heartTint"
            )

            val lostHere = pulse > 0.02f && index == stablePrevLives - 1 && lives < stablePrevLives
            val gainedHere = pulse > 0.02f && index == lives - 1 && lives > stablePrevLives

            val extraScale =
                when {
                    lostHere -> 1f + (0.42f * pulse)
                    gainedHere -> 1f + (0.28f * pulse)
                    isFilled -> idlePulse
                    else -> 1f
                }

            val shake = if (lostHere) (8f * (1f - pulse)) else 0f

            Icon(
                imageVector = if (isFilled) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = if (isFilled) "Оставшаяся жизнь" else "Потраченная жизнь",
                tint = tint,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        translationX = shake
                        scaleX = extraScale
                        scaleY = extraScale
                    }
            )
        }
    }
}

@Composable
private fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary
) {
    val uiSounds = LocalAppUiSounds.current
    Button(
        onClick = {
            uiSounds.playButtonTap()
            onClick()
        },
        enabled = enabled,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Text(text)
    }
}

@Composable
private fun AppSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val uiSounds = LocalAppUiSounds.current
    Button(
        onClick = {
            uiSounds.playButtonTap()
            onClick()
        },
        enabled = enabled,
        modifier = modifier.heightIn(min = 46.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.secondary,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        )
    ) {
        Text(text)
    }
}

@Preview(showBackground = true)
@Composable
fun KoreanLearnPreview() {
    KoreanLearnTheme {
        KoreanLearningApp()
    }
}

@Composable
private fun rememberTextToSpeech(): TtsHelper {
    val context = LocalContext.current
    val helper = remember { TtsHelper(context) }
    DisposableEffect(Unit) {
        onDispose {
            helper.shutdown()
        }
    }
    return helper
}

private class TtsHelper(context: Context) {
    private var ready = false
    private val tts: TextToSpeech = TextToSpeech(context) { status ->
        ready = status == TextToSpeech.SUCCESS
    }

    init {
        tts.language = Locale.KOREAN
    }

    fun speak(text: String) {
        if (ready) {
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "korean_word")
        }
    }

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}