package com.example.ui.state

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.RczSeedData
import com.example.data.SettingsPreferences
import com.example.firebase.AuthManager
import com.example.firebase.RczAiRepository
import com.example.firebase.RczFirebaseRepository
import com.example.model.AchievementBadge
import com.example.model.ActivityEvent
import com.example.model.AdminBugReportItem
import com.example.model.AdminOrderSummary
import com.example.model.AdminReportItem
import com.example.model.AdminSubmission
import com.example.model.AdminUserSummary
import com.example.model.AdminWithdrawalItem
import com.example.model.AppGlobalConfig
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.Deck
import com.example.model.DeckAccent
import com.example.model.ExamQuestion
import com.example.model.Flashcard
import com.example.model.FriendProfile
import com.example.model.FriendStreak
import com.example.model.LeaderboardEntry
import com.example.model.MarketplaceProduct
import com.example.model.PayoutMethod
import com.example.model.QuizBattle
import com.example.model.SellerBadge
import com.example.model.SellerPublicProfile
import com.example.model.StarterCard
import com.example.model.SubmissionStatus
import com.example.model.Tournament
import com.example.model.UpcomingCompetition
import com.example.model.UserProfile
import com.example.model.WithdrawalRecord
import com.example.notifications.StudyReminderScheduler
import com.example.ui.i18n.RczStrings
import com.example.ui.i18n.stringsForLanguage
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

data class RczUiState(
    val isSignedIn: Boolean = false,
    val isSuspended: Boolean = false,
    val firebaseUid: String? = null,
    val isAdmin: Boolean = false,
    val aiGeneratingDeck: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val profile: UserProfile = UserProfile(),
    val settings: AppSettings = AppSettings(),
    val appConfig: AppGlobalConfig = AppGlobalConfig(),
    val starterCards: List<StarterCard> = emptyList(),
    val decks: List<Deck> = emptyList(),
    val products: List<MarketplaceProduct> = emptyList(),
    val featuredProducts: List<MarketplaceProduct> = emptyList(),
    val selectedMarketplaceCategory: String = "الكل",
    val isLoadingMoreProducts: Boolean = false,
    val hasMoreMarketplaceProducts: Boolean = false,
    val leaderboard: List<LeaderboardEntry> = emptyList(),
    val friends: List<FriendProfile> = emptyList(),
    val friendStreaks: List<FriendStreak> = emptyList(),
    val activeBattles: List<QuizBattle> = emptyList(),
    val tournaments: List<Tournament> = emptyList(),
    val upcomingCompetition: UpcomingCompetition? = null,
    val badges: List<AchievementBadge> = RczSeedData.badges,
    val activities: List<ActivityEvent> = emptyList(),
    val adminSubmissions: List<AdminSubmission> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val examQuestions: List<ExamQuestion> = emptyList(),
    val activeStudyDeckId: String? = null,
    val activeStudyCards: List<Flashcard> = emptyList(),
    val activeProductDetail: MarketplaceProduct? = null,
    val activeProductSeller: SellerPublicProfile? = null,
    val isProductDetailLoading: Boolean = false,
    val purchaseInProgress: Boolean = false,
    val lastPurchasedOrderId: String? = null,
    val uploadCoverUrl: String? = null,
    val uploadFileUrl: String? = null,
    val uploadCoverProgress: Float = 0f,
    val uploadFileProgress: Float = 0f,
    val isUploadingCover: Boolean = false,
    val isUploadingFile: Boolean = false,
    val isSubmittingUpload: Boolean = false,
    val uploadErrorMessage: String? = null,
    val pendingQueueCount: Int = 0,
    val rejectedQueueCount: Int = 0,
    val myListings: List<AdminSubmission> = emptyList(),
    val isUploadingAvatar: Boolean = false,
    val deletingListingId: String? = null,
    val paymentMethods: List<PayoutMethod> = emptyList(),
    val withdrawals: List<WithdrawalRecord> = emptyList(),
    val isSubmittingSupport: Boolean = false,
    // Admin Control Center live collections
    val adminUsers: List<AdminUserSummary> = emptyList(),
    val adminWithdrawals: List<AdminWithdrawalItem> = emptyList(),
    val adminBugReports: List<AdminBugReportItem> = emptyList(),
    val adminReports: List<AdminReportItem> = emptyList(),
    val adminOrders: List<AdminOrderSummary> = emptyList(),
    val isSavingConfig: Boolean = false,
    val isUploadingBrandImage: Boolean = false,
)

enum class ActiveDataScope {
    AUTH_ONLY,
    HOME,
    DECKS,
    MARKETPLACE,
    COMPETE,
    PROFILE,
    MY_LISTINGS,
    PAYOUTS,
    ADMIN,
}

