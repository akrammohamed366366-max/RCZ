import { useMemo } from 'react';
import {
  AlertTriangle,
  CheckCircle2,
  ExternalLink,
  FileText,
  ShieldAlert,
  User,
  X,
} from 'lucide-react';
import type { MarketplaceItem } from '../types/admin';
import { formatCurrencyEgp, formatDateTimeAr } from '../lib/adminService';
import { analyzeMarketplaceItem, isPdfUrl, sanitizeExternalUrl } from '../lib/firebase';

interface ReviewModalProps {
  item: MarketplaceItem | null;
  isBusy: boolean;
  plagiarismThreshold: number;
  onClose: () => void;
  onApprove: (item: MarketplaceItem) => void;
  onRejectWithReason: (item: MarketplaceItem) => void;
}

export function ReviewModal({
  item,
  isBusy,
  plagiarismThreshold,
  onClose,
  onApprove,
  onRejectWithReason,
}: ReviewModalProps) {
  const aiCheck = useMemo(() => (item ? analyzeMarketplaceItem(item) : null), [item]);

  if (!item || !aiCheck) return null;

  const safeFileUrl = sanitizeExternalUrl(item.fileUrl);
  const safeCoverUrl = sanitizeExternalUrl(item.coverUrl);
  const showPdfFrame = isPdfUrl(safeFileUrl);
  const score = aiCheck.plagiarismScore;
  const barColor =
    score >= plagiarismThreshold
      ? 'bg-[#EF4444]'
      : score >= 15
        ? 'bg-[#EAB308]'
        : 'bg-[#22C55E]';

  return (
    <div
      dir="rtl"
      role="dialog"
      aria-modal="true"
      aria-labelledby="review-modal-title"
      className="fixed inset-0 z-50 bg-[#0F0F14]/95 backdrop-blur-sm flex flex-col"
    >
      {/* Top Modal Header */}
      <div className="h-16 px-6 border-b border-[#374151]/70 bg-[#161822] flex items-center justify-between gap-4 shrink-0">
        <div className="flex items-center gap-3 min-w-0">
          <span className="inline-flex h-9 w-9 items-center justify-center rounded-xl bg-[#4E8EF7]/15 text-[#4E8EF7]">
            <FileText className="h-5 w-5" />
          </span>
          <div className="min-w-0">
            <h2
              id="review-modal-title"
              className="text-base font-bold text-white truncate"
            >
              معاينة: {item.title}
            </h2>
            <p className="text-xs text-[#9CA3AF]">
              المادة: {item.subject} • أُرسل في {formatDateTimeAr(item.submittedAtMillis)}
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={onClose}
          aria-label="إغلاق المعاينة"
          className="rounded-xl bg-[#0F0F14] border border-[#374151] p-2 text-[#9CA3AF] hover:text-white transition-colors"
        >
          <X className="h-5 w-5" />
        </button>
      </div>

      {/* Full Screen Split Content: Left Panel (PDF/Preview) | Right Panel (AI Checks & Info) */}
      <div
        dir="ltr"
        className="flex-1 min-h-0 grid grid-cols-1 lg:grid-cols-12 overflow-y-auto lg:overflow-hidden"
      >
        {/* Left Panel: PDF Viewer iframe or Card Preview */}
        <div className="lg:col-span-7 bg-[#0F0F14] border-b lg:border-b-0 lg:border-r border-[#374151]/70 p-4 sm:p-6 flex flex-col gap-4 min-h-[380px] lg:h-full">
          <div dir="rtl" className="flex items-center justify-between gap-3">
            <span className="text-sm font-semibold text-white">معاينة الملف والمحتوى</span>
            {safeFileUrl && (
              <a
                href={safeFileUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 rounded-lg bg-[#161822] border border-[#374151] px-3 py-1.5 text-xs font-medium text-[#4E8EF7] hover:border-[#4E8EF7]"
              >
                <span>فتح الملف الأصلي</span>
                <ExternalLink className="h-3.5 w-3.5" />
              </a>
            )}
          </div>

          {safeFileUrl && showPdfFrame ? (
            <div className="flex-1 min-h-[340px] rounded-2xl overflow-hidden border border-[#374151] bg-[#161822]">
              <iframe
                title={`معاينة ملف ${item.title}`}
                src={safeFileUrl}
                className="w-full h-full min-h-[420px]"
              />
            </div>
          ) : (
            <div
              dir="rtl"
              className="flex-1 rounded-2xl border border-[#374151] bg-[#161822] p-6 overflow-y-auto space-y-5"
            >
              {safeCoverUrl ? (
                <img
                  src={safeCoverUrl}
                  alt={item.title}
                  className="w-full max-h-72 object-cover rounded-xl border border-[#374151]"
                />
              ) : (
                <div className="h-48 rounded-xl bg-[#0F0F14] border border-dashed border-[#374151] flex items-center justify-center text-sm text-[#9CA3AF]">
                  لا توجد صورة غلاف مرفقة
                </div>
              )}

              <div className="space-y-2">
                <h3 className="text-base font-bold text-white">وصف المحتوى</h3>
                <p className="text-sm leading-relaxed text-[#9CA3AF] whitespace-pre-line">
                  {item.description || 'لم يتم إدخال وصف تفصيلي.'}
                </p>
                {item.moreDescription && (
                  <p className="text-sm leading-relaxed text-[#9CA3AF] whitespace-pre-line">
                    {item.moreDescription}
                  </p>
                )}
              </div>

              {!safeFileUrl && (
                <div className="rounded-xl bg-[#EAB308]/10 border border-[#EAB308]/40 p-3 text-xs text-[#EAB308]">
                  لم يتم إرفاق رابط ملف قابل للمعاينة عبر Storage لهذا العنصر.
                </div>
              )}
            </div>
          )}
        </div>

        {/* Right Panel: AI Check Results, Product Info, Action Buttons */}
        <div
          dir="rtl"
          className="lg:col-span-5 bg-[#161822] p-5 sm:p-6 flex flex-col justify-between gap-6 overflow-y-auto"
        >
          <div className="space-y-5">
            {/* AI Check Results */}
            <div className="rounded-2xl bg-[#0F0F14] border border-[#374151]/80 p-5 space-y-4">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold text-white">نتائج فحص الذكاء الاصطناعي (AI Check)</h3>
                <span className="text-[11px] text-[#9CA3AF]">فحص تلقائي</span>
              </div>

              {/* Contact Info Check */}
              <div
                className={`rounded-xl border p-3.5 flex items-start gap-3 ${
                  aiCheck.hasContactInfo
                    ? 'border-[#EF4444]/50 bg-[#EF4444]/10 text-[#EF4444]'
                    : 'border-[#22C55E]/40 bg-[#22C55E]/10 text-[#22C55E]'
                }`}
              >
                {aiCheck.hasContactInfo ? (
                  <ShieldAlert className="h-5 w-5 shrink-0 mt-0.5" />
                ) : (
                  <CheckCircle2 className="h-5 w-5 shrink-0 mt-0.5" />
                )}
                <div className="space-y-1">
                  <div className="text-sm font-bold">{aiCheck.contactLabel}</div>
                  {aiCheck.hasContactInfo ? (
                    <div className="text-xs text-[#FCA5A5]">
                      تم رصد مؤشرات تواصل: {aiCheck.contactMatches.join(' • ')}
                    </div>
                  ) : (
                    <div className="text-xs text-[#86EFAC]">
                      العنوان والوصف خاليان من أرقام الهواتف أو الروابط الخارجية.
                    </div>
                  )}
                </div>
              </div>

              {/* Plagiarism Score LinearProgressBar */}
              <div className="space-y-2">
                <div className="flex items-center justify-between text-xs">
                  <span className="font-medium text-[#9CA3AF]">نسبة التشابه والانتحال (Plagiarism)</span>
                  <span className="font-bold text-white tabular-nums">{score}%</span>
                </div>
                <div className="h-2.5 w-full rounded-full bg-[#161822] border border-[#374151]/60 overflow-hidden">
                  <div
                    className={`h-full rounded-full transition-all duration-300 ${barColor}`}
                    style={{ width: `${Math.max(4, score)}%` }}
                  />
                </div>
                {score >= plagiarismThreshold && (
                  <div className="flex items-center gap-1.5 text-xs text-[#EF4444]">
                    <AlertTriangle className="h-3.5 w-3.5" />
                    <span>تتجاوز نسبة التشابه الحد المسموح ({plagiarismThreshold}%).</span>
                  </div>
                )}
              </div>
            </div>

            {/* Product Info */}
            <div className="rounded-2xl bg-[#0F0F14] border border-[#374151]/80 p-5 space-y-3.5">
              <h3 className="text-sm font-bold text-white">بيانات المنتج</h3>

              <div className="space-y-2.5 text-sm">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[#9CA3AF]">العنوان</span>
                  <span className="font-semibold text-white text-left">{item.title}</span>
                </div>
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[#9CA3AF]">البائع</span>
                  <span className="inline-flex items-center gap-1.5 font-medium text-white">
                    <User className="h-3.5 w-3.5 text-[#4E8EF7]" />
                    <span>{item.sellerName}</span>
                  </span>
                </div>
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[#9CA3AF]">السعر</span>
                  <span className="font-bold text-[#22C55E] tabular-nums">
                    {formatCurrencyEgp(item.price)}
                  </span>
                </div>
                <div className="flex items-center justify-between gap-2">
                  <span className="text-[#9CA3AF]">صافي البائع (87%) / عمولة RCZ (13%)</span>
                  <span className="text-xs text-[#9CA3AF] tabular-nums">
                    {formatCurrencyEgp(item.price * 0.87)} / {formatCurrencyEgp(item.price * 0.13)}
                  </span>
                </div>
                <div className="pt-2 border-t border-[#374151]/60">
                  <span className="block text-xs text-[#9CA3AF] mb-1">الوصف</span>
                  <p className="text-xs leading-relaxed text-gray-300">
                    {item.description || '—'}
                  </p>
                </div>
              </div>
            </div>
          </div>

          {/* Action Buttons */}
          <div className="pt-4 border-t border-[#374151]/70 flex items-center gap-3">
            <button
              type="button"
              disabled={isBusy}
              onClick={() => onApprove(item)}
              className="flex-1 rounded-xl bg-[#22C55E] py-3 px-4 text-sm font-bold text-white hover:bg-[#16A34A] disabled:opacity-50 transition-colors"
            >
              {isBusy ? 'جاري التنفيذ...' : 'قبول'}
            </button>
            <button
              type="button"
              disabled={isBusy}
              onClick={() => onRejectWithReason(item)}
              className="flex-1 rounded-xl bg-[#EF4444] py-3 px-4 text-sm font-bold text-white hover:bg-[#DC2626] disabled:opacity-50 transition-colors"
            >
              رفض مع سبب
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
