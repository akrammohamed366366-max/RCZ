import { useState } from 'react';
import { Bell, LogOut, Menu, Moon, Sun, ShieldCheck } from 'lucide-react';
import type { AdminNotificationRecord } from '../types/admin';
import { formatDateTimeAr } from '../lib/adminService';

interface HeaderProps {
  adminName: string;
  adminEmail: string;
  isDark: boolean;
  onToggleTheme: () => void;
  onLogout: () => void;
  onOpenMobileMenu: () => void;
  notifications: AdminNotificationRecord[];
  onMarkNotificationRead: (id: string) => void;
  onOpenReviewQueue: () => void;
}

export function Header({
  adminName,
  adminEmail,
  isDark,
  onToggleTheme,
  onLogout,
  onOpenMobileMenu,
  notifications,
  onMarkNotificationRead,
  onOpenReviewQueue,
}: HeaderProps) {
  const [notifOpen, setNotifOpen] = useState(false);
  const unreadCount = notifications.filter((n) => !n.read).length;

  return (
    <header
      dir="ltr"
      className="fixed top-0 right-0 left-0 lg:left-[240px] z-20 h-16 bg-white/95 dark:bg-[#0F0F14]/95 backdrop-blur border-b border-gray-200 dark:border-[#374151]/70 px-4 sm:px-6 flex items-center justify-between gap-4"
    >
      {/* Left: RCZ Admin Panel bold #4E8EF7 */}
      <div className="flex items-center gap-3">
        <button
          type="button"
          onClick={onOpenMobileMenu}
          aria-label="فتح القائمة"
          className="lg:hidden rounded-lg p-2 text-[#9CA3AF] hover:bg-gray-100 dark:hover:bg-[#161822]"
        >
          <Menu className="h-5 w-5" />
        </button>
        <span className="text-lg sm:text-xl font-bold tracking-tight text-[#4E8EF7]">
          RCZ Admin Panel
        </span>
      </div>

      {/* Right: admin username + notifications + theme + logout */}
      <div className="flex items-center gap-2 sm:gap-3">
        <div className="relative">
          <button
            type="button"
            onClick={() => setNotifOpen((prev) => !prev)}
            aria-label="إشعارات المراجعة"
            className="relative h-9 w-9 rounded-xl bg-[#F8F9FC] dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/80 flex items-center justify-center text-[#6B7280] dark:text-[#9CA3AF] hover:text-[#4E8EF7] transition-colors"
          >
            <Bell className="h-4 w-4" />
            {unreadCount > 0 && (
              <span className="absolute -top-1 -right-1 h-4 min-w-[16px] px-1 rounded-full bg-[#F97316] text-[10px] font-bold text-white flex items-center justify-center">
                {unreadCount}
              </span>
            )}
          </button>

          {notifOpen && (
            <div
              dir="rtl"
              className="absolute right-0 mt-2 w-80 max-w-[90vw] rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151] shadow-2xl overflow-hidden z-50"
            >
              <div className="px-4 py-3 border-b border-gray-200 dark:border-[#374151]/70 flex items-center justify-between">
                <span className="text-sm font-bold text-[#111827] dark:text-white">
                  إشعارات الإدارة
                </span>
                <span className="text-xs text-[#9CA3AF]">{unreadCount} غير مقروء</span>
              </div>
              <div className="max-h-72 overflow-y-auto divide-y divide-gray-100 dark:divide-[#374151]/40">
                {notifications.length === 0 ? (
                  <div className="p-5 text-center text-xs text-[#9CA3AF]">
                    لا توجد إشعارات حالياً
                  </div>
                ) : (
                  notifications.map((n) => (
                    <button
                      key={n.id}
                      type="button"
                      onClick={() => {
                        if (!n.read) onMarkNotificationRead(n.id);
                        setNotifOpen(false);
                        onOpenReviewQueue();
                      }}
                      className={`w-full text-right px-4 py-3 hover:bg-[#F8F9FC] dark:hover:bg-[#0F0F14] transition-colors ${
                        !n.read ? 'bg-[#4E8EF7]/5' : ''
                      }`}
                    >
                      <div className="flex items-center justify-between gap-2">
                        <span className="text-xs font-semibold text-[#111827] dark:text-white">
                          {n.title}
                        </span>
                        {!n.read && <span className="h-2 w-2 rounded-full bg-[#4E8EF7]" />}
                      </div>
                      <p className="mt-1 text-xs text-[#9CA3AF] line-clamp-2">{n.body}</p>
                      <span className="mt-1 block text-[10px] text-[#9CA3AF]">
                        {formatDateTimeAr(n.createdAtMillis)}
                      </span>
                    </button>
                  ))
                )}
              </div>
            </div>
          )}
        </div>

        <button
          type="button"
          onClick={onToggleTheme}
          aria-label="تبديل المظهر"
          className="h-9 w-9 rounded-xl bg-[#F8F9FC] dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/80 flex items-center justify-center text-[#6B7280] dark:text-[#9CA3AF] hover:text-[#4E8EF7] transition-colors"
        >
          {isDark ? <Sun className="h-4 w-4" /> : <Moon className="h-4 w-4" />}
        </button>

        <div
          dir="rtl"
          className="hidden sm:flex items-center gap-2 rounded-xl bg-[#F8F9FC] dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/80 px-3 py-1.5"
        >
          <ShieldCheck className="h-4 w-4 text-[#4E8EF7]" />
          <div className="leading-tight">
            <div className="text-xs font-semibold text-[#111827] dark:text-white">
              {adminName}
            </div>
            {adminEmail && (
              <div className="text-[10px] text-[#9CA3AF]" dir="ltr">
                {adminEmail}
              </div>
            )}
          </div>
        </div>

        <button
          type="button"
          onClick={onLogout}
          dir="rtl"
          className="inline-flex items-center gap-1.5 rounded-xl border border-[#EF4444]/40 px-3 py-1.5 text-xs font-semibold text-[#EF4444] hover:bg-[#EF4444]/10 transition-colors"
        >
          <LogOut className="h-3.5 w-3.5" />
          <span>تسجيل الخروج</span>
        </button>
      </div>
    </header>
  );
}
