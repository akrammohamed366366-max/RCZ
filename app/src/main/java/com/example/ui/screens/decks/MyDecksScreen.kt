package com.example.ui.screens.decks

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Deck
import com.example.ui.components.RczToastBanner
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.toColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeSubject
import com.example.ui.state.RczUiState
import com.example.ui.theme.LocalRczColors
import kotlinx.coroutines.delay

private enum class DeckFilterMode {
    ALL,
    DUE_ONLY,
    MOST_CARDS;

    fun localizedLabel(isArabic: Boolean): String = when (this) {
        ALL -> if (isArabic) "كل المجموعات" else "All Decks"
        DUE_ONLY -> if (isArabic) "المتأخرة فقط" else "Due Only"
        MOST_CARDS -> if (isArabic) "الأكثر بطاقات" else "Most Cards"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDecksScreen(
    state: RczUiState,
    onToggleTheme: () -> Unit,
    onOpenDeckStudy: (String) -> Unit,
    onOpenExamMode: (String) -> Unit,
    onOpenCreateDeck: () -> Unit,
    onOpenAiGenerator: () -> Unit,
    onRenameDeck: (deckId: String, newTitle: String) -> Unit,
    onDeleteDeck: (deckId: String) -> Unit,
    onOpenPremium: () -> Unit,
    onRequirePremium: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(DeckFilterMode.ALL) }
    var filterMenuExpanded by remember { mutableStateOf(false) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showLimitDialog by remember { mutableStateOf(false) }
    var editingDeck by remember { mutableStateOf<Deck?>(null) }
    var deletingDeck by remember { mutableStateOf<Deck?>(null) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    val maxFreeDecks = state.appConfig.freeMaxDecks.coerceAtLeast(1)
    val isAtFreeLimit = !state.profile.isPremium && state.decks.size >= maxFreeDecks

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2500)
            toastMessage = null
        }
    }

    val filteredDecks = remember(state.decks, searchQuery, filterMode) {
        val q = searchQuery.trim().lowercase()
        val matched = state.decks.filter { deck ->
            val matchesQuery = q.isEmpty() ||
                deck.title.lowercase().contains(q) ||
                deck.subject.lowercase().contains(q)
            val matchesFilter = when (filterMode) {
                DeckFilterMode.ALL -> true
                DeckFilterMode.DUE_ONLY -> deck.dueToday > 0
                DeckFilterMode.MOST_CARDS -> true
            }
            matchesQuery && matchesFilter
        }
        when (filterMode) {
            DeckFilterMode.MOST_CARDS -> matched.sortedByDescending { it.totalCards }
            else -> matched.sortedByDescending { it.lastStudiedMillis }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .testTag("my_decks_screen"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                title = {
                    Text(
                        text = strings.myDecksTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { filterMenuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("decks_due_filter_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = strings.filterAndSort,
                                tint = if (filterMode != DeckFilterMode.ALL) colors.brandBlue else colors.onSurfaceMuted,
                            )
                        }
                        DropdownMenu(
                            expanded = filterMenuExpanded,
                            onDismissRequest = { filterMenuExpanded = false },
                            containerColor = colors.surfaceSubtle,
                        ) {
                            DeckFilterMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = mode.localizedLabel(strings.isArabic),
                                            color = if (filterMode == mode) colors.brandBlue else colors.onSurface,
                                            fontWeight = if (filterMode == mode) FontWeight.Bold else FontWeight.Normal,
                                        )
                                    },
                                    onClick = {
                                        filterMode = mode
                                        filterMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                    ThemeToggleButton(isDark = state.settings.isDarkTheme, onToggle = onToggleTheme)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = strings.searchDecksHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceMuted,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = strings.clear,
                                        tint = colors.onSurfaceMuted,
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.brandBlue,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("decks_search_input"),
                    )
                }

                if (isAtFreeLimit) {
                    item {
                        Surface(
                            color = colors.premiumViolet.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.premiumViolet.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onOpenPremium() }
                                .testTag("free_plan_limit_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WorkspacePremium,
                                        contentDescription = null,
                                        tint = colors.premiumViolet,
                                    )
                                    Text(
                                        text = strings.freeDeckLimitReached,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = colors.onSurface,
                                    )
                                }
                                Text(
                                    text = strings.upgradeToPremium,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = colors.premiumViolet,
                                )
                            }
                        }
                    }
                }

