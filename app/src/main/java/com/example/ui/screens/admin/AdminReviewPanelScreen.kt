package com.example.ui.screens.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.AdminSubmission
import com.example.model.AdminUserSummary
import com.example.model.AdminWithdrawalItem
import com.example.model.AppGlobalConfig
import com.example.model.MarketplaceProduct
import com.example.model.SellerBadge
import com.example.model.StarterCard
import com.example.model.SubmissionStatus
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.RczBackButton
import com.example.ui.components.RczNetworkImage
import com.example.ui.components.RczToastBanner
import com.example.ui.components.RczUserAvatar
import com.example.ui.components.ThemeToggleButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.RczStrings
import com.example.ui.i18n.localizeSubject
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

private enum class AdminNavSection(val icon: ImageVector) {
    DASHBOARD(Icons.Filled.Dashboard),
    REVIEW(Icons.Filled.FactCheck),
    PUBLISHED(Icons.Filled.Inventory2),
    APP_CONTROL(Icons.Filled.Tune),
    CARDS(Icons.Filled.Style),
    USERS(Icons.Filled.Group),
    WITHDRAWALS(Icons.Filled.AccountBalanceWallet),
    COMPETITIONS(Icons.Filled.EmojiEvents),
    REPORTS(Icons.Filled.Flag),
    ;

