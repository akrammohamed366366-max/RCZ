package com.example.data

import com.example.model.*

object RczSeedData {
    val initialProfile = UserProfile()

    val initialDecks: List<Deck> = emptyList()

    val examQuestions: List<ExamQuestion> = emptyList()

    val initialProducts: List<MarketplaceProduct> = emptyList()

    val leaderboard: List<LeaderboardEntry> = emptyList()

    val initialFriends: List<FriendProfile> = emptyList()

    val friendStreaks: List<FriendStreak> = emptyList()

    val activeBattles: List<QuizBattle> = emptyList()

    val initialTournaments: List<Tournament> = emptyList()

    val badges = listOf(
        AchievementBadge(
            id = "b-streak7",
            shortLabel = "7 أيام",
            title = "متعلم مثابر",
            description = "أكمل 7 أيام متتالية من المراجعة اليومية.",
            unlocked = false,
            accent = DeckAccent.ORANGE,
            condition = "حافظ على المذاكرة لمدة 7 أيام متتالية دون انقطاع.",
        ),
        AchievementBadge(
            id = "b-acc85",
            shortLabel = "دقة 85%+",
            title = "قناص الإجابات",
            description = "حقق دقة أعلى من 85% في 10 جلسات متتالية.",
            unlocked = false,
            accent = DeckAccent.GOLD,
            condition = "حقق دقة إجابات تتجاوز 85% في 10 جلسات دراسة متتالية.",
        ),
        AchievementBadge(
            id = "b-wins10",
            shortLabel = "10 فوز",
            title = "بطل التحديات",
            description = "فز في 10 مسابقات أمام زملائك.",
            unlocked = false,
            accent = DeckAccent.BLUE,
            condition = "حقق الفوز في 10 مسابقات أو تحديات أمام زملائك.",
        ),
        AchievementBadge(
            id = "b-streak100",
            shortLabel = "100 يوم",
            title = "أسطورة الـ 100 يوم",
            description = "حافظ على Streak لمدة 100 يوم متواصل.",
            unlocked = false,
            accent = DeckAccent.VIOLET,
            condition = "واصل المذاكرة يومياً لمدة 100 يوم متتالية.",
        ),
    )

    val initialActivities: List<ActivityEvent> = emptyList()

    val initialAdminSubmissions: List<AdminSubmission> = emptyList()

    val initialNotifications: List<AppNotification> = emptyList()
}
