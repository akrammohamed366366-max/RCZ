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
import androidx.compose.material.icons.outlined.Language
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.model.DeckAccent
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.RczStrings
import com.example.ui.theme.LocalRczColors
import com.google.firebase.Firebase
import com.google.firebase.storage.storage
import java.util.concurrent.ConcurrentHashMap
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
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person);

    fun localizedLabel(strings: RczStrings): String = when (this) {
        HOME -> strings.tabHome
        DECKS -> strings.tabDecks
        MARKETPLACE -> strings.tabMarketplace
        COMPETE -> strings.tabCompete
        PROFILE -> strings.tabProfile
    }
}

private object StorageUrlMemoryCache {
    private val urls = ConcurrentHashMap<String, String>()
    fun get(gsUrl: String): String? = urls[gsUrl]
    fun put(gsUrl: String, httpsUrl: String) {
        urls[gsUrl] = httpsUrl
    }
}

@Composable
fun RczNetworkImage(
    url: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val colors = LocalRczColors.current
    if (url.isBlank()) {
        Box(
            modifier = modifier.background(colors.surfaceSubtle),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.Style,
                contentDescription = contentDescription,
                tint = colors.brandBlue.copy(alpha = 0.45f),
                modifier = Modifier.size(28.dp),
            )
        }
        return
    }
    val context = LocalContext.current
    val resolvedModel: String? = if (!url.startsWith("gs://")) {
        url
    } else {
        val cached = StorageUrlMemoryCache.get(url)
        if (cached != null) {
            cached
        } else {
            val fetched by produceState<String?>(initialValue = null, key1 = url) {
                value = try {
                    Firebase.storage.getReferenceFromUrl(url).downloadUrl.await().toString().also {
                        StorageUrlMemoryCache.put(url, it)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
            }
            fetched
        }
    }
    val imageRequest = androidx.compose.runtime.remember(resolvedModel, context) {
        ImageRequest.Builder(context)
            .data(resolvedModel)
            .precision(Precision.INEXACT)
            .crossfade(true)
            .build()
    }
    AsyncImage(
        model = imageRequest,
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier.background(colors.surfaceSubtle),
    )
}

@Composable
fun RczUserAvatar(
    avatarUrl: String,
    name: String,
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    if (avatarUrl.isNotBlank()) {
        RczNetworkImage(
            url = avatarUrl,
            contentDescription = name,
            modifier = modifier
                .size(size)
                .clip(CircleShape),
        )
    } else {
        val initials = name.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "R" }
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(colors.brandBlue.copy(alpha = 0.16f))
                .border(1.dp, colors.brandBlue.copy(alpha = 0.35f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.36f).coerceIn(11f, 28f).sp,
                color = colors.brandBlue,
            )
        }
    }
}

@Composable
fun LanguageToggleChip(
    languageCode: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val nextLabel = if (languageCode == "en") "العربية" else "EN"
    Surface(
        onClick = onToggle,
        shape = CircleShape,
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("language_toggle_chip"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Language,
                contentDescription = LocalAppStrings.current.languageTitle,
                tint = colors.brandBlue,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = nextLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface,
            )
        }
    }
}

@Composable
fun ThemeToggleButton(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    IconButton(
        onClick = onToggle,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("theme_toggle_button"),
    ) {
        Icon(
            imageVector = if (isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
            contentDescription = strings.toggleTheme,
            tint = colors.onSurfaceMuted,
        )
    }
}

@Composable
fun RczBackButton(
    onClick: () -> Unit,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    IconButton(
        onClick = onClick,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("back_button"),
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = contentDescription ?: strings.back,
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
    val strings = LocalAppStrings.current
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
                    val tabLabel = tab.localizedLabel(strings)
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
                            contentDescription = tabLabel,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tabLabel,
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
            tonalElevation = 1.dp,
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
