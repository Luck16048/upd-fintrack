// Warstwa danych. STORE=memory (domyślnie, L2-L5) albo STORE=firestore (od L6).
// Zespół zmienia nazwę kolekcji i pola na te z własnej domeny (np. reservations).
import { randomUUID } from 'node:crypto';
import { ensureFirebase } from './firebase.js';

export function createStore(kind = process.env.STORE ?? 'memory') {
  return kind === 'firestore' ? createFirestoreStore() : createMemoryStore();
}

const visibleTo = (user) => (item) => user.role === 'admin' || item.ownerId === user.uid;
const byNewest = (a, b) => b.createdAt.localeCompare(a.createdAt);

export function createMemoryStore() {
  const items = new Map();
  return {
    kind: 'memory',
    async list(user) {
      return [...items.values()].filter(visibleTo(user)).sort(byNewest);
    },
    async get(id) {
      return items.get(id) ?? null;
    },
    async create(data) {
      const item = { id: randomUUID(), ...data, createdAt: new Date().toISOString() };
      items.set(item.id, item);
      return item;
    },
    async remove(id) {
      items.delete(id);
    },
  };
}

export function createFirestoreStore(collectionName = process.env.FIRESTORE_COLLECTION ?? 'items') {
  let collection;
  async function col() {
    if (!collection) {
      ensureFirebase();
      const { getFirestore } = await import('firebase-admin/firestore');
      collection = getFirestore().collection(collectionName);
    }
    return collection;
  }
  return {
    kind: 'firestore',
    async list(user) {
      const c = await col();
      const query = user.role === 'admin' ? c : c.where('ownerId', '==', user.uid);
      const snap = await query.limit(200).get();
      return snap.docs.map((d) => ({ id: d.id, ...d.data() })).sort(byNewest);
    },
    async get(id) {
      const doc = await (await col()).doc(id).get();
      return doc.exists ? { id: doc.id, ...doc.data() } : null;
    },
    async create(data) {
      const item = { ...data, createdAt: new Date().toISOString() };
      const ref = await (await col()).add(item);
      return { id: ref.id, ...item };
    },
    async remove(id) {
      await (await col()).doc(id).delete();
    },
  };
}
