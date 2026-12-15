package com.example.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val displayName: String) {
    AR("ar", "العربية"),
    EN("en", "English");

    companion object {
        fun fromCode(code: String): AppLanguage = if (code == "en") EN else AR
    }
}

@Immutable
interface RczStrings {
    val isArabic: Boolean
    val currencyEgp: String
    // Common
    val back: String
    val close: String
    val cancel: String
    val save: String
    val delete: String
    val confirm: String
    val next: String
    val previous: String
    val skip: String
    val apply: String
    val clear: String
    val retry: String
    val toggleTheme: String
    val switchLanguageLabel: String
    val loading: String
    val today: String
    val justNow: String
    val freeLabel: String
    val premiumLabel: String
    // Bottom Nav
    val tabHome: String
    val tabDecks: String
    val tabMarketplace: String
    val tabCompete: String
    val tabProfile: String
    // Splash & Onboarding
    val splashTagline: String
    val onboardingSkip: String
    val onboardingNext: String
    val onboardingStart: String
    val onboardingSlide1Title: String
    val onboardingSlide1Subtitle: String
    val onboardingSlide2Title: String
    val onboardingSlide2Subtitle: String
    val onboardingSlide3Title: String
    val onboardingSlide3Subtitle: String
    // Auth
    val loginTab: String
    val registerTab: String
    val fullName: String
    val email: String
    val password: String
    val confirmPassword: String
    val forgotPassword: String
    val loginButton: String
    val createAccountButton: String
    val orDivider: String
    val continueGoogle: String
    val continueApple: String
    val continueGuest: String
    val enterValidEmail: String
    val enterEmailFirstForReset: String
    val enterFullName: String
    val passwordMinChars: String
    val passwordsDoNotMatch: String
    val invalidCredentialsError: String
    val userDisabledError: String
    val registrationDisabledMessage: String
    val emailVerificationHint: String
    val resetEmailSent: String
    val registrationSuccess: String
    val loginSuccess: String
    // Plan Selection
    val choosePlanTitle: String
    val choosePlanSubtitle: String
    val freePlanBadge: String
    val freePlanCta: String
    val popularBadge: String
    val startPremiumCta: String
    val skipNow: String
    val freeFeaturesList: List<String>
    val premiumFeaturesList: List<String>
    // Home Dashboard
    val welcomeBack: String
    val guestStudentName: String
    val dailyGoalTitle: String
    val cardsCountLabel: String
    val streakTitle: String
    val daysUnit: String
    val coinsTitle: String
    val quickActions: String
    val startStudying: String
    val aiGenerate: String
    val examMode: String
    val leaderboard: String
    val friendActivity: String
    val upcomingCompetition: String
    val noUpcomingCompetition: String
    val joinNow: String
    val notificationsTitle: String
    val noNotifications: String
    val clearAll: String
    val noFriendsYet: String
    val noLeaderboardYet: String
    val noDecksYetHome: String
    val featuredMarketplace: String
    val noMarketplaceYet: String
    val starterCardsTitle: String
    val maintenanceTitle: String
    // Decks
    val myDecksTitle: String
    val searchDecksHint: String
    val filterAll: String
    val createDeckTitle: String
    val newDeckManual: String
    val newDeckAi: String
    val deckTitleLabel: String
    val subjectLabel: String
    val accentColorLabel: String
    val cardsSectionTitle: String
    val addCard: String
    val questionLabel: String
    val answerLabel: String
    val saveDeckButton: String
    val dueTodayLabel: String
    val renameDeck: String
    val deleteDeck: String
    val noDecksFound: String
    val freeDeckLimitReached: String
    // AI Generator
    val aiGeneratorTitle: String
    val aiTopicLabel: String
    val aiNotesLabel: String
    val aiCardCountLabel: String
    val aiGenerateButton: String
    val aiGeneratingButton: String
    val aiFeatureDisabled: String
    // Study & Exam
    val studyCardsTitle: String
    val tapToFlip: String
    val answerLabelFace: String
    val rateHard: String
    val rateGood: String
    val rateEasy: String
    val swipeHint: String
    val noCardsInDeck: String
    val backToDecks: String
    val deckCompleted: String
    val cardsMetric: String
    val accuracyMetric: String
    val timeMetric: String
    val studyAgain: String
    val examResultTitle: String
    val excellentPerf: String
    val goodPerf: String
    val needsReviewPerf: String
    val correctAnswers: String
    val wrongAnswers: String
    val topicBreakdownTitle: String
    val reviewAnswers: String
    val retakeExam: String
    val exitExam: String
    val finishExam: String
    val explanationPrefix: String
    val questionCounterPrefix: String
    val timeLeftDesc: String
    val noExamQuestions: String
    // Marketplace
    val marketplaceTitle: String
    val searchNotesHint: String
    val sellYourContent: String
    val bestSelling: String
    val viewAll: String
    val allNotes: String
    val productsCountSuffix: String
    val noMatchingNotes: String
    val adjustFiltersHint: String
    val resetFilters: String
    val filterAndSort: String
    val priceRange: String
    val subjectsTitle: String
    val sortByTitle: String
    val verifiedOnly: String
    val purchasedBadge: String
    val ownedLabel: String
    val openInDecks: String
    val buyNow: String
    val rczGuarantee: String
    val aboutContent: String
    val previewSection: String
    val buyToSeeFull: String
    val reviewsSection: String
    val allReviews: String
    val showLess: String
    val showMore: String
    val viewProfile: String
    val productNotAvailable: String
    val backToMarketplace: String
    val removedFromBookmarks: String
    val savedToBookmarks: String
    val marketplaceDisabledMsg: String
    // Purchase Success
    val purchaseSuccessTitle: String
    val purchaseSuccessSubtitle: String
    val amountPaid: String
    val orderIdLabel: String
    val orderStatusLabel: String
    val orderConfirmed: String
    val startStudyingInDecks: String
    // Upload & Sell
    val uploadSellTitle: String
    val stepDetails: String
    val stepFile: String
    val stepReview: String
    val contentTitleLabel: String
    val contentTitlePlaceholder: String
    val contentTitleRequired: String
    val shortDescriptionLabel: String
    val priceEgpLabel: String
    val priceRequiredError: String
    val youWillReceivePrefix: String
    val rczCommissionLabel: String
    val coverImageTitle: String
    val pickCoverImage: String
    val coverFormatsHint: String
    val coverUploaded: String
    val changeCover: String
    val contentFileTitle: String
    val uploadFileHere: String
    val readyToUpload: String
    val fileLimitHint: String
    val fileTooLargeError: String
    val contentSummaryTitle: String
    val sellerAgreementTitle: String
    val agreeToTerms: String
    val sendForReview: String
    val sentForReviewTitle: String
    val sentForReviewSubtitle: String
    val continueLabel: String
    // My Listings
    val myListingsTitle: String
    val sellNewContent: String
    val filterApproved: String
    val filterPending: String
    val filterRejected: String
    val noListingsInFilter: String
    val uploadFirstListing: String
    val deleteListingTitle: String
    val deleteListingConfirm: String
    val viewInMarketplace: String
    val rejectionReasonPrefix: String
    val salesSuffix: String
    // Compete
    val competeTitle: String
    val tabLeaderboard: String
    val tabBattles: String
    val tabTournaments: String
    val activeBattlesTitle: String
    val newChallengeButton: String
    val noBattlesYet: String
    val playNow: String
    val joinTournament: String
    val joinedTournament: String
    val noTournamentsYet: String
    val premiumFeatureTitle: String
    val upgradeToPremium: String
    val competitionsDisabledMsg: String
    // Profile
    val profileTitle: String
    val totalCardsStat: String
    val longestStreakStat: String
    val accuracyStat: String
    val winsStat: String
    val badgesTitle: String
    val howToEarnPrefix: String
    val sellerDashboardTitle: String
    val totalSalesStat: String
    val totalEarningsStat: String
    val availableBalanceStat: String
    val withdrawEarnings: String
    val manageMyListings: String
    val recentActivityTitle: String
    val noActivityYet: String
    val adminPanelCta: String
    val settingsButton: String
    val signOutButton: String
    val signInWithGoogleCta: String
    // Premium Screen
    val premiumTitle: String
    val premiumSubtitle: String
    val monthlyLabel: String
    val annualSaveLabel: String
    val bestValueBadge: String
    val subscribeNow: String
    val alreadySubscribed: String
    val premiumActivatedMsg: String
    val perMonthSuffix: String
    val cancelAnytimeHint: String
    // Settings / Edit Profile / Payment Methods / Withdraw / Bug Report
    val settingsTitle: String
    val sectionAppearance: String
    val darkModeTitle: String
    val languageTitle: String
    val languageArabic: String
    val languageEnglish: String
    val fontSizeTitle: String
    val fontSmall: String
    val fontMedium: String
    val fontLarge: String
    val sectionNotifications: String
    val dailyStudyReminder: String
    val reminderTimePrefix: String
    val competitionAlerts: String
    val marketplaceUpdates: String
    val sectionStudyPrefs: String
    val cardsPerSession: String
    val soundOnRating: String
    val sectionAccount: String
    val editProfile: String
    val changePassword: String
    val linkedPaymentMethods: String
    val withdrawSellerEarnings: String
    val sectionSupport: String
    val privacyPolicy: String
    val termsConditions: String
    val reportBug: String
    val adminControlCenter: String
    val appVersionLabel: String
    val deleteAccountButton: String
    val deleteAccountTitle: String
    val deleteAccountWarning: String
    val editProfileTitle: String
    val currentPlanLabel: String
    val saveChanges: String
    val guestNoEmail: String
    val paymentMethodsTitle: String
    val addPaymentMethod: String
    val noPaymentMethods: String
    val methodTypeLabel: String
    val methodLabelInput: String
    val accountNumberInput: String
    val holderNameInput: String
    val setAsDefault: String
    val vodafoneCash: String
    val instaPay: String
    val bankTransfer: String
    val withdrawTitle: String
    val availableToWithdraw: String
    val amountToWithdraw: String
    val selectPayoutMethod: String
    val submitWithdrawRequest: String
    val withdrawHistoryTitle: String
    val noWithdrawalsYet: String
    val minWithdrawHintPrefix: String
    val withdrawalsDisabledMsg: String
    val bugReportTitle: String
    val bugCategoryLabel: String
    val bugTitleLabel: String
    val bugDescLabel: String
    val includeDeviceInfoLabel: String
    val sendBugReport: String
    // Admin Panel (in-app)
    val adminPanelTitle: String
    val adminSubtitle: String
    val adminNavDashboard: String
    val adminNavReview: String
    val adminNavPublished: String
    val adminNavAppControl: String
    val adminNavCards: String
    val adminNavUsers: String
    val adminNavWithdrawals: String
    val adminNavCompetitions: String
    val adminNavReports: String
    val adminSalesToday: String
    val adminCommissionToday: String
    val adminPendingCount: String
    val adminUsersCount: String
    val adminControlBranding: String
    val adminLogoUrlLabel: String
    val adminSplashBannerLabel: String
    val adminPickLogoImage: String
    val adminAppNameArLabel: String
    val adminAppNameEnLabel: String
    val adminTaglineArLabel: String
    val adminTaglineEnLabel: String
    val adminControlPricing: String
    val adminMonthlyPriceLabel: String
    val adminAnnualPriceLabel: String
    val adminCommissionLabel: String
    val adminMinWithdrawLabel: String
    val adminFreeMaxDecksLabel: String
    val adminFreeMaxCardsLabel: String
    val adminWelcomeCoinsLabel: String
    val adminDefaultDailyGoalLabel: String
    val adminControlToggles: String
    val adminSaveConfigButton: String
    val adminAddStarterCard: String
    val adminAddCompetition: String
    val adminUsersSearchHint: String
    val adminMakeAdmin: String
    val adminMakeUser: String
    val adminGrantPremium: String
    val adminRevokePremium: String
    val adminSuspendUser: String
    val adminUnsuspendUser: String
    val adminApprovePayout: String
    val adminRejectPayout: String
    val adminResolveReport: String
    // Repo / VM feedback
    val mustSignInFirst: String
    val insufficientBalanceError: String
    val configSavedMsg: String
    val userUpdatedMsg: String
    val starterCardSavedMsg: String
    val starterCardDeletedMsg: String
    val withdrawalUpdatedMsg: String
    val competitionSavedMsg: String
    val bugReportResolvedMsg: String
    val withdrawRequestSentMsg: String
    val paymentMethodSavedMsg: String
    val paymentMethodDeletedMsg: String
    val purchaseCompletedMsg: String
    val uploadSubmittedMsg: String
}

