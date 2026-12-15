package com.example.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppGlobalConfig
import com.example.ui.components.LanguageToggleChip
import com.example.ui.components.ThemeToggleButton
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalRczColors

@Composable
fun PlanSelectionScreen(
    isDark: Boolean,
    languageCode: String = "ar",
    appConfig: AppGlobalConfig = AppGlobalConfig(),
    onToggleTheme: () -> Unit,
    onToggleLanguage: () -> Unit = {},
    onChooseFree: () -> Unit,
    onChoosePremium: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("plan_selection_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
                LanguageToggleChip(languageCode = languageCode, onToggle = onToggleLanguage)
            }
            Text(
                text = strings.choosePlanTitle,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 36.sp,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("plan_title_text"),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.choosePlanSubtitle,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("plan_subtitle_text"),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FreePlanCard(
                appConfig = appConfig,
                onChooseFree = onChooseFree,
                modifier = Modifier.fillMaxWidth(),
            )
            PremiumPlanCard(
                appConfig = appConfig,
                onChoosePremium = onChoosePremium,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("plan_skip_link"),
        ) {
            Text(
                text = strings.skipNow,
                fontFamily = BodyFontFamily,
                fontSize = 13.sp,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun FreePlanCard(
    appConfig: AppGlobalConfig,
    onChooseFree: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val cardBorderColor = if (colors.isDark) DarkBorder else colors.border
    val decksLimit = if (strings.isArabic) {
        "${appConfig.freeMaxDecks} مجموعات مجانية"
    } else {
        "Up to ${appConfig.freeMaxDecks} free decks"
    }
    val cardsLimit = if (strings.isArabic) {
        "${appConfig.freeMaxCards} بطاقة"
    } else {
        "Up to ${appConfig.freeMaxCards} flashcards"
    }

    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, cardBorderColor),
        modifier = modifier.testTag("free_plan_card"),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                color = Color.Transparent,
                shape = CircleShape,
                border = BorderStroke(1.dp, cardBorderColor),
            ) {
                Text(
                    text = strings.freePlanBadge,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanBulletRow(text = decksLimit)
                PlanBulletRow(text = cardsLimit)
                strings.freeFeaturesList.drop(1).forEach { feature ->
                    PlanBulletRow(text = feature)
                }
            }

            OutlinedButton(
                onClick = onChooseFree,
                border = BorderStroke(1.dp, colors.brandBlue),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("choose_free_button"),
            ) {
                Text(
                    text = strings.freePlanCta,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.brandBlue,
                )
            }
        }
    }
}

@Composable
private fun PremiumPlanCard(
    appConfig: AppGlobalConfig,
    onChoosePremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val icons = listOf(null, Icons.Outlined.SmartToy, Icons.Outlined.EmojiEvents, Icons.Outlined.Analytics, Icons.Outlined.Storefront)
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, colors.premiumViolet),
        modifier = modifier.testTag("premium_plan_card"),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = colors.premiumViolet,
                    shape = CircleShape,
                ) {
                    Text(
                        text = strings.popularBadge,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onPremiumViolet,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = "${appConfig.annualPriceEgp} ${strings.perMonthSuffix}",
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = colors.successGreen,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                strings.premiumFeaturesList.forEachIndexed { index, feature ->
                    PlanBulletRow(text = feature, featureIcon = icons.getOrNull(index))
                }
            }

            Button(
                onClick = onChoosePremium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.premiumViolet,
                    contentColor = colors.onPremiumViolet,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("choose_premium_button"),
            ) {
                Text(
                    text = strings.startPremiumCta,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun PlanBulletRow(
    text: String,
    featureIcon: ImageVector? = null,
) {
    val colors = LocalRczColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Check,
            contentDescription = null,
            tint = colors.successGreen,
            modifier = Modifier.size(18.dp),
        )
        if (featureIcon != null) {
            Icon(
                imageVector = featureIcon,
                contentDescription = null,
                tint = colors.premiumViolet,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurface,
        )
    }
}
