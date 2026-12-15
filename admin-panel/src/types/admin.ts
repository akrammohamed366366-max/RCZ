export type NavTabId =
  | 'dashboard'
  | 'review_queue'
  | 'published'
  | 'app_control'
  | 'cards'
  | 'withdrawals'
  | 'competitions'
  | 'reports'
  | 'users'
  | 'settings';

export type MarketplaceStatus = 'pending' | 'published' | 'rejected';

export type ReviewQueueTab = 'pending' | 'published' | 'rejected';

export type RejectionReasonOption =
  | 'محتوى مكرر'
  | 'بيانات تواصل'
  | 'جودة منخفضة'
  | 'محتوى مخالف'
  | 'أخرى';

export interface MarketplaceItem {
  id: string;
  title: string;
  subject: string;
  description: string;
  moreDescription?: string;
  price: number;
  sellerId: string;
  sellerName: string;
  sellerAvatar?: string;
  sellerBadge?: 'ELITE' | 'TOP' | 'VERIFIED' | 'NEW' | string;
  coverUrl: string;
  fileUrl: string;
  status: MarketplaceStatus;
  rejectionReason: string | null;
  salesCount: number;
  rating: number;
  reviewCount: number;
  submittedAtMillis: number;
  publishedAtMillis: number | null;
  pagesMeta?: string;
  formatMeta?: string;
  featured?: boolean;
  plagiarismPercent?: number;
  similarDetected?: boolean;
}

export interface OrderRecord {
  id: string;
  buyerId: string;
  sellerId: string;
  productId: string;
  amount: number;
  sellerEarnings: number;
  rczCommission: number;
  status: string;
  createdAtMillis: number;
}

export interface UserRecord {
  uid: string;
  name: string;
  email: string;
  plan: 'free' | 'premium';
  role: 'user' | 'admin';
  coins: number;
  withdrawableEgp: number;
  suspended: boolean;
  avatarUrl?: string;
  sellerSalesCount?: number;
  sellerEarningsEgp?: number;
  totalCardsStudied?: number;
  createdAtMillis: number;
}

export interface AdminReportRecord {
  id: string;
  reason?: string;
  details?: string;
  targetId?: string;
  productId?: string;
  reporterId?: string;
  status?: 'open' | 'resolved' | 'dismissed' | string;
  notes?: string;
  createdAtMillis: number;
}

export interface BugReportRecord {
  id: string;
  reporterId: string;
  category: string;
  title: string;
  description: string;
  deviceInfo: string;
  status: 'open' | 'resolved' | string;
  createdAtMillis: number;
}

export interface AdminLogRecord {
  id: string;
  adminId: string;
  action: string;
  targetId?: string;
  notes?: string;
  createdAtMillis: number;
}

export interface AdminNotificationRecord {
  id: string;
  type: string;
  title: string;
  body: string;
  productId: string;
  sellerId: string;
  sellerName?: string;
  read: boolean;
  createdAtMillis: number;
}

export interface AdminSettingsConfig {
  commissionPercent: number;
  plagiarismWarningThreshold: number;
  autoScanContactInfo: boolean;
  requireManualPdfReview: boolean;
}

export interface AppGlobalConfig {
  appNameAr: string;
  appNameEn: string;
  taglineAr: string;
  taglineEn: string;
  appLogoUrl: string;
  splashBannerUrl: string;
  monthlyPriceEgp: number;
  annualPriceEgp: number;
  commissionPercent: number;
  minWithdrawalEgp: number;
  freeMaxDecks: number;
  freeMaxCards: number;
  welcomeCoins: number;
  defaultDailyGoal: number;
  marketplaceEnabled: boolean;
  aiGeneratorEnabled: boolean;
  competitionsEnabled: boolean;
  withdrawalsEnabled: boolean;
  registrationEnabled: boolean;
  maintenanceMode: boolean;
  maintenanceMessageAr: string;
  maintenanceMessageEn: string;
  announcementAr: string;
  announcementEn: string;
}

export interface StarterCardRecord {
  id: string;
  title: string;
  subject: string;
  question: string;
  answer: string;
  imageUrl: string;
  deckTitleAr: string;
  deckTitleEn: string;
  active: boolean;
  createdAtMillis: number;
}

export interface WithdrawalRecord {
  id: string;
  sellerId: string;
  amountEgp: number;
  methodLabel: string;
  accountMask: string;
  status: 'pending' | 'completed' | 'rejected' | string;
  createdAtMillis: number;
}

export interface TournamentRecord {
  id: string;
  title: string;
  status: 'upcoming' | 'active' | 'ended' | string;
  prizeCoins: number;
  participantsCount: number;
  isPremium: boolean;
  endTimeMillis: number;
}

export interface AiModerationCheck {
  hasContactInfo: boolean;
  contactMatches: string[];
  contactLabel: string;
  plagiarismScore: number;
}
