import { useEffect, useMemo, useState } from 'react';
import {
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signInWithPopup,
  signOut,
  type User,
} from 'firebase/auth';
import { doc, getDoc } from 'firebase/firestore';
import { AdminLoginPage } from './components/AdminLoginPage';
import { Forbidden403Page } from './components/Forbidden403Page';
import { Sidebar } from './components/Sidebar';
import { Header } from './components/Header';
import { DashboardStatsRow } from './components/DashboardStatsRow';
import { ReviewQueueSection } from './components/ReviewQueueSection';
import { ReviewModal } from './components/ReviewModal';
import { RejectModal } from './components/RejectModal';
import {
  AdminSettingsView,
  DashboardOverview,
  PublishedContentView,
  ReportsView,
  UsersDirectoryView,
} from './components/AdminSubViews';
import {
  approveMarketplaceItem,
  getStartOfTodayMillis,
  markAdminNotificationRead,
  rejectMarketplaceItem,
  resolveAdminReport,
  saveAdminSettings,
  subscribeAdminLogs,
  subscribeAdminNotifications,
  subscribeAdminReports,
  subscribeAdminSettings,
  subscribeMarketplaceItems,
  subscribeOrders,
  subscribePendingQueueCount,
  subscribeUsers,
  toggleProductFeatured,
} from './lib/adminService';
import {
  initFirebaseHandles,
  resolveFirebaseConfig,
  type FirebaseHandles,
} from './lib/firebase';
import type {
  AdminLogRecord,
  AdminNotificationRecord,
  AdminReportRecord,
  AdminSettingsConfig,
  MarketplaceItem,
  NavTabId,
  OrderRecord,
  RejectionReasonOption,
  UserRecord,
} from './types/admin';

type AuthCheckState =
  | { status: 'loading' }
  | { status: 'config_missing' }
  | { status: 'unauthenticated' }
  | { status: 'forbidden'; user: User; roleFound: string }
  | { status: 'authorized'; user: User; adminName: string };

