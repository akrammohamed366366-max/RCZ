import { useState, type FormEvent } from 'react';
import {
  Ban,
  CheckCircle2,
  Coins,
  Eye,
  Flag,
  History,
  Pencil,
  Search,
  Shield,
  ShoppingBag,
  Sparkles,
  Star,
  Trash2,
  XCircle,
} from 'lucide-react';
import type {
  AdminLogRecord,
  AdminReportRecord,
  AdminSettingsConfig,
  BugReportRecord,
  MarketplaceItem,
  OrderRecord,
  UserRecord,
} from '../types/admin';
import { formatCurrencyEgp, formatDateTimeAr } from '../lib/adminService';
import { sanitizeExternalUrl } from '../lib/firebase';

export function DashboardOverview({
  orders,
  logs,
  pendingItems,
  commissionPercent,
  onOpenReviewQueue,
  onPreviewItem,
}: {
  orders: OrderRecord[];
  logs: AdminLogRecord[];
  pendingItems: MarketplaceItem[];
  commissionPercent: number;
  onOpenReviewQueue: () => void;
  onPreviewItem: (item: MarketplaceItem) => void;
}) {
  return (
    <div className="grid grid-cols-1 xl:grid-cols-12 gap-5">
      {/* Recent Orders */}
      <div className="xl:col-span-7 rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 overflow-hidden">
        <div className="px-5 py-4 border-b border-gray-200 dark:border-[#374151]/70 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <ShoppingBag className="h-4 w-4 text-[#4E8EF7]" />
            <h2 className="text-sm font-bold text-[#111827] dark:text-white">أحدث الطلبات والمبيعات</h2>
          </div>
          <span className="text-xs text-[#9CA3AF]">{orders.length} إجمالي الطلبات</span>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-right text-sm">
            <thead>
              <tr className="border-b border-gray-200 dark:border-[#374151]/60 text-xs text-[#9CA3AF]">
                <th className="py-3 px-4">الطلب</th>
                <th className="py-3 px-4">الإجمالي</th>
                <th className="py-3 px-4">عمولة RCZ ({commissionPercent}%)</th>
                <th className="py-3 px-4">الحالة</th>
                <th className="py-3 px-4">التاريخ</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-gray-100 dark:divide-[#374151]/40">
              {orders.length === 0 ? (
                <tr>
                  <td colSpan={5} className="py-8 text-center text-xs text-[#9CA3AF]">
                    لا توجد طلبات مسجلة حتى الآن
                  </td>
                </tr>
              ) : (
                orders.slice(0, 8).map((ord) => (
                  <tr key={ord.id}>
                    <td className="py-3 px-4 font-mono text-xs text-[#111827] dark:text-white">
                      {ord.productId || ord.id}
                    </td>
                    <td className="py-3 px-4 font-semibold text-[#111827] dark:text-white tabular-nums">
                      {formatCurrencyEgp(ord.amount)}
                    </td>
                    <td className="py-3 px-4 font-semibold text-[#22C55E] tabular-nums">
                      {formatCurrencyEgp(ord.rczCommission)}
                    </td>
                    <td className="py-3 px-4">
                      <span className="rounded-full bg-[#4E8EF7]/15 px-2.5 py-0.5 text-xs font-medium text-[#4E8EF7]">
                        {ord.status}
                      </span>
                    </td>
                    <td className="py-3 px-4 text-xs text-[#9CA3AF]">
                      {formatDateTimeAr(ord.createdAtMillis)}
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      {/* Pending Quick Queue & Audit Log */}
      <div className="xl:col-span-5 space-y-5">
        <div className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-bold text-[#111827] dark:text-white">أحدث الطلبات المعلقة</h2>
            <button
              type="button"
              onClick={onOpenReviewQueue}
              className="text-xs font-semibold text-[#4E8EF7] hover:underline"
            >
              عرض الكل
            </button>
          </div>
          {pendingItems.length === 0 ? (
            <p className="text-xs text-[#9CA3AF] py-3">لا توجد طلبات معلقة حالياً.</p>
          ) : (
            <div className="space-y-2.5">
              {pendingItems.slice(0, 4).map((item) => (
                <div
                  key={item.id}
                  className="flex items-center justify-between gap-3 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] p-3 border border-gray-200 dark:border-[#374151]/50"
                >
                  <div className="min-w-0">
                    <div className="text-xs font-semibold text-[#111827] dark:text-white truncate">
                      {item.title}
                    </div>
                    <div className="text-[11px] text-[#9CA3AF]">
                      {item.sellerName} • {formatCurrencyEgp(item.price)}
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => onPreviewItem(item)}
                    className="shrink-0 rounded-lg bg-[#4E8EF7] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#3B7CE8]"
                  >
                    مراجعة
                  </button>
                </div>
              ))}
            </div>
          )}
        </div>

        <div className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-5 space-y-3">
          <div className="flex items-center gap-2">
            <History className="h-4 w-4 text-[#8B5CF6]" />
            <h2 className="text-sm font-bold text-[#111827] dark:text-white">سجل قرارات الإدارة</h2>
          </div>
          {logs.length === 0 ? (
            <p className="text-xs text-[#9CA3AF] py-3">لم يتم تسجيل قرارات بعد.</p>
          ) : (
            <div className="space-y-2 max-h-60 overflow-y-auto">
              {logs.slice(0, 8).map((log) => (
                <div
                  key={log.id}
                  className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] px-3 py-2 text-xs flex items-center justify-between gap-2"
                >
                  <div className="min-w-0">
                    <span className="font-semibold text-[#111827] dark:text-white">
                      {log.action}
                    </span>
                    {log.notes && (
                      <p className="text-[11px] text-[#9CA3AF] truncate">{log.notes}</p>
                    )}
                  </div>
                  <span className="shrink-0 text-[10px] text-[#9CA3AF]">
                    {formatDateTimeAr(log.createdAtMillis)}
                  </span>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export function PublishedContentView({
  items,
  busyItemId,
  onPreview,
  onToggleFeatured,
  onEdit,
  onDelete,
  onReject,
}: {
  items: MarketplaceItem[];
  busyItemId: string | null;
  onPreview: (item: MarketplaceItem) => void;
  onToggleFeatured: (item: MarketplaceItem) => void;
  onEdit: (productId: string, updates: { title: string; subject: string; description: string; price: number; featured: boolean }) => Promise<void>;
  onDelete: (productId: string) => Promise<void>;
  onReject: (item: MarketplaceItem) => void;
}) {
  const published = items.filter((i) => i.status === 'published');
  const [editing, setEditing] = useState<MarketplaceItem | null>(null);
  const [title, setTitle] = useState('');
  const [subject, setSubject] = useState('');
  const [description, setDescription] = useState('');
  const [price, setPrice] = useState(0);

  const openEdit = (item: MarketplaceItem) => {
    setEditing(item);
    setTitle(item.title);
    setSubject(item.subject);
    setDescription(item.description);
    setPrice(item.price);
  };

  return (
    <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 overflow-hidden">
      <div className="px-5 py-4 border-b border-gray-200 dark:border-[#374151]/70 flex items-center justify-between">
        <h2 className="text-base font-bold text-[#111827] dark:text-white">المحتوى المنشور في المتجر</h2>
        <span className="rounded-full bg-[#22C55E]/15 px-3 py-1 text-xs font-semibold text-[#22C55E]">
          {published.length} منشور
        </span>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-right text-sm">
          <thead>
            <tr className="border-b border-gray-200 dark:border-[#374151]/60 text-xs text-[#9CA3AF]">
              <th className="py-3.5 px-4">المحتوى</th>
              <th className="py-3.5 px-4">البائع</th>
              <th className="py-3.5 px-4">المادة</th>
              <th className="py-3.5 px-4">المبيعات</th>
              <th className="py-3.5 px-4">التقييم</th>
              <th className="py-3.5 px-4">السعر</th>
              <th className="py-3.5 px-4">الإجراءات</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100 dark:divide-[#374151]/40">
            {published.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-10 text-center text-xs text-[#9CA3AF]">
                  لا يوجد محتوى منشور حالياً
                </td>
              </tr>
            ) : (
              published.map((item) => {
                const cover = sanitizeExternalUrl(item.coverUrl);
                const isBusy = busyItemId === item.id;
                return (
                  <tr key={item.id}>
                    <td className="py-3.5 px-4">
                      <div className="flex items-center gap-3">
                        {cover && (
                          <img
                            src={cover}
                            alt={item.title}
                            className="h-10 w-10 rounded-lg object-cover shrink-0"
                          />
                        )}
                        <div>
                          <div className="font-semibold text-[#111827] dark:text-white">
                            {item.title}
                          </div>
                          {item.featured && (
                            <span className="inline-flex items-center gap-1 text-[11px] text-[#EAB308]">
                              <Sparkles className="h-3 w-3" /> مميز
                            </span>
                          )}
                        </div>
                      </div>
                    </td>
                    <td className="py-3.5 px-4 text-[#111827] dark:text-white">{item.sellerName}</td>
                    <td className="py-3.5 px-4 text-xs text-[#4E8EF7]">{item.subject}</td>
                    <td className="py-3.5 px-4 tabular-nums">{item.salesCount}</td>
                    <td className="py-3.5 px-4">
                      <span className="inline-flex items-center gap-1 text-xs text-[#EAB308]">
                        <Star className="h-3.5 w-3.5 fill-current" />
                        {item.rating.toFixed(1)}
                      </span>
                    </td>
                    <td className="py-3.5 px-4 font-bold text-[#22C55E] tabular-nums">
                      {formatCurrencyEgp(item.price)}
                    </td>
                    <td className="py-3.5 px-4">
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => onPreview(item)}
                          className="inline-flex items-center gap-1 rounded-lg border border-gray-200 dark:border-[#374151] px-2.5 py-1.5 text-xs font-medium text-[#111827] dark:text-white"
                        >
                          <Eye className="h-3.5 w-3.5" />
                          <span>معاينة</span>
                        </button>
                        <button
                          type="button"
                          onClick={() => openEdit(item)}
                          className="inline-flex items-center gap-1 rounded-lg border border-[#4E8EF7]/40 px-2.5 py-1.5 text-xs font-medium text-[#4E8EF7]"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                          <span>تعديل</span>
                        </button>
                        <button
                          type="button"
                          disabled={isBusy}
                          onClick={() => onToggleFeatured(item)}
                          className={`rounded-lg px-2.5 py-1.5 text-xs font-semibold ${
                            item.featured
                              ? 'bg-[#EAB308]/20 text-[#EAB308]'
                              : 'border border-[#374151] text-[#9CA3AF] hover:text-white'
                          }`}
                        >
                          {item.featured ? 'إلغاء التمييز' : 'تمييز'}
                        </button>
                        <button
                          type="button"
                          disabled={isBusy}
                          onClick={() => onReject(item)}
                          className="rounded-lg bg-[#F97316]/15 px-2.5 py-1.5 text-xs font-semibold text-[#F97316]"
                        >
                          إيقاف
                        </button>
                        <button
                          type="button"
                          disabled={isBusy}
                          onClick={() => onDelete(item.id)}
                          className="rounded-lg bg-[#EF4444]/15 p-1.5 text-[#EF4444] hover:bg-[#EF4444]/25"
                          title="حذف نهائياً"
                        >
                          <Trash2 className="h-3.5 w-3.5" />
                        </button>
                      </div>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>

      {editing && (
        <div className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center p-4">
          <div dir="rtl" className="w-full max-w-md rounded-2xl bg-white dark:bg-[#161822] border border-[#374151] p-5 space-y-4">
            <h3 className="text-base font-bold text-[#111827] dark:text-white">تعديل المنتج المنشور</h3>
            <input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="العنوان"
              className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-[#374151] px-3 py-2 text-sm"
            />
            <div className="grid grid-cols-2 gap-2">
              <input
                value={subject}
                onChange={(e) => setSubject(e.target.value)}
                placeholder="المادة"
                className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-[#374151] px-3 py-2 text-sm"
              />
              <input
                type="number"
                value={price}
                onChange={(e) => setPrice(Number(e.target.value))}
                placeholder="السعر"
                className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-[#374151] px-3 py-2 text-sm"
              />
            </div>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              rows={3}
              placeholder="الوصف"
              className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-[#374151] px-3 py-2 text-sm"
            />
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditing(null)}
                className="rounded-xl border border-[#374151] px-4 py-2 text-xs text-[#9CA3AF]"
              >
                إلغاء
              </button>
              <button
                type="button"
                onClick={async () => {
                  await onEdit(editing.id, {
                    title,
                    subject,
                    description,
                    price,
                    featured: Boolean(editing.featured),
                  });
                  setEditing(null);
                }}
                className="rounded-xl bg-[#4E8EF7] px-4 py-2 text-xs font-semibold text-white"
              >
                حفظ التعديلات
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}

export function ReportsView({
  reports,
  bugReports,
  onResolve,
  onResolveBug,
}: {
  reports: AdminReportRecord[];
  bugReports: BugReportRecord[];
  onResolve: (id: string, status: 'resolved' | 'dismissed') => void;
  onResolveBug: (id: string) => void;
}) {
  return (
    <div className="space-y-5">
      <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 overflow-hidden">
        <div className="px-5 py-4 border-b border-gray-200 dark:border-[#374151]/70 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Flag className="h-4 w-4 text-[#EF4444]" />
            <h2 className="text-base font-bold text-[#111827] dark:text-white">بلاغات الأعطال من المستخدمين</h2>
          </div>
          <span className="text-xs text-[#9CA3AF]">{bugReports.length} بلاغ</span>
        </div>
        {bugReports.length === 0 ? (
          <div className="py-8 text-center text-sm text-[#9CA3AF]">لا توجد بلاغات أعطال حالياً</div>
        ) : (
          <div className="divide-y divide-gray-100 dark:divide-[#374151]/40">
            {bugReports.map((bug) => {
              const isOpen = bug.status === 'open';
              return (
                <div key={bug.id} className="p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <span className="text-sm font-bold text-[#111827] dark:text-white">{bug.title}</span>
                      <span className="rounded-full bg-[#4E8EF7]/15 px-2 py-0.5 text-[11px] text-[#4E8EF7]">
                        {bug.category}
                      </span>
                      <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${isOpen ? 'bg-[#EF4444]/15 text-[#EF4444]' : 'bg-[#22C55E]/15 text-[#22C55E]'}`}>
                        {isOpen ? 'مفتوح' : 'تم الحل'}
                      </span>
                    </div>
                    <p className="text-xs text-[#9CA3AF]">{bug.description}</p>
                    <div className="text-[11px] text-[#9CA3AF] font-mono">
                      {bug.reporterId} {bug.deviceInfo ? `• ${bug.deviceInfo}` : ''} • {formatDateTimeAr(bug.createdAtMillis)}
                    </div>
                  </div>
                  {isOpen && (
                    <button
                      type="button"
                      onClick={() => onResolveBug(bug.id)}
                      className="inline-flex items-center gap-1 rounded-xl bg-[#22C55E] px-3 py-1.5 text-xs font-semibold text-white"
                    >
                      <CheckCircle2 className="h-3.5 w-3.5" />
                      <span>تم الحل</span>
                    </button>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </section>

      <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 overflow-hidden">
        <div className="px-5 py-4 border-b border-gray-200 dark:border-[#374151]/70 flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Flag className="h-4 w-4 text-[#F97316]" />
            <h2 className="text-base font-bold text-[#111827] dark:text-white">بلاغات المحتوى والمراجعة</h2>
          </div>
          <span className="text-xs text-[#9CA3AF]">{reports.length} بلاغ</span>
        </div>

        {reports.length === 0 ? (
          <div className="py-10 text-center text-sm text-[#9CA3AF]">لا توجد بلاغات واردة حالياً</div>
        ) : (
          <div className="divide-y divide-gray-100 dark:divide-[#374151]/40">
            {reports.map((rep) => {
              const isOpen = !rep.status || rep.status === 'open';
              return (
                <div
                  key={rep.id}
                  className="p-5 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4"
                >
                  <div className="space-y-1">
                    <div className="flex items-center gap-2">
                      <span className="text-sm font-bold text-[#111827] dark:text-white">
                        {rep.reason || 'بلاغ محتوى'}
                      </span>
                      <span
                        className={`rounded-full px-2.5 py-0.5 text-[11px] font-semibold ${
                          isOpen
                            ? 'bg-[#EF4444]/15 text-[#EF4444]'
                            : 'bg-[#22C55E]/15 text-[#22C55E]'
                        }`}
                      >
                        {isOpen ? 'مفتوح' : rep.status === 'resolved' ? 'تمت المعالجة' : 'مغلق'}
                      </span>
                    </div>
                    {(rep.details || rep.notes) && (
                      <p className="text-xs text-[#9CA3AF]">{rep.details || rep.notes}</p>
                    )}
                    <div className="text-[11px] text-[#9CA3AF] font-mono">
                      {rep.productId || rep.targetId ? `الهدف: ${rep.productId || rep.targetId} • ` : ''}
                      {formatDateTimeAr(rep.createdAtMillis)}
                    </div>
                  </div>

                  {isOpen && (
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => onResolve(rep.id, 'resolved')}
                        className="inline-flex items-center gap-1 rounded-xl bg-[#22C55E] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#16A34A]"
                      >
                        <CheckCircle2 className="h-3.5 w-3.5" />
                        <span>تمت المعالجة</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => onResolve(rep.id, 'dismissed')}
                        className="inline-flex items-center gap-1 rounded-xl border border-[#374151] px-3 py-1.5 text-xs font-semibold text-[#9CA3AF] hover:text-white"
                      >
                        <XCircle className="h-3.5 w-3.5" />
                        <span>تجاهل</span>
                      </button>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}

export function UsersDirectoryView({
  users,
  onUpdateUser,
}: {
  users: UserRecord[];
  onUpdateUser: (
    uid: string,
    updates: Partial<{ role: 'user' | 'admin'; plan: 'free' | 'premium'; coins: number; withdrawableEgp: number; suspended: boolean }>,
  ) => Promise<void>;
}) {
  const [queryText, setQueryText] = useState('');
  const [editingBalanceUser, setEditingBalanceUser] = useState<UserRecord | null>(null);
  const [coinsInput, setCoinsInput] = useState(0);
  const [balanceInput, setBalanceInput] = useState(0);

  const filtered = users.filter((u) => {
    const q = queryText.trim().toLowerCase();
    if (!q) return true;
    return (
      u.name.toLowerCase().includes(q) ||
      u.email.toLowerCase().includes(q) ||
      u.uid.toLowerCase().includes(q)
    );
  });

  return (
    <section className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 overflow-hidden">
      <div className="p-5 border-b border-gray-200 dark:border-[#374151]/70 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3">
        <div>
          <h2 className="text-base font-bold text-[#111827] dark:text-white">إدارة مستخدمي منصة RCZ</h2>
          <p className="text-xs text-[#9CA3AF]">إجمالي الحسابات المسجلة (Google والبريد): {users.length}</p>
        </div>
        <div className="relative">
          <Search className="h-4 w-4 text-[#9CA3AF] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="search"
            value={queryText}
            onChange={(e) => setQueryText(e.target.value)}
            placeholder="بحث بالاسم أو البريد..."
            className="w-full sm:w-64 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] pr-9 pl-3 py-2 text-sm text-[#111827] dark:text-white focus:outline-none focus:border-[#4E8EF7]"
          />
        </div>
      </div>

      <div className="overflow-x-auto">
        <table className="w-full text-right text-sm">
          <thead>
            <tr className="border-b border-gray-200 dark:border-[#374151]/60 text-xs text-[#9CA3AF]">
              <th className="py-3.5 px-4">الاسم</th>
              <th className="py-3.5 px-4">البريد الإلكتروني</th>
              <th className="py-3.5 px-4">الخطة</th>
              <th className="py-3.5 px-4">الدور</th>
              <th className="py-3.5 px-4">Coins / رصيد</th>
              <th className="py-3.5 px-4">التحكم</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100 dark:divide-[#374151]/40">
            {filtered.length === 0 ? (
              <tr>
                <td colSpan={6} className="py-10 text-center text-xs text-[#9CA3AF]">
                  لا توجد نتائج مطابقة
                </td>
              </tr>
            ) : (
              filtered.map((user) => (
                <tr key={user.uid} className={user.suspended ? 'bg-[#EF4444]/5' : ''}>
                  <td className="py-3.5 px-4 font-semibold text-[#111827] dark:text-white">
                    <div>{user.name || user.email || user.uid}</div>
                    {user.suspended && (
                      <span className="text-[10px] text-[#EF4444] font-bold">موقوف</span>
                    )}
                  </td>
                  <td className="py-3.5 px-4 text-xs text-[#9CA3AF]" dir="ltr">
                    {user.email || '—'}
                  </td>
                  <td className="py-3.5 px-4">
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        user.plan === 'premium'
                          ? 'bg-[#8B5CF6]/20 text-[#8B5CF6]'
                          : 'bg-gray-200 dark:bg-[#374151] text-[#6B7280] dark:text-[#9CA3AF]'
                      }`}
                    >
                      {user.plan === 'premium' ? 'Premium' : 'مجاني'}
                    </span>
                  </td>
                  <td className="py-3.5 px-4">
                    <span
                      className={`rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                        user.role === 'admin'
                          ? 'bg-[#4E8EF7]/20 text-[#4E8EF7]'
                          : 'bg-gray-100 dark:bg-[#0F0F14] text-[#9CA3AF]'
                      }`}
                    >
                      {user.role}
                    </span>
                  </td>
                  <td className="py-3.5 px-4 text-xs tabular-nums">
                    <div className="font-semibold text-[#EAB308]">{user.coins} Coins</div>
                    <div className="text-[#22C55E]">{user.withdrawableEgp} جنيه</div>
                  </td>
                  <td className="py-3.5 px-4">
                    <div className="flex flex-wrap items-center gap-1.5">
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateUser(user.uid, {
                            role: user.role === 'admin' ? 'user' : 'admin',
                          })
                        }
                        className="inline-flex items-center gap-1 rounded-lg border border-[#4E8EF7]/40 px-2 py-1 text-[11px] font-semibold text-[#4E8EF7]"
                      >
                        <Shield className="h-3 w-3" />
                        <span>{user.role === 'admin' ? 'تعيين مستخدم' : 'ترقية لأدمن'}</span>
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateUser(user.uid, {
                            plan: user.plan === 'premium' ? 'free' : 'premium',
                          })
                        }
                        className="rounded-lg border border-[#8B5CF6]/40 px-2 py-1 text-[11px] font-semibold text-[#8B5CF6]"
                      >
                        {user.plan === 'premium' ? 'إلغاء Premium' : 'منح Premium'}
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          setEditingBalanceUser(user);
                          setCoinsInput(user.coins);
                          setBalanceInput(user.withdrawableEgp);
                        }}
                        className="inline-flex items-center gap-1 rounded-lg border border-[#EAB308]/40 px-2 py-1 text-[11px] font-semibold text-[#EAB308]"
                      >
                        <Coins className="h-3 w-3" />
                        <span>الأرصدة</span>
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          onUpdateUser(user.uid, { suspended: !user.suspended })
                        }
                        className={`inline-flex items-center gap-1 rounded-lg px-2 py-1 text-[11px] font-semibold ${
                          user.suspended
                            ? 'bg-[#22C55E]/15 text-[#22C55E]'
                            : 'bg-[#EF4444]/15 text-[#EF4444]'
                        }`}
                      >
                        <Ban className="h-3 w-3" />
                        <span>{user.suspended ? 'تفعيل' : 'إيقاف'}</span>
                      </button>
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>

      {editingBalanceUser && (
        <div className="fixed inset-0 z-50 bg-black/60 flex items-center justify-center p-4">
          <div dir="rtl" className="w-full max-w-sm rounded-2xl bg-white dark:bg-[#161822] border border-[#374151] p-5 space-y-4">
            <h3 className="text-base font-bold text-[#111827] dark:text-white">
              تعديل أرصدة {editingBalanceUser.name}
            </h3>
            <label className="block text-xs text-[#9CA3AF]">
              RCZ Coins
              <input
                type="number"
                value={coinsInput}
                onChange={(e) => setCoinsInput(Number(e.target.value))}
                className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-[#374151] px-3 py-2 text-sm text-white"
              />
            </label>
            <label className="block text-xs text-[#9CA3AF]">
              الرصيد القابل للسحب (جنيه)
              <input
                type="number"
                value={balanceInput}
                onChange={(e) => setBalanceInput(Number(e.target.value))}
                className="mt-1 w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-[#374151] px-3 py-2 text-sm text-white"
              />
            </label>
            <div className="flex justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditingBalanceUser(null)}
                className="rounded-xl border border-[#374151] px-4 py-2 text-xs text-[#9CA3AF]"
              >
                إلغاء
              </button>
              <button
                type="button"
                onClick={async () => {
                  await onUpdateUser(editingBalanceUser.uid, {
                    coins: Math.max(0, coinsInput),
                    withdrawableEgp: Math.max(0, balanceInput),
                  });
                  setEditingBalanceUser(null);
                }}
                className="rounded-xl bg-[#4E8EF7] px-4 py-2 text-xs font-semibold text-white"
              >
                حفظ
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}

export function AdminSettingsView({
  settings,
  commissionPercent,
  onSave,
}: {
  settings: AdminSettingsConfig;
  commissionPercent: number;
  onSave: (next: AdminSettingsConfig) => Promise<void>;
}) {
  const [threshold, setThreshold] = useState(settings.plagiarismWarningThreshold);
  const [autoContact, setAutoContact] = useState(settings.autoScanContactInfo);
  const [manualPdf, setManualPdf] = useState(settings.requireManualPdfReview);
  const [saving, setSaving] = useState(false);

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      await onSave({
        commissionPercent,
        plagiarismWarningThreshold: Math.max(5, Math.min(90, threshold)),
        autoScanContactInfo: autoContact,
        requireManualPdfReview: manualPdf,
      });
    } finally {
      setSaving(false);
    }
  };

  return (
    <section className="max-w-2xl rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-6 space-y-6">
      <div>
        <h2 className="text-base font-bold text-[#111827] dark:text-white">إعدادات المراجعة والمتجر</h2>
        <p className="text-xs text-[#9CA3AF] mt-1">
          يتم حفظ التعديلات مباشرة في Firestore وتطبيقها على لوحة المراجعة. لتعديل الأسعار أو العمولة افتح قسم «التحكم بالتطبيق».
        </p>
      </div>

      <form onSubmit={handleSubmit} className="space-y-5">
        <div className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151]/60 p-4 flex items-center justify-between">
          <div>
            <div className="text-sm font-semibold text-[#111827] dark:text-white">نسبة عمولة RCZ الحالية</div>
            <div className="text-xs text-[#9CA3AF]">تُحتسب تلقائياً على جميع مبيعات المتجر</div>
          </div>
          <span className="rounded-xl bg-[#22C55E]/15 px-3 py-1 text-sm font-bold text-[#22C55E]">
            {commissionPercent}%
          </span>
        </div>

        <div>
          <label className="block text-sm font-semibold text-[#111827] dark:text-white mb-1.5">
            حد التحذير لنسبة التشابه (Plagiarism %): {threshold}%
          </label>
          <input
            type="range"
            min={5}
            max={80}
            value={threshold}
            onChange={(e) => setThreshold(Number(e.target.value))}
            className="w-full accent-[#4E8EF7]"
          />
        </div>

        <label className="flex items-center justify-between rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151]/60 p-4 cursor-pointer">
          <div>
            <div className="text-sm font-semibold text-[#111827] dark:text-white">
              فحص بيانات التواصل تلقائياً بالذكاء الاصطناعي
            </div>
            <div className="text-xs text-[#9CA3AF]">
              تنبيه المشرف عند وجود أرقام هواتف أو روابط خارجية
            </div>
          </div>
          <input
            type="checkbox"
            checked={autoContact}
            onChange={(e) => setAutoContact(e.target.checked)}
            className="h-4 w-4 accent-[#4E8EF7]"
          />
        </label>

        <label className="flex items-center justify-between rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151]/60 p-4 cursor-pointer">
          <div>
            <div className="text-sm font-semibold text-[#111827] dark:text-white">
              إلزام معاينة الملفات قبل النشر
            </div>
            <div className="text-xs text-[#9CA3AF]">
              إبقاء الطلبات الجديدة في حالة «معلقة» حتى موافقة المشرف
            </div>
          </div>
          <input
            type="checkbox"
            checked={manualPdf}
            onChange={(e) => setManualPdf(e.target.checked)}
            className="h-4 w-4 accent-[#4E8EF7]"
          />
        </label>

        <button
          type="submit"
          disabled={saving}
          className="rounded-xl bg-[#4E8EF7] px-5 py-2.5 text-sm font-semibold text-white hover:bg-[#3B7CE8] disabled:opacity-50 transition-colors"
        >
          {saving ? 'جاري الحفظ...' : 'حفظ الإعدادات'}
        </button>
      </form>
    </section>
  );
}
