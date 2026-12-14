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
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.PhotoCamera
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalRczColors

@Composable
fun PlanSelectionScreen(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onChooseFree: () -> Unit,
    onChoosePremium: () -> Unit,
    onSkip: () -> Unit,
) {
    val colors = LocalRczColors.current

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
        // Header
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)
            }
            Text(
                text = stringResource(R.string.plan_title),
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
                text = stringResource(R.string.plan_subtitle),
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 15.sp,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("plan_subtitle_text"),
            )
        }

        // Two Cards in a full-width Column layout
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            FreePlanCard(
                onChooseFree = onChooseFree,
                modifier = Modifier.fillMaxWidth(),
            )
            PremiumPlanCard(
                onChoosePremium = onChoosePremium,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // Bottom skip TextButton
        TextButton(
            onClick = onSkip,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("plan_skip_link"),
        ) {
            Text(
                text = stringResource(R.string.plan_skip),
                fontFamily = BodyFontFamily,
                fontSize = 13.sp,
                color = colors.onSurfaceMuted,
            )
        }
    }
}

@Composable
private fun FreePlanCard(
    onChooseFree: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    val cardBorderColor = if (colors.isDark) DarkBorder else colors.border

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
                    text = stringResource(R.string.plan_free_badge),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanBulletRow(text = "3 Decks فقط")
                PlanBulletRow(text = "50 بطاقة")
                PlanBulletRow(text = "Spaced Repetition")
                PlanBulletRow(text = "تحدي يومي")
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
                    text = stringResource(R.string.plan_free_cta),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.brandBlue,
                )
            }
        }
    }
}

@Composable
private fun PremiumPlanCard(
    onChoosePremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalRczColors.current
    Surface(
        color = colors.surfaceSubtle,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, colors.premiumViolet),
        modifier = modifier
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(16.dp),
                ambientColor = colors.premiumViolet.copy(alpha = 0.35f),
                spotColor = colors.premiumViolet.copy(alpha = 0.35f),
            )
            .testTag("premium_plan_card"),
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
                        text = stringResource(R.string.plan_premium_badge),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.onPremiumViolet,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.plan_premium_price),
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = colors.successGreen,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PlanBulletRow(text = "Decks غير محدودة")
                PlanBulletRow(text = "بطاقات غير محدودة")
                PlanBulletRow(text = "AI Card Generator", featureIcon = Icons.Outlined.SmartToy)
                PlanBulletRow(text = "Scan & Create", featureIcon = Icons.Outlined.PhotoCamera)
                PlanBulletRow(text = "Study Groups", featureIcon = Icons.Outlined.Group)
                PlanBulletRow(text = "مسابقات وبطولات", featureIcon = Icons.Outlined.EmojiEvents)
                PlanBulletRow(text = "Marketplace", featureIcon = Icons.Outlined.Storefront)
                PlanBulletRow(text = "Smart Analytics", featureIcon = Icons.Outlined.Analytics)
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
                    text = stringResource(R.string.plan_premium_cta),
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
