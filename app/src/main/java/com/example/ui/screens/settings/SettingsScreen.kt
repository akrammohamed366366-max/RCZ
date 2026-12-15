package com.example.ui.screens.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ui.components.RczBackButton
import com.example.ui.components.RczToastBanner
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: RczUiState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onFontSizeChange: (Int) -> Unit,
    onDailyReminderChange: (Boolean) -> Unit,
    onReminderTimeChange: (String) -> Unit,
    onCompetitionAlertsChange: (Boolean) -> Unit,
    onMarketplaceUpdatesChange: (Boolean) -> Unit,
    onCardsPerSessionChange: (Int) -> Unit,
    onSoundOnRatingChange: (Boolean) -> Unit,
    onOpenEditProfile: () -> Unit,
    onSendPasswordReset: ((Boolean, String) -> Unit) -> Unit,
    onOpenPaymentMethods: () -> Unit,
    onOpenWithdraw: () -> Unit,
    onOpenBugReport: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onAccountDeleted: () -> Unit,
    onLanguageChange: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    var toastMessage by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTimePickerDialog by remember { mutableStateOf(false) }
    var activePolicy by remember { mutableStateOf<PolicyType?>(null) }

    var cardsText by remember(state.settings.cardsPerSession) {
        mutableStateOf(state.settings.cardsPerSession.toString())
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            onDailyReminderChange(true)
            showTimePickerDialog = true
        } else {
            onDailyReminderChange(false)
            toastMessage = if (strings.isArabic) {
                "يرجى السماح بالإشعارات لتفعيل التذكير اليومي"
            } else {
                "Please enable notifications for daily study reminders"
            }
        }
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2800)
            toastMessage = null
        }
    }

    val isSeller = remember(
        state.myListings,
        state.profile.sellerSalesCount,
        state.profile.withdrawableEgp,
        state.profile.sellerEarningsEgp,
        state.paymentMethods,
        state.withdrawals,
    ) {
        state.myListings.isNotEmpty() ||
            state.profile.sellerSalesCount > 0 ||
            state.profile.withdrawableEgp > 0 ||
            state.profile.sellerEarningsEgp > 0 ||
            state.paymentMethods.isNotEmpty() ||
            state.withdrawals.isNotEmpty()
    }

    val fontLabel = when (state.settings.fontSizeStep) {
        1 -> strings.fontSmall
        3 -> strings.fontLarge
        else -> strings.fontMedium
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                Surface(color = colors.surface) {
                    Column {
                        TopAppBar(
                            title = {
                                Text(
                                    text = strings.settingsTitle,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                            },
                            navigationIcon = {
                                RczBackButton(
                                    onClick = onBack,
                                    contentDescription = strings.back,
                                    modifier = Modifier.testTag("settings_back_button"),
                                )
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.6f))
                    }
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .testTag("settings_screen"),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    // SECTION Appearance & Language
                    item {
                        SettingsSection(title = strings.sectionAppearance) {
                            SwitchPreference(
                                icon = Icons.Filled.DarkMode,
                                iconTint = colors.brandBlue,
                                label = strings.darkModeTitle,
                                checked = state.settings.isDarkTheme,
                                onCheckedChange = {
                                    onToggleTheme()
                                },
                                testTag = "settings_theme_switch",
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            // Language Switcher Row (AR <-> EN)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("settings_language_row"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(imageVector = Icons.Filled.Language, contentDescription = null, tint = colors.brandBlue)
                                    Text(text = strings.languageTitle, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(
                                        "ar" to strings.languageArabic,
                                        "en" to strings.languageEnglish,
                                    ).forEach { (code, label) ->
                                        val selected = state.settings.languageCode == code || (code == "ar" && state.settings.languageCode != "en")
                                        Surface(
                                            color = if (selected) colors.brandBlue else colors.surface,
                                            shape = CircleShape,
                                            border = if (selected) null else BorderStroke(1.dp, colors.border),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onLanguageChange(code) }
                                                .testTag("settings_lang_$code"),
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                ),
                                                color = if (selected) Color.White else colors.onSurfaceMuted,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            SliderPreference(
                                label = strings.fontSizeTitle,
                                valueLabel = fontLabel,
                                smallLabel = strings.fontSmall,
                                mediumLabel = strings.fontMedium,
                                largeLabel = strings.fontLarge,
                                value = state.settings.fontSizeStep.toFloat(),
                                onValueChange = { onFontSizeChange(it.roundToInt()) },
                                testTag = "settings_font_slider",
                            )
                        }
                    }

                    // SECTION Notifications
                    item {
                        SettingsSection(title = strings.sectionNotifications) {
                            Column {
                                SwitchPreference(
                                    icon = Icons.Filled.NotificationsActive,
                                    iconTint = colors.streakOrange,
                                    label = strings.dailyStudyReminder,
                                    checked = state.settings.dailyReminderEnabled,
                                    onCheckedChange = { enabled ->
                                        if (enabled) {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                ContextCompat.checkSelfPermission(
                                                    context,
                                                    Manifest.permission.POST_NOTIFICATIONS,
                                                ) != PackageManager.PERMISSION_GRANTED
                                            ) {
                                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            } else {
                                                onDailyReminderChange(true)
                                                showTimePickerDialog = true
                                            }
                                        } else {
                                            onDailyReminderChange(false)
                                        }
                                    },
                                    testTag = "settings_reminder_switch",
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { showTimePickerDialog = true }
                                        .padding(start = 50.dp, end = 16.dp, bottom = 14.dp)
                                        .testTag("settings_reminder_time_row"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = strings.reminderTimePrefix,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.onSurfaceMuted,
                                    )
                                    Surface(
                                        color = colors.surface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, colors.border),
                                    ) {
                                        Text(
                                            text = state.settings.reminderTime,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.brandBlue,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            SwitchPreference(
                                icon = Icons.Filled.EmojiEvents,
                                iconTint = colors.coinGold,
                                label = strings.competitionAlerts,
                                checked = state.settings.competitionAlertsEnabled,
                                onCheckedChange = onCompetitionAlertsChange,
                                testTag = "settings_competition_alerts_switch",
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            SwitchPreference(
                                icon = Icons.Filled.Storefront,
                                iconTint = colors.successGreen,
                                label = strings.marketplaceUpdates,
                                checked = state.settings.marketplaceUpdatesEnabled,
                                onCheckedChange = onMarketplaceUpdatesChange,
                                testTag = "settings_marketplace_switch",
                            )
                        }
                    }

                    // SECTION Study Preferences
                    item {
                        SettingsSection(title = strings.sectionStudyPrefs) {
                            NumberInputPreference(
                                icon = Icons.Filled.Style,
                                iconTint = colors.premiumViolet,
                                label = strings.cardsPerSession,
                                rangeHint = if (strings.isArabic) "من 5 إلى 100 بطاقة" else "Between 5 and 100 cards",
                                outOfRangeHint = if (strings.isArabic) "النطاق المسموح: 5 إلى 100" else "Allowed range: 5 to 100",
                                valueText = cardsText,
                                onValueTextChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(3)
                                    cardsText = digits
                                    val parsed = digits.toIntOrNull()
                                    if (parsed != null && parsed in 5..100) {
                                        onCardsPerSessionChange(parsed)
                                    }
                                },
                                onCommitFallback = {
                                    val clamped = (cardsText.toIntOrNull() ?: 20).coerceIn(5, 100)
                                    cardsText = clamped.toString()
                                    onCardsPerSessionChange(clamped)
                                },
                                testTag = "settings_cards_per_session_input",
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            SwitchPreference(
                                icon = Icons.Filled.VolumeUp,
                                iconTint = colors.brandBlue,
                                label = strings.soundOnRating,
                                checked = state.settings.soundOnRating,
                                onCheckedChange = onSoundOnRatingChange,
                                testTag = "settings_sound_switch",
                            )
                        }
                    }

                    // SECTION Account
                    item {
                        SettingsSection(title = strings.sectionAccount) {
                            ArrowPreference(
                                icon = Icons.Filled.Person,
                                iconTint = colors.brandBlue,
                                label = strings.editProfile,
                                trailingText = state.profile.fullName.ifBlank { null },
                                onClick = onOpenEditProfile,
                                testTag = "settings_edit_profile_row",
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            ArrowPreference(
                                icon = Icons.Filled.LockReset,
                                iconTint = colors.onSurfaceMuted,
                                label = strings.changePassword,
                                onClick = {
                                    onSendPasswordReset { _, msg ->
                                        toastMessage = msg
                                    }
                                },
                                testTag = "settings_reset_password_row",
                            )
                            if (isSeller) {
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                                ArrowPreference(
                                    icon = Icons.Filled.CreditCard,
                                    iconTint = colors.brandBlue,
                                    label = strings.linkedPaymentMethods,
                                    onClick = onOpenPaymentMethods,
                                    testTag = "settings_payment_methods_row",
                                )
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                                ArrowPreference(
                                    icon = Icons.Filled.AccountBalanceWallet,
                                    iconTint = colors.successGreen,
                                    label = strings.withdrawSellerEarnings,
                                    trailingText = "${state.profile.withdrawableEgp} ${strings.currencyEgp}",
                                    trailingColor = colors.successGreen,
                                    onClick = onOpenWithdraw,
                                    testTag = "settings_withdraw_row",
                                )
                            }
                            if (state.isAdmin) {
                                HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                                ArrowPreference(
                                    icon = Icons.Filled.AdminPanelSettings,
                                    iconTint = colors.premiumViolet,
                                    label = strings.adminControlCenter,
                                    onClick = onOpenAdminPanel,
                                    testTag = "settings_open_admin_row",
                                )
                            }
                        }
                    }

                    // SECTION Support & Legal
                    item {
                        SettingsSection(title = strings.sectionSupport) {
                            ArrowPreference(
                                icon = Icons.Filled.Email,
                                iconTint = colors.brandBlue,
                                label = if (strings.isArabic) "تواصل معنا" else "Contact Support",
                                onClick = {
                                    val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:support@rcz.study")
                                        putExtra(Intent.EXTRA_SUBJECT, "RCZ App Support")
                                    }
                                    runCatching {
                                        context.startActivity(Intent.createChooser(emailIntent, "RCZ Support"))
                                    }.onFailure {
                                        toastMessage = "support@rcz.study"
                                    }
                                },
                                testTag = "settings_contact_us_row",
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            ArrowPreference(
                                icon = Icons.Filled.BugReport,
                                iconTint = colors.streakOrange,
                                label = strings.reportBug,
                                onClick = onOpenBugReport,
                                testTag = "settings_bug_report_row",
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            ArrowPreference(
                                icon = Icons.Filled.PrivacyTip,
                                iconTint = colors.onSurfaceMuted,
                                label = strings.privacyPolicy,
                                onClick = { activePolicy = PolicyType.PRIVACY },
                                testTag = "settings_privacy_row",
                            )
                            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.4f))
                            ArrowPreference(
                                icon = Icons.Filled.Description,
                                iconTint = colors.onSurfaceMuted,
                                label = strings.termsConditions,
                                onClick = { activePolicy = PolicyType.TERMS },
                                testTag = "settings_terms_row",
                            )
                        }
                    }

                    item {
                        Text(
                            text = "${strings.appVersionLabel}: 1.0.0",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                        )
                    }

                    // Danger Zone
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 20.dp),
                            horizontalAlignment = Alignment.Start,
                        ) {
                            Text(
                                text = if (strings.isArabic) "خطر" else "Danger Zone",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.dangerRed,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("delete_account_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteForever,
                                    contentDescription = null,
                                    tint = colors.dangerRed,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.deleteAccountButton,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.dangerRed,
                                )
                            }
                        }
                    }
                }
            }
        }

        RczToastBanner(
            message = toastMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
        )
    }

    if (showDeleteConfirm) {
        DeleteAccountConfirmDialog(
            onDismiss = { showDeleteConfirm = false },
            onConfirmDelete = {
                showDeleteConfirm = false
                onAccountDeleted()
            },
        )
    }

    if (showTimePickerDialog) {
        ReminderTimePickerDialog(
            initialTimeHHmm = state.settings.reminderTime,
            onDismiss = { showTimePickerDialog = false },
            onConfirmTime = { formatted ->
                onReminderTimeChange(formatted)
                showTimePickerDialog = false
                toastMessage = "${strings.reminderTimePrefix} $formatted"
            },
        )
    }

    activePolicy?.let { policy ->
        PolicyWebViewDialog(
            policyType = policy,
            isDarkTheme = state.settings.isDarkTheme,
            commissionPercent = state.appConfig.commissionPercent,
            onDismiss = { activePolicy = null },
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalRczColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = colors.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
        Card(
            colors = CardDefaults.cardColors(containerColor = colors.surfaceSubtle),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.border.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(content = content)
        }
    }
}

@Composable
private fun SwitchPreference(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val colors = LocalRczColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint)
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.brandBlue,
            ),
        )
    }
}

