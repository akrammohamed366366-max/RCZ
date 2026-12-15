const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";
const ADMIN_UID = "admin_001";
const ADMIN_EMAIL = "akrammohamed366366@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserDoc(plan = "free", role = "user") {
  const now = new Date(Date.now() - 5000);
  return {
    name: "Youssef Mahmoud",
    email: "youssef@rcz.edu",
    plan,
    coins: 1250,
    role,
    premiumSince: plan === "premium" ? now : null,
    stats: {
      totalCardsStudied: 1480,
      longestStreak: 21,
      currentStreak: 7,
      lastStudiedDate: now,
      accuracy: 89,
      battlesWon: 14,
      todayCards: 42,
    },
    createdAt: now,
    updatedAt: now,
  };
}

function validDeckDoc(ownerId, aiGenerated = false) {
  const now = new Date(Date.now() - 5000);
  return {
    name: "Neuro Anatomy",
    subject: "Medicine",
    color: aiGenerated ? "#8B5CF6" : "#4E8EF7",
    ownerId,
    cardCount: 10,
    masteredCount: 4,
    dueToday: 6,
    aiGenerated,
    createdAt: now,
    lastStudied: now,
    updatedAt: now,
  };
}

function validCardDoc(deckId, ownerId = null) {
  const now = new Date(Date.now() - 5000);
  const futureDue = new Date(Date.now() + 86400000);
  const base = {
    deckId,
    question: "What controls voluntary motor movement?",
    answer: "Primary motor cortex (precentral gyrus).",
    imageUrl: null,
    interval: 1,
    easeFactor: 2.5,
    dueDate: futureDue,
    createdAt: now,
  };
  if (ownerId) {
    base.ownerId = ownerId;
  }
  return base;
}

function validMarketplacePending(sellerId) {
  const now = new Date(Date.now() - 5000);
  return {
    title: "Neuro Summary PDF",
    subject: "Medicine",
    description: "Comprehensive exam revision notes.",
    price: 100,
    sellerId,
    coverUrl: "https://example.com/cover.png",
    fileUrl: "https://example.com/notes.pdf",
    status: "pending",
    rejectionReason: null,
    salesCount: 0,
    rating: 5.0,
    reviewCount: 0,
    submittedAt: now,
    publishedAt: null,
  };
}

