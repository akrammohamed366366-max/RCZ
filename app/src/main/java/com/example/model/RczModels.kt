package com.example.model

import androidx.compose.runtime.Immutable

enum class DeckAccent {
    BLUE,
    VIOLET,
    GREEN,
    ORANGE,
    GOLD,
}

enum class SellerBadge {
    ELITE,
    TOP,
    VERIFIED,
    NEW,
}

enum class SubmissionStatus {
    PENDING,
    APPROVED,
    REJECTED,
}

enum class MarketplaceSortOption(val labelAr: String) {
    BEST_SELLING("الأكثر مبيعاً"),
    NEWEST("الأحدث"),
    TOP_RATED("الأعلى تقييماً"),
    PRICE("السعر"),
}

@Immutable
data class Flashcard(
    val id: String,
    val question: String,
    val answer: String,
    val imageUrl: String? = null,
    val lastRating: String? = null,
    val intervalDays: Int = 1,
    val easeFactor: Double = 2.5,
    val dueDateMillis: Long = 0L,
)

@Immutable
data class Deck(
    val id: String,
    val title: String,
    val subject: String,
    val accent: DeckAccent,
    val totalCards: Int,
    val dueToday: Int,
    val lastReviewedLabel: String,
    val progressPercent: Int,
    val cards: List<Flashcard>,
    val lastStudiedMillis: Long = 0L,
    val colorHex: String? = null,
)

@Immutable
data class ExamQuestion(
    val id: String,
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val topic: String,
    val explanation: String? = null,
)

@Immutable
data class TopicBreakdown(
    val topic: String,
    val percent: Int,
    val needsReview: Boolean = false,
)

@Immutable
data class ProductReview(
    val id: String,
    val reviewerName: String,
    val reviewerAvatar: String,
    val rating: String,
    val comment: String,
)

@Immutable
data class SellerPublicProfile(
    val uid: String,
    val name: String,
    val avatarUrl: String,
    val badge: SellerBadge = SellerBadge.VERIFIED,
    val salesCount: Int = 0,
    val rating: Double = 5.0,
)

@Immutable
data class MarketplaceProduct(
    val id: String,
    val title: String,
    val subject: String,
    val shortSubtitle: String,
    val description: String,
    val moreDescription: String,
    val priceEgp: Int,
    val sellerName: String,
    val sellerShortName: String,
    val sellerAvatar: String,
    val sellerBadge: SellerBadge,
    val rating: Double,
    val reviewCount: Int,
    val pagesMeta: String,
    val formatMeta: String,
    val updatedMeta: String,
    val coverUrl: String,
    val isFeatured: Boolean,
    val isPurchased: Boolean = false,
    val isBookmarked: Boolean = false,
    val reviews: List<ProductReview> = emptyList(),
    val previewUrls: List<String> = emptyList(),
    val sellerId: String = "rcz_official",
    val salesCount: Int = 0,
    val createdAtMillis: Long = 0L,
)

@Immutable
data class LeaderboardEntry(
    val rank: Int,
    val name: String,
    val avatarUrl: String,
    val points: Int,
    val isCurrentUser: Boolean = false,
)

@Immutable
data class QuizBattle(
    val id: String,
    val opponentName: String,
    val opponentAvatar: String,
    val subject: String,
    val myScore: Int,
    val opponentScore: Int,
    val deckId: String = "default",
    val durationMinutes: Int = 5,
    val status: String = "active",
)

@Immutable
data class Tournament(
    val id: String,
    val title: String,
    val prizeCoins: Int,
    val participants: Int,
    val timeLeft: String,
    val joined: Boolean = false,
    val endTimeMillis: Long = 0L,
    val status: String = "active",
)

@Immutable
data class UpcomingCompetition(
    val id: String,
    val title: String,
    val startTimeMillis: Long,
    val prizeCoins: Int = 5000,
    val isPremium: Boolean = false,
)

@Immutable
data class FriendProfile(
    val id: String,
    val name: String,
    val avatarUrl: String,
    val streakDays: Int,
)

@Immutable
data class FriendStreak(
    val name: String,
    val avatarUrl: String,
    val daysLabel: String,
    val isCurrentUser: Boolean = false,
)

@Immutable
data class AchievementBadge(
    val id: String,
    val shortLabel: String,
    val title: String,
    val description: String,
    val unlocked: Boolean,
    val accent: DeckAccent,
    val condition: String = description,
)

@Immutable
data class ActivityEvent(
    val id: String,
    val description: String,
    val timeLabel: String,
)

@Immutable
data class AdminSubmission(
    val id: String,
    val title: String,
    val meta: String,
    val sellerName: String,
    val sellerAvatar: String,
    val sellerBadge: SellerBadge,
    val subject: String,
    val submittedAgo: String,
    val priceEgp: Int,
    val plagiarismPercent: Int,
    val similarDetected: Boolean,
    val coverUrl: String,
    val previewHeading: String,
    val previewBody: String,
    val status: SubmissionStatus = SubmissionStatus.PENDING,
    val rejectReason: String? = null,
    val sellerId: String = "",
    val fileUrl: String = "",
    val salesCount: Int = 0,
)

@Immutable
data class AppNotification(
    val id: String,
    val title: String,
    val body: String,
    val timeAgo: String,
)

@Immutable
data class UserProfile(
    val firstName: String = "يوسف",
    val fullName: String = "يوسف محمود",
    val email: String = "youssef@rcz.edu",
    val avatarUrl: String,
    val isPremium: Boolean = false,
    val billingCycle: String = "annual",
    val cardsReviewedToday: Int = 42,
    val dailyGoal: Int = 50,
    val currentStreakDays: Int = 7,
    val rczCoins: Int = 1250,
    val totalCardsStudied: Int = 1480,
    val longestStreakDays: Int = 21,
    val accuracyPercent: Int = 89,
    val competitionWins: Int = 14,
    val sellerSalesCount: Int = 38,
    val sellerEarningsEgp: Int = 1490,
    val withdrawableEgp: Int = 1420,
    val sellerBadge: SellerBadge = SellerBadge.VERIFIED,
)

@Immutable
data class AppSettings(
    val isDarkTheme: Boolean = true,
    val fontSizeStep: Int = 2, // 1=صغير, 2=متوسط, 3=كبير
    val dailyReminderEnabled: Boolean = true,
    val reminderTime: String = "20:00",
    val competitionAlertsEnabled: Boolean = true,
    val marketplaceUpdatesEnabled: Boolean = false,
    val cardsPerSession: Int = 20,
    val soundOnRating: Boolean = true,
)

@Immutable
data class PayoutMethod(
    val id: String,
    val type: String, // "vodafone_cash" | "instapay" | "bank"
    val label: String,
    val accountNumber: String,
    val holderName: String,
    val isDefault: Boolean = false,
)

@Immutable
data class WithdrawalRecord(
    val id: String,
    val amountEgp: Int,
    val methodLabel: String,
    val accountMask: String,
    val status: String, // "pending" | "completed"
    val dateLabel: String,
)

