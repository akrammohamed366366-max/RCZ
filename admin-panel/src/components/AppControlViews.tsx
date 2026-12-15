import { useEffect, useState, type FormEvent } from 'react';
import { ImagePlus, Plus, Trash2, Upload } from 'lucide-react';
import type {
  AppGlobalConfig,
  StarterCardRecord,
  TournamentRecord,
  WithdrawalRecord,
} from '../types/admin';
import { formatCurrencyEgp, formatDateTimeAr } from '../lib/adminService';
import { sanitizeExternalUrl } from '../lib/firebase';

export function AppControlView({
  config,
  onSave,
  onUploadImage,
}: {
  config: AppGlobalConfig;
  onSave: (next: AppGlobalConfig) => Promise<void>;
  onUploadImage: (file: File, folder: string) => Promise<string>;
}) {
  const [form, setForm] = useState<AppGlobalConfig>(config);
  const [saving, setSaving] = useState(false);
  const [uploadingField, setUploadingField] = useState<string | null>(null);

  useEffect(() => {
    setForm(config);
  }, [config]);

  const handleFileUpload = async (file: File | undefined, target: 'appLogoUrl' | 'splashBannerUrl') => {
    if (!file) return;
    setUploadingField(target);
    try {
      const url = await onUploadImage(file, target === 'appLogoUrl' ? 'logo' : 'banner');
      setForm((prev) => ({ ...prev, [target]: url }));
    } finally {
      setUploadingField(null);
    }
  };

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await onSave(form);
    } finally {
      setSaving(false);
    }
  };

  return (
    <form onSubmit={handleSubmit} className="space-y-6 max-w-4xl">
      {/* Branding & Images */}
      <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-6 space-y-4">
        <h2 className="text-base font-bold text-[#111827] dark:text-white">الهوية وصورة التطبيق والبانر</h2>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <div className="space-y-2">
            <label className="block text-xs text-[#9CA3AF]">رابط صورة / شعار التطبيق</label>
            <div className="flex items-center gap-2">
              {sanitizeExternalUrl(form.appLogoUrl) && (
                <img
                  src={sanitizeExternalUrl(form.appLogoUrl)!}
                  alt="App Logo"
                  className="h-12 w-12 rounded-xl object-cover border border-[#374151]"
                />
              )}
              <input
                value={form.appLogoUrl}
                onChange={(e) => setForm({ ...form, appLogoUrl: e.target.value })}
                placeholder="https://..."
                className="flex-1 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
              />
              <label className="cursor-pointer rounded-xl bg-[#4E8EF7]/15 text-[#4E8EF7] px-3 py-2 text-xs font-semibold inline-flex items-center gap-1">
                <Upload className="h-3.5 w-3.5" />
                <span>{uploadingField === 'appLogoUrl' ? '...' : 'رفع'}</span>
                <input
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={(e) => handleFileUpload(e.target.files?.[0], 'appLogoUrl')}
                />
              </label>
            </div>
          </div>

          <div className="space-y-2">
            <label className="block text-xs text-[#9CA3AF]">بانر البداية / الترحيب</label>
            <div className="flex items-center gap-2">
              <input
                value={form.splashBannerUrl}
                onChange={(e) => setForm({ ...form, splashBannerUrl: e.target.value })}
                placeholder="https://..."
                className="flex-1 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
              />
              <label className="cursor-pointer rounded-xl bg-[#8B5CF6]/15 text-[#8B5CF6] px-3 py-2 text-xs font-semibold inline-flex items-center gap-1">
                <ImagePlus className="h-3.5 w-3.5" />
                <span>{uploadingField === 'splashBannerUrl' ? '...' : 'رفع'}</span>
                <input
                  type="file"
                  accept="image/*"
                  className="hidden"
                  onChange={(e) => handleFileUpload(e.target.files?.[0], 'splashBannerUrl')}
                />
              </label>
            </div>
          </div>
        </div>

        <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
          <label className="block text-xs text-[#9CA3AF]">
            اسم التطبيق (عربي)
            <input
              value={form.appNameAr}
              onChange={(e) => setForm({ ...form, appNameAr: e.target.value })}
              className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white"
            />
          </label>
          <label className="block text-xs text-[#9CA3AF]">
            App Name (English)
            <input
              value={form.appNameEn}
              onChange={(e) => setForm({ ...form, appNameEn: e.target.value })}
              className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white"
            />
          </label>
          <label className="block text-xs text-[#9CA3AF]">
            الشعار النصي (عربي)
            <input
              value={form.taglineAr}
              onChange={(e) => setForm({ ...form, taglineAr: e.target.value })}
              className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white"
            />
          </label>
          <label className="block text-xs text-[#9CA3AF]">
            Tagline (English)
            <input
              value={form.taglineEn}
              onChange={(e) => setForm({ ...form, taglineEn: e.target.value })}
              className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white"
            />
          </label>
          <label className="block text-xs text-[#9CA3AF]">
            إعلان الشاشة الرئيسية (عربي)
            <input
              value={form.announcementAr}
              onChange={(e) => setForm({ ...form, announcementAr: e.target.value })}
              className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white"
            />
          </label>
          <label className="block text-xs text-[#9CA3AF]">
            Home Announcement (English)
            <input
              value={form.announcementEn}
              onChange={(e) => setForm({ ...form, announcementEn: e.target.value })}
              className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white"
            />
          </label>
        </div>
      </section>

      {/* Pricing, Commission & Limits */}
      <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-6 space-y-4">
        <h2 className="text-base font-bold text-[#111827] dark:text-white">الأسعار والعمولات وحدود الباقات</h2>
        <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
          <NumInput label="اشتراك شهري (جنيه)" value={form.monthlyPriceEgp} onChange={(v) => setForm({ ...form, monthlyPriceEgp: v })} />
          <NumInput label="اشتراك سنوي / شهر" value={form.annualPriceEgp} onChange={(v) => setForm({ ...form, annualPriceEgp: v })} />
          <NumInput label="عمولة المتجر (%)" value={form.commissionPercent} onChange={(v) => setForm({ ...form, commissionPercent: Math.min(50, v) })} />
          <NumInput label="الحد الأدنى للسحب" value={form.minWithdrawalEgp} onChange={(v) => setForm({ ...form, minWithdrawalEgp: Math.max(1, v) })} />
          <NumInput label="مجموعات المجاني" value={form.freeMaxDecks} onChange={(v) => setForm({ ...form, freeMaxDecks: Math.max(1, v) })} />
          <NumInput label="بطاقات المجاني" value={form.freeMaxCards} onChange={(v) => setForm({ ...form, freeMaxCards: Math.max(1, v) })} />
          <NumInput label="عملات الترحيب" value={form.welcomeCoins} onChange={(v) => setForm({ ...form, welcomeCoins: v })} />
          <NumInput label="هدف المذاكرة اليومي" value={form.defaultDailyGoal} onChange={(v) => setForm({ ...form, defaultDailyGoal: Math.max(1, v) })} />
        </div>
      </section>

      {/* Feature Toggles */}
      <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-6 space-y-3">
        <h2 className="text-base font-bold text-[#111827] dark:text-white">تشغيل / إيقاف ميزات التطبيق</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <ToggleCard label="تفعيل المتجر (Marketplace)" checked={form.marketplaceEnabled} onChange={(v) => setForm({ ...form, marketplaceEnabled: v })} />
          <ToggleCard label="توليد البطاقات بالذكاء الاصطناعي" checked={form.aiGeneratorEnabled} onChange={(v) => setForm({ ...form, aiGeneratorEnabled: v })} />
          <ToggleCard label="تفعيل المسابقات والبطولات" checked={form.competitionsEnabled} onChange={(v) => setForm({ ...form, competitionsEnabled: v })} />
          <ToggleCard label="تفعيل سحب أرباح البائعين" checked={form.withdrawalsEnabled} onChange={(v) => setForm({ ...form, withdrawalsEnabled: v })} />
          <ToggleCard label="السماح بتسجيل حسابات جديدة" checked={form.registrationEnabled} onChange={(v) => setForm({ ...form, registrationEnabled: v })} />
          <ToggleCard label="وضع الصيانة الشامل (Maintenance)" checked={form.maintenanceMode} onChange={(v) => setForm({ ...form, maintenanceMode: v })} />
        </div>
        {form.maintenanceMode && (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3 pt-2">
            <input
              value={form.maintenanceMessageAr}
              onChange={(e) => setForm({ ...form, maintenanceMessageAr: e.target.value })}
              placeholder="رسالة الصيانة بالعربية"
              className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
            />
            <input
              value={form.maintenanceMessageEn}
              onChange={(e) => setForm({ ...form, maintenanceMessageEn: e.target.value })}
              placeholder="Maintenance message in English"
              className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
            />
          </div>
        )}
      </section>

      <button
        type="submit"
        disabled={saving}
        className="rounded-xl bg-[#4E8EF7] px-6 py-3 text-sm font-bold text-white hover:bg-[#3B7CE8] disabled:opacity-50"
      >
        {saving ? 'جاري الحفظ والتعميم...' : 'حفظ وتعميم إعدادات التطبيق على جميع المستخدمين'}
      </button>
    </form>
  );
}

