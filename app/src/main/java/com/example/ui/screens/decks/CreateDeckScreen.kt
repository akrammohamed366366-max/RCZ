package com.example.ui.screens.decks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.DeckAccent
import com.example.model.Flashcard
import com.example.ui.components.RczBackButton
import com.example.ui.components.ThemeToggleButton
import com.example.ui.components.toColor
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.localizeSubject
import com.example.ui.theme.LocalRczColors

private data class CardDraft(
    val id: String,
    val question: String,
    val answer: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateDeckScreen(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onSaveDeck: (title: String, subject: String, accent: DeckAccent, cards: List<Flashcard>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("أحياء") }
    var selectedAccent by remember { mutableStateOf(DeckAccent.BLUE) }
    var titleError by remember { mutableStateOf<String?>(null) }

    val quickSubjects = remember { listOf("أحياء", "رياضيات", "كيمياء", "فيزياء", "لغة إنجليزية", "تاريخ") }
    val drafts = remember {
        mutableStateListOf(
            CardDraft(id = "d-1", question = "", answer = ""),
            CardDraft(id = "d-2", question = "", answer = ""),
        )
    }

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.newDeckManual,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                },
                navigationIcon = {
                    RczBackButton(onClick = onBack)
                },
                actions = {
                    ThemeToggleButton(isDark = isDarkTheme, onToggle = onToggleTheme)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colors.surface),
            )
        },
        modifier = modifier.testTag("create_deck_screen"),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            if (titleError != null) titleError = null
                        },
                        label = { Text(strings.deckTitleLabel) },
                        placeholder = {
                            Text(if (strings.isArabic) "مثال: تشريح الجهاز العصبي" else "e.g. Nervous System Anatomy")
                        },
                        isError = titleError != null,
                        supportingText = titleError?.let { msg -> { Text(msg, color = colors.dangerRed) } },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.brandBlue,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_deck_title_input"),
                    )

                    OutlinedTextField(
                        value = localizeSubject(subject, strings.isArabic),
                        onValueChange = { subject = it },
                        label = { Text(strings.subjectLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.brandBlue,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("create_deck_subject_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickSubjects, key = { it }) { item ->
                            val selected = subject == item
                            FilterChip(
                                selected = selected,
                                onClick = { subject = item },
                                label = { Text(localizeSubject(item, strings.isArabic)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.brandBlue.copy(alpha = 0.16f),
                                    selectedLabelColor = colors.brandBlue,
                                ),
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.accentColorLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DeckAccent.entries.forEach { accent ->
                            val swatch = accent.toColor()
                            val selected = accent == selectedAccent
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(
                                        width = if (selected) 3.dp else 0.dp,
                                        color = if (selected) colors.onSurface else swatch,
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedAccent = accent }
                                    .testTag("deck_color_${accent.name.lowercase()}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = accent.name,
                                        tint = colors.surface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.cardsSectionTitle} (${drafts.size})",
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    TextButton(
                        onClick = {
                            drafts.add(
                                CardDraft(
                                    id = "d-${System.currentTimeMillis()}-${drafts.size}",
                                    question = "",
                                    answer = "",
                                ),
                            )
                        },
                        modifier = Modifier.testTag("add_card_draft_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            tint = colors.brandBlue,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(strings.addCard, color = colors.brandBlue)
                    }
                }
            }

            itemsIndexed(drafts, key = { _, item -> item.id }) { index, draft ->
                Surface(
                    color = colors.surfaceSubtle,
                    shape = RoundedCornerShape(16.dp),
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
                            Text(
                                text = "${strings.cardsCountLabel} ${index + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.brandBlue,
                            )
                            if (drafts.size > 1) {
                                IconButton(
                                    onClick = { drafts.removeAt(index) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = strings.delete,
                                        tint = colors.dangerRed,
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = draft.question,
                            onValueChange = { q -> drafts[index] = draft.copy(question = q) },
                            label = { Text(strings.questionLabel) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = draft.answer,
                            onValueChange = { a -> drafts[index] = draft.copy(answer = a) },
                            label = { Text(strings.answerLabel) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (title.trim().isEmpty()) {
                            titleError = if (strings.isArabic) "أدخل اسم المجموعة" else "Enter deck title"
                            return@Button
                        }
                        val now = System.currentTimeMillis()
                        val builtCards = drafts.mapIndexedNotNull { idx, d ->
                            val q = d.question.trim()
                            val a = d.answer.trim()
                            if (q.isNotEmpty() && a.isNotEmpty()) {
                                Flashcard(id = "c-$now-${idx + 1}", question = q, answer = a)
                            } else {
                                null
                            }
                        }
                        onSaveDeck(title.trim(), subject.trim().ifEmpty { "عام" }, selectedAccent, builtCards)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.brandBlue,
                        contentColor = colors.onBrandBlue,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("save_created_deck_button"),
                ) {
                    Text(
                        text = strings.saveDeckButton,
                        style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
