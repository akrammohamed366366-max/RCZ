import {
  CheckCircle2,
  ClipboardCheck,
  CreditCard,
  Flag,
  Layers,
  LayoutDashboard,
  Settings,
  Shield,
  Sliders,
  Trophy,
  Users,
  X,
} from 'lucide-react';
import type { NavTabId } from '../types/admin';

interface SidebarProps {
  activeTab: NavTabId;
  onSelectTab: (tab: NavTabId) => void;
  pendingCount: number;
  openReportsCount: number;
  pendingWithdrawalsCount: number;
  mobileOpen: boolean;
  onCloseMobile: () => void;
}

interface NavItemConfig {
  id: NavTabId;
  label: string;
  icon: typeof LayoutDashboard;
  badgeCount?: number;
  badgeColor?: string;
}

export function Sidebar({
  activeTab,
  onSelectTab,
  pendingCount,
  openReportsCount,
  pendingWithdrawalsCount,
  mobileOpen,
  onCloseMobile,
}: SidebarProps) {
  const items: NavItemConfig[] = [
    { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
    {
      id: 'review_queue',
      label: 'طلبات المراجعة',
      icon: ClipboardCheck,
      badgeCount: pendingCount,
      badgeColor: 'bg-[#F97316] text-white',
    },
    { id: 'published', label: 'المحتوى المنشور', icon: CheckCircle2 },
    { id: 'app_control', label: 'التحكم بالتطبيق', icon: Sliders },
    { id: 'cards', label: 'كروت التطبيق', icon: Layers },
    {
      id: 'withdrawals',
      label: 'طلبات السحب',
      icon: CreditCard,
      badgeCount: pendingWithdrawalsCount,
      badgeColor: 'bg-[#F97316] text-white',
    },
    { id: 'competitions', label: 'المسابقات', icon: Trophy },
    {
      id: 'reports',
      label: 'البلاغات',
      icon: Flag,
      badgeCount: openReportsCount,
      badgeColor: 'bg-[#EF4444] text-white',
    },
    { id: 'users', label: 'المستخدمون', icon: Users },
    { id: 'settings', label: 'إعدادات المراجعة', icon: Settings },
  ];

  const content = (
    <aside className="flex h-full w-[240px] flex-col justify-between bg-white dark:bg-[#161822] border-r border-gray-200 dark:border-[#374151]/70 p-4 overflow-y-auto">
      <div>
        <div className="flex items-center justify-between px-2 pt-1 pb-6">
          <div className="flex items-center gap-2.5" dir="rtl">
            <div className="h-9 w-9 rounded-xl bg-[#4E8EF7] text-white flex items-center justify-center shrink-0">
              <Shield className="h-5 w-5" />
            </div>
            <div>
              <div className="text-sm font-bold text-[#111827] dark:text-white">لوحة المشرف</div>
              <div className="text-[11px] text-[#9CA3AF]">RCZ Control Center</div>
            </div>
          </div>
          <button
            type="button"
            onClick={onCloseMobile}
            aria-label="إغلاق القائمة"
            className="lg:hidden rounded-lg p-1.5 text-[#9CA3AF] hover:bg-gray-100 dark:hover:bg-[#0F0F14]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <nav dir="rtl" aria-label="القائمة الرئيسية" className="space-y-1">
          {items.map((item) => {
            const Icon = item.icon;
            const isActive = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  onSelectTab(item.id);
                  onCloseMobile();
                }}
                className={`w-full flex items-center justify-between gap-2 rounded-xl px-3.5 py-2.5 text-sm font-medium transition-colors ${
                  isActive
                    ? 'bg-[#4E8EF7] text-white shadow-sm'
                    : 'text-[#9CA3AF] hover:bg-gray-100 dark:hover:bg-[#0F0F14] hover:text-[#111827] dark:hover:text-white'
                }`}
              >
                <span className="flex items-center gap-2.5">
                  <Icon className="h-4 w-4 shrink-0" />
                  <span>{item.label}</span>
                </span>
                {typeof item.badgeCount === 'number' && item.badgeCount > 0 && (
                  <span
                    className={`rounded-full px-2 py-0.5 text-[11px] font-bold tabular-nums ${
                      isActive ? 'bg-white/20 text-white' : item.badgeColor
                    }`}
                  >
                    {item.badgeCount}
                  </span>
                )}
              </button>
            );
          })}
        </nav>
      </div>

      <div
        dir="rtl"
        className="mt-4 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151]/60 p-3 text-xs text-[#9CA3AF]"
      >
        <div className="flex items-center justify-between">
          <span>حالة الاتصال</span>
          <span className="inline-flex items-center gap-1.5 text-[#22C55E] font-medium">
            <span className="h-2 w-2 rounded-full bg-[#22C55E] animate-pulse" />
            مباشر
          </span>
        </div>
      </div>
    </aside>
  );

  return (
    <>
      <div className="hidden lg:block fixed top-0 left-0 bottom-0 z-30 w-[240px]">
        {content}
      </div>
      {mobileOpen && (
        <div className="lg:hidden fixed inset-0 z-40 flex">
          <div className="relative z-50 h-full">{content}</div>
          <div
            className="flex-1 bg-black/60 backdrop-blur-xs"
            onClick={onCloseMobile}
          />
        </div>
      )}
    </>
  );
}
