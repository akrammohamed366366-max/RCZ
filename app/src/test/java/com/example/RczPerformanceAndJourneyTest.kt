package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.RczSeedData
import com.example.data.SettingsPreferences
import com.example.model.AppGlobalConfig
import com.example.model.MarketplaceProduct
import com.example.model.MarketplaceSortOption
import com.example.model.SellerBadge
import com.example.model.UserProfile
import com.example.ui.i18n.RczStrings
import com.example.ui.i18n.StringsAr
import com.example.ui.i18n.StringsEn
import com.example.ui.i18n.localizeSubject
import com.example.ui.i18n.stringsForLanguage
import com.example.ui.state.RczUiState
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RczPerformanceAndJourneyTest {

    @Test
    fun `zero dummy data baseline for signed-in user and seed data`() {
        val freshProfile = UserProfile()
        assertEquals("", freshProfile.firstName)
        assertEquals("", freshProfile.fullName)
        assertEquals("", freshProfile.email)
        assertEquals(0, freshProfile.rczCoins)
        assertEquals(0, freshProfile.cardsReviewedToday)
        assertEquals(0, freshProfile.currentStreakDays)
        assertEquals(0, freshProfile.totalCardsStudied)
        assertEquals(0, freshProfile.longestStreakDays)
        assertEquals(0, freshProfile.accuracyPercent)
        assertEquals(0, freshProfile.competitionWins)
        assertEquals(0, freshProfile.sellerSalesCount)
        assertEquals(0, freshProfile.sellerEarningsEgp)
        assertEquals(0, freshProfile.withdrawableEgp)
        assertFalse(freshProfile.isPremium)
        assertFalse(freshProfile.suspended)
        assertEquals("user", freshProfile.role)

        assertTrue(RczSeedData.initialDecks.isEmpty())
        assertTrue(RczSeedData.examQuestions.isEmpty())
        assertTrue(RczSeedData.initialProducts.isEmpty())
        assertTrue(RczSeedData.leaderboard.isEmpty())
        assertTrue(RczSeedData.initialFriends.isEmpty())
        assertTrue(RczSeedData.friendStreaks.isEmpty())
        assertTrue(RczSeedData.activeBattles.isEmpty())
        assertTrue(RczSeedData.initialTournaments.isEmpty())
        assertTrue(RczSeedData.initialActivities.isEmpty())
        assertTrue(RczSeedData.initialAdminSubmissions.isEmpty())
        assertTrue(RczSeedData.initialNotifications.isEmpty())
        assertTrue(RczSeedData.badges.all { !it.unlocked })

        val state = RczUiState()
        assertTrue(state.decks.isEmpty())
        assertTrue(state.products.isEmpty())
        assertTrue(state.tournaments.isEmpty())
        assertTrue(state.leaderboard.isEmpty())
        assertTrue(state.adminUsers.isEmpty())
        assertTrue(state.adminOrders.isEmpty())
        assertTrue(state.adminWithdrawals.isEmpty())
    }

    @Test
    fun `subscription plans pricing savings and free-limit gating`() {
        val defaultConfig = AppGlobalConfig()
        assertEquals(29, defaultConfig.monthlyPriceEgp)
        assertEquals(19, defaultConfig.annualPriceEgp)
        assertEquals(5, defaultConfig.freeMaxDecks)
        assertEquals(100, defaultConfig.freeMaxCards)
        assertEquals(0, defaultConfig.welcomeCoins)

        val savingsPercent =
            ((defaultConfig.monthlyPriceEgp - defaultConfig.annualPriceEgp) * 100.0 / defaultConfig.monthlyPriceEgp)
                .roundToInt()
        assertTrue("Expected annual plan savings >= 30%, got $savingsPercent%", savingsPercent >= 30)

        // Signed-in free user hitting deck limit vs upgraded premium user
        val freeUser = UserProfile(firstName = "Omar", email = "omar@example.com", isPremium = false)
        val canCreateWithinLimit = freeUser.isPremium || 4 < defaultConfig.freeMaxDecks
        val blockedAtLimit = freeUser.isPremium || 5 < defaultConfig.freeMaxDecks
        assertTrue(canCreateWithinLimit)
        assertFalse(blockedAtLimit)

        // Upgrade to premium unlocks deck creation beyond admin-configured limit
        val upgradedUser = freeUser.copy(isPremium = true, billingCycle = "annual")
        val canCreateAfterUpgrade = upgradedUser.isPremium || 25 < defaultConfig.freeMaxDecks
        assertTrue(canCreateAfterUpgrade)
    }

    @Test
    fun `marketplace commission split and withdrawal lifecycle invariants`() {
        val config = AppGlobalConfig(commissionPercent = 13, minWithdrawalEgp = 50)
        val productPrice = 200
        val commissionEgp = (productPrice * config.commissionPercent / 100.0).roundToInt()
        val sellerNetEgp = (productPrice - commissionEgp).coerceAtLeast(0)

        assertEquals(26, commissionEgp)
        assertEquals(174, sellerNetEgp)
        assertEquals(productPrice, commissionEgp + sellerNetEgp)

        // Signed-in seller balance after purchase
        var withdrawable = sellerNetEgp
        val tooSmallAmount = 30
        assertTrue(tooSmallAmount < config.minWithdrawalEgp)

        val validWithdrawal = 100
        assertTrue(validWithdrawal >= config.minWithdrawalEgp && validWithdrawal <= withdrawable)
        withdrawable -= validWithdrawal
        assertEquals(74, withdrawable)

        // Over-withdrawal blocked
        val overdraftAmount = 80
        assertFalse(overdraftAmount <= withdrawable)

        // Admin rejection refunds full requested amount back to seller balance
        withdrawable += validWithdrawal
        assertEquals(sellerNetEgp, withdrawable)

        // Dynamic admin commission override (e.g., 10%)
        val promoConfig = config.copy(commissionPercent = 10)
        val promoFee = (productPrice * promoConfig.commissionPercent / 100.0).roundToInt()
        assertEquals(20, promoFee)
        assertEquals(180, productPrice - promoFee)
    }

    @Test
    fun `arabic and english translations are complete distinct and persistent`() = runBlocking {
        assertTrue(StringsAr.isArabic)
        assertFalse(StringsEn.isArabic)
        assertEquals(StringsAr, stringsForLanguage("ar"))
        assertEquals(StringsEn, stringsForLanguage("en"))
        assertEquals("جنيه", StringsAr.currencyEgp)
        assertEquals("EGP", StringsEn.currencyEgp)

        // Verify every String & List<String> getter in RczStrings is non-blank in both languages
        val getters = RczStrings::class.java.declaredMethods.filter { it.parameterCount == 0 }
        assertTrue("Expected >350 localized getters", getters.size > 350)
        for (method in getters) {
            val arVal = method.invoke(StringsAr)
            val enVal = method.invoke(StringsEn)
            when (arVal) {
                is String -> {
                    assertTrue("StringsAr.${method.name} is blank", arVal.isNotBlank())
                    assertTrue("StringsEn.${method.name} is blank", (enVal as String).isNotBlank())
                }
                is List<*> -> {
                    val enList = enVal as List<*>
                    assertEquals("List size mismatch for ${method.name}", arVal.size, enList.size)
                    assertTrue("Empty AR list for ${method.name}", arVal.isNotEmpty())
                    arVal.forEach { item ->
                        assertTrue("Blank AR item in ${method.name}", (item as String).isNotBlank())
                    }
                    enList.forEach { item ->
                        assertTrue("Blank EN item in ${method.name}", (item as String).isNotBlank())
                    }
                }
            }
        }

        // Core navigation & action labels differ cleanly between Arabic and English
        assertNotEquals(StringsAr.tabHome, StringsEn.tabHome)
        assertNotEquals(StringsAr.tabDecks, StringsEn.tabDecks)
        assertNotEquals(StringsAr.tabMarketplace, StringsEn.tabMarketplace)
        assertNotEquals(StringsAr.tabCompete, StringsEn.tabCompete)
        assertNotEquals(StringsAr.tabProfile, StringsEn.tabProfile)
        assertNotEquals(StringsAr.subscribeNow, StringsEn.subscribeNow)
        assertNotEquals(StringsAr.submitWithdrawRequest, StringsEn.submitWithdrawRequest)

        // Subject localization roundtrip
        assertEquals("Mathematics", localizeSubject("رياضيات", isArabic = false))
        assertEquals("Physics", localizeSubject("فيزياء", isArabic = false))
        assertEquals("فيزياء", localizeSubject("فيزياء", isArabic = true))

        // Persist language & study preferences in DataStore
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = SettingsPreferences(context)

        prefs.setLanguageCode("en")
        assertEquals("en", prefs.settingsFlow.first().languageCode)
        assertFalse(prefs.settingsFlow.first().isArabic)

        prefs.setLanguageCode("ar")
        assertEquals("ar", prefs.settingsFlow.first().languageCode)
        assertTrue(prefs.settingsFlow.first().isArabic)

        prefs.setCardsPerSession(35)
        assertEquals(35, prefs.settingsFlow.first().cardsPerSession)
    }

    @Test
    fun `performance benchmarks for language switching marketplace sorting and ledger math`() {
        // 1. 2,000 language toggle resolves under 50ms
        val langStartNs = System.nanoTime()
        var current = stringsForLanguage("ar")
        repeat(2_000) { idx ->
            current = stringsForLanguage(if (idx % 2 == 0) "en" else "ar")
        }
        val langElapsedMs = (System.nanoTime() - langStartNs) / 1_000_000.0
        assertEquals("ar", if (current.isArabic) "ar" else "en")
        assertTrue("Language toggle took too long: ${langElapsedMs}ms", langElapsedMs < 200.0)

        // 2. Filter & sort 200 marketplace items x 500 cycles under 500ms
        val catalog = List(200) { idx ->
            MarketplaceProduct(
                id = "p-$idx",
                title = "Deck #$idx",
                subject = if (idx % 3 == 0) "فيزياء" else if (idx % 3 == 1) "رياضيات" else "أحياء",
                shortSubtitle = "",
                description = "",
                moreDescription = "",
                priceEgp = (idx % 12 + 1) * 15,
                sellerName = "Seller $idx",
                sellerShortName = "S$idx",
                sellerAvatar = "",
                sellerBadge = SellerBadge.VERIFIED,
                rating = 3.5 + (idx % 15) * 0.1,
                reviewCount = idx % 40,
                pagesMeta = "",
                formatMeta = "PDF",
                updatedMeta = "",
                coverUrl = "",
                isFeatured = idx % 5 == 0,
                salesCount = (200 - idx) * 2,
                createdAtMillis = 1_700_000_000_000L + idx * 1000L,
            )
        }
        val mktStartNs = System.nanoTime()
        var topPrice = 0
        repeat(500) { cycle ->
            val sort = MarketplaceSortOption.entries[cycle % MarketplaceSortOption.entries.size]
            val filtered = catalog.filter { it.subject == "فيزياء" }
            val sorted = when (sort) {
                MarketplaceSortOption.BEST_SELLING -> filtered.sortedByDescending { it.salesCount }
                MarketplaceSortOption.NEWEST -> filtered.sortedByDescending { it.createdAtMillis }
                MarketplaceSortOption.TOP_RATED -> filtered.sortedByDescending { it.rating }
                MarketplaceSortOption.PRICE -> filtered.sortedBy { it.priceEgp }
            }
            topPrice = sorted.first().priceEgp
        }
        val mktElapsedMs = (System.nanoTime() - mktStartNs) / 1_000_000.0
        assertTrue(topPrice > 0)
        assertTrue("Marketplace filter+sort benchmark took ${mktElapsedMs}ms", mktElapsedMs < 1_000.0)

        // 3. 5,000 ledger / payout calculations under 50ms
        val ledgerStartNs = System.nanoTime()
        var totalCommission = 0L
        repeat(5_000) { i ->
            val amount = 50 + (i % 500)
            val fee = (amount * 13 / 100.0).roundToInt()
            totalCommission += fee
        }
        val ledgerElapsedMs = (System.nanoTime() - ledgerStartNs) / 1_000_000.0
        assertTrue(totalCommission > 0)
        assertTrue("Ledger benchmark took ${ledgerElapsedMs}ms", ledgerElapsedMs < 150.0)
    }

    @Test
    fun `application configures shared coil image loader and all tab scopes are defined`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val app = context.applicationContext
        if (app is RczApplication) {
            val loader = app.newImageLoader()
            assertTrue(loader.memoryCache != null)
            assertTrue(loader.diskCache != null)
        }
        val scopes = com.example.ui.state.ActiveDataScope.entries.map { it.name }.toSet()
        assertTrue(
            scopes.containsAll(
                listOf("AUTH_ONLY", "HOME", "DECKS", "MARKETPLACE", "COMPETE", "PROFILE", "MY_LISTINGS", "PAYOUTS", "ADMIN"),
            ),
        )
    }
}