object StringsAr : RczStrings {
    override val isArabic = true
    override val currencyEgp = "جنيه"
    override val back = "رجوع"
    override val close = "إغلاق"
    override val cancel = "إلغاء"
    override val save = "حفظ"
    override val delete = "حذف"
    override val confirm = "تأكيد"
    override val next = "التالي"
    override val previous = "السابق"
    override val skip = "تخطي"
    override val apply = "تطبيق"
    override val clear = "مسح"
    override val retry = "إعادة المحاولة"
    override val toggleTheme = "تبديل المظهر"
    override val switchLanguageLabel = "English"
    override val loading = "جاري التحميل..."
    override val today = "اليوم"
    override val justNow = "الآن"
    override val freeLabel = "FREE"
    override val premiumLabel = "PREMIUM"
    override val tabHome = "الرئيسية"
    override val tabDecks = "المجموعات"
    override val tabMarketplace = "المتجر"
    override val tabCompete = "المسابقات"
    override val tabProfile = "حسابي"
    override val splashTagline = "ذاكر بذكاء. تفوق بثقة."
    override val onboardingSkip = "تخطي"
    override val onboardingNext = "التالي"
    override val onboardingStart = "ابدأ الآن"
    override val onboardingSlide1Title = "ذاكر بطريقة أذكى"
    override val onboardingSlide1Subtitle = "بطاقات مذاكرة تتكيف مع مستواك بخوارزمية التكرار الذكي"
    override val onboardingSlide2Title = "تنافس وتفوق"
    override val onboardingSlide2Subtitle = "خض مسابقات مع زملائك واربح مكافآت حقيقية"
    override val onboardingSlide3Title = "اشتر وبيع الملخصات"
    override val onboardingSlide3Subtitle = "وصّل لأفضل الملخصات أو حوّل مذاكرتك لمصدر دخل"
    override val loginTab = "تسجيل الدخول"
    override val registerTab = "إنشاء حساب"
    override val fullName = "الاسم الكامل"
    override val email = "البريد الإلكتروني"
    override val password = "كلمة المرور"
    override val confirmPassword = "تأكيد كلمة المرور"
    override val forgotPassword = "نسيت كلمة المرور؟"
    override val loginButton = "تسجيل الدخول"
    override val createAccountButton = "إنشاء حساب"
    override val orDivider = "أو"
    override val continueGoogle = "المتابعة باستخدام Google"
    override val continueApple = "المتابعة باستخدام Apple"
    override val continueGuest = "المتابعة مجاناً بدون تسجيل"
    override val enterValidEmail = "أدخل بريداً إلكترونياً صحيحاً."
    override val enterEmailFirstForReset = "أدخل بريدك الإلكتروني أولاً لاستعادة كلمة المرور."
    override val enterFullName = "أدخل اسمك الكامل."
    override val passwordMinChars = "كلمة المرور يجب أن لا تقل عن 6 أحرف."
    override val passwordsDoNotMatch = "كلمتا المرور غير متطابقتين."
    override val invalidCredentialsError = "البريد الإلكتروني أو كلمة المرور غير صحيحة."
    override val userDisabledError = "تم إيقاف هذا الحساب من قبل الإدارة."
    override val registrationDisabledMessage = "تم إيقاف إنشاء الحسابات الجديدة مؤقتاً من الإدارة."
    override val emailVerificationHint = "استخدم بريدك وكلمة المرور أو سجّل بحساب Google."
    override val resetEmailSent = "تم إرسال رابط إعادة تعيين كلمة المرور إلى بريدك الإلكتروني."
    override val registrationSuccess = "تم إنشاء الحساب بنجاح!"
    override val loginSuccess = "تم تسجيل الدخول بنجاح!"
    override val choosePlanTitle = "اختر خطتك"
    override val choosePlanSubtitle = "ابدأ مجاناً أو افتح كل الإمكانيات"
    override val freePlanBadge = "مجاني"
    override val freePlanCta = "ابدأ مجاناً"
    override val popularBadge = "الأكثر شيوعاً"
    override val startPremiumCta = "ابدأ Premium"
    override val skipNow = "تخطي الآن"
    override val freeFeaturesList = listOf(
        "إنشاء مجموعات بطاقات مجانية",
        "تقييم ومذاكرة ذكية بالتكرار المتباعد",
        "تصفح وشراء ملخصات المتجر",
        "إحصائيات المذاكرة الأساسية",
    )
    override val premiumFeaturesList = listOf(
        "Decks وبطاقات غير محدودة",
        "توليد البطاقات بالذكاء الاصطناعي AI",
        "مسابقات وبطولات ومعارك أصدقاء",
        "وضع الامتحان وتحليلات متقدمة",
    )
    override val welcomeBack = "أهلاً بك،"
    override val guestStudentName = "طالب"
    override val dailyGoalTitle = "هدف اليوم"
    override val cardsCountLabel = "بطاقة"
    override val streakTitle = "السلسلة"
    override val daysUnit = "أيام"
    override val coinsTitle = "العملات"
    override val quickActions = "إجراءات سريعة"
    override val startStudying = "ابدأ المذاكرة"
    override val aiGenerate = "توليد بالذكاء الاصطناعي"
    override val examMode = "وضع الامتحان"
    override val leaderboard = "المتصدرون"
    override val friendActivity = "نشاط الأصدقاء"
    override val upcomingCompetition = "المسابقة القادمة"
    override val noUpcomingCompetition = "لا توجد مسابقات مجدولة حالياً"
    override val joinNow = "انضم الآن"
    override val notificationsTitle = "الإشعارات"
    override val noNotifications = "لا توجد إشعارات حالياً"
    override val clearAll = "مسح الكل"
    override val noFriendsYet = "لا يوجد أصدقاء مضافون بعد"
    override val noLeaderboardYet = "لا توجد نتائج متصدرين بعد — ابدأ المذاكرة الآن"
    override val noDecksYetHome = "لا توجد مجموعات بعد — أنشئ أول مجموعة"
    override val featuredMarketplace = "الأكثر مبيعاً في المتجر"
    override val noMarketplaceYet = "لا توجد ملخصات منشورة بعد"
    override val starterCardsTitle = "بطاقات مقترحة من الإدارة"
    override val maintenanceTitle = "تنبيه صيانة"
    override val myDecksTitle = "مجموعاتي"
    override val searchDecksHint = "ابحث عن مجموعة..."
    override val filterAll = "الكل"
    override val createDeckTitle = "إنشاء مجموعة جديدة"
    override val newDeckManual = "مجموعة جديدة يدوياً"
    override val newDeckAi = "توليد بالذكاء الاصطناعي"
    override val deckTitleLabel = "اسم المجموعة"
    override val subjectLabel = "المادة"
    override val accentColorLabel = "اللون"
    override val cardsSectionTitle = "البطاقات"
    override val addCard = "إضافة بطاقة"
    override val questionLabel = "السؤال"
    override val answerLabel = "الإجابة"
    override val saveDeckButton = "حفظ المجموعة"
    override val dueTodayLabel = "للمراجعة اليوم"
    override val renameDeck = "تغيير الاسم"
    override val deleteDeck = "حذف المجموعة"
    override val noDecksFound = "لا توجد مجموعات حالياً"
    override val freeDeckLimitReached = "وصلت للحد الأقصى في الخطة المجانية — قم بالترقية إلى Premium."
    override val aiGeneratorTitle = "توليد بطاقات بالذكاء الاصطناعي"
    override val aiTopicLabel = "الموضوع أو الفصل الدراسي"
    override val aiNotesLabel = "ملاحظات أو نص إضافي (اختياري)"
    override val aiCardCountLabel = "عدد البطاقات"
    override val aiGenerateButton = "توليد البطاقات الآن"
    override val aiGeneratingButton = "جاري التوليد..."
    override val aiFeatureDisabled = "ميزة التوليد بالذكاء الاصطناعي معطلة مؤقتاً من الإدارة."
    override val studyCardsTitle = "مذاكرة البطاقات"
    override val tapToFlip = "اضغط للقلب"
    override val answerLabelFace = "الإجابة"
    override val rateHard = "صعب"
    override val rateGood = "تمام"
    override val rateEasy = "سهل"
    override val swipeHint = "اسحب لليمين = سهل / لليسار = صعب"
    override val noCardsInDeck = "لا توجد بطاقات متاحة في هذا الـ Deck حالياً."
    override val backToDecks = "ارجع للـ Decks"
    override val deckCompleted = "أتمت الـ Deck!"
    override val cardsMetric = "البطاقات"
    override val accuracyMetric = "الدقة"
    override val timeMetric = "الوقت"
    override val studyAgain = "راجع تاني"
    override val examResultTitle = "نتيجة الامتحان"
    override val excellentPerf = "أداء ممتاز"
    override val goodPerf = "أداء جيد"
    override val needsReviewPerf = "يحتاج مراجعة"
    override val correctAnswers = "إجابات صح"
    override val wrongAnswers = "إجابات غلط"
    override val topicBreakdownTitle = "تفصيل الدرجات حسب الموضوع"
    override val reviewAnswers = "راجع الإجابات"
    override val retakeExam = "اعمل امتحان تاني"
    override val exitExam = "العودة"
    override val finishExam = "إنهاء الامتحان"
    override val explanationPrefix = "التفسير:"
    override val questionCounterPrefix = "السؤال"
    override val timeLeftDesc = "الوقت المتبقي"
    override val noExamQuestions = "لا توجد أسئلة متاحة حالياً لهذا الـ Deck."
    override val marketplaceTitle = "المتجر"
    override val searchNotesHint = "ابحث عن ملخصات أو بطاقات..."
    override val sellYourContent = "بيع محتواك"
    override val bestSelling = "الأكثر مبيعاً"
    override val viewAll = "عرض الكل"
    override val allNotes = "كل الملخصات"
    override val productsCountSuffix = "منتج"
    override val noMatchingNotes = "لا توجد ملخصات مطابقة"
    override val adjustFiltersHint = "جرّب تعديل كلمات البحث أو إعادة ضبط الفلاتر."
    override val resetFilters = "إعادة ضبط الفلاتر"
    override val filterAndSort = "تصفية وترتيب"
    override val priceRange = "نطاق السعر"
    override val subjectsTitle = "المواد الدراسية"
    override val sortByTitle = "ترتيب حسب"
    override val verifiedOnly = "البائعون الموثقون (Verified+) فقط"
    override val purchasedBadge = "مُشترى"
    override val ownedLabel = "مملوك"
    override val openInDecks = "فتح في Decks"
    override val buyNow = "اشتري دلوقتي"
    override val rczGuarantee = "محمي بضمان RCZ — استرداد خلال 48 ساعة"
    override val aboutContent = "عن هذا المحتوى"
    override val previewSection = "معاينة"
    override val buyToSeeFull = "اشتري لترى النسخة الكاملة"
    override val reviewsSection = "التقييمات"
    override val allReviews = "كل التقييمات"
    override val showLess = "عرض أقل"
    override val showMore = "عرض أكثر"
    override val viewProfile = "عرض الملف"
    override val productNotAvailable = "المنتج غير متوفر"
    override val backToMarketplace = "الرجوع للمتجر"
    override val removedFromBookmarks = "تمت الإزالة من المحفوظات"
    override val savedToBookmarks = "تم حفظ الملخص"
    override val marketplaceDisabledMsg = "المتجر مغلق مؤقتاً من الإدارة."
    override val purchaseSuccessTitle = "تم الشراء بنجاح!"
    override val purchaseSuccessSubtitle = "أصبحت النسخة الكاملة من المحتوى جاهزة الآن داخل مجموعات المذاكرة الخاصة بك."
    override val amountPaid = "المبلغ المدفوع"
    override val orderIdLabel = "رقم الطلب"
    override val orderStatusLabel = "حالة الطلب"
    override val orderConfirmed = "مؤكد"
    override val startStudyingInDecks = "ابدأ المذاكرة في Decks"
    override val uploadSellTitle = "ارفع محتواك للبيع"
    override val stepDetails = "التفاصيل"
    override val stepFile = "الملف"
    override val stepReview = "المراجعة"
    override val contentTitleLabel = "عنوان المحتوى"
    override val contentTitlePlaceholder = "مثال: ملخص الكيمياء العضوية"
    override val contentTitleRequired = "عنوان المحتوى مطلوب"
    override val shortDescriptionLabel = "وصف مختصر"
    override val priceEgpLabel = "السعر (جنيه)"
    override val priceRequiredError = "يرجى إدخال سعر صحيح (1 جنيه على الأقل)"
    override val youWillReceivePrefix = "ستستلم:"
    override val rczCommissionLabel = "عمولة RCZ:"
    override val coverImageTitle = "صورة الغلاف"
    override val pickCoverImage = "اضغط لاختيار صورة الغلاف"
    override val coverFormatsHint = "PNG أو JPG عبر معرض الصور"
    override val coverUploaded = "تم رفع الغلاف ✓"
    override val changeCover = "تغيير الغلاف"
    override val contentFileTitle = "ملف المحتوى"
    override val uploadFileHere = "ارفع الملف هنا"
    override val readyToUpload = "جاهز للرفع"
    override val fileLimitHint = "PDF أو أي ملف دراسي • الحد الأقصى 50MB"
    override val fileTooLargeError = "حجم الملف يتجاوز الحد الأقصى 50MB."
    override val contentSummaryTitle = "ملخص المحتوى"
    override val sellerAgreementTitle = "اتفاقية البائعين في منصة RCZ"
    override val agreeToTerms = "أوافق على الشروط والأحكام"
    override val sendForReview = "أرسل للمراجعة"
    override val sentForReviewTitle = "اتبعت للمراجعة بنجاح!"
    override val sentForReviewSubtitle = "الإدارة هتراجع محتواك خلال 24-48 ساعة"
    override val continueLabel = "متابعة"
    override val myListingsTitle = "إدارة منتجاتي"
    override val sellNewContent = "بيع محتوى جديد"
    override val filterApproved = "منشور"
    override val filterPending = "قيد المراجعة"
    override val filterRejected = "مرفوض"
    override val noListingsInFilter = "لا توجد منتجات في هذا التصنيف"
    override val uploadFirstListing = "ارفع أول محتوى للبيع"
    override val deleteListingTitle = "حذف المنتج"
    override val deleteListingConfirm = "هل تريد حذف هذا المنتج من المتجر نهائياً؟"
    override val viewInMarketplace = "عرض في المتجر"
    override val rejectionReasonPrefix = "سبب الرفض:"
    override val salesSuffix = "مبيعة"
    override val competeTitle = "المسابقات"
    override val tabLeaderboard = "المتصدرون"
    override val tabBattles = "تحديات 1v1"
    override val tabTournaments = "البطولات"
    override val activeBattlesTitle = "تحدياتك الحالية"
    override val newChallengeButton = "تحدي جديد"
    override val noBattlesYet = "لا توجد تحديات نشطة حالياً"
    override val playNow = "العب الآن"
    override val joinTournament = "انضم للبطولة"
    override val joinedTournament = "تم الانضمام للبطولة ✓"
    override val noTournamentsYet = "لا توجد بطولات نشطة حالياً"
    override val premiumFeatureTitle = "ميزة Premium"
    override val upgradeToPremium = "ترقية إلى Premium"
    override val competitionsDisabledMsg = "المسابقات متوقفة مؤقتاً من الإدارة."
    override val profileTitle = "الملف الشخصي"
    override val totalCardsStat = "إجمالي البطاقات"
    override val longestStreakStat = "أطول Streak"
    override val accuracyStat = "دقة الإجابة"
    override val winsStat = "انتصارات"
    override val badgesTitle = "الإنجازات"
    override val howToEarnPrefix = "كيف تكسبها:"
    override val sellerDashboardTitle = "لوحة البائع"
    override val totalSalesStat = "إجمالي المبيعات"
    override val totalEarningsStat = "إجمالي الأرباح"
    override val availableBalanceStat = "الرصيد المتاح"
    override val withdrawEarnings = "سحب الأرباح"
    override val manageMyListings = "إدارة منتجاتي"
    override val recentActivityTitle = "آخر الأنشطة"
    override val noActivityYet = "لا توجد أنشطة مسجلة بعد"
    override val adminPanelCta = "لوحة تحكم الإدارة"
    override val settingsButton = "الإعدادات"
    override val signOutButton = "تسجيل الخروج"
    override val signInWithGoogleCta = "تسجيل الدخول بحساب Google"
    override val premiumTitle = "RCZ Premium"
    override val premiumSubtitle = "افتح كامل إمكانياتك"
    override val monthlyLabel = "شهري"
    override val annualSaveLabel = "سنوي (وفر 30%)"
    override val bestValueBadge = "الأوفر"
    override val subscribeNow = "اشترك دلوقتي"
    override val alreadySubscribed = "أنت مشترك بالفعل في Premium ✓"
    override val premiumActivatedMsg = "تم تفعيل اشتراك RCZ Premium بنجاح!"
    override val perMonthSuffix = "جنيه / شهر"
    override val cancelAnytimeHint = "يمكنك الإلغاء في أي وقت • تفعيل فوري عبر Google Play"
    override val settingsTitle = "الإعدادات"
    override val sectionAppearance = "المظهر واللغة"
    override val darkModeTitle = "الوضع الليلي"
    override val languageTitle = "لغة التطبيق"
    override val languageArabic = "العربية"
    override val languageEnglish = "English"
    override val fontSizeTitle = "حجم الخط"
    override val fontSmall = "صغير"
    override val fontMedium = "متوسط"
    override val fontLarge = "كبير"
    override val sectionNotifications = "الإشعارات"
    override val dailyStudyReminder = "تذكير المذاكرة اليومي"
    override val reminderTimePrefix = "الوقت المحدد:"
    override val competitionAlerts = "تنبيهات المسابقات"
    override val marketplaceUpdates = "تحديثات المتجر"
    override val sectionStudyPrefs = "تفضيلات المذاكرة"
    override val cardsPerSession = "بطاقات في الجلسة الواحدة"
    override val soundOnRating = "صوت عند التقييم"
    override val sectionAccount = "الحساب"
    override val editProfile = "تعديل الملف الشخصي"
    override val changePassword = "تغيير كلمة المرور"
    override val linkedPaymentMethods = "طرق الدفع المرتبطة"
    override val withdrawSellerEarnings = "سحب أرباح البائع"
    override val sectionSupport = "الدعم والقانونية"
    override val privacyPolicy = "سياسة الخصوصية"
    override val termsConditions = "الشروط والأحكام"
    override val reportBug = "الإبلاغ عن مشكلة"
    override val adminControlCenter = "لوحة تحكم الإدارة الكاملة"
    override val appVersionLabel = "إصدار التطبيق"
    override val deleteAccountButton = "حذف الحساب"
    override val deleteAccountTitle = "هل أنت متأكد؟"
    override val deleteAccountWarning = "هيتحذف كل بياناتك بشكل نهائي"
    override val editProfileTitle = "تعديل الملف الشخصي"
    override val currentPlanLabel = "الخطة الحالية"
    override val saveChanges = "حفظ التعديلات"
    override val guestNoEmail = "حساب زائر (بدون بريد مرتبط)"
    override val paymentMethodsTitle = "طرق السحب والدفع"
    override val addPaymentMethod = "إضافة وسيلة جديدة"
    override val noPaymentMethods = "لم تتم إضافة وسائل سحب بعد"
    override val methodTypeLabel = "نوع الوسيلة"
    override val methodLabelInput = "اسم تعريفي (مثلاً: محفظتي)"
    override val accountNumberInput = "رقم المحفظة / الحساب / IBAN"
    override val holderNameInput = "اسم صاحب الحساب"
    override val setAsDefault = "تعيين كوسيلة افتراضية"
    override val vodafoneCash = "فودافون كاش"
    override val instaPay = "إنستا باي"
    override val bankTransfer = "تحويل بنكي"
    override val withdrawTitle = "سحب الأرباح"
    override val availableToWithdraw = "الرصيد القابل للسحب"
    override val amountToWithdraw = "المبلغ المطلوب سحبه (جنيه)"
    override val selectPayoutMethod = "وسيلة الاستلام"
    override val submitWithdrawRequest = "إرسال طلب السحب"
    override val withdrawHistoryTitle = "سجل طلبات السحب"
    override val noWithdrawalsYet = "لا توجد طلبات سحب سابقة"
    override val minWithdrawHintPrefix = "الحد الأدنى للسحب:"
    override val withdrawalsDisabledMsg = "طلبات السحب متوقفة مؤقتاً من الإدارة."
    override val bugReportTitle = "الإبلاغ عن مشكلة"
    override val bugCategoryLabel = "نوع المشكلة"
    override val bugTitleLabel = "عنوان المشكلة"
    override val bugDescLabel = "تفاصيل المشكلة وخطوات حدوثها"
    override val includeDeviceInfoLabel = "إرفاق معلومات الجهاز"
    override val sendBugReport = "إرسال البلاغ"
    override val adminPanelTitle = "لوحة تحكم RCZ"
    override val adminSubtitle = "إدارة شاملة للتطبيق والمستخدمين"
    override val adminNavDashboard = "نظرة عامة"
    override val adminNavReview = "طلبات المراجعة"
    override val adminNavPublished = "المتجر المنشور"
    override val adminNavAppControl = "إعدادات التطبيق"
    override val adminNavCards = "الكروت المقترحة"
    override val adminNavUsers = "المستخدمون"
    override val adminNavWithdrawals = "طلبات السحب"
    override val adminNavCompetitions = "المسابقات"
    override val adminNavReports = "البلاغات"
    override val adminSalesToday = "مبيعات اليوم"
    override val adminCommissionToday = "عمولة اليوم"
    override val adminPendingCount = "طلبات معلقة"
    override val adminUsersCount = "إجمالي المستخدمين"
    override val adminControlBranding = "الهوية وصورة التطبيق"
    override val adminLogoUrlLabel = "رابط صورة/شعار التطبيق"
    override val adminSplashBannerLabel = "رابط بانر البداية"
    override val adminPickLogoImage = "رفع صورة جديدة للتطبيق"
    override val adminAppNameArLabel = "اسم التطبيق (عربي)"
    override val adminAppNameEnLabel = "اسم التطبيق (إنجليزي)"
    override val adminTaglineArLabel = "الشعار النصي (عربي)"
    override val adminTaglineEnLabel = "الشعار النصي (إنجليزي)"
    override val adminControlPricing = "الأسعار والعمولات والحدود"
    override val adminMonthlyPriceLabel = "سعر الاشتراك الشهري (جنيه)"
    override val adminAnnualPriceLabel = "سعر الاشتراك السنوي (جنيه)"
    override val adminCommissionLabel = "نسبة عمولة RCZ (%)"
    override val adminMinWithdrawLabel = "الحد الأدنى للسحب (جنيه)"
    override val adminFreeMaxDecksLabel = "حد المجموعات للمجاني"
    override val adminFreeMaxCardsLabel = "حد البطاقات للمجاني"
    override val adminWelcomeCoinsLabel = "عملات الترحيب الافتراضية"
    override val adminDefaultDailyGoalLabel = "الهدف اليومي الافتراضي"
    override val adminControlToggles = "التحكم في خصائص التطبيق"
    override val adminSaveConfigButton = "حفظ إعدادات التطبيق"
    override val adminAddStarterCard = "إضافة كارت جديد للتطبيق"
    override val adminAddCompetition = "إنشاء مسابقة / بطولة"
    override val adminUsersSearchHint = "ابحث بالاسم أو البريد..."
    override val adminMakeAdmin = "ترقية لمدير"
    override val adminMakeUser = "إرجاع لمستخدم"
    override val adminGrantPremium = "تفعيل Premium"
    override val adminRevokePremium = "إلغاء Premium"
    override val adminSuspendUser = "إيقاف الحساب"
    override val adminUnsuspendUser = "إعادة تفعيل"
    override val adminApprovePayout = "اعتماد التحويل"
    override val adminRejectPayout = "رفض وإرجاع الرصيد"
    override val adminResolveReport = "تم الحل"
    override val mustSignInFirst = "يجب تسجيل الدخول أولاً."
    override val insufficientBalanceError = "الرصيد القابل للسحب غير كافٍ."
    override val configSavedMsg = "تم حفظ وتعميم إعدادات التطبيق على جميع المستخدمين."
    override val userUpdatedMsg = "تم تحديث بيانات المستخدم بنجاح."
    override val starterCardSavedMsg = "تم نشر الكارت في التطبيق."
    override val starterCardDeletedMsg = "تم حذف الكارت."
    override val withdrawalUpdatedMsg = "تم تحديث حالة طلب السحب."
    override val competitionSavedMsg = "تم إنشاء المسابقة ونشرها."
    override val bugReportResolvedMsg = "تم تحديث حالة البلاغ."
    override val withdrawRequestSentMsg = "تم إرسال طلب السحب وسيتم مراجعته من الإدارة."
    override val paymentMethodSavedMsg = "تم حفظ وسيلة السحب بنجاح."
    override val paymentMethodDeletedMsg = "تم حذف وسيلة السحب."
    override val purchaseCompletedMsg = "تمت عملية الشراء بنجاح وأضيفت المجموعة لحسابك."
    override val uploadSubmittedMsg = "تم إرسال المحتوى للمراجعة بنجاح!"
}

