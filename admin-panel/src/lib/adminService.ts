import {
  collection,
  deleteDoc,
  doc,
  getDoc,
  increment,
  onSnapshot,
  orderBy,
  query,
  serverTimestamp,
  setDoc,
  Timestamp,
  updateDoc,
  where,
  type Firestore,
  type Unsubscribe,
} from 'firebase/firestore';
import { getDownloadURL, ref, uploadBytes, type FirebaseStorage } from 'firebase/storage';
import type {
  AdminLogRecord,
  AdminNotificationRecord,
  AdminReportRecord,
  AdminSettingsConfig,
  AppGlobalConfig,
  BugReportRecord,
  MarketplaceItem,
  OrderRecord,
  StarterCardRecord,
  TournamentRecord,
  UserRecord,
  WithdrawalRecord,
} from '../types/admin';

function toMillis(value: unknown): number {
  if (value instanceof Timestamp) {
    return value.toMillis();
  }
  if (value && typeof value === 'object' && 'toMillis' in value && typeof (value as { toMillis: () => number }).toMillis === 'function') {
    return (value as { toMillis: () => number }).toMillis();
  }
  if (typeof value === 'number' && Number.isFinite(value)) {
    return value;
  }
  return 0;
}

export function getStartOfTodayMillis(): number {
  const now = new Date();
  return new Date(now.getFullYear(), now.getMonth(), now.getDate(), 0, 0, 0, 0).getTime();
}

export function formatCurrencyEgp(amount: number): string {
  const safe = Number.isFinite(amount) ? amount : 0;
  return `${new Intl.NumberFormat('ar-EG', { maximumFractionDigits: 2 }).format(safe)} جنيه`;
}

export function formatDateTimeAr(millis: number): string {
  if (!millis) return '—';
  return new Intl.DateTimeFormat('ar-EG', {
    year: 'numeric',
    month: 'short',
    day: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(millis));
}

export const DEFAULT_APP_GLOBAL_CONFIG: AppGlobalConfig = {
  appNameAr: 'RCZ',
  appNameEn: 'RCZ',
  taglineAr: 'ذاكر بذكاء. تفوق بثقة.',
  taglineEn: 'Study smart. Excel with confidence.',
  appLogoUrl: '',
  splashBannerUrl: '',
  monthlyPriceEgp: 29,
  annualPriceEgp: 19,
  commissionPercent: 13,
  minWithdrawalEgp: 50,
  freeMaxDecks: 5,
  freeMaxCards: 100,
  welcomeCoins: 0,
  defaultDailyGoal: 20,
  marketplaceEnabled: true,
  aiGeneratorEnabled: true,
  competitionsEnabled: true,
  withdrawalsEnabled: true,
  registrationEnabled: true,
  maintenanceMode: false,
  maintenanceMessageAr: 'التطبيق تحت الصيانة حالياً، سنعود قريباً.',
  maintenanceMessageEn: 'App is currently under maintenance. We will be back soon.',
  announcementAr: '',
  announcementEn: '',
};

export function subscribeAppConfig(
  db: Firestore,
  onData: (config: AppGlobalConfig) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    doc(db, 'app_config', 'global'),
    (snap) => {
      const data = snap.data() ?? {};
      onData({
        appNameAr: String(data.appNameAr ?? DEFAULT_APP_GLOBAL_CONFIG.appNameAr),
        appNameEn: String(data.appNameEn ?? DEFAULT_APP_GLOBAL_CONFIG.appNameEn),
        taglineAr: String(data.taglineAr ?? DEFAULT_APP_GLOBAL_CONFIG.taglineAr),
        taglineEn: String(data.taglineEn ?? DEFAULT_APP_GLOBAL_CONFIG.taglineEn),
        appLogoUrl: String(data.appLogoUrl ?? ''),
        splashBannerUrl: String(data.splashBannerUrl ?? ''),
        monthlyPriceEgp: Number(data.monthlyPriceEgp ?? 29),
        annualPriceEgp: Number(data.annualPriceEgp ?? 19),
        commissionPercent: Number(data.commissionPercent ?? 13),
        minWithdrawalEgp: Number(data.minWithdrawalEgp ?? 50),
        freeMaxDecks: Number(data.freeMaxDecks ?? 5),
        freeMaxCards: Number(data.freeMaxCards ?? 100),
        welcomeCoins: Number(data.welcomeCoins ?? 0),
        defaultDailyGoal: Number(data.defaultDailyGoal ?? 20),
        marketplaceEnabled: data.marketplaceEnabled !== false,
        aiGeneratorEnabled: data.aiGeneratorEnabled !== false,
        competitionsEnabled: data.competitionsEnabled !== false,
        withdrawalsEnabled: data.withdrawalsEnabled !== false,
        registrationEnabled: data.registrationEnabled !== false,
        maintenanceMode: Boolean(data.maintenanceMode),
        maintenanceMessageAr: String(data.maintenanceMessageAr ?? DEFAULT_APP_GLOBAL_CONFIG.maintenanceMessageAr),
        maintenanceMessageEn: String(data.maintenanceMessageEn ?? DEFAULT_APP_GLOBAL_CONFIG.maintenanceMessageEn),
        announcementAr: String(data.announcementAr ?? ''),
        announcementEn: String(data.announcementEn ?? ''),
      });
    },
    (err) => onError(err),
  );
}

