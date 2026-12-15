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

enum class MarketplaceSortOption(val labelAr: String, val labelEn: String) {
    BEST_SELLING("الأكثر مبيعاً", "Best Selling"),
    NEWEST("الأحدث", "Newest"),
    TOP_RATED("الأعلى تقييماً", "Top Rated"),
    PRICE("السعر", "Price");

    fun label(isArabic: Boolean): String = if (isArabic) labelAr else labelEn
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
    val badge: SellerBadge = SellerBadge.NEW,
    val salesCount: Int = 0,
    val rating: Double = 0.0,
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
    val prizeCoins: Int = 0,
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
    val firstName: String = "",
    val fullName: String = "",
    val email: String = "",
    val avatarUrl: String = "",
    val isPremium: Boolean = false,
    val billingCycle: String = "annual",
    val cardsReviewedToday: Int = 0,
    val dailyGoal: Int = 20,
    val currentStreakDays: Int = 0,
    val rczCoins: Int = 0,
    val totalCardsStudied: Int = 0,
    val longestStreakDays: Int = 0,
    val accuracyPercent: Int = 0,
    val competitionWins: Int = 0,
    val sellerSalesCount: Int = 0,
    val sellerEarningsEgp: Int = 0,
    val withdrawableEgp: Int = 0,
    val sellerBadge: SellerBadge = SellerBadge.NEW,
    val role: String = "user",
    val suspended: Boolean = false,
)

@Immutable
data class AppSettings(
    val isDarkTheme: Boolean = true,
    val languageCode: String = "ar", // "ar" | "en"
    val fontSizeStep: Int = 2, // 1=small, 2=medium, 3=large
    val dailyReminderEnabled: Boolean = true,
    val reminderTime: String = "20:00",
    val competitionAlertsEnabled: Boolean = true,
    val marketplaceUpdatesEnabled: Boolean = false,
    val cardsPerSession: Int = 20,
    val soundOnRating: Boolean = true,
) {
    val isArabic: Boolean get() = languageCode != "en"
}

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
    val status: String, // "pending" | "completed" | "rejected"
    val dateLabel: String,
)

@Immutable
data class AppGlobalConfig(
    val appNameAr: String = "RCZ",
    val appNameEn: String = "RCZ",
    val taglineAr: String = "ذاكر بذكاء. تفوق بثقة.",
    val taglineEn: String = "Study smart. Excel with confidence.",
    val appLogoUrl: String = "",
    val splashBannerUrl: String = "",
    val monthlyPriceEgp: Int = 29,
    val annualPriceEgp: Int = 19,
    val commissionPercent: Int = 13,
    val minWithdrawalEgp: Int = 50,
    val freeMaxDecks: Int = 5,
    val freeMaxCards: Int = 100,
    val welcomeCoins: Int = 0,
    val defaultDailyGoal: Int = 20,
    val marketplaceEnabled: Boolean = true,
    val aiGeneratorEnabled: Boolean = true,
    val competitionsEnabled: Boolean = true,
    val withdrawalsEnabled: Boolean = true,
    val registrationEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val maintenanceMessageAr: String = "التطبيق تحت الصيانة حالياً، سنعود قريباً.",
    val maintenanceMessageEn: String = "App is currently under maintenance. We will be back soon.",
    val announcementAr: String = "",
    val announcementEn: String = "",
)

@Immutable
data class StarterCard(
    val id: String,
    val title: String,
    val subject: String,
    val question: String,
    val answer: String,
    val imageUrl: String = "",
    val deckTitleAr: String = "",
    val deckTitleEn: String = "",
    val active: Boolean = true,
    val createdAtMillis: Long = 0L,
)

@Immutable
data class AdminUserSummary(
    val uid: String,
    val name: String,
    val email: String,
    val avatarUrl: String,
    val plan: String,
    val role: String,
    val coins: Int,
    val withdrawableEgp: Int,
    val sellerSalesCount: Int,
    val totalCardsStudied: Int,
    val suspended: Boolean = false,
    val createdAtMillis: Long = 0L,
)

@Immutable
data class AdminWithdrawalItem(
    val id: String,
    val sellerId: String,
    val amountEgp: Int,
    val methodLabel: String,
    val accountMask: String,
    val status: String,
    val createdAtMillis: Long = 0L,
)

@Immutable
data class AdminBugReportItem(
    val id: String,
    val reporterId: String,
    val category: String,
    val title: String,
    val description: String,
    val deviceInfo: String,
    val status: String,
    val createdAtMillis: Long = 0L,
)

@Immutable
data class AdminReportItem(
    val id: String,
    val title: String,
    val details: String,
    val status: String,
    val createdAtMillis: Long = 0L,
)

@Immutable
data class AdminOrderSummary(
    val id: String,
    val buyerId: String,
    val sellerId: String,
    val productId: String,
    val amountEgp: Double,
    val sellerEarningsEgp: Double,
    val rczCommissionEgp: Double,
    val status: String,
    val createdAtMillis: Long = 0L,
)


