import { LogOut, ShieldAlert } from 'lucide-react';

interface Forbidden403PageProps {
  email?: string | null;
  uid?: string | null;
  roleFound?: string | null;
  onSignOut: () => void;
}

export function Forbidden403Page({
  email,
  uid,
  roleFound,
  onSignOut,
}: Forbidden403PageProps) {
  return (
    <div
      dir="rtl"
      className="min-h-screen bg-[#F8F9FC] dark:bg-[#0F0F14] flex items-center justify-center p-6"
    >
      <div className="w-full max-w-md rounded-2xl bg-white dark:bg-[#161822] border border-[#EF4444]/40 p-8 text-center shadow-2xl">
        <div className="mx-auto mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-[#EF4444]/15 text-[#EF4444]">
          <ShieldAlert className="h-8 w-8" />
        </div>
        <span className="inline-block rounded-full bg-[#EF4444]/15 px-3 py-1 text-xs font-semibold text-[#EF4444]">
          403 Forbidden
        </span>
        <h1 className="mt-3 text-2xl font-bold text-[#111827] dark:text-white">
          غير مصرح لك بدخول لوحة الإدارة
        </h1>
        <p className="mt-2 text-sm leading-relaxed text-[#6B7280] dark:text-[#9CA3AF]">
          هذه البوابة مخصصة لمشرفي RCZ فقط. تم التحقق من صلاحيات حسابك في Firestore
          ولم يُعثر على دور <code className="font-mono text-[#4E8EF7]">admin</code>.
        </p>

        {(email || uid) && (
          <div className="mt-5 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] p-4 text-right text-xs space-y-1.5">
            {email && (
              <div className="flex items-center justify-between gap-2">
                <span className="text-[#9CA3AF]">البريد الإلكتروني:</span>
                <span className="font-medium text-[#111827] dark:text-white" dir="ltr">
                  {email}
                </span>
              </div>
            )}
            {uid && (
              <div className="flex items-center justify-between gap-2">
                <span className="text-[#9CA3AF]">UID:</span>
                <span className="font-mono text-[#111827] dark:text-white truncate max-w-[200px]" dir="ltr">
                  {uid}
                </span>
              </div>
            )}
            <div className="flex items-center justify-between gap-2">
              <span className="text-[#9CA3AF]">الدور الحالي:</span>
              <span className="font-mono text-[#EF4444]">{roleFound || 'user'}</span>
            </div>
          </div>
        )}

        <button
          type="button"
          onClick={onSignOut}
          className="mt-6 w-full inline-flex items-center justify-center gap-2 rounded-xl bg-[#EF4444] px-4 py-3 text-sm font-semibold text-white hover:bg-[#DC2626] transition-colors"
        >
          <LogOut className="h-4 w-4" />
          <span>تسجيل الخروج والتبديل لحساب آخر</span>
        </button>
      </div>
    </div>
  );
}
