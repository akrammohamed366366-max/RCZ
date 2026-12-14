package com.example.ui.screens.admin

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.RczImages
import com.example.model.AdminSubmission
import com.example.model.SellerBadge
import com.example.model.SubmissionStatus
import com.example.ui.components.RczBackButton
import com.example.ui.components.RczNetworkImage
import com.example.ui.components.RczToastBanner
import com.example.ui.components.ThemeToggleButton
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import kotlinx.coroutines.delay

private enum class AdminNavSection(val label: String, val icon: ImageVector) {
    REVIEW("طلبات المراجعة", Icons.Filled.FactCheck),
    DASHBOARD("Dashboard", Icons.Filled.Dashboard),
    PUBLISHED("المحتوى المنشور", Icons.Filled.Inventory2),
    REPORTS("البلاغات", Icons.Filled.Flag),
    USERS("المستخدمون", Icons.Filled.Group),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReviewPanelScreen(
    state: RczUiState,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onApproveSubmission: (String) -> Unit,
    onRejectSubmission: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    var activeSection by remember { mutableStateOf(AdminNavSection.REVIEW) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("كل المواد") }
    var subjectExpanded by remember { mutableStateOf(false) }

    var activeModalSubmission by remember { mutableStateOf<AdminSubmission?>(null) }
    var rejectReason by remember { mutableStateOf("") }
    var rejectError by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2600)
            toastMessage = null
        }
    }

    val subjects = remember { listOf("كل المواد", "رياضيات", "أحياء", "فيزياء", "تشريح") }

    val pendingSubmissions = remember(state.adminSubmissions, searchQuery, selectedSubject) {
        state.adminSubmissions.filter { sub ->
            sub.status == SubmissionStatus.PENDING &&
                (selectedSubject == "كل المواد" || sub.subject == selectedSubject) &&
                (searchQuery.isBlank() ||
                    sub.title.contains(searchQuery, ignoreCase = true) ||
                    sub.sellerName.contains(searchQuery, ignoreCase = true))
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
            // Wide Sidebar
            if (isWide) {
                Surface(
                    color = colors.surfaceSubtle,
                    modifier = Modifier
                        .width(230.dp)
                        .fillMaxHeight(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            // Brand mark
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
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
                                Column {
                                    Text(
                                        text = "RCZ Admin",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = "لوحة الإدارة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                AdminNavSection.entries.forEach { sec ->
                                    val selected = sec == activeSection
                                    Surface(
                                        color = if (selected) colors.brandBlue else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { activeSection = sec },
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
                                                    text = sec.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = if (selected) colors.onBrandBlue else colors.onSurfaceMuted,
                                                )
                                            }
                                            if (sec == AdminNavSection.REVIEW) {
                                                Surface(color = colors.surface, shape = CircleShape) {
                                                    Text(
                                                        text = state.pendingQueueCount.toString(),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = colors.onSurface,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            } else if (sec == AdminNavSection.REPORTS) {
                                                Surface(color = colors.dangerRed, shape = CircleShape) {
                                                    Text(
                                                        text = "4",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White,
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
                                        Text("الإعدادات", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceMuted)
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RczNetworkImage(
                                url = RczImages.AVATAR_YOUSSEF,
                                contentDescription = "م. طارق المنصور",
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape),
                            )
                            Column {
                                Text("م. طارق المنصور", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                Text("مشرف محتوى أول", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
                            }
                        }
                    }
                }
            }

            // Main Workspace
            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Header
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
                                RczBackButton(onClick = onBack, contentDescription = "رجوع")
                                Column {
                                    Text(
                                        text = activeSection.label,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = "فحص المحتوى قبل النشر",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.onSurfaceMuted,
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    color = colors.surfaceSubtle,
                                    shape = CircleShape,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.VerifiedUser,
                                            contentDescription = null,
                                            tint = colors.brandBlue,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "RCZ Admin",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.onSurface,
                                        )
                                    }
                                }
                                ThemeToggleButton(isDark = state.settings.isDarkTheme, onToggle = onToggleTheme)
                                if (isWide) {
                                    OutlinedButton(
                                        onClick = onBack,
                                        border = BorderStroke(1.dp, colors.dangerRed.copy(alpha = 0.45f)),
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = colors.dangerRed, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("خروج", color = colors.dangerRed)
                                    }
                                }
                            }
                        }

                        if (!isWide) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(AdminNavSection.entries) { sec ->
                                    val selected = sec == activeSection
                                    Surface(
                                        color = if (selected) colors.brandBlue else colors.surfaceSubtle,
                                        shape = CircleShape,
                                        border = if (selected) null else BorderStroke(1.dp, colors.border),
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { activeSection = sec },
                                    ) {
                                        Text(
                                            text = sec.label,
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
                    // 4 Stats Cards
                    item {
                        if (isWide) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AdminStatCard("إجمالي المبيعات اليوم", "18,450 جنيه", "+14.2%", colors.successGreen, Icons.Filled.Payments, colors.brandBlue, Modifier.weight(1f).fillMaxHeight())
                                AdminStatCard("عمولة RCZ اليوم", "2,398 جنيه", "13%", colors.onSurfaceMuted, Icons.Filled.AccountBalanceWallet, colors.successGreen, Modifier.weight(1f).fillMaxHeight())
                                AdminStatCard("طلبات معلقة", state.pendingQueueCount.toString(), "أولوية عالية", colors.streakOrange, Icons.Filled.PendingActions, colors.streakOrange, Modifier.weight(1f).fillMaxHeight())
                                AdminStatCard("مستخدمون جدد", "348", "+22%", colors.successGreen, Icons.Filled.PersonAdd, colors.premiumViolet, Modifier.weight(1f).fillMaxHeight())
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AdminStatCard("إجمالي المبيعات اليوم", "18,450 جنيه", "+14.2%", colors.successGreen, Icons.Filled.Payments, colors.brandBlue, Modifier.weight(1f).fillMaxHeight())
                                    AdminStatCard("عمولة RCZ اليوم", "2,398 جنيه", "13%", colors.onSurfaceMuted, Icons.Filled.AccountBalanceWallet, colors.successGreen, Modifier.weight(1f).fillMaxHeight())
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Max),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    AdminStatCard("طلبات معلقة", state.pendingQueueCount.toString(), "أولوية عالية", colors.streakOrange, Icons.Filled.PendingActions, colors.streakOrange, Modifier.weight(1f).fillMaxHeight())
                                    AdminStatCard("مستخدمون جدد", "348", "+22%", colors.successGreen, Icons.Filled.PersonAdd, colors.premiumViolet, Modifier.weight(1f).fillMaxHeight())
                                }
                            }
                        }
                    }

                    when (activeSection) {
                        AdminNavSection.REVIEW, AdminNavSection.DASHBOARD -> {
                            // Review Queue Toolbar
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
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "قائمة انتظار المراجعة",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = colors.onSurface,
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(color = colors.streakOrange, shape = CircleShape) {
                                                    Text(
                                                        text = "${state.pendingQueueCount} في الانتظار",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = colors.onPremiumViolet,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                                Surface(color = colors.dangerRed, shape = CircleShape) {
                                                    Text(
                                                        text = "${state.rejectedQueueCount} مرفوض",
                                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }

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
                                                        text = "ابحث بعنوان المحتوى أو البائع...",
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
                                                modifier = Modifier.width(126.dp),
                                            ) {
                                                OutlinedTextField(
                                                    value = selectedSubject,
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
                                                            text = { Text(subj, color = colors.onSurface) },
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
                                    Surface(
                                        color = colors.surfaceSubtle,
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.dp, colors.border),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "لا توجد طلبات معلقة مطابقة حالياً.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.onSurfaceMuted,
                                            modifier = Modifier.padding(24.dp),
                                        )
                                    }
                                }
                            } else {
                                items(pendingSubmissions, key = { it.id }) { sub ->
                                    SubmissionReviewCard(
                                        submission = sub,
                                        onPreview = {
                                            rejectReason = ""
                                            rejectError = false
                                            activeModalSubmission = sub
                                        },
                                        onApprove = {
                                            onApproveSubmission(sub.id)
                                            toastMessage = "تم قبول المحتوى ونشره في المتجر"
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
                                            Text(prod.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                                            Text("${prod.sellerName} • ${prod.subject}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceMuted)
                                        }
                                        Text("${prod.priceEgp} جنيه", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.successGreen)
                                    }
                                }
                            }
                        }

                        AdminNavSection.REPORTS -> {
                            item {
                                Surface(
                                    color = colors.surfaceSubtle,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text("البلاغات المفتوحة (4)", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                        Text("• فحص تشابه جزئي في «بطاقات الوراثة الجزيئية والخلايا» (28%)", style = MaterialTheme.typography.bodyMedium, color = colors.coinGold)
                                        Text("• طلب مراجعة جودة صور في ملخص الكهرومغناطيسية", style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceMuted)
                                    }
                                }
                            }
                        }

                        AdminNavSection.USERS -> {
                            item {
                                Surface(
                                    color = colors.surfaceSubtle,
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, colors.border),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text("أبرز صناع المحتوى", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                                        Text("• د. سارة أحمد — Elite (340 مراجعة)", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                        Text("• م. كريم طارق — Verified (215 مراجعة)", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
                                        Text("• يوسف محمود — Verified (38 مبيعة)", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)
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

    // Review Modal Dialog
    activeModalSubmission?.let { sub ->
        var reasonDropdownExpanded by remember { mutableStateOf(false) }
        val rejectReasons = remember {
            listOf("محتوى مكرر", "بيانات تواصل موجودة", "جودة منخفضة", "محتوى مخالف", "أخرى")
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
                    // Header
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
                            Icon(Icons.Filled.Close, contentDescription = "إغلاق المعاينة", tint = colors.onSurfaceMuted)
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
                        // Preview box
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
                                    Text(sub.meta, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceMuted)
                                    Surface(color = colors.brandBlue.copy(alpha = 0.14f), shape = CircleShape) {
                                        Text(
                                            text = "معاينة كاملة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.brandBlue,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                RczNetworkImage(
                                    url = sub.coverUrl,
                                    contentDescription = sub.title,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(160.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Text(sub.previewHeading, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                                Text(sub.previewBody, style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceMuted)
                            }
                        }

                        // AI Check Results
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
                                Text("نتائج الفحص التلقائي (AI)", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)

                                Surface(color = colors.surface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = colors.successGreen, modifier = Modifier.size(18.dp))
                                            Text("لا توجد بيانات تواصل", style = MaterialTheme.typography.bodyMedium, color = colors.successGreen)
                                        }
                                        Text("اجتاز", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.successGreen)
                                    }
                                }

                                Surface(color = colors.surface, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    val simColor = if (sub.similarDetected) colors.coinGold else colors.successGreen
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(
                                                imageVector = if (sub.similarDetected) Icons.Filled.Warning else Icons.Filled.Verified,
                                                contentDescription = null,
                                                tint = simColor,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Text(
                                                text = if (sub.similarDetected) "محتوى مشابه اكتُشف" else "أصالة المحتوى عالية",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = simColor,
                                            )
                                        }
                                        Text("${sub.plagiarismPercent}% تشابه", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold), color = colors.onSurface)
                                    }
                                }
                            }
                        }

                        // Reject Reason Field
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
                                Text("سبب الرفض (مطلوب عند الرفض فقط)", style = MaterialTheme.typography.bodyMedium, color = colors.onSurface)

                                ExposedDropdownMenuBox(
                                    expanded = reasonDropdownExpanded,
                                    onExpandedChange = { reasonDropdownExpanded = !reasonDropdownExpanded },
                                ) {
                                    OutlinedTextField(
                                        value = rejectReason.ifEmpty { "اختر سبب الرفض..." },
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = reasonDropdownExpanded) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = colors.surface,
                                            unfocusedContainerColor = colors.surface,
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
                                        text = "يرجى اختيار سبب الرفض قبل تأكيد رفض المحتوى.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.dangerRed,
                                    )
                                }
                            }
                        }

                        // Modal Action Buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    onApproveSubmission(sub.id)
                                    activeModalSubmission = null
                                    toastMessage = "تم قبول المحتوى ونشره في المتجر"
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.successGreen,
                                    contentColor = colors.onPremiumViolet,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("modal_confirm_approve_button"),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تأكيد القبول", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            }

                            Button(
                                onClick = {
                                    if (rejectReason.isBlank()) {
                                        rejectError = true
                                    } else {
                                        onRejectSubmission(sub.id, rejectReason)
                                        activeModalSubmission = null
                                        toastMessage = "تم رفض المحتوى وإشعار البائع"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.dangerRed,
                                    contentColor = Color.White,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("modal_confirm_reject_button"),
                            ) {
                                Icon(Icons.Filled.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تأكيد الرفض", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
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
                    text = "${submission.priceEgp} جنيه",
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
                    RczNetworkImage(
                        url = submission.sellerAvatar,
                        contentDescription = submission.sellerName,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape),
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
                            text = submission.subject,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.brandBlue,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                val aiColor = if (submission.similarDetected) colors.coinGold else colors.successGreen
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = if (submission.similarDetected) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = aiColor,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (submission.similarDetected) "تشابه ${submission.plagiarismPercent}%" else "سليم (${submission.plagiarismPercent}%)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = aiColor,
                    )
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
                    Text("معاينة", color = colors.onSurface, style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onApprove,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.successGreen, contentColor = colors.onPremiumViolet),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("admin_approve_${submission.id}"),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("قبول", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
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
                    Text("رفض", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
