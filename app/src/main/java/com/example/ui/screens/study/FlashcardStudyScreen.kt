package com.example.ui.screens.study

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.Deck
import com.example.model.Flashcard
import com.example.ui.components.RczBackButton
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.LocalRczColors
import kotlinx.coroutines.delay

@Composable
fun FlashcardStudyScreen(
    deckId: String,
    deck: Deck?,
    remoteCards: List<Flashcard>,
    isDark: Boolean,
    onLoadDeckCards: (String) -> Unit,
    onToggleTheme: () -> Unit,
    onRateCard: (card: Flashcard, rating: String) -> Unit,
    onSessionCompleted: (deckTitle: String, totalCards: Int, accuracyPercent: Int, ratedCount: Int) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current

    LaunchedEffect(deckId) {
        onLoadDeckCards(deckId)
    }

    val resolvedTitle = deck?.title ?: "مذاكرة البطاقات"
    val sourceCards = remember(remoteCards, deck?.cards) {
        val list = if (remoteCards.isNotEmpty()) remoteCards else deck?.cards.orEmpty()
        list.sortedBy { it.dueDateMillis }
    }

    var sessionResetToken by remember { mutableIntStateOf(0) }
    var sessionCards by remember(deckId, sessionResetToken) { mutableStateOf(sourceCards) }

    LaunchedEffect(sourceCards, sessionResetToken) {
        if (sessionCards.isEmpty() && sourceCards.isNotEmpty()) {
            sessionCards = sourceCards
        }
    }

    var currentIndex by remember(sessionResetToken) { mutableIntStateOf(0) }
    var isFlipped by remember(sessionResetToken) { mutableStateOf(false) }
    var hasFlippedOnce by remember(sessionResetToken) { mutableStateOf(false) }
    var isCompleted by remember(sessionResetToken) { mutableStateOf(false) }
    var easyOrGoodCount by remember(sessionResetToken) { mutableIntStateOf(0) }
    var ratedCount by remember(sessionResetToken) { mutableIntStateOf(0) }
    var elapsedSeconds by remember(sessionResetToken) { mutableIntStateOf(0) }
    var dragOffsetX by remember(sessionResetToken) { mutableFloatStateOf(0f) }

    LaunchedEffect(isCompleted, sessionResetToken) {
        if (!isCompleted) {
            while (true) {
                delay(1000L)
                elapsedSeconds++
            }
        }
    }

    val rotationY by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "cardFlip",
    )

    val hintAlpha by animateFloatAsState(
        targetValue = if (hasFlippedOnce) 0f else 1f,
        animationSpec = tween(durationMillis = 300),
        label = "hintFade",
    )

    fun advance(rating: String?) {
        val currentCard = sessionCards.getOrNull(currentIndex)
        var nextRatedCount = ratedCount
        var nextEasyOrGood = easyOrGoodCount
        if (rating != null && currentCard != null) {
            onRateCard(currentCard, rating)
            nextRatedCount++
            ratedCount = nextRatedCount
            if (rating == "easy" || rating == "good") {
                nextEasyOrGood++
                easyOrGoodCount = nextEasyOrGood
            }
        }
        if (currentIndex + 1 >= sessionCards.size) {
            val total = sessionCards.size
            val finalAccuracy = if (nextRatedCount == 0) {
                100
            } else {
                ((nextEasyOrGood * 100) / nextRatedCount).coerceIn(0, 100)
            }
            isCompleted = true
            onSessionCompleted(resolvedTitle, total, finalAccuracy, nextRatedCount)
        } else {
            currentIndex++
            isFlipped = false
        }
        dragOffsetX = 0f
    }

    val currentAdvance by rememberUpdatedState(::advance)

    if (sessionCards.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RczBackButton(onClick = onBack)
                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
                ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
            }
            Text(
                text = "لا توجد بطاقات متاحة في هذا الـ Deck حالياً.",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
            )
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Text("ارجع للـ Decks", color = colors.onSurface)
            }
        }
        return
    }

    if (isCompleted) {
        val accuracy = if (ratedCount == 0) 100 else ((easyOrGoodCount * 100) / ratedCount).coerceIn(0, 100)
        val mins = elapsedSeconds / 60
        val secs = elapsedSeconds % 60
        val timeText = String.format(java.util.Locale.US, "%02d:%02d", mins, secs)

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 24.dp)
                .testTag("study_completion_view"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    color = colors.brandBlue.copy(alpha = 0.14f),
                    shape = CircleShape,
                    border = BorderStroke(2.dp, colors.brandBlue.copy(alpha = 0.35f)),
                    modifier = Modifier.size(112.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Celebration,
                            contentDescription = "إتمام الـ Deck",
                            tint = colors.coinGold,
                            modifier = Modifier.size(56.dp),
                        )
                    }
                }

                Text(
                    text = "أتمت الـ Deck!",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StudySummaryCard(
                        value = "${sessionCards.size}",
                        label = "البطاقات",
                        valueColor = colors.brandBlue,
                        modifier = Modifier.weight(1f),
                    )
                    StudySummaryCard(
                        value = "$accuracy%",
                        label = "الدقة",
                        valueColor = colors.successGreen,
                        modifier = Modifier.weight(1f),
                    )
                    StudySummaryCard(
                        value = timeText,
                        label = "الوقت",
                        valueColor = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = {
                        sessionResetToken++
                        sessionCards = sourceCards
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandBlue,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("study_restart_button"),
                ) {
                    Text(
                        text = "راجع تاني",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                OutlinedButton(
                    onClick = onBack,
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("study_back_to_decks_button"),
                ) {
                    Text(
                        text = "ارجع للـ Decks",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                }
            }
        }
        return
    }

    val currentCard = sessionCards.getOrNull(currentIndex)
    val progress = (currentIndex + 1).toFloat() / sessionCards.size.toFloat()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp)
            .testTag("flashcard_study_screen"),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        // TOP BAR
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RczBackButton(onClick = onBack)

                Text(
                    text = resolvedTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${currentIndex + 1}/${sessionCards.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onSurfaceMuted,
                        modifier = Modifier.testTag("study_progress_counter"),
                    )
                    ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = colors.brandBlue,
                trackColor = colors.border,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
            )
        }

        // FLASHCARD (Box center, fillMaxWidth, height 300dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (currentCard != null) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = colors.surfaceSubtle),
                    shape = RoundedCornerShape(20.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    border = BorderStroke(
                        width = if (rotationY > 90f) 2.dp else 1.dp,
                        color = if (rotationY > 90f) colors.brandBlue else colors.border,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .graphicsLayer {
                            this.rotationY = rotationY
                            cameraDistance = 12f * density
                            translationX = dragOffsetX
                        }
                        .pointerInput(currentCard.id, currentIndex) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetX > 120f) {
                                        currentAdvance("easy")
                                    } else if (dragOffsetX < -120f) {
                                        currentAdvance("hard")
                                    } else {
                                        dragOffsetX = 0f
                                    }
                                },
                                onDragCancel = { dragOffsetX = 0f },
                                onHorizontalDrag = { _, dragAmount ->
                                    dragOffsetX += dragAmount
                                },
                            )
                        }
                        .clip(RoundedCornerShape(20.dp))
                        .clickable {
                            isFlipped = !isFlipped
                            hasFlippedOnce = true
                        }
                        .testTag("study_flashcard"),
                ) {
                    if (rotationY <= 90f) {
                        // Front Face (Question)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            if (!currentCard.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentCard.imageUrl,
                                    contentDescription = currentCard.question,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(100.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                            } else {
                                Spacer(modifier = Modifier.height(8.dp))
                            }

                            Text(
                                text = currentCard.question,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = colors.onSurface,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )

                            Text(
                                text = "اضغط للقلب",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceMuted,
                                modifier = Modifier.alpha(hintAlpha),
                            )
                        }
                    } else {
                        // Back Face (Answer)
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { this.rotationY = 180f }
                                .verticalScroll(rememberScrollState())
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "الإجابة",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.brandBlue,
                            )

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (!currentCard.imageUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = currentCard.imageUrl,
                                        contentDescription = currentCard.answer,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(12.dp)),
                                    )
                                }
                                Text(
                                    text = currentCard.answer,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center,
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }

        // RATING BUTTONS (visible only after flip) + BOTTOM CONTROLS
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AnimatedVisibility(
                visible = isFlipped,
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { advance("hard") },
                        border = BorderStroke(1.5.dp, colors.dangerRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("rate_hard_button"),
                    ) {
                        Text(
                            text = "صعب",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.dangerRed,
                        )
                    }

                    OutlinedButton(
                        onClick = { advance("good") },
                        border = BorderStroke(1.5.dp, colors.coinGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("rate_good_button"),
                    ) {
                        Text(
                            text = "تمام",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.coinGold,
                        )
                    }

                    OutlinedButton(
                        onClick = { advance("easy") },
                        border = BorderStroke(1.5.dp, colors.successGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("rate_easy_button"),
                    ) {
                        Text(
                            text = "سهل",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.successGreen,
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(
                    onClick = { advance(null) },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("skip_card_button"),
                ) {
                    Text(
                        text = "تخطي",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                    )
                }
                Text(
                    text = "اسحب لليمين = سهل / لليسار = صعب",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StudySummaryCard(
    value: String,
    label: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = valueColor,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceMuted,
            )
        }
    }
}
