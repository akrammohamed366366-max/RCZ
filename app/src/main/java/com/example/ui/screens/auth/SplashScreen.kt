package com.example.ui.screens.auth

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppGlobalConfig
import com.example.ui.components.RczNetworkImage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.BodyFontFamily
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.LocalRczColors
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SplashScreen(
    appConfig: AppGlobalConfig = AppGlobalConfig(),
    onNavigateToHome: () -> Unit,
    onNavigateToOnboarding: () -> Unit,
) {
    val colors = LocalRczColors.current
    val strings = LocalAppStrings.current
    val logoAlpha = remember { Animatable(0f) }

    val currentNavigateHome by rememberUpdatedState(onNavigateToHome)
    val currentNavigateOnboarding by rememberUpdatedState(onNavigateToOnboarding)

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 800,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
        delay(2200L)
        val isUserLoggedIn = runCatching { Firebase.auth.currentUser != null }.getOrDefault(false)
        if (isUserLoggedIn) {
            currentNavigateHome()
        } else {
            currentNavigateOnboarding()
        }
    }

    val appTitle = if (strings.isArabic) {
        appConfig.appNameAr.ifBlank { "RCZ" }
    } else {
        appConfig.appNameEn.ifBlank { "RCZ" }
    }
    val tagline = if (strings.isArabic) {
        appConfig.taglineAr.ifBlank { strings.splashTagline }
    } else {
        appConfig.taglineEn.ifBlank { strings.splashTagline }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 48.dp)
            .testTag("splash_screen"),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .alpha(logoAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (appConfig.appLogoUrl.isNotBlank()) {
                RczNetworkImage(
                    url = appConfig.appLogoUrl,
                    contentDescription = appTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .testTag("splash_logo_image"),
                )
            }
            Text(
                text = appTitle,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 64.sp,
                lineHeight = 72.sp,
                letterSpacing = (-1.5).sp,
                color = BrandBlue,
                modifier = Modifier.testTag("splash_logo_text"),
            )
            Text(
                text = tagline,
                fontFamily = BodyFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                color = colors.onSurfaceMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("splash_tagline_text"),
            )
        }

        CircularProgressIndicator(
            color = BrandBlue,
            trackColor = BrandBlue.copy(alpha = 0.2f),
            strokeWidth = 2.5.dp,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(24.dp)
                .testTag("splash_loading_indicator"),
        )
    }
}
