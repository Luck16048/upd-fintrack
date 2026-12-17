import { test } from 'node:test';
import assert from 'node:assert/strict';
import request from 'supertest';
import { createApp } from '../src/app.js';
import { createMemoryStore } from '../src/store.js';

const newApp = () => createApp({ store: createMemoryStore(), authEnabled: false });

test('GET /health zwraca status ok', async () => {
  const res = await request(newApp()).get('/health');
  assert.equal(res.status, 200);
  assert.equal(res.body.status, 'ok');
});

test('POST /api/items tworzy element i GET go zwraca', async () => {
  const app = newApp();
  const created = await request(app).post('/api/items').send({ title: 'Sala 101' });
  assert.equal(created.status, 201);
  assert.equal(created.body.title, 'Sala 101');

  const list = await request(app).get('/api/items');
  assert.equal(list.status, 200);
  assert.equal(list.body.length, 1);
});

test('POST /api/items bez tytułu zwraca 400', async () => {
  const res = await request(newApp()).post('/api/items').send({ description: 'brak tytułu' });
  assert.equal(res.status, 400);
});

test('DELETE nieistniejącego elementu zwraca 404', async () => {
  const res = await request(newApp()).delete('/api/items/nie-ma');
  assert.equal(res.status, 404);
});

test('upload bez skonfigurowanego magazynu zwraca 503', async () => {
  const saved = process.env.STORAGE_CONNECTION_STRING;
  delete process.env.STORAGE_CONNECTION_STRING;
  const res = await request(newApp()).post('/api/uploads/sas').send({ fileName: 'a.png' });
  assert.equal(res.status, 503);
  if (saved) process.env.STORAGE_CONNECTION_STRING = saved;
});

test('z włączonym logowaniem żądanie bez tokenu zwraca 401', async () => {
  const app = createApp({ store: createMemoryStore(), authEnabled: true });
  const res = await request(app).get('/api/items');
  assert.equal(res.status, 401);
});