class RczViewModel(
    private val appContext: Context,
    private val firebaseRepo: RczFirebaseRepository,
    private val aiRepo: RczAiRepository,
    private val prefs: SettingsPreferences,
    private val auth: FirebaseAuth = Firebase.auth,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RczUiState())
    val uiState: StateFlow<RczUiState> = _uiState.asStateFlow()

    private var userListenersJob: Job? = null
    private var scopeListenersJob: Job? = null
    private var adminListenersJob: Job? = null
    private var studyCardsListenerJob: Job? = null
    private var submissionsListenerJob: Job? = null
    private var marketplaceSubjectJob: Job? = null
    private var marketplacePageJob: Job? = null
    private var productDetailJob: Job? = null
    private var appConfigListenerJob: Job? = null
    private var lastObservedUid: String? = null
    private var activeScope: ActiveDataScope = ActiveDataScope.AUTH_ONLY
    private var currentAdminStatus: Boolean = false

    private var remoteProducts: List<MarketplaceProduct> = emptyList()
    private var remoteFeaturedProducts: List<MarketplaceProduct> = emptyList()
    private var pagedRemoteProducts: List<MarketplaceProduct> = emptyList()
    private var lastMarketplaceSnapshot: DocumentSnapshot? = null
    private var remoteTournaments: List<Tournament> = emptyList()
    private var bookmarkedIds: Set<String> = emptySet()
    private var purchasedIds: Set<String> = emptySet()
    private var joinedTournamentIds: Set<String> = emptySet()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        handleAuthStateChanged(firebaseAuth.currentUser)
    }

    init {
        viewModelScope.launch {
            prefs.settingsFlow.collect { savedSettings ->
                _uiState.update { it.copy(settings = savedSettings) }
            }
        }
        appConfigListenerJob = viewModelScope.launch {
            firebaseRepo.observeAppConfig()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "AppConfig listener skipped: ${e.message}")
                }
                .collect { config ->
                    _uiState.update { it.copy(appConfig = config) }
                }
        }
        handleAuthStateChanged(auth.currentUser)
        auth.addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authStateListener)
        appConfigListenerJob?.cancel()
        submissionsListenerJob?.cancel()
        adminListenersJob?.cancel()
        studyCardsListenerJob?.cancel()
        marketplaceSubjectJob?.cancel()
        marketplacePageJob?.cancel()
        productDetailJob?.cancel()
        userListenersJob?.cancel()
        scopeListenersJob?.cancel()
        super.onCleared()
    }

    private fun s(): RczStrings = stringsForLanguage(_uiState.value.settings.languageCode)

    fun clearSuspendedState() {
        _uiState.update { it.copy(isSuspended = false) }
    }

    fun loadStudyCards(deckId: String) {
        studyCardsListenerJob?.cancel()
        val uid = auth.currentUser?.uid
        val localCards = _uiState.value.decks
            .find { it.id == deckId }
            ?.cards
            ?.sortedBy { it.dueDateMillis }
            .orEmpty()
        _uiState.update {
            it.copy(
                activeStudyDeckId = deckId,
                activeStudyCards = localCards,
            )
        }
        if (uid == null) return
        studyCardsListenerJob = viewModelScope.launch {
            firebaseRepo.observeCardsForDeck(uid, deckId)
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Study cards listener warning: ${e.message}")
                }
                .collect { remoteCards ->
                    if (remoteCards.isNotEmpty()) {
                        _uiState.update {
                            it.copy(
                                activeStudyDeckId = deckId,
                                activeStudyCards = remoteCards,
                            )
                        }
                    }
                }
        }
    }

    fun clearStatusMessages() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun reportError(message: String) {
        _uiState.update { it.copy(errorMessage = message) }
    }

    fun reportStatus(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun setActiveDataScope(scope: ActiveDataScope) {
        if (scope == activeScope && (scope == ActiveDataScope.AUTH_ONLY || scopeListenersJob?.isActive == true)) {
            return
        }
        activeScope = scope
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            cancelScopedJobs()
            return
        }
        attachScopeListeners(uid = uid, isAdmin = currentAdminStatus, scope = scope)
    }

    private fun cancelScopedJobs() {
        scopeListenersJob?.cancel()
        marketplaceSubjectJob?.cancel()
        marketplacePageJob?.cancel()
        adminListenersJob?.cancel()
        submissionsListenerJob?.cancel()
    }

    private fun attachScopeListeners(
        uid: String,
        isAdmin: Boolean,
        scope: ActiveDataScope,
    ) {
        cancelScopedJobs()
        if (scope == ActiveDataScope.AUTH_ONLY) return

        scopeListenersJob = viewModelScope.launch {
            when (scope) {
                ActiveDataScope.HOME -> {
                    launch { observeUserDecksStream(uid) }
                    launch { observeStarterCardsStream() }
                    launch { observeFeaturedProductsStream() }
                    launch { observeUpcomingCompetitionStream() }
                }
                ActiveDataScope.DECKS -> {
                    launch { observeUserDecksStream(uid) }
                    launch { observeStarterCardsStream() }
                }
                ActiveDataScope.MARKETPLACE -> {
                    launch { observeFeaturedProductsStream() }
                    launch {
                        selectMarketplaceCategory(_uiState.value.selectedMarketplaceCategory)
                    }
                }
                ActiveDataScope.COMPETE -> {
                    launch { observeTournamentsStream() }
                    launch { observeLeaderboardStream(uid) }
                    launch { observeFriendsStream(uid) }
                    launch { observeBattlesStream(uid) }
                    launch { observeUserDecksStream(uid) }
                }
                ActiveDataScope.PROFILE -> {
                    launch { observeUserBadgesStream(uid) }
                    launch { observeSellerBadgeStream(uid) }
                    launch { observeUserActivitiesStream(uid) }
                    launch { observeMyListingsStream(uid) }
                }
                ActiveDataScope.MY_LISTINGS -> {
                    launch { observeMyListingsStream(uid) }
                }
                ActiveDataScope.PAYOUTS -> {
                    launch { observePaymentMethodsStream(uid) }
                    launch { observeWithdrawalsStream(uid) }
                }
                ActiveDataScope.ADMIN -> {
                    if (isAdmin) {
                        startSubmissionsListener(uid, true)
                        startAdminListeners()
                        launch { observeFeaturedProductsStream() }
                        launch { selectMarketplaceCategory("الكل") }
                        launch { observeStarterCardsStream() }
                        launch { observeTournamentsStream() }
                    }
                }
                ActiveDataScope.AUTH_ONLY -> Unit
            }
        }
    }

    private suspend fun observeFeaturedProductsStream() {
        firebaseRepo.observeFeaturedProducts()
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Featured products listener skipped: ${e.message}")
            }
            .collect { featured ->
                remoteFeaturedProducts = featured
                refreshMergedCatalog()
            }
    }

    private suspend fun observeTournamentsStream() {
        firebaseRepo.observeTournaments()
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Public tournaments listener skipped: ${e.message}")
            }
            .collect { tours ->
                remoteTournaments = tours
                refreshMergedTournaments()
            }
    }

    private suspend fun observeLeaderboardStream(uid: String) {
        firebaseRepo.observeDailyLeaderboard(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "DailyStats leaderboard listener skipped: ${e.message}")
            }
            .collect { entries ->
                val merged = buildMergedLeaderboard(entries, auth.currentUser?.uid)
                _uiState.update { it.copy(leaderboard = merged) }
            }
    }

    private suspend fun observeUpcomingCompetitionStream() {
        firebaseRepo.observeNextUpcomingCompetition()
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Upcoming competition listener skipped: ${e.message}")
            }
            .collect { comp ->
                _uiState.update { it.copy(upcomingCompetition = comp) }
            }
    }

    private suspend fun observeStarterCardsStream() {
        firebaseRepo.observeStarterCards()
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Starter cards listener skipped: ${e.message}")
            }
            .collect { cards ->
                _uiState.update { it.copy(starterCards = cards) }
            }
    }

    private suspend fun observeUserDecksStream(uid: String) {
        firebaseRepo.observeUserDecks(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "User decks listener stopped: ${e.message}")
            }
            .collect { remoteDecks ->
                _uiState.update { it.copy(decks = remoteDecks) }
            }
    }

    private suspend fun observeUserActivitiesStream(uid: String) {
        firebaseRepo.observeUserActivities(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "User activities listener stopped: ${e.message}")
            }
            .collect { remoteActivities ->
                _uiState.update { it.copy(activities = remoteActivities) }
            }
    }

    private suspend fun observeUserBadgesStream(uid: String) {
        firebaseRepo.observeUserBadges(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "User badges listener stopped: ${e.message}")
            }
            .collect { remoteBadges ->
                _uiState.update { it.copy(badges = remoteBadges) }
            }
    }

    private suspend fun observeSellerBadgeStream(uid: String) {
        firebaseRepo.observeSellerBadge(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Seller badge listener stopped: ${e.message}")
            }
            .collect { badge ->
                _uiState.update { cur ->
                    cur.copy(profile = cur.profile.copy(sellerBadge = badge))
                }
            }
    }

    private suspend fun observeMyListingsStream(uid: String) {
        firebaseRepo.observeMySellerListings(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "My seller listings listener stopped: ${e.message}")
            }
            .collect { listings ->
                _uiState.update { it.copy(myListings = listings) }
            }
    }

    private suspend fun observeFriendsStream(uid: String) {
        firebaseRepo.observeFriends(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Friends listener stopped: ${e.message}")
            }
            .collect { remoteFriends ->
                _uiState.update { cur ->
                    val friendEntries = remoteFriends.take(5).map { f ->
                        FriendStreak(
                            name = f.name.split(" ").firstOrNull() ?: f.name,
                            avatarUrl = f.avatarUrl,
                            daysLabel = "${f.streakDays} ${s().daysUnit}",
                        )
                    }
                    cur.copy(
                        friends = remoteFriends,
                        friendStreaks = friendEntries,
                    )
                }
            }
    }

    private suspend fun observeBattlesStream(uid: String) {
        firebaseRepo.observeUserBattles(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Battles listener stopped: ${e.message}")
            }
            .collect { remoteBattles ->
                _uiState.update { it.copy(activeBattles = remoteBattles.distinctBy { b -> b.id }) }
            }
    }

    private suspend fun observePaymentMethodsStream(uid: String) {
        firebaseRepo.observePaymentMethods(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Payment methods listener stopped: ${e.message}")
            }
            .collect { methods ->
                _uiState.update { it.copy(paymentMethods = methods) }
            }
    }

    private suspend fun observeWithdrawalsStream(uid: String) {
        firebaseRepo.observeMyWithdrawals(uid)
            .catch { e ->
                if (e is CancellationException) throw e
                Log.w(TAG, "Withdrawals listener stopped: ${e.message}")
            }
            .collect { list ->
                _uiState.update { it.copy(withdrawals = list) }
            }
    }

    private fun startAdminListeners() {
        if (auth.currentUser == null) return
        adminListenersJob?.cancel()
        adminListenersJob = viewModelScope.launch {
            launch {
                firebaseRepo.observeAllUsers()
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Admin users listener skipped: ${e.message}")
                    }
                    .collect { list ->
                        _uiState.update { it.copy(adminUsers = list) }
                    }
            }
            launch {
                firebaseRepo.observeAllWithdrawals()
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Admin withdrawals listener skipped: ${e.message}")
                    }
                    .collect { list ->
                        _uiState.update { it.copy(adminWithdrawals = list) }
                    }
            }
            launch {
                firebaseRepo.observeAllBugReports()
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Admin bug reports listener skipped: ${e.message}")
                    }
                    .collect { list ->
                        _uiState.update { it.copy(adminBugReports = list) }
                    }
            }
            launch {
                firebaseRepo.observeAdminReports()
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Admin reports listener skipped: ${e.message}")
                    }
                    .collect { list ->
                        _uiState.update { it.copy(adminReports = list) }
                    }
            }
            launch {
                firebaseRepo.observeAllOrders()
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Admin orders listener skipped: ${e.message}")
                    }
                    .collect { list ->
                        _uiState.update { it.copy(adminOrders = list) }
                    }
            }
        }
    }

    private fun handleAuthStateChanged(user: FirebaseUser?) {
        val nextUid = user?.uid
        if (nextUid == lastObservedUid && (nextUid == null || userListenersJob?.isActive == true)) {
            return
        }
        lastObservedUid = nextUid
        cancelScopedJobs()
        userListenersJob?.cancel()

        if (user == null) {
            currentAdminStatus = false
            productDetailJob?.cancel()
            remoteProducts = emptyList()
            remoteFeaturedProducts = emptyList()
            pagedRemoteProducts = emptyList()
            lastMarketplaceSnapshot = null
            remoteTournaments = emptyList()
            bookmarkedIds = emptySet()
            purchasedIds = emptySet()
            joinedTournamentIds = emptySet()
            _uiState.update { state ->
                state.copy(
                    isSignedIn = false,
                    firebaseUid = null,
                    isAdmin = false,
                    aiGeneratingDeck = false,
                    profile = UserProfile(),
                    decks = emptyList(),
                    products = emptyList(),
                    featuredProducts = emptyList(),
                    leaderboard = emptyList(),
                    friends = emptyList(),
                    friendStreaks = emptyList(),
                    activeBattles = emptyList(),
                    tournaments = emptyList(),
                    upcomingCompetition = null,
                    starterCards = emptyList(),
                    activities = emptyList(),
                    badges = RczSeedData.badges,
                    notifications = emptyList(),
                    examQuestions = emptyList(),
                    adminSubmissions = emptyList(),
                    myListings = emptyList(),
                    paymentMethods = emptyList(),
                    withdrawals = emptyList(),
                    adminUsers = emptyList(),
                    adminWithdrawals = emptyList(),
                    adminBugReports = emptyList(),
                    adminReports = emptyList(),
                    adminOrders = emptyList(),
                    isUploadingAvatar = false,
                    deletingListingId = null,
                    isSubmittingSupport = false,
                    pendingQueueCount = 0,
                    rejectedQueueCount = 0,
                )
            }
            return
        }

        val uid = user.uid
        var adminStatus = firebaseRepo.isAdminUser(user)
        currentAdminStatus = adminStatus
        val initialDisplayName = user.displayName?.trim()?.ifBlank { null }
            ?: user.email?.substringBefore("@")?.trim()?.ifBlank { null }
            ?: ""
        val initialFirstName = initialDisplayName.split(" ").firstOrNull()?.ifBlank { null }
            ?: initialDisplayName

        _uiState.update { state ->
            state.copy(
                isSignedIn = true,
                isSuspended = false,
                firebaseUid = uid,
                isAdmin = adminStatus,
                profile = state.profile.copy(
                    firstName = initialFirstName,
                    fullName = initialDisplayName,
                    email = user.email.orEmpty(),
                    avatarUrl = user.photoUrl?.toString().orEmpty(),
                    dailyGoal = state.appConfig.defaultDailyGoal,
                ),
            )
        }

        // Only keep the 2 essential identity listeners globally; tab/route streams attach lazily on navigation.
        userListenersJob = viewModelScope.launch {
            firebaseRepo.ensureUserProfileAndSeedIfNeeded(user, _uiState.value.appConfig)
                .onFailure { err ->
                    Log.w(TAG, "Profile ensure warning: ${err.message}")
                }

            launch {
                firebaseRepo.observeUserProfile(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "User profile listener stopped: ${e.message}")
                    }
                    .collect { snapshot ->
                        if (snapshot != null) {
                            if (snapshot.suspended && !firebaseRepo.isAdminUser(user)) {
                                _uiState.update {
                                    it.copy(
                                        isSuspended = true,
                                        errorMessage = s().userDisabledError,
                                    )
                                }
                                auth.signOut()
                                return@collect
                            }
                            bookmarkedIds = bookmarkedIds + snapshot.bookmarkedProductIds
                            purchasedIds = snapshot.purchasedProductIds
                            joinedTournamentIds = snapshot.joinedCompetitionIds
                            val nextAdmin = firebaseRepo.isAdminUser(user) || snapshot.role == "admin"
                            if (nextAdmin != adminStatus) {
                                adminStatus = nextAdmin
                                currentAdminStatus = nextAdmin
                                if (activeScope == ActiveDataScope.ADMIN) {
                                    attachScopeListeners(uid, adminStatus, ActiveDataScope.ADMIN)
                                }
                            }
                            _uiState.update {
                                it.copy(
                                    profile = snapshot.profile.copy(sellerBadge = it.profile.sellerBadge),
                                    isAdmin = nextAdmin,
                                )
                            }
                            if (remoteProducts.isNotEmpty() || remoteFeaturedProducts.isNotEmpty() || pagedRemoteProducts.isNotEmpty()) {
                                refreshMergedCatalog()
                            }
                            if (remoteTournaments.isNotEmpty()) {
                                refreshMergedTournaments()
                            }
                        }
                    }
            }

            launch {
                firebaseRepo.observeUserBookmarks(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Bookmarks subcollection listener warning: ${e.message}")
                    }
                    .collect { subcollectionIds ->
                        if (subcollectionIds != bookmarkedIds) {
                            bookmarkedIds = subcollectionIds
                            if (remoteProducts.isNotEmpty() || remoteFeaturedProducts.isNotEmpty() || pagedRemoteProducts.isNotEmpty()) {
                                refreshMergedCatalog()
                            }
                        }
                    }
            }
        }

        attachScopeListeners(uid, adminStatus, activeScope)
    }

    private fun startSubmissionsListener(uid: String, isAdmin: Boolean) {
        submissionsListenerJob?.cancel()
        submissionsListenerJob = viewModelScope.launch {
            firebaseRepo.observeSubmissions(uid, isAdmin)
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Submissions listener stopped: ${e.message}")
                }
                .collect { submissions ->
                    val pending = submissions.count { it.status == SubmissionStatus.PENDING }
                    val rejected = submissions.count { it.status == SubmissionStatus.REJECTED }
                    _uiState.update {
                        it.copy(
                            adminSubmissions = submissions,
                            pendingQueueCount = pending,
                            rejectedQueueCount = rejected,
                        )
                    }
                }
        }
    }

    fun selectMarketplaceCategory(category: String) {
        val cleanCategory = category.ifBlank { "الكل" }
        _uiState.update {
            it.copy(
                selectedMarketplaceCategory = cleanCategory,
                hasMoreMarketplaceProducts = true,
            )
        }
        pagedRemoteProducts = emptyList()
        lastMarketplaceSnapshot = null
        refreshMergedCatalog()

        marketplaceSubjectJob?.cancel()
        if (auth.currentUser == null) {
            _uiState.update { it.copy(hasMoreMarketplaceProducts = false, isLoadingMoreProducts = false) }
            return
        }
        marketplaceSubjectJob = viewModelScope.launch {
            firebaseRepo.observePublicProducts(cleanCategory)
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w(TAG, "Public products subject listener skipped: ${e.message}")
                }
                .collect { products ->
                    remoteProducts = products
                    refreshMergedCatalog()
                }
        }
        loadMoreMarketplaceProducts(reset = true)
    }

    fun loadMoreMarketplaceProducts(reset: Boolean = false) {
        if (auth.currentUser == null) {
            _uiState.update { it.copy(isLoadingMoreProducts = false, hasMoreMarketplaceProducts = false) }
            return
        }
        if (!reset && (_uiState.value.isLoadingMoreProducts || !_uiState.value.hasMoreMarketplaceProducts)) {
            return
        }
        if (reset) {
            marketplacePageJob?.cancel()
        }
        val targetCategory = _uiState.value.selectedMarketplaceCategory
        marketplacePageJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreProducts = true) }
            val result = firebaseRepo.fetchMarketplacePage(
                subject = targetCategory,
                lastSnapshot = if (reset) null else lastMarketplaceSnapshot,
                pageSize = 6L,
            )
            result.onSuccess { page ->
                lastMarketplaceSnapshot = page.lastSnapshot
                pagedRemoteProducts = if (reset) {
                    page.items
                } else {
                    (pagedRemoteProducts + page.items).distinctBy { it.id }
                }
                _uiState.update {
                    it.copy(
                        isLoadingMoreProducts = false,
                        hasMoreMarketplaceProducts = page.hasMore,
                    )
                }
                refreshMergedCatalog()
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isLoadingMoreProducts = false,
                        hasMoreMarketplaceProducts = false,
                    )
                }
            }
        }
    }

    private fun refreshMergedCatalog() {
        val mergedById = LinkedHashMap<String, MarketplaceProduct>()
        (remoteProducts + pagedRemoteProducts).forEach { mergedById[it.id] = it }
        val finalProducts = mergedById.values
            .map { prod ->
                prod.copy(
                    isBookmarked = prod.id in bookmarkedIds,
                    isPurchased = prod.id in purchasedIds,
                )
            }
            .sortedWith(
                compareByDescending<MarketplaceProduct> { it.salesCount }
                    .thenByDescending { it.reviewCount },
            )

        val finalFeatured = remoteFeaturedProducts
            .distinctBy { it.id }
            .map { prod ->
                prod.copy(
                    isBookmarked = prod.id in bookmarkedIds,
                    isPurchased = prod.id in purchasedIds,
                )
            }
            .sortedByDescending { it.salesCount }
            .take(10)

        _uiState.update { cur ->
            val currentActive = cur.activeProductDetail?.let { active ->
                val updated = finalProducts.find { it.id == active.id }
                    ?: finalFeatured.find { it.id == active.id }
                    ?: active
                updated.copy(
                    isBookmarked = updated.id in bookmarkedIds,
                    isPurchased = updated.id in purchasedIds,
                )
            }
            cur.copy(
                products = finalProducts,
                featuredProducts = finalFeatured,
                activeProductDetail = currentActive,
            )
        }
    }

    fun loadProductDetail(productId: String) {
        productDetailJob?.cancel()
        val cached = _uiState.value.products.find { it.id == productId }
            ?: _uiState.value.featuredProducts.find { it.id == productId }
        val hydratedCached = cached?.copy(
            isBookmarked = cached.id in bookmarkedIds,
            isPurchased = cached.id in purchasedIds,
        )
        val cachedSeller = hydratedCached?.let { prod ->
            SellerPublicProfile(
                uid = prod.sellerId,
                name = prod.sellerName,
                avatarUrl = prod.sellerAvatar,
                badge = prod.sellerBadge,
                salesCount = prod.salesCount,
                rating = prod.rating,
            )
        }
        _uiState.update {
            it.copy(
                activeProductDetail = hydratedCached,
                activeProductSeller = cachedSeller,
                isProductDetailLoading = hydratedCached == null,
            )
        }
        if (auth.currentUser == null) {
            _uiState.update {
                it.copy(
                    activeProductDetail = hydratedCached,
                    activeProductSeller = cachedSeller,
                    isProductDetailLoading = false,
                )
            }
            return
        }
        productDetailJob = viewModelScope.launch {
            val remoteProduct = firebaseRepo.fetchProductDetail(productId).getOrNull()
            val resolvedProduct = (remoteProduct ?: hydratedCached)?.let { prod ->
                val mergedReviews = if (prod.reviews.isNotEmpty()) {
                    prod.reviews
                } else {
                    hydratedCached?.reviews.orEmpty()
                }
                prod.copy(
                    reviews = mergedReviews,
                    isBookmarked = prod.id in bookmarkedIds,
                    isPurchased = prod.id in purchasedIds,
                )
            }
            val sellerProfile = resolvedProduct?.let { prod ->
                firebaseRepo.fetchSellerPublicProfile(prod.sellerId, prod).getOrNull()
            } ?: cachedSeller
            _uiState.update {
                it.copy(
                    activeProductDetail = resolvedProduct,
                    activeProductSeller = sellerProfile,
                    isProductDetailLoading = false,
                )
            }
        }
    }

    private fun refreshMergedTournaments() {
        val finalTournaments = remoteTournaments
            .distinctBy { it.id }
            .map { tour -> tour.copy(joined = tour.id in joinedTournamentIds) }
        _uiState.update { it.copy(tournaments = finalTournaments) }
    }

    private fun buildMergedLeaderboard(
        remote: List<LeaderboardEntry>,
        currentUid: String?,
    ): List<LeaderboardEntry> {
        return remote
            .sortedByDescending { it.points }
            .take(10)
            .mapIndexed { index, entry ->
                entry.copy(
                    rank = index + 1,
                    isCurrentUser = entry.isCurrentUser || (!currentUid.isNullOrBlank() && entry.name == _uiState.value.profile.fullName),
                )
            }
    }

    fun toggleTheme() {
        val next = !_uiState.value.settings.isDarkTheme
        _uiState.update { it.copy(settings = it.settings.copy(isDarkTheme = next)) }
        viewModelScope.launch { prefs.setDarkTheme(next) }
    }

    fun setLanguageCode(code: String) {
        val normalized = if (code == "en") "en" else "ar"
        _uiState.update { it.copy(settings = it.settings.copy(languageCode = normalized)) }
        viewModelScope.launch { prefs.setLanguageCode(normalized) }
    }

    fun setFontSizeStep(step: Int) {
        val clamped = step.coerceIn(1, 3)
        _uiState.update { it.copy(settings = it.settings.copy(fontSizeStep = clamped)) }
        viewModelScope.launch { prefs.setFontSizeStep(clamped) }
    }

    fun setDailyReminder(enabled: Boolean) {
        val reminderTime = _uiState.value.settings.reminderTime
        _uiState.update { it.copy(settings = it.settings.copy(dailyReminderEnabled = enabled)) }
        viewModelScope.launch {
            prefs.setDailyReminder(enabled)
            if (enabled) {
                StudyReminderScheduler.scheduleDailyReminder(appContext, reminderTime)
            } else {
                StudyReminderScheduler.cancelDailyReminder(appContext)
            }
        }
    }

    fun setReminderTime(time: String) {
        _uiState.update { it.copy(settings = it.settings.copy(reminderTime = time)) }
        viewModelScope.launch {
            prefs.setReminderTime(time)
            if (_uiState.value.settings.dailyReminderEnabled) {
                StudyReminderScheduler.scheduleDailyReminder(appContext, time)
            }
        }
    }

    fun setCompetitionAlerts(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(competitionAlertsEnabled = enabled)) }
        viewModelScope.launch { prefs.setCompetitionAlerts(enabled) }
    }

    fun setMarketplaceUpdates(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(marketplaceUpdatesEnabled = enabled)) }
        viewModelScope.launch { prefs.setMarketplaceUpdates(enabled) }
    }

    fun setCardsPerSession(count: Int) {
        val clamped = count.coerceIn(5, 100)
        _uiState.update { it.copy(settings = it.settings.copy(cardsPerSession = clamped)) }
        viewModelScope.launch { prefs.setCardsPerSession(clamped) }
    }

    fun setSoundOnRating(enabled: Boolean) {
        _uiState.update { it.copy(settings = it.settings.copy(soundOnRating = enabled)) }
        viewModelScope.launch { prefs.setSoundOnRating(enabled) }
    }

    fun updateProfileName(fullName: String) {
        val cleanName = fullName.trim()
        if (cleanName.isEmpty()) return
        val first = cleanName.split(" ").firstOrNull()?.ifBlank { cleanName } ?: cleanName
        _uiState.update { state ->
            state.copy(
                profile = state.profile.copy(
                    firstName = first,
                    fullName = cleanName,
                ),
            )
        }
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.updateProfileName(uid, cleanName)
                .onFailure { e -> reportError(e.message ?: s().mustSignInFirst) }
        }
    }

    fun uploadProfileAvatar(uri: Uri) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError(s().mustSignInFirst)
            return
        }
        _uiState.update { it.copy(isUploadingAvatar = true) }
        viewModelScope.launch {
            firebaseRepo.uploadUserAvatar(uid, uri)
                .onSuccess { downloadUrl ->
                    _uiState.update { cur ->
                        cur.copy(
                            isUploadingAvatar = false,
                            profile = cur.profile.copy(avatarUrl = downloadUrl),
                        )
                    }
                    reportStatus(s().userUpdatedMsg)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isUploadingAvatar = false) }
                    reportError(e.message ?: "Upload failed.")
                }
        }
    }

    fun deleteMyListing(productId: String) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError(s().mustSignInFirst)
            return
        }
        _uiState.update { it.copy(deletingListingId = productId) }
        viewModelScope.launch {
            firebaseRepo.deleteMyListing(uid, productId)
                .onSuccess {
                    _uiState.update { cur ->
                        cur.copy(
                            deletingListingId = null,
                            myListings = cur.myListings.filterNot { it.id == productId },
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update { it.copy(deletingListingId = null) }
                    reportError(e.message ?: "Failed to delete listing.")
                }
        }
    }

    suspend fun checkUserDocumentExists(uid: String): Boolean =
        firebaseRepo.checkUserDocumentExists(uid)

    suspend fun createRegisteredUserProfile(
        uid: String,
        fullName: String,
        email: String,
    ): Result<Unit> =
        firebaseRepo.createRegisteredUserProfile(uid, fullName, email, _uiState.value.appConfig)

    fun setPremium(
        isPremium: Boolean,
        billingCycle: String = _uiState.value.profile.billingCycle,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            reportError(s().mustSignInFirst)
            onComplete(false)
            return
        }
        val safeCycle = if (billingCycle == "monthly") "monthly" else "annual"
        _uiState.update { state ->
            state.copy(
                profile = state.profile.copy(
                    isPremium = isPremium,
                    billingCycle = safeCycle,
                ),
            )
        }
        viewModelScope.launch {
            firebaseRepo.updatePlan(uid, isPremium, safeCycle)
                .onSuccess {
                    if (isPremium) {
                        reportStatus(s().premiumActivatedMsg)
                    }
                    onComplete(true)
                }
                .onFailure { e ->
                    reportError(e.message ?: "Failed to save subscription.")
                    onComplete(false)
                }
        }
    }

    fun joinTournament(tournamentId: String) {
        val state = _uiState.value
        if (!state.appConfig.competitionsEnabled) {
            reportError(s().competitionsDisabledMsg)
            return
        }
        val uid = auth.currentUser?.uid
        if (uid == null || !state.profile.isPremium) {
            reportError(s().premiumFeatureTitle)
            return
        }
        if (tournamentId in joinedTournamentIds) return
        val tour = state.tournaments.find { it.id == tournamentId } ?: return
        val updatedJoined = joinedTournamentIds + tournamentId
        joinedTournamentIds = updatedJoined
        val act = ActivityEvent(
            id = "act-${System.currentTimeMillis()}",
            description = if (s().isArabic) "انضممت إلى ${tour.title}" else "Joined ${tour.title}",
            timeLabel = s().justNow,
        )
        _uiState.update { cur ->
            cur.copy(
                tournaments = cur.tournaments.map {
                    if (it.id == tournamentId && !it.joined) {
                        it.copy(joined = true, participants = it.participants + 1)
                    } else {
                        it
                    }
                },
                activities = listOf(act) + cur.activities,
            )
        }
        viewModelScope.launch {
            firebaseRepo.joinTournament(uid, tournamentId, updatedJoined.toList(), act)
                .onFailure { e -> reportError(e.message ?: "Failed to join tournament.") }
        }
    }

    fun startBattleChallenge(
        deckId: String,
        friend: FriendProfile,
        durationMinutes: Int,
    ): Boolean {
        val state = _uiState.value
        if (!state.appConfig.competitionsEnabled) {
            reportError(s().competitionsDisabledMsg)
            return false
        }
        val uid = auth.currentUser?.uid
        if (uid == null || !state.profile.isPremium) {
            reportError(s().premiumFeatureTitle)
            return false
        }
        val deck = state.decks.find { it.id == deckId } ?: state.decks.firstOrNull()
        val resolvedDeckId = deck?.id ?: deckId.ifBlank { "default" }
        val resolvedDeckTitle = deck?.title ?: if (s().isArabic) "اختبار سريع" else "Quick Quiz"
        val resolvedSubject = deck?.subject ?: if (s().isArabic) "عام" else "General"
        val now = System.currentTimeMillis()
        val newBattle = QuizBattle(
            id = "battle-$now",
            opponentName = friend.name,
            opponentAvatar = friend.avatarUrl,
            subject = resolvedSubject,
            myScore = 0,
            opponentScore = 0,
            deckId = resolvedDeckId,
            durationMinutes = durationMinutes.coerceIn(1, 180),
            status = "active",
        )
        val act = ActivityEvent(
            id = "act-battle-$now",
            description = if (s().isArabic) {
                "بدأت تحدي Quiz Battle ضد ${friend.name} في $resolvedSubject"
            } else {
                "Started 1v1 Quiz Battle against ${friend.name} ($resolvedSubject)"
            },
            timeLabel = s().justNow,
        )
        _uiState.update { cur ->
            cur.copy(
                activeBattles = listOf(newBattle) + cur.activeBattles,
                activities = listOf(act) + cur.activities,
                statusMessage = if (s().isArabic) "تم إرسال التحدي إلى ${friend.name}!" else "Challenge sent to ${friend.name}!",
            )
        }
        viewModelScope.launch {
            firebaseRepo.createBattle(uid, newBattle, resolvedDeckTitle)
                .onFailure { e -> reportError(e.message ?: "Failed to save battle.") }
            firebaseRepo.addActivity(uid, act)
        }
        return true
    }

    fun createManualDeck(
        title: String,
        subject: String,
        accent: DeckAccent,
        cards: List<Flashcard>,
        onSuccess: (String) -> Unit = {},
    ) {
        val stateSnap = _uiState.value
        val maxDecks = stateSnap.appConfig.freeMaxDecks.coerceAtLeast(1)
        if (!stateSnap.profile.isPremium && stateSnap.decks.size >= maxDecks) {
            reportError(s().freeDeckLimitReached)
            return
        }
        val cleanTitle = title.trim().ifEmpty { if (s().isArabic) "مجموعة جديدة" else "New Deck" }
        val cleanSubject = subject.trim().ifEmpty { if (s().isArabic) "عام" else "General" }
        val validCards = cards
            .filter { it.question.isNotBlank() && it.answer.isNotBlank() }
            .ifEmpty {
                listOf(
                    Flashcard(
                        id = "m-1-${System.currentTimeMillis()}",
                        question = if (s().isArabic) "سؤال تمهيدي في $cleanTitle" else "Starter question in $cleanTitle",
                        answer = if (s().isArabic) "أضف أو راجع إجابتك لتثبيت المفهوم الأساسي." else "Add or review your answer here.",
                    ),
                )
            }
        val now = System.currentTimeMillis()
        val newDeck = Deck(
            id = "deck-$now",
            title = cleanTitle,
            subject = cleanSubject,
            accent = accent,
            totalCards = validCards.size,
            dueToday = validCards.size,
            lastReviewedLabel = s().justNow,
            progressPercent = 0,
            cards = validCards,
            lastStudiedMillis = now,
        )
        _uiState.update { state ->
            state.copy(
                decks = listOf(newDeck) + state.decks,
                statusMessage = if (s().isArabic) "تم إنشاء مجموعة جديدة بنجاح" else "Deck created successfully",
            )
        }
        val uid = auth.currentUser?.uid
        if (uid != null) {
            viewModelScope.launch {
                firebaseRepo.saveDeck(uid, newDeck, aiGenerated = false)
                    .onFailure { e -> reportError(e.message ?: "Failed to save deck.") }
            }
        }
        onSuccess(newDeck.id)
    }

    fun generateAiDeck(
        topicTitle: String,
        subject: String,
        notes: String = "",
        cardCount: Int = 5,
        onSuccess: (String) -> Unit = {},
    ) {
        if (!_uiState.value.appConfig.aiGeneratorEnabled) {
            reportError(s().aiFeatureDisabled)
            return
        }
        val uid = auth.currentUser?.uid
        if (uid == null || !_uiState.value.profile.isPremium) {
            reportError(s().premiumFeatureTitle)
            return
        }
        if (_uiState.value.aiGeneratingDeck) return
        val cleanTitle = topicTitle.trim().ifEmpty { if (s().isArabic) "ملخص الذكاء الاصطناعي" else "AI Deck" }
        val cleanSubject = subject.trim().ifEmpty { if (s().isArabic) "عام" else "General" }

        _uiState.update { it.copy(aiGeneratingDeck = true, errorMessage = null) }
        viewModelScope.launch {
            try {
                val result = aiRepo.generateFlashcards(cleanTitle, cleanSubject, notes, cardCount)
                result.onSuccess { generatedCards ->
                    val now = System.currentTimeMillis()
                    val newDeck = Deck(
                        id = "deck-$now",
                        title = cleanTitle,
                        subject = cleanSubject,
                        accent = DeckAccent.VIOLET,
                        totalCards = generatedCards.size,
                        dueToday = generatedCards.size,
                        lastReviewedLabel = s().justNow,
                        progressPercent = 0,
                        cards = generatedCards,
                        lastStudiedMillis = now,
                    )
                    firebaseRepo.saveDeck(uid, newDeck, aiGenerated = true)
                        .onSuccess {
                            _uiState.update { cur ->
                                val withoutDup = cur.decks.filterNot { it.id == newDeck.id }
                                cur.copy(
                                    decks = listOf(newDeck) + withoutDup,
                                    statusMessage = if (s().isArabic) {
                                        "تم إنشاء ${generatedCards.size} بطاقة بالذكاء الاصطناعي!"
                                    } else {
                                        "Generated ${generatedCards.size} AI flashcards!"
                                    },
                                )
                            }
                            firebaseRepo.addActivity(
                                uid,
                                ActivityEvent(
                                    id = "ai-$now",
                                    description = if (s().isArabic) {
                                        "أنشأت «${newDeck.title}» بالذكاء الاصطناعي (${generatedCards.size} بطاقات)"
                                    } else {
                                        "Generated «${newDeck.title}» with AI (${generatedCards.size} cards)"
                                    },
                                    timeLabel = s().justNow,
                                ),
                            )
                            onSuccess(newDeck.id)
                        }
                        .onFailure { e ->
                            reportError(e.message ?: "Failed to save AI deck.")
                        }
                }.onFailure { e ->
                    reportError(e.message ?: "AI generation failed.")
                }
            } finally {
                _uiState.update { it.copy(aiGeneratingDeck = false) }
            }
        }
    }

    fun createDeck(title: String, subject: String, isAiGenerated: Boolean) {
        if (isAiGenerated) {
            generateAiDeck(topicTitle = title, subject = subject)
        } else {
            createManualDeck(
                title = title,
                subject = subject,
                accent = DeckAccent.BLUE,
                cards = emptyList(),
            )
        }
    }

    fun renameDeck(deckId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                decks = state.decks.map { if (it.id == deckId) it.copy(title = trimmed) else it },
            )
        }
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.renameDeck(uid, deckId, trimmed)
                .onFailure { e -> reportError(e.message ?: "Failed to rename deck.") }
        }
    }

    fun deleteDeck(deckId: String) {
        _uiState.update { state ->
            state.copy(decks = state.decks.filterNot { it.id == deckId })
        }
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.deleteDeck(uid, deckId)
                .onFailure { e -> reportError(e.message ?: "Failed to delete deck.") }
        }
    }

    fun recordStudyCardRated(deckId: String, ratedCard: Flashcard, rating: String) {
        val bonusCoins = when (rating) {
            "easy" -> 10
            "good" -> 8
            else -> 5
        }
        var updatedTargetDeck: Deck? = null
        var nextReviewed = 0
        var nextTotal = 0
        var nextCoins = 0
        var currentName = ""
        var currentAvatar = ""

        _uiState.update { state ->
            nextReviewed = state.profile.cardsReviewedToday + 1
            nextTotal = state.profile.totalCardsStudied + 1
            nextCoins = state.profile.rczCoins + bonusCoins
            currentName = state.profile.fullName
            currentAvatar = state.profile.avatarUrl

            val updatedDecks = state.decks.map { deck ->
                if (deck.id == deckId) {
                    val nextDue = (deck.dueToday - 1).coerceAtLeast(0)
                    val nextProgress = (deck.progressPercent + 6).coerceAtMost(100)
                    deck.copy(
                        dueToday = nextDue,
                        progressPercent = nextProgress,
                        lastReviewedLabel = s().today,
                        lastStudiedMillis = System.currentTimeMillis(),
                    ).also { updatedTargetDeck = it }
                } else {
                    deck
                }
            }
            state.copy(
                decks = updatedDecks,
                profile = state.profile.copy(
                    cardsReviewedToday = nextReviewed,
                    totalCardsStudied = nextTotal,
                    rczCoins = nextCoins,
                ),
            )
        }

        val uid = auth.currentUser?.uid ?: return
        val deckToSync = updatedTargetDeck ?: return
        viewModelScope.launch {
            firebaseRepo.recordStudyCardProgress(
                userId = uid,
                updatedDeck = deckToSync,
                ratedCard = ratedCard,
                rating = rating,
                nextCardsReviewedToday = nextReviewed,
                nextTotalCardsStudied = nextTotal,
                nextCoins = nextCoins,
                fullName = currentName,
                avatarUrl = currentAvatar,
            )
        }
    }

    fun completeStudySession(
        deckTitle: String,
        cardCount: Int,
        accuracyPercent: Int,
        ratedCount: Int,
    ) {
        val unratedDelta = (cardCount - ratedCount).coerceAtLeast(0)
        val act = ActivityEvent(
            id = "act-${System.currentTimeMillis()}",
            description = if (s().isArabic) {
                "أتممت مراجعة $cardCount بطاقة في $deckTitle ($accuracyPercent%)"
            } else {
                "Reviewed $cardCount cards in $deckTitle ($accuracyPercent%)"
            },
            timeLabel = s().justNow,
        )
        var targetTodayCards = 0
        _uiState.update { state ->
            val nextToday = state.profile.cardsReviewedToday + unratedDelta
            targetTodayCards = nextToday
            val nextStreak = maxOf(state.profile.currentStreakDays, 1)
            val nextLongest = maxOf(state.profile.longestStreakDays, nextStreak)
            state.copy(
                profile = state.profile.copy(
                    cardsReviewedToday = nextToday,
                    currentStreakDays = nextStreak,
                    longestStreakDays = nextLongest,
                    accuracyPercent = accuracyPercent.coerceIn(0, 100),
                ),
                activities = listOf(act) + state.activities,
            )
        }
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.recordStudySessionCompletion(
                userId = uid,
                cardsCount = targetTodayCards,
                accuracyPercent = accuracyPercent,
            ).onSuccess { (nextStreak, nextLongest) ->
                _uiState.update { cur ->
                    cur.copy(
                        profile = cur.profile.copy(
                            currentStreakDays = nextStreak,
                            longestStreakDays = nextLongest,
                        ),
                    )
                }
            }
            firebaseRepo.addActivity(uid, act)
        }
    }

    fun examQuestionsForDeck(deckId: String): List<ExamQuestion> {
        val state = _uiState.value
        val deck = state.decks.find { it.id == deckId }
        val cards = when {
            state.activeStudyDeckId == deckId && state.activeStudyCards.isNotEmpty() -> state.activeStudyCards
            deck != null && deck.cards.isNotEmpty() -> deck.cards
            else -> emptyList()
        }
        if (cards.isEmpty()) return emptyList()

        val fallbackPool = (
            cards.map { it.answer } +
                state.decks.flatMap { it.cards }.map { it.answer }
            ).distinct()

        return cards.take(10).mapIndexed { idx, card ->
            val distractors = fallbackPool
                .filter { it.isNotBlank() && it != card.answer }
                .let { pool ->
                    if (pool.size <= 3) {
                        pool
                    } else {
                        val offset = idx % pool.size
                        (0 until 3).map { k -> pool[(offset + k) % pool.size] }
                    }
                }
            val rawOptions = (listOf(card.answer) + distractors).distinct().take(4).toMutableList()
            while (rawOptions.size < 4) {
                rawOptions.add(
                    if (s().isArabic) "خيار مراجعة ${rawOptions.size + 1}"
                    else "Option ${rawOptions.size + 1}",
                )
            }
            val targetIdx = kotlin.math.abs(card.id.hashCode() + idx) % 4
            if (targetIdx != 0) {
                val tmp = rawOptions[0]
                rawOptions[0] = rawOptions[targetIdx]
                rawOptions[targetIdx] = tmp
            }
            ExamQuestion(
                id = "exam-${deckId}-${card.id}",
                question = card.question,
                options = rawOptions,
                correctIndex = targetIdx,
                topic = deck?.subject?.ifBlank { null } ?: if (s().isArabic) "عام" else "General",
                explanation = card.answer,
            )
        }
    }

    fun completeExam(
        deckId: String,
        correctCount: Int,
        wrongCount: Int,
        scorePercent: Int,
        elapsedSeconds: Int,
    ) {
        val earnedCoins = if (scorePercent >= 70) 50 else 20
        val act = ActivityEvent(
            id = "exam-${System.currentTimeMillis()}",
            description = if (s().isArabic) {
                "أنهيت اختبار Exam Mode بنتيجة $scorePercent% (+$earnedCoins Coins)"
            } else {
                "Completed Exam Mode with $scorePercent% (+$earnedCoins Coins)"
            },
            timeLabel = s().justNow,
        )
        var nextCoins = 0
        var nextWins = 0
        var fullName = ""
        var avatarUrl = ""

        _uiState.update { state ->
            nextCoins = state.profile.rczCoins + earnedCoins
            nextWins = if (scorePercent >= 80) state.profile.competitionWins + 1 else state.profile.competitionWins
            fullName = state.profile.fullName
            avatarUrl = state.profile.avatarUrl
            state.copy(
                profile = state.profile.copy(
                    rczCoins = nextCoins,
                    competitionWins = nextWins,
                    accuracyPercent = scorePercent.coerceIn(0, 100),
                ),
                activities = listOf(act) + state.activities,
            )
        }
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.recordExamCompletion(uid, nextCoins, nextWins, scorePercent, fullName, avatarUrl)
            firebaseRepo.saveExamResult(
                userId = uid,
                deckId = deckId,
                correctCount = correctCount,
                wrongCount = wrongCount,
                scorePercent = scorePercent,
                elapsedSeconds = elapsedSeconds,
            )
            firebaseRepo.addActivity(uid, act)
        }
    }

    fun toggleBookmark(productId: String) {
        val nowBookmarked = productId !in bookmarkedIds
        val nextSet = if (nowBookmarked) {
            bookmarkedIds + productId
        } else {
            bookmarkedIds - productId
        }
        bookmarkedIds = nextSet
        val targetTitle = _uiState.value.activeProductDetail?.takeIf { it.id == productId }?.title
            ?: _uiState.value.products.find { it.id == productId }?.title
            ?: _uiState.value.featuredProducts.find { it.id == productId }?.title
            ?: ""
        _uiState.update { state ->
            state.copy(
                products = state.products.map {
                    if (it.id == productId) it.copy(isBookmarked = nowBookmarked) else it
                },
                featuredProducts = state.featuredProducts.map {
                    if (it.id == productId) it.copy(isBookmarked = nowBookmarked) else it
                },
                activeProductDetail = state.activeProductDetail?.let { active ->
                    if (active.id == productId) active.copy(isBookmarked = nowBookmarked) else active
                },
            )
        }
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.updateBookmarks(
                userId = uid,
                productId = productId,
                productTitle = targetTitle,
                isBookmarked = nowBookmarked,
                bookmarkedIds = nextSet.toList(),
            )
        }
    }

    fun purchaseProduct(
        productId: String,
        onPurchaseComplete: (String) -> Unit = {},
    ) {
        val stateSnap = _uiState.value
        if (!stateSnap.appConfig.marketplaceEnabled) {
            reportError(s().marketplaceDisabledMsg)
            return
        }
        if (stateSnap.purchaseInProgress) return
        val target = stateSnap.activeProductDetail?.takeIf { it.id == productId }
            ?: stateSnap.products.find { it.id == productId }
            ?: stateSnap.featuredProducts.find { it.id == productId }
            ?: return
        if (target.isPurchased) {
            onPurchaseComplete(stateSnap.lastPurchasedOrderId ?: "existing-${target.id}")
            return
        }
        val uid = auth.currentUser?.uid
        val nextPurchased = purchasedIds + productId
        purchasedIds = nextPurchased

        val importedDeck = Deck(
            id = "purchased-${target.id}",
            title = target.title,
            subject = target.subject,
            accent = DeckAccent.GREEN,
            totalCards = 2,
            dueToday = 2,
            lastReviewedLabel = s().justNow,
            progressPercent = 0,
            cards = listOf(
                Flashcard("p1-${target.id}", target.title, target.description, target.coverUrl.ifBlank { null }),
                Flashcard("p2-${target.id}", target.subject, target.moreDescription.ifBlank { target.description }, target.coverUrl.ifBlank { null }),
            ),
        )
        val act = ActivityEvent(
            id = "buy-${System.currentTimeMillis()}",
            description = if (s().isArabic) {
                "اشتريت ${target.title} (${target.priceEgp} جنيه)"
            } else {
                "Purchased ${target.title} (${target.priceEgp} EGP)"
            },
            timeLabel = s().justNow,
        )
        _uiState.update { state ->
            state.copy(
                purchaseInProgress = uid != null,
                products = state.products.map {
                    if (it.id == productId) it.copy(isPurchased = true) else it
                },
                featuredProducts = state.featuredProducts.map {
                    if (it.id == productId) it.copy(isPurchased = true) else it
                },
                activeProductDetail = state.activeProductDetail?.let { active ->
                    if (active.id == productId) active.copy(isPurchased = true) else active
                },
                decks = listOf(importedDeck) + state.decks.filterNot { it.id == importedDeck.id },
                activities = listOf(act) + state.activities,
            )
        }
        if (uid == null) {
            reportError(s().mustSignInFirst)
            _uiState.update { it.copy(purchaseInProgress = false) }
            return
        }
        val commissionPct = stateSnap.appConfig.commissionPercent
        viewModelScope.launch {
            firebaseRepo.recordPurchase(
                userId = uid,
                product = target,
                purchasedIds = nextPurchased.toList(),
                importedDeck = importedDeck,
                activity = act,
                commissionPercent = commissionPct,
            )
                .onSuccess { orderId ->
                    _uiState.update {
                        it.copy(
                            purchaseInProgress = false,
                            lastPurchasedOrderId = orderId,
                        )
                    }
                    reportStatus(s().purchaseCompletedMsg)
                    onPurchaseComplete(orderId)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(purchaseInProgress = false) }
                    reportError(e.message ?: "Purchase failed.")
                }
        }
    }

    fun resetMarketplaceUploadState() {
        _uiState.update {
            it.copy(
                uploadCoverUrl = null,
                uploadFileUrl = null,
                uploadCoverProgress = 0f,
                uploadFileProgress = 0f,
                isUploadingCover = false,
                isUploadingFile = false,
                isSubmittingUpload = false,
                uploadErrorMessage = null,
            )
        }
    }

    fun uploadMarketplaceCover(uri: Uri) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _uiState.update { it.copy(uploadErrorMessage = s().mustSignInFirst) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUploadingCover = true,
                    uploadCoverProgress = 0.05f,
                    uploadCoverUrl = null,
                    uploadErrorMessage = null,
                )
            }
            firebaseRepo.uploadMarketplaceAsset(
                userId = uid,
                uri = uri,
                folder = "covers",
                fileName = "cover_${System.currentTimeMillis()}.jpg",
                onProgress = { progress ->
                    _uiState.update { it.copy(uploadCoverProgress = progress) }
                },
            ).onSuccess { url ->
                _uiState.update {
                    it.copy(
                        isUploadingCover = false,
                        uploadCoverProgress = 1f,
                        uploadCoverUrl = url,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isUploadingCover = false,
                        uploadCoverProgress = 0f,
                        uploadCoverUrl = null,
                        uploadErrorMessage = err.message ?: "Cover upload failed.",
                    )
                }
            }
        }
    }

    fun uploadMarketplaceFile(uri: Uri, fileName: String) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _uiState.update { it.copy(uploadErrorMessage = s().mustSignInFirst) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isUploadingFile = true,
                    uploadFileProgress = 0.05f,
                    uploadFileUrl = null,
                    uploadErrorMessage = null,
                )
            }
            firebaseRepo.uploadMarketplaceAsset(
                userId = uid,
                uri = uri,
                folder = "files",
                fileName = fileName.ifBlank { "study_pack.pdf" },
                onProgress = { progress ->
                    _uiState.update { it.copy(uploadFileProgress = progress) }
                },
            ).onSuccess { url ->
                _uiState.update {
                    it.copy(
                        isUploadingFile = false,
                        uploadFileProgress = 1f,
                        uploadFileUrl = url,
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isUploadingFile = false,
                        uploadFileProgress = 0f,
                        uploadFileUrl = null,
                        uploadErrorMessage = err.message ?: "File upload failed.",
                    )
                }
            }
        }
    }

    fun submitMarketplaceUpload(
        title: String,
        subject: String,
        description: String,
        priceEgp: Int,
        fileName: String,
        coverUrl: String? = _uiState.value.uploadCoverUrl,
        fileUrl: String? = _uiState.value.uploadFileUrl,
        onSuccess: () -> Unit = {},
    ) {
        if (!_uiState.value.appConfig.marketplaceEnabled) {
            reportError(s().marketplaceDisabledMsg)
            return
        }
        val uid = auth.currentUser?.uid
        if (uid == null) {
            reportError(s().mustSignInFirst)
            return
        }
        val cleanTitle = title.trim().ifEmpty { if (s().isArabic) "ملخص دراسي جديد" else "Study Pack" }
        val resolvedCover = coverUrl?.takeIf { it.isNotBlank() }.orEmpty()
        val resolvedFile = fileUrl?.takeIf { it.isNotBlank() }.orEmpty()
        val newSubmission = AdminSubmission(
            id = "sub-${System.currentTimeMillis()}",
            title = cleanTitle,
            meta = fileName.ifBlank { "notes.pdf" },
            sellerName = _uiState.value.profile.fullName,
            sellerAvatar = _uiState.value.profile.avatarUrl,
            sellerBadge = _uiState.value.profile.sellerBadge,
            subject = subject,
            submittedAgo = s().justNow,
            priceEgp = priceEgp,
            plagiarismPercent = 0,
            similarDetected = false,
            coverUrl = resolvedCover,
            previewHeading = cleanTitle,
            previewBody = description.trim().ifEmpty { cleanTitle },
            sellerId = uid,
            fileUrl = resolvedFile,
        )
        val act = ActivityEvent(
            id = "up-${System.currentTimeMillis()}",
            description = if (s().isArabic) {
                "أرسلت «${newSubmission.title}» للمراجعة في المتجر"
            } else {
                "Submitted «${newSubmission.title}» for Marketplace review"
            },
            timeLabel = s().justNow,
        )
        _uiState.update { state ->
            state.copy(
                isSubmittingUpload = true,
                uploadErrorMessage = null,
            )
        }
        viewModelScope.launch {
            firebaseRepo.submitUpload(uid, newSubmission)
                .onSuccess {
                    firebaseRepo.addActivity(uid, act)
                    _uiState.update { state ->
                        state.copy(
                            isSubmittingUpload = false,
                            adminSubmissions = listOf(newSubmission) + state.adminSubmissions,
                            pendingQueueCount = state.pendingQueueCount + 1,
                            activities = listOf(act) + state.activities,
                            statusMessage = s().uploadSubmittedMsg,
                        )
                    }
                    onSuccess()
                }
                .onFailure { e ->
                    val err = e.message ?: "Submit failed."
                    _uiState.update { it.copy(isSubmittingUpload = false, uploadErrorMessage = err) }
                    reportError(err)
                }
        }
    }

    fun approveSubmission(submissionId: String) {
        if (!_uiState.value.isAdmin) return
        val sub = _uiState.value.adminSubmissions.find { it.id == submissionId } ?: return
        if (sub.status != SubmissionStatus.PENDING) return
        val publishedProduct = MarketplaceProduct(
            id = sub.id,
            title = sub.title,
            subject = sub.subject,
            shortSubtitle = sub.previewHeading,
            description = sub.previewBody,
            moreDescription = sub.previewBody,
            priceEgp = sub.priceEgp,
            sellerName = sub.sellerName,
            sellerShortName = sub.sellerName,
            sellerAvatar = sub.sellerAvatar,
            sellerBadge = sub.sellerBadge,
            rating = 0.0,
            reviewCount = 0,
            pagesMeta = sub.meta.substringBefore("•").trim(),
            formatMeta = "PDF + Deck",
            updatedMeta = s().justNow,
            coverUrl = sub.coverUrl,
            isFeatured = false,
            sellerId = sub.sellerId,
        )
        _uiState.update { state ->
            state.copy(
                adminSubmissions = state.adminSubmissions.map {
                    if (it.id == submissionId) it.copy(status = SubmissionStatus.APPROVED) else it
                },
                products = listOf(publishedProduct) + state.products,
                pendingQueueCount = (state.pendingQueueCount - 1).coerceAtLeast(0),
            )
        }
        viewModelScope.launch {
            firebaseRepo.approveSubmission(submissionId)
                .onFailure { e -> reportError(e.message ?: "Approve failed.") }
        }
    }

    fun rejectSubmission(submissionId: String, reason: String) {
        if (!_uiState.value.isAdmin) return
        val sub = _uiState.value.adminSubmissions.find { it.id == submissionId } ?: return
        if (sub.status != SubmissionStatus.PENDING) return
        _uiState.update { state ->
            state.copy(
                adminSubmissions = state.adminSubmissions.map {
                    if (it.id == submissionId) it.copy(status = SubmissionStatus.REJECTED, rejectReason = reason) else it
                },
                pendingQueueCount = (state.pendingQueueCount - 1).coerceAtLeast(0),
                rejectedQueueCount = state.rejectedQueueCount + 1,
            )
        }
        viewModelScope.launch {
            firebaseRepo.rejectSubmission(submissionId, reason)
                .onFailure { e -> reportError(e.message ?: "Reject failed.") }
        }
    }

    fun clearAllNotifications() {
        _uiState.update { it.copy(notifications = emptyList()) }
    }

    fun signOut(
        credentialManager: CredentialManager,
        onComplete: () -> Unit = {},
    ) {
        AuthManager.signOut(
            credentialManager = credentialManager,
            scope = viewModelScope,
            onBeforeAuthSignOut = {
                lastObservedUid = null
                userListenersJob?.cancel()
                cancelScopedJobs()
            },
            onSignOutComplete = onComplete,
        )
    }

    fun sendPasswordReset(onResult: (Boolean, String) -> Unit) {
        val email = auth.currentUser?.email ?: _uiState.value.profile.email
        if (email.isBlank()) {
            val msg = s().guestNoEmail
            reportError(msg)
            onResult(false, msg)
            return
        }
        viewModelScope.launch {
            firebaseRepo.sendPasswordResetEmail(email)
                .onSuccess {
                    val msg = s().resetEmailSent
                    reportStatus(msg)
                    onResult(true, msg)
                }
                .onFailure { e ->
                    val msg = e.message ?: "Reset failed."
                    reportError(msg)
                    onResult(false, msg)
                }
        }
    }

    fun addPaymentMethod(
        type: String,
        label: String,
        accountNumber: String,
        holderName: String,
        isDefault: Boolean,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError(s().mustSignInFirst)
            onComplete(false)
            return
        }
        _uiState.update { it.copy(isSubmittingSupport = true) }
        viewModelScope.launch {
            firebaseRepo.savePaymentMethod(uid, type, label, accountNumber, holderName, isDefault)
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportStatus(s().paymentMethodSavedMsg)
                    onComplete(true)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportError(e.message ?: "Save failed.")
                    onComplete(false)
                }
        }
    }

    fun deletePaymentMethod(methodId: String) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.deletePaymentMethod(uid, methodId)
                .onSuccess { reportStatus(s().paymentMethodDeletedMsg) }
                .onFailure { e -> reportError(e.message ?: "Delete failed.") }
        }
    }

    fun requestWithdrawal(
        amountEgp: Int,
        method: PayoutMethod,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val stateSnap = _uiState.value
        if (!stateSnap.appConfig.withdrawalsEnabled) {
            reportError(s().withdrawalsDisabledMsg)
            onComplete(false)
            return
        }
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError(s().mustSignInFirst)
            onComplete(false)
            return
        }
        val minWithdraw = stateSnap.appConfig.minWithdrawalEgp.coerceAtLeast(1)
        if (amountEgp < minWithdraw) {
            reportError("${s().minWithdrawHintPrefix} $minWithdraw ${s().currencyEgp}")
            onComplete(false)
            return
        }
        if (amountEgp > stateSnap.profile.withdrawableEgp) {
            reportError(s().insufficientBalanceError)
            onComplete(false)
            return
        }
        val cleanDigits = method.accountNumber.trim()
        val masked = if (cleanDigits.length >= 4) {
            "****${cleanDigits.takeLast(4)}"
        } else {
            cleanDigits
        }
        _uiState.update { it.copy(isSubmittingSupport = true) }
        viewModelScope.launch {
            firebaseRepo.requestWithdrawal(uid, amountEgp, method.label, masked, minWithdraw)
                .onSuccess {
                    _uiState.update { cur ->
                        cur.copy(
                            isSubmittingSupport = false,
                            profile = cur.profile.copy(
                                withdrawableEgp = (cur.profile.withdrawableEgp - amountEgp).coerceAtLeast(0),
                            ),
                        )
                    }
                    reportStatus(s().withdrawRequestSentMsg)
                    onComplete(true)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportError(e.message ?: "Withdrawal failed.")
                    onComplete(false)
                }
        }
    }

    fun submitBugReport(
        category: String,
        title: String,
        description: String,
        includeDeviceInfo: Boolean,
        deviceInfo: String,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError(s().mustSignInFirst)
            onComplete(false)
            return
        }
        _uiState.update { it.copy(isSubmittingSupport = true) }
        viewModelScope.launch {
            firebaseRepo.submitBugReport(uid, category, title, description, includeDeviceInfo, deviceInfo)
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportStatus(s().bugReportResolvedMsg)
                    onComplete(true)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportError(e.message ?: "Submit failed.")
                    onComplete(false)
                }
        }
    }

    // =====================================================================
    // Full Admin Control Center Actions
    // =====================================================================

    fun saveAppConfig(
        config: AppGlobalConfig,
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!_uiState.value.isAdmin) return
        _uiState.update { it.copy(isSavingConfig = true) }
        viewModelScope.launch {
            firebaseRepo.saveAppConfig(config)
                .onSuccess {
                    _uiState.update { it.copy(isSavingConfig = false, appConfig = config) }
                    reportStatus(s().configSavedMsg)
                    onComplete(true)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSavingConfig = false) }
                    reportError(e.message ?: "Config save failed.")
                    onComplete(false)
                }
        }
    }

    fun uploadBrandImage(
        uri: Uri,
        folder: String = "logo",
        onUploaded: (String) -> Unit,
    ) {
        if (!_uiState.value.isAdmin) return
        _uiState.update { it.copy(isUploadingBrandImage = true) }
        viewModelScope.launch {
            firebaseRepo.uploadAppBrandAsset(uri, folder)
                .onSuccess { url ->
                    _uiState.update { it.copy(isUploadingBrandImage = false) }
                    onUploaded(url)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isUploadingBrandImage = false) }
                    reportError(e.message ?: "Image upload failed.")
                }
        }
    }

    fun saveStarterCard(
        card: StarterCard,
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.saveStarterCard(card)
                .onSuccess {
                    reportStatus(s().starterCardSavedMsg)
                    onComplete(true)
                }
                .onFailure { e ->
                    reportError(e.message ?: "Failed to save starter card.")
                    onComplete(false)
                }
        }
    }

    fun deleteStarterCard(cardId: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.deleteStarterCard(cardId)
                .onSuccess { reportStatus(s().starterCardDeletedMsg) }
                .onFailure { e -> reportError(e.message ?: "Delete failed.") }
        }
    }

    fun adminUpdateUser(targetUid: String, updates: Map<String, Any?>) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminUpdateUser(targetUid, updates)
                .onSuccess { reportStatus(s().userUpdatedMsg) }
                .onFailure { e -> reportError(e.message ?: "User update failed.") }
        }
    }

    fun adminModerateWithdrawal(item: AdminWithdrawalItem, newStatus: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminModerateWithdrawal(item.id, item.sellerId, item.amountEgp, newStatus)
                .onSuccess { reportStatus(s().withdrawalUpdatedMsg) }
                .onFailure { e -> reportError(e.message ?: "Withdrawal update failed.") }
        }
    }

    fun adminCreateCompetition(
        title: String,
        type: String,
        prizeCoins: Int,
        isPremium: Boolean,
        durationHours: Int,
        onComplete: (Boolean) -> Unit = {},
    ) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminCreateCompetition(title, type, prizeCoins, isPremium, durationHours)
                .onSuccess {
                    reportStatus(s().competitionSavedMsg)
                    onComplete(true)
                }
                .onFailure { e ->
                    reportError(e.message ?: "Competition save failed.")
                    onComplete(false)
                }
        }
    }

    fun adminDeleteTournament(tournamentId: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminDeleteTournament(tournamentId)
                .onFailure { e -> reportError(e.message ?: "Delete failed.") }
        }
    }

    fun adminResolveBugReport(reportId: String, status: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminResolveBugReport(reportId, status)
                .onSuccess { reportStatus(s().bugReportResolvedMsg) }
                .onFailure { e -> reportError(e.message ?: "Resolve failed.") }
        }
    }

    fun adminResolveReport(reportId: String, status: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminResolveReport(reportId, status)
                .onSuccess { reportStatus(s().bugReportResolvedMsg) }
                .onFailure { e -> reportError(e.message ?: "Resolve failed.") }
        }
    }

    fun adminUpdateMarketplaceProduct(
        productId: String,
        title: String,
        subject: String,
        description: String,
        priceEgp: Int,
        featured: Boolean,
        status: String,
    ) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminUpdateMarketplaceProduct(productId, title, subject, description, priceEgp, featured, status)
                .onSuccess { reportStatus(s().userUpdatedMsg) }
                .onFailure { e -> reportError(e.message ?: "Update failed.") }
        }
    }

    fun adminDeleteMarketplaceProduct(productId: String) {
        if (!_uiState.value.isAdmin) return
        viewModelScope.launch {
            firebaseRepo.adminDeleteMarketplaceProduct(productId)
                .onSuccess { reportStatus(s().starterCardDeletedMsg) }
                .onFailure { e -> reportError(e.message ?: "Delete failed.") }
        }
    }

    fun deleteAccountAndSignOut(
        credentialManager: CredentialManager,
        onComplete: () -> Unit = {},
    ) {
        val currentUser = auth.currentUser
        val uid = currentUser?.uid
        viewModelScope.launch {
            withContext(NonCancellable) {
                lastObservedUid = null
                userListenersJob?.cancel()
                cancelScopedJobs()
                StudyReminderScheduler.cancelDailyReminder(appContext)
                if (uid != null) {
                    firebaseRepo.deleteAccountData(uid)
                        .onFailure { e -> Log.w(TAG, "Account Firestore cleanup warning: ${e.message}") }
                }
                if (currentUser != null) {
                    try {
                        currentUser.delete().await()
                    } catch (e: FirebaseAuthRecentLoginRequiredException) {
                        Log.w(TAG, "Recent login required for Auth deleteUser; clearing local session.", e)
                    } catch (e: Exception) {
                        Log.w(TAG, "Auth deleteUser warning: ${e.message}", e)
                    }
                }
                AuthManager.signOut(
                    credentialManager = credentialManager,
                    scope = viewModelScope,
                    onBeforeAuthSignOut = { userListenersJob?.cancel() },
                    onSignOutComplete = onComplete,
                )
            }
        }
    }

    companion object {
        private const val TAG = "RczViewModel"

        fun factory(context: Context): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                RczViewModel(
                    appContext = appCtx,
                    firebaseRepo = RczFirebaseRepository(appCtx),
                    aiRepo = RczAiRepository(),
                    prefs = SettingsPreferences(appCtx),
                )
            }
        }
    }
}
