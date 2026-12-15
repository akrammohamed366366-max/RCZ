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
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeSubject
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
    val strings = LocalAppStrings.current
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
                        text = strings.myListingsTitle,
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
                            contentDescription = strings.back,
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
                text = { Text(strings.sellNewContent, fontWeight = FontWeight.Bold) },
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
                    null to "${strings.filterAll} (${listings.size})",
                    SubmissionStatus.APPROVED to "${strings.filterApproved} (${listings.count { it.status == SubmissionStatus.APPROVED }})",
                    SubmissionStatus.PENDING to "${strings.filterPending} (${listings.count { it.status == SubmissionStatus.PENDING }})",
                    SubmissionStatus.REJECTED to "${strings.filterRejected} (${listings.count { it.status == SubmissionStatus.REJECTED }})",
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filterOptions, key = { it.first?.name ?: "ALL" }) { (status, label) ->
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
                                text = strings.noListingsInFilter,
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
                                Text(strings.uploadFirstListing, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(filteredListings, key = { it.id }) { item ->
                    val statusMeta = when (item.status) {
                        SubmissionStatus.APPROVED -> Triple(strings.filterApproved, colors.successGreen, true)
                        SubmissionStatus.PENDING -> Triple(strings.filterPending, colors.streakOrange, false)
                        SubmissionStatus.REJECTED -> Triple(strings.filterRejected, colors.dangerRed, false)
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
                                            text = localizeSubject(item.subject, strings.isArabic),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.onSurfaceMuted,
                                        )
                                    }
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${item.priceEgp} ${strings.currencyEgp}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = colors.successGreen,
                                        )
                                        if (item.status == SubmissionStatus.APPROVED) {
                                            Text(
                                                text = "${item.salesCount} ${strings.salesSuffix}",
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
                                            contentDescription = strings.delete,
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
                                        text = "${strings.rejectionReasonPrefix} ${item.rejectReason}",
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
                                        text = strings.viewInMarketplace,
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
                    text = strings.deleteListingTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = "${strings.deleteListingConfirm} (${target.title})",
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
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { listingToDelete = null }) {
                    Text(strings.cancel, color = colors.onSurfaceMuted)
                }
            },
        )
    }
}