export function App() {
  const [handles, setHandles] = useState<FirebaseHandles | null>(null);
  const [authState, setAuthState] = useState<AuthCheckState>({ status: 'loading' });
  const [authError, setAuthError] = useState<string | null>(null);
  const [authBusy, setAuthBusy] = useState(false);

  const [isDark, setIsDark] = useState(true);
  const [activeTab, setActiveTab] = useState<NavTabId>('review_queue');
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);

  // Live Firestore collections
  const [marketplaceItems, setMarketplaceItems] = useState<MarketplaceItem[]>([]);
  const [livePendingCount, setLivePendingCount] = useState(0);
  const [orders, setOrders] = useState<OrderRecord[]>([]);
  const [users, setUsers] = useState<UserRecord[]>([]);
  const [reports, setReports] = useState<AdminReportRecord[]>([]);
  const [logs, setLogs] = useState<AdminLogRecord[]>([]);
  const [notifications, setNotifications] = useState<AdminNotificationRecord[]>([]);
  const [settings, setSettings] = useState<AdminSettingsConfig>({
    commissionPercent: 13,
    plagiarismWarningThreshold: 25,
    autoScanContactInfo: true,
    requireManualPdfReview: true,
  });

  // Modal & action state
  const [reviewItem, setReviewItem] = useState<MarketplaceItem | null>(null);
  const [rejectItem, setRejectItem] = useState<MarketplaceItem | null>(null);
  const [busyItemId, setBusyItemId] = useState<string | null>(null);
  const [toast, setToast] = useState<{ text: string; tone: 'success' | 'error' | 'info' } | null>(null);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', isDark);
  }, [isDark]);

  const showToast = (text: string, tone: 'success' | 'error' | 'info' = 'info') => {
    setToast({ text, tone });
    window.setTimeout(() => setToast(null), 3200);
  };

  // 1. Resolve Firebase config + check Firebase Auth on load + verify users/{uid}/role == "admin"
  useEffect(() => {
    let unsubAuth: (() => void) | undefined;
    let active = true;

    resolveFirebaseConfig().then((cfg) => {
      if (!active) return;
      if (!cfg) {
        setAuthState({ status: 'config_missing' });
        return;
      }

      const firebaseHandles = initFirebaseHandles(cfg);
      setHandles(firebaseHandles);

      unsubAuth = onAuthStateChanged(firebaseHandles.auth, async (user) => {
        if (!active) return;
        if (!user) {
          if (window.location.pathname === '/403') {
            window.history.replaceState(null, '', '/');
          }
          setAuthState({ status: 'unauthenticated' });
          return;
        }

        setAuthState({ status: 'loading' });
        try {
          const userSnap = await getDoc(doc(firebaseHandles.db, 'users', user.uid));
          const role = userSnap.exists() ? String(userSnap.data()?.role ?? 'user') : 'none';
          if (role !== 'admin') {
            if (window.location.pathname !== '/403') {
              window.history.replaceState(null, '', '/403');
            }
            setAuthState({ status: 'forbidden', user, roleFound: role });
            return;
          }

          if (window.location.pathname === '/403') {
            window.history.replaceState(null, '', '/');
          }
          const adminName = String(
            userSnap.data()?.name || user.displayName || user.email || 'مشرف RCZ',
          );
          setAuthState({ status: 'authorized', user, adminName });
        } catch (err) {
          if (window.location.pathname !== '/403') {
            window.history.replaceState(null, '', '/403');
          }
          setAuthState({ status: 'forbidden', user, roleFound: 'unverified' });
          console.error('Failed to verify admin role:', err);
        }
      });
    });

    return () => {
      active = false;
      unsubAuth?.();
    };
  }, []);

  // 2. Real-time Firestore onSnapshot listeners once authorized as admin
  useEffect(() => {
    if (authState.status !== 'authorized' || !handles) return;

    const handleSnapError = (label: string) => (err: Error) => {
      console.warn(`Firestore listener (${label}):`, err.message);
    };

    const unsubs = [
      subscribeMarketplaceItems(handles.db, setMarketplaceItems, handleSnapError('marketplace')),
      subscribePendingQueueCount(handles.db, setLivePendingCount, handleSnapError('pendingCount')),
      subscribeOrders(handles.db, setOrders, handleSnapError('orders')),
      subscribeUsers(handles.db, setUsers, handleSnapError('users')),
      subscribeAdminReports(handles.db, setReports, handleSnapError('reports')),
      subscribeAdminLogs(handles.db, setLogs, handleSnapError('logs')),
      subscribeAdminNotifications(handles.db, setNotifications, handleSnapError('notifications')),
      subscribeAdminSettings(handles.db, setSettings),
    ];

    return () => {
      unsubs.forEach((fn) => fn());
    };
  }, [authState.status, handles]);

  // Real-time today's stats computed from Firestore snapshots
  const dashboardStats = useMemo(() => {
    const startOfToday = getStartOfTodayMillis();
    const todayOrders = orders.filter((o) => o.createdAtMillis >= startOfToday);
    const todaySalesEgp = todayOrders.reduce((acc, o) => acc + (Number.isFinite(o.amount) ? o.amount : 0), 0);
    const todayCommissionEgp = Math.round(todaySalesEgp * 0.13 * 100) / 100;
    const newUsersToday = users.filter((u) => u.createdAtMillis >= startOfToday).length;
    return {
      todaySalesEgp,
      todayCommissionEgp,
      pendingCount: livePendingCount,
      newUsersToday,
    };
  }, [orders, users, livePendingCount]);

  const openReportsCount = useMemo(
    () => reports.filter((r) => !r.status || r.status === 'open').length,
    [reports],
  );

  const pendingItems = useMemo(
    () => marketplaceItems.filter((i) => i.status === 'pending'),
    [marketplaceItems],
  );

  // Auth handlers
  const handleGoogleLogin = async () => {
    if (!handles) return;
    setAuthError(null);
    setAuthBusy(true);
    try {
      await signInWithPopup(handles.auth, handles.googleProvider);
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : 'تعذر تسجيل الدخول عبر Google.');
    } finally {
      setAuthBusy(false);
    }
  };

  const handleEmailLogin = async (email: string, password: string) => {
    if (!handles) return;
    setAuthError(null);
    setAuthBusy(true);
    try {
      await signInWithEmailAndPassword(handles.auth, email, password);
    } catch (err) {
      setAuthError(err instanceof Error ? err.message : 'بيانات الدخول غير صحيحة.');
    } finally {
      setAuthBusy(false);
    }
  };

  const handleLogout = async () => {
    if (!handles) return;
    await signOut(handles.auth);
  };

  // Moderation handlers
  const handleApprove = async (item: MarketplaceItem) => {
    if (!handles || authState.status !== 'authorized') return;
    setBusyItemId(item.id);
    try {
      await approveMarketplaceItem(handles.db, item, authState.user.uid);
      if (reviewItem?.id === item.id) setReviewItem(null);
      showToast(`تم قبول «${item.title}» ونشره في المتجر`, 'success');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر قبول المحتوى', 'error');
    } finally {
      setBusyItemId(null);
    }
  };

  const handleConfirmReject = async (
    item: MarketplaceItem,
    reason: RejectionReasonOption,
    details: string,
  ) => {
    if (!handles || authState.status !== 'authorized') return;
    setBusyItemId(item.id);
    try {
      await rejectMarketplaceItem(handles.db, item, reason, details, authState.user.uid);
      setRejectItem(null);
      if (reviewItem?.id === item.id) setReviewItem(null);
      showToast(`تم رفض «${item.title}» وإرسال إشعار للبائع`, 'info');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر رفض المحتوى', 'error');
    } finally {
      setBusyItemId(null);
    }
  };

  const handleToggleFeatured = async (item: MarketplaceItem) => {
    if (!handles) return;
    setBusyItemId(item.id);
    try {
      await toggleProductFeatured(handles.db, item);
      showToast(item.featured ? 'تمت إزالة التمييز' : 'تم تمييز المحتوى', 'success');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر تحديث الحالة', 'error');
    } finally {
      setBusyItemId(null);
    }
  };

  const handleResolveReport = async (id: string, status: 'resolved' | 'dismissed') => {
    if (!handles || authState.status !== 'authorized') return;
    try {
      await resolveAdminReport(handles.db, id, status, authState.user.uid);
      showToast(status === 'resolved' ? 'تمت معالجة البلاغ' : 'تم تجاهل البلاغ', 'success');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر تحديث البلاغ', 'error');
    }
  };

  const handleSaveSettings = async (next: AdminSettingsConfig) => {
    if (!handles || authState.status !== 'authorized') return;
    try {
      await saveAdminSettings(handles.db, next, authState.user.uid);
      showToast('تم حفظ إعدادات المنصة', 'success');
    } catch (err) {
      showToast(err instanceof Error ? err.message : 'تعذر حفظ الإعدادات', 'error');
    }
  };

  if (authState.status === 'loading') {
    return (
      <div
        dir="rtl"
        className="min-h-screen bg-[#0F0F14] flex flex-col items-center justify-center gap-3 text-white"
      >
        <div className="h-10 w-10 rounded-full border-4 border-[#4E8EF7]/30 border-t-[#4E8EF7] animate-spin" />
        <p className="text-sm text-[#9CA3AF]">جاري التحقق من جلسة الإدارة والصلاحيات...</p>
      </div>
    );
  }

  if (authState.status === 'config_missing') {
    return (
      <AdminLoginPage
        onGoogleLogin={handleGoogleLogin}
        onEmailLogin={handleEmailLogin}
        errorMessage={authError}
        isLoading={authBusy}
        configMissing
      />
    );
  }

  if (authState.status === 'unauthenticated') {
    return (
      <AdminLoginPage
        onGoogleLogin={handleGoogleLogin}
        onEmailLogin={handleEmailLogin}
        errorMessage={authError}
        isLoading={authBusy}
      />
    );
  }

  if (authState.status === 'forbidden') {
    return (
      <Forbidden403Page
        email={authState.user.email}
        uid={authState.user.uid}
        roleFound={authState.roleFound}
        onSignOut={handleLogout}
      />
    );
  }

  return (
    <div className="min-h-screen bg-[#F8F9FC] dark:bg-[#0F0F14] text-[#111827] dark:text-white">
      <Sidebar
        activeTab={activeTab}
        onSelectTab={setActiveTab}
        pendingCount={dashboardStats.pendingCount}
        openReportsCount={openReportsCount}
        mobileOpen={mobileMenuOpen}
        onCloseMobile={() => setMobileMenuOpen(false)}
      />

      <Header
        adminName={authState.adminName}
        adminEmail={authState.user.email || ''}
        isDark={isDark}
        onToggleTheme={() => setIsDark((d) => !d)}
        onLogout={handleLogout}
        onOpenMobileMenu={() => setMobileMenuOpen(true)}
        notifications={notifications}
        onMarkNotificationRead={(id) => {
          if (handles) {
            markAdminNotificationRead(handles.db, id).catch(() => undefined);
          }
        }}
        onOpenReviewQueue={() => setActiveTab('review_queue')}
      />

      {/* Scrollable Main Content */}
      <main
        dir="rtl"
        className="pt-20 pb-12 px-4 sm:px-6 lg:pl-[264px] min-h-screen space-y-6"
      >
        <DashboardStatsRow
          todaySalesEgp={dashboardStats.todaySalesEgp}
          todayCommissionEgp={dashboardStats.todayCommissionEgp}
          pendingCount={dashboardStats.pendingCount}
          newUsersToday={dashboardStats.newUsersToday}
        />

        {activeTab === 'dashboard' && (
          <DashboardOverview
            orders={orders}
            logs={logs}
            pendingItems={pendingItems}
            onOpenReviewQueue={() => setActiveTab('review_queue')}
            onPreviewItem={(item) => setReviewItem(item)}
          />
        )}

        {activeTab === 'review_queue' && (
          <ReviewQueueSection
            items={marketplaceItems}
            pendingCount={dashboardStats.pendingCount}
            busyItemId={busyItemId}
            onPreview={(item) => setReviewItem(item)}
            onApprove={handleApprove}
            onReject={(item) => setRejectItem(item)}
          />
        )}

        {activeTab === 'published' && (
          <PublishedContentView
            items={marketplaceItems}
            busyItemId={busyItemId}
            onPreview={(item) => setReviewItem(item)}
            onToggleFeatured={handleToggleFeatured}
            onReject={(item) => setRejectItem(item)}
          />
        )}

        {activeTab === 'reports' && (
          <ReportsView reports={reports} onResolve={handleResolveReport} />
        )}

        {activeTab === 'users' && <UsersDirectoryView users={users} />}

        {activeTab === 'settings' && (
          <AdminSettingsView settings={settings} onSave={handleSaveSettings} />
        )}
      </main>

      <ReviewModal
        item={reviewItem}
        isBusy={Boolean(reviewItem && busyItemId === reviewItem.id)}
        plagiarismThreshold={settings.plagiarismWarningThreshold}
        onClose={() => setReviewItem(null)}
        onApprove={handleApprove}
        onRejectWithReason={(item) => setRejectItem(item)}
      />

      <RejectModal
        item={rejectItem}
        isSubmitting={Boolean(rejectItem && busyItemId === rejectItem.id)}
        onClose={() => setRejectItem(null)}
        onConfirmReject={handleConfirmReject}
      />

      {toast && (
        <div
          dir="rtl"
          role="status"
          className={`fixed bottom-5 right-5 z-[70] rounded-xl px-4 py-3 text-sm font-semibold shadow-2xl border ${
            toast.tone === 'success'
              ? 'bg-[#161822] text-[#22C55E] border-[#22C55E]/40'
              : toast.tone === 'error'
                ? 'bg-[#161822] text-[#EF4444] border-[#EF4444]/40'
                : 'bg-[#161822] text-[#4E8EF7] border-[#4E8EF7]/40'
          }`}
        >
          {toast.text}
        </div>
      )}
    </div>
  );
}

export default App;
