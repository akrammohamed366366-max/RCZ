import { useState, type FormEvent } from 'react';
import { AlertCircle, X } from 'lucide-react';
import type { MarketplaceItem, RejectionReasonOption } from '../types/admin';

interface RejectModalProps {
  item: MarketplaceItem | null;
  isSubmitting: boolean;
  onClose: () => void;
  onConfirmReject: (item: MarketplaceItem, reason: RejectionReasonOption, details: string) => Promise<void>;
}

const REJECTION_REASONS: RejectionReasonOption[] = [
  'محتوى مكرر',
  'بيانات تواصل',
  'جودة منخفضة',
  'محتوى مخالف',
  'أخرى',
];

export function RejectModal({
  item,
  isSubmitting,
  onClose,
  onConfirmReject,
}: RejectModalProps) {
  const [reason, setReason] = useState<RejectionReasonOption>('محتوى مكرر');
  const [details, setDetails] = useState('');
  const [validationError, setValidationError] = useState<string | null>(null);

  if (!item) return null;

  const handleSubmit = async (e: FormEvent) => {
    e.preventDefault();
    if (reason === 'أخرى' && !details.trim()) {
      setValidationError('يرجى كتابة التفاصيل الإضافية عند اختيار «أخرى».');
      return;
    }
    setValidationError(null);
    await onConfirmReject(item, reason, details.trim());
    setDetails('');
  };

  return (
    <div
      dir="rtl"
      role="dialog"
      aria-modal="true"
      aria-labelledby="reject-modal-title"
      className="fixed inset-0 z-[60] bg-black/75 backdrop-blur-xs flex items-center justify-center p-4"
    >
      <div className="w-full max-w-lg rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151] shadow-2xl overflow-hidden">
        <div className="px-6 py-4 border-b border-gray-200 dark:border-[#374151]/70 flex items-center justify-between">
          <div>
            <h3 id="reject-modal-title" className="text-base font-bold text-[#111827] dark:text-white">
              رفض المحتوى وإشعار البائع
            </h3>
            <p className="text-xs text-[#9CA3AF] mt-0.5 truncate max-w-[340px]">{item.title}</p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="rounded-lg p-1.5 text-[#9CA3AF] hover:bg-gray-100 dark:hover:bg-[#0F0F14]"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="p-6 space-y-4">
          <div>
            <label className="block text-xs font-semibold text-[#111827] dark:text-white mb-1.5">
              سبب الرفض
            </label>
            <select
              value={reason}
              onChange={(e) => setReason(e.target.value as RejectionReasonOption)}
              className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3.5 py-2.5 text-sm text-[#111827] dark:text-white focus:outline-none focus:border-[#EF4444]"
            >
              {REJECTION_REASONS.map((opt) => (
                <option key={opt} value={opt}>
                  {opt}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label className="block text-xs font-semibold text-[#111827] dark:text-white mb-1.5">
              تفاصيل إضافية
            </label>
            <textarea
              rows={4}
              value={details}
              onChange={(e) => setDetails(e.target.value)}
              placeholder="اكتب ملاحظات واضحة تساعد البائع على تعديل المحتوى..."
              className="w-full rounded-xl bg-[#F8F9FC] dark:bg-[#0F0F14] border border-gray-200 dark:border-[#374151] px-3.5 py-2.5 text-sm text-[#111827] dark:text-white placeholder:text-[#9CA3AF] focus:outline-none focus:border-[#EF4444]"
            />
          </div>

          {validationError && (
            <div className="flex items-center gap-2 rounded-xl bg-[#EF4444]/10 border border-[#EF4444]/40 px-3 py-2 text-xs text-[#EF4444]">
              <AlertCircle className="h-4 w-4 shrink-0" />
              <span>{validationError}</span>
            </div>
          )}

          <div className="pt-2 flex items-center gap-3">
            <button
              type="button"
              onClick={onClose}
              disabled={isSubmitting}
              className="flex-1 rounded-xl border border-gray-200 dark:border-[#374151] py-2.5 text-sm font-semibold text-[#6B7280] dark:text-[#9CA3AF] hover:text-[#111827] dark:hover:text-white transition-colors"
            >
              إلغاء
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="flex-1 rounded-xl bg-[#EF4444] py-2.5 text-sm font-bold text-white hover:bg-[#DC2626] disabled:opacity-50 transition-colors"
            >
              {isSubmitting ? 'جاري الرفض والإشعار...' : 'تأكيد الرفض وإرسال إشعار'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
