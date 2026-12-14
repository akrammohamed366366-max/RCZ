import { useMemo, useState } from 'react';
import { Check, Eye, FileText, Search, X } from 'lucide-react';
import type { MarketplaceItem, ReviewQueueTab } from '../types/admin';
import { formatCurrencyEgp, formatDateTimeAr } from '../lib/adminService';
import { sanitizeExternalUrl } from '../lib/firebase';

interface ReviewQueueSectionProps {
  items: MarketplaceItem[];
  pendingCount: number;
  busyItemId: string | null;
  onPreview: (item: MarketplaceItem) => void;
  onApprove: (item: MarketplaceItem) => void;
  onReject: (item: MarketplaceItem) => void;
}

export function ReviewQueueSection({
  items,
  pendingCount,
  busyItemId,
  onPreview,
  onApprove,
  onReject,
}: ReviewQueueSectionProps) {
  const [activeTab, setActiveTab] = useState<ReviewQueueTab>('pending');
  const [searchQuery, setSearchQuery] = useState('');
  const [subjectFilter, setSubjectFilter] = useState('all');

  const counts = useMemo(
    () => ({
      pending: pendingCount,
      published: items.filter((i) => i.status === 'published').length,
      rejected: items.filter((i) => i.status === 'rejected').length,
    }),
    [items, pendingCount],
  );

  const subjects = useMemo(() => {
    const set = new Set<string>();
    items.forEach((i) => {
      if (i.subject.trim()) set.add(i.subject.trim());
    });
    return Array.from(set);
  }, [items]);

  const filteredItems = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return items.filter((item) => {
      if (item.status !== activeTab) return false;
      if (subjectFilter !== 'all' && item.subject !== subjectFilter) return false;
      if (!q) return true;
      return (
        item.title.toLowerCase().includes(q) ||
        item.sellerName.toLowerCase().includes(q) ||
        item.subject.toLowerCase().includes(q)
      );
    });
  }, [items, activeTab, subjectFilter, searchQuery]);

  const tabs: Array<{ id: ReviewQueueTab; label: string; count: number; badgeClass?: string }> = [
    {
      id: 'pending',
      label: 'معلقة',
      count: counts.pending,
      badgeClass: 'bg-[#F97316] text-white',
    },
    {
      id: 'published',
      label: 'مقبولة',
      count: counts.published,
    },
    {
      id: 'rejected',
      label: 'مرفوضة',
      count: counts.rejected,
    },
  ];

  return (
    <section
      aria-label="قائمة مراجعة المحتوى"
      className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 overflow-hidden shadow-sm"
    >
      {/* Top Toolbar + Tabs */}
      <div className="p-5 border-b border-gray-200 dark:border-[#374151]/70 flex flex-col lg:flex-row lg:items-center lg:justify-between gap-4">
        <div className="flex flex-wrap items-center gap-2">
          {tabs.map((tab) => {
            const isActive = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => setActiveTab(tab.id)}
                className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-semibold transition-colors ${
                  isActive
                    ? 'bg-[#4E8EF7] text-white'
                    : 'bg-[#F8F9FC] dark:bg-[#0F0F14] text-[#6B7280] dark:text-[#9CA3AF] hover:text-[#111827] dark:hover:text-white'
                }`}
              >
                <span>{tab.label}</span>
                <span
                  className={`rounded-full px-2 py-0.5 text-xs font-bold tabular-nums ${
                    tab.badgeClass
                      ? tab.badgeClass
                      : isActive
                        ? 'bg-white/20 text-white'
                        : 'bg-gray-200 dark:bg-[#374151] text-[#111827] dark:text-white'
                  }`}
                >
                  {tab.count}
                </span>
              </button>
            );
          })}
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <div className="relative flex-1 sm:flex-initial">
            <Search className="h-4 w-4 text-[#9CA3AF] absolute right-3 top-1/2 -translate-y-1/2 pointer-events-none" />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="ابحث بالعنوان أو البائع..."
              className="w-full sm:w-64 rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] pr-9 pl-3 py-2 text-sm text-[#111827] dark:text-white placeholder:text-[#9CA3AF] focus:outline-none focus:border-[#4E8EF7]"
            />
          </div>

          <select
            aria-label="تصفية حسب المادة"
            value={subjectFilter}
            onChange={(e) => setSubjectFilter(e.target.value)}
            className="rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3 py-2 text-sm text-[#111827] dark:text-white focus:outline-none focus:border-[#4E8EF7]"
          >
            <option value="all">كل المواد</option>
            {subjects.map((sub) => (
              <option key={sub} value={sub}>
                {sub}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Table */}
      <div className="overflow-x-auto">
        <table className="w-full text-right border-collapse">
          <thead>
            <tr className="border-b border-gray-200 dark:border-[#374151]/60 bg-[#F8F9FC] dark:bg-[#0F0F14]/70 text-xs font-semibold text-[#9CA3AF]">
              <th className="py-3.5 px-4">Thumbnail</th>
              <th className="py-3.5 px-4">العنوان</th>
              <th className="py-3.5 px-4">البائع</th>
              <th className="py-3.5 px-4">المادة</th>
              <th className="py-3.5 px-4">التاريخ</th>
              <th className="py-3.5 px-4">السعر</th>
              <th className="py-3.5 px-4">الإجراءات</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100 dark:divide-[#374151]/50 text-sm">
            {filteredItems.length === 0 ? (
              <tr>
                <td colSpan={7} className="py-12 text-center text-sm text-[#9CA3AF]">
                  لا توجد عناصر في قائمة «{tabs.find((t) => t.id === activeTab)?.label}» حالياً
                </td>
              </tr>
            ) : (
              filteredItems.map((item) => {
                const safeCover = sanitizeExternalUrl(item.coverUrl);
                const isBusy = busyItemId === item.id;
                return (
                  <tr
                    key={item.id}
                    className="hover:bg-[#F8F9FC]/70 dark:hover:bg-[#0F0F14]/50 transition-colors"
                  >
                    <td className="py-3.5 px-4">
                      {safeCover ? (
                        <img
                          src={safeCover}
                          alt={item.title}
                          className="h-12 w-12 rounded-xl object-cover border border-gray-200 dark:border-[#374151]"
                        />
                      ) : (
                        <div className="h-12 w-12 rounded-xl bg-[#4E8EF7]/10 text-[#4E8EF7] flex items-center justify-center">
                          <FileText className="h-5 w-5" />
                        </div>
                      )}
                    </td>

                    <td className="py-3.5 px-4 max-w-[260px]">
                      <div className="font-semibold text-[#111827] dark:text-white truncate">
                        {item.title}
                      </div>
                      {item.rejectionReason && item.status === 'rejected' && (
                        <div className="mt-1 text-xs text-[#EF4444] truncate">
                          السبب: {item.rejectionReason}
                        </div>
                      )}
                      {item.formatMeta && (
                        <div className="mt-0.5 text-xs text-[#9CA3AF] truncate">
                          {item.formatMeta}
                        </div>
                      )}
                    </td>

                    <td className="py-3.5 px-4">
                      <div className="font-medium text-[#111827] dark:text-white">
                        {item.sellerName}
                      </div>
                      <div className="text-[11px] text-[#9CA3AF] font-mono truncate max-w-[120px]">
                        {item.sellerId}
                      </div>
                    </td>

                    <td className="py-3.5 px-4">
                      <span className="inline-flex rounded-full bg-[#4E8EF7]/15 px-3 py-1 text-xs font-medium text-[#4E8EF7]">
                        {item.subject}
                      </span>
                    </td>

                    <td className="py-3.5 px-4 text-xs text-[#9CA3AF] whitespace-nowrap">
                      {formatDateTimeAr(item.submittedAtMillis)}
                    </td>

                    <td className="py-3.5 px-4 font-bold text-[#22C55E] whitespace-nowrap tabular-nums">
                      {formatCurrencyEgp(item.price)}
                    </td>

                    <td className="py-3.5 px-4">
                      <div className="flex items-center gap-2 whitespace-nowrap">
                        <button
                          type="button"
                          onClick={() => onPreview(item)}
                          className="inline-flex items-center gap-1 rounded-lg border border-gray-200 dark:border-[#374151] bg-transparent px-3 py-1.5 text-xs font-semibold text-[#111827] dark:text-white hover:border-[#4E8EF7] transition-colors"
                        >
                          <Eye className="h-3.5 w-3.5" />
                          <span>معاينة</span>
                        </button>

                        {item.status !== 'published' && (
                          <button
                            type="button"
                            disabled={isBusy}
                            onClick={() => onApprove(item)}
                            className="inline-flex items-center gap-1 rounded-lg bg-[#22C55E] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#16A34A] disabled:opacity-50 transition-colors"
                          >
                            <Check className="h-3.5 w-3.5" />
                            <span>قبول</span>
                          </button>
                        )}

                        {item.status !== 'rejected' && (
                          <button
                            type="button"
                            disabled={isBusy}
                            onClick={() => onReject(item)}
                            className="inline-flex items-center gap-1 rounded-lg bg-[#EF4444] px-3 py-1.5 text-xs font-semibold text-white hover:bg-[#DC2626] disabled:opacity-50 transition-colors"
                          >
                            <X className="h-3.5 w-3.5" />
                            <span>رفض</span>
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                );
              })
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}