object StringsEn : RczStrings {
    override val isArabic = false
    override val currencyEgp = "EGP"
    override val back = "Back"
    override val close = "Close"
    override val cancel = "Cancel"
    override val save = "Save"
    override val delete = "Delete"
    override val confirm = "Confirm"
    override val next = "Next"
    override val previous = "Previous"
    override val skip = "Skip"
    override val apply = "Apply"
    override val clear = "Clear"
    override val retry = "Retry"
    override val toggleTheme = "Toggle Theme"
    override val switchLanguageLabel = "العربية"
    override val loading = "Loading..."
    override val today = "Today"
    override val justNow = "Just now"
    override val freeLabel = "FREE"
    override val premiumLabel = "PREMIUM"
    override val tabHome = "Home"
    override val tabDecks = "Decks"
    override val tabMarketplace = "Marketplace"
    override val tabCompete = "Compete"
    override val tabProfile = "Profile"
    override val splashTagline = "Study smart. Excel with confidence."
    override val onboardingSkip = "Skip"
    override val onboardingNext = "Next"
    override val onboardingStart = "Start Now"
    override val onboardingSlide1Title = "Study Smarter"
    override val onboardingSlide1Subtitle = "Smart flashcards that adapt to your pace using spaced repetition"
    override val onboardingSlide2Title = "Compete & Win"
    override val onboardingSlide2Subtitle = "Challenge peers in quiz battles and win real rewards"
    override val onboardingSlide3Title = "Buy & Sell Notes"
    override val onboardingSlide3Subtitle = "Access top study notes or turn your own into real income"
    override val loginTab = "Log In"
    override val registerTab = "Sign Up"
    override val fullName = "Full Name"
    override val email = "Email"
    override val password = "Password"
    override val confirmPassword = "Confirm Password"
    override val forgotPassword = "Forgot Password?"
    override val loginButton = "Log In"
    override val createAccountButton = "Create Account"
    override val orDivider = "OR"
    override val continueGoogle = "Continue with Google"
    override val continueApple = "Continue with Apple"
    override val continueGuest = "Continue Free as Guest"
    override val enterValidEmail = "Please enter a valid email address."
    override val enterEmailFirstForReset = "Enter your email first to reset your password."
    override val enterFullName = "Please enter your full name."
    override val passwordMinChars = "Password must be at least 6 characters."
    override val passwordsDoNotMatch = "Passwords do not match."
    override val invalidCredentialsError = "Incorrect email or password."
    override val userDisabledError = "This account has been suspended by an administrator."
    override val registrationDisabledMessage = "New registrations are temporarily disabled by the administrator."
    override val emailVerificationHint = "Sign in with email and password or continue with Google."
    override val resetEmailSent = "A password reset link has been sent to your email."
    override val registrationSuccess = "Account created successfully!"
    override val loginSuccess = "Signed in successfully!"
    override val choosePlanTitle = "Choose Your Plan"
    override val choosePlanSubtitle = "Start free or unlock every feature"
    override val freePlanBadge = "Free"
    override val freePlanCta = "Start Free"
    override val popularBadge = "Most Popular"
    override val startPremiumCta = "Start Premium"
    override val skipNow = "Skip Now"
    override val freeFeaturesList = listOf(
        "Create free flashcard decks",
        "Smart spaced-repetition study sessions",
        "Browse & purchase marketplace notes",
        "Basic study progress stats",
    )
    override val premiumFeaturesList = listOf(
        "Unlimited Decks & Flashcards",
        "AI Flashcard Generator",
        "Tournaments, Battles & Leaderboards",
        "Exam Mode & Advanced Analytics",
    )
    override val welcomeBack = "Welcome,"
    override val guestStudentName = "Student"
    override val dailyGoalTitle = "Today's Goal"
    override val cardsCountLabel = "cards"
    override val streakTitle = "Streak"
    override val daysUnit = "days"
    override val coinsTitle = "Coins"
    override val quickActions = "Quick Actions"
    override val startStudying = "Start Studying"
    override val aiGenerate = "AI Generate"
    override val examMode = "Exam Mode"
    override val leaderboard = "Leaderboard"
    override val friendActivity = "Friend Activity"
    override val upcomingCompetition = "Upcoming Competition"
    override val noUpcomingCompetition = "No upcoming competitions scheduled"
    override val joinNow = "Join Now"
    override val notificationsTitle = "Notifications"
    override val noNotifications = "No notifications yet"
    override val clearAll = "Clear All"
    override val noFriendsYet = "No friends added yet"
    override val noLeaderboardYet = "No leaderboard entries yet — start studying now"
    override val noDecksYetHome = "No decks yet — create your first deck"
    override val featuredMarketplace = "Top Selling in Marketplace"
    override val noMarketplaceYet = "No published notes yet"
    override val starterCardsTitle = "Featured Admin Cards"
    override val maintenanceTitle = "Maintenance Notice"
    override val myDecksTitle = "My Decks"
    override val searchDecksHint = "Search decks..."
    override val filterAll = "All"
    override val createDeckTitle = "Create New Deck"
    override val newDeckManual = "Manual New Deck"
    override val newDeckAi = "Generate with AI"
    override val deckTitleLabel = "Deck Title"
    override val subjectLabel = "Subject"
    override val accentColorLabel = "Color"
    override val cardsSectionTitle = "Cards"
    override val addCard = "Add Card"
    override val questionLabel = "Question"
    override val answerLabel = "Answer"
    override val saveDeckButton = "Save Deck"
    override val dueTodayLabel = "due today"
    override val renameDeck = "Rename"
    override val deleteDeck = "Delete Deck"
    override val noDecksFound = "No decks found"
    override val freeDeckLimitReached = "Free plan deck limit reached — upgrade to Premium."
    override val aiGeneratorTitle = "AI Card Generator"
    override val aiTopicLabel = "Topic or Chapter"
    override val aiNotesLabel = "Extra notes or source text (optional)"
    override val aiCardCountLabel = "Number of cards"
    override val aiGenerateButton = "Generate Cards Now"
    override val aiGeneratingButton = "Generating..."
    override val aiFeatureDisabled = "AI Generator is temporarily disabled by Admin."
    override val studyCardsTitle = "Flashcard Study"
    override val tapToFlip = "Tap to flip"
    override val answerLabelFace = "Answer"
    override val rateHard = "Hard"
    override val rateGood = "Good"
    override val rateEasy = "Easy"
    override val swipeHint = "Swipe right = Easy / left = Hard"
    override val noCardsInDeck = "No cards available in this deck yet."
    override val backToDecks = "Back to Decks"
    override val deckCompleted = "Deck Completed!"
    override val cardsMetric = "Cards"
    override val accuracyMetric = "Accuracy"
    override val timeMetric = "Time"
    override val studyAgain = "Study Again"
    override val examResultTitle = "Exam Result"
    override val excellentPerf = "Excellent"
    override val goodPerf = "Good"
    override val needsReviewPerf = "Needs Review"
    override val correctAnswers = "Correct"
    override val wrongAnswers = "Wrong"
    override val topicBreakdownTitle = "Score by Topic"
    override val reviewAnswers = "Review Answers"
    override val retakeExam = "Retake Exam"
    override val exitExam = "Back"
    override val finishExam = "Finish Exam"
    override val explanationPrefix = "Explanation:"
    override val questionCounterPrefix = "Question"
    override val timeLeftDesc = "Time Remaining"
    override val noExamQuestions = "No questions available for this deck yet."
    override val marketplaceTitle = "Marketplace"
    override val searchNotesHint = "Search notes or decks..."
    override val sellYourContent = "Sell Content"
    override val bestSelling = "Best Selling"
    override val viewAll = "View All"
    override val allNotes = "All Notes"
    override val productsCountSuffix = "items"
    override val noMatchingNotes = "No matching notes"
    override val adjustFiltersHint = "Try adjusting your search query or resetting filters."
    override val resetFilters = "Reset Filters"
    override val filterAndSort = "Filter & Sort"
    override val priceRange = "Price Range"
    override val subjectsTitle = "Subjects"
    override val sortByTitle = "Sort By"
    override val verifiedOnly = "Verified+ Sellers Only"
    override val purchasedBadge = "Purchased"
    override val ownedLabel = "Owned"
    override val openInDecks = "Open in Decks"
    override val buyNow = "Buy Now"
    override val rczGuarantee = "Protected by RCZ — 48h refund guarantee"
    override val aboutContent = "About this content"
    override val previewSection = "Preview"
    override val buyToSeeFull = "Purchase to unlock full version"
    override val reviewsSection = "Reviews"
    override val allReviews = "All Reviews"
    override val showLess = "Show less"
    override val showMore = "Show more"
    override val viewProfile = "View Profile"
    override val productNotAvailable = "Product unavailable"
    override val backToMarketplace = "Back to Marketplace"
    override val removedFromBookmarks = "Removed from bookmarks"
    override val savedToBookmarks = "Saved to bookmarks"
    override val marketplaceDisabledMsg = "Marketplace is temporarily closed by Admin."
    override val purchaseSuccessTitle = "Purchase Successful!"
    override val purchaseSuccessSubtitle = "The full content is now unlocked inside your study decks."
    override val amountPaid = "Amount Paid"
    override val orderIdLabel = "Order ID"
    override val orderStatusLabel = "Order Status"
    override val orderConfirmed = "Confirmed"
    override val startStudyingInDecks = "Start Studying in Decks"
    override val uploadSellTitle = "Upload & Sell Content"
    override val stepDetails = "Details"
    override val stepFile = "Files"
    override val stepReview = "Review"
    override val contentTitleLabel = "Content Title"
    override val contentTitlePlaceholder = "e.g. Organic Chemistry Summary"
    override val contentTitleRequired = "Content title is required"
    override val shortDescriptionLabel = "Short Description"
    override val priceEgpLabel = "Price (EGP)"
    override val priceRequiredError = "Please enter a valid price (min 1 EGP)"
    override val youWillReceivePrefix = "You receive:"
    override val rczCommissionLabel = "RCZ fee:"
    override val coverImageTitle = "Cover Image"
    override val pickCoverImage = "Tap to select cover image"
    override val coverFormatsHint = "PNG or JPG from gallery"
    override val coverUploaded = "Cover uploaded ✓"
    override val changeCover = "Change Cover"
    override val contentFileTitle = "Content File"
    override val uploadFileHere = "Upload file here"
    override val readyToUpload = "Ready to upload"
    override val fileLimitHint = "PDF or study file • Max 50MB"
    override val fileTooLargeError = "File size exceeds 50MB limit."
    override val contentSummaryTitle = "Content Summary"
    override val sellerAgreementTitle = "RCZ Seller Agreement"
    override val agreeToTerms = "I agree to the Terms & Conditions"
    override val sendForReview = "Submit for Review"
    override val sentForReviewTitle = "Submitted for Review!"
    override val sentForReviewSubtitle = "Admins will review your content within 24–48 hours"
    override val continueLabel = "Continue"
    override val myListingsTitle = "My Listings"
    override val sellNewContent = "Sell New Content"
    override val filterApproved = "Published"
    override val filterPending = "Pending"
    override val filterRejected = "Rejected"
    override val noListingsInFilter = "No listings in this category"
    override val uploadFirstListing = "Upload your first listing"
    override val deleteListingTitle = "Delete Listing"
    override val deleteListingConfirm = "Remove this listing permanently from the Marketplace?"
    override val viewInMarketplace = "View in Marketplace"
    override val rejectionReasonPrefix = "Rejection reason:"
    override val salesSuffix = "sales"
    override val competeTitle = "Compete"
    override val tabLeaderboard = "Leaderboard"
    override val tabBattles = "1v1 Battles"
    override val tabTournaments = "Tournaments"
    override val activeBattlesTitle = "Active Battles"
    override val newChallengeButton = "New Challenge"
    override val noBattlesYet = "No active battles yet"
    override val playNow = "Play Now"
    override val joinTournament = "Join Tournament"
    override val joinedTournament = "Joined ✓"
    override val noTournamentsYet = "No active tournaments right now"
    override val premiumFeatureTitle = "Premium Feature"
    override val upgradeToPremium = "Upgrade to Premium"
    override val competitionsDisabledMsg = "Competitions are temporarily paused by Admin."
    override val profileTitle = "Profile"
    override val totalCardsStat = "Total Cards"
    override val longestStreakStat = "Longest Streak"
    override val accuracyStat = "Accuracy"
    override val winsStat = "Wins"
    override val badgesTitle = "Achievements"
    override val howToEarnPrefix = "How to unlock:"
    override val sellerDashboardTitle = "Seller Dashboard"
    override val totalSalesStat = "Total Sales"
    override val totalEarningsStat = "Total Earnings"
    override val availableBalanceStat = "Available Balance"
    override val withdrawEarnings = "Withdraw"
    override val manageMyListings = "Manage Listings"
    override val recentActivityTitle = "Recent Activity"
    override val noActivityYet = "No activity recorded yet"
    override val adminPanelCta = "Admin Control Panel"
    override val settingsButton = "Settings"
    override val signOutButton = "Sign Out"
    override val signInWithGoogleCta = "Sign In with Google"
    override val premiumTitle = "RCZ Premium"
    override val premiumSubtitle = "Unlock your full potential"
    override val monthlyLabel = "Monthly"
    override val annualSaveLabel = "Annual (Save 30%)"
    override val bestValueBadge = "Best Value"
    override val subscribeNow = "Subscribe Now"
    override val alreadySubscribed = "You are already on Premium ✓"
    override val premiumActivatedMsg = "RCZ Premium activated successfully!"
    override val perMonthSuffix = "EGP / month"
    override val cancelAnytimeHint = "Cancel anytime • Instant activation via Google Play"
    override val settingsTitle = "Settings"
    override val sectionAppearance = "Appearance & Language"
    override val darkModeTitle = "Dark Mode"
    override val languageTitle = "App Language"
    override val languageArabic = "العربية"
    override val languageEnglish = "English"
    override val fontSizeTitle = "Font Size"
    override val fontSmall = "Small"
    override val fontMedium = "Medium"
    override val fontLarge = "Large"
    override val sectionNotifications = "Notifications"
    override val dailyStudyReminder = "Daily Study Reminder"
    override val reminderTimePrefix = "Scheduled at:"
    override val competitionAlerts = "Competition Alerts"
    override val marketplaceUpdates = "Marketplace Updates"
    override val sectionStudyPrefs = "Study Preferences"
    override val cardsPerSession = "Cards per session"
    override val soundOnRating = "Sound on card rating"
    override val sectionAccount = "Account"
    override val editProfile = "Edit Profile"
    override val changePassword = "Reset Password"
    override val linkedPaymentMethods = "Linked Payout Methods"
    override val withdrawSellerEarnings = "Withdraw Seller Earnings"
    override val sectionSupport = "Support & Legal"
    override val privacyPolicy = "Privacy Policy"
    override val termsConditions = "Terms & Conditions"
    override val reportBug = "Report a Problem"
    override val adminControlCenter = "Full Admin Control Panel"
    override val appVersionLabel = "App Version"
    override val deleteAccountButton = "Delete Account"
    override val deleteAccountTitle = "Are you sure?"
    override val deleteAccountWarning = "All your account data will be permanently deleted."
    override val editProfileTitle = "Edit Profile"
    override val currentPlanLabel = "Current Plan"
    override val saveChanges = "Save Changes"
    override val guestNoEmail = "Guest account (no email linked)"
    override val paymentMethodsTitle = "Payout Methods"
    override val addPaymentMethod = "Add New Method"
    override val noPaymentMethods = "No payout methods added yet"
    override val methodTypeLabel = "Method Type"
    override val methodLabelInput = "Nickname (e.g. My Wallet)"
    override val accountNumberInput = "Wallet Number / Account / IBAN"
    override val holderNameInput = "Account Holder Name"
    override val setAsDefault = "Set as default method"
    override val vodafoneCash = "Vodafone Cash"
    override val instaPay = "InstaPay"
    override val bankTransfer = "Bank Transfer"
    override val withdrawTitle = "Withdraw Earnings"
    override val availableToWithdraw = "Available Balance"
    override val amountToWithdraw = "Amount to Withdraw (EGP)"
    override val selectPayoutMethod = "Payout Method"
    override val submitWithdrawRequest = "Submit Withdrawal Request"
    override val withdrawHistoryTitle = "Withdrawal History"
    override val noWithdrawalsYet = "No previous withdrawal requests"
    override val minWithdrawHintPrefix = "Minimum withdrawal:"
    override val withdrawalsDisabledMsg = "Withdrawals are temporarily paused by Admin."
    override val bugReportTitle = "Report a Problem"
    override val bugCategoryLabel = "Category"
    override val bugTitleLabel = "Issue Title"
    override val bugDescLabel = "Details and steps to reproduce"
    override val includeDeviceInfoLabel = "Attach device information"
    override val sendBugReport = "Submit Report"
    override val adminPanelTitle = "RCZ Admin Panel"
    override val adminSubtitle = "Full control over app, users & content"
    override val adminNavDashboard = "Overview"
    override val adminNavReview = "Review Queue"
    override val adminNavPublished = "Published"
    override val adminNavAppControl = "App Control"
    override val adminNavCards = "App Cards"
    override val adminNavUsers = "Users"
    override val adminNavWithdrawals = "Withdrawals"
    override val adminNavCompetitions = "Competitions"
    override val adminNavReports = "Reports"
    override val adminSalesToday = "Sales Today"
    override val adminCommissionToday = "RCZ Fee Today"
    override val adminPendingCount = "Pending Queue"
    override val adminUsersCount = "Total Users"
    override val adminControlBranding = "App Identity & Logo Image"
    override val adminLogoUrlLabel = "App Logo Image URL"
    override val adminSplashBannerLabel = "Splash Banner Image URL"
    override val adminPickLogoImage = "Upload New App Image"
    override val adminAppNameArLabel = "App Name (Arabic)"
    override val adminAppNameEnLabel = "App Name (English)"
    override val adminTaglineArLabel = "Tagline (Arabic)"
    override val adminTaglineEnLabel = "Tagline (English)"
    override val adminControlPricing = "Pricing, Commission & Limits"
    override val adminMonthlyPriceLabel = "Monthly Price (EGP)"
    override val adminAnnualPriceLabel = "Annual Price (EGP)"
    override val adminCommissionLabel = "RCZ Commission (%)"
    override val adminMinWithdrawLabel = "Min Withdrawal (EGP)"
    override val adminFreeMaxDecksLabel = "Free Plan Max Decks"
    override val adminFreeMaxCardsLabel = "Free Plan Max Cards"
    override val adminWelcomeCoinsLabel = "Default Welcome Coins"
    override val adminDefaultDailyGoalLabel = "Default Daily Goal"
    override val adminControlToggles = "Feature Toggles"
    override val adminSaveConfigButton = "Save & Publish App Config"
    override val adminAddStarterCard = "Add New App Card"
    override val adminAddCompetition = "Create Competition"
    override val adminUsersSearchHint = "Search by name or email..."
    override val adminMakeAdmin = "Make Admin"
    override val adminMakeUser = "Set User"
    override val adminGrantPremium = "Grant Premium"
    override val adminRevokePremium = "Set Free"
    override val adminSuspendUser = "Suspend"
    override val adminUnsuspendUser = "Activate"
    override val adminApprovePayout = "Mark Paid"
    override val adminRejectPayout = "Reject & Refund"
    override val adminResolveReport = "Resolve"
    override val mustSignInFirst = "Please sign in first."
    override val insufficientBalanceError = "Insufficient withdrawable balance."
    override val configSavedMsg = "App configuration saved and synced live."
    override val userUpdatedMsg = "User record updated."
    override val starterCardSavedMsg = "Card saved and published to the app."
    override val starterCardDeletedMsg = "Card deleted."
    override val withdrawalUpdatedMsg = "Withdrawal status updated."
    override val competitionSavedMsg = "Competition created and published."
    override val bugReportResolvedMsg = "Report status updated."
    override val withdrawRequestSentMsg = "Withdrawal request submitted for admin approval."
    override val paymentMethodSavedMsg = "Payout method saved."
    override val paymentMethodDeletedMsg = "Payout method removed."
    override val purchaseCompletedMsg = "Purchase completed and deck added to your library."
    override val uploadSubmittedMsg = "Content submitted for admin review!"
}

val LocalAppStrings = staticCompositionLocalOf<RczStrings> { StringsAr }

fun stringsForLanguage(code: String): RczStrings =
    if (code == "en") StringsEn else StringsAr

fun localizeSubject(subject: String, isArabic: Boolean): String {
    if (isArabic) return subject
    return when (subject.trim()) {
        "الكل", "كل المواد" -> "All"
        "رياضيات", "الرياضيات" -> "Mathematics"
        "علوم", "العلوم" -> "Science"
        "أحياء", "الأحياء" -> "Biology"
        "فيزياء", "الفيزياء" -> "Physics"
        "كيمياء", "الكيمياء" -> "Chemistry"
        "تاريخ", "التاريخ" -> "History"
        "لغة عربية" -> "Arabic"
        "لغة إنجليزية" -> "English"
        "تشريح", "الطب البشري" -> "Medicine & Anatomy"
        else -> subject
    }
}
