package com.example.firebase

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.data.RczSeedData
import com.example.model.AchievementBadge
import com.example.model.ActivityEvent
import com.example.model.AdminBugReportItem
import com.example.model.AdminOrderSummary
import com.example.model.AdminReportItem
import com.example.model.AdminSubmission
import com.example.model.AdminUserSummary
import com.example.model.AdminWithdrawalItem
import com.example.model.AppGlobalConfig
import com.example.model.Deck
import com.example.model.DeckAccent
import com.example.model.Flashcard
import com.example.model.FriendProfile
import com.example.model.LeaderboardEntry
import com.example.model.MarketplaceProduct
import com.example.model.PayoutMethod
import com.example.model.ProductReview
import com.example.model.QuizBattle
import com.example.model.SellerBadge
import com.example.model.SellerPublicProfile
import com.example.model.StarterCard
import com.example.model.SubmissionStatus
import com.example.model.Tournament
import com.example.model.UpcomingCompetition
import com.example.model.UserProfile
import com.example.model.WithdrawalRecord
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import com.google.firebase.storage.storage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class FirestoreUserSnapshot(
    val profile: UserProfile,
    val role: String,
    val suspended: Boolean = false,
    val bookmarkedProductIds: Set<String>,
    val purchasedProductIds: Set<String>,
    val joinedCompetitionIds: Set<String>,
)

data class MarketplacePageResult(
    val items: List<MarketplaceProduct>,
    val lastSnapshot: DocumentSnapshot?,
    val hasMore: Boolean,
)

private data class CardRecord(
    val deckId: String,
    val card: Flashcard,
)

class RczFirebaseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    companion object {
        private const val TAG = "RczFirebaseRepo"
        const val ADMIN_EMAIL = "akrammohamed366366@gmail.com"
    }

    fun isAdminUser(user: FirebaseUser?): Boolean =
        user?.email?.equals(ADMIN_EMAIL, ignoreCase = true) == true && user.isEmailVerified

    private fun requireUid(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("يجب تسجيل الدخول بحساب Google أولاً.")

    private fun sanitizeId(raw: String, prefix: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .take(100)
            .ifBlank { "${prefix}-${System.currentTimeMillis()}" }
        return cleaned
    }

    private fun accentToHex(accent: DeckAccent): String = when (accent) {
        DeckAccent.BLUE -> "#4E8EF7"
        DeckAccent.VIOLET -> "#8B5CF6"
        DeckAccent.GREEN -> "#22C55E"
        DeckAccent.ORANGE -> "#F97316"
        DeckAccent.GOLD -> "#EAB308"
    }

    private fun hexToAccent(hex: String?): DeckAccent = when (hex?.uppercase()) {
        "#8B5CF6" -> DeckAccent.VIOLET
        "#22C55E" -> DeckAccent.GREEN
        "#F97316" -> DeckAccent.ORANGE
        "#EAB308" -> DeckAccent.GOLD
        else -> DeckAccent.BLUE
    }

    private fun roundTwoDecimals(value: Double): Double =
        (value * 100.0).roundToInt() / 100.0

    suspend fun ensureUserProfileAndSeedIfNeeded(
        user: FirebaseUser,
        config: AppGlobalConfig = AppGlobalConfig(),
    ): Result<Unit> {
        val uid = user.uid
        if (uid.isBlank()) return Result.failure(IllegalArgumentException("UID فارغ"))
        val docRef = db.collection("users").document(uid)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val displayName = user.displayName?.trim()?.take(120)?.ifBlank { null }
                    ?: user.email?.substringBefore("@")?.trim()?.take(120)?.ifBlank { null }
                    ?: "طالب RCZ"
                val email = user.email?.trim()?.take(200).orEmpty()
                val avatar = user.photoUrl?.toString()?.take(500).orEmpty()
                val welcomeCoins = config.welcomeCoins.coerceIn(0, 100000)
                val dailyGoal = config.defaultDailyGoal.coerceIn(1, 1000)

                val statsPayload = mapOf(
                    "totalCardsStudied" to 0,
                    "longestStreak" to 0,
                    "currentStreak" to 0,
                    "lastStudiedDate" to FieldValue.serverTimestamp(),
                    "accuracy" to 0,
                    "battlesWon" to 0,
                    "todayCards" to 0,
                )

                val payload = mapOf(
                    "name" to displayName,
                    "email" to email,
                    "plan" to "free",
                    "coins" to welcomeCoins,
                    "role" to "user",
                    "suspended" to false,
                    "premiumSince" to null,
                    "stats" to statsPayload,
                    "avatarUrl" to avatar,
                    "billingCycle" to "annual",
                    "dailyGoal" to dailyGoal,
                    "sellerSalesCount" to 0,
                    "sellerEarningsEgp" to 0,
                    "withdrawableEgp" to 0,
                    "bookmarkedProductIds" to emptyList<String>(),
                    "purchasedProductIds" to emptyList<String>(),
                    "joinedCompetitionIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                syncPublicSellerProfile(uid, displayName, avatar, SellerBadge.NEW)
                seedDefaultBadgesIfMissing(uid)
            } else {
                val existingName = snap.getString("name")?.takeIf { it.isNotBlank() }
                    ?: user.displayName?.trim()?.take(120)
                    ?: "طالب RCZ"
                val existingAvatar = snap.getString("avatarUrl") ?: snap.getString("photoUrl") ?: ""
                syncPublicSellerProfile(uid, existingName, existingAvatar, SellerBadge.NEW)
                seedDefaultBadgesIfMissing(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun checkUserDocumentExists(uid: String): Boolean {
        if (uid.isBlank()) return false
        return try {
            db.collection("users").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/$uid")
            false
        }
    }

    suspend fun createRegisteredUserProfile(
        uid: String,
        fullName: String,
        email: String,
        config: AppGlobalConfig = AppGlobalConfig(),
    ): Result<Unit> {
        if (uid.isBlank()) return Result.failure(IllegalArgumentException("UID فارغ"))
        val docRef = db.collection("users").document(uid)
        return try {
            if (!docRef.get().await().exists()) {
                val cleanName = fullName.trim().take(120)
                    .ifBlank { email.substringBefore("@").trim().take(120) }
                    .ifBlank { "طالب RCZ" }
                val cleanEmail = email.trim().take(200)
                val welcomeCoins = config.welcomeCoins.coerceIn(0, 100000)
                val dailyGoal = config.defaultDailyGoal.coerceIn(1, 1000)
                val statsPayload = mapOf(
                    "totalCardsStudied" to 0,
                    "longestStreak" to 0,
                    "currentStreak" to 0,
                    "lastStudiedDate" to FieldValue.serverTimestamp(),
                    "accuracy" to 0,
                    "battlesWon" to 0,
                    "todayCards" to 0,
                )
                val payload = mapOf(
                    "name" to cleanName,
                    "email" to cleanEmail,
                    "plan" to "free",
                    "coins" to welcomeCoins,
                    "role" to "user",
                    "suspended" to false,
                    "premiumSince" to null,
                    "stats" to statsPayload,
                    "avatarUrl" to "",
                    "billingCycle" to "annual",
                    "dailyGoal" to dailyGoal,
                    "sellerSalesCount" to 0,
                    "sellerEarningsEgp" to 0,
                    "withdrawableEgp" to 0,
                    "bookmarkedProductIds" to emptyList<String>(),
                    "purchasedProductIds" to emptyList<String>(),
                    "joinedCompetitionIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
                syncPublicSellerProfile(uid, cleanName, "", SellerBadge.NEW)
                seedDefaultBadgesIfMissing(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<FirestoreUserSnapshot?> = flow {
        if (userId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null else snapshot.toUserSnapshot()
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeUserDecks(userId: String): Flow<List<Deck>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val decksFlow = db.collection("decks")
            .whereEqualTo("ownerId", userId)
            .snapshots()
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, "decks")
                }
                throw error
            }

        val cardsFlow = db.collection("cards")
            .whereEqualTo("ownerId", userId)
            .snapshots()
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, "cards")
                }
                throw error
            }

        emitAll(
            combine(decksFlow, cardsFlow) { decksSnap, cardsSnap ->
                val cardsByDeck = cardsSnap.documents
                    .mapNotNull { it.toCardRecordOrNull() }
                    .sortedBy { it.card.dueDateMillis }
                    .groupBy(keySelector = { it.deckId }, valueTransform = { it.card })

                decksSnap.documents
                    .mapNotNull { doc ->
                        val deckId = doc.id
                        val deckCards = cardsByDeck[deckId].orEmpty()
                        doc.toDeckOrNull(deckCards)
                    }
                    .sortedByDescending { it.lastStudiedMillis }
            },
        )
    }

    fun observeCardsForDeck(userId: String, deckId: String): Flow<List<Flashcard>> = flow {
        if (userId.isBlank() || deckId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val safeDeckId = sanitizeId(deckId, "deck")
        emitAll(
            db.collection("cards")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .mapNotNull { it.toCardRecordOrNull() }
                        .filter { it.deckId == safeDeckId }
                        .map { it.card }
                        .sortedBy { it.dueDateMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, "cards")
                    }
                    throw error
                },
        )
    }

    fun observeUserActivities(userId: String): Flow<List<ActivityEvent>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val activitiesFlow = db.collection("users").document(userId).collection("activities")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, "users/$userId/activities")
                }
                throw error
            }

        val activityAliasFlow = db.collection("users").document(userId).collection("activity")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                val toLog = firestoreError ?: (error as? Exception)
                if (toLog != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(toLog, OperationType.LIST, "users/$userId/activity")
                }
                throw error
            }

        emitAll(
            combine(activitiesFlow, activityAliasFlow) { primarySnap, aliasSnap ->
                (aliasSnap.documents + primarySnap.documents)
                    .mapNotNull { doc ->
                        val desc = doc.getString("description")?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val ts = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                        val timeLabel = doc.getString("timeLabel") ?: formatLastStudied(doc.getTimestamp("createdAt"))
                        ts to ActivityEvent(
                            id = doc.id,
                            description = desc,
                            timeLabel = timeLabel,
                        )
                    }
                    .sortedByDescending { it.first }
                    .map { it.second }
                    .distinctBy { it.id }
                    .take(20)
            },
        )
    }

    fun observeUserBadges(userId: String): Flow<List<AchievementBadge>> = flow {
        if (userId.isBlank()) {
            emit(RczSeedData.badges)
            return@flow
        }
        val path = "users/$userId/badges"
        emitAll(
            db.collection("users").document(userId).collection("badges")
                .snapshots()
                .map { querySnap ->
                    if (querySnap.isEmpty) {
                        RczSeedData.badges
                    } else {
                        val remoteById = querySnap.documents.associate { doc ->
                            val seedMatch = RczSeedData.badges.find { it.id == doc.id }
                            val accentStr = doc.getString("accent")
                            val accent = DeckAccent.entries.firstOrNull { it.name == accentStr }
                                ?: seedMatch?.accent
                                ?: DeckAccent.BLUE
                            val desc = doc.getString("description") ?: seedMatch?.description.orEmpty()
                            doc.id to AchievementBadge(
                                id = doc.id,
                                shortLabel = doc.getString("shortLabel") ?: seedMatch?.shortLabel ?: doc.id,
                                title = doc.getString("title") ?: seedMatch?.title ?: doc.id,
                                description = desc,
                                unlocked = doc.getBoolean("unlocked") ?: seedMatch?.unlocked ?: false,
                                accent = accent,
                                condition = doc.getString("condition") ?: seedMatch?.condition ?: desc,
                            )
                        }
                        val merged = RczSeedData.badges.map { seed -> remoteById[seed.id] ?: seed }
                        val extra = remoteById.values.filter { r -> RczSeedData.badges.none { it.id == r.id } }
                        merged + extra
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeSellerBadge(userId: String): Flow<SellerBadge> = flow {
        if (userId.isBlank()) {
            emit(SellerBadge.NEW)
            return@flow
        }
        val path = "users/$userId/public/profile"
        emitAll(
            db.collection("users").document(userId)
                .collection("public").document("profile")
                .snapshots()
                .map { snap ->
                    val raw = snap.getString("badge") ?: SellerBadge.NEW.name
                    SellerBadge.entries.firstOrNull { it.name == raw } ?: SellerBadge.NEW
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeMySellerListings(userId: String): Flow<List<AdminSubmission>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "marketplace"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", userId)
                .snapshots()
                .map { querySnap ->
                    querySnap.documents
                        .sortedByDescending { it.getTimestamp("submittedAt")?.toDate()?.time ?: 0L }
                        .mapNotNull { it.toSubmissionOrNull() }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeFeaturedProducts(): Flow<List<MarketplaceProduct>> = flow {
        val path = "marketplace"
        val primaryFlow = db.collection(path)
            .whereEqualTo("status", "published")
            .orderBy("salesCount", Query.Direction.DESCENDING)
            .limit(10)
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapNotNull { it.toProductOrNull() }
            }
        try {
            emitAll(primaryFlow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = unwrapFirestoreError(e)
            if (firestoreError?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                Log.w(TAG, "Featured marketplace query fallback: ${firestoreError.message}")
                emitAll(
                    db.collection(path)
                        .whereEqualTo("status", "published")
                        .snapshots()
                        .map { querySnap ->
                            querySnap.documents
                                .mapNotNull { it.toProductOrNull() }
                                .sortedByDescending { it.salesCount }
                                .take(10)
                        },
                )
            } else {
                handleFirestoreError(firestoreError ?: e, OperationType.LIST, path)
                throw e
            }
        }
    }

    fun observePublicProducts(subject: String? = null): Flow<List<MarketplaceProduct>> = flow {
        val path = "marketplace"
        val baseQuery = db.collection(path).whereEqualTo("status", "published")
        val filteredQuery = if (!subject.isNullOrBlank() && subject != "الكل") {
            baseQuery.whereEqualTo("subject", subject)
        } else {
            baseQuery
        }
        val primaryFlow = filteredQuery
            .snapshots()
            .map { querySnap ->
                querySnap.documents
                    .mapNotNull { it.toProductOrNull() }
                    .sortedWith(
                        compareByDescending<MarketplaceProduct> { it.salesCount }
                            .thenByDescending { it.reviewCount },
                    )
            }
        try {
            emitAll(primaryFlow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = unwrapFirestoreError(e)
            if (firestoreError?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION &&
                !subject.isNullOrBlank() && subject != "الكل"
            ) {
                Log.w(TAG, "Subject filter query fallback: ${firestoreError.message}")
                emitAll(
                    baseQuery.snapshots().map { querySnap ->
                        querySnap.documents
                            .mapNotNull { it.toProductOrNull() }
                            .filter { it.subject == subject }
                            .sortedWith(
                                compareByDescending<MarketplaceProduct> { it.salesCount }
                                    .thenByDescending { it.reviewCount },
                            )
                    },
                )
            } else {
                handleFirestoreError(firestoreError ?: e, OperationType.LIST, path)
                throw e
            }
        }
    }

    suspend fun fetchMarketplacePage(
        subject: String? = null,
        lastSnapshot: DocumentSnapshot? = null,
        pageSize: Long = 6L,
    ): Result<MarketplacePageResult> {
        val path = "marketplace"
        return try {
            var query: Query = db.collection(path).whereEqualTo("status", "published")
            if (!subject.isNullOrBlank() && subject != "الكل") {
                query = query.whereEqualTo("subject", subject)
            }
            val orderedQuery = query.orderBy("salesCount", Query.Direction.DESCENDING)
            val pagedQuery = if (lastSnapshot != null) {
                orderedQuery.startAfter(lastSnapshot).limit(pageSize)
            } else {
                orderedQuery.limit(pageSize)
            }
            val snap = pagedQuery.get().await()
            val items = snap.documents.mapNotNull { it.toProductOrNull() }
            Result.success(
                MarketplacePageResult(
                    items = items,
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.documents.size >= pageSize.toInt(),
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val firestoreError = unwrapFirestoreError(e)
            if (firestoreError?.code == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                return try {
                    var fallbackQuery: Query = db.collection(path).whereEqualTo("status", "published")
                    if (!subject.isNullOrBlank() && subject != "الكل") {
                        fallbackQuery = fallbackQuery.whereEqualTo("subject", subject)
                    }
                    val pagedFallback = if (lastSnapshot != null) {
                        fallbackQuery.startAfter(lastSnapshot).limit(pageSize)
                    } else {
                        fallbackQuery.limit(pageSize)
                    }
                    val snap = pagedFallback.get().await()
                    val items = snap.documents.mapNotNull { it.toProductOrNull() }
                    Result.success(
                        MarketplacePageResult(
                            items = items,
                            lastSnapshot = snap.documents.lastOrNull(),
                            hasMore = snap.documents.size >= pageSize.toInt(),
                        ),
                    )
                } catch (inner: CancellationException) {
                    throw inner
                } catch (inner: Exception) {
                    handleFirestoreError(inner, OperationType.LIST, path)
                    Result.failure(inner)
                }
            }
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun fetchProductDetail(productId: String): Result<MarketplaceProduct?> {
        val safeId = productId.trim().take(128)
        if (safeId.isBlank()) return Result.success(null)
        val docPath = "marketplace/$safeId"
        return try {
            val snap = db.collection("marketplace").document(safeId).get().await()
            if (!snap.exists()) return Result.success(null)
            val baseProduct = snap.toProductOrNull() ?: return Result.success(null)
            val reviewsSnap = runCatching {
                db.collection("marketplace")
                    .document(safeId)
                    .collection("reviews")
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .get()
                    .await()
            }.getOrNull()
            val remoteReviews = reviewsSnap?.documents?.mapNotNull { doc ->
                val comment = doc.getString("comment") ?: return@mapNotNull null
                val reviewerName = doc.getString("reviewerName") ?: "RCZ"
                val ratingVal = (doc.get("rating") as? Number)?.toDouble() ?: 0.0
                ProductReview(
                    id = doc.id,
                    reviewerName = reviewerName,
                    reviewerAvatar = doc.getString("reviewerAvatar").orEmpty(),
                    rating = String.format(Locale.US, "%.1f ★", ratingVal),
                    comment = comment,
                )
            }.orEmpty()
            Result.success(
                if (remoteReviews.isNotEmpty()) {
                    baseProduct.copy(
                        reviews = remoteReviews,
                        reviewCount = maxOf(baseProduct.reviewCount, remoteReviews.size),
                    )
                } else {
                    baseProduct
                },
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchSellerPublicProfile(
        sellerId: String,
        fallbackProduct: MarketplaceProduct? = null,
    ): Result<SellerPublicProfile?> {
        val safeSellerId = sellerId.trim().take(128)
        if (safeSellerId.isBlank()) return Result.success(null)
        val publicPath = "users/$safeSellerId/public/profile"
        return try {
            val publicSnap = runCatching {
                db.collection("users").document(safeSellerId)
                    .collection("public").document("profile")
                    .get()
                    .await()
            }.getOrNull()
            if (publicSnap != null && publicSnap.exists()) {
                val badgeRaw = publicSnap.getString("badge") ?: SellerBadge.NEW.name
                val badge = SellerBadge.entries.firstOrNull { it.name == badgeRaw } ?: SellerBadge.NEW
                return Result.success(
                    SellerPublicProfile(
                        uid = safeSellerId,
                        name = publicSnap.getString("name") ?: fallbackProduct?.sellerName ?: "RCZ",
                        avatarUrl = publicSnap.getString("avatarUrl")
                            ?: fallbackProduct?.sellerAvatar
                            ?: "",
                        badge = badge,
                        salesCount = fallbackProduct?.salesCount ?: 0,
                        rating = fallbackProduct?.rating ?: 0.0,
                    ),
                )
            }
            if (auth.currentUser?.uid == safeSellerId) {
                val ownerSnap = db.collection("users").document(safeSellerId).get().await()
                if (ownerSnap.exists()) {
                    return Result.success(
                        SellerPublicProfile(
                            uid = safeSellerId,
                            name = ownerSnap.getString("name") ?: fallbackProduct?.sellerName ?: "RCZ",
                            avatarUrl = ownerSnap.getString("avatarUrl")
                                ?: fallbackProduct?.sellerAvatar
                                ?: "",
                            badge = fallbackProduct?.sellerBadge ?: SellerBadge.NEW,
                            salesCount = (ownerSnap.getLong("sellerSalesCount") ?: 0L).toInt(),
                            rating = fallbackProduct?.rating ?: 0.0,
                        ),
                    )
                }
            }
            val fallback = fallbackProduct?.let { prod ->
                SellerPublicProfile(
                    uid = safeSellerId,
                    name = prod.sellerName,
                    avatarUrl = prod.sellerAvatar,
                    badge = prod.sellerBadge,
                    salesCount = prod.salesCount,
                    rating = prod.rating,
                )
            }
            Result.success(fallback)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, publicPath)
            Result.failure(e)
        }
    }

    fun observeUserBookmarks(userId: String): Flow<Set<String>> = flow {
        if (userId.isBlank()) {
            emit(emptySet())
            return@flow
        }
        val path = "users/$userId/bookmarks"
        emitAll(
            db.collection("users").document(userId).collection("bookmarks")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeNextUpcomingCompetition(): Flow<UpcomingCompetition?> {
        val path = "competitions"
        return db.collection(path)
            .whereGreaterThan("startTime", Timestamp.now())
            .orderBy("startTime", Query.Direction.ASCENDING)
            .limit(1)
            .snapshots()
            .map { querySnap ->
                val doc = querySnap.documents.firstOrNull() ?: return@map null
                val title = doc.getString("title")?.ifBlank { null } ?: return@map null
                val startMillis = doc.getTimestamp("startTime")?.toDate()?.time
                    ?: return@map null
                UpcomingCompetition(
                    id = doc.id,
                    title = title,
                    startTimeMillis = startMillis,
                    prizeCoins = (doc.getLong("prizeCoins") ?: 0L).toInt(),
                    isPremium = doc.getBoolean("isPremium") ?: false,
                )
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeTournaments(): Flow<List<Tournament>> {
        val path = "tournaments"
        return db.collection(path)
            .whereIn("status", listOf("upcoming", "active"))
            .snapshots()
            .map { querySnap ->
                val nowMillis = System.currentTimeMillis()
                querySnap.documents.mapNotNull { doc ->
                    val title = doc.getString("title")?.ifBlank { null } ?: return@mapNotNull null
                    val participantsList = (doc.get("participants") as? List<*>) ?: emptyList<Any>()
                    val endTs = doc.getTimestamp("endTime")?.toDate()?.time
                        ?: (nowMillis + 14_400_000L)
                    val timeLeft = formatRemainingTime(endTs, nowMillis)
                    val currentUid = auth.currentUser?.uid
                    Tournament(
                        id = doc.id,
                        title = title,
                        prizeCoins = (doc.getLong("prizeCoins") ?: 0L).toInt(),
                        participants = participantsList.size,
                        timeLeft = timeLeft,
                        joined = !currentUid.isNullOrBlank() && participantsList.any { it == currentUid },
                        endTimeMillis = endTs,
                        status = doc.getString("status") ?: "active",
                    )
                }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeDailyLeaderboard(currentUserId: String?): Flow<List<LeaderboardEntry>> {
        val path = "dailyStats"
        return db.collection(path)
            .orderBy("todayCards", Query.Direction.DESCENDING)
            .limit(10)
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapIndexed { index, doc ->
                    val uid = doc.getString("userId").orEmpty()
                    LeaderboardEntry(
                        rank = index + 1,
                        name = doc.getString("name").orEmpty(),
                        avatarUrl = doc.getString("avatarUrl").orEmpty(),
                        points = (doc.getLong("todayCards") ?: 0L).toInt(),
                        isCurrentUser = !currentUserId.isNullOrBlank() && uid == currentUserId,
                    )
                }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeFriends(userId: String): Flow<List<FriendProfile>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "friendships/$userId"
        emitAll(
            db.collection("friendships").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        emptyList()
                    } else {
                        val rawList = (snapshot.get("friends") as? List<*>) ?: emptyList<Any>()
                        rawList.mapNotNull { item ->
                            val map = item as? Map<*, *> ?: return@mapNotNull null
                            val id = map["id"] as? String ?: return@mapNotNull null
                            val name = map["name"] as? String ?: return@mapNotNull null
                            val avatarUrl = (map["avatarUrl"] as? String).orEmpty()
                            val streakDays = (map["streakDays"] as? Number)?.toInt() ?: 0
                            FriendProfile(
                                id = id,
                                name = name,
                                avatarUrl = avatarUrl,
                                streakDays = streakDays,
                            )
                        }
                    }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    fun observeUserBattles(userId: String): Flow<List<QuizBattle>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "battles"
        emitAll(
            db.collection(path)
                .whereEqualTo("challengerId", userId)
                .snapshots()
                .map { querySnap ->
                    querySnap.documents
                        .sortedByDescending { it.getTimestamp("createdAt")?.toDate()?.time ?: 0L }
                        .map { doc ->
                            QuizBattle(
                                id = doc.id,
                                opponentName = doc.getString("opponentName").orEmpty(),
                                opponentAvatar = doc.getString("opponentAvatar").orEmpty(),
                                subject = doc.getString("subject").orEmpty(),
                                myScore = (doc.getLong("myScore") ?: 0L).toInt(),
                                opponentScore = (doc.getLong("opponentScore") ?: 0L).toInt(),
                                deckId = doc.getString("deckId") ?: "default",
                                durationMinutes = (doc.getLong("durationMinutes") ?: 5L).toInt(),
                                status = doc.getString("status") ?: "active",
                            )
                        }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun createBattle(
        userId: String,
        battle: QuizBattle,
        deckTitle: String,
    ): Result<Unit> {
        val safeBattleId = sanitizeId(battle.id, "battle")
        val docPath = "battles/$safeBattleId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val payload = mapOf(
                "challengerId" to uid,
                "opponentId" to sanitizeId(battle.opponentName, "opp"),
                "opponentName" to battle.opponentName.trim().take(120).ifBlank { "منافس" },
                "opponentAvatar" to battle.opponentAvatar.take(500),
                "deckId" to sanitizeId(battle.deckId, "deck"),
                "deckTitle" to deckTitle.trim().take(160).ifBlank { "اختبار سريع" },
                "subject" to battle.subject.trim().take(80).ifBlank { "عام" },
                "durationMinutes" to battle.durationMinutes.coerceIn(1, 180),
                "myScore" to battle.myScore.coerceIn(0, 10000),
                "opponentScore" to battle.opponentScore.coerceIn(0, 10000),
                "status" to if (battle.status == "completed") "completed" else "active",
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("battles").document(safeBattleId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(currentUserId: String?): Flow<List<LeaderboardEntry>> {
        val path = "leaderboard"
        return db.collection(path)
            .orderBy("points", Query.Direction.DESCENDING)
            .limit(20)
            .snapshots()
            .map { querySnap ->
                querySnap.documents.mapIndexed { index, doc ->
                    val uid = doc.getString("userId").orEmpty()
                    LeaderboardEntry(
                        rank = index + 1,
                        name = doc.getString("name").orEmpty(),
                        avatarUrl = doc.getString("avatarUrl").orEmpty(),
                        points = (doc.getLong("points") ?: 0L).toInt(),
                        isCurrentUser = !currentUserId.isNullOrBlank() && uid == currentUserId,
                    )
                }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeSubmissions(userId: String, isAdmin: Boolean): Flow<List<AdminSubmission>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "marketplace"
        val query = if (isAdmin) {
            db.collection(path)
        } else {
            db.collection(path).whereEqualTo("sellerId", userId)
        }
        emitAll(
            query.snapshots()
                .map { querySnap ->
                    querySnap.documents.mapNotNull { it.toSubmissionOrNull() }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun updatePlan(
        userId: String,
        isPremium: Boolean,
        billingCycle: String,
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "تغير المستخدم المسجل; تم رفض التحديث." }
            val safeCycle = if (billingCycle == "monthly") "monthly" else "annual"
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "plan" to if (isPremium) "premium" else "free",
                        "billingCycle" to safeCycle,
                        "premiumSince" to if (isPremium) FieldValue.serverTimestamp() else null,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileName(userId: String, fullName: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "تغير المستخدم المسجل; تم رفض التحديث." }
            val cleanFull = fullName.trim().take(120)
                .ifBlank { return Result.failure(IllegalArgumentException("الاسم مطلوب")) }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "name" to cleanFull,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            val publicRef = db.collection("users").document(uid).collection("public").document("profile")
            runCatching {
                if (publicRef.get().await().exists()) {
                    publicRef.update(
                        mapOf(
                            "name" to cleanFull,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadUserAvatar(
        userId: String,
        uri: Uri,
        onProgress: (Float) -> Unit = {},
    ): Result<String> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "تغير المستخدم المسجل; تم رفض تحديث الصورة." }
            val ref = Firebase.storage.reference
                .child("avatars")
                .child(uid)
                .child("avatar_${System.currentTimeMillis()}.jpg")

            onProgress(0.1f)
            val task = ref.putFile(uri)
            task.addOnProgressListener { snap ->
                val total = snap.totalByteCount
                if (total > 0L) {
                    onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.1f, 0.98f))
                }
            }
            task.await()
            val downloadUrl = ref.downloadUrl.await().toString().take(500)
            onProgress(1f)

            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "avatarUrl" to downloadUrl,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()

            val publicRef = db.collection("users").document(uid).collection("public").document("profile")
            runCatching {
                if (publicRef.get().await().exists()) {
                    publicRef.update(
                        mapOf(
                            "avatarUrl" to downloadUrl,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }
            Result.success(downloadUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMyListing(userId: String, productId: String): Result<Unit> {
        val safeId = sanitizeId(productId, "prod")
        val docPath = "marketplace/$safeId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "تغير المستخدم المسجل; تم رفض الحذف." }
            db.collection("marketplace").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveDeck(userId: String, deck: Deck, aiGenerated: Boolean): Result<Unit> {
        val safeDeckId = sanitizeId(deck.id, "deck")
        val docPath = "decks/$safeDeckId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "تغير المستخدم المسجل; تم رفض الحفظ." }
            val safeCards = deck.cards.take(150)
            val cardCount = maxOf(deck.totalCards.coerceIn(0, 5000), safeCards.size)
            val masteredCount = ((deck.progressPercent.coerceIn(0, 100) * cardCount) / 100)
                .coerceIn(0, cardCount)

            val deckPayload = mapOf(
                "name" to deck.title.trim().take(160).ifBlank { "مجموعة جديدة" },
                "subject" to deck.subject.trim().take(80).ifBlank { "عام" },
                "color" to (deck.colorHex?.takeIf { it.startsWith("#") } ?: accentToHex(deck.accent)),
                "ownerId" to uid,
                "cardCount" to cardCount,
                "masteredCount" to masteredCount,
                "dueToday" to deck.dueToday.coerceIn(0, 5000),
                "aiGenerated" to aiGenerated,
                "createdAt" to FieldValue.serverTimestamp(),
                "lastStudied" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            // Write deck document first so isDeckOwner(deckId) passes when creating cards
            db.collection("decks").document(safeDeckId).set(deckPayload).await()

            safeCards.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { idx, card ->
                    val safeCardId = sanitizeId(card.id, "card-${chunkIdx}-$idx")
                    val cardPayload = mapOf(
                        "deckId" to safeDeckId,
                        "ownerId" to uid,
                        "question" to card.question.trim().take(2000).ifBlank { "سؤال" },
                        "answer" to card.answer.trim().take(4000).ifBlank { "إجابة" },
                        "imageUrl" to card.imageUrl?.take(500),
                        "interval" to card.intervalDays.coerceIn(0, 36500),
                        "easeFactor" to card.easeFactor.coerceIn(1.3, 5.0),
                        "dueDate" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    batch.set(db.collection("cards").document(safeCardId), cardPayload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun renameDeck(userId: String, deckId: String, newTitle: String): Result<Unit> {
        val safeId = sanitizeId(deckId, "deck")
        val docPath = "decks/$safeId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val clean = newTitle.trim().take(160)
            require(clean.isNotEmpty()) { "العنوان لا يمكن أن يكون فارغاً" }
            db.collection("decks").document(safeId)
                .update(
                    mapOf(
                        "name" to clean,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteDeck(userId: String, deckId: String): Result<Unit> {
        val safeId = sanitizeId(deckId, "deck")
        val docPath = "decks/$safeId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            // Delete child cards first while parent deck still exists for isDeckOwner rule check
            val cardsSnap = db.collection("cards")
                .whereEqualTo("ownerId", uid)
                .get()
                .await()
            val deckCardRefs = cardsSnap.documents
                .filter { it.getString("deckId") == safeId }
                .map { it.reference }
            deckCardRefs.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            db.collection("decks").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordStudyCardProgress(
        userId: String,
        updatedDeck: Deck,
        ratedCard: Flashcard? = null,
        rating: String = "good",
        nextCardsReviewedToday: Int,
        nextTotalCardsStudied: Int,
        nextCoins: Int,
        fullName: String,
        avatarUrl: String,
    ): Result<Unit> {
        val safeDeckId = sanitizeId(updatedDeck.id, "deck")
        val userPath = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val deckRef = db.collection("decks").document(safeDeckId)
            val deckSnap = deckRef.get().await()
            if (deckSnap.exists()) {
                val cardCount = (deckSnap.getLong("cardCount") ?: updatedDeck.totalCards.toLong()).toInt()
                    .coerceAtLeast(1)
                val masteredCount = ((updatedDeck.progressPercent.coerceIn(0, 100) * cardCount) / 100)
                    .coerceIn(0, cardCount)
                deckRef.update(
                    mapOf(
                        "masteredCount" to masteredCount,
                        "dueToday" to updatedDeck.dueToday.coerceIn(0, 5000),
                        "lastStudied" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                saveDeck(uid, updatedDeck, aiGenerated = false)
            }

            if (ratedCard != null) {
                val safeCardId = sanitizeId(ratedCard.id, "card")
                val cardRef = db.collection("cards").document(safeCardId)
                if (cardRef.get().await().exists()) {
                    val (nextInterval, nextEase) = computeSm2(
                        prevInterval = ratedCard.intervalDays,
                        prevEase = ratedCard.easeFactor,
                        rating = rating,
                    )
                    val nextDueMillis = System.currentTimeMillis() + nextInterval * 86_400_000L
                    cardRef.update(
                        mapOf(
                            "interval" to nextInterval,
                            "easeFactor" to roundTwoDecimals(nextEase),
                            "dueDate" to Timestamp(Date(nextDueMillis)),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }

            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "stats.todayCards" to nextCardsReviewedToday.coerceAtLeast(0),
                        "stats.totalCardsStudied" to nextTotalCardsStudied.coerceAtLeast(0),
                        "stats.lastStudiedDate" to FieldValue.serverTimestamp(),
                        "coins" to nextCoins.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            updateLeaderboardPoints(uid, fullName, avatarUrl, nextCoins)
            val currentStreak = (db.collection("users").document(uid).get().await()
                .get("stats") as? Map<*, *>)?.get("currentStreak")?.let { (it as? Number)?.toInt() } ?: 1
            syncDailyStats(
                uid = uid,
                name = fullName,
                avatarUrl = avatarUrl,
                todayCards = nextCardsReviewedToday,
                currentStreak = currentStreak,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    private fun computeSm2(
        prevInterval: Int,
        prevEase: Double,
        rating: String,
    ): Pair<Int, Double> {
        val baseInterval = prevInterval.coerceAtLeast(1)
        return when (rating) {
            "easy" -> {
                val nextInterval = (baseInterval * 2.5).roundToInt().coerceIn(2, 365)
                val nextEase = (prevEase + 0.15).coerceIn(1.3, 5.0)
                nextInterval to nextEase
            }
            "good" -> {
                val nextInterval = (baseInterval * 1.5).roundToInt().coerceIn(2, 365)
                val nextEase = prevEase.coerceIn(1.3, 5.0)
                nextInterval to nextEase
            }
            else -> {
                // again / hard
                val nextEase = (prevEase - 0.2).coerceIn(1.3, 5.0)
                1 to nextEase
            }
        }
    }

    suspend fun recordStudySessionCompletion(
        userId: String,
        cardsCount: Int,
        accuracyPercent: Int,
    ): Result<Pair<Int, Int>> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            val statsMap = snap.get("stats") as? Map<*, *>
            val prevStreak = (statsMap?.get("currentStreak") as? Number)?.toInt() ?: 0
            val prevLongest = (statsMap?.get("longestStreak") as? Number)?.toInt() ?: 0
            val prevTodayCards = (statsMap?.get("todayCards") as? Number)?.toInt() ?: 0
            val lastStudiedDate = snap.getTimestamp("stats.lastStudiedDate")?.toDate()

            val nextStreak = computeNextStreak(prevStreak, lastStudiedDate)
            val nextLongest = maxOf(prevLongest, nextStreak)
            val nextToday = maxOf(prevTodayCards, cardsCount.coerceAtLeast(0))

            userRef.update(
                mapOf(
                    "stats.currentStreak" to nextStreak,
                    "stats.longestStreak" to nextLongest,
                    "stats.accuracy" to accuracyPercent.coerceIn(0, 100),
                    "stats.todayCards" to nextToday,
                    "stats.lastStudiedDate" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            val displayName = snap.getString("name") ?: ""
            val avatar = snap.getString("avatarUrl") ?: ""
            syncDailyStats(uid, displayName, avatar, nextToday, nextStreak)
            Result.success(nextStreak to nextLongest)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    private fun computeNextStreak(prevStreak: Int, lastStudiedDate: Date?): Int {
        if (lastStudiedDate == null) return maxOf(prevStreak, 1)
        val todayCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val lastCal = Calendar.getInstance().apply {
            time = lastStudiedDate
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = ((todayCal.timeInMillis - lastCal.timeInMillis) / 86_400_000L).toInt()
        return when {
            diffDays <= 0 -> maxOf(prevStreak, 1)
            diffDays == 1 -> prevStreak + 1
            else -> 1
        }
    }

    suspend fun recordExamCompletion(
        userId: String,
        nextCoins: Int,
        nextWins: Int,
        scorePercent: Int,
        fullName: String,
        avatarUrl: String,
    ): Result<Unit> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "coins" to nextCoins.coerceAtLeast(0),
                        "stats.battlesWon" to nextWins.coerceAtLeast(0),
                        "stats.accuracy" to scorePercent.coerceIn(0, 100),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            updateLeaderboardPoints(uid, fullName, avatarUrl, nextCoins)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun saveExamResult(
        userId: String,
        deckId: String,
        correctCount: Int,
        wrongCount: Int,
        scorePercent: Int,
        elapsedSeconds: Int,
    ): Result<Unit> {
        val safeDeckId = sanitizeId(deckId.ifBlank { "default" }, "deck")
        val timestampId = System.currentTimeMillis().toString()
        val docPath = "examResults/$userId/$safeDeckId/$timestampId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val payload = mapOf(
                "uid" to uid,
                "deckId" to safeDeckId,
                "correctCount" to correctCount.coerceIn(0, 1000),
                "wrongCount" to wrongCount.coerceIn(0, 1000),
                "scorePercent" to scorePercent.coerceIn(0, 100),
                "elapsedSeconds" to elapsedSeconds.coerceIn(0, 86400),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("examResults")
                .document(uid)
                .collection(safeDeckId)
                .document(timestampId)
                .set(payload)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addActivity(userId: String, activity: ActivityEvent): Result<Unit> {
        val safeId = sanitizeId(activity.id, "act")
        val docPath = "users/$userId/activities/$safeId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("activities").document(safeId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "description" to activity.description.trim().take(300),
                        "timeLabel" to activity.timeLabel.trim().take(80),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateBookmarks(
        userId: String,
        productId: String,
        productTitle: String,
        isBookmarked: Boolean,
        bookmarkedIds: List<String>,
    ): Result<Unit> {
        val docPath = "users/$userId/bookmarks/$productId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val safeProductId = sanitizeId(productId, "prod")
            val bookmarkRef = db.collection("users").document(uid)
                .collection("bookmarks").document(safeProductId)
            if (isBookmarked) {
                bookmarkRef.set(
                    mapOf(
                        "productId" to safeProductId,
                        "title" to productTitle.trim().take(160),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                bookmarkRef.delete().await()
            }
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "bookmarkedProductIds" to bookmarkedIds.take(200),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordPurchase(
        userId: String,
        product: MarketplaceProduct,
        purchasedIds: List<String>,
        importedDeck: Deck,
        activity: ActivityEvent,
        commissionPercent: Int = 13,
    ): Result<String> {
        val safeProductId = sanitizeId(product.id, "prod")
        val orderId = sanitizeId("ord-${uidSafePrefix(userId)}-$safeProductId-${System.currentTimeMillis()}", "ord")
        val orderPath = "orders/$orderId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val safeSellerId = sanitizeId(product.sellerId.ifBlank { "rcz_official" }, "seller")
            val gross = product.priceEgp.coerceAtLeast(0).toDouble()
            val safePct = commissionPercent.coerceIn(0, 50) / 100.0
            val sellerEarnings = roundTwoDecimals(gross * (1.0 - safePct))
            val rczCommission = roundTwoDecimals(gross * safePct)

            // 1. Create pending order document in orders/{orderId}
            db.collection("orders").document(orderId)
                .set(
                    mapOf(
                        "buyerId" to uid,
                        "sellerId" to safeSellerId,
                        "productId" to safeProductId,
                        "amount" to gross,
                        "sellerEarnings" to sellerEarnings,
                        "rczCommission" to rczCommission,
                        "status" to "pending",
                        "timestamp" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "completedAt" to null,
                    ),
                )
                .await()

            // 2. Record seller pending earnings (87% of gross) in users/{sellerId}/pendingEarnings/{orderId}
            db.collection("users").document(safeSellerId)
                .collection("pendingEarnings").document(orderId)
                .set(
                    mapOf(
                        "orderId" to orderId,
                        "buyerId" to uid,
                        "sellerId" to safeSellerId,
                        "productId" to safeProductId,
                        "grossAmount" to gross,
                        "amount" to sellerEarnings,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()

            // Increment aggregated pendingEarnings on seller public profile if it exists
            runCatching {
                val sellerPublicRef = db.collection("users").document(safeSellerId)
                    .collection("public").document("profile")
                if (sellerPublicRef.get().await().exists()) {
                    sellerPublicRef.update(
                        mapOf(
                            "pendingEarnings" to FieldValue.increment(sellerEarnings),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    ).await()
                }
            }

            // 3. Increment RCZ platform commission (13% of gross) in admin/stats
            db.collection("admin").document("stats")
                .set(
                    mapOf(
                        "totalCommission" to FieldValue.increment(rczCommission),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()

            // 4. Update buyer purchased products, import deck, and record timeline event
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "purchasedProductIds" to purchasedIds.take(200),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            saveDeck(uid, importedDeck, aiGenerated = false)
            addActivity(uid, activity)
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, orderPath)
            Result.failure(e)
        }
    }

    private fun uidSafePrefix(uid: String): String = uid.take(8).replace(Regex("[^a-zA-Z0-9]"), "u")

    suspend fun joinTournament(
        userId: String,
        competitionId: String,
        joinedIds: List<String>,
        activity: ActivityEvent,
    ): Result<Unit> {
        val safeCompId = sanitizeId(competitionId, "comp")
        val docPath = "tournaments/$safeCompId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            db.collection("users").document(uid)
                .update(
                    mapOf(
                        "joinedCompetitionIds" to joinedIds.take(100),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            val tourRef = db.collection("tournaments").document(safeCompId)
            val tourSnap = tourRef.get().await()
            if (tourSnap.exists()) {
                val existingParticipants = (tourSnap.get("participants") as? List<*>)
                    ?.mapNotNull { it as? String }
                    .orEmpty()
                if (uid !in existingParticipants) {
                    tourRef.update("participants", FieldValue.arrayUnion(uid)).await()
                }
            } else {
                val compRef = db.collection("competitions").document(safeCompId)
                val compSnap = compRef.get().await()
                if (compSnap.exists()) {
                    val existingParticipants = (compSnap.get("participants") as? List<*>)
                        ?.mapNotNull { it as? String }
                        .orEmpty()
                    if (uid !in existingParticipants) {
                        compRef.update("participants", FieldValue.arrayUnion(uid)).await()
                    }
                }
            }
            addActivity(uid, activity)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadMarketplaceAsset(
        userId: String,
        uri: Uri,
        folder: String,
        fileName: String,
        onProgress: (Float) -> Unit,
    ): Result<String> {
        return try {
            val uid = requireUid()
            check(uid == userId) { "تغير المستخدم المسجل; تم رفض الرفع." }
            val safeFolder = sanitizeId(folder, "uploads")
            val safeName = sanitizeId(fileName, "asset")
            val ref = Firebase.storage.reference
                .child("marketplace")
                .child(safeFolder)
                .child(uid)
                .child("${System.currentTimeMillis()}_$safeName")

            onProgress(0.05f)
            val task = ref.putFile(uri)
            task.addOnProgressListener { snap ->
                val total = snap.totalByteCount
                if (total > 0L) {
                    val ratio = (snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.05f, 0.98f)
                    onProgress(ratio)
                }
            }
            task.await()
            val downloadUrl = ref.downloadUrl.await().toString()
            onProgress(1f)
            Result.success(downloadUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Storage upload failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun submitUpload(userId: String, submission: AdminSubmission): Result<Unit> {
        val safeId = sanitizeId(submission.id, "sub")
        val docPath = "marketplace/$safeId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val resolvedFileUrl = submission.fileUrl
                .takeIf { it.isNotBlank() }
                ?.take(500)
                ?: "https://rcz.edu/files/$safeId.pdf"
            val payload = mapOf(
                "title" to submission.title.trim().take(160).ifBlank { "ملخص دراسي" },
                "subject" to submission.subject.trim().take(80).ifBlank { "عام" },
                "description" to submission.previewBody.trim().take(2000),
                "price" to submission.priceEgp.coerceIn(1, 100000).toDouble(),
                "sellerId" to uid,
                "coverUrl" to submission.coverUrl.take(500),
                "fileUrl" to resolvedFileUrl,
                "status" to "pending",
                "rejectionReason" to null,
                "salesCount" to 0,
                "rating" to 0.0,
                "reviewCount" to 0,
                "submittedAt" to FieldValue.serverTimestamp(),
                "publishedAt" to null,
                "sellerName" to submission.sellerName.trim().take(120),
                "sellerShortName" to submission.sellerName.trim().take(80),
                "sellerAvatar" to submission.sellerAvatar.take(500),
                "sellerBadge" to submission.sellerBadge.name,
                "moreDescription" to "ملف مقدم للمراجعة والنشر في متجر RCZ.",
                "pagesMeta" to submission.meta.substringBefore("•").trim().take(80).ifBlank { "PDF" },
                "formatMeta" to "PDF + Deck",
                "featured" to false,
                "plagiarismPercent" to submission.plagiarismPercent.coerceIn(0, 100),
                "similarDetected" to submission.similarDetected,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("marketplace").document(safeId).set(payload).await()

            val notifId = sanitizeId("notif-$safeId", "notif")
            val cleanTitle = submission.title.trim().take(120).ifBlank { "ملخص دراسي" }
            val cleanSeller = submission.sellerName.trim().take(80).ifBlank { "بائع RCZ" }
            db.collection("admin_notifications").document(notifId)
                .set(
                    mapOf(
                        "type" to "marketplace_submission",
                        "title" to "محتوى جديد بانتظار المراجعة",
                        "body" to "أرسل $cleanSeller «$cleanTitle» (${submission.priceEgp} جنيه)",
                        "productId" to safeId,
                        "sellerId" to uid,
                        "sellerName" to cleanSeller,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveSubmission(submissionId: String): Result<Unit> {
        val safeSubId = sanitizeId(submissionId, "sub")
        val subPath = "marketplace/$safeSubId"
        return try {
            val adminUid = requireUid()
            db.collection("marketplace").document(safeSubId)
                .update(
                    mapOf(
                        "status" to "published",
                        "rejectionReason" to null,
                        "publishedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            logAdminAction(adminUid, "approve_marketplace", safeSubId, "Approved & published to marketplace")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, subPath)
            Result.failure(e)
        }
    }

    suspend fun rejectSubmission(submissionId: String, reason: String): Result<Unit> {
        val safeSubId = sanitizeId(submissionId, "sub")
        val subPath = "marketplace/$safeSubId"
        return try {
            val adminUid = requireUid()
            val cleanReason = reason.trim().take(500).ifBlank { "مخالف لمعايير الجودة" }
            db.collection("marketplace").document(safeSubId)
                .update(
                    mapOf(
                        "status" to "rejected",
                        "rejectionReason" to cleanReason,
                        "publishedAt" to null,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            logAdminAction(adminUid, "reject_marketplace", safeSubId, cleanReason)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, subPath)
            Result.failure(e)
        }
    }

    private suspend fun logAdminAction(
        adminId: String,
        action: String,
        targetId: String,
        notes: String,
    ) {
        try {
            val logId = "log-${System.currentTimeMillis()}"
            db.collection("admin_logs").document(logId)
                .set(
                    mapOf(
                        "adminId" to adminId,
                        "action" to action,
                        "targetId" to targetId,
                        "notes" to notes.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Admin log skipped: ${e.message}")
        }
    }

    suspend fun deleteAccountData(userId: String): Result<Unit> {
        val userPath = "users/$userId"
        return try {
            val uid = requireUid()
            check(uid == userId)

            // Delete cards first while decks still exist (required by isDeckOwner delete check)
            val cardsSnap = db.collection("cards").whereEqualTo("ownerId", uid).get().await()
            cardsSnap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            val decksSnap = db.collection("decks").whereEqualTo("ownerId", uid).get().await()
            decksSnap.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }

            val actsSnap = db.collection("users").document(uid).collection("activities").get().await()
            actsSnap.documents.forEach { it.reference.delete().await() }

            val actAliasSnap = db.collection("users").document(uid).collection("activity").get().await()
            actAliasSnap.documents.forEach { it.reference.delete().await() }

            val badgesSnap = db.collection("users").document(uid).collection("badges").get().await()
            badgesSnap.documents.forEach { it.reference.delete().await() }

            val bookmarksSnap = db.collection("users").document(uid).collection("bookmarks").get().await()
            bookmarksSnap.documents.forEach { it.reference.delete().await() }

            val paymentMethodsSnap = db.collection("users").document(uid).collection("paymentMethods").get().await()
            paymentMethodsSnap.documents.forEach { it.reference.delete().await() }

            val notifsSnap = db.collection("users").document(uid).collection("notifications").get().await()
            notifsSnap.documents.forEach { it.reference.delete().await() }

            val battlesSnap = db.collection("battles").whereEqualTo("challengerId", uid).get().await()
            battlesSnap.documents.forEach { it.reference.delete().await() }

            runCatching { db.collection("friendships").document(uid).delete().await() }
            runCatching { db.collection("dailyStats").document(uid).delete().await() }
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, userPath)
            Result.failure(e)
        }
    }

    fun observePaymentMethods(userId: String): Flow<List<PayoutMethod>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$userId/paymentMethods"
        emitAll(
            db.collection("users").document(userId).collection("paymentMethods")
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val type = doc.getString("type") ?: return@mapNotNull null
                        val label = doc.getString("label") ?: return@mapNotNull null
                        val number = doc.getString("accountNumber") ?: return@mapNotNull null
                        PayoutMethod(
                            id = doc.id,
                            type = type,
                            label = label,
                            accountNumber = number,
                            holderName = doc.getString("holderName") ?: "",
                            isDefault = doc.getBoolean("isDefault") ?: false,
                        )
                    }.sortedByDescending { it.isDefault }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun savePaymentMethod(
        userId: String,
        type: String,
        label: String,
        accountNumber: String,
        holderName: String,
        isDefault: Boolean,
    ): Result<Unit> {
        val methodId = sanitizeId("pm-${System.currentTimeMillis()}", "pm")
        val path = "users/$userId/paymentMethods/$methodId"
        return try {
            val uid = requireUid()
            check(uid == userId) { "تغير المستخدم المسجل; تم رفض الإضافة." }
            val safeType = when (type) {
                "vodafone_cash", "instapay", "bank" -> type
                else -> "vodafone_cash"
            }
            val cleanNumber = accountNumber.trim().take(100)
            require(cleanNumber.length >= 4) { "رقم الحساب أو المحفظة قصير جداً." }
            val cleanHolder = holderName.trim().take(120).ifBlank { "بائع RCZ" }
            val cleanLabel = label.trim().take(80).ifBlank { "طريقة سحب" }

            val colRef = db.collection("users").document(uid).collection("paymentMethods")
            if (isDefault) {
                val existing = colRef.get().await()
                existing.documents.forEach { doc ->
                    if (doc.getBoolean("isDefault") == true) {
                        doc.reference.update(
                            mapOf(
                                "isDefault" to false,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            ),
                        ).await()
                    }
                }
            }
            colRef.document(methodId).set(
                mapOf(
                    "id" to methodId,
                    "type" to safeType,
                    "label" to cleanLabel,
                    "accountNumber" to cleanNumber,
                    "holderName" to cleanHolder,
                    "isDefault" to isDefault,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePaymentMethod(userId: String, methodId: String): Result<Unit> {
        val safeId = sanitizeId(methodId, "pm")
        val path = "users/$userId/paymentMethods/$safeId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            db.collection("users").document(uid)
                .collection("paymentMethods").document(safeId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMyWithdrawals(userId: String): Flow<List<WithdrawalRecord>> = flow {
        if (userId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "withdrawals"
        emitAll(
            db.collection(path)
                .whereEqualTo("sellerId", userId)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .sortedByDescending { it.getTimestamp("createdAt")?.toDate()?.time ?: 0L }
                        .mapNotNull { doc ->
                            val amount = (doc.get("amountEgp") as? Number)?.toInt() ?: return@mapNotNull null
                            WithdrawalRecord(
                                id = doc.id,
                                amountEgp = amount,
                                methodLabel = doc.getString("methodLabel") ?: "طريقة سحب",
                                accountMask = doc.getString("accountMask") ?: "****",
                                status = doc.getString("status") ?: "pending",
                                dateLabel = formatLastStudied(doc.getTimestamp("createdAt")),
                            )
                        }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun requestWithdrawal(
        userId: String,
        amountEgp: Int,
        methodLabel: String,
        accountMask: String,
        minWithdrawalEgp: Int = 50,
    ): Result<Unit> {
        val withdrawalId = sanitizeId("wd-${System.currentTimeMillis()}", "wd")
        val path = "withdrawals/$withdrawalId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val safeMin = minWithdrawalEgp.coerceAtLeast(1)
            require(amountEgp in safeMin..1_000_000) { "الحد الأدنى للسحب $safeMin جنيه" }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            val currentBalance = (userSnap.getLong("withdrawableEgp") ?: 0L).toInt()
            require(currentBalance >= amountEgp) { "الرصيد المتاح للسحب غير كافٍ" }

            db.collection("withdrawals").document(withdrawalId).set(
                mapOf(
                    "sellerId" to uid,
                    "amountEgp" to amountEgp,
                    "methodLabel" to methodLabel.trim().take(80).ifBlank { "تحويل" },
                    "accountMask" to accountMask.trim().take(80).ifBlank { "****" },
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            userRef.update(
                mapOf(
                    "withdrawableEgp" to (currentBalance - amountEgp).coerceAtLeast(0),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            ).await()

            addActivity(
                uid,
                ActivityEvent(
                    id = "wd-act-${System.currentTimeMillis()}",
                    description = "قدمت طلب سحب أرباح بقيمة $amountEgp جنيه",
                    timeLabel = "الآن",
                ),
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitBugReport(
        userId: String,
        category: String,
        title: String,
        description: String,
        includeDeviceInfo: Boolean,
        deviceInfo: String,
    ): Result<Unit> {
        val reportId = sanitizeId("bug-${System.currentTimeMillis()}", "bug")
        val path = "bug_reports/$reportId"
        return try {
            val uid = requireUid()
            check(uid == userId)
            val cleanTitle = title.trim().take(160)
            val cleanDesc = description.trim().take(2000)
            require(cleanTitle.isNotEmpty() && cleanDesc.isNotEmpty()) { "يرجى كتابة عنوان ووصف المشكلة" }
            db.collection("bug_reports").document(reportId).set(
                mapOf(
                    "reporterId" to uid,
                    "category" to category.trim().take(60).ifBlank { "عام" },
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "includeDeviceInfo" to includeDeviceInfo,
                    "deviceInfo" to if (includeDeviceInfo) deviceInfo.trim().take(300) else "",
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (cleanEmail.isBlank()) {
            return Result.failure(IllegalArgumentException("لا يوجد بريد إلكتروني مسجل لهذا الحساب."))
        }
        return try {
            auth.sendPasswordResetEmail(cleanEmail).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun syncPublicSellerProfile(
        uid: String,
        name: String,
        avatarUrl: String,
        badge: SellerBadge,
    ) {
        try {
            db.collection("users").document(uid)
                .collection("public").document("profile")
                .set(
                    mapOf(
                        "uid" to uid,
                        "name" to name.trim().take(120).ifBlank { "طالب RCZ" },
                        "avatarUrl" to avatarUrl.take(500),
                        "badge" to badge.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                    SetOptions.merge(),
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Public seller profile sync skipped: ${e.message}")
        }
    }

    private suspend fun seedDefaultBadgesIfMissing(uid: String) {
        try {
            val badgesCol = db.collection("users").document(uid).collection("badges")
            if (badgesCol.limit(1).get().await().isEmpty) {
                val batch = db.batch()
                RczSeedData.badges.forEach { badge ->
                    val ref = badgesCol.document(badge.id)
                    batch.set(
                        ref,
                        mapOf(
                            "id" to badge.id,
                            "title" to badge.title,
                            "shortLabel" to badge.shortLabel,
                            "description" to badge.description,
                            "condition" to badge.condition,
                            "unlocked" to badge.unlocked,
                            "accent" to badge.accent.name,
                            "unlockedAt" to if (badge.unlocked) FieldValue.serverTimestamp() else null,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Badges seed skipped: ${e.message}")
        }
    }

    private suspend fun syncDailyStats(
        uid: String,
        name: String,
        avatarUrl: String,
        todayCards: Int,
        currentStreak: Int,
    ) {
        val path = "dailyStats/$uid"
        try {
            db.collection("dailyStats").document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "name" to name.trim().take(120).ifBlank { "طالب" },
                        "avatarUrl" to avatarUrl.take(500),
                        "todayCards" to todayCards.coerceIn(0, 100000),
                        "currentStreak" to currentStreak.coerceIn(0, 10000),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "dailyStats sync skipped: ${e.message}")
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    private suspend fun updateLeaderboardPoints(
        uid: String,
        name: String,
        avatarUrl: String,
        points: Int,
    ) {
        val path = "leaderboard/$uid"
        try {
            db.collection("leaderboard").document(uid)
                .set(
                    mapOf(
                        "userId" to uid,
                        "name" to name.trim().take(120).ifBlank { "طالب" },
                        "avatarUrl" to avatarUrl.take(500),
                        "points" to points.coerceAtLeast(0),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Leaderboard sync skipped: ${e.message}")
            handleFirestoreError(e, OperationType.WRITE, path)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun DocumentSnapshot.toUserSnapshot(): FirestoreUserSnapshot {
        val fullName = getString("name").orEmpty()
        val firstName = fullName.split(" ").firstOrNull()?.ifBlank { null } ?: fullName
        val plan = getString("plan") ?: "free"
        val role = getString("role") ?: "user"
        val suspended = getBoolean("suspended") ?: false
        val statsMap = get("stats") as? Map<*, *>

        val totalStudied = (statsMap?.get("totalCardsStudied") as? Number)?.toInt() ?: 0
        val longestStreak = (statsMap?.get("longestStreak") as? Number)?.toInt() ?: 0
        val currentStreak = (statsMap?.get("currentStreak") as? Number)?.toInt() ?: 0
        val accuracy = (statsMap?.get("accuracy") as? Number)?.toInt() ?: 0
        val battlesWon = (statsMap?.get("battlesWon") as? Number)?.toInt() ?: 0
        val todayCards = (statsMap?.get("todayCards") as? Number)?.toInt() ?: 0

        val profile = UserProfile(
            firstName = firstName,
            fullName = fullName,
            email = getString("email") ?: "",
            avatarUrl = getString("avatarUrl") ?: getString("photoUrl") ?: "",
            isPremium = plan == "premium",
            billingCycle = getString("billingCycle") ?: "annual",
            cardsReviewedToday = todayCards,
            dailyGoal = (getLong("dailyGoal") ?: 20L).toInt(),
            currentStreakDays = currentStreak,
            rczCoins = (getLong("coins") ?: 0L).toInt(),
            totalCardsStudied = totalStudied,
            longestStreakDays = longestStreak,
            accuracyPercent = accuracy,
            competitionWins = battlesWon,
            sellerSalesCount = (getLong("sellerSalesCount") ?: 0L).toInt(),
            sellerEarningsEgp = (getLong("sellerEarningsEgp") ?: 0L).toInt(),
            withdrawableEgp = (getLong("withdrawableEgp") ?: 0L).toInt(),
            role = role,
            suspended = suspended,
        )
        val bookmarks = (get("bookmarkedProductIds") as? List<*>)
            ?.mapNotNull { it as? String }?.toSet() ?: emptySet()
        val purchased = (get("purchasedProductIds") as? List<*>)
            ?.mapNotNull { it as? String }?.toSet() ?: emptySet()
        val joined = (get("joinedCompetitionIds") as? List<*>)
            ?.mapNotNull { it as? String }?.toSet() ?: emptySet()
        return FirestoreUserSnapshot(
            profile = profile,
            role = role,
            suspended = suspended,
            bookmarkedProductIds = bookmarks,
            purchasedProductIds = purchased,
            joinedCompetitionIds = joined,
        )
    }

    private fun DocumentSnapshot.toCardRecordOrNull(): CardRecord? {
        val deckId = getString("deckId") ?: return null
        val question = getString("question") ?: return null
        val answer = getString("answer") ?: ""
        return CardRecord(
            deckId = deckId,
            card = Flashcard(
                id = id,
                question = question,
                answer = answer,
                imageUrl = getString("imageUrl"),
                intervalDays = (get("interval") as? Number)?.toInt() ?: 1,
                easeFactor = (get("easeFactor") as? Number)?.toDouble() ?: 2.5,
                dueDateMillis = getTimestamp("dueDate")?.toDate()?.time ?: 0L,
            ),
        )
    }

    private fun DocumentSnapshot.toDeckOrNull(deckCards: List<Flashcard>): Deck? {
        val name = getString("name") ?: return null
        val subject = getString("subject") ?: "عام"
        val rawColor = getString("color")
        val accent = hexToAccent(rawColor)
        val storedCount = (getLong("cardCount") ?: deckCards.size.toLong()).toInt()
        val totalCards = maxOf(storedCount, deckCards.size)
        val masteredCount = (getLong("masteredCount") ?: 0L).toInt().coerceIn(0, totalCards.coerceAtLeast(0))
        val progressPercent = if (totalCards > 0) ((masteredCount * 100) / totalCards).coerceIn(0, 100) else 0
        val dueToday = (getLong("dueToday") ?: (totalCards - masteredCount).coerceAtLeast(0).toLong()).toInt()
        val lastStudiedTs = getTimestamp("lastStudied")
        val fallbackTs = lastStudiedTs ?: getTimestamp("createdAt")
        return Deck(
            id = id,
            title = name,
            subject = subject,
            accent = accent,
            totalCards = totalCards,
            dueToday = dueToday,
            lastReviewedLabel = formatLastStudied(lastStudiedTs),
            progressPercent = progressPercent,
            cards = deckCards,
            lastStudiedMillis = fallbackTs?.toDate()?.time ?: 0L,
            colorHex = rawColor,
        )
    }

    private fun DocumentSnapshot.toProductOrNull(): MarketplaceProduct? {
        val title = getString("title") ?: return null
        val badgeRaw = getString("sellerBadge") ?: SellerBadge.NEW.name
        val badge = SellerBadge.entries.firstOrNull { it.name == badgeRaw } ?: SellerBadge.NEW
        val ratingNum = (get("rating") as? Number)?.toDouble() ?: 0.0
        val priceNum = (get("price") as? Number)?.toInt() ?: 0
        val desc = getString("description") ?: ""
        val previewList = (get("previewUrls") as? List<*>)
            ?.mapNotNull { it as? String }
            ?.filter { it.isNotBlank() }
            .orEmpty()
        return MarketplaceProduct(
            id = id,
            title = title,
            subject = getString("subject") ?: "عام",
            shortSubtitle = desc.take(60),
            description = desc,
            moreDescription = getString("moreDescription") ?: desc,
            priceEgp = priceNum,
            sellerName = getString("sellerName").orEmpty(),
            sellerShortName = getString("sellerShortName") ?: getString("sellerName").orEmpty(),
            sellerAvatar = getString("sellerAvatar").orEmpty(),
            sellerBadge = badge,
            rating = ratingNum,
            reviewCount = (getLong("reviewCount") ?: 0L).toInt(),
            pagesMeta = getString("pagesMeta") ?: "PDF",
            formatMeta = getString("formatMeta") ?: "PDF + Deck",
            updatedMeta = if (getTimestamp("publishedAt") != null) formatLastStudied(getTimestamp("publishedAt")) else "",
            coverUrl = getString("coverUrl").orEmpty(),
            isFeatured = getBoolean("featured") ?: false,
            previewUrls = previewList,
            sellerId = getString("sellerId") ?: "",
            salesCount = (getLong("salesCount") ?: 0L).toInt(),
            createdAtMillis = (getTimestamp("publishedAt") ?: getTimestamp("submittedAt"))?.toDate()?.time ?: 0L,
        )
    }

    private fun DocumentSnapshot.toSubmissionOrNull(): AdminSubmission? {
        val title = getString("title") ?: return null
        val badgeRaw = getString("sellerBadge") ?: SellerBadge.NEW.name
        val badge = SellerBadge.entries.firstOrNull { it.name == badgeRaw } ?: SellerBadge.NEW
        val status = when (getString("status")?.lowercase()) {
            "published" -> SubmissionStatus.APPROVED
            "rejected" -> SubmissionStatus.REJECTED
            else -> SubmissionStatus.PENDING
        }
        val priceNum = (get("price") as? Number)?.toInt() ?: 0
        return AdminSubmission(
            id = id,
            title = title,
            meta = "${getString("pagesMeta") ?: "PDF"} • ${getString("formatMeta") ?: "Deck"}",
            sellerName = getString("sellerName").orEmpty(),
            sellerAvatar = getString("sellerAvatar").orEmpty(),
            sellerBadge = badge,
            subject = getString("subject") ?: "عام",
            submittedAgo = formatLastStudied(getTimestamp("submittedAt")),
            priceEgp = priceNum,
            plagiarismPercent = (getLong("plagiarismPercent") ?: 0L).toInt(),
            similarDetected = getBoolean("similarDetected") ?: false,
            coverUrl = getString("coverUrl").orEmpty(),
            previewHeading = title,
            previewBody = getString("description") ?: "",
            status = status,
            rejectReason = getString("rejectionReason"),
            sellerId = getString("sellerId") ?: "",
            fileUrl = getString("fileUrl") ?: "",
            salesCount = (getLong("salesCount") ?: 0L).toInt(),
        )
    }

    // =====================================================================
    // Full Admin Control Center, App Branding/Config & Starter Cards
    // =====================================================================

    fun observeAppConfig(): Flow<AppGlobalConfig> =
        db.collection("app_config").document("global")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) {
                    AppGlobalConfig()
                } else {
                    AppGlobalConfig(
                        appNameAr = snap.getString("appNameAr")?.ifBlank { null } ?: "RCZ",
                        appNameEn = snap.getString("appNameEn")?.ifBlank { null } ?: "RCZ",
                        taglineAr = snap.getString("taglineAr")?.ifBlank { null } ?: "ذاكر بذكاء. تفوق بثقة.",
                        taglineEn = snap.getString("taglineEn")?.ifBlank { null } ?: "Study smart. Excel with confidence.",
                        appLogoUrl = snap.getString("appLogoUrl").orEmpty(),
                        splashBannerUrl = snap.getString("splashBannerUrl").orEmpty(),
                        monthlyPriceEgp = (snap.getLong("monthlyPriceEgp") ?: 29L).toInt().coerceAtLeast(0),
                        annualPriceEgp = (snap.getLong("annualPriceEgp") ?: 19L).toInt().coerceAtLeast(0),
                        commissionPercent = (snap.getLong("commissionPercent") ?: 13L).toInt().coerceIn(0, 50),
                        minWithdrawalEgp = (snap.getLong("minWithdrawalEgp") ?: 50L).toInt().coerceAtLeast(1),
                        freeMaxDecks = (snap.getLong("freeMaxDecks") ?: 5L).toInt().coerceAtLeast(1),
                        freeMaxCards = (snap.getLong("freeMaxCards") ?: 100L).toInt().coerceAtLeast(1),
                        welcomeCoins = (snap.getLong("welcomeCoins") ?: 0L).toInt().coerceAtLeast(0),
                        defaultDailyGoal = (snap.getLong("defaultDailyGoal") ?: 20L).toInt().coerceAtLeast(1),
                        marketplaceEnabled = snap.getBoolean("marketplaceEnabled") ?: true,
                        aiGeneratorEnabled = snap.getBoolean("aiGeneratorEnabled") ?: true,
                        competitionsEnabled = snap.getBoolean("competitionsEnabled") ?: true,
                        withdrawalsEnabled = snap.getBoolean("withdrawalsEnabled") ?: true,
                        registrationEnabled = snap.getBoolean("registrationEnabled") ?: true,
                        maintenanceMode = snap.getBoolean("maintenanceMode") ?: false,
                        maintenanceMessageAr = snap.getString("maintenanceMessageAr")?.ifBlank { null }
                            ?: "التطبيق تحت الصيانة حالياً، سنعود قريباً.",
                        maintenanceMessageEn = snap.getString("maintenanceMessageEn")?.ifBlank { null }
                            ?: "App is currently under maintenance. We will be back soon.",
                        announcementAr = snap.getString("announcementAr").orEmpty(),
                        announcementEn = snap.getString("announcementEn").orEmpty(),
                    )
                }
            }
            .catch { error ->
                val firestoreError = unwrapFirestoreError(error)
                if (firestoreError == null && error is CancellationException) throw error
                Log.w(TAG, "AppConfig listener fallback: ${error.message}")
                emit(AppGlobalConfig())
            }

    suspend fun saveAppConfig(config: AppGlobalConfig): Result<Unit> {
        val docPath = "app_config/global"
        return try {
            val adminUid = requireUid()
            val payload = mapOf(
                "appNameAr" to config.appNameAr.trim().take(80).ifBlank { "RCZ" },
                "appNameEn" to config.appNameEn.trim().take(80).ifBlank { "RCZ" },
                "taglineAr" to config.taglineAr.trim().take(200),
                "taglineEn" to config.taglineEn.trim().take(200),
                "appLogoUrl" to config.appLogoUrl.trim().take(800),
                "splashBannerUrl" to config.splashBannerUrl.trim().take(800),
                "monthlyPriceEgp" to config.monthlyPriceEgp.coerceIn(0, 100000),
                "annualPriceEgp" to config.annualPriceEgp.coerceIn(0, 100000),
                "commissionPercent" to config.commissionPercent.coerceIn(0, 50),
                "minWithdrawalEgp" to config.minWithdrawalEgp.coerceIn(1, 100000),
                "freeMaxDecks" to config.freeMaxDecks.coerceIn(1, 1000),
                "freeMaxCards" to config.freeMaxCards.coerceIn(1, 100000),
                "welcomeCoins" to config.welcomeCoins.coerceIn(0, 100000),
                "defaultDailyGoal" to config.defaultDailyGoal.coerceIn(1, 1000),
                "marketplaceEnabled" to config.marketplaceEnabled,
                "aiGeneratorEnabled" to config.aiGeneratorEnabled,
                "competitionsEnabled" to config.competitionsEnabled,
                "withdrawalsEnabled" to config.withdrawalsEnabled,
                "registrationEnabled" to config.registrationEnabled,
                "maintenanceMode" to config.maintenanceMode,
                "maintenanceMessageAr" to config.maintenanceMessageAr.trim().take(300),
                "maintenanceMessageEn" to config.maintenanceMessageEn.trim().take(300),
                "announcementAr" to config.announcementAr.trim().take(300),
                "announcementEn" to config.announcementEn.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
                "updatedBy" to adminUid,
            )
            db.collection("app_config").document("global").set(payload, SetOptions.merge()).await()
            logAdminAction(adminUid, "update_app_config", "global", "Updated global app settings")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun uploadAppBrandAsset(
        uri: Uri,
        folder: String,
        onProgress: (Float) -> Unit = {},
    ): Result<String> {
        return try {
            requireUid()
            val safeFolder = sanitizeId(folder, "branding")
            val ref = Firebase.storage.reference
                .child("app_branding")
                .child(safeFolder)
                .child("${System.currentTimeMillis()}.jpg")
            onProgress(0.1f)
            val task = ref.putFile(uri)
            task.addOnProgressListener { snap ->
                val total = snap.totalByteCount
                if (total > 0L) {
                    onProgress((snap.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0.1f, 0.98f))
                }
            }
            task.await()
            val url = ref.downloadUrl.await().toString().take(800)
            onProgress(1f)
            Result.success(url)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Brand asset upload failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    fun observeStarterCards(): Flow<List<StarterCard>> = flow {
        if (auth.currentUser == null) {
            emit(emptyList())
            return@flow
        }
        val path = "starter_cards"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val title = doc.getString("title") ?: return@mapNotNull null
                        val question = doc.getString("question") ?: return@mapNotNull null
                        StarterCard(
                            id = doc.id,
                            title = title,
                            subject = doc.getString("subject") ?: "عام",
                            question = question,
                            answer = doc.getString("answer").orEmpty(),
                            imageUrl = doc.getString("imageUrl").orEmpty(),
                            deckTitleAr = doc.getString("deckTitleAr").orEmpty(),
                            deckTitleEn = doc.getString("deckTitleEn").orEmpty(),
                            active = doc.getBoolean("active") ?: true,
                            createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                        )
                    }.sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Starter cards listener error: ${error.message}")
                    emit(emptyList())
                },
        )
    }

    suspend fun saveStarterCard(card: StarterCard): Result<Unit> {
        val safeId = sanitizeId(card.id.ifBlank { "sc-${System.currentTimeMillis()}" }, "sc")
        val docPath = "starter_cards/$safeId"
        return try {
            val adminUid = requireUid()
            val createdTs = if (card.createdAtMillis > 0L) {
                Timestamp(Date(card.createdAtMillis))
            } else {
                FieldValue.serverTimestamp()
            }
            val payload = mapOf(
                "title" to card.title.trim().take(160).ifBlank { "كارت دراسي" },
                "subject" to card.subject.trim().take(80).ifBlank { "عام" },
                "question" to card.question.trim().take(2000).ifBlank { "سؤال" },
                "answer" to card.answer.trim().take(4000).ifBlank { "إجابة" },
                "imageUrl" to card.imageUrl.trim().take(800),
                "deckTitleAr" to card.deckTitleAr.trim().take(160),
                "deckTitleEn" to card.deckTitleEn.trim().take(160),
                "active" to card.active,
                "createdAt" to createdTs,
            )
            db.collection("starter_cards").document(safeId).set(payload).await()
            logAdminAction(adminUid, "save_starter_card", safeId, card.title.take(100))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteStarterCard(cardId: String): Result<Unit> {
        val safeId = sanitizeId(cardId, "sc")
        val docPath = "starter_cards/$safeId"
        return try {
            val adminUid = requireUid()
            db.collection("starter_cards").document(safeId).delete().await()
            logAdminAction(adminUid, "delete_starter_card", safeId, "Deleted starter card")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllUsers(): Flow<List<AdminUserSummary>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        val statsMap = doc.get("stats") as? Map<*, *>
                        AdminUserSummary(
                            uid = doc.id,
                            name = doc.getString("name").orEmpty(),
                            email = doc.getString("email").orEmpty(),
                            avatarUrl = doc.getString("avatarUrl") ?: doc.getString("photoUrl") ?: "",
                            plan = doc.getString("plan") ?: "free",
                            role = doc.getString("role") ?: "user",
                            coins = (doc.getLong("coins") ?: 0L).toInt(),
                            withdrawableEgp = (doc.getLong("withdrawableEgp") ?: 0L).toInt(),
                            sellerSalesCount = (doc.getLong("sellerSalesCount") ?: 0L).toInt(),
                            totalCardsStudied = (statsMap?.get("totalCardsStudied") as? Number)?.toInt() ?: 0,
                            suspended = doc.getBoolean("suspended") ?: false,
                            createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                        )
                    }.sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                },
        )
    }

    suspend fun adminUpdateUser(targetUid: String, updates: Map<String, Any?>): Result<Unit> {
        val safeUid = sanitizeId(targetUid, "user")
        val docPath = "users/$safeUid"
        return try {
            val adminUid = requireUid()
            val payload = updates.toMutableMap().apply {
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(safeUid).update(payload).await()
            logAdminAction(adminUid, "admin_update_user", safeUid, updates.keys.joinToString(","))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllOrders(): Flow<List<AdminOrderSummary>> = flow {
        val path = "orders"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val amount = (doc.get("amount") as? Number)?.toDouble() ?: return@mapNotNull null
                        val ts = (doc.getTimestamp("createdAt") ?: doc.getTimestamp("timestamp"))?.toDate()?.time ?: 0L
                        AdminOrderSummary(
                            id = doc.id,
                            buyerId = doc.getString("buyerId").orEmpty(),
                            sellerId = doc.getString("sellerId").orEmpty(),
                            productId = doc.getString("productId").orEmpty(),
                            amountEgp = amount,
                            sellerEarningsEgp = (doc.get("sellerEarnings") as? Number)?.toDouble() ?: 0.0,
                            rczCommissionEgp = (doc.get("rczCommission") as? Number)?.toDouble() ?: 0.0,
                            status = doc.getString("status") ?: "pending",
                            createdAtMillis = ts,
                        )
                    }.sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                },
        )
    }

    fun observeAllWithdrawals(): Flow<List<AdminWithdrawalItem>> = flow {
        val path = "withdrawals"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val amount = (doc.get("amountEgp") as? Number)?.toInt() ?: return@mapNotNull null
                        AdminWithdrawalItem(
                            id = doc.id,
                            sellerId = doc.getString("sellerId").orEmpty(),
                            amountEgp = amount,
                            methodLabel = doc.getString("methodLabel").orEmpty(),
                            accountMask = doc.getString("accountMask").orEmpty(),
                            status = doc.getString("status") ?: "pending",
                            createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                        )
                    }.sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                },
        )
    }

    suspend fun adminModerateWithdrawal(
        withdrawalId: String,
        sellerId: String,
        amountEgp: Int,
        newStatus: String,
    ): Result<Unit> {
        val safeId = sanitizeId(withdrawalId, "wd")
        val docPath = "withdrawals/$safeId"
        return try {
            val adminUid = requireUid()
            val ref = db.collection("withdrawals").document(safeId)
            val snap = ref.get().await()
            val prevStatus = snap.getString("status") ?: "pending"
            val targetStatus = when (newStatus) {
                "completed", "rejected" -> newStatus
                else -> "pending"
            }
            ref.update("status", targetStatus).await()
            if (targetStatus == "rejected" && prevStatus == "pending" && sellerId.isNotBlank() && amountEgp > 0) {
                val safeSellerId = sanitizeId(sellerId, "seller")
                db.collection("users").document(safeSellerId)
                    .update(
                        mapOf(
                            "withdrawableEgp" to FieldValue.increment(amountEgp.toLong()),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    .await()
            }
            logAdminAction(adminUid, "moderate_withdrawal", safeId, "$prevStatus -> $targetStatus ($amountEgp EGP)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAllBugReports(): Flow<List<AdminBugReportItem>> = flow {
        val path = "bug_reports"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        val title = doc.getString("title") ?: return@mapNotNull null
                        AdminBugReportItem(
                            id = doc.id,
                            reporterId = doc.getString("reporterId").orEmpty(),
                            category = doc.getString("category").orEmpty(),
                            title = title,
                            description = doc.getString("description").orEmpty(),
                            deviceInfo = doc.getString("deviceInfo").orEmpty(),
                            status = doc.getString("status") ?: "open",
                            createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                        )
                    }.sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                },
        )
    }

    suspend fun adminResolveBugReport(reportId: String, status: String): Result<Unit> {
        val safeId = sanitizeId(reportId, "bug")
        val docPath = "bug_reports/$safeId"
        return try {
            val adminUid = requireUid()
            val safeStatus = if (status == "open") "open" else "resolved"
            db.collection("bug_reports").document(safeId).update("status", safeStatus).await()
            logAdminAction(adminUid, "resolve_bug_report", safeId, safeStatus)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeAdminReports(): Flow<List<AdminReportItem>> = flow {
        val path = "admin_reports"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        AdminReportItem(
                            id = doc.id,
                            title = doc.getString("title") ?: doc.getString("reason") ?: doc.id,
                            details = doc.getString("details") ?: doc.getString("description") ?: "",
                            status = doc.getString("status") ?: "open",
                            createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
                        )
                    }.sortedByDescending { it.createdAtMillis }
                }
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                    throw error
                },
        )
    }

    suspend fun adminResolveReport(reportId: String, status: String): Result<Unit> {
        val safeId = sanitizeId(reportId, "rep")
        val docPath = "admin_reports/$safeId"
        return try {
            val adminUid = requireUid()
            db.collection("admin_reports").document(safeId)
                .set(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()), SetOptions.merge())
                .await()
            logAdminAction(adminUid, "resolve_admin_report", safeId, status)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminCreateCompetition(
        title: String,
        type: String,
        prizeCoins: Int,
        isPremium: Boolean,
        durationHours: Int,
    ): Result<Unit> {
        val id = sanitizeId("comp-${System.currentTimeMillis()}", "comp")
        val nowMillis = System.currentTimeMillis()
        val start = Timestamp(Date(nowMillis + 60_000L))
        val end = Timestamp(Date(nowMillis + durationHours.coerceIn(1, 720) * 3_600_000L))
        val cleanTitle = title.trim().take(160).ifBlank { "مسابقة RCZ" }
        val safePrize = prizeCoins.coerceIn(0, 1_000_000)
        return try {
            val adminUid = requireUid()
            if (type == "tournament") {
                db.collection("tournaments").document(id).set(
                    mapOf(
                        "title" to cleanTitle,
                        "status" to "active",
                        "startTime" to Timestamp(Date(nowMillis)),
                        "endTime" to end,
                        "prizeCoins" to safePrize,
                        "participants" to emptyList<String>(),
                        "isPremium" to isPremium,
                    ),
                ).await()
            } else {
                db.collection("competitions").document(id).set(
                    mapOf(
                        "title" to cleanTitle,
                        "type" to if (type == "battle") "battle" else "daily",
                        "status" to "upcoming",
                        "startTime" to start,
                        "endTime" to end,
                        "prizeCoins" to safePrize,
                        "participants" to emptyList<String>(),
                        "isPremium" to isPremium,
                    ),
                ).await()
            }
            logAdminAction(adminUid, "create_competition", id, cleanTitle)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "competitions/$id")
            Result.failure(e)
        }
    }

    suspend fun adminDeleteTournament(tournamentId: String): Result<Unit> {
        val safeId = sanitizeId(tournamentId, "comp")
        return try {
            val adminUid = requireUid()
            db.collection("tournaments").document(safeId).delete().await()
            logAdminAction(adminUid, "delete_tournament", safeId, "Deleted tournament")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "tournaments/$safeId")
            Result.failure(e)
        }
    }

    suspend fun adminUpdateMarketplaceProduct(
        productId: String,
        title: String,
        subject: String,
        description: String,
        priceEgp: Int,
        featured: Boolean,
        status: String,
    ): Result<Unit> {
        val safeId = sanitizeId(productId, "prod")
        val docPath = "marketplace/$safeId"
        return try {
            val adminUid = requireUid()
            db.collection("marketplace").document(safeId)
                .update(
                    mapOf(
                        "title" to title.trim().take(160).ifBlank { "محتوى دراسي" },
                        "subject" to subject.trim().take(80).ifBlank { "عام" },
                        "description" to description.trim().take(2000),
                        "price" to priceEgp.coerceIn(0, 100000).toDouble(),
                        "featured" to featured,
                        "status" to status,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
                .await()
            logAdminAction(adminUid, "admin_edit_product", safeId, "$title ($priceEgp EGP)")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteMarketplaceProduct(productId: String): Result<Unit> {
        val safeId = sanitizeId(productId, "prod")
        val docPath = "marketplace/$safeId"
        return try {
            val adminUid = requireUid()
            db.collection("marketplace").document(safeId).delete().await()
            logAdminAction(adminUid, "admin_delete_product", safeId, "Deleted product")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun formatLastStudied(ts: Timestamp?): String {
        if (ts == null) return ""
        val date = ts.toDate()
        val diffMins = ((System.currentTimeMillis() - date.time) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMins < 5L -> "الآن"
            diffMins < 1440L -> "اليوم"
            diffMins < 2880L -> "أمس"
            else -> SimpleDateFormat("dd/MM/yyyy", Locale.US).format(date)
        }
    }

    private fun formatRemainingTime(endMillis: Long?, nowMillis: Long): String {
        if (endMillis == null) return "00:00:00"
        val remainingSec = ((endMillis - nowMillis) / 1000L).coerceAtLeast(0L)
        val hours = remainingSec / 3600L
        val mins = (remainingSec % 3600L) / 60L
        val secs = remainingSec % 60L
        return "%02d:%02d:%02d".format(hours, mins, secs)
    }
}
