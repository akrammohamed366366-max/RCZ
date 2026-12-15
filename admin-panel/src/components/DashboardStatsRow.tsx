import { Clock, Coins, TrendingUp, UserPlus } from 'lucide-react';
import { formatCurrencyEgp } from '../lib/adminService';

interface DashboardStatsRowProps {
  todaySalesEgp: number;
  todayCommissionEgp: number;
  commissionPercent: number;
  pendingCount: number;
  newUsersToday: number;
}

export function DashboardStatsRow({
  todaySalesEgp,
  todayCommissionEgp,
  commissionPercent,
  pendingCount,
  newUsersToday,
}: DashboardStatsRowProps) {
  const cards = [
    {
      label: 'إجمالي المبيعات اليوم',
      value: formatCurrencyEgp(todaySalesEgp),
      sub: 'محدث لحظياً من الطلبات',
      icon: TrendingUp,
      accent: 'text-[#4E8EF7]',
      badgeBg: 'bg-[#4E8EF7]/15 text-[#4E8EF7]',
    },
    {
      label: 'عمولة RCZ اليوم',
      value: formatCurrencyEgp(todayCommissionEgp),
      sub: `${commissionPercent}% صافي عمولة المنصة`,
      icon: Coins,
      accent: 'text-[#22C55E]',
      badgeBg: 'bg-[#22C55E]/15 text-[#22C55E]',
    },
    {
      label: 'طلبات معلقة',
      value: String(pendingCount),
      sub: 'بانتظار مراجعة المشرف',
      icon: Clock,
      accent: 'text-[#F97316]',
      badgeBg: 'bg-[#F97316]/15 text-[#F97316]',
    },
    {
      label: 'مستخدمون جدد اليوم',
      value: String(newUsersToday),
      sub: 'تسجيلات اليوم في التطبيق',
      icon: UserPlus,
      accent: 'text-[#8B5CF6]',
      badgeBg: 'bg-[#8B5CF6]/15 text-[#8B5CF6]',
    },
  ];

  return (
    <section
      aria-label="إحصائيات لوحة الإدارة"
      className="grid grid-cols-1 sm:grid-cols-2 xl:grid-cols-4 gap-4"
    >
      {cards.map((card) => {
        const Icon = card.icon;
        return (
          <div
            key={card.label}
            className="rounded-2xl bg-white dark:bg-[#161822] border border-gray-200 dark:border-[#374151]/70 p-5 flex flex-col justify-between gap-3 shadow-sm"
          >
            <div className="flex items-center justify-between gap-2">
              <span className="text-xs font-medium text-[#6B7280] dark:text-[#9CA3AF]">
                {card.label}
              </span>
              <span className={`h-9 w-9 rounded-xl flex items-center justify-center ${card.badgeBg}`}>
                <Icon className="h-4 w-4" />
              </span>
            </div>
            <div>
              <div className={`text-2xl font-bold tabular-nums ${card.accent}`}>
                {card.value}
              </div>
              <div className="mt-1 text-[11px] text-[#9CA3AF]">{card.sub}</div>
            </div>
          </div>
        );
      })}
    </section>
  );
}
