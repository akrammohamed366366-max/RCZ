import {
  collection,
  doc,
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
import type {
  AdminLogRecord,
  AdminNotificationRecord,
  AdminReportRecord,
  AdminSettingsConfig,
  MarketplaceItem,
  OrderRecord,
  UserRecord,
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
          title: String(data.title ?? 'محتوى بدون عنوان'),
          subject: String(data.subject ?? 'عام'),
          description: String(data.description ?? ''),
          moreDescription: typeof data.moreDescription === 'string' ? data.moreDescription : undefined,
          price: Number(data.price ?? 0),
          sellerId: String(data.sellerId ?? ''),
          sellerName: String(data.sellerName ?? data.sellerShortName ?? 'بائع RCZ'),
          sellerAvatar: typeof data.sellerAvatar === 'string' ? data.sellerAvatar : undefined,
          sellerBadge: typeof data.sellerBadge === 'string' ? data.sellerBadge : 'NEW',
          coverUrl: String(data.coverUrl ?? ''),
          fileUrl: String(data.fileUrl ?? ''),
          status,
          rejectionReason: typeof data.rejectionReason === 'string' ? data.rejectionReason : null,
          salesCount: Number(data.salesCount ?? 0),
          rating: Number(data.rating ?? 5),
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
          return {
            uid: d.id,
            name: String(data.name ?? 'مستخدم RCZ'),
            email: String(data.email ?? ''),
            plan,
            role,
            coins: Number(data.coins ?? 0),
            avatarUrl: typeof data.avatarUrl === 'string' ? data.avatarUrl : undefined,
            sellerSalesCount: Number(data.sellerSalesCount ?? 0),
            sellerEarningsEgp: Number(data.sellerEarningsEgp ?? 0),
            createdAtMillis: toMillis(data.createdAt),
          };
        })
        .sort((a, b) => b.createdAtMillis - a.createdAtMillis);
      onData(users);
    },
    (err) => onError(err),
  );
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
