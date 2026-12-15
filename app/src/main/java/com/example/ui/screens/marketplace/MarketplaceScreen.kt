package com.example.ui.screens.marketplace

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.MarketplaceProduct
import com.example.model.MarketplaceSortOption
import com.example.model.SellerBadge
import com.example.ui.components.RczNetworkImage
import com.example.ui.components.RczUserAvatar
import com.example.ui.components.ThemeToggleButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeSubject
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private const val PAGE_SIZE = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceScreen(
    state: RczUiState,
    onToggleTheme: () -> Unit,
    onSelectCategory: (String) -> Unit,
    onLoadMoreProducts: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenUploadSell: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()

    val categories = remember {
        listOf("الكل", "رياضيات", "علوم", "تاريخ", "لغة عربية", "لغة إنجليزية", "أحياء", "فيزياء")
    }
    val filterSubjects = remember {
        listOf("رياضيات", "علوم", "تاريخ", "لغة عربية", "لغة إنجليزية", "أحياء", "فيزياء")
    }

    var searchQuery by remember { mutableStateOf("") }
    val selectedCategory = state.selectedMarketplaceCategory
    var showFilterSheet by remember { mutableStateOf(false) }

    // Applied filter state
    var appliedPriceRange by remember { mutableStateOf(0f..250f) }
    var appliedSubjects by remember { mutableStateOf(emptySet<String>()) }
    var appliedSort by remember { mutableStateOf(MarketplaceSortOption.BEST_SELLING) }
    var appliedVerifiedOnly by remember { mutableStateOf(false) }

    // Draft filter state inside bottom sheet
    var draftPriceRange by remember { mutableStateOf(appliedPriceRange) }
    var draftSubjects by remember { mutableStateOf(appliedSubjects) }
    var draftSort by remember { mutableStateOf(appliedSort) }
    var draftVerifiedOnly by remember { mutableStateOf(appliedVerifiedOnly) }

    var visibleLimit by remember(selectedCategory, searchQuery, appliedPriceRange, appliedSubjects, appliedSort, appliedVerifiedOnly) {
        mutableIntStateOf(PAGE_SIZE)
    }

    val filteredProducts = remember(
        state.products,
        searchQuery,
        selectedCategory,
        appliedPriceRange,
        appliedSubjects,
        appliedSort,
        appliedVerifiedOnly,
    ) {
        val minP = appliedPriceRange.start.roundToInt()
        val maxP = appliedPriceRange.endInclusive.roundToInt()
        state.products
            .filter { product ->
                val matchesCat = selectedCategory == "الكل" || product.subject == selectedCategory
                val matchesSearch = searchQuery.isBlank() ||
                    product.title.contains(searchQuery, ignoreCase = true) ||
                    product.shortSubtitle.contains(searchQuery, ignoreCase = true) ||
                    product.sellerName.contains(searchQuery, ignoreCase = true)
                val matchesPrice = product.priceEgp in minP..maxP
                val matchesSubject = appliedSubjects.isEmpty() || product.subject in appliedSubjects
                val matchesVerified = !appliedVerifiedOnly ||
                    product.sellerBadge == SellerBadge.VERIFIED ||
                    product.sellerBadge == SellerBadge.TOP ||
                    product.sellerBadge == SellerBadge.ELITE
                matchesCat && matchesSearch && matchesPrice && matchesSubject && matchesVerified
            }
            .let { list ->
                when (appliedSort) {
                    MarketplaceSortOption.BEST_SELLING -> list.sortedByDescending { it.salesCount }
                    MarketplaceSortOption.NEWEST -> list.sortedByDescending { it.createdAtMillis }
                    MarketplaceSortOption.TOP_RATED -> list.sortedByDescending { it.rating }
                    MarketplaceSortOption.PRICE -> list.sortedBy { it.priceEgp }
                }
            }
    }

    val visibleProducts = remember(filteredProducts, visibleLimit) {
        filteredProducts.take(visibleLimit)
    }

    val featuredProducts = remember(state.featuredProducts, selectedCategory, searchQuery) {
        val base = state.featuredProducts
        val filtered = base.filter {
            (selectedCategory == "الكل" || it.subject == selectedCategory) &&
                (searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true))
        }
        filtered.ifEmpty { base }.take(10)
    }

    val reachedBottom by remember {
        derivedStateOf {
            val lastVisible = gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val totalItems = gridState.layoutInfo.totalItemsCount
            totalItems > 0 && lastVisible >= totalItems - 2
        }
    }

    LaunchedEffect(reachedBottom, filteredProducts.size, state.hasMoreMarketplaceProducts) {
        if (reachedBottom) {
            if (visibleLimit < filteredProducts.size) {
                visibleLimit += PAGE_SIZE
            }
            if (state.hasMoreMarketplaceProducts && !state.isLoadingMoreProducts) {
                onLoadMoreProducts()
            }
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("marketplace_screen"),
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets(0.dp),
        floatingActionButton = {
            if (state.appConfig.marketplaceEnabled) {
                ExtendedFloatingActionButton(
                    onClick = onOpenUploadSell,
                    containerColor = colors.streakOrange,
                    contentColor = colors.onBrandBlue,
                    shape = RoundedCornerShape(16.dp),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Sell,
                            contentDescription = strings.sellYourContent,
                        )
                    },
                    text = {
                        Text(
                            text = strings.sellYourContent,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("sell_content_fab"),
                )
            }
        },
    ) { innerPadding ->
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .background(colors.surface)
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // TopAppBar + SearchBar + Filter IconButton + Category Chips
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.marketplaceTitle,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )
                        ThemeToggleButton(
                            isDark = state.settings.isDarkTheme,
                            onToggle = onToggleTheme,
                        )
                    }

                    if (!state.appConfig.marketplaceEnabled) {
                        Surface(
                            color = colors.dangerRed.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.dangerRed.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.marketplaceDisabledMsg,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.dangerRed,
                                modifier = Modifier.padding(14.dp),
                            )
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
                                    text = strings.searchNotesHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = strings.searchNotesHint,
                                    tint = colors.onSurfaceMuted,
                                )
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = strings.clear,
                                            tint = colors.onSurfaceMuted,
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = colors.surfaceSubtle,
                                unfocusedContainerColor = colors.surfaceSubtle,
                                focusedBorderColor = colors.brandBlue,
                                unfocusedBorderColor = colors.border,
                                focusedTextColor = colors.onSurface,
                                unfocusedTextColor = colors.onSurface,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("marketplace_search_input"),
                        )

                        Surface(
                            color = colors.surfaceSubtle,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, colors.border),
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    draftPriceRange = appliedPriceRange
                                    draftSubjects = appliedSubjects
                                    draftSort = appliedSort
                                    draftVerifiedOnly = appliedVerifiedOnly
                                    showFilterSheet = true
                                }
                                .testTag("open_filter_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Tune,
                                    contentDescription = strings.filterAndSort,
                                    tint = colors.onSurfaceMuted,
                                )
                            }
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("marketplace_category_chips"),
                    ) {
                        items(categories, key = { it }, contentType = { "cat" }) { category ->
                            val selected = category == selectedCategory
                            val displayCat = localizeSubject(category, strings.isArabic)
                            Surface(
                                color = if (selected) colors.brandBlue else colors.surfaceSubtle,
                                shape = CircleShape,
                                border = if (selected) null else BorderStroke(1.dp, colors.border),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { onSelectCategory(category) }
                                    .minimumInteractiveComponentSize()
                                    .testTag("category_chip_$category"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = displayCat,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (selected) colors.onBrandBlue else colors.onSurfaceMuted,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Featured Section (shown only when real featured products exist)
            if (featuredProducts.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.bestSelling,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            TextButton(
                                onClick = {
                                    onSelectCategory("الكل")
                                    appliedSort = MarketplaceSortOption.BEST_SELLING
                                    scope.launch { gridState.animateScrollToItem(2) }
                                },
                                modifier = Modifier.testTag("featured_view_all_button"),
                            ) {
                                Text(
                                    text = strings.viewAll,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.brandBlue,
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("featured_products_row"),
                        ) {
                            items(featuredProducts, key = { "feat_${it.id}" }, contentType = { "feat" }) { product ->
                                MarketplaceProductCard(
                                    product = product,
                                    compact = false,
                                    onClick = { onOpenProduct(product.id) },
                                    modifier = Modifier
                                        .width(240.dp)
                                        .testTag("featured_product_${product.id}"),
                                )
                            }
                        }
                    }
                }
            }

            // All Products Header
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.allNotes,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Text(
                        text = "${filteredProducts.size} ${strings.productsCountSuffix}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceMuted,
                    )
                }
            }

            if (filteredProducts.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        color = colors.surfaceSubtle,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, colors.border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = strings.noMatchingNotes,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.onSurface,
                            )
                            Text(
                                text = strings.adjustFiltersHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceMuted,
                            )
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    onSelectCategory("الكل")
                                    appliedPriceRange = 0f..250f
                                    appliedSubjects = emptySet()
                                    appliedSort = MarketplaceSortOption.BEST_SELLING
                                    appliedVerifiedOnly = false
                                },
                            ) {
                                Text(strings.resetFilters, color = colors.brandBlue)
                            }
                        }
                    }
                }
            } else {
                items(
                    items = visibleProducts,
                    key = { "grid_${it.id}" },
                    contentType = { "prod" },
                ) { product ->
                    MarketplaceProductCard(
                        product = product,
                        compact = true,
                        onClick = { onOpenProduct(product.id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("grid_product_${product.id}"),
                    )
                }

                if (state.isLoadingMoreProducts || visibleLimit < filteredProducts.size) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(
                                color = colors.brandBlue,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = colors.surfaceSubtle,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.filterAndSort,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    IconButton(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = strings.close,
                            tint = colors.onSurfaceMuted,
                        )
                    }
                }

                // Price RangeSlider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.priceRange,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface,
                        )
                        Text(
                            text = "${draftPriceRange.start.roundToInt()} - ${draftPriceRange.endInclusive.roundToInt()} ${strings.currencyEgp}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.successGreen,
                        )
                    }
                    RangeSlider(
                        value = draftPriceRange,
                        onValueChange = { draftPriceRange = it },
                        valueRange = 0f..250f,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.brandBlue,
                            activeTrackColor = colors.brandBlue,
                            inactiveTrackColor = colors.border,
                        ),
                        modifier = Modifier.testTag("filter_price_range_slider"),
                    )
                }

                // Subject CheckboxGroup
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.subjectsTitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface,
                    )
                    filterSubjects.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { subj ->
                                val isChecked = subj in draftSubjects
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable {
                                            draftSubjects = if (isChecked) {
                                                draftSubjects - subj
                                            } else {
                                                draftSubjects + subj
                                            }
                                        },
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            draftSubjects = if (checked) {
                                                draftSubjects + subj
                                            } else {
                                                draftSubjects - subj
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = colors.brandBlue),
                                    )
                                    Text(
                                        text = localizeSubject(subj, strings.isArabic),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Sort RadioGroup
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.sortByTitle,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.onSurface,
                    )
                    listOf(
                        MarketplaceSortOption.NEWEST,
                        MarketplaceSortOption.BEST_SELLING,
                        MarketplaceSortOption.TOP_RATED,
                        MarketplaceSortOption.PRICE,
                    ).chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            pair.forEach { option ->
                                val selected = option == draftSort
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { draftSort = option },
                                ) {
                                    RadioButton(
                                        selected = selected,
                                        onClick = { draftSort = option },
                                        colors = RadioButtonDefaults.colors(selectedColor = colors.brandBlue),
                                    )
                                    Text(
                                        text = option.label(strings.isArabic),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (selected) colors.onSurface else colors.onSurfaceMuted,
                                    )
                                }
                            }
                        }
                    }
                }

                // Seller badge filter: Verified+ toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { draftVerifiedOnly = !draftVerifiedOnly }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.verifiedOnly,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurface,
                    )
                    Switch(
                        checked = draftVerifiedOnly,
                        onCheckedChange = { draftVerifiedOnly = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onPrimary,
                            checkedTrackColor = colors.brandBlue,
                        ),
                    )
                }

                // Clear / Apply buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            draftPriceRange = 0f..250f
                            draftSubjects = emptySet()
                            draftSort = MarketplaceSortOption.BEST_SELLING
                            draftVerifiedOnly = false
                            appliedPriceRange = draftPriceRange
                            appliedSubjects = draftSubjects
                            appliedSort = draftSort
                            appliedVerifiedOnly = draftVerifiedOnly
                            showFilterSheet = false
                        },
                        border = BorderStroke(1.dp, colors.border),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("clear_filter_button"),
                    ) {
                        Text(
                            text = strings.clear,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )
                    }

                    Button(
                        onClick = {
                            appliedPriceRange = draftPriceRange
                            appliedSubjects = draftSubjects
                            appliedSort = draftSort
                            appliedVerifiedOnly = draftVerifiedOnly
                            showFilterSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.brandBlue,
                            contentColor = colors.onBrandBlue,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("apply_filter_button"),
                    ) {
                        Text(
                            text = strings.apply,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun MarketplaceProductCard(
    product: MarketplaceProduct,
    compact: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val subjectTint = subjectAccentColor(product.subject)
    val imageHeight = if (compact) 98.dp else 120.dp
    val contentPadding = if (compact) 10.dp else 12.dp

    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
    ) {
        Column {
            Box {
                RczNetworkImage(
                    url = product.coverUrl,
                    contentDescription = product.title,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(imageHeight),
                )
                if (product.isPurchased) {
                    Surface(
                        color = colors.successGreen,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        Text(
                            text = strings.purchasedBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(contentPadding),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = subjectTint.copy(alpha = 0.16f),
                        shape = CircleShape,
                    ) {
                        Text(
                            text = localizeSubject(product.subject, strings.isArabic),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = subjectTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }

                    Text(
                        text = "${product.priceEgp} ${strings.currencyEgp}",
                        style = (if (compact) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium)
                            .copy(fontWeight = FontWeight.Bold),
                        color = colors.successGreen,
                        maxLines = 1,
                    )
                }

                Text(
                    text = product.title,
                    style = (if (compact) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodyLarge)
                        .copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = if (compact) 13.sp else 15.sp,
                        ),
                    color = colors.onSurface,
                    maxLines = if (compact) 2 else 1,
                    minLines = if (compact) 2 else 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val displaySellerName = (if (compact) product.sellerShortName else product.sellerName)
                    .ifBlank { "RCZ" }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    RczUserAvatar(
                        avatarUrl = product.sellerAvatar,
                        name = displaySellerName,
                        size = if (compact) 18.dp else 20.dp,
                    )
                    Text(
                        text = displaySellerName,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    SellerBadgeIcon(badge = product.sellerBadge)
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
                        text = "${product.rating}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Text(
                        text = "(${product.reviewCount})",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun SellerBadgeIcon(badge: SellerBadge) {
    val colors = LocalRczColors.current
    when (badge) {
        SellerBadge.ELITE -> Icon(
            imageVector = Icons.Filled.WorkspacePremium,
            contentDescription = "Elite",
            tint = colors.coinGold,
            modifier = Modifier.size(14.dp),
        )
        SellerBadge.TOP -> Icon(
            imageVector = Icons.Filled.TrendingUp,
            contentDescription = "Top",
            tint = colors.streakOrange,
            modifier = Modifier.size(14.dp),
        )
        SellerBadge.VERIFIED -> Icon(
            imageVector = Icons.Filled.Verified,
            contentDescription = "Verified",
            tint = colors.successGreen,
            modifier = Modifier.size(14.dp),
        )
        SellerBadge.NEW -> Unit
    }
}

@Composable
private fun subjectAccentColor(subject: String): Color {
    val colors = LocalRczColors.current
    return when (subject) {
        "رياضيات" -> colors.brandBlue
        "أحياء" -> colors.successGreen
        "فيزياء" -> colors.premiumViolet
        "علوم" -> colors.streakOrange
        "تاريخ" -> colors.coinGold
        "لغة عربية" -> colors.brandBlue
        "لغة إنجليزية" -> colors.premiumViolet
        else -> colors.brandBlue
    }
}
