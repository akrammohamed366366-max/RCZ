package com.example.ui.screens.profile

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.AchievementBadge
import com.example.model.ActivityEvent
import com.example.model.SellerBadge
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.toColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    state: RczUiState,
    onToggleTheme: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onUpdateName: (String) -> Unit,
    onUploadAvatar: (Uri) -> Unit,
    onOpenMyListings: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val numberFormatter = remember { NumberFormat.getNumberInstance(Locale.US) }
    var dialogBadge by remember { mutableStateOf<AchievementBadge?>(null) }
    var showEditNameDialog by remember { mutableStateOf(false) }

    val avatarPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onUploadAvatar(uri)
        }
    }

    val displayFullName = state.profile.fullName.ifBlank { strings.guestStudentName }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .testTag("profile_screen"),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ThemeToggleButton(
                        isDark = state.settings.isDarkTheme,
                        onToggle = onToggleTheme,
                    )

                    if (!state.isSignedIn) {
                        TextButton(
                            onClick = onGoogleSignIn,
                            modifier = Modifier.testTag("profile_google_signin_button"),
                        ) {
                            Text(
                                text = strings.signInWithGoogleCta,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.primary,
                            )
                        }
                    } else if (state.profile.email.isNotBlank()) {
                        Text(
                            text = state.profile.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 220.dp),
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(86.dp)
                        .align(Alignment.CenterHorizontally),
                    contentAlignment = Alignment.Center,
                ) {
                    ProfileCircleAvatar(
                        fullName = displayFullName,
                        avatarUrl = state.profile.avatarUrl,
                        isUploading = state.isUploadingAvatar,
                        modifier = Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = if (state.profile.isPremium) colors.premiumViolet else colors.brandBlue,
                                shape = CircleShape,
                            )
                            .testTag("profile_avatar"),
                    )

                    IconButton(
                        onClick = {
                            if (!state.isSignedIn) {
                                onGoogleSignIn()
                            } else {
                                avatarPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                )
                            }
                        },
                        enabled = !state.isUploadingAvatar,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(32.dp)
                            .background(colors.brandBlue, CircleShape)
                            .border(1.5.dp, colors.surface, CircleShape)
                            .testTag("edit_profile_avatar_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = strings.editProfile,
                            tint = colors.onBrandBlue,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showEditNameDialog = true }
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("profile_username_button"),
                ) {
                    Text(
                        text = displayFullName,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = strings.editProfile,
                        tint = colors.onSurfaceMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }

                if (state.profile.isPremium) {
                    Surface(
                        color = colors.premiumViolet,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, colors.onPremiumViolet.copy(alpha = 0.25f)),
                        modifier = Modifier.testTag("profile_plan_badge"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = colors.onPremiumViolet,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = strings.premiumLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onPremiumViolet,
                            )
                        }
                    }
                } else {
                    Surface(
                        color = Color.Transparent,
                        shape = CircleShape,
                        border = BorderStroke(1.5.dp, Color(0xFF374151)),
                        modifier = Modifier.testTag("profile_plan_badge"),
                    ) {
                        Text(
                            text = if (state.isSignedIn) strings.freeLabel else "GUEST • ${strings.freeLabel}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }

        // STATS GRID (2 columns, non-scrollable fixed height)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp)
                    .testTag("profile_stats_grid"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ProfileStatCard(
                        icon = Icons.Filled.Style,
                        iconTint = colors.brandBlue,
                        value = numberFormatter.format(state.profile.totalCardsStudied),
                        label = strings.totalCardsStat,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stat_total_cards"),
                    )
                    ProfileStatCard(
                        icon = Icons.Filled.LocalFireDepartment,
                        iconTint = colors.streakOrange,
                        value = "${state.profile.longestStreakDays} ${strings.daysUnit}",
                        label = strings.longestStreakStat,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stat_longest_streak"),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    ProfileStatCard(
                        icon = Icons.Filled.Star,
                        iconTint = colors.coinGold,
                        value = "${state.profile.accuracyPercent}%",
                        label = strings.accuracyStat,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stat_accuracy"),
                    )
                    ProfileStatCard(
                        icon = Icons.Filled.EmojiEvents,
                        iconTint = colors.successGreen,
                        value = numberFormatter.format(state.profile.competitionWins),
                        label = strings.winsStat,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("stat_battles_won"),
                    )
                }
            }
        }

        // BADGES SECTION
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.badgesTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(state.badges, key = { it.id }) { badge ->
                        val earned = badge.unlocked
                        val accentColor = badge.accent.toColor()
                        val badgeTitle = localizedBadgeTitle(badge, strings.isArabic)
                        Surface(
                            color = colors.surfaceSubtle,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (earned) accentColor.copy(alpha = 0.6f) else colors.border,
                            ),
                            modifier = Modifier
                                .width(100.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { dialogBadge = badge }
                                .testTag("badge_${badge.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (earned) accentColor.copy(alpha = 0.16f)
                                            else colors.border.copy(alpha = 0.25f),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = badgeIconFor(badge.id),
                                        contentDescription = badgeTitle,
                                        tint = if (earned) accentColor else colors.onSurfaceMuted,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .alpha(if (earned) 1f else 0.3f),
                                    )
                                }
                                Text(
                                    text = badgeTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (earned) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (earned) colors.onSurface else colors.onSurfaceMuted,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // SELLER SECTION (only when user has listings or earnings)
        if (state.myListings.isNotEmpty() || state.profile.sellerSalesCount > 0 || state.profile.sellerEarningsEgp > 0) {
            item {
                val (badgeLabel, badgeTint) = sellerBadgeDisplay(state.profile.sellerBadge)
                OutlinedCard(
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.border),
                    colors = CardDefaults.outlinedCardColors(containerColor = colors.surfaceSubtle),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("seller_section_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Storefront,
                                    contentDescription = null,
                                    tint = colors.brandBlue,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = strings.sellerDashboardTitle,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                            }

                            Surface(
                                color = badgeTint.copy(alpha = 0.14f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = badgeLabel,
                                        tint = badgeTint,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = badgeTint,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                color = colors.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "${strings.totalSalesStat}: ${numberFormatter.format(state.profile.sellerSalesCount)}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                            Surface(
                                color = colors.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = "${strings.totalEarningsStat}: ${numberFormatter.format(state.profile.sellerEarningsEgp)} ${strings.currencyEgp}",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.successGreen,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }

                        Button(
                            onClick = onOpenMyListings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.brandBlue,
                                contentColor = colors.onBrandBlue,
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("manage_products_button"),
                        ) {
                            Text(
                                text = "${strings.manageMyListings} (${state.myListings.size})",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }
        }

        // RECENT ACTIVITY
        item {
            val recentActivities = state.activities.take(5)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.recentActivityTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )

                if (recentActivities.isEmpty()) {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = strings.noActivityYet,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceMuted,
                            modifier = Modifier.padding(14.dp),
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recentActivities.forEach { activity ->
                            ActivityTimelineRow(activity = activity)
                        }
                    }
                }
            }
        }

        // BOTTOM ACTIONS
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (!state.profile.isPremium) {
                    Button(
                        onClick = onOpenPremium,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.premiumViolet,
                            contentColor = colors.onPremiumViolet,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("profile_upgrade_premium_button"),
                    ) {
                        Text(
                            text = strings.upgradeToPremium,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                OutlinedButton(
                    onClick = onOpenSettings,
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_settings_button"),
                ) {
                    Text(
                        text = strings.settingsButton,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                    )
                }

                if (state.isAdmin) {
                    OutlinedButton(
                        onClick = onOpenAdmin,
                        border = BorderStroke(1.dp, colors.brandBlue.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_admin_panel_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AdminPanelSettings,
                            contentDescription = null,
                            tint = colors.brandBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.adminPanelCta,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.brandBlue,
                        )
                    }
                }

                if (state.isSignedIn) {
                    TextButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("profile_logout_button"),
                    ) {
                        Text(
                            text = strings.signOutButton,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.dangerRed,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onGoogleSignIn,
                        border = BorderStroke(1.dp, colors.brandBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_signin_footer_button"),
                    ) {
                        Text(
                            text = strings.signInWithGoogleCta,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.brandBlue,
                        )
                    }
                }
            }
        }
    }

    dialogBadge?.let { badge ->
        val accentColor = badge.accent.toColor()
        val badgeTitle = localizedBadgeTitle(badge, strings.isArabic)
        val badgeDesc = localizedBadgeDesc(badge, strings.isArabic)
        val badgeCondition = localizedBadgeCondition(badge, strings.isArabic)
        AlertDialog(
            onDismissRequest = { dialogBadge = null },
            containerColor = colors.surfaceSubtle,
            icon = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (badge.unlocked) accentColor.copy(alpha = 0.16f)
                            else colors.border.copy(alpha = 0.25f),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = badgeIconFor(badge.id),
                        contentDescription = badgeTitle,
                        tint = if (badge.unlocked) accentColor else colors.onSurfaceMuted,
                        modifier = Modifier
                            .size(28.dp)
                            .alpha(if (badge.unlocked) 1f else 0.45f),
                    )
                }
            },
            title = {
                Text(
                    text = badgeTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        color = if (badge.unlocked) colors.successGreen.copy(alpha = 0.15f)
                        else colors.surface,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = if (badge.unlocked) {
                                if (strings.isArabic) "مكتسب ✓" else "Earned ✓"
                            } else {
                                if (strings.isArabic) "غير مكتسب بعد" else "Locked"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (badge.unlocked) colors.successGreen else colors.onSurfaceMuted,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = badgeDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                    )
                    Surface(
                        color = colors.surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "${strings.howToEarnPrefix} $badgeCondition",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { dialogBadge = null },
                    modifier = Modifier.testTag("badge_dialog_close_button"),
                ) {
                    Text(strings.close, color = colors.brandBlue, fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    if (showEditNameDialog) {
        var nameInput by remember { mutableStateOf(state.profile.fullName) }
        AlertDialog(
            onDismissRequest = { showEditNameDialog = false },
            containerColor = colors.surfaceSubtle,
            title = { Text(strings.editProfile, style = MaterialTheme.typography.titleMedium, color = colors.onSurface) },
            text = {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text(strings.fullName) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateName(nameInput)
                        showEditNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandBlue,
                        contentColor = colors.onBrandBlue,
                    ),
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditNameDialog = false }) {
                    Text(strings.cancel, color = colors.onSurfaceMuted)
                }
            },
        )
    }
}

private fun localizedBadgeTitle(badge: AchievementBadge, isArabic: Boolean): String {
    if (isArabic) return badge.title
    return when (badge.id) {
        "b-streak7" -> "7-Day Streak"
        "b-acc85" -> "High Accuracy"
        "b-wins10" -> "10 Victories"
        "b-first-sale" -> "First Sale"
        else -> badge.title
    }
}

private fun localizedBadgeDesc(badge: AchievementBadge, isArabic: Boolean): String {
    if (isArabic) return badge.description
    return when (badge.id) {
        "b-streak7" -> "Study consistently every single day"
        "b-acc85" -> "Achieve 85%+ answer accuracy across sessions"
        "b-wins10" -> "Win 10 quiz battles or tournaments"
        "b-first-sale" -> "Complete your first study note sale"
        else -> badge.description
    }
}

private fun localizedBadgeCondition(badge: AchievementBadge, isArabic: Boolean): String {
    if (isArabic) return badge.condition
    return when (badge.id) {
        "b-streak7" -> "Study 7 consecutive days"
        "b-acc85" -> "Reach 85% accuracy or higher"
        "b-wins10" -> "Win 10 battles"
        "b-first-sale" -> "Publish & sell a note on the Marketplace"
        else -> badge.condition
    }
}

@Composable
private fun ProfileCircleAvatar(
    fullName: String,
    avatarUrl: String,
    isUploading: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val initials = remember(fullName) {
        fullName.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.take(1) }
            .ifBlank { "R" }
            .uppercase()
    }
    var imageLoadFailed by remember(avatarUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier.background(colors.brandBlue.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initials,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = colors.brandBlue,
        )

        if (avatarUrl.isNotBlank() && !imageLoadFailed) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = fullName,
                contentScale = ContentScale.Crop,
                onError = { imageLoadFailed = true },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (isUploading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    color = colors.onBrandBlue,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
    }
}

@Composable
private fun ProfileStatCard(
    icon: ImageVector,
    iconTint: Color,
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = value,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9CA3AF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ActivityTimelineRow(
    activity: ActivityEvent,
) {
    val colors = LocalRczColors.current
    val (icon, tint) = remember(activity.description) {
        val text = activity.description
        when {
            text.contains("بيع") || text.contains("شراء") || text.contains("متجر") || text.contains("أرسلت") || text.contains("Purchase", true) ->
                Icons.Filled.ShoppingBag to colors.successGreen
            text.contains("مسابقة") || text.contains("فوز") || text.contains("تحدي") || text.contains("بطولة") || text.contains("Win", true) ->
                Icons.Filled.EmojiEvents to colors.coinGold
            text.contains("بطاقة") || text.contains("مذاكرة") || text.contains("مراجعة") || text.contains("امتحان") || text.contains("Study", true) ->
                Icons.AutoMirrored.Filled.MenuBook to colors.brandBlue
            else -> Icons.Filled.History to colors.onSurfaceMuted
        }
    }

    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = activity.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = activity.timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceMuted,
                )
            }
        }
    }
}

@Composable
private fun sellerBadgeDisplay(badge: SellerBadge): Pair<String, Color> {
    val colors = LocalRczColors.current
    return when (badge) {
        SellerBadge.ELITE -> "Elite Seller" to colors.premiumViolet
        SellerBadge.TOP -> "Top Seller" to colors.coinGold
        SellerBadge.VERIFIED -> "Verified Seller" to colors.successGreen
        SellerBadge.NEW -> "New Seller" to colors.brandBlue
    }
}

private fun badgeIconFor(badgeId: String): ImageVector = when (badgeId) {
    "b-streak7" -> Icons.Filled.LocalFireDepartment
    "b-acc85" -> Icons.Filled.GpsFixed
    "b-wins10" -> Icons.Filled.MilitaryTech
    else -> Icons.Filled.WorkspacePremium
}
