package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.DeckAccent
import com.example.ui.theme.LocalRczColors
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    DECKS("decks", "Decks", Icons.Filled.Style, Icons.Outlined.Style),
    MARKETPLACE("marketplace", "Marketplace", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    COMPETE("compete", "Compete", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person),
}

@Composable
fun RczNetworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val colors = LocalRczColors.current
    val resolvedModel by produceState<Any?>(initialValue = if (url.startsWith("gs://")) null else url, key1 = url) {
        value = if (url.startsWith("gs://")) {
            try {
                Firebase.storage.getReferenceFromUrl(url).downloadUrl.await().toString()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        } else {
            url
        }
    }
    AsyncImage(
        model = resolvedModel,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier.background(colors.surfaceSubtle),
    )
}

@Composable
fun ThemeToggleButton(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    IconButton(
        onClick = onToggle,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("theme_toggle_button"),
    ) {
        Icon(
            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = "تبديل المظهر",
            tint = colors.onSurfaceMuted,
        )
    }
}

@Composable
fun RczBackButton(
    onClick: () -> Unit,
    contentDescription: String = "رجوع",
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    IconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("back_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = contentDescription,
            tint = colors.onSurfaceMuted,
        )
    }
}

@Composable
fun RczBottomNavBar(
    currentTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = colors.border.copy(alpha = 0.7f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val tint = if (selected) colors.brandBlue else colors.onSurfaceMuted
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectTab(tab) }
                            .padding(vertical = 6.dp)
                            .testTag("nav_${tab.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RczCard(
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    containerColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = LocalRczColors.current
    val shape = RoundedCornerShape(16.dp)
    Surface(
        color = containerColor ?: colors.surfaceSubtle,
        shape = shape,
        border = BorderStroke(1.dp, borderColor ?: colors.border),
        modifier = if (onClick != null) {
            modifier
                .clip(shape)
                .clickable(onClick = onClick)
        } else {
            modifier
        },
    ) {
        Column(content = content)
    }
}

@Composable
fun DeckAccent.toColor(): Color {
    val colors = LocalRczColors.current
    return when (this) {
        DeckAccent.BLUE -> colors.brandBlue
        DeckAccent.VIOLET -> colors.premiumViolet
        DeckAccent.GREEN -> colors.successGreen
        DeckAccent.ORANGE -> colors.streakOrange
        DeckAccent.GOLD -> colors.coinGold
    }
}

@Composable
fun RczToastBanner(
    message: String?,
    accentColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    if (message != null) {
        Surface(
            color = colors.surfaceSubtle,
            shape = CircleShape,
            border = BorderStroke(1.dp, accentColor ?: colors.brandBlue),
            shadowElevation = 6.dp,
            modifier = modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
            )
        }
    }
}
