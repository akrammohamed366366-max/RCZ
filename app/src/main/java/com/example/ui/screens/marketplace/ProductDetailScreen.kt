package com.example.ui.screens.marketplace

import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.RczImages
import com.example.model.MarketplaceProduct
import com.example.model.ProductReview
import com.example.model.SellerBadge
import com.example.model.SellerPublicProfile
import com.example.ui.components.RczNetworkImage
import com.example.ui.components.RczToastBanner
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.LocalRczColors
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun ProductDetailScreen(
    productId: String,
    product: MarketplaceProduct?,
    seller: SellerPublicProfile?,
    isLoading: Boolean,
    purchaseInProgress: Boolean,
    isDarkTheme: Boolean,
    onLoadProduct: (String) -> Unit,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBookmark: (String) -> Unit,
    onPurchase: (String) -> Unit,
    onOpenDecks: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val context = LocalContext.current
    var showAllReviews by remember { mutableStateOf(false) }
    var showSellerDialog by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(productId) {
        onLoadProduct(productId)
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2500)
            toastMessage = null
        }
    }

    if (product == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(colors.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(color = colors.brandBlue)
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp),
                ) {
                    Text(
                        text = "المنتج غير متوفر",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.onSurface,
                    )
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brandBlue,
                            contentColor = colors.onBrandBlue,
                        ),
                    ) {
                        Text("الرجوع للمتجر")
                    }
                }
            }
        }
        return
    }

    val sellerName = seller?.name?.ifBlank { null } ?: product.sellerName
    val sellerAvatar = seller?.avatarUrl?.ifBlank { null } ?: product.sellerAvatar
    val sellerBadge = seller?.badge ?: product.sellerBadge

    val previewImages = remember(product.id, product.coverUrl, product.previewUrls) {
        val base = product.previewUrls.filter { it.isNotBlank() }
        when {
            base.size >= 3 -> base.take(3)
            base.isNotEmpty() -> (base + listOf(product.coverUrl, RczImages.MARKET_ANATOMY, RczImages.MARKET_CALCULUS)).take(3)
            else -> listOf(
                product.coverUrl,
                RczImages.MARKET_ANATOMY,
                RczImages.MARKET_CALCULUS,
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("product_detail_screen"),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // TOP BAR
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("product_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "رجوع",
                                tint = colors.onSurface,
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            IconButton(
                                onClick = {
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${product.title} على منصة RCZ — ${product.priceEgp} جنيه",
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "مشاركة الملخص"))
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("product_share_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "مشاركة",
                                    tint = colors.onSurfaceMuted,
                                )
                            }

                            IconButton(
                                onClick = {
                                    onToggleBookmark(product.id)
                                    toastMessage = if (product.isBookmarked) "تمت الإزالة من المحفوظات" else "تم حفظ الملخص"
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("product_bookmark_button"),
                            ) {
                                Icon(
                                    imageVector = if (product.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                    contentDescription = "حفظ",
                                    tint = if (product.isBookmarked) colors.brandBlue else colors.onSurfaceMuted,
                                )
                            }

                            ThemeToggleButton(isDark = isDarkTheme, onToggle = onToggleTheme)
                        }
                    }
                }

                // HEADER
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RczNetworkImage(
                            url = product.coverUrl,
                            contentDescription = product.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(16.dp)),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val pillColor = subjectAccentColor(product.subject)
                            Surface(
                                color = pillColor.copy(alpha = 0.16f),
                                shape = CircleShape,
                            ) {
                                Text(
                                    text = product.subject,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = pillColor,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                )
                            }

                            Text(
                                text = "${product.priceEgp} جنيه",
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                ),
                                color = colors.successGreen,
                            )
                        }

                        Text(
                            text = product.title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                lineHeight = 30.sp,
                            ),
                            color = colors.onSurface,
                        )
                    }
                }

                // SELLER CARD
                item {
                    val (badgeIcon, badgeTint, badgeLabel) = when (sellerBadge) {
                        SellerBadge.ELITE -> Triple(Icons.Filled.WorkspacePremium, colors.coinGold, "Elite")
                        SellerBadge.TOP -> Triple(Icons.Filled.WorkspacePremium, colors.streakOrange, "Top")
                        SellerBadge.VERIFIED -> Triple(Icons.Filled.Verified, colors.successGreen, "Verified")
                        SellerBadge.NEW -> Triple(Icons.Filled.Verified, colors.onSurfaceMuted, "New")
                    }

                    OutlinedCard(
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, colors.border),
                        colors = CardDefaults.outlinedCardColors(containerColor = colors.surfaceSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .testTag("seller_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            RczNetworkImage(
                                url = sellerAvatar,
                                contentDescription = sellerName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape),
                            )

                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = sellerName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = badgeIcon,
                                        contentDescription = badgeLabel,
                                        tint = badgeTint,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = badgeTint,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            TextButton(
                                onClick = { showSellerDialog = true },
                                modifier = Modifier.testTag("view_seller_profile_button"),
                            ) {
                                Text(
                                    text = "عرض الملف",
                                    color = colors.brandBlue,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }

                // DESCRIPTION SECTION
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "عن هذا المحتوى",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )

                        ExpandableText(
                            text = buildString {
                                append(product.description.trim())
                                val extra = product.moreDescription.trim()
                                if (extra.isNotEmpty() && extra != product.description.trim()) {
                                    append("\n")
                                    append(extra)
                                }
                            },
                            collapsedMaxLines = 3,
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        ) {
                            MetaChip(text = product.pagesMeta)
                            MetaChip(text = product.formatMeta)
                            MetaChip(text = product.updatedMeta)
                        }
                    }
                }

                // PREVIEW SECTION
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "معاينة",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )

                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.testTag("preview_images_row"),
                        ) {
                            itemsIndexed(previewImages) { index, imgUrl ->
                                Box(
                                    modifier = Modifier
                                        .width(156.dp)
                                        .height(120.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.surfaceSubtle),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    RczNetworkImage(
                                        url = imgUrl,
                                        contentDescription = "معاينة ${index + 1}",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .then(if (!product.isPurchased) Modifier.blur(14.dp) else Modifier),
                                    )
                                    if (!product.isPurchased) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(colors.surface.copy(alpha = 0.48f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Surface(
                                                color = colors.surfaceSubtle.copy(alpha = 0.9f),
                                                shape = CircleShape,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = null,
                                                    tint = colors.brandBlue,
                                                    modifier = Modifier
                                                        .padding(8.dp)
                                                        .size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!product.isPurchased) {
                            Text(
                                text = "اشتري لترى النسخة الكاملة",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceMuted,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                            )
                        }
                    }
                }

                // REVIEWS SECTION
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "التقييمات",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                                Surface(
                                    color = colors.coinGold.copy(alpha = 0.14f),
                                    shape = CircleShape,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = null,
                                            tint = colors.coinGold,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.1f (%d)", product.rating, product.reviewCount),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = colors.coinGold,
                                        )
                                    }
                                }
                            }

                            TextButton(
                                onClick = { showAllReviews = !showAllReviews },
                                modifier = Modifier.testTag("all_reviews_button"),
                            ) {
                                Text(
                                    text = if (showAllReviews) "عرض أقل" else "كل التقييمات",
                                    color = colors.brandBlue,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }

                        val reviewsList = product.reviews.ifEmpty {
                            listOf(
                                ProductReview(
                                    id = "default-rev-1",
                                    reviewerName = "طالب RCZ",
                                    reviewerAvatar = RczImages.AVATAR_YOUSSEF,
                                    rating = String.format(Locale.US, "%.1f ★", product.rating),
                                    comment = "ملخص منظم ومفيد جداً للمراجعة السريعة قبل الامتحان.",
                                ),
                            )
                        }
                        val displayedReviews = if (showAllReviews) reviewsList else reviewsList.take(3)
                        displayedReviews.forEach { review ->
                            ReviewCard(review = review)
                        }
                    }
                }
            }

            // BOTTOM BAR (fixed bottom, not scrollable)
            Surface(
                color = colors.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("product_bottom_bar"),
            ) {
                Column {
                    HorizontalDivider(thickness = 1.dp, color = colors.border)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (product.isPurchased) "مملوك" else "${product.priceEgp} جنيه",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.successGreen,
                            )

                            if (product.isPurchased) {
                                Button(
                                    onClick = onOpenDecks,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.successGreen,
                                        contentColor = colors.onBrandBlue,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("open_purchased_deck_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "فتح في Decks",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            } else {
                                Button(
                                    onClick = { onPurchase(product.id) },
                                    enabled = !purchaseInProgress,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.brandBlue,
                                        contentColor = colors.onBrandBlue,
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("buy_product_button"),
                                ) {
                                    if (purchaseInProgress) {
                                        CircularProgressIndicator(
                                            color = colors.onBrandBlue,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        Text(
                                            text = "اشتري دلوقتي",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                            }
                        }

                        Text(
                            text = "محمي بضمان RCZ — استرداد خلال 48 ساعة",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.onSurfaceMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        RczToastBanner(
            message = toastMessage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 112.dp),
        )
    }

    if (showSellerDialog) {
        AlertDialog(
            onDismissRequest = { showSellerDialog = false },
            containerColor = colors.surfaceSubtle,
            title = {
                Text(
                    text = sellerName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "بائع موثق على منصة RCZ متخصص في مادة ${product.subject}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceMuted,
                    )
                    Text(
                        text = "المبيعات: ${seller?.salesCount ?: product.salesCount} • التقييم: ${String.format(Locale.US, "%.1f", product.rating)} ★ (${product.reviewCount} مراجعة)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.coinGold,
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showSellerDialog = false }) {
                    Text("إغلاق", color = colors.brandBlue)
                }
            },
        )
    }
}

@Composable
private fun ExpandableText(
    text: String,
    collapsedMaxLines: Int = 3,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceMuted,
            maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = if (expanded) "عرض أقل" else "عرض أكثر",
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = colors.brandBlue,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { expanded = !expanded }
                .padding(vertical = 4.dp)
                .testTag("toggle_desc_button"),
        )
    }
}

@Composable
private fun ReviewCard(review: ProductReview) {
    val colors = LocalRczColors.current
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RczNetworkImage(
                        url = review.reviewerAvatar,
                        contentDescription = review.reviewerName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape),
                    )
                    Text(
                        text = review.reviewerName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = colors.coinGold,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = review.rating,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.coinGold,
                    )
                }
            }
            Text(
                text = review.comment,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun MetaChip(text: String) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = CircleShape,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun subjectAccentColor(subject: String) = LocalRczColors.current.let { colors ->
    when (subject) {
        "رياضيات", "فيزياء" -> colors.brandBlue
        "أحياء", "علوم" -> colors.successGreen
        "تاريخ", "لغة عربية" -> colors.streakOrange
        "لغة إنجليزية" -> colors.premiumViolet
        else -> colors.brandBlue
    }
}
