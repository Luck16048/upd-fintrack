// Wspólna inicjalizacja Firebase Admin SDK.
// Lokalnie (emulator): wystarczy FIREBASE_PROJECT_ID + FIRESTORE_EMULATOR_HOST / FIREBASE_AUTH_EMULATOR_HOST.
// W chmurze (np. Azure): FIREBASE_SERVICE_ACCOUNT = zawartość pliku JSON konta usługi (jako sekret).
import { initializeApp, getApps, cert } from 'firebase-admin/app';

export function ensureFirebase() {
  if (getApps().length) return;
  const serviceAccount = process.env.FIREBASE_SERVICE_ACCOUNT;
  if (serviceAccount) {
    initializeApp({ credential: cert(JSON.parse(serviceAccount)) });
  } else {
    initializeApp({ projectId: process.env.FIREBASE_PROJECT_ID ?? 'demo-upd' });
  }
}