export async function saveAppConfig(
  db: Firestore,
  config: AppGlobalConfig,
  adminUid: string,
): Promise<void> {
  await setDoc(
    doc(db, 'app_config', 'global'),
    {
      ...config,
      updatedBy: adminUid,
      updatedAt: serverTimestamp(),
    },
    { merge: true },
  );
}

export async function uploadBrandImage(
  storage: FirebaseStorage,
  file: File,
  folder: string,
): Promise<string> {
  const safeName = file.name.replace(/[^a-zA-Z0-9._-]/g, '_');
  const storageRef = ref(storage, `app_branding/${folder}/${Date.now()}_${safeName}`);
  await uploadBytes(storageRef, file);
  return getDownloadURL(storageRef);
}

export function subscribeMarketplaceItems(
  db: Firestore,
  onData: (items: MarketplaceItem[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'marketplace'), orderBy('submittedAt', 'desc'));
  return onSnapshot(
    q,
    (snap) => {
      const items: MarketplaceItem[] = snap.docs.map((d) => {
        const data = d.data();
        const statusRaw = String(data.status ?? 'pending');
        const status =
          statusRaw === 'published' || statusRaw === 'rejected' ? statusRaw : 'pending';
        return {
          id: d.id,
          title: String(data.title ?? ''),
          subject: String(data.subject ?? 'رياضيات'),
          description: String(data.description ?? ''),
          moreDescription: typeof data.moreDescription === 'string' ? data.moreDescription : undefined,
          price: Number(data.price ?? 0),
          sellerId: String(data.sellerId ?? ''),
          sellerName: String(data.sellerName ?? data.sellerShortName ?? ''),
          sellerAvatar: typeof data.sellerAvatar === 'string' ? data.sellerAvatar : undefined,
          sellerBadge: typeof data.sellerBadge === 'string' ? data.sellerBadge : 'NEW',
          coverUrl: String(data.coverUrl ?? ''),
          fileUrl: String(data.fileUrl ?? ''),
          status,
          rejectionReason: typeof data.rejectionReason === 'string' ? data.rejectionReason : null,
          salesCount: Number(data.salesCount ?? 0),
          rating: Number(data.rating ?? 0),
          reviewCount: Number(data.reviewCount ?? 0),
          submittedAtMillis: toMillis(data.submittedAt),
          publishedAtMillis: data.publishedAt ? toMillis(data.publishedAt) : null,
          pagesMeta: typeof data.pagesMeta === 'string' ? data.pagesMeta : undefined,
          formatMeta: typeof data.formatMeta === 'string' ? data.formatMeta : undefined,
          featured: Boolean(data.featured),
          plagiarismPercent:
            typeof data.plagiarismPercent === 'number' ? data.plagiarismPercent : undefined,
          similarDetected: Boolean(data.similarDetected),
        };
      });
      onData(items);
    },
    (err) => onError(err),
  );
}

export function subscribePendingQueueCount(
  db: Firestore,
  onCount: (count: number) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'marketplace'), where('status', '==', 'pending'));
  return onSnapshot(
    q,
    (snap) => onCount(snap.size),
    (err) => onError(err),
  );
}