@Composable
private fun SliderPreference(
    label: String,
    valueLabel: String,
    smallLabel: String,
    mediumLabel: String,
    largeLabel: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String,
) {
    val colors = LocalRczColors.current
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Filled.FormatSize, contentDescription = null, tint = colors.brandBlue)
                Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
            }
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.brandBlue,
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 1f..3f,
            steps = 1,
            colors = SliderDefaults.colors(
                thumbColor = colors.brandBlue,
                activeTrackColor = colors.brandBlue,
            ),
            modifier = Modifier.testTag(testTag),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(smallLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
            Text(mediumLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
            Text(largeLabel, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
        }
    }
}

@Composable
private fun NumberInputPreference(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    rangeHint: String,
    outOfRangeHint: String,
    valueText: String,
    onValueTextChange: (String) -> Unit,
    onCommitFallback: () -> Unit,
    testTag: String,
) {
    val colors = LocalRczColors.current
    val parsed = valueText.toIntOrNull()
    val outOfRange = valueText.isNotEmpty() && (parsed == null || parsed !in 5..100)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint)
            Column {
                Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                Text(
                    text = if (outOfRange) outOfRangeHint else rangeHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (outOfRange) colors.dangerRed else colors.onSurfaceMuted,
                )
            }
        }
        OutlinedTextField(
            value = valueText,
            onValueChange = onValueTextChange,
            singleLine = true,
            isError = outOfRange,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            ),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .width(76.dp)
                .onFocusChanged { focusState ->
                    if (!focusState.isFocused) {
                        onCommitFallback()
                    }
                }
                .testTag(testTag),
        )
    }
}

@Composable
private fun ArrowPreference(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    trailingText: String? = null,
    trailingColor: Color? = null,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val colors = LocalRczColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp)
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = iconTint)
            Text(text = label, style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (trailingText != null) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = trailingColor ?: colors.onSurfaceMuted,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceMuted,
            )
        }
    }
}
