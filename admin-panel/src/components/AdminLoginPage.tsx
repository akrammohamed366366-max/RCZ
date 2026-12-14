import { useState, type FormEvent } from 'react';
import { Lock, LogIn, Mail, ShieldCheck, AlertCircle } from 'lucide-react';

interface AdminLoginPageProps {
  onGoogleLogin: () => Promise<void>;
  onEmailLogin: (email: string, password: string) => Promise<void>;
  errorMessage: string | null;
  isLoading: boolean;
  configMissing?: boolean;
}

export function AdminLoginPage({
  onGoogleLogin,
  onEmailLogin,
  errorMessage,
  isLoading,
  configMissing = false,
}: AdminLoginPageProps) {
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!email.trim() || !password) return;
    await onEmailLogin(email.trim(), password);
  };

  return (
    <div
      dir="rtl"
      className="min-h-screen bg-[#F8F9FC] dark:bg-[#0F0F14] flex items-center justify-center p-6"
    >
      <div className="w-full max-w-md rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151] p-8 shadow-2xl">
        <div className="flex items-center gap-3 mb-6">
          <div className="h-12 w-12 rounded-xl bg-[#4E8EF7]/15 text-[#4E8EF7] flex items-center justify-center shrink-0">
            <ShieldCheck className="h-6 w-6" />
          </div>
          <div>
            <h1 className="text-xl font-bold text-[#4E8EF7]" dir="ltr">
              RCZ Admin Panel
            </h1>
            <p className="text-xs text-[#9CA3AF]">بوابة الإدارة والمراجعة الحصرية</p>
          </div>
        </div>

        {configMissing && (
          <div className="mb-5 rounded-xl border border-[#EAB308]/50 bg-[#EAB308]/10 p-4 text-xs leading-relaxed text-[#EAB308]">
            <p className="font-semibold mb-1">إعداد Firebase Web SDK غير مكتمل</p>
            <p>
              يرجى تعبئة <code className="font-mono">VITE_FIREBASE_API_KEY</code> و{' '}
              <code className="font-mono">VITE_FIREBASE_APP_ID</code> داخل ملف{' '}
              <code className="font-mono">.env</code> ثم إعادة تشغيل لوحة التحكم.
            </p>
          </div>
        )}

        {errorMessage && (
          <div className="mb-5 flex items-start gap-2.5 rounded-xl border border-[#EF4444]/40 bg-[#EF4444]/10 p-3.5 text-xs text-[#EF4444]">
            <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
            <span>{errorMessage}</span>
          </div>
        )}

        <button
          type="button"
          disabled={isLoading || configMissing}
          onClick={onGoogleLogin}
          className="w-full flex items-center justify-center gap-2.5 rounded-xl bg-[#4E8EF7] px-4 py-3 text-sm font-semibold text-white hover:bg-[#3B7CE8] disabled:opacity-50 transition-colors"
        >
          <LogIn className="h-4 w-4" />
          <span>{isLoading ? 'جاري التحقق من الصلاحيات...' : 'تسجيل الدخول بحساب Google'}</span>
        </button>

        <div className="my-5 flex items-center gap-3">
          <div className="h-px flex-1 bg-gray-200 dark:bg-[#374151]" />
          <span className="text-xs text-[#9CA3AF]">أو بالبريد الإداري</span>
          <div className="h-px flex-1 bg-gray-200 dark:bg-[#374151]" />
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div>
            <label className="block text-xs font-medium text-[#9CA3AF] mb-1.5">
              البريد الإلكتروني
            </label>
            <div className="relative">
              <Mail className="h-4 w-4 text-[#9CA3AF] absolute right-3 top-1/2 -translate-y-1/2" />
              <input
                type="email"
                dir="ltr"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="admin@rcz.edu"
                className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] pr-10 pl-3 py-2.5 text-sm text-[#111827] dark:text-white focus:outline-none focus:border-[#4E8EF7]"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-[#9CA3AF] mb-1.5">
              كلمة المرور
            </label>
            <div className="relative">
              <Lock className="h-4 w-4 text-[#9CA3AF] absolute right-3 top-1/2 -translate-y-1/2" />
              <input
                type="password"
                dir="ltr"
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] pr-10 pl-3 py-2.5 text-sm text-[#111827] dark:text-white focus:outline-none focus:border-[#4E8EF7]"
              />
            </div>
          </div>

          <button
            type="submit"
            disabled={isLoading || configMissing}
            className="w-full rounded-xl border border-[#374151] bg-transparent py-2.5 text-sm font-medium text-[#111827] dark:text-white hover:border-[#4E8EF7] disabled:opacity-50 transition-colors"
          >
            دخول بالبريد الإلكتروني
          </button>
        </form>
      </div>
    </div>
  );
}
