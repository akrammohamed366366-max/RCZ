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
  AppControlView,
  CompetitionsControlView,
  StarterCardsControlView,
  WithdrawalsControlView,
} from './components/AppControlViews';
import {
  DEFAULT_APP_GLOBAL_CONFIG,
  adminUpdateUser,
  approveMarketplaceItem,
  createCompetition,
  deleteMarketplaceProduct,
  deleteStarterCard,
  deleteTournament,
  getStartOfTodayMillis,
  markAdminNotificationRead,
  moderateWithdrawal,
  rejectMarketplaceItem,
  resolveAdminReport,
  resolveBugReport,
  saveAdminSettings,
  saveAppConfig,
  saveStarterCard,
  subscribeAdminLogs,
  subscribeAdminNotifications,
  subscribeAdminReports,
  subscribeAdminSettings,
  subscribeAppConfig,
  subscribeBugReports,
  subscribeMarketplaceItems,
  subscribeOrders,
  subscribePendingQueueCount,
  subscribeStarterCards,
  subscribeTournaments,
  subscribeUsers,
  subscribeWithdrawals,
  toggleProductFeatured,
  updateMarketplaceProduct,
  uploadBrandImage,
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
  AppGlobalConfig,
  BugReportRecord,
  MarketplaceItem,
  NavTabId,
  OrderRecord,
  RejectionReasonOption,
  StarterCardRecord,
  TournamentRecord,
  UserRecord,
  WithdrawalRecord,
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
  const [appConfig, setAppConfig] = useState<AppGlobalConfig>(DEFAULT_APP_GLOBAL_CONFIG);
  const [marketplaceItems, setMarketplaceItems] = useState<MarketplaceItem[]>([]);
  const [livePendingCount, setLivePendingCount] = useState(0);
  const [orders, setOrders] = useState<OrderRecord[]>([]);
  const [users, setUsers] = useState<UserRecord[]>([]);
  const [starterCards, setStarterCards] = useState<StarterCardRecord[]>([]);
  const [withdrawals, setWithdrawals] = useState<WithdrawalRecord[]>([]);
  const [tournaments, setTournaments] = useState<TournamentRecord[]>([]);
  const [bugReports, setBugReports] = useState<BugReportRecord[]>([]);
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
            userSnap.data()?.name || user.displayName || user.email || 'RCZ Admin',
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

  useEffect(() => {
    if (authState.status !== 'authorized' || !handles) return;

    const handleSnapError = (label: string) => (err: Error) => {
      console.warn(`Firestore listener (${label}):`, err.message);
    };

    const unsubs = [
      subscribeAppConfig(handles.db, setAppConfig, handleSnapError('appConfig')),
      subscribeMarketplaceItems(handles.db, setMarketplaceItems, handleSnapError('marketplace')),
      subscribePendingQueueCount(handles.db, setLivePendingCount, handleSnapError('pendingCount')),
      subscribeOrders(handles.db, setOrders, handleSnapError('orders')),
      subscribeUsers(handles.db, setUsers, handleSnapError('users')),
      subscribeStarterCards(handles.db, setStarterCards, handleSnapError('starterCards')),
      subscribeWithdrawals(handles.db, setWithdrawals, handleSnapError('withdrawals')),
      subscribeTournaments(handles.db, setTournaments, handleSnapError('tournaments')),
      subscribeBugReports(handles.db, setBugReports, handleSnapError('bugReports')),
      subscribeAdminReports(handles.db, setReports, handleSnapError('reports')),
      subscribeAdminLogs(handles.db, setLogs, handleSnapError('logs')),
      subscribeAdminNotifications(handles.db, setNotifications, handleSnapError('notifications')),
      subscribeAdminSettings(handles.db, setSettings),
    ];

    return () => {
      unsubs.forEach((fn) => fn());
    };
  }, [authState.status, handles]);

  const dashboardStats = useMemo(() => {
    const startOfToday = getStartOfTodayMillis();
    const todayOrders = orders.filter((o) => o.createdAtMillis >= startOfToday);
    const todaySalesEgp = todayOrders.reduce((acc, o) => acc + (Number.isFinite(o.amount) ? o.amount : 0), 0);
    const rate = appConfig.commissionPercent / 100;
    const todayCommissionEgp = todayOrders.reduce(
      (acc, o) => acc + (Number.isFinite(o.rczCommission) && o.rczCommission > 0 ? o.rczCommission : o.amount * rate),
      0,
    );
    const newUsersToday = users.filter((u) => u.createdAtMillis >= startOfToday).length;
    return {
      todaySalesEgp,
      todayCommissionEgp: Math.round(todayCommissionEgp * 100) / 100,
      pendingCount: livePendingCount,
      newUsersToday,
    };
  }, [orders, users, livePendingCount, appConfig.commissionPercent]);

  const openReportsCount = useMemo(
    () =>
      reports.filter((r) => !r.status || r.status === 'open').length +
      bugReports.filter((b) => b.status === 'open').length,
    [reports, bugReports],
  );

  const pendingWithdrawalsCount = useMemo(
    () => withdrawals.filter((w) => w.status === 'pending').length,
    [withdrawals],
  );

  const pendingItems = useMemo(
    () => marketplaceItems.filter((i) => i.status === 'pending'),
    [marketplaceItems],
  );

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

  const handleSaveSettings = async (next: AdminSettingsConfig) => {
    if (!handles || authState.status !== 'authorized') return;
    try {
      await saveAdminSettings(handles.db, next, authState.user.uid);
      showToast('تم حفظ إعدادات المراجعة', 'success');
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
        pendingWithdrawalsCount={pendingWithdrawalsCount}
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

      <main
        dir="rtl"
        className="pt-20 pb-12 px-4 sm:px-6 lg:pl-[264px] min-h-screen space-y-6"
      >
        <DashboardStatsRow
          todaySalesEgp={dashboardStats.todaySalesEgp}
          todayCommissionEgp={dashboardStats.todayCommissionEgp}
          commissionPercent={appConfig.commissionPercent}
          pendingCount={dashboardStats.pendingCount}
          newUsersToday={dashboardStats.newUsersToday}
        />

        {activeTab === 'dashboard' && (
          <DashboardOverview
            orders={orders}
            logs={logs}
            pendingItems={pendingItems}
            commissionPercent={appConfig.commissionPercent}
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

        {activeTab === 'published' && handles && (
          <PublishedContentView
            items={marketplaceItems}
            busyItemId={busyItemId}
            onPreview={(item) => setReviewItem(item)}
            onToggleFeatured={handleToggleFeatured}
            onEdit={async (id, updates) => {
              await updateMarketplaceProduct(handles.db, id, updates);
              showToast('تم تحديث المنتج', 'success');
            }}
            onDelete={async (id) => {
              await deleteMarketplaceProduct(handles.db, id);
              showToast('تم حذف المنتج', 'info');
            }}
            onReject={(item) => setRejectItem(item)}
          />
        )}

        {activeTab === 'app_control' && handles && (
          <AppControlView
            config={appConfig}
            onSave={async (next) => {
              await saveAppConfig(handles.db, next, authState.user.uid);
              showToast('تم حفظ وتعميم إعدادات التطبيق', 'success');
            }}
            onUploadImage={(file, folder) => uploadBrandImage(handles.storage, file, folder)}
          />
        )}

        {activeTab === 'cards' && handles && (
          <StarterCardsControlView
            cards={starterCards}
            onSaveCard={async (card) => {
              await saveStarterCard(handles.db, card);
              showToast('تم نشر الكارت في التطبيق', 'success');
            }}
            onDeleteCard={async (id) => {
              await deleteStarterCard(handles.db, id);
              showToast('تم حذف الكارت', 'info');
            }}
            onUploadImage={(file, folder) => uploadBrandImage(handles.storage, file, folder)}
          />
        )}

        {activeTab === 'withdrawals' && handles && (
          <WithdrawalsControlView
            withdrawals={withdrawals}
            onModerate={async (item, status) => {
              await moderateWithdrawal(handles.db, item, status, authState.user.uid);
              showToast(status === 'completed' ? 'تم اعتماد التحويل' : 'تم رفض الطلب وإرجاع الرصيد', 'success');
            }}
          />
        )}

        {activeTab === 'competitions' && handles && (
          <CompetitionsControlView
            tournaments={tournaments}
            onCreate={async (title, target, prizeCoins, isPrem, hrs) => {
              await createCompetition(handles.db, title, target, prizeCoins, isPrem, hrs);
              showToast('تم إنشاء المسابقة', 'success');
            }}
            onDelete={async (id) => {
              await deleteTournament(handles.db, id);
              showToast('تم حذف البطولة', 'info');
            }}
          />
        )}

        {activeTab === 'reports' && handles && (
          <ReportsView
            reports={reports}
            bugReports={bugReports}
            onResolve={async (id, status) => {
              await resolveAdminReport(handles.db, id, status, authState.user.uid);
              showToast(status === 'resolved' ? 'تمت معالجة البلاغ' : 'تم تجاهل البلاغ', 'success');
            }}
            onResolveBug={async (id) => {
              await resolveBugReport(handles.db, id);
              showToast('تم إغلاق بلاغ العطل', 'success');
            }}
          />
        )}

        {activeTab === 'users' && handles && (
          <UsersDirectoryView
            users={users}
            onUpdateUser={async (uid, updates) => {
              await adminUpdateUser(handles.db, uid, updates, authState.user.uid);
              showToast('تم تحديث بيانات المستخدم', 'success');
            }}
          />
        )}

        {activeTab === 'settings' && (
          <AdminSettingsView
            settings={settings}
            commissionPercent={appConfig.commissionPercent}
            onSave={handleSaveSettings}
          />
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