                if (state.aiGeneratingDeck) {
                    item {
                        Surface(
                            color = colors.premiumViolet.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, colors.premiumViolet.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ai_generating_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = colors.premiumViolet,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = strings.aiGeneratingButton,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = colors.onSurface,
                                )
                            }
                        }
                    }
                }

                if (state.decks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Surface(
                                color = colors.brandBlue.copy(alpha = 0.12f),
                                shape = CircleShape,
                                modifier = Modifier.size(96.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Style,
                                        contentDescription = strings.noDecksFound,
                                        tint = colors.brandBlue,
                                        modifier = Modifier.size(48.dp),
                                    )
                                }
                            }
                            Text(
                                text = strings.noDecksFound,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                color = colors.onSurfaceMuted,
                                textAlign = TextAlign.Center,
                            )
                            Button(
                                onClick = {
                                    if (isAtFreeLimit) {
                                        showLimitDialog = true
                                    } else {
                                        onOpenCreateDeck()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.brandBlue,
                                    contentColor = colors.onBrandBlue,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("empty_create_deck_button"),
                            ) {
                                Text(
                                    text = strings.createDeckTitle,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                } else if (filteredDecks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SearchOff,
                                contentDescription = null,
                                tint = colors.onSurfaceMuted,
                                modifier = Modifier.size(48.dp),
                            )
                            Text(
                                text = strings.noDecksFound,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurfaceMuted,
                                textAlign = TextAlign.Center,
                            )
                            TextButton(
                                onClick = {
                                    searchQuery = ""
                                    filterMode = DeckFilterMode.ALL
                                },
                            ) {
                                Text(strings.filterAll, color = colors.brandBlue)
                            }
                        }
                    }
                } else {
                    items(filteredDecks, key = { it.id }) { deck ->
                        DeckListCard(
                            deck = deck,
                            onOpenStudy = { onOpenDeckStudy(deck.id) },
                            onOpenExam = { onOpenExamMode(deck.id) },
                            onEdit = { editingDeck = deck },
                            onShare = {
                                val shareText = if (strings.isArabic) {
                                    "ادرس معي مجموعة «${deck.title}» (${deck.subject} - ${deck.totalCards} بطاقة) على تطبيق RCZ!"
                                } else {
                                    "Study \"${deck.title}\" (${deck.subject} - ${deck.totalCards} cards) with me on RCZ!"
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(shareIntent, deck.title))
                                }.onFailure {
                                    toastMessage = deck.title
                                }
                            },
                            onRequestDelete = { deletingDeck = deck },
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                if (isAtFreeLimit) {
                    showLimitDialog = true
                } else {
                    showCreateSheet = true
                }
            },
            containerColor = colors.brandBlue,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(AbsoluteAlignment.BottomRight)
                .padding(end = 20.dp, bottom = 20.dp)
                .testTag("decks_fab"),
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = strings.createDeckTitle,
                modifier = Modifier.size(28.dp),
            )
        }

        RczToastBanner(
            message = toastMessage,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    if (showCreateSheet) {
        ModalBottomSheet(
            onDismissRequest = { showCreateSheet = false },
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
                        text = strings.createDeckTitle,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    IconButton(onClick = { showCreateSheet = false }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = strings.close,
                            tint = colors.onSurfaceMuted,
                        )
                    }
                }

                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showCreateSheet = false
                            onOpenCreateDeck()
                        }
                        .testTag("create_manual_deck_option"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = colors.brandBlue,
                            )
                            Text(
                                text = strings.newDeckManual,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = colors.onSurfaceMuted,
                        )
                    }
                }

                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.premiumViolet),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            showCreateSheet = false
                            if (!state.appConfig.aiGeneratorEnabled) {
                                toastMessage = strings.aiFeatureDisabled
                            } else if (state.profile.isPremium) {
                                onOpenAiGenerator()
                            } else {
                                onRequirePremium(strings.premiumFeatureTitle)
                            }
                        }
                        .testTag("create_ai_deck_option"),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SmartToy,
                                contentDescription = null,
                                tint = colors.premiumViolet,
                            )
                            Text(
                                text = strings.newDeckAi,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onSurface,
                            )
                        }
                        Surface(
                            color = colors.premiumViolet,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = strings.premiumLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onPremiumViolet,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showLimitDialog) {
        AlertDialog(
            onDismissRequest = { showLimitDialog = false },
            containerColor = colors.surfaceSubtle,
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WorkspacePremium,
                    contentDescription = null,
                    tint = colors.premiumViolet,
                    modifier = Modifier.size(32.dp),
                )
            },
            title = {
                Text(
                    text = strings.premiumFeatureTitle,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = if (strings.isArabic) {
                        "الخطة المجانية تسمح بـ $maxFreeDecks مجموعات فقط. ترقّ إلى RCZ Premium لإنشاء مجموعات وبطاقات غير محدودة."
                    } else {
                        "The free plan allows up to $maxFreeDecks decks. Upgrade to RCZ Premium for unlimited decks and flashcards."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLimitDialog = false
                        onOpenPremium()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.premiumViolet,
                        contentColor = colors.onPremiumViolet,
                    ),
                ) {
                    Text(strings.upgradeToPremium)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLimitDialog = false }) {
                    Text(strings.cancel, color = colors.onSurfaceMuted)
                }
            },
        )
    }

    if (editingDeck != null) {
        var newTitle by remember(editingDeck) { mutableStateOf(editingDeck!!.title) }
        AlertDialog(
            onDismissRequest = { editingDeck = null },
            containerColor = colors.surfaceSubtle,
            title = { Text(strings.renameDeck, color = colors.onSurface) },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameDeck(editingDeck!!.id, newTitle)
                        editingDeck = null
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
                TextButton(onClick = { editingDeck = null }) {
                    Text(strings.cancel, color = colors.onSurfaceMuted)
                }
            },
        )
    }

    if (deletingDeck != null) {
        val target = deletingDeck!!
        AlertDialog(
            onDismissRequest = { deletingDeck = null },
            containerColor = colors.surfaceSubtle,
            title = {
                Text(
                    text = strings.deleteDeck,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                )
            },
            text = {
                Text(
                    text = if (strings.isArabic) {
                        "هل أنت متأكد من حذف «${target.title}»؟"
                    } else {
                        "Are you sure you want to delete \"${target.title}\"?"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteDeck(target.id)
                        toastMessage = target.title
                        deletingDeck = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.dangerRed,
                        contentColor = Color.White,
                    ),
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingDeck = null }) {
                    Text(strings.cancel, color = colors.onSurfaceMuted)
                }
            },
        )
    }
}