export function subscribeOrders(
  db: Firestore,
  onData: (orders: OrderRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'orders'),
    (snap) => {
      const orders: OrderRecord[] = snap.docs
        .map((d) => {
          const data = d.data();
          const created = toMillis(data.createdAt) || toMillis(data.timestamp);
          return {
            id: d.id,
            buyerId: String(data.buyerId ?? ''),
            sellerId: String(data.sellerId ?? ''),
            productId: String(data.productId ?? ''),
            amount: Number(data.amount ?? 0),
            sellerEarnings: Number(data.sellerEarnings ?? 0),
            rczCommission: Number(data.rczCommission ?? 0),
            status: String(data.status ?? 'pending'),
            createdAtMillis: created,
          };
        })
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onData(orders);
    },
    (err) => onError(err),
  );
}

export function subscribeUsers(
  db: Firestore,
  onData: (users: UserRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'users'),
    (snap) => {
      const users: UserRecord[] = snap.docs
        .map((d): UserRecord => {
          const data = d.data();
          const plan: UserRecord['plan'] = data.plan === 'premium' ? 'premium' : 'free';
          const role: UserRecord['role'] = data.role === 'admin' ? 'admin' : 'user';
          const stats = (data.stats && typeof data.stats === 'object') ? (data.stats as Record<string, unknown>) : {};
          return {
            uid: d.id,
            name: String(data.name ?? data.email ?? ''),
            email: String(data.email ?? ''),
            plan,
            role,
            coins: Number(data.coins ?? 0),
            withdrawableEgp: Number(data.withdrawableEgp ?? 0),
            suspended: Boolean(data.suspended),
            avatarUrl: typeof data.avatarUrl === 'string' ? data.avatarUrl : undefined,
            sellerSalesCount: Number(data.sellerSalesCount ?? 0),
            sellerEarningsEgp: Number(data.sellerEarningsEgp ?? 0),
            totalCardsStudied: Number(stats.totalCardsStudied ?? 0),
            createdAtMillis: toMillis(data.createdAt) || toMillis(data.updatedAt),
          };
        })
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onData(users);
    },
    (err) => onError(err),
  );
}

export async function adminUpdateUser(
  db: Firestore,
  targetUid: string,
  updates: Partial<{
    role: 'user' | 'admin';
    plan: 'free' | 'premium';
    coins: number;
    withdrawableEgp: number;
    suspended: boolean;
  }>,
  adminUid: string,
): Promise<void> {
  const payload: Record<string, unknown> = {
    ...updates,
    updatedAt: serverTimestamp(),
  };
  if (updates.plan === 'premium') {
    payload.premiumSince = serverTimestamp();
  }
  await updateDoc(doc(db, 'users', targetUid), payload);
  await setDoc(doc(db, 'admin_logs', buildSafeId('log')), {
    adminId: adminUid,
    action: 'update_user',
    targetId: targetUid,
    notes: JSON.stringify(updates).slice(0, 280),
    createdAt: serverTimestamp(),
  });
}

export function subscribeStarterCards(
  db: Firestore,
  onData: (cards: StarterCardRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'starter_cards'),
    (snap) => {
      const list = snap.docs
        .map((d) => {
          const data = d.data();
          return {
            id: d.id,
            title: String(data.title ?? ''),
            subject: String(data.subject ?? 'عام'),
            question: String(data.question ?? ''),
            answer: String(data.answer ?? ''),
            imageUrl: String(data.imageUrl ?? ''),
            deckTitleAr: String(data.deckTitleAr ?? ''),
            deckTitleEn: String(data.deckTitleEn ?? ''),
            active: data.active !== false,
            createdAtMillis: toMillis(data.createdAt),
          };
        })
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onData(list);
    },
    (err) => onError(err),
  );
}

