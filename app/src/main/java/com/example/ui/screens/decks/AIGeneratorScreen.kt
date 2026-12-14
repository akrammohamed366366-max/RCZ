package com.example.ui.screens.decks

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.RczBackButton
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.LocalRczColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AIGeneratorScreen(
    isDarkTheme: Boolean,
    isGenerating: Boolean,
    onToggleTheme: () -> Unit,
    onBack: () -> Unit,
    onGenerateDeck: (topic: String, subject: String, notes: String, cardCount: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    var topic by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("أحياء") }
    var notes by remember { mutableStateOf("") }
    var cardCount by remember { mutableIntStateOf(5) }
    var topicError by remember { mutableStateOf<String?>(null) }

    val quickSubjects = remember { listOf("أحياء", "طب بشري", "كيمياء", "فيزياء", "رياضيات", "برمجة") }
    val countOptions = remember { listOf(5, 8, 12) }

    Scaffold(
        containerColor = colors.surface,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "إنشاء بالـ AI",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = colors.onSurface,
                        )
                        Surface(
                            color = colors.premiumViolet,
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "Premium",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.onPremiumViolet,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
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
        modifier = modifier.testTag("ai_generator_screen"),
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item {
                Surface(
                    color = colors.premiumViolet.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.premiumViolet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.SmartToy,
                            contentDescription = null,
                            tint = colors.premiumViolet,
                            modifier = Modifier.size(28.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "مولّد البطاقات الذكي",
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.onSurface,
                            )
                            Text(
                                text = "اكتب اسم الدرس أو الصق ملخص المحاضرة ليقوم الذكاء الاصطناعي بإنشاء بطاقات استذكار دقيقة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceMuted,
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = topic,
                        onValueChange = {
                            topic = it
                            if (topicError != null) topicError = null
                        },
                        label = { Text("عنوان الدرس أو الموضوع") },
                        placeholder = { Text("مثال: الأعصاب القحفية الاثني عشر") },
                        isError = topicError != null,
                        supportingText = topicError?.let { msg -> { Text(msg, color = colors.dangerRed) } },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.premiumViolet,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_topic_input"),
                    )

                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text("المادة الدراسية") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.premiumViolet,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_subject_input"),
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickSubjects) { item ->
                            FilterChip(
                                selected = subject == item,
                                onClick = { subject = item },
                                label = { Text(item) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.premiumViolet.copy(alpha = 0.16f),
                                    selectedLabelColor = colors.premiumViolet,
                                ),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات أو نص الملخص (اختياري)") },
                        placeholder = { Text("الصق هنا أهم النقاط أو التعريفات لتحويلها إلى بطاقات...") },
                        minLines = 4,
                        maxLines = 8,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surfaceSubtle,
                            unfocusedContainerColor = colors.surfaceSubtle,
                            focusedBorderColor = colors.premiumViolet,
                            unfocusedBorderColor = colors.border,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_notes_input"),
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "عدد البطاقات المطلوبة",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onSurface,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        countOptions.forEach { count ->
                            val selected = cardCount == count
                            FilterChip(
                                selected = selected,
                                onClick = { cardCount = count },
                                label = { Text("$count بطاقات") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.premiumViolet,
                                    selectedLabelColor = colors.onPremiumViolet,
                                ),
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (topic.trim().isEmpty()) {
                            topicError = "أدخل عنوان الدرس أولاً"
                            return@Button
                        }
                        onGenerateDeck(topic.trim(), subject.trim().ifEmpty { "عام" }, notes.trim(), cardCount)
                    },
                    enabled = !isGenerating,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.premiumViolet,
                        contentColor = colors.onPremiumViolet,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("ai_generate_submit_button"),
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            color = colors.onPremiumViolet,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "جاري التوليد بالـ AI...",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "توليد البطاقات الآن",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