@Composable
private fun DeckListCard(
    deck: Deck,
    onOpenStudy: () -> Unit,
    onOpenExam: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val fallbackAccent = deck.accent.toColor()
    val deckColor = remember(deck.colorHex, fallbackAccent) {
        deck.colorHex
            ?.takeIf { it.startsWith("#") }
            ?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() }
            ?: fallbackAccent
    }
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onOpenStudy)
            .testTag("deck_card_${deck.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRect(
                        color = deckColor,
                        topLeft = Offset.Zero,
                        size = Size(4.dp.toPx(), size.height),
                    )
                }
                .padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 16.dp),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = deck.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Surface(
                                color = deckColor.copy(alpha = 0.12f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, deckColor.copy(alpha = 0.35f)),
                            ) {
                                Text(
                                    text = localizeSubject(deck.subject, strings.isArabic),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = deckColor,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                            Text(
                                text = "${deck.totalCards} ${strings.cardsCountLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onSurfaceMuted,
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("deck_menu_${deck.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MoreVert,
                                contentDescription = strings.editProfile,
                                tint = colors.onSurfaceMuted,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = colors.surface,
                        ) {
                            DropdownMenuItem(
                                text = { Text(strings.examMode, color = colors.premiumViolet) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenExam()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(strings.renameDeck, color = colors.onSurface) },
                                onClick = {
                                    menuExpanded = false
                                    onEdit()
                                },
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (strings.isArabic) "مشاركة" else "Share",
                                        color = colors.onSurface,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(strings.delete, color = colors.dangerRed) },
                                onClick = {
                                    menuExpanded = false
                                    onRequestDelete()
                                },
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isDue = deck.dueToday > 0
                    val pillBg = if (isDue) colors.dangerRed.copy(alpha = 0.15f) else colors.successGreen.copy(alpha = 0.15f)
                    val pillText = if (isDue) colors.dangerRed else colors.successGreen
                    Surface(
                        color = pillBg,
                        shape = CircleShape,
                    ) {
                        Text(
                            text = if (isDue) "${deck.dueToday} ${strings.dueTodayLabel}" else strings.today,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = pillText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = deck.lastReviewedLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LinearProgressIndicator(
                        progress = { deck.progressPercent / 100f },
                        color = deckColor,
                        trackColor = colors.border,
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(CircleShape),
                    )
                    Text(
                        text = "${deck.progressPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceMuted,
                    )
                }
            }
        }
    }
}