export async function saveStarterCard(
  db: Firestore,
  card: Omit<StarterCardRecord, 'createdAtMillis'>,
): Promise<void> {
  const cardId = card.id.trim() || buildSafeId('card');
  const refDoc = doc(db, 'starter_cards', cardId);
  const existing = await getDoc(refDoc);
  await setDoc(
    refDoc,
    {
      title: card.title.trim(),
      subject: card.subject.trim() || 'عام',
      question: card.question.trim(),
      answer: card.answer.trim(),
      imageUrl: card.imageUrl.trim(),
      deckTitleAr: card.deckTitleAr.trim(),
      deckTitleEn: card.deckTitleEn.trim(),
      active: card.active,
      createdAt: existing.exists() ? existing.data()?.createdAt ?? serverTimestamp() : serverTimestamp(),
    },
    { merge: true },
  );
}

export async function deleteStarterCard(db: Firestore, cardId: string): Promise<void> {
  await deleteDoc(doc(db, 'starter_cards', cardId));
}

export function subscribeWithdrawals(
  db: Firestore,
  onData: (list: WithdrawalRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'withdrawals'),
    (snap) => {
      const list = snap.docs
        .map((d) => {
          const data = d.data();
          return {
            id: d.id,
            sellerId: String(data.sellerId ?? ''),
            amountEgp: Number(data.amountEgp ?? 0),
            methodLabel: String(data.methodLabel ?? ''),
            accountMask: String(data.accountMask ?? ''),
            status: String(data.status ?? 'pending'),
            createdAtMillis: toMillis(data.createdAt),
          };
        })
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onData(list);
    },
    (err) => onError(err),
  );
}

export async function moderateWithdrawal(
  db: Firestore,
  item: WithdrawalRecord,
  newStatus: 'completed' | 'rejected',
  adminUid: string,
): Promise<void> {
  await updateDoc(doc(db, 'withdrawals', item.id), { status: newStatus });
  if (newStatus === 'rejected' && item.sellerId && item.amountEgp > 0) {
    await updateDoc(doc(db, 'users', item.sellerId), {
      withdrawableEgp: increment(item.amountEgp),
      updatedAt: serverTimestamp(),
    });
  }
  await setDoc(doc(db, 'admin_logs', buildSafeId('log')), {
    adminId: adminUid,
    action: `withdrawal_${newStatus}`,
    targetId: item.id,
    notes: `${item.amountEgp} EGP for ${item.sellerId}`,
    createdAt: serverTimestamp(),
  });
}

export function subscribeTournaments(
  db: Firestore,
  onData: (list: TournamentRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'tournaments'),
    (snap) => {
      const list = snap.docs.map((d) => {
        const data = d.data();
        const participants = Array.isArray(data.participants) ? data.participants.length : 0;
        return {
          id: d.id,
          title: String(data.title ?? ''),
          status: String(data.status ?? 'active'),
          prizeCoins: Number(data.prizeCoins ?? 0),
          participantsCount: participants,
          isPremium: Boolean(data.isPremium),
          endTimeMillis: toMillis(data.endTime),
        };
      });
      onData(list);
    },
    (err) => onError(err),
  );
}

export async function createCompetition(
  db: Firestore,
  title: string,
  targetCollection: 'tournaments' | 'competitions',
  prizeCoins: number,
  isPremium: boolean,
  durationHours: number,
): Promise<void> {
  const now = Date.now();
  const startTs = Timestamp.fromMillis(now);
  const endTs = Timestamp.fromMillis(now + Math.max(1, durationHours) * 3600_000);
  if (targetCollection === 'competitions') {
    await setDoc(doc(db, 'competitions', buildSafeId('comp')), {
      title: title.trim(),
      type: 'tournament',
      status: 'upcoming',
      startTime: startTs,
      endTime: endTs,
      prizeCoins: Math.max(0, prizeCoins),
      participants: [],
      isPremium,
    });
  } else {
    await setDoc(doc(db, 'tournaments', buildSafeId('tour')), {
      title: title.trim(),
      status: 'active',
      startTime: startTs,
      endTime: endTs,
      prizeCoins: Math.max(0, prizeCoins),
      participants: [],
      isPremium,
    });
  }
}

export async function deleteTournament(db: Firestore, tournamentId: string): Promise<void> {
  await deleteDoc(doc(db, 'tournaments', tournamentId));
}