    fun label(strings: RczStrings): String = when (this) {
        DASHBOARD -> strings.adminNavDashboard
        REVIEW -> strings.adminNavReview
        PUBLISHED -> strings.adminNavPublished
        APP_CONTROL -> strings.adminNavAppControl
        CARDS -> strings.adminNavCards
        USERS -> strings.adminNavUsers
        WITHDRAWALS -> strings.adminNavWithdrawals
        COMPETITIONS -> strings.adminNavCompetitions
        REPORTS -> strings.adminNavReports
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReviewPanelScreen(
    state: RczUiState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onApproveSubmission: (String) -> Unit,
    onRejectSubmission: (String, String) -> Unit,
    onSaveAppConfig: (AppGlobalConfig, (Boolean) -> Unit) -> Unit = { _, cb -> cb(false) },
    onUploadBrandImage: (Uri, String, (String) -> Unit) -> Unit = { _, _, _ -> },
    onSaveStarterCard: (StarterCard, (Boolean) -> Unit) -> Unit = { _, cb -> cb(false) },
    onDeleteStarterCard: (String) -> Unit = {},
    onAdminUpdateUser: (String, Map<String, Any?>) -> Unit = { _, _ -> },
    onModerateWithdrawal: (AdminWithdrawalItem, String) -> Unit = { _, _ -> },
    onCreateCompetition: (String, String, Int, Boolean, Int, (Boolean) -> Unit) -> Unit = { _, _, _, _, _, cb -> cb(false) },
    onDeleteTournament: (String) -> Unit = {},
    onResolveBugReport: (String, String) -> Unit = { _, _ -> },
    onResolveReport: (String, String) -> Unit = { _, _ -> },
    onUpdateMarketplaceProduct: (String, String, String, String, Int, Boolean, String) -> Unit = { _, _, _, _, _, _, _ -> },
    onDeleteMarketplaceProduct: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    var activeSection by remember { mutableStateOf(AdminNavSection.DASHBOARD) }
    var searchQuery by remember { mutableStateOf("") }
    var userSearchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("الكل") }
    var subjectExpanded by remember { mutableStateOf(false) }

    var activeModalSubmission by remember { mutableStateOf<AdminSubmission?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var rejectError by remember { mutableStateOf(false) }

    var editingProduct by remember { mutableStateOf<MarketplaceProduct?>(null) }
    var showStarterCardDialog by remember { mutableStateOf(false) }
    var editingStarterCard by remember { mutableStateOf<StarterCard?>(null) }
    var editingUserBalance by remember { mutableStateOf<AdminUserSummary?>(null) }
    var showCompetitionDialog by remember { mutableStateOf(false) }

    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600)
            toastMessage = null
        }
    }

    val startOfTodayMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val todaySalesEgp = remember(state.adminOrders, startOfTodayMillis) {
        state.adminOrders.filter { it.createdAtMillis >= startOfTodayMillis }
            .sumOf { it.amountEgp }
    }
    val todayCommissionEgp = remember(state.adminOrders, startOfTodayMillis) {
        state.adminOrders.filter { it.createdAtMillis >= startOfTodayMillis }
            .sumOf { it.rczCommissionEgp }
    }
    val newUsersToday = remember(state.adminUsers, startOfTodayMillis) {
        state.adminUsers.count { it.createdAtMillis >= startOfTodayMillis }
    }
    val openReportsCount = remember(state.adminBugReports, state.adminReports) {
        state.adminBugReports.count { it.status == "open" } +
            state.adminReports.count { it.status == "open" || it.status.isBlank() }
    }
    val pendingWithdrawalsCount = remember(state.adminWithdrawals) {
        state.adminWithdrawals.count { it.status == "pending" }
    }

    val subjects = remember {
        listOf("الكل", "رياضيات", "أحياء", "فيزياء", "كيمياء", "تشريح", "تاريخ", "لغة عربية", "لغة إنجليزية")
    }

    val pendingSubmissions = remember(state.adminSubmissions, searchQuery, selectedSubject) {
        state.adminSubmissions.filter { sub ->
            sub.status == SubmissionStatus.PENDING &&
                (selectedSubject == "الكل" || sub.subject == selectedSubject) &&
                (searchQuery.isBlank() ||
                    sub.title.contains(searchQuery, ignoreCase = true) ||
                    sub.sellerName.contains(searchQuery, ignoreCase = true))
        }
    }

    val filteredUsers = remember(state.adminUsers, userSearchQuery) {
        val q = userSearchQuery.trim()
        if (q.isBlank()) {
            state.adminUsers
        } else {
            state.adminUsers.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.email.contains(q, ignoreCase = true) ||
                    it.uid.contains(q, ignoreCase = true)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("admin_review_panel_screen"),
    ) {
        val isWide = maxWidth >= 760.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isWide) {
                Surface(
                    color = colors.surfaceSubtle,
                    modifier = Modifier
                        .width(240.dp)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(20.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (state.appConfig.appLogoUrl.isNotBlank()) {
                                    RczNetworkImage(
                                        url = state.appConfig.appLogoUrl,
                                        contentDescription = strings.adminPanelTitle,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(colors.brandBlue),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Shield,
                                            contentDescription = null,
                                            tint = colors.onBrandBlue,
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = strings.adminPanelTitle,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = strings.adminSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                AdminNavSection.entries.forEach { sec ->
                                    val selected = sec == activeSection
                                    val badgeCount = when (sec) {
                                        AdminNavSection.REVIEW -> state.pendingQueueCount
                                        AdminNavSection.WITHDRAWALS -> pendingWithdrawalsCount
                                        AdminNavSection.REPORTS -> openReportsCount
                                        AdminNavSection.USERS -> state.adminUsers.size
                                        else -> 0
                                    }
                                    Surface(
                                        color = if (selected) colors.brandBlue else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { activeSection = sec }
                                            .testTag("admin_nav_${sec.name.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Icon(
                                                    imageVector = sec.icon,
                                                    contentDescription = null,
                                                    tint = if (selected) colors.onBrandBlue else colors.onSurfaceMuted,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Text(
                                                    text = sec.label(strings),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (selected) colors.onBrandBlue else colors.onSurfaceMuted,
                                                )
                                            }
                                            if (badgeCount > 0) {
                                                Surface(
                                                    color = if (sec == AdminNavSection.REPORTS && !selected) colors.dangerRed else colors.surface,
                                                    shape = CircleShape,
                                                ) {
                                                    Text(
                                                        text = badgeCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (sec == AdminNavSection.REPORTS && !selected) Color.White else colors.onSurface,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    color = Color.Transparent,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(onClick = onOpenSettings),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Settings,
                                            contentDescription = null,
                                            tint = colors.onSurfaceMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = strings.settingsButton,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceMuted,
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 12.dp),
                        ) {
                            RczUserAvatar(
                                name = state.profile.fullName.ifBlank { "Admin" },
                                avatarUrl = state.profile.avatarUrl,
                                modifier = Modifier.size(36.dp),
                            )
                            Column {
                                Text(
                                    text = state.profile.fullName.ifBlank { "Admin" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = state.profile.email.ifBlank { "admin" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.onSurfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                Surface(color = colors.surface) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                RczBackButton(onClick = onBack, contentDescription = strings.back)
                                Column {
                                    Text(
                                        text = activeSection.label(strings),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = strings.adminSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LanguageToggleChip(
                                    languageCode = state.settings.languageCode,
                                    onToggle = onToggleLanguage,
                                )
                                ThemeToggleButton(isDark = state.settings.isDarkTheme, onToggle = onToggleTheme)
                                if (isWide) {
                                    OutlinedButton(
                                        onClick = onBack,
                                        border = BorderStroke(1.dp, colors.dangerRed.copy(alpha = 0.45f)),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.dangerRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(strings.back, color = colors.dangerRed)
                                    }
                                }
                            }
                        }

                        if (!isWide) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(AdminNavSection.entries, key = { it.name }) { sec ->
                                    val selected = sec == activeSection
                                    Surface(
                                        color = if (selected) colors.brandBlue else colors.surfaceSubtle,
                                        shape = CircleShape,
                                        border = if (selected) null else BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { activeSection = sec }
                                            .testTag("admin_chip_${sec.name.lowercase()}"),
                                    ) {
                                        Text(
                                            text = sec.label(strings),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            ),
                                            color = if (selected) colors.onBrandBlue else colors.onSurfaceMuted,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.6f))
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Live Stats Cards (0 fake numbers)
                    item {
                        val salesText = "${todaySalesEgp.roundToInt()} ${strings.currencyEgp}"
                        val commText = "${todayCommissionEgp.roundToInt()} ${strings.currencyEgp}"
                        val commissionDelta = "${state.appConfig.commissionPercent}%"
                        val pendingDelta = if (strings.isArabic) "${state.rejectedQueueCount} مرفوض" else "${state.rejectedQueueCount} rejected"
                        val usersDelta = if (strings.isArabic) "+$newUsersToday اليوم" else "+$newUsersToday today"
                        val ordersDelta = if (strings.isArabic) "${state.adminOrders.size} طلب" else "${state.adminOrders.size} orders"

                        if (isWide) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AdminStatCard(strings.adminSalesToday, salesText, ordersDelta, colors.successGreen, Icons.Filled.Payments, colors.brandBlue, Modifier.weight(1f).fillMaxHeight())
                                AdminStatCard(strings.adminCommissionToday, commText, commissionDelta, colors.onSurfaceMuted, Icons.Filled.AccountBalanceWallet, colors.successGreen, Modifier.weight(1f).fillMaxHeight())
                                AdminStatCard(strings.adminPendingCount, state.pendingQueueCount.toString(), pendingDelta, colors.streakOrange, Icons.Filled.PendingActions, colors.streakOrange, Modifier.weight(1f).fillMaxHeight())
                                AdminStatCard(strings.adminUsersCount, state.adminUsers.size.toString(), usersDelta, colors.premiumViolet, Icons.Filled.PersonAdd, colors.premiumViolet, Modifier.weight(1f).fillMaxHeight())
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AdminStatCard(strings.adminSalesToday, salesText, ordersDelta, colors.successGreen, Icons.Filled.Payments, colors.brandBlue, Modifier.weight(1f).fillMaxHeight())
                                    AdminStatCard(strings.adminCommissionToday, commText, commissionDelta, colors.onSurfaceMuted, Icons.Filled.AccountBalanceWallet, colors.successGreen, Modifier.weight(1f).fillMaxHeight())
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AdminStatCard(strings.adminPendingCount, state.pendingQueueCount.toString(), pendingDelta, colors.streakOrange, Icons.Filled.PendingActions, colors.streakOrange, Modifier.weight(1f).fillMaxHeight())
                                    AdminStatCard(strings.adminUsersCount, state.adminUsers.size.toString(), usersDelta, colors.premiumViolet, Icons.Filled.PersonAdd, colors.premiumViolet, Modifier.weight(1f).fillMaxHeight())
                                }
                            }
                        }
                    }

                    when (activeSection) {
                        AdminNavSection.DASHBOARD -> {
                            item {
                                AdminOverviewSection(
                                    state = state,
                                    strings = strings,
                                    onNavigate = { activeSection = it },
                                    pendingWithdrawalsCount = pendingWithdrawalsCount,
                                    openReportsCount = openReportsCount,
                                )
                            }
                        }

                        AdminNavSection.REVIEW -> {
                            item {
                                Surface(
                                    color = colors.surfaceSubtle,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, colors.border.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Text(
                                            text = strings.adminNavReview,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.onSurface,
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            OutlinedTextField(
                                                value = searchQuery,
                                                onValueChange = { searchQuery = it },
                                                placeholder = {
                                                    Text(
                                                        text = strings.searchNotesHint,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = colors.onSurfaceMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                },
                                                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurfaceMuted) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = colors.surface,
                                                    unfocusedContainerColor = colors.surface,
                                                    focusedBorderColor = colors.brandBlue,
                                                    unfocusedBorderColor = colors.border,
                                                ),
                                                modifier = Modifier.weight(1f),
                                            )

                                            ExposedDropdownMenuBox(
                                                expanded = subjectExpanded,
                                                onExpandedChange = { subjectExpanded = !subjectExpanded },
                                                modifier = Modifier.width(136.dp),
                                            ) {
                                                OutlinedTextField(
                                                    value = localizeSubject(selectedSubject, strings.isArabic),
                                                    onValueChange = {},
                                                    readOnly = true,
                                                    singleLine = true,
                                                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = subjectExpanded) },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = OutlinedTextFieldDefaults.colors(
                                                        focusedContainerColor = colors.surface,
                                                        unfocusedContainerColor = colors.surface,
                                                        focusedBorderColor = colors.brandBlue,
                                                        unfocusedBorderColor = colors.border,
                                                    ),
                                                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                                )
                                                ExposedDropdownMenu(
                                                    expanded = subjectExpanded,
                                                    onDismissRequest = { subjectExpanded = false },
                                                    containerColor = colors.surfaceSubtle,
                                                ) {
                                                    subjects.forEach { subj ->
                                                        DropdownMenuItem(
                                                            text = { Text(localizeSubject(subj, strings.isArabic), color = colors.onSurface) },
                                                            onClick = {
                                                                selectedSubject = subj
                                                                subjectExpanded = false
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (pendingSubmissions.isEmpty()) {
                                item {
                                    EmptyAdminCard(
                                        if (strings.isArabic) "لا توجد طلبات معلقة مطابقة حالياً." else "No pending review submissions right now.",
                                    )
                                }
                            } else {
                                items(pendingSubmissions, key = { it.id }) { sub ->
                                    SubmissionReviewCard(
                                        submission = sub,
                                        strings = strings,
                                        onPreview = {
                                            rejectReason = ""
                                            rejectError = false
                                            activeModalSubmission = sub
                                        },
                                        onApprove = {
                                            onApproveSubmission(sub.id)
                                            toastMessage = if (strings.isArabic) "تم قبول المحتوى ونشره" else "Submission approved & published"
                                        },
                                        onReject = {
                                            rejectReason = ""
                                            rejectError = false
                                            activeModalSubmission = sub
                                        },
                                    )
                                }
                            }
                        }

                        AdminNavSection.PUBLISHED -> {
                            if (state.products.isEmpty()) {
                                item {
                                    EmptyAdminCard(
                                        if (strings.isArabic) "لا يوجد محتوى منشور في المتجر بعد." else "No published marketplace products yet.",
                                    )
                                }
                            } else {
                                items(state.products, key = { "pub_${it.id}" }) { prod ->
                                    Surface(
                                        color = colors.surfaceSubtle,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            RczNetworkImage(
                                                url = prod.coverUrl,
                                                contentDescription = prod.title,
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(RoundedCornerShape(10.dp)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = prod.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${prod.sellerName} • ${localizeSubject(prod.subject, strings.isArabic)} • ${prod.priceEgp} ${strings.currencyEgp}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceMuted,
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    onUpdateMarketplaceProduct(
                                                        prod.id,
                                                        prod.title,
                                                        prod.subject,
                                                        prod.description,
                                                        prod.priceEgp,
                                                        !prod.isFeatured,
                                                        "published",
                                                    )
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = "Feature",
                                                    tint = if (prod.isFeatured) colors.coinGold else colors.onSurfaceMuted,
                                                )
                                            }
                                            IconButton(onClick = { editingProduct = prod }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = colors.brandBlue)
                                            }
                                            IconButton(onClick = { onDeleteMarketplaceProduct(prod.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = colors.dangerRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminNavSection.APP_CONTROL -> {
                            item {
                                AppGlobalControlEditor(
                                    config = state.appConfig,
                                    isSaving = state.isSavingConfig,
                                    isUploadingImage = state.isUploadingBrandImage,
                                    strings = strings,
                                    onUploadBrandImage = onUploadBrandImage,
                                    onSave = { updated ->
                                        onSaveAppConfig(updated) { ok ->
                                            if (ok) toastMessage = strings.configSavedMsg
                                        }
                                    },
                                )
                            }
                        }

                        AdminNavSection.CARDS -> {
                            item {
                                Button(
                                    onClick = {
                                        editingStarterCard = null
                                        showStarterCardDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.brandBlue,
                                        contentColor = colors.onBrandBlue,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("admin_add_card_button"),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.adminAddStarterCard, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (state.starterCards.isEmpty()) {
                                item {
                                    EmptyAdminCard(
                                        if (strings.isArabic) "لا توجد كروت مقترحة منشورة حالياً." else "No app starter cards published yet.",
                                    )
                                }
                            } else {
                                items(state.starterCards, key = { it.id }) { card ->
                                    Surface(
                                        color = colors.surfaceSubtle,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(14.dp),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (card.imageUrl.isNotBlank()) {
                                                RczNetworkImage(
                                                    url = card.imageUrl,
                                                    contentDescription = card.title,
                                                    modifier = Modifier
                                                        .size(50.dp)
                                                        .clip(RoundedCornerShape(10.dp)),
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Text(card.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                                                Text("${localizeSubject(card.subject, strings.isArabic)} • ${if (card.active) (if (strings.isArabic) "نشط" else "Active") else (if (strings.isArabic) "متوقف" else "Hidden")}", style = MaterialTheme.typography.labelSmall, color = colors.brandBlue)
                                                Text(card.question, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            IconButton(
                                                onClick = {
                                                    editingStarterCard = card
                                                    showStarterCardDialog = true
                                                },
                                            ) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit card", tint = colors.brandBlue)
                                            }
                                            IconButton(onClick = { onDeleteStarterCard(card.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = colors.dangerRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminNavSection.USERS -> {
                            item {
                                OutlinedTextField(
                                    value = userSearchQuery,
                                    onValueChange = { userSearchQuery = it },
                                    placeholder = { Text(strings.adminUsersSearchHint) },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.onSurfaceMuted) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_user_search_input"),
                                )
                            }
                            if (filteredUsers.isEmpty()) {
                                item {
                                    EmptyAdminCard(
                                        if (strings.isArabic) "لا يوجد مستخدمون مسجلون مطابقون." else "No matching registered users found.",
                                    )
                                }
                            } else {
                                items(filteredUsers, key = { it.uid }) { user ->
                                    AdminUserCard(
                                        user = user,
                                        strings = strings,
                                        onToggleRole = {
                                            val nextRole = if (user.role == "admin") "user" else "admin"
                                            onAdminUpdateUser(user.uid, mapOf("role" to nextRole))
                                        },
                                        onTogglePlan = {
                                            val nextPlan = if (user.plan == "premium") "free" else "premium"
                                            onAdminUpdateUser(user.uid, mapOf("plan" to nextPlan))
                                        },
                                        onToggleSuspend = {
                                            onAdminUpdateUser(user.uid, mapOf("suspended" to !user.suspended))
                                        },
                                        onEditBalance = { editingUserBalance = user },
                                    )
                                }
                            }
                        }

                        AdminNavSection.WITHDRAWALS -> {
                            if (state.adminWithdrawals.isEmpty()) {
                                item {
                                    EmptyAdminCard(strings.noWithdrawalsYet)
                                }
                            } else {
                                items(state.adminWithdrawals, key = { it.id }) { item ->
                                    Surface(
                                        color = colors.surfaceSubtle,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "${item.amountEgp} ${strings.currencyEgp} — ${item.methodLabel}",
                                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = colors.onSurface,
                                                    )
                                                    Text(
                                                        text = "${item.sellerId} • ${item.accountMask}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onSurfaceMuted,
                                                    )
                                                }
                                                StatusPill(status = item.status, isArabic = strings.isArabic)
                                            }
                                            if (item.status == "pending") {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                ) {
                                                    Button(
                                                        onClick = { onModerateWithdrawal(item, "completed") },
                                                        colors = ButtonDefaults.buttonColors(containerColor = colors.successGreen, contentColor = Color.White),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text(strings.adminApprovePayout, style = MaterialTheme.typography.labelMedium)
                                                    }
                                                    OutlinedButton(
                                                        onClick = { onModerateWithdrawal(item, "rejected") },
                                                        border = BorderStroke(1.dp, colors.dangerRed),
                                                        shape = RoundedCornerShape(10.dp),
                                                        modifier = Modifier.weight(1f),
                                                    ) {
                                                        Text(strings.adminRejectPayout, color = colors.dangerRed, style = MaterialTheme.typography.labelMedium)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminNavSection.COMPETITIONS -> {
                            item {
                                Button(
                                    onClick = { showCompetitionDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.brandBlue,
                                        contentColor = colors.onBrandBlue,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.adminAddCompetition, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (state.tournaments.isEmpty()) {
                                item { EmptyAdminCard(strings.noTournamentsYet) }
                            } else {
                                items(state.tournaments, key = { it.id }) { tour ->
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(tour.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                                                Text(
                                                    text = "${tour.prizeCoins} Coins • ${tour.participants} • ${tour.timeLeft}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = colors.onSurfaceMuted,
                                                )
                                            }
                                            IconButton(onClick = { onDeleteTournament(tour.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = colors.dangerRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AdminNavSection.REPORTS -> {
                            if (state.adminBugReports.isEmpty() && state.adminReports.isEmpty()) {
                                item {
                                    EmptyAdminCard(
                                        if (strings.isArabic) "لا توجد بلاغات مفتوحة حالياً." else "No reports or bug tickets right now.",
                                    )
                                }
                            } else {
                                items(state.adminBugReports, key = { "bug_${it.id}" }) { bug ->
                                    Surface(
                                        color = colors.surfaceSubtle,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, colors.border),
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
                                                    text = bug.title,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = colors.onSurface,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                StatusPill(status = bug.status, isArabic = strings.isArabic)
                                            }
                                            Text(bug.description, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceMuted)
                                            if (bug.deviceInfo.isNotBlank()) {
                                                Text(bug.deviceInfo, style = MaterialTheme.typography.labelSmall, color = colors.brandBlue)
                                            }
                                            if (bug.status == "open") {
                                                Button(
                                                    onClick = { onResolveBugReport(bug.id, "resolved") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = colors.successGreen, contentColor = Color.White),
                                                    shape = RoundedCornerShape(10.dp),
                                                ) {
                                                    Text(strings.adminResolveReport)
                                                }
                                            }
                                        }
                                    }
                                }
                                items(state.adminReports, key = { "rep_${it.id}" }) { rep ->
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
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(rep.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                                                if (rep.details.isNotBlank()) {
                                                    Text(rep.details, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceMuted)
                                                }
                                            }
                                            if (rep.status == "open" || rep.status.isBlank()) {
                                                Button(
                                                    onClick = { onResolveReport(rep.id, "resolved") },
                                                    colors = ButtonDefaults.buttonColors(containerColor = colors.successGreen, contentColor = Color.White),
                                                    shape = RoundedCornerShape(10.dp),
                                                ) {
                                                    Text(strings.adminResolveReport)
                                                }
                                            } else {
                                                StatusPill(status = rep.status, isArabic = strings.isArabic)
                                            }
                                        }
                                    }
                                }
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

    // Submission Review Modal
    activeModalSubmission?.let { sub ->
        var reasonDropdownExpanded by remember { mutableStateOf(false) }
        val rejectReasons = remember(strings.isArabic) {
            if (strings.isArabic) {
                listOf("محتوى مكرر", "بيانات تواصل موجودة", "جودة منخفضة", "محتوى مخالف", "أخرى")
            } else {
                listOf("Duplicate content", "Contains contact info", "Low quality", "Policy violation", "Other")
            }
        }

        Dialog(
            onDismissRequest = { activeModalSubmission = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(
                color = colors.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .widthIn(max = 760.dp)
                    .heightIn(max = 680.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Preview, contentDescription = null, tint = colors.brandBlue)
                            Text(
                                text = sub.title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { activeModalSubmission = null }) {
                            Icon(Icons.Filled.Close, contentDescription = strings.close, tint = colors.onSurfaceMuted)
                        }
                    }

                    HorizontalDivider(thickness = 1.dp, color = colors.border)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Surface(
                            color = colors.surfaceSubtle,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(sub.meta, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceMuted)
                                if (sub.coverUrl.isNotBlank()) {
                                    RczNetworkImage(
                                        url = sub.coverUrl,
                                        contentDescription = sub.title,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(160.dp)
                                            .clip(RoundedCornerShape(10.dp)),
                                    )
                                }
                                Text(sub.previewHeading, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                                Text(sub.previewBody, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceMuted)
                            }
                        }

                        ExposedDropdownMenuBox(
                            expanded = reasonDropdownExpanded,
                            onExpandedChange = { reasonDropdownExpanded = !reasonDropdownExpanded },
                        ) {
                            OutlinedTextField(
                                value = rejectReason.ifEmpty {
                                    if (strings.isArabic) "اختر سبب الرفض (عند الرفض)..." else "Select rejection reason..."
                                },
                                onValueChange = {},
                                readOnly = true,
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reasonDropdownExpanded) },
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colors.dangerRed,
                                    unfocusedBorderColor = if (rejectError) colors.dangerRed else colors.border,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                            )
                            ExposedDropdownMenu(
                                expanded = reasonDropdownExpanded,
                                onDismissRequest = { reasonDropdownExpanded = false },
                                containerColor = colors.surfaceSubtle,
                            ) {
                                rejectReasons.forEach { reason ->
                                    DropdownMenuItem(
                                        text = { Text(reason, color = colors.onSurface) },
                                        onClick = {
                                            rejectReason = reason
                                            rejectError = false
                                            reasonDropdownExpanded = false
                                        },
                                    )
                                }
                            }
                        }

                        if (rejectError) {
                            Text(
                                text = if (strings.isArabic) "يرجى اختيار سبب الرفض أولاً." else "Please select a rejection reason.",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.dangerRed,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    onApproveSubmission(sub.id)
                                    activeModalSubmission = null
                                    toastMessage = if (strings.isArabic) "تم قبول المحتوى ونشره" else "Approved & published"
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.successGreen, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("modal_confirm_approve_button"),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (strings.isArabic) "قبول" else "Approve", fontWeight = FontWeight.Bold)
                            }

                            Button(
                                onClick = {
                                    if (rejectReason.isBlank()) {
                                        rejectError = true
                                    } else {
                                        onRejectSubmission(sub.id, rejectReason)
                                        activeModalSubmission = null
                                        toastMessage = if (strings.isArabic) "تم رفض المحتوى" else "Rejected"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.dangerRed, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("modal_confirm_reject_button"),
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (strings.isArabic) "رفض" else "Reject", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Published Product Dialog
    editingProduct?.let { prod ->
        var editTitle by remember(prod.id) { mutableStateOf(prod.title) }
        var editSubject by remember(prod.id) { mutableStateOf(prod.subject) }
        var editPrice by remember(prod.id) { mutableStateOf(prod.priceEgp.toString()) }
        var editDesc by remember(prod.id) { mutableStateOf(prod.description) }
        var editFeatured by remember(prod.id) { mutableStateOf(prod.isFeatured) }

        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text(if (strings.isArabic) "تعديل المنتج" else "Edit Product") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text(strings.contentTitleLabel) }, singleLine = true)
                    OutlinedTextField(value = editSubject, onValueChange = { editSubject = it }, label = { Text(strings.subjectLabel) }, singleLine = true)
                    OutlinedTextField(
                        value = editPrice,
                        onValueChange = { editPrice = it.filter(Char::isDigit) },
                        label = { Text(strings.priceEgpLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text(strings.shortDescriptionLabel) }, minLines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.featuredMarketplace)
                        Switch(checked = editFeatured, onCheckedChange = { editFeatured = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedPrice = editPrice.toIntOrNull()?.coerceAtLeast(0) ?: prod.priceEgp
                        onUpdateMarketplaceProduct(
                            prod.id,
                            editTitle.trim().ifBlank { prod.title },
                            editSubject.trim().ifBlank { prod.subject },
                            editDesc.trim(),
                            parsedPrice,
                            editFeatured,
                            "published",
                        )
                        editingProduct = null
                    },
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingProduct = null }) { Text(strings.cancel) }
            },
        )
    }

    // Starter Card Create / Edit Dialog
    if (showStarterCardDialog) {
        val base = editingStarterCard
        var cardTitle by remember(base?.id) { mutableStateOf(base?.title.orEmpty()) }
        var cardSubject by remember(base?.id) { mutableStateOf(base?.subject ?: "رياضيات") }
        var cardQuestion by remember(base?.id) { mutableStateOf(base?.question.orEmpty()) }
        var cardAnswer by remember(base?.id) { mutableStateOf(base?.answer.orEmpty()) }
        var cardImageUrl by remember(base?.id) { mutableStateOf(base?.imageUrl.orEmpty()) }
        var cardActive by remember(base?.id) { mutableStateOf(base?.active ?: true) }

        val cardImagePicker = rememberLauncherForActivityResult(
            ActivityResultContracts.PickVisualMedia(),
        ) { uri ->
            if (uri != null) {
                onUploadBrandImage(uri, "cards") { uploadedUrl -> cardImageUrl = uploadedUrl }
            }
        }

        AlertDialog(
            onDismissRequest = { showStarterCardDialog = false },
            title = { Text(strings.adminAddStarterCard) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(value = cardTitle, onValueChange = { cardTitle = it }, label = { Text(strings.deckTitleLabel) }, singleLine = true)
                    OutlinedTextField(value = cardSubject, onValueChange = { cardSubject = it }, label = { Text(strings.subjectLabel) }, singleLine = true)
                    OutlinedTextField(value = cardQuestion, onValueChange = { cardQuestion = it }, label = { Text(strings.questionLabel) }, minLines = 2)
                    OutlinedTextField(value = cardAnswer, onValueChange = { cardAnswer = it }, label = { Text(strings.answerLabel) }, minLines = 2)
                    OutlinedTextField(value = cardImageUrl, onValueChange = { cardImageUrl = it }, label = { Text(strings.adminLogoUrlLabel) }, singleLine = true)
                    OutlinedButton(
                        onClick = {
                            cardImagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.adminPickLogoImage)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(if (strings.isArabic) "تفعيل الكارت في التطبيق" else "Show in App")
                        Switch(checked = cardActive, onCheckedChange = { cardActive = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = cardTitle.isNotBlank() && cardQuestion.isNotBlank() && cardAnswer.isNotBlank(),
                    onClick = {
                        val card = StarterCard(
                            id = base?.id.orEmpty(),
                            title = cardTitle.trim(),
                            subject = cardSubject.trim().ifBlank { "عام" },
                            question = cardQuestion.trim(),
                            answer = cardAnswer.trim(),
                            imageUrl = cardImageUrl.trim(),
                            active = cardActive,
                            createdAtMillis = base?.createdAtMillis ?: System.currentTimeMillis(),
                        )
                        onSaveStarterCard(card) { ok ->
                            if (ok) showStarterCardDialog = false
                        }
                    },
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showStarterCardDialog = false }) { Text(strings.cancel) }
            },
        )
    }

    // Edit User Balance / Coins Dialog
    editingUserBalance?.let { user ->
        var coinsInput by remember(user.uid) { mutableStateOf(user.coins.toString()) }
        var withdrawableInput by remember(user.uid) { mutableStateOf(user.withdrawableEgp.toString()) }

        AlertDialog(
            onDismissRequest = { editingUserBalance = null },
            title = { Text("${user.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = coinsInput,
                        onValueChange = { coinsInput = it.filter(Char::isDigit) },
                        label = { Text(strings.coinsTitle) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = withdrawableInput,
                        onValueChange = { withdrawableInput = it.filter(Char::isDigit) },
                        label = { Text(strings.availableToWithdraw) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val nextCoins = coinsInput.toIntOrNull() ?: user.coins
                        val nextBalance = withdrawableInput.toIntOrNull() ?: user.withdrawableEgp
                        onAdminUpdateUser(
                            user.uid,
                            mapOf(
                                "coins" to nextCoins,
                                "withdrawableEgp" to nextBalance,
                            ),
                        )
                        editingUserBalance = null
                    },
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingUserBalance = null }) { Text(strings.cancel) }
            },
        )
    }

    // Create Competition Dialog
    if (showCompetitionDialog) {
        var title by remember { mutableStateOf("") }
        var prizeCoins by remember { mutableStateOf("500") }
        var durationHours by remember { mutableStateOf("48") }
        var type by remember { mutableStateOf("tournament") }
        var isPremiumOnly by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showCompetitionDialog = false },
            title = { Text(strings.adminAddCompetition) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(strings.deckTitleLabel) }, singleLine = true)
                    OutlinedTextField(
                        value = prizeCoins,
                        onValueChange = { prizeCoins = it.filter(Char::isDigit) },
                        label = { Text("Coins") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = durationHours,
                        onValueChange = { durationHours = it.filter(Char::isDigit) },
                        label = { Text(if (strings.isArabic) "المدة (ساعات)" else "Duration (hours)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = type == "tournament",
                            onClick = { type = "tournament" },
                            label = { Text(strings.tabTournaments) },
                        )
                        FilterChip(
                            selected = type == "upcoming",
                            onClick = { type = "upcoming" },
                            label = { Text(strings.upcomingCompetition) },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(strings.premiumFeatureTitle)
                        Switch(checked = isPremiumOnly, onCheckedChange = { isPremiumOnly = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = title.isNotBlank(),
                    onClick = {
                        onCreateCompetition(
                            title.trim(),
                            type,
                            prizeCoins.toIntOrNull() ?: 500,
                            isPremiumOnly,
                            durationHours.toIntOrNull() ?: 48,
                        ) { ok ->
                            if (ok) showCompetitionDialog = false
                        }
                    },
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompetitionDialog = false }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
private fun AdminOverviewSection(
    state: RczUiState,
    strings: RczStrings,
    pendingWithdrawalsCount: Int,
    openReportsCount: Int,
    onNavigate: (AdminNavSection) -> Unit,
) {
    val colors = LocalRczColors.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            color = colors.surfaceSubtle,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (strings.isArabic) "اختصارات التحكم السريع" else "Quick Admin Controls",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onNavigate(AdminNavSection.APP_CONTROL) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(strings.adminNavAppControl, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onNavigate(AdminNavSection.CARDS) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(strings.adminNavCards, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onNavigate(AdminNavSection.USERS) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("${strings.adminNavUsers} (${state.adminUsers.size})", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = { onNavigate(AdminNavSection.WITHDRAWALS) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("${strings.adminNavWithdrawals} ($pendingWithdrawalsCount)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (openReportsCount > 0) {
                    OutlinedButton(
                        onClick = { onNavigate(AdminNavSection.REPORTS) },
                        border = BorderStroke(1.dp, colors.dangerRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("${strings.adminNavReports}: $openReportsCount", color = colors.dangerRed)
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGlobalControlEditor(
    config: AppGlobalConfig,
    isSaving: Boolean,
    isUploadingImage: Boolean,
    strings: RczStrings,
    onUploadBrandImage: (Uri, String, (String) -> Unit) -> Unit,
    onSave: (AppGlobalConfig) -> Unit,
) {
    val colors = LocalRczColors.current

    var appNameAr by remember(config) { mutableStateOf(config.appNameAr) }
    var appNameEn by remember(config) { mutableStateOf(config.appNameEn) }
    var taglineAr by remember(config) { mutableStateOf(config.taglineAr) }
    var taglineEn by remember(config) { mutableStateOf(config.taglineEn) }
    var appLogoUrl by remember(config) { mutableStateOf(config.appLogoUrl) }
    var splashBannerUrl by remember(config) { mutableStateOf(config.splashBannerUrl) }
    var announcementAr by remember(config) { mutableStateOf(config.announcementAr) }
    var announcementEn by remember(config) { mutableStateOf(config.announcementEn) }
    var maintenanceMessageAr by remember(config) { mutableStateOf(config.maintenanceMessageAr) }
    var maintenanceMessageEn by remember(config) { mutableStateOf(config.maintenanceMessageEn) }

    var monthlyPrice by remember(config) { mutableStateOf(config.monthlyPriceEgp.toString()) }
    var annualPrice by remember(config) { mutableStateOf(config.annualPriceEgp.toString()) }
    var commissionPct by remember(config) { mutableStateOf(config.commissionPercent.toString()) }
    var minWithdraw by remember(config) { mutableStateOf(config.minWithdrawalEgp.toString()) }
    var freeDecks by remember(config) { mutableStateOf(config.freeMaxDecks.toString()) }
    var freeCards by remember(config) { mutableStateOf(config.freeMaxCards.toString()) }
    var welcomeCoins by remember(config) { mutableStateOf(config.welcomeCoins.toString()) }
    var dailyGoal by remember(config) { mutableStateOf(config.defaultDailyGoal.toString()) }

    var marketplaceEnabled by remember(config) { mutableStateOf(config.marketplaceEnabled) }
    var aiEnabled by remember(config) { mutableStateOf(config.aiGeneratorEnabled) }
    var competitionsEnabled by remember(config) { mutableStateOf(config.competitionsEnabled) }
    var withdrawalsEnabled by remember(config) { mutableStateOf(config.withdrawalsEnabled) }
    var registrationEnabled by remember(config) { mutableStateOf(config.registrationEnabled) }
    var maintenanceMode by remember(config) { mutableStateOf(config.maintenanceMode) }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadBrandImage(uri, "logo") { url -> appLogoUrl = url }
        }
    }
    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            onUploadBrandImage(uri, "banner") { url -> splashBannerUrl = url }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Branding & App Logo
        Surface(
            color = colors.surfaceSubtle,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.adminControlBranding, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (appLogoUrl.isNotBlank()) {
                        RczNetworkImage(
                            url = appLogoUrl,
                            contentDescription = "App Logo",
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                    }
                    OutlinedButton(
                        onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploadingImage,
                        modifier = Modifier.weight(1f),
                    ) {
                        if (isUploadingImage) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.adminPickLogoImage)
                        }
                    }
                }

                OutlinedTextField(value = appLogoUrl, onValueChange = { appLogoUrl = it }, label = { Text(strings.adminLogoUrlLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(value = splashBannerUrl, onValueChange = { splashBannerUrl = it }, label = { Text(strings.adminSplashBannerLabel) }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !isUploadingImage,
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = strings.adminSplashBannerLabel, modifier = Modifier.size(18.dp))
                    }
                }
                OutlinedTextField(value = appNameAr, onValueChange = { appNameAr = it }, label = { Text(strings.adminAppNameArLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = appNameEn, onValueChange = { appNameEn = it }, label = { Text(strings.adminAppNameEnLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = taglineAr, onValueChange = { taglineAr = it }, label = { Text(strings.adminTaglineArLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = taglineEn, onValueChange = { taglineEn = it }, label = { Text(strings.adminTaglineEnLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = announcementAr,
                    onValueChange = { announcementAr = it },
                    label = { Text(if (strings.isArabic) "إعلان عام (عربي)" else "Banner Announcement (AR)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = announcementEn,
                    onValueChange = { announcementEn = it },
                    label = { Text(if (strings.isArabic) "إعلان عام (إنجليزي)" else "Banner Announcement (EN)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Pricing & Limits
        Surface(
            color = colors.surfaceSubtle,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.adminControlPricing, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminNumField(monthlyPrice, { monthlyPrice = it }, strings.adminMonthlyPriceLabel, Modifier.weight(1f))
                    AdminNumField(annualPrice, { annualPrice = it }, strings.adminAnnualPriceLabel, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminNumField(commissionPct, { commissionPct = it }, strings.adminCommissionLabel, Modifier.weight(1f))
                    AdminNumField(minWithdraw, { minWithdraw = it }, strings.adminMinWithdrawLabel, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminNumField(freeDecks, { freeDecks = it }, strings.adminFreeMaxDecksLabel, Modifier.weight(1f))
                    AdminNumField(freeCards, { freeCards = it }, strings.adminFreeMaxCardsLabel, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AdminNumField(welcomeCoins, { welcomeCoins = it }, strings.adminWelcomeCoinsLabel, Modifier.weight(1f))
                    AdminNumField(dailyGoal, { dailyGoal = it }, strings.adminDefaultDailyGoalLabel, Modifier.weight(1f))
                }
            }
        }

        // Feature Toggles & Maintenance
        Surface(
            color = colors.surfaceSubtle,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, colors.border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(strings.adminControlToggles, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                AdminSwitchRow(strings.marketplaceTitle, marketplaceEnabled) { marketplaceEnabled = it }
                AdminSwitchRow(strings.aiGeneratorTitle, aiEnabled) { aiEnabled = it }
                AdminSwitchRow(strings.competeTitle, competitionsEnabled) { competitionsEnabled = it }
                AdminSwitchRow(strings.withdrawTitle, withdrawalsEnabled) { withdrawalsEnabled = it }
                AdminSwitchRow(strings.registerTab, registrationEnabled) { registrationEnabled = it }
                AdminSwitchRow(strings.maintenanceTitle, maintenanceMode) { maintenanceMode = it }
                if (maintenanceMode) {
                    OutlinedTextField(value = maintenanceMessageAr, onValueChange = { maintenanceMessageAr = it }, label = { Text("AR Maintenance") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = maintenanceMessageEn, onValueChange = { maintenanceMessageEn = it }, label = { Text("EN Maintenance") }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        Button(
            onClick = {
                onSave(
                    AppGlobalConfig(
                        appNameAr = appNameAr.trim().ifBlank { "RCZ" },
                        appNameEn = appNameEn.trim().ifBlank { "RCZ" },
                        taglineAr = taglineAr.trim(),
                        taglineEn = taglineEn.trim(),
                        appLogoUrl = appLogoUrl.trim(),
                        splashBannerUrl = splashBannerUrl.trim(),
                        monthlyPriceEgp = (monthlyPrice.toIntOrNull() ?: config.monthlyPriceEgp).coerceIn(0, 100000),
                        annualPriceEgp = (annualPrice.toIntOrNull() ?: config.annualPriceEgp).coerceIn(0, 100000),
                        commissionPercent = (commissionPct.toIntOrNull() ?: config.commissionPercent).coerceIn(0, 50),
                        minWithdrawalEgp = (minWithdraw.toIntOrNull() ?: config.minWithdrawalEgp).coerceIn(1, 100000),
                        freeMaxDecks = (freeDecks.toIntOrNull() ?: config.freeMaxDecks).coerceIn(1, 1000),
                        freeMaxCards = (freeCards.toIntOrNull() ?: config.freeMaxCards).coerceIn(1, 100000),
                        welcomeCoins = (welcomeCoins.toIntOrNull() ?: config.welcomeCoins).coerceIn(0, 100000),
                        defaultDailyGoal = (dailyGoal.toIntOrNull() ?: config.defaultDailyGoal).coerceIn(1, 1000),
                        marketplaceEnabled = marketplaceEnabled,
                        aiGeneratorEnabled = aiEnabled,
                        competitionsEnabled = competitionsEnabled,
                        withdrawalsEnabled = withdrawalsEnabled,
                        registrationEnabled = registrationEnabled,
                        maintenanceMode = maintenanceMode,
                        maintenanceMessageAr = maintenanceMessageAr.trim(),
                        maintenanceMessageEn = maintenanceMessageEn.trim(),
                        announcementAr = announcementAr.trim(),
                        announcementEn = announcementEn.trim(),
                    ),
                )
            },
            enabled = !isSaving,
            colors = ButtonDefaults.buttonColors(containerColor = colors.brandBlue, contentColor = colors.onBrandBlue),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("admin_save_config_button"),
        ) {
            if (isSaving) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = colors.onBrandBlue, strokeWidth = 2.dp)
            } else {
                Text(strings.adminSaveConfigButton, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun AdminNumField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.filter(Char::isDigit)) },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier,
    )
}

@Composable
private fun AdminSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AdminUserCard(
    user: AdminUserSummary,
    strings: RczStrings,
    onToggleRole: () -> Unit,
    onTogglePlan: () -> Unit,
    onToggleSuspend: () -> Unit,
    onEditBalance: () -> Unit,
) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (user.suspended) colors.dangerRed.copy(alpha = 0.6f) else colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_${user.uid}"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                RczUserAvatar(
                    name = user.name.ifBlank { user.email },
                    avatarUrl = user.avatarUrl,
                    modifier = Modifier.size(42.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name.ifBlank { user.email },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Text(user.email.ifBlank { user.uid }, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = user.plan.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (user.plan == "premium") colors.premiumViolet else colors.onSurfaceMuted,
                    )
                    Text(
                        text = user.role.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (user.role == "admin") colors.brandBlue else colors.onSurfaceMuted,
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${strings.coinsTitle}: ${user.coins}", style = MaterialTheme.typography.labelMedium, color = colors.coinGold)
                Text("${strings.availableBalanceStat}: ${user.withdrawableEgp} ${strings.currencyEgp}", style = MaterialTheme.typography.labelMedium, color = colors.successGreen)
                Text("${strings.totalSalesStat}: ${user.sellerSalesCount}", style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceMuted)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = onToggleRole, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text(if (user.role == "admin") strings.adminMakeUser else strings.adminMakeAdmin, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(onClick = onTogglePlan, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text(if (user.plan == "premium") strings.adminRevokePremium else strings.adminGrantPremium, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(onClick = onEditBalance, modifier = Modifier.weight(1f), contentPadding = PaddingValues(horizontal = 6.dp)) {
                    Text("Coins / ${strings.currencyEgp}", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onToggleSuspend,
                    border = BorderStroke(1.dp, if (user.suspended) colors.successGreen else colors.dangerRed),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (user.suspended) colors.successGreen else colors.dangerRed)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (user.suspended) strings.adminUnsuspendUser else strings.adminSuspendUser,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (user.suspended) colors.successGreen else colors.dangerRed,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: String, isArabic: Boolean) {
    val colors = LocalRczColors.current
    val (label, color) = when (status) {
        "completed", "resolved" -> (if (isArabic) "مكتمل" else "Completed") to colors.successGreen
        "rejected", "dismissed" -> (if (isArabic) "مرفوض" else "Rejected") to colors.dangerRed
        else -> (if (isArabic) "قيد المراجعة" else "Pending") to colors.streakOrange
    }
    Surface(color = color.copy(alpha = 0.14f), shape = CircleShape) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = color, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
    }
}

@Composable
private fun EmptyAdminCard(message: String) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceMuted,
            modifier = Modifier.padding(24.dp),
        )
    }
}

@Composable
private fun AdminStatCard(
    title: String,
    value: String,
    delta: String,
    deltaColor: Color,
    icon: ImageVector,
    iconTint: Color,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted, modifier = Modifier.weight(1f))
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                Text(delta, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = deltaColor)
            }
        }
    }
}

@Composable
private fun SubmissionReviewCard(
    submission: AdminSubmission,
    strings: RczStrings,
    onPreview: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_submission_${submission.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RczNetworkImage(
                    url = submission.coverUrl,
                    contentDescription = submission.title,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = submission.title,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = submission.meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                    )
                }
                Text(
                    text = "${submission.priceEgp} ${strings.currencyEgp}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.successGreen,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RczUserAvatar(
                        name = submission.sellerName,
                        avatarUrl = submission.sellerAvatar,
                        modifier = Modifier.size(28.dp),
                    )
                    Text(submission.sellerName, style = MaterialTheme.typography.labelMedium, color = colors.onSurface)
                    when (submission.sellerBadge) {
                        SellerBadge.ELITE -> Icon(Icons.Filled.WorkspacePremium, contentDescription = "Elite", tint = colors.coinGold, modifier = Modifier.size(15.dp))
                        SellerBadge.TOP -> Icon(Icons.Filled.WorkspacePremium, contentDescription = "Top", tint = colors.streakOrange, modifier = Modifier.size(15.dp))
                        SellerBadge.VERIFIED -> Icon(Icons.Filled.Verified, contentDescription = "Verified", tint = colors.brandBlue, modifier = Modifier.size(15.dp))
                        SellerBadge.NEW -> Icon(Icons.Filled.NewReleases, contentDescription = "New", tint = colors.onSurfaceMuted, modifier = Modifier.size(15.dp))
                    }
                    Surface(color = colors.brandBlue.copy(alpha = 0.14f), shape = CircleShape) {
                        Text(
                            text = localizeSubject(submission.subject, strings.isArabic),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.brandBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onPreview,
                    border = BorderStroke(1.dp, colors.border),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_preview_${submission.id}"),
                ) {
                    Icon(Icons.Filled.Visibility, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (strings.isArabic) "معاينة" else "Preview", color = colors.onSurface, style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.successGreen, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_approve_${submission.id}"),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (strings.isArabic) "قبول" else "Approve", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }

                Button(
                    onClick = onReject,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.dangerRed, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_reject_${submission.id}"),
                ) {
                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (strings.isArabic) "رفض" else "Reject", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