function validOrderDoc(buyerId, sellerId, productId, amount = 100) {
  const now = new Date(Date.now() - 5000);
  return {
    buyerId,
    sellerId,
    productId,
    amount,
    sellerEarnings: Math.round(amount * 0.87 * 100) / 100,
    rczCommission: Math.round(amount * 0.13 * 100) / 100,
    status: "completed",
    createdAt: now,
    completedAt: now,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("users: read own only, write own only except role field (privilege escalation blocked)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Cannot create with role == 'admin'
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "admin")));

  // Valid create with role == 'user'
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user")));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Owner can update plan, coins, stats
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "premium",
      premiumSince: new Date(Date.now() - 1000),
      coins: 1500,
      "stats.todayCards": 50,
    })
  );

  // Owner CANNOT escalate own role field
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ role: "admin" }));

  // Ghost keys rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserDoc("free", "user"),
      extraField: true,
    })
  );

  // Cross-user and unauth read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 0 }));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("decks & cards: owner isolation, SM-2 card ownership via parent deck, and AI premium gate", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user")));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validUserDoc("free", "user")));

  // Free user: manual deck succeeds, AI deck fails
  await assertSucceeds(aliceDb.collection("decks").doc("deck_1").set(validDeckDoc(ALICE_UID, false)));
  await assertFails(aliceDb.collection("decks").doc("deck_ai").set(validDeckDoc(ALICE_UID, true)));

  // Upgrade Alice to premium -> AI deck succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "premium",
      premiumSince: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("decks").doc("deck_ai").set(validDeckDoc(ALICE_UID, true)));

  // Owner can list & read own decks; non-owner denied
  await assertSucceeds(aliceDb.collection("decks").where("ownerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("decks").doc("deck_1").get());
  await assertFails(bobDb.collection("decks").where("ownerId", "==", ALICE_UID).get());

  // Cards: owner can create with exact 8 prompt fields (without ownerId) and with ownerId
  await assertSucceeds(aliceDb.collection("cards").doc("card_1").set(validCardDoc("deck_1", ALICE_UID)));
  await assertSucceeds(aliceDb.collection("cards").doc("card_no_owner").set(validCardDoc("deck_1")));
  await assertSucceeds(aliceDb.collection("cards").doc("card_no_owner").get());
  await assertSucceeds(aliceDb.collection("cards").where("ownerId", "==", ALICE_UID).get());

  // SM-2 interval / easeFactor / future dueDate update succeeds for deck owner
  await assertSucceeds(
    aliceDb.collection("cards").doc("card_1").update({
      interval: 6,
      easeFactor: 2.6,
      dueDate: new Date(Date.now() + 6 * 86400000),
    })
  );

  // Bob cannot create, read, update, or delete cards inside Alice's deck
  await assertFails(bobDb.collection("cards").doc("card_bob").set(validCardDoc("deck_1", BOB_UID)));
  await assertFails(bobDb.collection("cards").doc("card_1").get());
  await assertFails(bobDb.collection("cards").doc("card_no_owner").get());
  await assertFails(bobDb.collection("cards").doc("card_1").update({ interval: 99 }));
  await assertFails(bobDb.collection("cards").doc("card_1").delete());
  await assertFails(bobDb.collection("decks").doc("deck_1").delete());
});

test("marketplace: published readable by all, pending restricted to seller/admin, admin moderates", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Alice submits pending item; cannot self-publish directly
  await assertFails(
    aliceDb.collection("marketplace").doc("prod_bad").set({
      ...validMarketplacePending(ALICE_UID),
      status: "published",
    })
  );
  await assertSucceeds(aliceDb.collection("marketplace").doc("prod_1").set(validMarketplacePending(ALICE_UID)));

  // Seller can read own pending item; Bob & unauth cannot read pending item
  await assertSucceeds(aliceDb.collection("marketplace").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("marketplace").doc("prod_1").get());
  await assertFails(unauthDb.collection("marketplace").doc("prod_1").get());
  await assertFails(unauthDb.collection("marketplace").get());

  // Seller cannot self-publish on update; spoofed admin denied
  await assertFails(aliceDb.collection("marketplace").doc("prod_1").update({ status: "published" }));
  await assertFails(spoofedAdminDb.collection("marketplace").doc("prod_1").update({ status: "published" }));

  // Verified admin can list all & publish
  await assertSucceeds(verifiedAdminDb.collection("marketplace").get());
  await assertSucceeds(
    verifiedAdminDb.collection("marketplace").doc("prod_1").update({
      status: "published",
      rejectionReason: null,
      publishedAt: new Date(Date.now() - 1000),
    })
  );

  // Now anyone (including unauth) can query published marketplace listings, featured top 10, and subject filter
  await assertSucceeds(unauthDb.collection("marketplace").where("status", "==", "published").get());
  await assertSucceeds(
    unauthDb.collection("marketplace")
      .where("status", "==", "published")
      .orderBy("salesCount", "desc")
      .limit(10)
      .get()
  );
  await assertSucceeds(
    unauthDb.collection("marketplace")
      .where("status", "==", "published")
      .where("subject", "==", "Medicine")
      .get()
  );
  await assertSucceeds(bobDb.collection("marketplace").doc("prod_1").get());
});