export function subscribeBugReports(
  db: Firestore,
  onData: (list: BugReportRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'bug_reports'),
    (snap) => {
      const list = snap.docs
        .map((d) => {
          const data = d.data();
          return {
            id: d.id,
            reporterId: String(data.reporterId ?? ''),
            category: String(data.category ?? ''),
            title: String(data.title ?? ''),
            description: String(data.description ?? ''),
            deviceInfo: String(data.deviceInfo ?? ''),
            status: String(data.status ?? 'open'),
            createdAtMillis: toMillis(data.createdAt),
          };
        })
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onData(list);
    },
    (err) => onError(err),
  );
}

export async function resolveBugReport(db: Firestore, reportId: string): Promise<void> {
  await updateDoc(doc(db, 'bug_reports', reportId), { status: 'resolved' });
}

export function subscribeAdminReports(
  db: Firestore,
  onData: (reports: AdminReportRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  return onSnapshot(
    collection(db, 'admin_reports'),
    (snap) => {
      const reports: AdminReportRecord[] = snap.docs
        .map((d) => {
          const data = d.data();
          return {
            id: d.id,
            reason: typeof data.reason === 'string' ? data.reason : undefined,
            details: typeof data.details === 'string' ? data.details : undefined,
            targetId: typeof data.targetId === 'string' ? data.targetId : undefined,
            productId: typeof data.productId === 'string' ? data.productId : undefined,
            reporterId: typeof data.reporterId === 'string' ? data.reporterId : undefined,
            status: typeof data.status === 'string' ? data.status : 'open',
            notes: typeof data.notes === 'string' ? data.notes : undefined,
            createdAtMillis: toMillis(data.createdAt),
          };
        })
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onData(reports);
    },
    (err) => onError(err),
  );
}

export function subscribeAdminLogs(
  db: Firestore,
  onData: (logs: AdminLogRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'admin_logs'), orderBy('createdAt', 'desc'));
  return onSnapshot(
    q,
    (snap) => {
      const logs: AdminLogRecord[] = snap.docs.slice(0, 50).map((d) => {
        const data = d.data();
        return {
          id: d.id,
          adminId: String(data.adminId ?? ''),
          action: String(data.action ?? ''),
          targetId: typeof data.targetId === 'string' ? data.targetId : undefined,
          notes: typeof data.notes === 'string' ? data.notes : undefined,
          createdAtMillis: toMillis(data.createdAt),
        };
      });
      onData(logs);
    },
    (err) => onError(err),
  );
}

export function subscribeAdminNotifications(
  db: Firestore,
  onData: (notifs: AdminNotificationRecord[]) => void,
  onError: (err: Error) => void,
): Unsubscribe {
  const q = query(collection(db, 'admin_notifications'), orderBy('createdAt', 'desc'));
  return onSnapshot(
    q,
    (snap) => {
      const notifs: AdminNotificationRecord[] = snap.docs.slice(0, 30).map((d) => {
        const data = d.data();
        return {
          id: d.id,
          type: String(data.type ?? 'marketplace_submission'),
          title: String(data.title ?? ''),
          body: String(data.body ?? ''),
          productId: String(data.productId ?? ''),
          sellerId: String(data.sellerId ?? ''),
          sellerName: typeof data.sellerName === 'string' ? data.sellerName : undefined,
          read: Boolean(data.read),
          createdAtMillis: toMillis(data.createdAt),
        };
      });
      onData(notifs);
    },
    (err) => onError(err),
  );
}

export function subscribeAdminSettings(
  db: Firestore,
  onData: (settings: AdminSettingsConfig) => void,
): Unsubscribe {
  return onSnapshot(doc(db, 'admin', 'settings'), (snap) => {
    const data = snap.data();
    onData({
      commissionPercent: Number(data?.commissionPercent ?? 13),
      plagiarismWarningThreshold: Number(data?.plagiarismWarningThreshold ?? 25),
      autoScanContactInfo: data?.autoScanContactInfo !== false,
      requireManualPdfReview: data?.requireManualPdfReview !== false,
    });
  });
}

function buildSafeId(prefix: string): string {
  const rand = Math.random().toString(36).slice(2, 8);
  return `${prefix}-${Date.now()}-${rand}`;
}

