import express from 'express';
import cors from 'cors';
import { createStore } from './store.js';
import { authenticate, devUser } from './auth.js';
import { createUploadRouter } from './uploads.js';

export function createApp({
  store = createStore(),
  authEnabled = process.env.AUTH_ENABLED === 'true',
} = {}) {
  const app = express();
  const startedAt = Date.now();
  const auth = authEnabled ? authenticate : devUser;

  app.use(cors({ origin: process.env.CORS_ORIGIN ? process.env.CORS_ORIGIN.split(',') : '*' }));
  app.use(express.json({ limit: '100kb' }));

  // Logowanie strukturalne: jedna linia JSON na żądanie (czytelne dla Azure Monitor / docker logs).
  app.use((req, res, next) => {
    const start = process.hrtime.bigint();
    res.on('finish', () => {
      const ms = Number(process.hrtime.bigint() - start) / 1e6;
      console.log(JSON.stringify({
        level: 'info', method: req.method, path: req.path, status: res.statusCode, ms: Math.round(ms),
      }));
    });
    next();
  });

  app.get('/health', (_req, res) => {
    res.json({
      status: 'ok',
      version: process.env.APP_VERSION ?? 'dev',
      store: store.kind,
      auth: authEnabled,
      uptimeSeconds: Math.round((Date.now() - startedAt) / 1000),
    });
  });

  app.get('/api/items', auth, async (req, res, next) => {
    try {
      res.json(await store.list(req.user));
    } catch (err) {
      next(err);
    }
  });

  app.post('/api/items', auth, async (req, res, next) => {
    const { title, description = '', fileName = null } = req.body ?? {};
    if (typeof title !== 'string' || !title.trim()) {
      return res.status(400).json({ error: 'Pole "title" jest wymagane' });
    }
    if (title.length > 200) {
      return res.status(400).json({ error: 'Pole "title" może mieć najwyżej 200 znaków' });
    }
    try {
      const item = await store.create({
        title: title.trim(),
        description: String(description).slice(0, 2000),
        fileName,
        ownerId: req.user.uid,
      });
      return res.status(201).json(item);
    } catch (err) {
      return next(err);
    }
  });

  app.delete('/api/items/:id', auth, async (req, res, next) => {
    try {
      const item = await store.get(req.params.id);
      if (!item) return res.status(404).json({ error: 'Nie znaleziono' });
      if (item.ownerId !== req.user.uid && req.user.role !== 'admin') {
        return res.status(403).json({ error: 'Brak uprawnień' });
      }
      await store.remove(item.id);
      return res.status(204).end();
    } catch (err) {
      return next(err);
    }
  });

  app.use('/api/uploads', auth, createUploadRouter());

  app.use((_req, res) => res.status(404).json({ error: 'Nie znaleziono' }));

  app.use((err, _req, res, _next) => {
    console.error(JSON.stringify({ level: 'error', msg: err.message, stack: err.stack }));
    res.status(500).json({ error: 'Błąd serwera' });
  });

  return app;
}
