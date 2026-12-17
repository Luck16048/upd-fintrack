// Uwierzytelnianie tokenem Firebase (ID token z frontendu, nagłówek Authorization: Bearer ...).
// Rola użytkownika pochodzi z custom claim "role" (ustawia ją scripts/set-role.js).
import { ensureFirebase } from './firebase.js';

export async function authenticate(req, res, next) {
  const match = (req.headers.authorization ?? '').match(/^Bearer (.+)$/);
  if (!match) return res.status(401).json({ error: 'Brak tokenu' });
  try {
    ensureFirebase();
    const { getAuth } = await import('firebase-admin/auth');
    const decoded = await getAuth().verifyIdToken(match[1]);
    req.user = { uid: decoded.uid, email: decoded.email, role: decoded.role ?? 'user' };
    return next();
  } catch {
    return res.status(401).json({ error: 'Nieprawidłowy lub wygasły token' });
  }
}

// Tryb deweloperski (AUTH_ENABLED=false): każde żądanie traktowane jak administrator.
export function devUser(req, _res, next) {
  req.user = { uid: 'dev-user', email: 'dev@localhost', role: 'admin' };
  next();
}

export function requireRole(role) {
  return (req, res, next) =>
    req.user?.role === role ? next() : res.status(403).json({ error: 'Brak uprawnień' });
}
