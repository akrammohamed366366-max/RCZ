package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.firebase.AuthManager
import com.example.firebase.configureAppCheck
import com.example.ui.components.MainTab
import com.example.ui.components.RczBottomNavBar
import com.example.ui.components.RczToastBanner
import com.example.ui.screens.admin.AdminReviewPanelScreen
import com.example.ui.screens.auth.LoginRegisterScreen
import com.example.ui.screens.auth.OnboardingScreen
import com.example.ui.screens.auth.PlanSelectionScreen
import com.example.ui.screens.auth.SplashScreen
import com.example.ui.screens.compete.CompetitionsScreen
import com.example.ui.screens.decks.AIGeneratorScreen
import com.example.ui.screens.decks.CreateDeckScreen
import com.example.ui.screens.decks.MyDecksScreen
import com.example.ui.screens.home.HomeDashboardScreen
import com.example.ui.screens.marketplace.MarketplaceScreen
import com.example.ui.screens.marketplace.MyListingsScreen
import com.example.ui.screens.marketplace.ProductDetailScreen
import com.example.ui.screens.marketplace.PurchaseSuccessScreen
import com.example.ui.screens.marketplace.UploadSellScreen
import com.example.ui.screens.premium.PremiumSubscriptionScreen
import com.example.ui.screens.profile.ProfileScreen
import com.example.ui.screens.settings.BugReportScreen
import com.example.ui.screens.settings.EditProfileScreen
import com.example.ui.screens.settings.PaymentMethodsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.WithdrawScreen
import com.example.ui.screens.study.ExamModeScreen
import com.example.ui.screens.study.FlashcardStudyScreen
import com.example.ui.state.RczUiState
import com.example.ui.state.RczViewModel
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.LightSurface
import com.example.ui.theme.LocalRczColors
import com.example.ui.theme.RczTheme
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.delay

object RczRoutes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val PLAN_SELECTION = "plan_selection"
    const val MAIN = "main"
    const val CREATE_DECK = "create_deck"
    const val AI_GENERATOR = "ai_generator"
    const val STUDY = "study/{deckId}"
    const val EXAM = "exam/{deckId}"
    const val PRODUCT = "product/{productId}"
    const val PURCHASE_SUCCESS = "purchase_success/{productId}/{orderId}"
    const val UPLOAD_SELL = "upload_sell"
    const val MY_LISTINGS = "my_listings"
    const val PREMIUM = "premium"
    const val SETTINGS = "settings"
    const val EDIT_PROFILE = "edit_profile"
    const val PAYMENT_METHODS = "payment_methods"
    const val WITHDRAW = "withdraw"
    const val BUG_REPORT = "bug_report"
    const val ADMIN = "admin"

    fun study(deckId: String): String = "study/$deckId"
    fun exam(deckId: String = "default"): String = "exam/${deckId.ifBlank { "default" }}"
    fun product(productId: String): String = "product/$productId"
    fun purchaseSuccess(productId: String, orderId: String): String =
        "purchase_success/$productId/${orderId.ifBlank { "pending" }}"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize App Check synchronously before any Firebase.ai or auth/firestore calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        setContent {
            val viewModel: RczViewModel = viewModel(factory = RczViewModel.factory(applicationContext))
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val credentialManager = remember { CredentialManager.create(this) }
            val appScope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                AuthManager.attemptAutoSignIn(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    scope = appScope,
                    onAuthSuccess = { /* FirebaseAuth.AuthStateListener in ViewModel attaches listeners */ },
                    onUnauthenticated = { /* Free features remain available without login */ },
                )
            }

            LaunchedEffect(state.settings.isDarkTheme) {
                val style = if (state.settings.isDarkTheme) {
                    SystemBarStyle.dark(DarkSurface.toArgb())
                } else {
                    SystemBarStyle.light(LightSurface.toArgb(), DarkSurface.toArgb())
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
            }

            val fontMultiplier = when (state.settings.fontSizeStep) {
                1 -> 0.92f
                3 -> 1.12f
                else -> 1f
            }

            RczTheme(
                darkTheme = state.settings.isDarkTheme,
                fontScaleMultiplier = fontMultiplier,
            ) {
                RczNavRoot(
                    state = state,
                    viewModel = viewModel,
                    credentialManager = credentialManager,
                )
            }
        }
    }
}

