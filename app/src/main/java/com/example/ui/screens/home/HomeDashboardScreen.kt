package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Deck
import com.example.model.MarketplaceProduct
import com.example.model.SellerBadge
import com.example.model.StarterCard
import com.example.ui.components.RczNetworkImage
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.toColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeSubject
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    state: RczUiState,
    onToggleTheme: () -> Unit,
    onOpenDeckStudy: (String) -> Unit,
    onOpenExamMode: (String) -> Unit,
    onOpenCompete: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onClearNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    var showNotificationsSheet by remember { mutableStateOf(false) }

    val numberFormatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    val topProducts = remember(state.featuredProducts, state.products) {
        (state.featuredProducts.ifEmpty { state.products }).take(4)
    }

    val activeStarterCards = remember(state.starterCards) {
        state.starterCards.filter { it.active }
    }

    val upcomingComp = state.upcomingCompetition

    val announcementText = if (strings.isArabic) {
        state.appConfig.announcementAr
    } else {
        state.appConfig.announcementEn.ifBlank { state.appConfig.announcementAr }
    }

    val welcomeName = state.profile.firstName.ifBlank { strings.guestStudentName }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .testTag("home_dashboard_screen"),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        // Top Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    if (state.appConfig.appLogoUrl.isNotBlank()) {
                        RczNetworkImage(
                            url = state.appConfig.appLogoUrl,
                            contentDescription = state.appConfig.appNameAr,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp)),
                        )
                    }
                    Text(
                        text = "${strings.welcomeBack} $welcomeName",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        color = colors.streakOrange.copy(alpha = 0.14f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.streakOrange.copy(alpha = 0.45f)),
                        modifier = Modifier.testTag("home_streak_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = null,
                                tint = colors.streakOrange,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "${state.profile.currentStreakDays} ${strings.daysUnit}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.streakOrange,
                            )
                        }
                    }

                    BadgedBox(
                        badge = {
                            if (state.notifications.isNotEmpty()) {
                                Badge(containerColor = colors.dangerRed) {
                                    Text("${state.notifications.size}")
                                }
                            }
                        },
                    ) {
                        IconButton(
                            onClick = { showNotificationsSheet = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("notifications_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = strings.notificationsTitle,
                                tint = colors.onSurfaceMuted,
                            )
                        }
                    }

                    ThemeToggleButton(isDark = state.settings.isDarkTheme, onToggle = onToggleTheme)
                }
            }
        }

        // Optional Admin Live Announcement Banner
        if (announcementText.isNotBlank()) {
            item {
                Surface(
                    color = colors.brandBlue.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.brandBlue.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_admin_announcement"),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Campaign,
                            contentDescription = null,
                            tint = colors.brandBlue,
                        )
                        Text(
                            text = announcementText,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }

        // Optional Admin Hero Banner Image
        if (state.appConfig.splashBannerUrl.isNotBlank()) {
            item {
                RczNetworkImage(
                    url = state.appConfig.splashBannerUrl,
                    contentDescription = if (strings.isArabic) state.appConfig.appNameAr else state.appConfig.appNameEn,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .testTag("home_admin_banner"),
                )
            }
        }

        // Stats Row (LazyRow of 3 cards)
        item {
            val statsCards = remember(state.profile, colors, strings) {
                listOf(
                    StatCardUi(
                        id = "today_cards",
                        title = "${strings.dailyGoalTitle} (${state.profile.dailyGoal})",
                        value = numberFormatter.format(state.profile.cardsReviewedToday),
                        icon = Icons.Outlined.Style,
                        accent = colors.brandBlue,
                    ),
                    StatCardUi(
                        id = "current_streak",
                        title = strings.streakTitle,
                        value = state.profile.currentStreakDays.toString(),
                        icon = Icons.Filled.LocalFireDepartment,
                        accent = colors.streakOrange,
                    ),
                    StatCardUi(
                        id = "rcz_coins",
                        title = strings.coinsTitle,
                        value = numberFormatter.format(state.profile.rczCoins),
                        icon = Icons.Filled.MonetizationOn,
                        accent = colors.coinGold,
                    ),
                )
            }

            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_stats_row"),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(statsCards, key = { it.id }) { card ->
                    HomeStatCard(
                        icon = card.icon,
                        iconTint = card.accent,
                        value = card.value,
                        label = card.title,
                        modifier = Modifier
                            .width(156.dp)
                            .height(122.dp)
                            .testTag("home_stat_${card.id}"),
                    )
                }
            }
        }

        // Admin-Published Starter Flashcards Section (if Admin added any)
        if (activeStarterCards.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.starterCardsTitle,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_starter_cards_row"),
                    ) {
                        items(activeStarterCards, key = { it.id }) { card ->
                            StarterFlipCard(card = card)
                        }
                    }
                }
            }
        }

        // Continue Where You Left Off
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.startStudying,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    TextButton(
                        onClick = { onOpenExamMode(state.decks.firstOrNull()?.id ?: "default") },
                        modifier = Modifier.testTag("home_exam_mode_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.TrackChanges,
                            contentDescription = null,
                            tint = colors.premiumViolet,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.examMode,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.premiumViolet,
                        )
                    }
                }

                if (state.decks.isEmpty()) {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.noDecksYetHome,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_continue_decks_row"),
                    ) {
                        items(state.decks, key = { it.id }) { deck ->
                            ContinueDeckCard(
                                deck = deck,
                                onContinue = { onOpenDeckStudy(deck.id) },
                            )
                        }
                    }
                }
            }
        }

        // Upcoming Competition Section (Zero fake fallbacks)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.upcomingCompetition,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )

                if (upcomingComp != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(colors.brandBlue, colors.premiumViolet),
                                ),
                            )
                            .padding(20.dp)
                            .testTag("home_upcoming_competition_card"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = upcomingComp.title,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    color = Color(0xFF0F0F14).copy(alpha = 0.85f),
                                    shape = CircleShape,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Timer,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        UpcomingCountdownText(startTimeMillis = upcomingComp.startTimeMillis)
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Button(
                                onClick = onOpenCompete,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = Color(0xFF111827),
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("home_join_competition_button"),
                            ) {
                                Text(
                                    text = strings.joinNow,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenCompete)
                            .testTag("home_upcoming_competition_empty"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EmojiEvents,
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                            )
                            Text(
                                text = strings.noUpcomingCompetition,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceMuted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // From the Marketplace (LazyRow, top 4 ordered by salesCount desc)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = strings.featuredMarketplace,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )

                if (topProducts.isEmpty()) {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Storefront,
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                            )
                            Text(
                                text = strings.noMarketplaceYet,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceMuted,
                            )
                        }
                    }
                } else {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_marketplace_row"),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(topProducts, key = { it.id }) { product ->
                            HomeMarketplaceCard(
                                product = product,
                                onClick = { onOpenProduct(product.id) },
                                modifier = Modifier.width(184.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = colors.surfaceSubtle,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.notificationsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                    )
                    if (state.notifications.isNotEmpty()) {
                        TextButton(onClick = onClearNotifications) {
                            Text(text = strings.clearAll, color = colors.brandBlue)
                        }
                    }
                }
                if (state.notifications.isEmpty()) {
                    Text(
                        text = strings.noNotifications,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    state.notifications.forEach { notif ->
                        Surface(
                            color = colors.surface,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = notif.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = notif.timeAgo,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                                Text(
                                    text = notif.body,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.onSurfaceMuted,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StarterFlipCard(card: StarterCard) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    var flipped by remember(card.id) { mutableStateOf(false) }

    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (flipped) colors.successGreen else colors.brandBlue.copy(alpha = 0.5f)),
        modifier = Modifier
            .width(232.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { flipped = !flipped }
            .testTag("starter_card_${card.id}"),
    ) {
        Column {
            if (card.imageUrl.isNotBlank()) {
                RczNetworkImage(
                    url = card.imageUrl,
                    contentDescription = card.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(92.dp),
                )
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = colors.brandBlue.copy(alpha = 0.14f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = localizeSubject(card.subject.ifBlank { card.title }, strings.isArabic),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.brandBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = if (flipped) strings.answerLabelFace else strings.tapToFlip,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (flipped) colors.successGreen else colors.onSurfaceMuted,
                    )
                }
                Text(
                    text = if (flipped) card.answer else card.question,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class StatCardUi(
    val id: String,
    val title: String,
    val value: String,
    val icon: ImageVector,
    val accent: Color,
)

private fun formatCountdown(diffMillis: Long): String {
    val totalSeconds = (diffMillis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val mins = (totalSeconds % 3600L) / 60L
    val secs = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, mins, secs)
}

@Composable
private fun HomeStatCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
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
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    maxLines = 1,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ContinueDeckCard(
    deck: Deck,
    onContinue: () -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val accent = deck.accent.toColor()
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .width(220.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onContinue),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = accent,
                        topLeft = Offset.Zero,
                        size = Size(5.dp.toPx(), size.height),
                    )
                }
                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = deck.title,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${deck.progressPercent}%",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { deck.progressPercent / 100f },
                        color = accent,
                        trackColor = colors.border,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                    )

                    Text(
                        text = "${localizeSubject(deck.subject, strings.isArabic)} • ${deck.totalCards} ${strings.cardsCountLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandBlue,
                        contentColor = colors.onBrandBlue,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("continue_deck_${deck.id}"),
                ) {
                    Text(
                        text = strings.continueLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMarketplaceCard(
    product: MarketplaceProduct,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val badgeColor = when (product.sellerBadge) {
        SellerBadge.ELITE -> colors.coinGold
        SellerBadge.TOP -> colors.streakOrange
        SellerBadge.VERIFIED -> colors.brandBlue
        SellerBadge.NEW -> colors.successGreen
    }
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_product_${product.id}"),
    ) {
        Column {
            RczNetworkImage(
                url = product.coverUrl,
                contentDescription = product.title,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.onSurface,
                    maxLines = 2,
                    minLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${product.priceEgp} ${strings.currencyEgp}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.brandBlue,
                    )
                    Surface(
                        color = badgeColor.copy(alpha = 0.14f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = badgeColor,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = product.sellerShortName.ifBlank { "RCZ" },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingCountdownText(startTimeMillis: Long) {
    var countdownText by remember(startTimeMillis) {
        mutableStateOf(formatCountdown(startTimeMillis - System.currentTimeMillis()))
    }
    LaunchedEffect(startTimeMillis) {
        while (true) {
            countdownText = formatCountdown(startTimeMillis - System.currentTimeMillis())
            delay(1000L)
        }
    }
    Text(
        text = countdownText,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = Color.White,
    )
}
