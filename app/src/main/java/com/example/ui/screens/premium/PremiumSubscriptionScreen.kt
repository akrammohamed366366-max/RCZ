package com.example.ui.screens.premium

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import com.example.billing.BillingOutcome
import com.example.billing.RczBillingManager
import com.example.firebase.AuthManager
import com.example.ui.components.RczToastBanner
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REFUND_POLICY_URL = "https://support.google.com/googleplay/answer/2479637?hl=ar"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumSubscriptionScreen(
    isSignedIn: Boolean,
    firebaseUid: String?,
    isAlreadyPremium: Boolean,
    initialBillingCycle: String,
    onClose: () -> Unit,
    onActivatePremium: (billingCycle: String, onSaved: (Boolean) -> Unit) -> Unit,
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val billingManager = remember(context) { RczBillingManager(context) }

    DisposableEffect(billingManager) {
        onDispose { billingManager.destroy() }
    }

    var billingCycle by remember(initialBillingCycle) {
        mutableStateOf(if (initialBillingCycle == "monthly") "monthly" else "annual")
    }
    var isProcessingPurchase by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var showRefundWebView by remember { mutableStateOf(false) }
    var toastMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(billingManager) {
        billingManager.outcomes.collect { outcome ->
            when (outcome) {
                is BillingOutcome.Success -> {
                    onActivatePremium(outcome.billingCycle) { saved ->
                        isProcessingPurchase = false
                        if (saved) {
                            showSuccessDialog = true
                        } else {
                            toastMessage = "تم الدفع، لكن تعذر تحديث الخطة في السحابة."
                        }
                    }
                }
                is BillingOutcome.Pending -> {
                    isProcessingPurchase = false
                    toastMessage = outcome.message
                }
                BillingOutcome.Cancelled -> {
                    isProcessingPurchase = false
                    toastMessage = "تم إلغاء عملية الشراء."
                }
                is BillingOutcome.Error -> {
                    isProcessingPurchase = false
                    toastMessage = outcome.message
                }
            }
        }
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(3200)
            toastMessage = null
        }
    }

    val features = remember {
        listOf(
            "Decks وبطاقات غير محدودة",
            "AI Card Generator",
            "Scan & Create",
            "Study Groups",
            "مسابقات وبطولات",
            "Marketplace (شراء وبيع)",
            "Smart Analytics",
            "Exam Mode",
            "Study Planner",
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0F0F14), Color(0xFF1A0A2E)),
                ),
            )
            .testTag("premium_subscription_screen"),
    ) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            topBar = {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("premium_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White,
                            )
                        }
                    },
                    actions = {},
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                )
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .widthIn(max = 520.dp)
                    .align(Alignment.TopCenter)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // HEADER
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "RCZ Premium",
                        fontFamily = DisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "افتح كامل إمكانياتك",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF9CA3AF),
                        textAlign = TextAlign.Center,
                    )
                }

                // BILLING TOGGLE
                val isMonthly = billingCycle == "monthly"
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = DarkSurfaceSubtle,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, DarkBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = if (isMonthly) BrandBlue else Color.Transparent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable { billingCycle = "monthly" }
                                    .testTag("billing_monthly_toggle"),
                            ) {
                                Text(
                                    text = "شهري",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isMonthly) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (isMonthly) Color.White else Color(0xFF9CA3AF),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }

                            Surface(
                                color = if (!isMonthly) BrandBlue else Color.Transparent,
                                shape = CircleShape,
                                modifier = Modifier
                                    .weight(1.35f)
                                    .clip(CircleShape)
                                    .clickable { billingCycle = "annual" }
                                    .testTag("billing_annual_toggle"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "سنوي (وفر 30%)",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (!isMonthly) FontWeight.Bold else FontWeight.Medium,
                                        ),
                                        color = if (!isMonthly) Color.White else Color(0xFF9CA3AF),
                                    )
                                    AnimatedVisibility(
                                        visible = !isMonthly,
                                        enter = fadeIn(tween(200)) + expandHorizontally(tween(200)),
                                        exit = fadeOut(tween(150)) + shrinkHorizontally(tween(150)),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                color = Color(0xFFF97316),
                                                shape = CircleShape,
                                                modifier = Modifier.testTag("annual_savings_badge"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    Text(
                                                        text = "الأوفر",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontWeight = FontWeight.Bold,
                                                        ),
                                                        color = Color.White,
                                                    )
                                                    Icon(
                                                        imageVector = Icons.Filled.LocalFireDepartment,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // PLAN DISPLAY (AnimatedContent)
                Surface(
                    color = DarkSurfaceSubtle.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.5.dp, BrandBlue.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("plan_display_card"),
                ) {
                    AnimatedContent(
                        targetState = billingCycle,
                        transitionSpec = {
                            fadeIn(tween(220)) togetherWith fadeOut(tween(180))
                        },
                        label = "plan_price_transition",
                    ) { cycle ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (cycle == "annual") {
                                Text(
                                    text = "29",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Medium,
                                    textDecoration = TextDecoration.LineThrough,
                                    color = Color(0xFF9CA3AF),
                                    modifier = Modifier.testTag("annual_strikethrough_price"),
                                )
                                Text(
                                    text = "19 جنيه / شهر",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.testTag("plan_price_text"),
                                )
                                Text(
                                    text = "تُدفع سنوياً (وفر 30% مقارنة بالاشتراك الشهري)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SuccessGreen,
                                    textAlign = TextAlign.Center,
                                )
                            } else {
                                Text(
                                    text = "29 جنيه / شهر",
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.testTag("plan_price_text"),
                                )
                                Text(
                                    text = "اشتراك شهري مرن — يمكنك الإلغاء في أي وقت",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF9CA3AF),
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                // FEATURES LIST (Column)
                Surface(
                    color = DarkSurfaceSubtle.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, DarkBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        features.forEach { featureName ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF22C55E).copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "متضمن",
                                        tint = Color(0xFF22C55E),
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = featureName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                // CTA BUTTON + BOTTOM NOTES
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .drawBehind {
                                drawRoundRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color(0xFF4E8EF7), Color(0xFF8B5CF6)),
                                    ),
                                    cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                                )
                            }
                            .clickable(enabled = !isProcessingPurchase) {
                                if (isAlreadyPremium) {
                                    showSuccessDialog = true
                                    return@clickable
                                }
                                val hostActivity = activity
                                if (hostActivity == null) {
                                    toastMessage = "تعذر فتح نافذة الدفع من هذه الشاشة."
                                    return@clickable
                                }
                                if (isSignedIn) {
                                    isProcessingPurchase = true
                                    scope.launch {
                                        billingManager.launchSubscriptionPurchase(
                                            activity = hostActivity,
                                            billingCycle = billingCycle,
                                            uid = firebaseUid,
                                        )
                                    }
                                } else {
                                    isProcessingPurchase = true
                                    AuthManager.onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            scope.launch {
                                                billingManager.launchSubscriptionPurchase(
                                                    activity = hostActivity,
                                                    billingCycle = billingCycle,
                                                    uid = firebaseUid,
                                                )
                                            }
                                        },
                                        onAuthError = { msg ->
                                            isProcessingPurchase = false
                                            toastMessage = msg
                                        },
                                        onAuthCancelled = {
                                            isProcessingPurchase = false
                                            toastMessage = "يتطلب الاشتراك تسجيل الدخول بحساب Google أولاً"
                                        },
                                    )
                                }
                            }
                            .testTag("subscribe_cta_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isProcessingPurchase) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(22.dp),
                                )
                                Text(
                                    text = "جاري الاتصال بـ Google Play...",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                )
                            }
                        } else {
                            Text(
                                text = if (isAlreadyPremium) "أنت مشترك بالفعل في Premium" else "اشترك دلوقتي",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    }

                    Text(
                        text = "تجديد تلقائي. يمكنك الإلغاء في أي وقت",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF9CA3AF),
                        textAlign = TextAlign.Center,
                    )

                    TextButton(
                        onClick = { showRefundWebView = true },
                        modifier = Modifier.testTag("refund_policy_button"),
                    ) {
                        Text(
                            text = "سياسة الاسترداد",
                            style = MaterialTheme.typography.labelMedium.copy(
                                textDecoration = TextDecoration.Underline,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = Color(0xFF4E8EF7),
                        )
                    }
                }
            }
        }

        RczToastBanner(
            message = toastMessage,
            accentColor = PremiumViolet,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 24.dp),
        )
    }

    // Success Dialog → Navigate to HomeScreen
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onNavigateHome()
            },
            containerColor = DarkSurfaceSubtle,
            icon = {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(PremiumViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.WorkspacePremium,
                        contentDescription = null,
                        tint = PremiumViolet,
                        modifier = Modifier.size(32.dp),
                    )
                }
            },
            title = {
                Text(
                    text = "مبروك! تم تفعيل RCZ Premium",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            },
            text = {
                Text(
                    text = "تمت ترقية حسابك بنجاح! استمتع الآن بجميع المزايا بما فيها AI Card Generator وExam Mode والبطولات.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF9CA3AF),
                    textAlign = TextAlign.Center,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onNavigateHome()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("premium_success_home_button"),
                ) {
                    Text("الذهاب إلى الرئيسية", fontWeight = FontWeight.Bold)
                }
            },
        )
    }

    // Refund Policy WebView Dialog
    if (showRefundWebView) {
        RefundPolicyWebViewDialog(
            url = REFUND_POLICY_URL,
            onDismiss = { showRefundWebView = false },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RefundPolicyWebViewDialog(
    url: String,
    onDismiss: () -> Unit,
) {
    var isLoading by remember { mutableStateOf(true) }
    var loadFailed by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .testTag("refund_policy_webview_dialog"),
            containerColor = DarkSurface,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "سياسة الاسترداد",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("refund_webview_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "إغلاق",
                                tint = Color.White,
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurfaceSubtle),
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, loadedUrl: String?) {
                                    isLoading = false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: WebResourceRequest?,
                                    error: WebResourceError?,
                                ) {
                                    if (request?.isForMainFrame == true) {
                                        isLoading = false
                                        loadFailed = true
                                    }
                                }
                            }
                            loadUrl(url)
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                if (isLoading) {
                    LinearProgressIndicator(
                        color = BrandBlue,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter),
                    )
                }

                if (loadFailed) {
                    Surface(
                        color = DarkSurface,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "سياسة الاسترداد — RCZ Premium",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "تتم إدارة جميع اشتراكات RCZ Premium عبر Google Play. يمكنك إلغاء التجديد التلقائي في أي وقت من إعدادات الاشتراك في متجر Google Play، كما تخضع طلبات الاسترداد لسياسة Google Play الرسمية.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF9CA3AF),
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = onDismiss,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandBlue,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Text("حسناً")
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
