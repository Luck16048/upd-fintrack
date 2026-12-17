// Frontend FinTrack. Rozmawia z REST API Spring Boot: /health, /api/items, /api/uploads/sas.
const cfg = window.APP_CONFIG ?? {};

// GitHub Codespaces: każdy port ma własny adres https://<nazwa>-<port>.app.github.dev.
// Adresy typu http://localhost:8080 z konfiguracji zamieniamy na odpowiedni adres Codespace.
// (Port docelowy musi mieć w zakładce Ports widoczność „Public”.)
function publicUrl(url) {
  if (!url) return url;
  const m = location.hostname.match(/^(.+)-\d+\.(app\.github\.dev)$/);
  if (!m) return url;
  return url.replace(/^https?:\/\/(localhost|127\.0\.0\.1):(\d+)/, (_all, _host, port) => `https://${m[1]}-${port}.${m[2]}`);
}

const api = publicUrl(cfg.apiUrl ?? '').replace(/\/$/, '');
const $ = (id) => document.getElementById(id);

let getToken = async () => null;

async function apiFetch(path, options = {}) {
  const token = await getToken();
  const headers = { ...(options.headers ?? {}) };
  if (options.body != null) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${api}${path}`, { ...options, headers });
  if (!res.ok && res.status !== 204) {
    const body = await res.json().catch(() => ({}));
    throw new Error(body.error ?? `Błąd ${res.status}`);
  }
  return res.status === 204 ? null : res.json();
}

async function checkHealth() {
  try {
    const h = await apiFetch('/health');
    $('api-status').textContent = `ok (wersja ${h.version}, dane: ${h.store})`;
  } catch {
    $('api-status').textContent = 'niedostępne';
  }
}

async function loadItems() {
  const list = $('items');
  list.innerHTML = '';
  try {
    const items = await apiFetch('/api/items');
    if (!items.length) list.innerHTML = '<li>Brak elementów</li>';
    for (const item of items) {
      const li = document.createElement('li');
      const text = document.createElement('div');
      text.innerHTML = '<strong></strong><br><small></small>';
      text.querySelector('strong').textContent = item.title;
      text.querySelector('small').textContent =
        `${item.description ?? ''} ${item.fileName ? '· plik: ' + item.fileName : ''}`;
      const del = document.createElement('button');
      del.textContent = 'Usuń';
      del.onclick = async () => {
        await apiFetch(`/api/items/${item.id}`, { method: 'DELETE' });
        loadItems();
      };
      li.append(text, del);
      list.append(li);
    }
  } catch (err) {
    list.innerHTML = '';
    $('message').textContent = err.message;
  }
}

async function uploadFile(file) {
  const { uploadUrl, blobName } = await apiFetch('/api/uploads/sas', {
    method: 'POST',
    body: JSON.stringify({ fileName: file.name, contentType: file.type }),
  });
  const res = await fetch(publicUrl(uploadUrl), {
    method: 'PUT',
    headers: { 'x-ms-blob-type': 'BlockBlob', 'Content-Type': file.type },
    body: file,
  });
  if (!res.ok) throw new Error(`Upload nie powiódł się (${res.status})`);
  return blobName;
}

$('item-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const form = e.target;
  const data = new FormData(form);
  $('message').textContent = 'Zapisywanie...';
  try {
    const file = data.get('file');
    const fileName = file && file.size ? await uploadFile(file) : null;
    await apiFetch('/api/items', {
      method: 'POST',
      body: JSON.stringify({ title: data.get('title'), description: data.get('description'), fileName }),
    });
    form.reset();
    $('message').textContent = 'Zapisano.';
    loadItems();
  } catch (err) {
    $('message').textContent = err.message;
  }
});

async function initAuth() {
  if (!cfg.firebase) {
    $('user-email').textContent = 'tryb bez logowania';
    return loadItems();
  }
  const { initializeApp } = await import('https://www.gstatic.com/firebasejs/10.14.1/firebase-app.js');
  const { getAuth, onAuthStateChanged, signInWithPopup, signOut, GoogleAuthProvider, connectAuthEmulator } =
    await import('https://www.gstatic.com/firebasejs/10.14.1/firebase-auth.js');

  const auth = getAuth(initializeApp(cfg.firebase));
  if (cfg.authEmulator) connectAuthEmulator(auth, publicUrl(cfg.authEmulator));

  getToken = async () => (auth.currentUser ? auth.currentUser.getIdToken() : null);

  $('login-btn').onclick = () => signInWithPopup(auth, new GoogleAuthProvider());
  $('logout-btn').onclick = () => signOut(auth);

  onAuthStateChanged(auth, async (user) => {
    $('login-btn').hidden = !!user;
    $('logout-btn').hidden = !user;
    $('item-form').hidden = !user;
    if (user) {
      const token = await user.getIdTokenResult();
      $('user-email').textContent = `${user.email} (${token.claims.role ?? 'user'})`;
      loadItems();
    } else {
      $('user-email').textContent = '';
      $('items').innerHTML = '<li>Zaloguj się, aby zobaczyć dane</li>';
    }
  });
}

checkHealth();
initAuth();
