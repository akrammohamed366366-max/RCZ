package com.example.ui.screens.compete

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.*
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.FriendProfile
import com.example.model.QuizBattle
import com.example.model.Tournament
import com.example.ui.components.RczNetworkImage
import com.example.ui.components.ThemeToggleButton
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

private enum class CompeteTab(val label: String, val requiresPremium: Boolean) {
    DAILY("تحديات يومية", false),
    BATTLES("مسابقات", true),
    TOURNAMENTS("بطولات", true),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompetitionsScreen(
    state: RczUiState,
    onToggleTheme: () -> Unit,
    onOpenPremium: () -> Unit,
    onJoinTournament: (String) -> Unit,
    onCreateBattle: (deckId: String, friend: FriendProfile, durationMinutes: Int) -> Unit,
    onOpenExamMode: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val numberFormatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    var activeTab by remember { mutableStateOf(CompeteTab.DAILY) }
    var showCreateBattleSheet by remember { mutableStateOf(false) }

    val isPremiumUnlocked = state.profile.isPremium

    var selectedDeckId by remember(state.decks) {
        mutableStateOf(state.decks.firstOrNull()?.id ?: "default")
    }
    var selectedFriend by remember(state.friends) {
        mutableStateOf(state.friends.firstOrNull())
    }
    var selectedTimerMinutes by remember { mutableIntStateOf(5) }

    // Live 1-second ticker for tournament countdown timers
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(activeTab) {
        if (activeTab == CompeteTab.TOURNAMENTS) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .testTag("competitions_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header + Material 3 TabRow
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "المسابقات",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )
                        Text(
                            text = "تحدى أصحابك واربح Coins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted,
                        )
                    }

                    ThemeToggleButton(isDark = state.settings.isDarkTheme, onToggle = onToggleTheme)
                }

