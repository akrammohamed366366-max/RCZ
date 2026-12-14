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
import com.example.data.RczImages
import com.example.data.RczSeedData
import com.example.data.SettingsPreferences
import com.example.firebase.AuthManager
import com.example.firebase.RczAiRepository
import com.example.firebase.RczFirebaseRepository
import com.example.model.ActivityEvent
import com.example.model.AdminSubmission
import com.example.model.AppNotification
import com.example.model.AppSettings
import com.example.model.AchievementBadge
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
import com.example.model.SubmissionStatus
import com.example.model.Tournament
import com.example.model.UpcomingCompetition
import com.example.model.UserProfile
import com.example.model.WithdrawalRecord
import com.example.notifications.StudyReminderScheduler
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
    val firebaseUid: String? = null,
    val isAdmin: Boolean = false,
    val aiGeneratingDeck: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val profile: UserProfile = RczSeedData.initialProfile.copy(isPremium = false),
    val settings: AppSettings = AppSettings(),
    val decks: List<Deck> = RczSeedData.initialDecks,
    val products: List<MarketplaceProduct> = RczSeedData.initialProducts,
    val featuredProducts: List<MarketplaceProduct> = RczSeedData.initialProducts
        .sortedByDescending { it.salesCount }
        .take(10),
    val selectedMarketplaceCategory: String = "الكل",
    val isLoadingMoreProducts: Boolean = false,
    val hasMoreMarketplaceProducts: Boolean = true,
    val leaderboard: List<LeaderboardEntry> = RczSeedData.leaderboard,
    val friends: List<FriendProfile> = RczSeedData.initialFriends,
    val friendStreaks: List<FriendStreak> = RczSeedData.friendStreaks,
    val activeBattles: List<QuizBattle> = RczSeedData.activeBattles,
    val tournaments: List<Tournament> = RczSeedData.initialTournaments,
    val upcomingCompetition: UpcomingCompetition? = null,
    val badges: List<AchievementBadge> = RczSeedData.badges,
    val activities: List<ActivityEvent> = RczSeedData.initialActivities,
    val adminSubmissions: List<AdminSubmission> = emptyList(),
    val notifications: List<AppNotification> = RczSeedData.initialNotifications,
    val examQuestions: List<ExamQuestion> = RczSeedData.examQuestions,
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
)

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
    private var studyCardsListenerJob: Job? = null
    private var submissionsListenerJob: Job? = null
    private var publicListenersJob: Job? = null
    private var marketplaceSubjectJob: Job? = null
    private var marketplacePageJob: Job? = null
    private var productDetailJob: Job? = null
    private var lastObservedUid: String? = null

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
        handleAuthStateChanged(auth.currentUser)
        auth.addAuthStateListener(authStateListener)
    }

    override fun onCleared() {
        auth.removeAuthStateListener(authStateListener)
        submissionsListenerJob?.cancel()
        studyCardsListenerJob?.cancel()
        marketplaceSubjectJob?.cancel()
        marketplacePageJob?.cancel()
        productDetailJob?.cancel()
        userListenersJob?.cancel()
        publicListenersJob?.cancel()
        super.onCleared()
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

    private fun startPublicListeners() {
        if (auth.currentUser == null) return
        publicListenersJob?.cancel()
        publicListenersJob = viewModelScope.launch {
            launch {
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
            launch {
                selectMarketplaceCategory(_uiState.value.selectedMarketplaceCategory)
            }
            launch {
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
            launch {
                firebaseRepo.observeDailyLeaderboard(auth.currentUser?.uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "DailyStats leaderboard listener skipped: ${e.message}")
                    }
                    .collect { entries ->
                        if (entries.isNotEmpty()) {
                            val uid = auth.currentUser?.uid
                            val merged = buildMergedLeaderboard(entries, uid)
                            _uiState.update { it.copy(leaderboard = merged) }
                        }
                    }
            }
            launch {
                firebaseRepo.observeNextUpcomingCompetition()
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Upcoming competition listener skipped: ${e.message}")
                    }
                    .collect { comp ->
                        _uiState.update { it.copy(upcomingCompetition = comp) }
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
        submissionsListenerJob?.cancel()
        userListenersJob?.cancel()

        if (user == null) {
            publicListenersJob?.cancel()
            marketplaceSubjectJob?.cancel()
            marketplacePageJob?.cancel()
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
                    profile = RczSeedData.initialProfile.copy(
                        firstName = "طالب",
                        fullName = "حساب زائر (Free)",
                        email = "",
                        isPremium = false,
                    ),
                    decks = RczSeedData.initialDecks,
                    friends = RczSeedData.initialFriends,
                    friendStreaks = RczSeedData.friendStreaks,
                    activeBattles = RczSeedData.activeBattles,
                    activities = RczSeedData.initialActivities,
                    badges = RczSeedData.badges,
                    adminSubmissions = emptyList(),
                    myListings = emptyList(),
                    paymentMethods = emptyList(),
                    withdrawals = emptyList(),
                    isUploadingAvatar = false,
                    deletingListingId = null,
                    isSubmittingSupport = false,
                    pendingQueueCount = 0,
                    rejectedQueueCount = 0,
                )
            }
            refreshMergedCatalog()
            refreshMergedTournaments()
            return
        }

        val uid = user.uid
        var adminStatus = firebaseRepo.isAdminUser(user)
        val initialDisplayName = user.displayName?.trim()?.ifBlank { null }
            ?: RczSeedData.initialProfile.fullName
        val initialFirstName = initialDisplayName.split(" ").firstOrNull()?.ifBlank { null }
            ?: RczSeedData.initialProfile.firstName

        _uiState.update { state ->
            state.copy(
                isSignedIn = true,
                firebaseUid = uid,
                isAdmin = adminStatus,
                profile = state.profile.copy(
                    firstName = initialFirstName,
                    fullName = initialDisplayName,
                    email = user.email.orEmpty(),
                    avatarUrl = user.photoUrl?.toString() ?: state.profile.avatarUrl,
                ),
            )
        }

        startPublicListeners()
        startSubmissionsListener(uid, adminStatus)

        userListenersJob = viewModelScope.launch {
            firebaseRepo.ensureUserProfileAndSeedIfNeeded(user)
                .onFailure { err ->
                    Log.w(TAG, "Profile seed check warning: ${err.message}")
                }

            launch {
                firebaseRepo.observeUserProfile(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "User profile listener stopped: ${e.message}")
                    }
                    .collect { snapshot ->
                        if (snapshot != null) {
                            bookmarkedIds = bookmarkedIds + snapshot.bookmarkedProductIds
                            purchasedIds = snapshot.purchasedProductIds
                            joinedTournamentIds = snapshot.joinedCompetitionIds
                            val nextAdmin = firebaseRepo.isAdminUser(user) || snapshot.role == "admin"
                            if (nextAdmin != adminStatus) {
                                adminStatus = nextAdmin
                                startSubmissionsListener(uid, adminStatus)
                            }
                            _uiState.update {
                                it.copy(
                                    profile = snapshot.profile.copy(sellerBadge = it.profile.sellerBadge),
                                    isAdmin = nextAdmin,
                                )
                            }
                            refreshMergedCatalog()
                            refreshMergedTournaments()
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
                            refreshMergedCatalog()
                        }
                    }
            }

            launch {
                firebaseRepo.observeUserDecks(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "User decks listener stopped: ${e.message}")
                    }
                    .collect { remoteDecks ->
                        _uiState.update { it.copy(decks = remoteDecks) }
                    }
            }

            launch {
                firebaseRepo.observeUserActivities(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "User activities listener stopped: ${e.message}")
                    }
                    .collect { remoteActivities ->
                        _uiState.update { it.copy(activities = remoteActivities) }
                    }
            }

            launch {
                firebaseRepo.observeUserBadges(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "User badges listener stopped: ${e.message}")
                    }
                    .collect { remoteBadges ->
                        _uiState.update { it.copy(badges = remoteBadges) }
                    }
            }

            launch {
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

            launch {
                firebaseRepo.observeMySellerListings(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "My seller listings listener stopped: ${e.message}")
                    }
                    .collect { listings ->
                        _uiState.update { it.copy(myListings = listings) }
                    }
            }

            launch {
                firebaseRepo.observeFriends(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Friends listener stopped: ${e.message}")
                    }
                    .collect { remoteFriends ->
                        val resolvedFriends = remoteFriends.ifEmpty { RczSeedData.initialFriends }
                        _uiState.update { cur ->
                            val myStreak = cur.profile.currentStreakDays
                            val myEntry = FriendStreak(
                                name = cur.profile.firstName,
                                avatarUrl = cur.profile.avatarUrl,
                                daysLabel = "$myStreak أيام",
                                isCurrentUser = true,
                            )
                            val friendEntries = resolvedFriends.take(2).map { f ->
                                FriendStreak(
                                    name = f.name.split(" ").firstOrNull() ?: f.name,
                                    avatarUrl = f.avatarUrl,
                                    daysLabel = "${f.streakDays} يوم",
                                )
                            }
                            cur.copy(
                                friends = resolvedFriends,
                                friendStreaks = friendEntries + myEntry,
                            )
                        }
                    }
            }

            launch {
                firebaseRepo.observeUserBattles(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Battles listener stopped: ${e.message}")
                    }
                    .collect { remoteBattles ->
                        val merged = (remoteBattles + RczSeedData.activeBattles)
                            .distinctBy { it.id }
                        _uiState.update { it.copy(activeBattles = merged) }
                    }
            }

            launch {
                firebaseRepo.observePaymentMethods(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Payment methods listener stopped: ${e.message}")
                    }
                    .collect { methods ->
                        _uiState.update { it.copy(paymentMethods = methods) }
                    }
            }

            launch {
                firebaseRepo.observeMyWithdrawals(uid)
                    .catch { e ->
                        if (e is CancellationException) throw e
                        Log.w(TAG, "Withdrawals listener stopped: ${e.message}")
                    }
                    .collect { list ->
                        _uiState.update { it.copy(withdrawals = list) }
                    }
            }
        }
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
        val activeCategory = _uiState.value.selectedMarketplaceCategory
        val mergedById = LinkedHashMap<String, MarketplaceProduct>()
        (remoteProducts + pagedRemoteProducts).forEach { mergedById[it.id] = it }
        RczSeedData.initialProducts.forEach { seed ->
            if (activeCategory == "الكل" || seed.subject == activeCategory) {
                mergedById.putIfAbsent(seed.id, seed)
            }
        }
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

        val featuredMap = LinkedHashMap<String, MarketplaceProduct>()
        remoteFeaturedProducts.forEach { featuredMap[it.id] = it }
        RczSeedData.initialProducts.forEach { seed ->
            featuredMap.putIfAbsent(seed.id, seed)
        }
        val finalFeatured = featuredMap.values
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
            ?: RczSeedData.initialProducts.find { it.id == productId }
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
        val mergedById = LinkedHashMap<String, Tournament>()
        remoteTournaments.forEach { mergedById[it.id] = it }
        RczSeedData.initialTournaments.forEach { seed ->
            mergedById.putIfAbsent(seed.id, seed)
        }
        val finalTournaments = mergedById.values.map { tour ->
            tour.copy(joined = tour.id in joinedTournamentIds)
        }
        _uiState.update { it.copy(tournaments = finalTournaments) }
    }

    private fun buildMergedLeaderboard(
        remote: List<LeaderboardEntry>,
        currentUid: String?,
    ): List<LeaderboardEntry> {
        val combined = ArrayList<LeaderboardEntry>(remote.size + RczSeedData.leaderboard.size)
        combined.addAll(remote)
        RczSeedData.leaderboard.forEach { seed ->
            if (!seed.isCurrentUser && combined.none { it.name == seed.name }) {
                combined.add(seed)
            }
        }
        return combined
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
                .onFailure { e -> reportError(e.message ?: "تعذر تحديث الاسم.") }
        }
    }

    fun uploadProfileAvatar(uri: Uri) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError("سجل الدخول بحساب Google أولاً لتغيير الصورة الشخصية.")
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
                    reportStatus("تم تحديث الصورة الشخصية بنجاح")
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isUploadingAvatar = false) }
                    reportError(e.message ?: "تعذر رفع الصورة الشخصية.")
                }
        }
    }

    fun deleteMyListing(productId: String) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError("سجل الدخول بحساب Google أولاً.")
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
                    reportStatus("تم حذف المنتج بنجاح")
                }
                .onFailure { e ->
                    _uiState.update { it.copy(deletingListingId = null) }
                    reportError(e.message ?: "تعذر حذف المنتج.")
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
        firebaseRepo.createRegisteredUserProfile(uid, fullName, email)

    fun setPremium(
        isPremium: Boolean,
        billingCycle: String = _uiState.value.profile.billingCycle,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            reportError("يجب تسجيل الدخول بحساب Google لتفعيل باقة RCZ Premium.")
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
                        reportStatus("تم تفعيل RCZ Premium بنجاح")
                    }
                    onComplete(true)
                }
                .onFailure { e ->
                    reportError(e.message ?: "تعذر حفظ اشتراك Premium في السحابة.")
                    onComplete(false)
                }
        }
    }

    fun joinTournament(tournamentId: String) {
        val state = _uiState.value
        val uid = auth.currentUser?.uid
        if (uid == null || !state.profile.isPremium) {
            reportError("الانضمام للبطولات متاح لمشتركي RCZ Premium فقط.")
            return
        }
        if (tournamentId in joinedTournamentIds) return
        val tour = state.tournaments.find { it.id == tournamentId } ?: return
        val updatedJoined = joinedTournamentIds + tournamentId
        joinedTournamentIds = updatedJoined
        val act = ActivityEvent(
            id = "act-${System.currentTimeMillis()}",
            description = "انضممت إلى ${tour.title}",
            timeLabel = "الآن",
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
                .onFailure { e -> reportError(e.message ?: "تعذر تسجيل الانضمام للبطولة.") }
        }
    }

    fun startBattleChallenge(
        deckId: String,
        friend: FriendProfile,
        durationMinutes: Int,
    ): Boolean {
        val state = _uiState.value
        val uid = auth.currentUser?.uid
        if (uid == null || !state.profile.isPremium) {
            reportError("تحديات 1v1 متاحة لمشتركي RCZ Premium فقط.")
            return false
        }
        val deck = state.decks.find { it.id == deckId } ?: state.decks.firstOrNull()
        val resolvedDeckId = deck?.id ?: deckId.ifBlank { "default" }
        val resolvedDeckTitle = deck?.title ?: "اختبار سريع"
        val resolvedSubject = deck?.subject ?: "عام"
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
            description = "بدأت تحدي Quiz Battle ضد ${friend.name} في $resolvedSubject",
            timeLabel = "الآن",
        )
        _uiState.update { cur ->
            cur.copy(
                activeBattles = listOf(newBattle) + cur.activeBattles,
                activities = listOf(act) + cur.activities,
                statusMessage = "تم إرسال التحدي إلى ${friend.name}!",
            )
        }
        viewModelScope.launch {
            firebaseRepo.createBattle(uid, newBattle, resolvedDeckTitle)
                .onFailure { e -> reportError(e.message ?: "تعذر حفظ التحدي في Firestore.") }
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
        if (!_uiState.value.profile.isPremium && _uiState.value.decks.size >= 3) {
            reportError("وصلت للحد الأقصى (3 Decks) — ترقي لـ Premium")
            return
        }
        val cleanTitle = title.trim().ifEmpty { "مجموعة جديدة" }
        val cleanSubject = subject.trim().ifEmpty { "عام" }
        val validCards = cards
            .filter { it.question.isNotBlank() && it.answer.isNotBlank() }
            .ifEmpty {
                listOf(
                    Flashcard(
                        id = "m-1-${System.currentTimeMillis()}",
                        question = "سؤال تمهيدي في $cleanTitle",
                        answer = "أضف أو راجع إجابتك لتثبيت المفهوم الأساسي.",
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
            lastReviewedLabel = "الآن",
            progressPercent = 0,
            cards = validCards,
            lastStudiedMillis = now,
        )
        _uiState.update { state ->
            state.copy(
                decks = listOf(newDeck) + state.decks,
                statusMessage = "تم إنشاء Deck جديد بنجاح",
            )
        }
        val uid = auth.currentUser?.uid
        if (uid != null) {
            viewModelScope.launch {
                firebaseRepo.saveDeck(uid, newDeck, aiGenerated = false)
                    .onFailure { e -> reportError(e.message ?: "تعذر حفظ المجموعة.") }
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
        val uid = auth.currentUser?.uid
        if (uid == null || !_uiState.value.profile.isPremium) {
            reportError("ميزة Premium")
            return
        }
        if (_uiState.value.aiGeneratingDeck) return
        val cleanTitle = topicTitle.trim().ifEmpty { "ملخص الذكاء الاصطناعي" }
        val cleanSubject = subject.trim().ifEmpty { "عام" }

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
                        lastReviewedLabel = "الآن",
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
                                    statusMessage = "تم إنشاء ${generatedCards.size} بطاقة بالذكاء الاصطناعي!",
                                )
                            }
                            firebaseRepo.addActivity(
                                uid,
                                ActivityEvent(
                                    id = "ai-$now",
                                    description = "أنشأت «${newDeck.title}» بالذكاء الاصطناعي (${generatedCards.size} بطاقات)",
                                    timeLabel = "الآن",
                                ),
                            )
                            onSuccess(newDeck.id)
                        }
                        .onFailure { e ->
                            reportError(e.message ?: "تعذر حفظ المجموعة المولدة في Firestore.")
                        }
                }.onFailure { e ->
                    reportError(e.message ?: "تعذر توليد البطاقات بالذكاء الاصطناعي.")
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
                .onFailure { e -> reportError(e.message ?: "تعذر تعديل اسم المجموعة.") }
        }
    }

    fun deleteDeck(deckId: String) {
        _uiState.update { state ->
            state.copy(decks = state.decks.filterNot { it.id == deckId })
        }
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.deleteDeck(uid, deckId)
                .onFailure { e -> reportError(e.message ?: "تعذر حذف المجموعة.") }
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
                        lastReviewedLabel = "اليوم",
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
            description = "أتممت مراجعة $cardCount بطاقة في $deckTitle ($accuracyPercent%)",
            timeLabel = "الآن",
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
        if (cards.size < 2) return state.examQuestions

        val fallbackPool = (
            cards.map { it.answer } +
                state.decks.flatMap { it.cards }.map { it.answer } +
                RczSeedData.examQuestions.flatMap { it.options }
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
                rawOptions.add("خيار مراجعة ${rawOptions.size + 1}")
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
                topic = deck?.subject?.ifBlank { null } ?: "عام",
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
            description = "أنهيت اختبار Exam Mode بنتيجة $scorePercent% (+$earnedCoins Coins)",
            timeLabel = "الآن",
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
        if (_uiState.value.purchaseInProgress) return
        val target = _uiState.value.activeProductDetail?.takeIf { it.id == productId }
            ?: _uiState.value.products.find { it.id == productId }
            ?: _uiState.value.featuredProducts.find { it.id == productId }
            ?: return
        if (target.isPurchased) {
            onPurchaseComplete(_uiState.value.lastPurchasedOrderId ?: "existing-${target.id}")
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
            totalCards = 12,
            dueToday = 12,
            lastReviewedLabel = "تم الشراء الآن",
            progressPercent = 0,
            cards = listOf(
                Flashcard("p1-${target.id}", "المفهوم الأساسي الأول في ${target.title}", target.description, target.coverUrl),
                Flashcard("p2-${target.id}", "أهم نقاط المراجعة في ${target.subject}", target.moreDescription, target.coverUrl),
            ),
        )
        val act = ActivityEvent(
            id = "buy-${System.currentTimeMillis()}",
            description = "اشتريت ${target.title} (${target.priceEgp} جنيه)",
            timeLabel = "الآن",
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
            val localOrderId = "ord-local-${target.id}"
            _uiState.update { it.copy(purchaseInProgress = false, lastPurchasedOrderId = localOrderId) }
            onPurchaseComplete(localOrderId)
            return
        }
        viewModelScope.launch {
            firebaseRepo.recordPurchase(uid, target, nextPurchased.toList(), importedDeck, act)
                .onSuccess { orderId ->
                    _uiState.update {
                        it.copy(
                            purchaseInProgress = false,
                            lastPurchasedOrderId = orderId,
                        )
                    }
                    onPurchaseComplete(orderId)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(purchaseInProgress = false) }
                    reportError(e.message ?: "تعذر مزامنة عملية الشراء.")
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
            _uiState.update { it.copy(uploadErrorMessage = "يجب تسجيل الدخول بحساب Google لرفع صورة الغلاف.") }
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
                        uploadErrorMessage = err.message ?: "تعذر رفع صورة الغلاف إلى Firebase Storage.",
                    )
                }
            }
        }
    }

    fun uploadMarketplaceFile(uri: Uri, fileName: String) {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            _uiState.update { it.copy(uploadErrorMessage = "يجب تسجيل الدخول بحساب Google لرفع الملف.") }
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
                        uploadErrorMessage = err.message ?: "تعذر رفع الملف إلى Firebase Storage.",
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
        val uid = auth.currentUser?.uid
        if (uid == null) {
            reportError("يجب تسجيل الدخول بحساب Google لرفع المحتوى للمراجعة في المتجر.")
            return
        }
        val cleanTitle = title.trim().ifEmpty { "ملخص دراسي جديد" }
        val resolvedCover = coverUrl?.takeIf { it.isNotBlank() } ?: RczImages.MARKET_ANATOMY
        val resolvedFile = fileUrl?.takeIf { it.isNotBlank() }.orEmpty()
        val newSubmission = AdminSubmission(
            id = "sub-${System.currentTimeMillis()}",
            title = cleanTitle,
            meta = "${fileName.ifBlank { "notes.pdf" }} • جاهز للمراجعة",
            sellerName = _uiState.value.profile.fullName,
            sellerAvatar = _uiState.value.profile.avatarUrl,
            sellerBadge = SellerBadge.VERIFIED,
            subject = subject,
            submittedAgo = "الآن",
            priceEgp = priceEgp,
            plagiarismPercent = 2,
            similarDetected = false,
            coverUrl = resolvedCover,
            previewHeading = cleanTitle,
            previewBody = description.trim().ifEmpty { "ملف مراجعة مقدم من الطالب للمتجر." },
            sellerId = uid,
            fileUrl = resolvedFile,
        )
        val act = ActivityEvent(
            id = "up-${System.currentTimeMillis()}",
            description = "أرسلت «${newSubmission.title}» للمراجعة في المتجر",
            timeLabel = "الآن",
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
                        )
                    }
                    onSuccess()
                }
                .onFailure { e ->
                    val err = e.message ?: "تعذر رفع الطلب إلى قاعدة البيانات."
                    _uiState.update { it.copy(isSubmittingUpload = false, uploadErrorMessage = err) }
                    reportError(err)
                }
        }
    }

    fun approveSubmission(submissionId: String) {
        if (!_uiState.value.isAdmin) {
            reportError("صلاحية اعتماد المحتوى متاحة فقط لحساب المشرف (${RczFirebaseRepository.ADMIN_EMAIL}).")
            return
        }
        val sub = _uiState.value.adminSubmissions.find { it.id == submissionId } ?: return
        if (sub.status != SubmissionStatus.PENDING) return
        val publishedProduct = MarketplaceProduct(
            id = sub.id,
            title = sub.title,
            subject = sub.subject,
            shortSubtitle = sub.previewHeading,
            description = sub.previewBody,
            moreDescription = "تمت مراجعته واعتماده عبر لوحة إدارة RCZ.",
            priceEgp = sub.priceEgp,
            sellerName = sub.sellerName,
            sellerShortName = sub.sellerName,
            sellerAvatar = sub.sellerAvatar,
            sellerBadge = sub.sellerBadge,
            rating = 5.0,
            reviewCount = 0,
            pagesMeta = sub.meta.substringBefore("•").trim(),
            formatMeta = "PDF + Deck",
            updatedMeta = "منشور الآن",
            coverUrl = sub.coverUrl,
            isFeatured = false,
            sellerId = sub.sellerId.ifBlank { "rcz_official" },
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
                .onFailure { e -> reportError(e.message ?: "تعذر اعتماد الطلب في Firestore.") }
        }
    }

    fun rejectSubmission(submissionId: String, reason: String) {
        if (!_uiState.value.isAdmin) {
            reportError("صلاحية رفض المحتوى متاحة فقط لحساب المشرف (${RczFirebaseRepository.ADMIN_EMAIL}).")
            return
        }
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
                .onFailure { e -> reportError(e.message ?: "تعذر رفض الطلب في Firestore.") }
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
            },
            onSignOutComplete = onComplete,
        )
    }

    fun sendPasswordReset(onResult: (Boolean, String) -> Unit) {
        val email = auth.currentUser?.email ?: _uiState.value.profile.email
        if (email.isBlank()) {
            val msg = "لا يوجد بريد إلكتروني مرتبط بحسابك الحالي. سجل الدخول بحساب Google أولاً."
            reportError(msg)
            onResult(false, msg)
            return
        }
        viewModelScope.launch {
            firebaseRepo.sendPasswordResetEmail(email)
                .onSuccess {
                    val msg = "تم إرسال رابط تغيير كلمة المرور إلى $email"
                    reportStatus(msg)
                    onResult(true, msg)
                }
                .onFailure { e ->
                    val msg = e.message ?: "تعذر إرسال رابط إعادة تعيين كلمة المرور."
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
            reportError("يجب تسجيل الدخول لحفظ طريقة السحب.")
            onComplete(false)
            return
        }
        _uiState.update { it.copy(isSubmittingSupport = true) }
        viewModelScope.launch {
            firebaseRepo.savePaymentMethod(uid, type, label, accountNumber, holderName, isDefault)
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportStatus("تمت إضافة طريقة الدفع بنجاح")
                    onComplete(true)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportError(e.message ?: "تعذر حفظ طريقة الدفع.")
                    onComplete(false)
                }
        }
    }

    fun deletePaymentMethod(methodId: String) {
        val uid = auth.currentUser?.uid ?: return
        viewModelScope.launch {
            firebaseRepo.deletePaymentMethod(uid, methodId)
                .onSuccess { reportStatus("تم حذف طريقة الدفع") }
                .onFailure { e -> reportError(e.message ?: "تعذر حذف طريقة الدفع.") }
        }
    }

    fun requestWithdrawal(
        amountEgp: Int,
        method: PayoutMethod,
        onComplete: (Boolean) -> Unit = {},
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            reportError("سجل الدخول بحساب Google أولاً لسحب الأرباح.")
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
            firebaseRepo.requestWithdrawal(uid, amountEgp, method.label, masked)
                .onSuccess {
                    _uiState.update { cur ->
                        cur.copy(
                            isSubmittingSupport = false,
                            profile = cur.profile.copy(
                                withdrawableEgp = (cur.profile.withdrawableEgp - amountEgp).coerceAtLeast(0),
                            ),
                        )
                    }
                    reportStatus("تم إرسال طلب سحب $amountEgp جنيه بنجاح")
                    onComplete(true)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportError(e.message ?: "تعذر تقديم طلب السحب.")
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
            reportError("يجب تسجيل الدخول أولاً لإرسال بلاغ.")
            onComplete(false)
            return
        }
        _uiState.update { it.copy(isSubmittingSupport = true) }
        viewModelScope.launch {
            firebaseRepo.submitBugReport(uid, category, title, description, includeDeviceInfo, deviceInfo)
                .onSuccess {
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportStatus("تم إرسال البلاغ بنجاح، شكراً لمساهمتك!")
                    onComplete(true)
                }
                .onFailure { e ->
                    _uiState.update { it.copy(isSubmittingSupport = false) }
                    reportError(e.message ?: "تعذر إرسال البلاغ.")
                    onComplete(false)
                }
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