export function StarterCardsControlView({
  cards,
  onSaveCard,
  onDeleteCard,
  onUploadImage,
}: {
  cards: StarterCardRecord[];
  onSaveCard: (card: Omit<StarterCardRecord, 'createdAtMillis'>) => Promise<void>;
  onDeleteCard: (id: string) => Promise<void>;
  onUploadImage: (file: File, folder: string) => Promise<string>;
}) {
  const [title, setTitle] = useState('');
  const [subject, setSubject] = useState('رياضيات');
  const [question, setQuestion] = useState('');
  const [answer, setAnswer] = useState('');
  const [imageUrl, setImageUrl] = useState('');
  const [saving, setSaving] = useState(false);

  const handleCreate = async (e: FormEvent) => {
    e.preventDefault();
    if (!title.trim() || !question.trim() || !answer.trim()) return;
    setSaving(true);
    try {
      await onSaveCard({
        id: '',
        title,
        subject,
        question,
        answer,
        imageUrl,
        deckTitleAr: '',
        deckTitleEn: '',
        active: true,
      });
      setTitle('');
      setQuestion('');
      setAnswer('');
      setImageUrl('');
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <form
        onSubmit={handleCreate}
        className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-6 space-y-4 max-w-3xl"
      >
        <h2 className="text-base font-bold text-[#111827] dark:text-white">إضافة كارت جديد للتطبيق</h2>
        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
          <input
            value={title}
            onChange={(e) => setTitle(e.target.value)}
            placeholder="عنوان الكارت"
            required
            className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
          />
          <input
            value={subject}
            onChange={(e) => setSubject(e.target.value)}
            placeholder="المادة"
            required
            className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
          />
        </div>
        <textarea
          value={question}
          onChange={(e) => setQuestion(e.target.value)}
          placeholder="السؤال أو الواجهة الأمامية للكارت"
          required
          rows={2}
          className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
        />
        <textarea
          value={answer}
          onChange={(e) => setAnswer(e.target.value)}
          placeholder="الإجابة أو الشرح"
          required
          rows={2}
          className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
        />
        <div className="flex items-center gap-2">
          <input
            value={imageUrl}
            onChange={(e) => setImageUrl(e.target.value)}
            placeholder="رابط صورة الكارت (اختياري)"
            className="flex-1 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
          />
          <label className="cursor-pointer rounded-xl bg-[#4E8EF7]/15 text-[#4E8EF7] px-3 py-2 text-xs font-semibold inline-flex items-center gap-1">
            <ImagePlus className="h-3.5 w-3.5" />
            <span>رفع صورة</span>
            <input
              type="file"
              accept="image/*"
              className="hidden"
              onChange={async (e) => {
                const file = e.target.files?.[0];
                if (file) setImageUrl(await onUploadImage(file, 'cards'));
              }}
            />
          </label>
        </div>
        <button
          type="submit"
          disabled={saving}
          className="inline-flex items-center gap-2 rounded-xl bg-[#4E8EF7] px-5 py-2.5 text-sm font-semibold text-white"
        >
          <Plus className="h-4 w-4" />
          <span>{saving ? 'جاري النشر...' : 'نشر الكارت'}</span>
        </button>
      </form>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {cards.map((card) => (
          <div
            key={card.id}
            className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-4 flex items-start justify-between gap-3"
          >
            <div className="space-y-1 min-w-0">
              <div className="flex items-center gap-2">
                <span className="font-bold text-sm text-[#111827] dark:text-white">{card.title}</span>
                <span className="rounded-full bg-[#4E8EF7]/15 px-2 py-0.5 text-[11px] text-[#4E8EF7]">
                  {card.subject}
                </span>
              </div>
              <p className="text-xs text-[#9CA3AF]">{card.question}</p>
              <p className="text-xs text-[#22C55E]">{card.answer}</p>
            </div>
            <button
              type="button"
              onClick={() => onDeleteCard(card.id)}
              className="rounded-lg bg-[#EF4444]/15 p-2 text-[#EF4444]"
            >
              <Trash2 className="h-4 w-4" />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}

export function WithdrawalsControlView({
  withdrawals,
  onModerate,
}: {
  withdrawals: WithdrawalRecord[];
  onModerate: (item: WithdrawalRecord, status: 'completed' | 'rejected') => Promise<void>;
}) {
  return (
    <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 overflow-hidden">
      <div className="px-5 py-4 border-b border-gray-200 dark:border-[#374151]/70 flex items-center justify-between">
        <h2 className="text-base font-bold text-[#111827] dark:text-white">طلبات سحب أرباح البائعين</h2>
        <span className="text-xs text-[#9CA3AF]">{withdrawals.length} طلب</span>
      </div>
      {withdrawals.length === 0 ? (
        <div className="py-12 text-center text-sm text-[#9CA3AF]">لا توجد طلبات سحب مسجلة</div>
      ) : (
        <div className="divide-y divide-gray-100 dark:divide-[#374151]/40">
          {withdrawals.map((w) => (
            <div key={w.id} className="p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
              <div className="space-y-1">
                <div className="text-sm font-bold text-[#22C55E]">
                  {formatCurrencyEgp(w.amountEgp)} — {w.methodLabel} ({w.accountMask})
                </div>
                <div className="text-xs text-[#9CA3AF] font-mono">
                  Seller: {w.sellerId} • {formatDateTimeAr(w.createdAtMillis)}
                </div>
              </div>
              {w.status === 'pending' ? (
                <div className="flex items-center gap-2">
                  <button
                    type="button"
                    onClick={() => onModerate(w, 'completed')}
                    className="rounded-xl bg-[#22C55E] px-3 py-1.5 text-xs font-semibold text-white"
                  >
                    اعتماد التحويل
                  </button>
                  <button
                    type="button"
                    onClick={() => onModerate(w, 'rejected')}
                    className="rounded-xl border border-[#EF4444]/50 px-3 py-1.5 text-xs font-semibold text-[#EF4444]"
                  >
                    رفض وإرجاع الرصيد
                  </button>
                </div>
              ) : (
                <span className={`rounded-full px-3 py-1 text-xs font-bold ${w.status === 'completed' ? 'bg-[#22C55E]/15 text-[#22C55E]' : 'bg-[#EF4444]/15 text-[#EF4444]'}`}>
                  {w.status === 'completed' ? 'مكتمل' : 'مرفوض'}
                </span>
              )}
            </div>
          ))}
        </div>
      )}
    </section>
  );
}

export function CompetitionsControlView({
  tournaments,
  onCreate,
  onDelete,
}: {
  tournaments: TournamentRecord[];
  onCreate: (title: string, target: 'tournaments' | 'competitions', prizeCoins: number, isPremium: boolean, hours: number) => Promise<void>;
  onDelete: (id: string) => Promise<void>;
}) {
  const [title, setTitle] = useState('');
  const [target, setTarget] = useState<'tournaments' | 'competitions'>('tournaments');
  const [prizeCoins, setPrizeCoins] = useState(500);
  const [hours, setHours] = useState(48);
  const [isPremium, setIsPremium] = useState(true);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    await onCreate(title, target, prizeCoins, isPremium, hours);
    setTitle('');
  };

  return (
    <div className="space-y-6">
      <form
        onSubmit={handleSubmit}
        className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-6 space-y-4 max-w-2xl"
      >
        <h2 className="text-base font-bold text-[#111827] dark:text-white">إنشاء مسابقة / بطولة جديدة</h2>
        <input
          value={title}
          onChange={(e) => setTitle(e.target.value)}
          placeholder="اسم المسابقة"
          required
          className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
        />
        <div className="grid grid-cols-3 gap-3">
          <select
            value={target}
            onChange={(e) => setTarget(e.target.value as 'tournaments' | 'competitions')}
            className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
          >
            <option value="tournaments">بطولة نشطة</option>
            <option value="competitions">مسابقة قادمة</option>
          </select>
          <input
            type="number"
            value={prizeCoins}
            onChange={(e) => setPrizeCoins(Number(e.target.value))}
            placeholder="الجائزة (Coins)"
            className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
          />
          <input
            type="number"
            value={hours}
            onChange={(e) => setHours(Number(e.target.value))}
            placeholder="المدة (ساعات)"
            className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm"
          />
        </div>
        <label className="flex items-center gap-2 text-sm text-[#111827] dark:text-white">
          <input type="checkbox" checked={isPremium} onChange={(e) => setIsPremium(e.target.checked)} className="h-4 w-4 accent-[#4E8EF7]" />
          <span>مخصصة لمشتركي Premium</span>
        </label>
        <button type="submit" className="rounded-xl bg-[#4E8EF7] px-5 py-2.5 text-sm font-semibold text-white">
          إنشاء المسابقة
        </button>
      </form>

      <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
        {tournaments.map((t) => (
          <div key={t.id} className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-4 flex items-center justify-between">
            <div>
              <div className="font-bold text-sm text-[#111827] dark:text-white">{t.title}</div>
              <div className="text-xs text-[#9CA3AF]">
                {t.prizeCoins} Coins • {t.participantsCount} مشارك
              </div>
            </div>
            <button type="button" onClick={() => onDelete(t.id)} className="rounded-lg bg-[#EF4444]/15 p-2 text-[#EF4444]">
              <Trash2 className="h-4 w-4" />
            </button>
          </div>
        ))}
      </div>
    </div>
  );
}

function NumInput({ label, value, onChange }: { label: string; value: number; onChange: (n: number) => void }) {
  return (
    <label className="block text-xs text-[#9CA3AF]">
      {label}
      <input
        type="number"
        value={value}
        onChange={(e) => onChange(Math.max(0, Number(e.target.value) || 0))}
        className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white"
      />
    </label>
  );
}

function ToggleCard({ label, checked, onChange }: { label: string; checked: boolean; onChange: (b: boolean) => void }) {
  return (
    <label className="flex items-center justify-between rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151]/60 px-4 py-3 cursor-pointer">
      <span className="text-sm font-medium text-[#111827] dark:text-white">{label}</span>
      <input type="checkbox" checked={checked} onChange={(e) => onChange(e.target.checked)} className="h-4 w-4 accent-[#4E8EF7]" />
    </label>
  );
}