                TabRow(
                    selectedTabIndex = activeTab.ordinal,
                    containerColor = colors.surface,
                    contentColor = colors.brandBlue,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab.ordinal]),
                            color = colors.brandBlue,
                        )
                    },
                    divider = { HorizontalDivider(thickness = 1.dp, color = colors.border) },
                ) {
                    CompeteTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val showLock = tab.requiresPremium && !isPremiumUnlocked
                        Tab(
                            selected = selected,
                            onClick = { activeTab = tab },
                            modifier = Modifier.testTag("compete_tab_${tab.name.lowercase()}"),
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) colors.onSurface else colors.onSurfaceMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (showLock) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "ميزة Premium",
                                            tint = colors.premiumViolet,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            },
                        )
                    }
                }
            }

            when (activeTab) {
                CompeteTab.DAILY -> {
                    DailyChallengesTabContent(
                        state = state,
                        numberFormatter = numberFormatter,
                        onOpenExamMode = {
                            onOpenExamMode(state.decks.firstOrNull()?.id ?: "default")
                        },
                    )
                }

                CompeteTab.BATTLES -> {
                    BattlesTabContent(
                        state = state,
                        isPremiumUnlocked = isPremiumUnlocked,
                        onOpenPremium = onOpenPremium,
                        onChallengeFriend = { friend ->
                            val targetDeckId = state.decks.firstOrNull()?.id ?: "default"
                            onCreateBattle(targetDeckId, friend, 5)
                        },
                    )
                }

                CompeteTab.TOURNAMENTS -> {
                    TournamentsTabContent(
                        tournaments = state.tournaments,
                        isPremiumUnlocked = isPremiumUnlocked,
                        nowMillis = nowMillis,
                        numberFormatter = numberFormatter,
                        onOpenPremium = onOpenPremium,
                        onJoinTournament = onJoinTournament,
                    )
                }
            }
        }

        // FAB "تحدي جديد" on Tab 2 when Premium is unlocked
        if (activeTab == CompeteTab.BATTLES && isPremiumUnlocked) {
            ExtendedFloatingActionButton(
                onClick = { showCreateBattleSheet = true },
                containerColor = colors.streakOrange,
                contentColor = Color.White,
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                    )
                },
                text = {
                    Text(
                        text = "تحدي جديد",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    )
                },
                modifier = Modifier
                    .align(AbsoluteAlignment.BottomRight)
                    .padding(end = 20.dp, bottom = 20.dp)
                    .testTag("new_battle_fab"),
            )
        }
    }

    if (showCreateBattleSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateBattleSheet = false },
            containerColor = colors.surfaceSubtle,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "تحدي جديد",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    IconButton(onClick = { showCreateBattleSheet = false }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "إغلاق",
                            tint = colors.onSurfaceMuted,
                        )
                    }
                }

                // Pick Deck
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "اختر الـ Deck",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    if (state.decks.isEmpty()) {
                        Text(
                            text = "لا توجد مجموعات متاحة — سيتم استخدام أسئلة عامة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceMuted,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            state.decks.take(4).forEach { deck ->
                                val isChosen = selectedDeckId == deck.id
                                Surface(
                                    color = if (isChosen) colors.brandBlue.copy(alpha = 0.16f) else colors.surface,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(
                                        width = if (isChosen) 1.5.dp else 1.dp,
                                        color = if (isChosen) colors.brandBlue else colors.border,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedDeckId = deck.id },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = deck.title,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurface,
                                        )
                                        Text(
                                            text = deck.subject,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pick Opponent
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "اختر المنافس",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.friends.take(3).forEach { friend ->
                            val isChosen = selectedFriend?.id == friend.id
                            Surface(
                                color = if (isChosen) colors.streakOrange.copy(alpha = 0.16f) else colors.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) colors.streakOrange else colors.border,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedFriend = friend },
                            ) {
                                Text(
                                    text = friend.name.split(" ").firstOrNull() ?: friend.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                // Set Timer
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "مدة التحدي",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(3, 5, 10).forEach { mins ->
                            val isChosen = selectedTimerMinutes == mins
                            Surface(
                                color = if (isChosen) colors.brandBlue.copy(alpha = 0.16f) else colors.surface,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = if (isChosen) 1.5.dp else 1.dp,
                                    color = if (isChosen) colors.brandBlue else colors.border,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedTimerMinutes = mins },
                            ) {
                                Text(
                                    text = "$mins دقائق",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = colors.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val opponent = selectedFriend ?: state.friends.firstOrNull()
                        if (opponent != null) {
                            onCreateBattle(selectedDeckId, opponent, selectedTimerMinutes)
                        }
                        showCreateBattleSheet = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.streakOrange,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_new_battle_button"),
                ) {
                    Text(
                        text = "ابدأ التحدي",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun DailyChallengesTabContent(
    state: RczUiState,
    numberFormatter: NumberFormat,
    onOpenExamMode: () -> Unit,
) {
    val colors = LocalRczColors.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Leaderboard Card (Top 10 from dailyStats/ orderBy todayCards desc)
        item {
            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_leaderboard_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "المتصدرين اليوم",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )

                    state.leaderboard.take(10).forEach { entry ->
                        val isTopThree = entry.rank in 1..3
                        val medalColor = when (entry.rank) {
                            1 -> colors.coinGold
                            2 -> colors.onSurfaceMuted
                            3 -> colors.streakOrange
                            else -> colors.onSurfaceMuted
                        }

                        Surface(
                            color = if (entry.isCurrentUser) {
                                colors.brandBlue.copy(alpha = 0.20f)
                            } else {
                                Color.Transparent
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = if (entry.isCurrentUser) BorderStroke(1.dp, colors.brandBlue) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("leaderboard_row_${entry.rank}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = if (entry.isCurrentUser) 10.dp else 4.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (isTopThree) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.width(38.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.EmojiEvents,
                                                contentDescription = "المركز ${entry.rank}",
                                                tint = medalColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = entry.rank.toString(),
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = medalColor,
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = entry.rank.toString(),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (entry.isCurrentUser) colors.brandBlue else colors.onSurfaceMuted,
                                            modifier = Modifier.width(38.dp),
                                            textAlign = TextAlign.Center,
                                        )
                                    }

                                    RczNetworkImage(
                                        url = entry.avatarUrl,
                                        contentDescription = entry.name,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape),
                                    )

                                    Text(
                                        text = entry.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (entry.isCurrentUser) FontWeight.Bold else FontWeight.Normal,
                                        ),
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }

                                Text(
                                    text = "${numberFormatter.format(entry.points)} بطاقة",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (entry.isCurrentUser) colors.brandBlue else colors.onSurfaceMuted,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Daily Goal Progress Card
        item {
            val reviewed = state.profile.cardsReviewedToday
            val goal = state.profile.dailyGoal.coerceAtLeast(1)
            val progress = (reviewed.toFloat() / goal.toFloat()).coerceIn(0f, 1f)
            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("daily_goal_progress_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "بطاقات راجعتها النهارده: $reviewed / $goal",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = colors.brandBlue,
                        trackColor = colors.border,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                    )
                }
            }
        }

        // Streak Comparison with Friends
        item {
            Surface(
                color = colors.surfaceSubtle,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "مقارنة الـ Streak مع أصحابك",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        state.friendStreaks.forEach { friend ->
                            Surface(
                                color = if (friend.isCurrentUser) colors.brandBlue.copy(alpha = 0.12f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (friend.isCurrentUser) colors.brandBlue else colors.border),
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    RczNetworkImage(
                                        url = friend.avatarUrl,
                                        contentDescription = friend.name,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape),
                                    )
                                    Text(
                                        text = friend.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = friend.daysLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.streakOrange,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Exam Mode Challenge CTA
        item {
            Button(
                onClick = onOpenExamMode,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandBlue,
                    contentColor = Color.White,
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("compete_start_exam_button"),
            ) {
                Icon(
                    imageVector = Icons.Outlined.TrackChanges,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "ابدأ تحدي Exam Mode اليومي",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun BattlesTabContent(
    state: RczUiState,
    isPremiumUnlocked: Boolean,
    onOpenPremium: () -> Unit,
    onChallengeFriend: (FriendProfile) -> Unit,
) {
    val colors = LocalRczColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isPremiumUnlocked) Modifier.blur(8.dp) else Modifier),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // "Quiz Battle" Header Card
            item {
                Surface(
                    color = colors.surfaceSubtle,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.streakOrange.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "Quiz Battle",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            Text(
                                text = "تحدّى أصدقائك في اختبارات سريعة 1v1 واجمع Coins",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceMuted,
                            )
                        }
                        Surface(
                            color = colors.streakOrange.copy(alpha = 0.16f),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "1v1",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.streakOrange,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            // Friends list from friendships/{uid} with "تحدى" Button #F97316
            item {
                Text(
                    text = "الأصدقاء",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            }

            items(state.friends, key = { it.id }) { friend ->
                Surface(
                    color = colors.surfaceSubtle,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            RczNetworkImage(
                                url = friend.avatarUrl,
                                contentDescription = friend.name,
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape),
                            )
                            Column {
                                Text(
                                    text = friend.name,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Streak: ${friend.streakDays} يوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                        }

                        Button(
                            onClick = { onChallengeFriend(friend) },
                            enabled = isPremiumUnlocked,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.streakOrange,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("challenge_friend_${friend.id}"),
                        ) {
                            Text(
                                text = "تحدى",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            // Active Battles LazyColumn items
            item {
                Text(
                    text = "منافسات نشطة",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            }

            items(state.activeBattles, key = { it.id }) { battle ->
                ActiveBattleCard(battle = battle)
            }
        }

        if (!isPremiumUnlocked) {
            PremiumLockOverlay(
                description = "افتح تحديات 1v1 المباشرة مع زملائك",
                onUpgrade = onOpenPremium,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun ActiveBattleCard(battle: QuizBattle) {
    val colors = LocalRczColors.current
    val winning = battle.myScore >= battle.opponentScore
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_battle_${battle.id}"),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                RczNetworkImage(
                    url = battle.opponentAvatar,
                    contentDescription = battle.opponentName,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape),
                )
                Column {
                    Text(
                        text = battle.opponentName,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Text(
                        text = "${battle.subject} • ${battle.durationMinutes} دقائق",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            Surface(
                color = (if (winning) colors.successGreen else colors.brandBlue).copy(alpha = 0.14f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = "${battle.myScore} - ${battle.opponentScore}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (winning) colors.successGreen else colors.brandBlue,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
}

@Composable
private fun TournamentsTabContent(
    tournaments: List<Tournament>,
    isPremiumUnlocked: Boolean,
    nowMillis: Long,
    numberFormatter: NumberFormat,
    onOpenPremium: () -> Unit,
    onJoinTournament: (String) -> Unit,
) {
    val colors = LocalRczColors.current

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .then(if (!isPremiumUnlocked) Modifier.blur(8.dp) else Modifier),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(tournaments, key = { it.id }) { tournament ->
                val countdownStr = remember(tournament.endTimeMillis, nowMillis) {
                    if (tournament.endTimeMillis > 0L) {
                        val remainingSec = ((tournament.endTimeMillis - nowMillis) / 1000L).coerceAtLeast(0L)
                        val hours = remainingSec / 3600L
                        val mins = (remainingSec % 3600L) / 60L
                        val secs = remainingSec % 60L
                        String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
                    } else {
                        tournament.timeLeft
                    }
                }

                Surface(
                    color = colors.surfaceSubtle,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tournament_card_${tournament.id}"),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Text(
                                text = tournament.title,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = colors.coinGold,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "${numberFormatter.format(tournament.prizeCoins)} Coin",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.coinGold,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${tournament.participants} مشارك",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurfaceMuted,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = "الوقت المتبقي",
                                    tint = colors.onSurfaceMuted,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = countdownStr,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                            }
                        }

                        Button(
                            onClick = { onJoinTournament(tournament.id) },
                            enabled = isPremiumUnlocked && !tournament.joined,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (tournament.joined) colors.successGreen else colors.premiumViolet,
                                contentColor = Color.White,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("join_tournament_${tournament.id}"),
                        ) {
                            Text(
                                text = if (tournament.joined) "تم الانضمام للبطولة ✓" else "انضم للبطولة",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }

        if (!isPremiumUnlocked) {
            PremiumLockOverlay(
                description = "شارك في البطولات الأسبوعية واربح آلاف الـ RCZ Coins",
                onUpgrade = onOpenPremium,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun PremiumLockOverlay(
    description: String,
    onUpgrade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    Box(
        modifier = modifier
            .background(colors.surface.copy(alpha = 0.78f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            color = colors.surfaceSubtle,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, colors.premiumViolet.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(colors.premiumViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "قفل",
                        tint = colors.premiumViolet,
                        modifier = Modifier.size(26.dp),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "ميزة Premium",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onUpgrade,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.premiumViolet,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("compete_upgrade_button"),
                ) {
                    Text(
                        text = "ترقية إلى Premium",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}
