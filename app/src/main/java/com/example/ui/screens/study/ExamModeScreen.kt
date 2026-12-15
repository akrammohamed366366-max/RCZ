package com.example.ui.screens.study

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ExamQuestion
import com.example.model.TopicBreakdown
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.*
import java.util.Locale
import kotlinx.coroutines.delay

private const val EXAM_TOTAL_SECONDS = 585

@Composable
fun ExamModeScreen(
    deckId: String,
    questions: List<ExamQuestion>,
    onCompleteExam: (correctCount: Int, wrongCount: Int, scorePercent: Int, elapsedSeconds: Int) -> Unit,
    onExit: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val bgSurface = ExamSurface
    val cardSurface = DarkSurfaceSubtle
    val borderCol = DarkBorder
    val textPrimary = DarkOnSurface
    val textMuted = DarkOnSurfaceMuted

    if (questions.isEmpty()) {
        BackHandler { onExit() }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(bgSurface)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
                .testTag("exam_empty_screen"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = strings.noExamQuestions,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onExit,
                colors = ButtonDefaults.buttonColors(containerColor = BrandBlue, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(strings.exitExam)
            }
        }
        return
    }

    var qIdx by remember(deckId) { mutableIntStateOf(0) }
    var selectedOptionIndex by remember(deckId) { mutableStateOf<Int?>(null) }
    val selectedAnswers = remember(deckId) { mutableStateMapOf<Int, Int>() }
    var secondsLeft by remember(deckId) { mutableIntStateOf(EXAM_TOTAL_SECONDS) }
    var showResults by remember(deckId) { mutableStateOf(false) }
    var showReviewMode by remember(deckId) { mutableStateOf(false) }
    var resultSubmitted by remember(deckId) { mutableStateOf(false) }

    fun finishExamNow() {
        if (!resultSubmitted) {
            resultSubmitted = true
            val total = questions.size.coerceAtLeast(1)
            val correctCount = questions.indices.count { i ->
                selectedAnswers[i] == questions[i].correctIndex
            }
            val wrongCount = total - correctCount
            val scorePercent = (correctCount * 100) / total
            val elapsedSeconds = (EXAM_TOTAL_SECONDS - secondsLeft).coerceAtLeast(1)
            onCompleteExam(correctCount, wrongCount, scorePercent, elapsedSeconds)
        }
        showResults = true
    }

    fun resetExam() {
        qIdx = 0
        selectedOptionIndex = null
        selectedAnswers.clear()
        secondsLeft = EXAM_TOTAL_SECONDS
        showResults = false
        showReviewMode = false
        resultSubmitted = false
    }

    BackHandler(enabled = true) {
        when {
            showReviewMode -> showReviewMode = false
            showResults -> onExit()
            else -> Unit
        }
    }

    LaunchedEffect(showResults, deckId) {
        if (!showResults) {
            while (secondsLeft > 0) {
                delay(1000L)
                secondsLeft--
            }
            if (!showResults) {
                finishExamNow()
            }
        }
    }

    if (showResults && showReviewMode) {
        ExamReviewModeView(
            questions = questions,
            selectedAnswers = selectedAnswers,
            bgSurface = bgSurface,
            cardSurface = cardSurface,
            borderCol = borderCol,
            textPrimary = textPrimary,
            textMuted = textMuted,
            onBackToResults = { showReviewMode = false },
        )
        return
    }

    if (showResults) {
        val total = questions.size.coerceAtLeast(1)
        val correctCount = questions.indices.count { i ->
            selectedAnswers[i] == questions[i].correctIndex
        }
        val wrongCount = total - correctCount
        val scorePercent = (correctCount * 100) / total
        val elapsedSec = (EXAM_TOTAL_SECONDS - secondsLeft).coerceAtLeast(1)
        val elapsedStr = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60)

        val ringColor = when {
            scorePercent > 80 -> SuccessGreen
            scorePercent >= 60 -> CoinGold
            else -> DangerRed
        }

        val topicBreakdowns = remember(selectedAnswers.toMap(), questions) {
            questions.groupBy { it.topic }.map { (topic, qs) ->
                val ok = qs.count { q ->
                    val idx = questions.indexOf(q)
                    selectedAnswers[idx] == q.correctIndex
                }
                val pct = (ok * 100) / qs.size.coerceAtLeast(1)
                TopicBreakdown(topic = topic, percent = pct, needsReview = pct < 60)
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(bgSurface)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("exam_results_view"),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                Text(
                    text = strings.examResultTitle,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = textPrimary,
                )
            }

            item {
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .testTag("exam_score_ring"),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 14.dp.toPx()
                        drawArc(
                            color = borderCol,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke),
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = (scorePercent / 100f) * 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$scorePercent%",
                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.Bold),
                            color = ringColor,
                        )
                        Text(
                            text = when {
                                scorePercent > 80 -> strings.excellentPerf
                                scorePercent >= 60 -> strings.goodPerf
                                else -> strings.needsReviewPerf
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = textMuted,
                        )
                    }
                }
            }

            item {
                Surface(
                    color = cardSurface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        ExamStatLine(
                            text = "${strings.correctAnswers}: $correctCount",
                            color = SuccessGreen,
                        )
                        HorizontalDivider(color = borderCol.copy(alpha = 0.6f))
                        ExamStatLine(
                            text = "${strings.wrongAnswers}: $wrongCount",
                            color = DangerRed,
                        )
                        HorizontalDivider(color = borderCol.copy(alpha = 0.6f))
                        ExamStatLine(
                            text = "${strings.timeMetric}: $elapsedStr",
                            color = textPrimary,
                        )
                    }
                }
            }

            item {
                Text(
                    text = strings.topicBreakdownTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            items(topicBreakdowns, key = { it.topic }) { item ->
                val barColor = when {
                    item.percent > 80 -> SuccessGreen
                    item.percent >= 60 -> CoinGold
                    else -> DangerRed
                }
                Surface(
                    color = cardSurface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = item.topic,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${item.percent}%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = barColor,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { item.percent / 100f },
                            color = barColor,
                            trackColor = borderCol,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = { showReviewMode = true },
                        border = BorderStroke(1.dp, BrandBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("exam_review_answers_button"),
                    ) {
                        Text(
                            text = strings.reviewAnswers,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = BrandBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Button(
                        onClick = { resetExam() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BrandBlue,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("exam_retake_button"),
                    ) {
                        Text(
                            text = strings.retakeExam,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            item {
                TextButton(
                    onClick = onExit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("exam_exit_button"),
                ) {
                    Text(
                        text = strings.exitExam,
                        style = MaterialTheme.typography.bodyMedium,
                        color = textMuted,
                    )
                }
            }
        }
        return
    }

    val currentQuestion = questions[qIdx]
    val timerUrgent = secondsLeft < 60
    val timerText = String.format(Locale.US, "%02d:%02d", secondsLeft / 60, secondsLeft % 60)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgSurface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("exam_mode_screen"),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "${strings.questionCounterPrefix} ${qIdx + 1} / ${questions.size}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .testTag("exam_countdown_timer"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Timer,
                        contentDescription = strings.timeLeftDesc,
                        tint = if (timerUrgent) DangerRed else BrandBlue,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = timerText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (timerUrgent) DangerRed else textPrimary,
                    )
                }

                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Surface(
                        color = PremiumViolet.copy(alpha = 0.18f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, PremiumViolet),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.TrackChanges,
                                contentDescription = null,
                                tint = PremiumViolet,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = strings.examMode,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = PremiumViolet,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (qIdx + 1).toFloat() / questions.size.toFloat() },
                color = BrandBlue,
                trackColor = borderCol,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = cardSurface),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, borderCol),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("exam_question_card"),
            ) {
                Text(
                    text = currentQuestion.question,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = textPrimary,
                    modifier = Modifier.padding(20.dp),
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                currentQuestion.options.take(4).forEachIndexed { idx, optText ->
                    val isSelected = selectedOptionIndex == idx
                    OutlinedCard(
                        onClick = { selectedOptionIndex = idx },
                        colors = CardDefaults.outlinedCardColors(
                            containerColor = if (isSelected) BrandBlue.copy(alpha = 0.15f) else cardSurface,
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BrandBlue else borderCol,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .testTag("exam_option_$idx"),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = optText,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = textPrimary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        if (selectedOptionIndex != null) {
            Button(
                onClick = {
                    selectedAnswers[qIdx] = selectedOptionIndex!!
                    if (qIdx + 1 >= questions.size) {
                        finishExamNow()
                    } else {
                        qIdx++
                        selectedOptionIndex = null
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = BrandBlue,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("exam_next_button"),
            ) {
                Text(
                    text = if (qIdx + 1 >= questions.size) strings.finishExam else strings.next,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        } else {
            Spacer(modifier = Modifier.height(52.dp))
        }
    }
}

@Composable
private fun ExamStatLine(
    text: String,
    color: Color,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
        color = color,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ExamReviewModeView(
    questions: List<ExamQuestion>,
    selectedAnswers: Map<Int, Int>,
    bgSurface: Color,
    cardSurface: Color,
    borderCol: Color,
    textPrimary: Color,
    textMuted: Color,
    onBackToResults: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgSurface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("exam_review_mode_view"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBackToResults,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("exam_review_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = strings.back,
                    tint = textPrimary,
                )
            }
            Text(
                text = strings.reviewAnswers,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = textPrimary,
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            itemsIndexed(questions, key = { idx, q -> "${q.id}_$idx" }) { idx, q ->
                val chosen = selectedAnswers[idx]
                Card(
                    colors = CardDefaults.cardColors(containerColor = cardSurface),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, borderCol),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${idx + 1}. ${q.question}",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = textPrimary,
                        )

                        q.options.forEachIndexed { optIdx, optText ->
                            val isCorrect = optIdx == q.correctIndex
                            val isWrongChosen = chosen == optIdx && optIdx != q.correctIndex
                            val optBorder = when {
                                isCorrect -> SuccessGreen
                                isWrongChosen -> DangerRed
                                else -> borderCol
                            }
                            val optBg = when {
                                isCorrect -> SuccessGreen.copy(alpha = 0.16f)
                                isWrongChosen -> DangerRed.copy(alpha = 0.16f)
                                else -> bgSurface
                            }
                            Surface(
                                color = optBg,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, optBorder),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = optText,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isCorrect || isWrongChosen) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = when {
                                            isCorrect -> SuccessGreen
                                            isWrongChosen -> DangerRed
                                            else -> textPrimary
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isCorrect) {
                                        Icon(
                                            imageVector = Icons.Outlined.CheckCircle,
                                            contentDescription = strings.correctAnswers,
                                            tint = SuccessGreen,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else if (isWrongChosen) {
                                        Icon(
                                            imageVector = Icons.Outlined.Cancel,
                                            contentDescription = strings.wrongAnswers,
                                            tint = DangerRed,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        if (!q.explanation.isNullOrBlank()) {
                            Surface(
                                color = BrandBlue.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, BrandBlue.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "${strings.explanationPrefix} ${q.explanation}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textMuted,
                                    modifier = Modifier.padding(10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
