package com.example.ui.screens.auth

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.CoinGold
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalRczColors
import com.example.ui.theme.PremiumViolet
import com.example.ui.theme.StreakOrange
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val primaryIcon: ImageVector,
    val secondaryIcon: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val accentColor: Color,
    val secondaryColor: Color,
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        primaryIcon = Icons.Rounded.Psychology,
        secondaryIcon = Icons.Rounded.Style,
        titleRes = R.string.onboarding_slide1_title,
        subtitleRes = R.string.onboarding_slide1_subtitle,
        accentColor = BrandBlue,
        secondaryColor = PremiumViolet,
    ),
    OnboardingSlide(
        primaryIcon = Icons.Rounded.EmojiEvents,
        secondaryIcon = Icons.Rounded.Groups,
        titleRes = R.string.onboarding_slide2_title,
        subtitleRes = R.string.onboarding_slide2_subtitle,
        accentColor = StreakOrange,
        secondaryColor = CoinGold,
    ),
    OnboardingSlide(
        primaryIcon = Icons.Rounded.Storefront,
        secondaryIcon = Icons.Rounded.MenuBook,
        titleRes = R.string.onboarding_slide3_title,
        subtitleRes = R.string.onboarding_slide3_subtitle,
        accentColor = SuccessGreen,
        secondaryColor = Color(0xFF4E8EF7),
    ),
)

@Composable
fun OnboardingScreen(
    isDark: Boolean,
    onToggleTheme: () -> Unit,
    onFinish: () -> Unit,
) {
    val colors = LocalRczColors.current
    val pagerState = rememberPagerState(pageCount = { onboardingSlides.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .testTag("onboarding_screen"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top Bar: Theme Toggle & Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeToggleButton(isDark = isDark, onToggle = onToggleTheme)

            TextButton(
                onClick = onFinish,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("onboarding_skip_button"),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_skip),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceMuted,
                )
            }
        }

        // 3 Slides using HorizontalPager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("onboarding_pager"),
        ) { page ->
            val slide = onboardingSlides[page]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top 55%: Illustration area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.55f),
                    contentAlignment = Alignment.Center,
                ) {
                    OnboardingIllustrationCard(slide = slide)
                }

                // Bottom 45%: Title + Subtitle
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.45f)
                        .padding(horizontal = 8.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Top,
                ) {
                    Text(
                        text = stringResource(slide.titleRes),
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        lineHeight = 34.sp,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("onboarding_slide_title_$page"),
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = stringResource(slide.subtitleRes),
                        fontFamily = BodyFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 14.sp,
                        lineHeight = 22.sp,
                        color = colors.onSurfaceMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .testTag("onboarding_slide_subtitle_$page"),
                    )
                }
            }
        }

        // Bottom navigation: 3 dots + CTA button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(bottom = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(onboardingSlides.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(if (selected) 24.dp else 8.dp, label = "dotWidth")
                    val inactiveDotColor = if (colors.isDark) DarkBorder else colors.border
                    val dotColor by animateColorAsState(
                        targetValue = if (selected) colors.brandBlue else inactiveDotColor,
                        label = "dotColor",
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                            .testTag("onboarding_dot_$index"),
                    )
                }
            }

            val isLast = pagerState.currentPage == onboardingSlides.lastIndex
            Button(
                onClick = {
                    if (!isLast) {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    } else {
                        onFinish()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.brandBlue,
                    contentColor = colors.onBrandBlue,
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("onboarding_next_button"),
            ) {
                Text(
                    text = stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next),
                    fontFamily = BodyFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                )
            }
        }
    }
}

@Composable
private fun OnboardingIllustrationCard(
    slide: OnboardingSlide,
) {
    val colors = LocalRczColors.current
    val infiniteTransition = rememberInfiniteTransition(label = "onboardingFloat")
    val floatY by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "floatY",
    )

    val titleText = stringResource(slide.titleRes)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surfaceSubtle)
            .border(1.dp, colors.border.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            slide.accentColor.copy(alpha = 0.24f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.48f),
                        radius = size.minDimension * 0.52f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            slide.secondaryColor.copy(alpha = 0.16f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.26f, size.height * 0.3f),
                        radius = size.minDimension * 0.35f,
                    ),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        // Soft rotated back flashcard layer for depth
        Surface(
            color = colors.surface.copy(alpha = 0.65f),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, slide.secondaryColor.copy(alpha = 0.35f)),
            modifier = Modifier
                .size(168.dp)
                .offset(x = (-18).dp, y = (-10).dp)
                .graphicsLayer { rotationZ = -9f },
        ) {}

        // Main center icon container
        Surface(
            color = colors.surface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.5.dp, slide.accentColor.copy(alpha = 0.45f)),
            tonalElevation = 4.dp,
            modifier = Modifier
                .size(164.dp)
                .graphicsLayer { translationY = floatY },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = slide.primaryIcon,
                    contentDescription = titleText,
                    tint = slide.accentColor,
                    modifier = Modifier.size(84.dp),
                )
            }
        }

        // Overlapping secondary badge icon
        Surface(
            color = slide.secondaryColor,
            shape = CircleShape,
            tonalElevation = 6.dp,
            modifier = Modifier
                .size(56.dp)
                .offset(x = 64.dp, y = 56.dp)
                .graphicsLayer { translationY = -floatY * 0.8f },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = slide.secondaryIcon,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
            }
        }

        // Subtle sparkle accent badge
        Surface(
            color = slide.accentColor.copy(alpha = 0.16f),
            shape = CircleShape,
            modifier = Modifier
                .size(40.dp)
                .offset(x = (-68).dp, y = (-58).dp)
                .graphicsLayer { translationY = floatY * 0.6f },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = slide.accentColor,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