test("orders: buyer or seller only read, strict 87%/13% commission split validation", async () => {
  const buyerDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  // Tampered split rejected
  await assertFails(
    buyerDb.collection("orders").doc("ord_bad").set({
      ...validOrderDoc(ALICE_UID, BOB_UID, "prod_1", 100),
      sellerEarnings: 99,
      rczCommission: 1,
    })
  );

  // Valid order (87 EGP seller / 13 EGP RCZ) accepted
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_1").set(validOrderDoc(ALICE_UID, BOB_UID, "prod_1", 100))
  );

  // Buyer and seller can read; third party and unauthenticated denied
  await assertSucceeds(buyerDb.collection("orders").doc("ord_1").get());
  await assertSucceeds(buyerDb.collection("orders").where("buyerId", "==", ALICE_UID).get());
  await assertSucceeds(sellerDb.collection("orders").doc("ord_1").get());
  await assertSucceeds(sellerDb.collection("orders").where("sellerId", "==", BOB_UID).get());
  await assertFails(outsiderDb.collection("orders").doc("ord_1").get());
  await assertFails(outsiderDb.collection("orders").get());
  await assertFails(unauthDb.collection("orders").doc("ord_1").get());
});

test("competitions: public read, isPremium gate on join via users/{uid}/plan == 'premium'", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() + 86400000);

  // Non-admin cannot create competitions
  await assertFails(
    aliceDb.collection("competitions").doc("comp_free").set({
      title: "Daily Sprint",
      type: "daily",
      status: "active",
      startTime: now,
      endTime: later,
      prizeCoins: 100,
      participants: [],
      isPremium: false,
    })
  );

  // Admin creates free daily & premium tournament competitions
  await assertSucceeds(
    adminDb.collection("competitions").doc("comp_free").set({
      title: "Daily Sprint",
      type: "daily",
      status: "active",
      startTime: now,
      endTime: later,
      prizeCoins: 100,
      participants: [],
      isPremium: false,
    })
  );
  await assertSucceeds(
    adminDb.collection("competitions").doc("comp_prem").set({
      title: "Med Cup",
      type: "tournament",
      status: "active",
      startTime: now,
      endTime: later,
      prizeCoins: 5000,
      participants: [],
      isPremium: true,
    })
  );

  await assertSucceeds(unauthDb.collection("competitions").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user")));

  // Free user can join free competition, denied on premium competition
  await assertSucceeds(aliceDb.collection("competitions").doc("comp_free").update({ participants: [ALICE_UID] }));
  await assertFails(aliceDb.collection("competitions").doc("comp_prem").update({ participants: [ALICE_UID] }));

  // Upgrade to premium -> premium competition join succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ plan: "premium" }));
  await assertSucceeds(aliceDb.collection("competitions").doc("comp_prem").update({ participants: [ALICE_UID] }));
});

test("admin collections (admins, admin_logs, admin_reports): strictly restricted to admin role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const roleAdminDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const emailAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();

  // Seed Alice (user) and Bob (role: admin via trusted backend)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user"));
    await db.collection("users").doc(BOB_UID).set(validUserDoc("premium", "admin"));
  });

  // Regular user denied on all admin collections
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ role: "admin" }));
  await assertFails(aliceDb.collection("admin_logs").get());
  await assertFails(aliceDb.collection("admin_reports").get());

  // Admin via users/{uid}.role == 'admin' and via verified email claim both succeed
  await assertSucceeds(
    roleAdminDb.collection("admin_logs").doc("log_1").set({
      adminId: BOB_UID,
      action: "approve_marketplace",
      targetId: "prod_1",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(emailAdminDb.collection("admin_reports").doc("rep_1").set({ reason: "spam" }));
  await assertSucceeds(emailAdminDb.collection("admin_logs").get());
});

test("examResults: premium user only write, owner-only read", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user")));
  const resultPayload = {
    uid: ALICE_UID,
    deckId: "deck_1",
    correctCount: 4,
    wrongCount: 1,
    scorePercent: 80,
    elapsedSeconds: 120,
    createdAt: now,
  };

  // Free user denied creating exam result
  await assertFails(
    aliceDb.collection("examResults").doc(ALICE_UID).collection("deck_1").doc("1700000000").set(resultPayload)
  );

  // Upgrade Alice to premium -> create & read own succeeds; Bob denied
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ plan: "premium" }));
  await assertSucceeds(
    aliceDb.collection("examResults").doc(ALICE_UID).collection("deck_1").doc("1700000000").set(resultPayload)
  );
  await assertSucceeds(
    aliceDb.collection("examResults").doc(ALICE_UID).collection("deck_1").doc("1700000000").get()
  );
  await assertFails(
    bobDb.collection("examResults").doc(ALICE_UID).collection("deck_1").doc("1700000000").get()
  );
});