@Composable
private fun RczNavRoot(
    state: RczUiState,
    viewModel: RczViewModel,
    credentialManager: CredentialManager,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableStateOf(MainTab.HOME) }

    val globalBannerMessage = state.errorMessage ?: state.statusMessage
    val isBannerError = state.errorMessage != null

    LaunchedEffect(globalBannerMessage) {
        if (globalBannerMessage != null) {
            delay(3000)
            viewModel.clearStatusMessages()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = RczRoutes.SPLASH,
            modifier = Modifier.fillMaxSize(),
        ) {
            composable(RczRoutes.SPLASH) {
                SplashScreen(
                    onNavigateToHome = {
                        activeTab = MainTab.HOME
                        navController.navigate(RczRoutes.MAIN) {
                            popUpTo(RczRoutes.SPLASH) { inclusive = true }
                        }
                    },
                    onNavigateToOnboarding = {
                        navController.navigate(RczRoutes.ONBOARDING) {
                            popUpTo(RczRoutes.SPLASH) { inclusive = true }
                        }
                    },
                )
            }

            composable(RczRoutes.ONBOARDING) {
                OnboardingScreen(
                    isDark = state.settings.isDarkTheme,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onFinish = {
                        navController.navigate(RczRoutes.LOGIN) {
                            popUpTo(RczRoutes.ONBOARDING) { inclusive = true }
                        }
                    },
                )
            }

            composable(RczRoutes.LOGIN) {
                LoginRegisterScreen(
                    isDark = state.settings.isDarkTheme,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onCheckUserExists = { uid -> viewModel.checkUserDocumentExists(uid) },
                    onCreateRegisteredUser = { uid, name, email ->
                        viewModel.createRegisteredUserProfile(uid, name, email)
                    },
                    onNavigateToHome = {
                        activeTab = MainTab.HOME
                        navController.navigate(RczRoutes.MAIN) {
                            popUpTo(RczRoutes.LOGIN) { inclusive = true }
                        }
                    },
                    onNavigateToChoosePlan = {
                        navController.navigate(RczRoutes.PLAN_SELECTION) {
                            popUpTo(RczRoutes.LOGIN) { inclusive = true }
                        }
                    },
                    onContinueAsGuest = {
                        activeTab = MainTab.HOME
                        navController.navigate(RczRoutes.MAIN) {
                            popUpTo(RczRoutes.LOGIN) { inclusive = true }
                        }
                    },
                )
            }

            composable(RczRoutes.PLAN_SELECTION) {
                PlanSelectionScreen(
                    isDark = state.settings.isDarkTheme,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onChooseFree = {
                        if (state.isSignedIn) {
                            viewModel.setPremium(false)
                        }
                        activeTab = MainTab.HOME
                        navController.navigate(RczRoutes.MAIN) {
                            popUpTo(RczRoutes.PLAN_SELECTION) { inclusive = true }
                        }
                    },
                    onChoosePremium = {
                        navController.navigate(RczRoutes.PREMIUM)
                    },
                    onSkip = {
                        activeTab = MainTab.HOME
                        navController.navigate(RczRoutes.MAIN) {
                            popUpTo(RczRoutes.PLAN_SELECTION) { inclusive = true }
                        }
                    },
                )
            }

            composable(RczRoutes.MAIN) {
                RczMainShell(
                    state = state,
                    activeTab = activeTab,
                    onSelectTab = { activeTab = it },
                    onToggleTheme = { viewModel.toggleTheme() },
                    onOpenDeckStudy = { deckId -> navController.navigate(RczRoutes.study(deckId)) },
                    onOpenExamMode = { deckId ->
                        if (state.profile.isPremium) {
                            navController.navigate(RczRoutes.exam(deckId))
                        } else {
                            viewModel.reportStatus("ميزة Premium")
                            navController.navigate(RczRoutes.PREMIUM)
                        }
                    },
                    onOpenCreateDeck = { navController.navigate(RczRoutes.CREATE_DECK) },
                    onOpenAiGenerator = { navController.navigate(RczRoutes.AI_GENERATOR) },
                    onOpenProduct = { productId -> navController.navigate(RczRoutes.product(productId)) },
                    onOpenUploadSell = { navController.navigate(RczRoutes.UPLOAD_SELL) },
                    onOpenMyListings = { navController.navigate(RczRoutes.MY_LISTINGS) },
                    onOpenPremium = { navController.navigate(RczRoutes.PREMIUM) },
                    onRequirePremium = { message ->
                        viewModel.reportStatus(message)
                        navController.navigate(RczRoutes.PREMIUM)
                    },
                    onOpenSettings = { navController.navigate(RczRoutes.SETTINGS) },
                    onOpenAdmin = { navController.navigate(RczRoutes.ADMIN) },
                    onGoogleSignIn = {
                        AuthManager.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = { viewModel.reportStatus("تم تسجيل الدخول بنجاح") },
                            onAuthError = { msg -> viewModel.reportError(msg) },
                        )
                    },
                    onLogout = {
                        viewModel.signOut(credentialManager) {
                            navController.navigate(RczRoutes.SPLASH) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    viewModel = viewModel,
                )
            }

            composable(RczRoutes.CREATE_DECK) {
                CreateDeckScreen(
                    isDarkTheme = state.settings.isDarkTheme,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onBack = { navController.popBackStack() },
                    onSaveDeck = { title, subject, accent, cards ->
                        viewModel.createManualDeck(title, subject, accent, cards) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable(RczRoutes.AI_GENERATOR) {
                AIGeneratorScreen(
                    isDarkTheme = state.settings.isDarkTheme,
                    isGenerating = state.aiGeneratingDeck,
                    onToggleTheme = { viewModel.toggleTheme() },
                    onBack = { navController.popBackStack() },
                    onGenerateDeck = { topic, subject, notes, count ->
                        viewModel.generateAiDeck(topic, subject, notes, count) {
                            navController.popBackStack()
                        }
                    },
                )
            }

            composable(
                route = RczRoutes.STUDY,
                arguments = listOf(navArgument("deckId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val deckId = backStackEntry.arguments?.getString("deckId") ?: ""
                val deck = state.decks.find { it.id == deckId } ?: state.decks.firstOrNull()
                if (deckId.isNotEmpty() || deck != null) {
                    val resolvedDeckId = deckId.ifEmpty { deck?.id.orEmpty() }
                    val remoteCards = if (state.activeStudyDeckId == resolvedDeckId) {
                        state.activeStudyCards
                    } else {
                        emptyList()
                    }
                    FlashcardStudyScreen(
                        deckId = resolvedDeckId,
                        deck = deck,
                        remoteCards = remoteCards,
                        isDark = state.settings.isDarkTheme,
                        onLoadDeckCards = { id -> viewModel.loadStudyCards(id) },
                        onToggleTheme = { viewModel.toggleTheme() },
                        onRateCard = { card, rating -> viewModel.recordStudyCardRated(resolvedDeckId, card, rating) },
                        onSessionCompleted = { title, count, accuracy, rated ->
                            viewModel.completeStudySession(title, count, accuracy, rated)
                        },
                        onBack = { navController.popBackStack() },
                    )
                } else {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                }
            }

            composable(
                route = RczRoutes.EXAM,
                arguments = listOf(navArgument("deckId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val deckId = backStackEntry.arguments?.getString("deckId") ?: "default"
                if (!state.profile.isPremium) {
                    PremiumSubscriptionScreen(
                        isSignedIn = state.isSignedIn,
                        firebaseUid = state.firebaseUid,
                        isAlreadyPremium = state.profile.isPremium,
                        initialBillingCycle = state.profile.billingCycle,
                        onClose = { navController.popBackStack() },
                        onActivatePremium = { billingCycle, onSaved ->
                            viewModel.setPremium(true, billingCycle) { success ->
                                onSaved(success)
                            }
                        },
                        onNavigateHome = {
                            activeTab = MainTab.HOME
                            navController.navigate(RczRoutes.MAIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        },
                    )
                } else {
                    LaunchedEffect(deckId) {
                        if (deckId != "default") {
                            viewModel.loadStudyCards(deckId)
                        }
                    }
                    val examQuestions = remember(deckId, state.decks, state.activeStudyCards, state.examQuestions) {
                        viewModel.examQuestionsForDeck(deckId)
                    }
                    ExamModeScreen(
                        deckId = deckId,
                        questions = examQuestions,
                        onCompleteExam = { correct, wrong, scorePercent, elapsedSeconds ->
                            viewModel.completeExam(deckId, correct, wrong, scorePercent, elapsedSeconds)
                        },
                        onExit = { navController.popBackStack() },
                    )
                }
            }

            composable(
                route = RczRoutes.PRODUCT,
                arguments = listOf(navArgument("productId") { type = NavType.StringType }),
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId").orEmpty()
                val product = state.activeProductDetail?.takeIf { it.id == productId }
                    ?: state.products.find { it.id == productId }
                    ?: state.featuredProducts.find { it.id == productId }
                ProductDetailScreen(
                    productId = productId,
                    product = product,
                    seller = state.activeProductSeller?.takeIf { it.uid == product?.sellerId },
                    isLoading = state.isProductDetailLoading,
                    purchaseInProgress = state.purchaseInProgress,
                    isDarkTheme = state.settings.isDarkTheme,
                    onLoadProduct = { id -> viewModel.loadProductDetail(id) },
                    onBack = { navController.popBackStack() },
                    onToggleTheme = { viewModel.toggleTheme() },
                    onToggleBookmark = { id -> viewModel.toggleBookmark(id) },
                    onPurchase = { id ->
                        viewModel.purchaseProduct(id) { orderId ->
                            navController.navigate(RczRoutes.purchaseSuccess(id, orderId))
                        }
                    },
                    onOpenDecks = {
                        activeTab = MainTab.DECKS
                        navController.popBackStack(RczRoutes.MAIN, inclusive = false)
                    },
                )
            }

            composable(
                route = RczRoutes.PURCHASE_SUCCESS,
                arguments = listOf(
                    navArgument("productId") { type = NavType.StringType },
                    navArgument("orderId") { type = NavType.StringType },
                ),
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getString("productId").orEmpty()
                val orderId = backStackEntry.arguments?.getString("orderId").orEmpty()
                val product = state.activeProductDetail?.takeIf { it.id == productId }
                    ?: state.products.find { it.id == productId }
                    ?: state.featuredProducts.find { it.id == productId }
                PurchaseSuccessScreen(
                    productId = productId,
                    orderId = orderId,
                    product = product,
                    onOpenDecks = {
                        activeTab = MainTab.DECKS
                        navController.popBackStack(RczRoutes.MAIN, inclusive = false)
                    },
                    onBackToMarketplace = {
                        activeTab = MainTab.MARKETPLACE
                        navController.popBackStack(RczRoutes.MAIN, inclusive = false)
                    },
                )
            }

            composable(RczRoutes.UPLOAD_SELL) {
                UploadSellScreen(
                    isSignedIn = state.isSignedIn,
                    isDarkTheme = state.settings.isDarkTheme,
                    uploadCoverUrl = state.uploadCoverUrl,
                    uploadFileUrl = state.uploadFileUrl,
                    uploadCoverProgress = state.uploadCoverProgress,
                    uploadFileProgress = state.uploadFileProgress,
                    isUploadingCover = state.isUploadingCover,
                    isUploadingFile = state.isUploadingFile,
                    isSubmittingUpload = state.isSubmittingUpload,
                    uploadErrorMessage = state.uploadErrorMessage,
                    onResetUploadState = { viewModel.resetMarketplaceUploadState() },
                    onUploadCover = { uri -> viewModel.uploadMarketplaceCover(uri) },
                    onUploadFile = { uri, fileName -> viewModel.uploadMarketplaceFile(uri, fileName) },
                    onBack = { navController.popBackStack() },
                    onBackToMarketplace = {
                        activeTab = MainTab.MARKETPLACE
                        navController.popBackStack(RczRoutes.MAIN, inclusive = false)
                    },
                    onToggleTheme = { viewModel.toggleTheme() },
                    onSubmitUpload = { title, subject, desc, price, fileName, coverUrl, fileUrl, onSuccess ->
                        viewModel.submitMarketplaceUpload(
                            title = title,
                            subject = subject,
                            description = desc,
                            priceEgp = price,
                            fileName = fileName,
                            coverUrl = coverUrl,
                            fileUrl = fileUrl,
                            onSuccess = onSuccess,
                        )
                    },
                )
            }

            composable(RczRoutes.MY_LISTINGS) {
                MyListingsScreen(
                    isDarkTheme = state.settings.isDarkTheme,
                    listings = state.myListings,
                    deletingListingId = state.deletingListingId,
                    onBack = { navController.popBackStack() },
                    onToggleTheme = { viewModel.toggleTheme() },
                    onOpenUploadSell = { navController.navigate(RczRoutes.UPLOAD_SELL) },
                    onOpenProduct = { productId -> navController.navigate(RczRoutes.product(productId)) },
                    onDeleteListing = { productId -> viewModel.deleteMyListing(productId) },
                )
            }

            composable(RczRoutes.PREMIUM) {
                PremiumSubscriptionScreen(
                    isSignedIn = state.isSignedIn,
                    firebaseUid = state.firebaseUid,
                    isAlreadyPremium = state.profile.isPremium,
                    initialBillingCycle = state.profile.billingCycle,
                    onClose = {
                        if (!navController.popBackStack()) {
                            activeTab = MainTab.HOME
                            navController.navigate(RczRoutes.MAIN) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onActivatePremium = { billingCycle, onSaved ->
                        viewModel.setPremium(true, billingCycle) { success ->
                            onSaved(success)
                        }
                    },
                    onNavigateHome = {
                        activeTab = MainTab.HOME
                        navController.navigate(RczRoutes.MAIN) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                )
            }

            composable(RczRoutes.SETTINGS) {
                SettingsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onToggleTheme = { viewModel.toggleTheme() },
                    onFontSizeChange = { viewModel.setFontSizeStep(it) },
                    onDailyReminderChange = { viewModel.setDailyReminder(it) },
                    onReminderTimeChange = { viewModel.setReminderTime(it) },
                    onCompetitionAlertsChange = { viewModel.setCompetitionAlerts(it) },
                    onMarketplaceUpdatesChange = { viewModel.setMarketplaceUpdates(it) },
                    onCardsPerSessionChange = { viewModel.setCardsPerSession(it) },
                    onSoundOnRatingChange = { viewModel.setSoundOnRating(it) },
                    onOpenEditProfile = { navController.navigate(RczRoutes.EDIT_PROFILE) },
                    onSendPasswordReset = { onResult -> viewModel.sendPasswordReset(onResult) },
                    onOpenPaymentMethods = { navController.navigate(RczRoutes.PAYMENT_METHODS) },
                    onOpenWithdraw = { navController.navigate(RczRoutes.WITHDRAW) },
                    onOpenBugReport = { navController.navigate(RczRoutes.BUG_REPORT) },
                    onOpenAdminPanel = { navController.navigate(RczRoutes.ADMIN) },
                    onAccountDeleted = {
                        viewModel.deleteAccountAndSignOut(credentialManager) {
                            navController.navigate(RczRoutes.ONBOARDING) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                )
            }

            composable(RczRoutes.EDIT_PROFILE) {
                EditProfileScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSaveName = { viewModel.updateProfileName(it) },
                    onUploadAvatar = { uri -> viewModel.uploadProfileAvatar(uri) },
                )
            }

            composable(RczRoutes.PAYMENT_METHODS) {
                PaymentMethodsScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onAddMethod = { type, label, account, holder, isDefault, onDone ->
                        viewModel.addPaymentMethod(type, label, account, holder, isDefault, onDone)
                    },
                    onDeleteMethod = { id -> viewModel.deletePaymentMethod(id) },
                )
            }

            composable(RczRoutes.WITHDRAW) {
                WithdrawScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onManagePaymentMethods = { navController.navigate(RczRoutes.PAYMENT_METHODS) },
                    onSubmitWithdrawal = { amount, method, onDone ->
                        viewModel.requestWithdrawal(amount, method, onDone)
                    },
                )
            }

            composable(RczRoutes.BUG_REPORT) {
                BugReportScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onSubmitReport = { category, title, description, includeDeviceInfo, deviceInfo, onDone ->
                        viewModel.submitBugReport(category, title, description, includeDeviceInfo, deviceInfo, onDone)
                    },
                )
            }

            composable(RczRoutes.ADMIN) {
                AdminReviewPanelScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onToggleTheme = { viewModel.toggleTheme() },
                    onOpenSettings = { navController.navigate(RczRoutes.SETTINGS) },
                    onApproveSubmission = { id -> viewModel.approveSubmission(id) },
                    onRejectSubmission = { id, reason -> viewModel.rejectSubmission(id, reason) },
                )
            }
        }

        RczToastBanner(
            message = globalBannerMessage,
            accentColor = if (isBannerError) DangerRed else SuccessGreen,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 12.dp),
        )
    }
}

@Composable
private fun RczMainShell(
    state: RczUiState,
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenDeckStudy: (String) -> Unit,
    onOpenExamMode: (String) -> Unit,
    onOpenCreateDeck: () -> Unit,
    onOpenAiGenerator: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenUploadSell: () -> Unit,
    onOpenMyListings: () -> Unit,
    onOpenPremium: () -> Unit,
    onRequirePremium: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onLogout: () -> Unit,
    viewModel: RczViewModel,
) {
    val colors = LocalRczColors.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 720.dp

        if (useRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                NavigationRail(
                    containerColor = colors.surface,
                ) {
                    Spacer(modifier = Modifier.height(12.dp))
                    MainTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = colors.brandBlue,
                                selectedTextColor = colors.brandBlue,
                                unselectedIconColor = colors.onSurfaceMuted,
                                unselectedTextColor = colors.onSurfaceMuted,
                                indicatorColor = colors.brandBlue.copy(alpha = 0.14f),
                            ),
                            modifier = Modifier.testTag("rail_${tab.route}"),
                        )
                    }
                }
                VerticalDivider(thickness = 1.dp, color = colors.border)
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    MainTabContent(
                        activeTab = activeTab,
                        state = state,
                        onSelectTab = onSelectTab,
                        onToggleTheme = onToggleTheme,
                        onOpenDeckStudy = onOpenDeckStudy,
                        onOpenExamMode = onOpenExamMode,
                        onOpenCreateDeck = onOpenCreateDeck,
                        onOpenAiGenerator = onOpenAiGenerator,
                        onOpenProduct = onOpenProduct,
                        onOpenUploadSell = onOpenUploadSell,
                        onOpenMyListings = onOpenMyListings,
                        onOpenPremium = onOpenPremium,
                        onRequirePremium = onRequirePremium,
                        onOpenSettings = onOpenSettings,
                        onOpenAdmin = onOpenAdmin,
                        onGoogleSignIn = onGoogleSignIn,
                        onLogout = onLogout,
                        viewModel = viewModel,
                    )
                }
            }
        } else {
            Scaffold(
                containerColor = colors.surface,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    RczBottomNavBar(
                        currentTab = activeTab,
                        onSelectTab = onSelectTab,
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    MainTabContent(
                        activeTab = activeTab,
                        state = state,
                        onSelectTab = onSelectTab,
                        onToggleTheme = onToggleTheme,
                        onOpenDeckStudy = onOpenDeckStudy,
                        onOpenExamMode = onOpenExamMode,
                        onOpenCreateDeck = onOpenCreateDeck,
                        onOpenAiGenerator = onOpenAiGenerator,
                        onOpenProduct = onOpenProduct,
                        onOpenUploadSell = onOpenUploadSell,
                        onOpenMyListings = onOpenMyListings,
                        onOpenPremium = onOpenPremium,
                        onRequirePremium = onRequirePremium,
                        onOpenSettings = onOpenSettings,
                        onOpenAdmin = onOpenAdmin,
                        onGoogleSignIn = onGoogleSignIn,
                        onLogout = onLogout,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    activeTab: MainTab,
    state: RczUiState,
    onSelectTab: (MainTab) -> Unit,
    onToggleTheme: () -> Unit,
    onOpenDeckStudy: (String) -> Unit,
    onOpenExamMode: (String) -> Unit,
    onOpenCreateDeck: () -> Unit,
    onOpenAiGenerator: () -> Unit,
    onOpenProduct: (String) -> Unit,
    onOpenUploadSell: () -> Unit,
    onOpenMyListings: () -> Unit,
    onOpenPremium: () -> Unit,
    onRequirePremium: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAdmin: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onLogout: () -> Unit,
    viewModel: RczViewModel,
) {
    when (activeTab) {
        MainTab.HOME -> HomeDashboardScreen(
            state = state,
            onToggleTheme = onToggleTheme,
            onOpenDeckStudy = onOpenDeckStudy,
            onOpenExamMode = onOpenExamMode,
            onOpenCompete = { onSelectTab(MainTab.COMPETE) },
            onOpenProduct = onOpenProduct,
            onClearNotifications = { viewModel.clearAllNotifications() },
        )
        MainTab.DECKS -> MyDecksScreen(
            state = state,
            onToggleTheme = onToggleTheme,
            onOpenDeckStudy = onOpenDeckStudy,
            onOpenExamMode = onOpenExamMode,
            onOpenCreateDeck = onOpenCreateDeck,
            onOpenAiGenerator = onOpenAiGenerator,
            onRenameDeck = { deckId, newTitle -> viewModel.renameDeck(deckId, newTitle) },
            onDeleteDeck = { deckId -> viewModel.deleteDeck(deckId) },
            onOpenPremium = onOpenPremium,
            onRequirePremium = onRequirePremium,
        )
        MainTab.MARKETPLACE -> MarketplaceScreen(
            state = state,
            onToggleTheme = onToggleTheme,
            onSelectCategory = { category -> viewModel.selectMarketplaceCategory(category) },
            onLoadMoreProducts = { viewModel.loadMoreMarketplaceProducts() },
            onOpenProduct = onOpenProduct,
            onOpenUploadSell = onOpenUploadSell,
        )
        MainTab.COMPETE -> CompetitionsScreen(
            state = state,
            onToggleTheme = onToggleTheme,
            onOpenPremium = onOpenPremium,
            onJoinTournament = { id -> viewModel.joinTournament(id) },
            onCreateBattle = { deckId, friend, duration ->
                viewModel.startBattleChallenge(deckId, friend, duration)
            },
            onOpenExamMode = onOpenExamMode,
        )
        MainTab.PROFILE -> ProfileScreen(
            state = state,
            onToggleTheme = onToggleTheme,
            onGoogleSignIn = onGoogleSignIn,
            onUpdateName = { viewModel.updateProfileName(it) },
            onUploadAvatar = { uri -> viewModel.uploadProfileAvatar(uri) },
            onOpenMyListings = onOpenMyListings,
            onOpenSettings = onOpenSettings,
            onOpenPremium = onOpenPremium,
            onOpenAdmin = onOpenAdmin,
            onLogout = onLogout,
        )
    }
}