export async function approveMarketplaceItem(
  db: Firestore,
  item: MarketplaceItem,
  adminUid: string,
): Promise<void> {
  await updateDoc(doc(db, 'marketplace', item.id), {
    status: 'published',
    rejectionReason: null,
    publishedAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });

  if (item.sellerId) {
    await setDoc(doc(db, 'users', item.sellerId, 'notifications', buildSafeId('notif')), {
      type: 'marketplace_published',
      title: 'تم قبول ونشر محتواك في المتجر',
      body: `أصبح «${item.title}» متاحاً الآن للشراء في متجر RCZ.`,
      productId: item.id,
      reason: null,
      read: false,
      createdAt: serverTimestamp(),
    });
  }

  await setDoc(doc(db, 'admin_logs', buildSafeId('log')), {
    adminId: adminUid,
    action: 'approve_marketplace',
    targetId: item.id,
    notes: `Published "${item.title}"`.slice(0, 300),
    createdAt: serverTimestamp(),
  });
}

export async function rejectMarketplaceItem(
  db: Firestore,
  item: MarketplaceItem,
  reason: string,
  extraDetails: string,
  adminUid: string,
): Promise<void> {
  const cleanReason = reason.trim();
  const cleanDetails = extraDetails.trim();
  const fullReason = (cleanDetails ? `${cleanReason} — ${cleanDetails}` : cleanReason).slice(0, 500);

  await updateDoc(doc(db, 'marketplace', item.id), {
    status: 'rejected',
    rejectionReason: fullReason,
    publishedAt: null,
    updatedAt: serverTimestamp(),
  });

  if (item.sellerId) {
    await setDoc(doc(db, 'users', item.sellerId, 'notifications', buildSafeId('notif')), {
      type: 'marketplace_rejected',
      title: 'تم رفض محتوى في المتجر',
      body: `تم رفض «${item.title}» للسبب التالي: ${fullReason}`.slice(0, 600),
      productId: item.id,
      reason: fullReason,
      read: false,
      createdAt: serverTimestamp(),
    });
  }

  await setDoc(doc(db, 'admin_logs', buildSafeId('log')), {
    adminId: adminUid,
    action: 'reject_marketplace',
    targetId: item.id,
    notes: fullReason.slice(0, 300),
    createdAt: serverTimestamp(),
  });
}

export async function toggleProductFeatured(
  db: Firestore,
  item: MarketplaceItem,
): Promise<void> {
  await updateDoc(doc(db, 'marketplace', item.id), {
    status: item.status,
    featured: !item.featured,
    updatedAt: serverTimestamp(),
  });
}

export async function updateMarketplaceProduct(
  db: Firestore,
  productId: string,
  updates: {
    title: string;
    subject: string;
    description: string;
    price: number;
    featured: boolean;
  },
): Promise<void> {
  await updateDoc(doc(db, 'marketplace', productId), {
    title: updates.title.trim(),
    subject: updates.subject.trim(),
    description: updates.description.trim(),
    price: Math.max(0, Math.round(updates.price)),
    featured: updates.featured,
    updatedAt: serverTimestamp(),
  });
}

export async function deleteMarketplaceProduct(
  db: Firestore,
  productId: string,
): Promise<void> {
  await deleteDoc(doc(db, 'marketplace', productId));
}

export async function markAdminNotificationRead(
  db: Firestore,
  notificationId: string,
): Promise<void> {
  await updateDoc(doc(db, 'admin_notifications', notificationId), {
    read: true,
  });
}

export async function resolveAdminReport(
  db: Firestore,
  reportId: string,
  status: 'resolved' | 'dismissed',
  adminUid: string,
): Promise<void> {
  await updateDoc(doc(db, 'admin_reports', reportId), {
    status,
    resolvedBy: adminUid,
    resolvedAt: serverTimestamp(),
  });

  await setDoc(doc(db, 'admin_logs', buildSafeId('log')), {
    adminId: adminUid,
    action: status === 'resolved' ? 'resolve_report' : 'dismiss_report',
    targetId: reportId,
    notes: `Report marked as ${status}`,
    createdAt: serverTimestamp(),
  });
}

export async function saveAdminSettings(
  db: Firestore,
  config: AdminSettingsConfig,
  adminUid: string,
): Promise<void> {
  await setDoc(
    doc(db, 'admin', 'settings'),
    {
      ...config,
      updatedBy: adminUid,
      updatedAt: serverTimestamp(),
    },
    { merge: true },
  );
}
