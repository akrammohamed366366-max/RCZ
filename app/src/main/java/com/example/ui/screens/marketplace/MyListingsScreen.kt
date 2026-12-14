package com.example.ui.screens.marketplace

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdminSubmission
import com.example.model.SubmissionStatus
import com.example.ui.components.RczNetworkImage
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.LocalRczColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyListingsScreen(
    isDarkTheme: Boolean,
    listings: List<AdminSubmission>,
    deletingListingId: String?,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenUploadSell: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onDeleteListing: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    var selectedFilter by remember { mutableStateOf<SubmissionStatus?>(null) }
    var listingToDelete by remember { mutableStateOf<AdminSubmission?>(null) }

    val filteredListings = remember(listings, selectedFilter) {
        if (selectedFilter == null) listings else listings.filter { it.status == selectedFilter }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("my_listings_screen"),
        containerColor = colors.surface,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "إدارة منتجاتي",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("my_listings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = colors.onSurface,
                        )
                    }
                },
                actions = {
                    ThemeToggleButton(isDark = isDarkTheme, onToggle = onToggleTheme)
                    Spacer(modifier = Modifier.width(8.dp))
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenUploadSell,
                containerColor = colors.brandBlue,
                contentColor = colors.onBrandBlue,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("بيع محتوى جديد", fontWeight = FontWeight.Bold) },
                modifier = Modifier.testTag("my_listings_add_button"),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(colors.surface),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                val filterOptions = listOf<Pair<SubmissionStatus?, String>>(
                    null to "الكل (${listings.size})",
                    SubmissionStatus.APPROVED to "منشور (${listings.count { it.status == SubmissionStatus.APPROVED }})",
                    SubmissionStatus.PENDING to "قيد المراجعة (${listings.count { it.status == SubmissionStatus.PENDING }})",
                    SubmissionStatus.REJECTED to "مرفوض (${listings.count { it.status == SubmissionStatus.REJECTED }})",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filterOptions) { (status, label) ->
                        val selected = selectedFilter == status
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFilter = status },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.brandBlue,
                                selectedLabelColor = colors.onBrandBlue,
                                containerColor = colors.surfaceSubtle,
                                labelColor = colors.onSurfaceMuted,
                            ),
                        )
                    }
                }
            }

            if (filteredListings.isEmpty()) {
                item {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Storefront,
                                contentDescription = null,
                                tint = colors.brandBlue,
                                modifier = Modifier.size(40.dp),
                            )
                            Text(
                                text = "لا توجد منتجات في هذا التصنيف",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            Button(
                                onClick = onOpenUploadSell,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.brandBlue,
                                    contentColor = colors.onBrandBlue,
                                ),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Text("ارفع أول محتوى للبيع", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(filteredListings, key = { it.id }) { item ->
                    val statusMeta = when (item.status) {
                        SubmissionStatus.APPROVED -> Triple("منشور", colors.successGreen, true)
                        SubmissionStatus.PENDING -> Triple("قيد المراجعة", colors.streakOrange, false)
                        SubmissionStatus.REJECTED -> Triple("مرفوض", colors.dangerRed, false)
                    }
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = statusMeta.third) { onOpenProduct(item.id) }
                            .testTag("my_listing_${item.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RczNetworkImage(
                                    url = item.coverUrl,
                                    contentDescription = item.title,
                                    modifier = Modifier
                                        .size(68.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Surface(
                                            color = statusMeta.second.copy(alpha = 0.14f),
                                            shape = CircleShape,
                                        ) {
                                            Text(
                                                text = statusMeta.first,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = statusMeta.second,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            )
                                        }
                                        Text(
                                            text = item.subject,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceMuted,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${item.priceEgp} جنيه",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.successGreen,
                                        )
                                        if (item.status == SubmissionStatus.APPROVED) {
                                            Text(
                                                text = "${item.salesCount} مبيعة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.onSurfaceMuted,
                                            )
                                        }
                                    }
                                }

                                if (deletingListingId == item.id) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(22.dp),
                                        strokeWidth = 2.dp,
                                        color = colors.dangerRed,
                                    )
                                } else {
                                    IconButton(
                                        onClick = { listingToDelete = item },
                                        modifier = Modifier.testTag("delete_listing_${item.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "حذف المنتج",
                                            tint = colors.dangerRed,
                                        )
                                    }
                                }
                            }

                            if (item.status == SubmissionStatus.REJECTED && !item.rejectReason.isNullOrBlank()) {
                                Surface(
                                    color = colors.dangerRed.copy(alpha = 0.10f),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "سبب الرفض: ${item.rejectReason}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.dangerRed,
                                        modifier = Modifier.padding(10.dp),
                                    )
                                }
                            }

                            if (statusMeta.third) {
                                OutlinedButton(
                                    onClick = { onOpenProduct(item.id) },
                                    border = BorderStroke(1.dp, colors.brandBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp),
                                ) {
                                    Text(
                                        text = "عرض في المتجر",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.brandBlue,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    listingToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { listingToDelete = null },
            containerColor = colors.surfaceSubtle,
            title = {
                Text(
                    text = "حذف المنتج",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = "هل تريد حذف «${target.title}» من المتجر نهائياً؟",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteListing(target.id)
                        listingToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.dangerRed,
                        contentColor = colors.onBrandBlue,
                    ),
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToDelete = null }) {
                    Text("إلغاء", color = colors.onSurfaceMuted)
                }
            },
        )
    }
}
