import { initializeApp, getApps, type FirebaseApp } from 'firebase/app';
import { getAuth, GoogleAuthProvider, type Auth } from 'firebase/auth';
import { getFirestore, type Firestore } from 'firebase/firestore';
import { getStorage, type FirebaseStorage } from 'firebase/storage';
import type { AiModerationCheck, MarketplaceItem } from '../types/admin';

export interface FirebaseRuntimeConfig {
  apiKey: string;
  authDomain: string;
  projectId: string;
  storageBucket: string;
  messagingSenderId: string;
  appId: string;
  databaseId: string;
}

const DEFAULT_PROJECT_ID = 'misaha-edu';
const DEFAULT_DATABASE_ID = 'ai-studio-android-rcz-e7fc9792-aed3-4eda-937e-26f53ed81b85';

export function readEnvFirebaseConfig(): FirebaseRuntimeConfig | null {
  const apiKey = (import.meta.env.VITE_FIREBASE_API_KEY as string | undefined)?.trim() ?? '';
  const appId = (import.meta.env.VITE_FIREBASE_APP_ID as string | undefined)?.trim() ?? '';
  if (!apiKey) {
    return null;
  }
  const projectId =
    (import.meta.env.VITE_FIREBASE_PROJECT_ID as string | undefined)?.trim() || DEFAULT_PROJECT_ID;
  return {
    apiKey,
    authDomain:
      (import.meta.env.VITE_FIREBASE_AUTH_DOMAIN as string | undefined)?.trim() ||
      `${projectId}.firebaseapp.com`,
    projectId,
    storageBucket:
      (import.meta.env.VITE_FIREBASE_STORAGE_BUCKET as string | undefined)?.trim() ||
      `${projectId}.firebasestorage.app`,
    messagingSenderId:
      (import.meta.env.VITE_FIREBASE_MESSAGING_SENDER_ID as string | undefined)?.trim() ||
      '1053479652441',
    appId,
    databaseId:
      (import.meta.env.VITE_FIREBASE_DATABASE_ID as string | undefined)?.trim() ||
      DEFAULT_DATABASE_ID,
  };
}

export async function resolveFirebaseConfig(): Promise<FirebaseRuntimeConfig | null> {
  const envCfg = readEnvFirebaseConfig();
  if (envCfg) return envCfg;

  try {
    const res = await fetch('/__/firebase/init.json', { cache: 'no-store' });
    if (!res.ok) return null;
    const json = (await res.json()) as Partial<FirebaseRuntimeConfig>;
    if (!json.apiKey || !json.projectId) return null;
    return {
      apiKey: json.apiKey,
      authDomain: json.authDomain || `${json.projectId}.firebaseapp.com`,
      projectId: json.projectId,
      storageBucket: json.storageBucket || `${json.projectId}.firebasestorage.app`,
      messagingSenderId: json.messagingSenderId || '1053479652441',
      appId: json.appId || '',
      databaseId: DEFAULT_DATABASE_ID,
    };
  } catch {
    return null;
  }
}

export interface FirebaseHandles {
  app: FirebaseApp;
  auth: Auth;
  db: Firestore;
  storage: FirebaseStorage;
  googleProvider: GoogleAuthProvider;
  config: FirebaseRuntimeConfig;
}

let cachedHandles: FirebaseHandles | null = null;

export function initFirebaseHandles(config: FirebaseRuntimeConfig): FirebaseHandles {
  if (cachedHandles) return cachedHandles;
  const app =
    getApps().length > 0
      ? getApps()[0]
      : initializeApp({
          apiKey: config.apiKey,
          authDomain: config.authDomain,
          projectId: config.projectId,
          storageBucket: config.storageBucket,
          messagingSenderId: config.messagingSenderId,
          appId: config.appId || undefined,
        });
  const auth = getAuth(app);
  const db = getFirestore(app, config.databaseId);
  const storage = getStorage(app);
  const googleProvider = new GoogleAuthProvider();
  googleProvider.setCustomParameters({ prompt: 'select_account' });
  cachedHandles = { app, auth, db, storage, googleProvider, config };
  return cachedHandles;
}

export function sanitizeExternalUrl(rawUrl: string | null | undefined): string | null {
  if (!rawUrl || typeof rawUrl !== 'string') return null;
  const trimmed = rawUrl.trim();
  if (!trimmed) return null;
  try {
    const parsed = new URL(trimmed);
    if (parsed.protocol === 'https:' || parsed.protocol === 'http:') {
      return parsed.toString();
    }
    return null;
  } catch {
    return null;
  }
}

export function isPdfUrl(url: string | null): boolean {
  if (!url) return false;
  const lower = url.toLowerCase();
  return lower.includes('.pdf') || lower.includes('alt=media');
}

const CONTACT_PATTERNS: Array<{ label: string; regex: RegExp }> = [
  { label: 'رقم هاتف', regex: /(?:\+?20|0)?1[0125][0-9]{8}|\+?\d[\d\s\-]{8,14}\d/g },
  { label: 'بريد إلكتروني', regex: /[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/g },
  { label: 'رابط تواصل', regex: /(?:wa\.me|t\.me|telegram\.me|facebook\.com|instagram\.com|whatsapp)/gi },
  { label: 'معرف تواصل', regex: /(?:^|\s)@[a-zA-Z0-9_]{3,}/g },
];

export function analyzeMarketplaceItem(item: MarketplaceItem): AiModerationCheck {
  const corpus = [item.title, item.description, item.moreDescription ?? ''].join(' ');
  const contactMatches: string[] = [];

  for (const rule of CONTACT_PATTERNS) {
    const found = corpus.match(rule.regex);
    if (found && found.length > 0) {
      contactMatches.push(`${rule.label} (${found[0].trim()})`);
    }
  }

  const hasContactInfo = contactMatches.length > 0;
  const baseScore =
    typeof item.plagiarismPercent === 'number'
      ? Math.max(0, Math.min(100, Math.round(item.plagiarismPercent)))
      : item.similarDetected
        ? 32
        : 4;

  return {
    hasContactInfo,
    contactMatches,
    contactLabel: hasContactInfo ? 'تحذير: محتوى مشبوه' : 'لا توجد بيانات تواصل',
    plagiarismScore: baseScore,
  };
}