test("dailyStats & friendships: dailyStats public read/owner write, friendships owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("dailyStats").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "يوسف محمود",
      avatarUrl: "https://example.com/a.jpg",
      todayCards: 42,
      currentStreak: 7,
      updatedAt: now,
    })
  );
  // Bob cannot overwrite Alice's dailyStats
  await assertFails(
    bobDb.collection("dailyStats").doc(ALICE_UID).update({ todayCards: 999 })
  );
  // Public leaderboard query ordered by todayCards desc succeeds
  await assertSucceeds(
    unauthDb.collection("dailyStats").orderBy("todayCards", "desc").limit(10).get()
  );

  // Friendships: owner read/write only
  await assertSucceeds(
    aliceDb.collection("friendships").doc(ALICE_UID).set({
      uid: ALICE_UID,
      friends: [{ id: BOB_UID, name: "عمر خالد", avatarUrl: "https://example.com/b.jpg", streakDays: 9 }],
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("friendships").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("friendships").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("friendships").doc(ALICE_UID).update({ friends: [] }));
});

test("battles & tournaments: require users/{uid}/plan == 'premium'", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);
  const later = new Date(Date.now() + 86400000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user")));

  const battleDoc = {
    challengerId: ALICE_UID,
    opponentId: BOB_UID,
    opponentName: "سارة أحمد",
    opponentAvatar: "https://example.com/s.jpg",
    deckId: "deck_1",
    deckTitle: "تشريح الجهاز العصبي",
    subject: "الطب البشري",
    durationMinutes: 5,
    myScore: 0,
    opponentScore: 0,
    status: "active",
    createdAt: now,
  };

  // Free user denied creating battle
  await assertFails(aliceDb.collection("battles").doc("battle_1").set(battleDoc));

  // Admin seeds tournament
  await assertSucceeds(
    adminDb.collection("tournaments").doc("tour_1").set({
      title: "بطولة الطب الكبرى",
      status: "active",
      startTime: now,
      endTime: later,
      prizeCoins: 500,
      participants: [],
      isPremium: true,
    })
  );
  await assertSucceeds(
    aliceDb.collection("tournaments").where("status", "in", ["upcoming", "active"]).get()
  );

  // Free user denied joining tournament
  await assertFails(
    aliceDb.collection("tournaments").doc("tour_1").update({ participants: [ALICE_UID] })
  );

  // Upgrade Alice to premium -> battle creation and tournament join succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({ plan: "premium" }));
  await assertSucceeds(aliceDb.collection("battles").doc("battle_1").set(battleDoc));
  await assertSucceeds(aliceDb.collection("battles").where("challengerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("battles").doc("battle_1").update({ myScore: 100 }));
  await assertSucceeds(
    aliceDb.collection("tournaments").doc("tour_1").update({ participants: [ALICE_UID] })
  );
});

test("product detail & purchase flow: bookmarks, public seller card, reviews, pending order, pendingEarnings, admin/stats", async () => {
  const buyerDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 2000);

  // Seed seller private doc + public card + published marketplace product
  await assertSucceeds(sellerDb.collection("users").doc(BOB_UID).set(validUserDoc("free", "user")));
  await assertSucceeds(
    sellerDb.collection("users").doc(BOB_UID).collection("public").doc("profile").set({
      uid: BOB_UID,
      name: "د. عمر خالد",
      avatarUrl: "https://example.com/bob.jpg",
      badge: "VERIFIED",
      pendingEarnings: 0,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    sellerDb.collection("marketplace").doc("prod_detail_1").set(validMarketplacePending(BOB_UID))
  );

  // Reviews on pending product cannot be read by public
  await assertFails(unauthDb.collection("marketplace").doc("prod_detail_1").collection("reviews").get());

  // Admin publishes product
  await assertSucceeds(
    adminDb.collection("marketplace").doc("prod_detail_1").update({
      status: "published",
      rejectionReason: null,
      publishedAt: now,
    })
  );

  // Buyer reads public seller profile without touching private PII users/{sellerId}
  await assertSucceeds(buyerDb.collection("users").doc(BOB_UID).collection("public").doc("profile").get());
  await assertFails(buyerDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    buyerDb.collection("users").doc(BOB_UID).collection("public").doc("profile").update({ name: "Hacked" })
  );

  // Buyer adds & reads review on published product
  await assertSucceeds(
    buyerDb.collection("marketplace").doc("prod_detail_1").collection("reviews").doc("rev_1").set({
      reviewerId: ALICE_UID,
      reviewerName: "أليس",
      reviewerAvatar: "https://example.com/a.jpg",
      rating: 5,
      comment: "ملخص ممتاز ومنظم جداً!",
      createdAt: now,
    })
  );
  await assertSucceeds(
    unauthDb.collection("marketplace").doc("prod_detail_1").collection("reviews").get()
  );

  // Bookmarks subcollection: owner only
  await assertSucceeds(
    buyerDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("prod_detail_1").set({
      productId: "prod_detail_1",
      title: "Neuro Summary PDF",
      createdAt: now,
    })
  );
  await assertSucceeds(buyerDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(outsiderDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertSucceeds(
    buyerDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("prod_detail_1").delete()
  );

  // Purchase: pending order with timestamp + seller pendingEarnings (87%) + admin/stats (13%)
  await assertSucceeds(
    buyerDb.collection("orders").doc("ord_pending_1").set({
      buyerId: ALICE_UID,
      sellerId: BOB_UID,
      productId: "prod_detail_1",
      amount: 100,
      sellerEarnings: 87,
      rczCommission: 13,
      status: "pending",
      timestamp: now,
      createdAt: now,
      completedAt: null,
    })
  );

  await assertSucceeds(
    buyerDb.collection("users").doc(BOB_UID).collection("pendingEarnings").doc("ord_pending_1").set({
      orderId: "ord_pending_1",
      buyerId: ALICE_UID,
      sellerId: BOB_UID,
      productId: "prod_detail_1",
      grossAmount: 100,
      amount: 87,
      createdAt: now,
    })
  );
  // Tampered pendingEarnings split rejected
  await assertFails(
    buyerDb.collection("users").doc(BOB_UID).collection("pendingEarnings").doc("ord_bad").set({
      orderId: "ord_bad",
      buyerId: ALICE_UID,
      sellerId: BOB_UID,
      productId: "prod_detail_1",
      grossAmount: 100,
      amount: 99,
      createdAt: now,
    })
  );

  // admin/stats commission accumulation: buyer can create & increment, cannot read or decrement
  await assertSucceeds(
    buyerDb.collection("admin").doc("stats").set({
      totalCommission: 13,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    buyerDb.collection("admin").doc("stats").update({
      totalCommission: 26,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    buyerDb.collection("admin").doc("stats").update({
      totalCommission: 5,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(buyerDb.collection("admin").doc("stats").get());
  await assertSucceeds(adminDb.collection("admin").doc("stats").get());
});

test("admin_notifications: seller creates on upload, only admin can read or mark read", async () => {
  const sellerDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const otherDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Seller creates unread marketplace_submission notification
  await assertSucceeds(
    sellerDb.collection("admin_notifications").doc("notif_1").set({
      type: "marketplace_submission",
      title: "محتوى جديد بانتظار المراجعة",
      body: "أرسل بائع ملخص التشريح للمراجعة (50 جنيه)",
      productId: "sub_1",
      sellerId: ALICE_UID,
      sellerName: "أليس",
      read: false,
      createdAt: now,
    })
  );

  // Spoofed sellerId rejected
  await assertFails(
    otherDb.collection("admin_notifications").doc("notif_bad").set({
      type: "marketplace_submission",
      title: "محتوى مزيف",
      body: "تجربة",
      productId: "sub_1",
      sellerId: ALICE_UID,
      read: false,
      createdAt: now,
    })
  );

  // Non-admin cannot read or update
  await assertFails(sellerDb.collection("admin_notifications").get());
  await assertFails(otherDb.collection("admin_notifications").doc("notif_1").get());
  await assertFails(sellerDb.collection("admin_notifications").doc("notif_1").update({ read: true }));

  // Admin can list, read, and mark read
  await assertSucceeds(adminDb.collection("admin_notifications").get());
  await assertSucceeds(adminDb.collection("admin_notifications").doc("notif_1").update({ read: true }));
});

test("admin panel: admin reads users, sends seller rejection notification, and manages admin/settings", async () => {
  const sellerDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(sellerDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user")));
  await assertSucceeds(outsiderDb.collection("users").doc(BOB_UID).set(validUserDoc("free", "user")));

  // Regular user cannot list all users; admin can
  await assertFails(sellerDb.collection("users").get());
  await assertSucceeds(adminDb.collection("users").get());

  // Admin sends rejection notification to seller; non-admin cannot
  await assertFails(
    outsiderDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_bad").set({
      type: "marketplace_rejected",
      title: "مرفوض",
      body: "تجربة",
      productId: "prod_1",
      reason: "محتوى مكرر",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      type: "marketplace_rejected",
      title: "تم رفض محتوى في المتجر",
      body: "تم رفض ملخص التشريح بسبب: محتوى مكرر",
      productId: "prod_1",
      reason: "محتوى مكرر",
      read: false,
      createdAt: now,
    })
  );

  // Seller reads and marks own notification read; outsider denied
  await assertSucceeds(sellerDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertSucceeds(
    sellerDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").update({ read: true })
  );
  await assertFails(outsiderDb.collection("users").doc(ALICE_UID).collection("notifications").get());

  // Admin settings accessible only by admin
  await assertFails(sellerDb.collection("admin").doc("settings").get());
  await assertSucceeds(
    adminDb.collection("admin").doc("settings").set({
      commissionPercent: 13,
      plagiarismWarningThreshold: 25,
      autoScanContactInfo: true,
      updatedAt: now,
    })
  );
});

test("profile subcollections: owner-only badges and activity timelines", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Owner can write & read own badges; mismatched id or outsider denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("b-streak7").set({
      id: "b-streak7",
      title: "متعلم مثابر",
      shortLabel: "7 أيام",
      description: "أكملت 7 أيام متتالية من المراجعة اليومية.",
      condition: "حافظ على المذاكرة لمدة 7 أيام متتالية دون انقطاع.",
      unlocked: true,
      accent: "ORANGE",
      unlockedAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("badges").doc("b-wrong").set({
      id: "b-streak7",
      title: "متعلم مثابر",
      shortLabel: "7 أيام",
      description: "تجربة",
      condition: "تجربة",
      unlocked: true,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("badges").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("badges").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("badges").doc("b-streak7").update({ unlocked: false })
  );

  // Owner can write & read users/{uid}/activity; outsider denied
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("activity").doc("act_1").set({
      userId: ALICE_UID,
      description: "أتممت مراجعة 20 بطاقة اليوم",
      timeLabel: "الآن",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("activity").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("activity").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("activity").doc("act_2").set({
      userId: ALICE_UID,
      description: "مخترق",
      timeLabel: "الآن",
      createdAt: now,
    })
  );
});

test("settings support & seller payouts: paymentMethods, withdrawals, and bug_reports rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Payment methods: owner-only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("paymentMethods").doc("pm_1").set({
      id: "pm_1",
      type: "vodafone_cash",
      label: "فودافون كاش",
      accountNumber: "01012345678",
      holderName: "أليس محمود",
      isDefault: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("paymentMethods").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("paymentMethods").get());

  // Withdrawals: seller creates pending, cannot forge completed or read others
  await assertFails(
    aliceDb.collection("withdrawals").doc("wd_bad").set({
      sellerId: ALICE_UID,
      amountEgp: 200,
      methodLabel: "فودافون كاش",
      accountMask: "010****5678",
      status: "completed",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("withdrawals").doc("wd_1").set({
      sellerId: ALICE_UID,
      amountEgp: 200,
      methodLabel: "فودافون كاش",
      accountMask: "010****5678",
      status: "pending",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("withdrawals").where("sellerId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("withdrawals").where("sellerId", "==", ALICE_UID).get());
  await assertSucceeds(adminDb.collection("withdrawals").doc("wd_1").update({ status: "completed" }));

  // Bug reports: reporter creates open, reporter/admin read
  await assertSucceeds(
    aliceDb.collection("bug_reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      category: "المذاكرة والبطاقات",
      title: "بطء عند فتح المجموعة",
      description: "تأخر بسيط عند فتح مجموعة كبيرة.",
      includeDeviceInfo: true,
      deviceInfo: "Android 15 • v1.0.0",
      status: "open",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("bug_reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("bug_reports").doc("rep_1").get());
  await assertSucceeds(adminDb.collection("bug_reports").doc("rep_1").update({ status: "resolved" }));
});

test("app_config & starter_cards: admin-only writes, dynamic commission split, and admin user suspension", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserDoc("free", "user")));

  // Regular user cannot write app_config or starter_cards
  await assertFails(aliceDb.collection("app_config").doc("global").set({ commissionPercent: 5 }));
  await assertFails(
    aliceDb.collection("starter_cards").doc("sc_1").set({
      title: "Fake Card",
      subject: "Biology",
      question: "Q?",
      answer: "A",
      createdAt: now,
    })
  );

  // Admin writes app_config/global with custom 15% commission and starter card
  await assertSucceeds(
    adminDb.collection("app_config").doc("global").set({
      appNameAr: "RCZ التعليمي",
      appNameEn: "RCZ Study",
      monthlyPriceEgp: 39,
      annualPriceEgp: 25,
      commissionPercent: 15,
      minWithdrawalEgp: 75,
      maintenanceMode: false,
      updatedAt: now,
    })
  );
  await assertSucceeds(unauthDb.collection("app_config").doc("global").get());

  await assertSucceeds(
    adminDb.collection("starter_cards").doc("sc_1").set({
      title: "Cell Biology",
      subject: "Biology",
      question: "What is the powerhouse of the cell?",
      answer: "Mitochondria",
      active: true,
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("starter_cards").get());
  await assertFails(unauthDb.collection("starter_cards").get());

  // Order must now follow active 15% commission (85 / 15)
  await assertFails(
    aliceDb.collection("orders").doc("ord_old_split").set(validOrderDoc(ALICE_UID, BOB_UID, "prod_1", 100))
  );
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_dynamic_split").set({
      buyerId: ALICE_UID,
      sellerId: BOB_UID,
      productId: "prod_1",
      amount: 100,
      sellerEarnings: 85,
      rczCommission: 15,
      status: "completed",
      createdAt: now,
      completedAt: now,
    })
  );

  // User cannot self-suspend or change role, while admin can suspend and grant premium
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({ suspended: true }));
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      plan: "premium",
      suspended: true,
      coins: 500,
    })
  );
});



