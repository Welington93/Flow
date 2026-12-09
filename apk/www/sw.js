/* Flow PWA service worker — v3. Bump CACHE when shipping a new version. */
const CACHE = 'flow-pwa-v3';
const ASSETS = ['./', './index.html', './styles.css', './app.js', './manifest.webmanifest',
  './icons/icon.svg',
  './assets/realm-map-top.webp', './assets/biome-cidade.webp', './assets/biome-deserto.webp',
  './assets/biome-floresta.webp', './assets/biome-montanha.webp', './assets/biome-planicie.webp',
  './assets/interior-arena.webp', './assets/interior-biblioteca.webp', './assets/interior-capela.webp',
  './assets/interior-casa.webp', './assets/interior-jardim.webp', './assets/interior-mercado.webp',
  './assets/interior-oficina.webp', './assets/interior-taverna.webp', './assets/interior-tesouro.webp',
  './assets/avatar-trickster.webp', './assets/trickster-iso.webp', './assets/trickster-iso-walk.webp',
  './assets/scene-estudo.webp', './assets/scene-treino.webp', './assets/scene-trabalho.webp',
  './assets/scene-oracao.webp', './assets/scene-cozinha.webp', './assets/scene-limpeza.webp',
  './assets/scene-preparacao.webp', './assets/scene-hidro.webp', './assets/scene-organizar-cozinha.webp',
  './assets/scene-deslocamento.webp', './assets/scene-descanso.webp', './assets/scene-refeicao-recuperacao.webp',
  './assets/scene-preparar-dormir-recuperacao.webp', './assets/scene-geral-livre.webp'];
self.addEventListener('install', (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(ASSETS)).then(() => self.skipWaiting()));
});
self.addEventListener('activate', (e) => {
  e.waitUntil(caches.keys().then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k)))).then(() => self.clients.claim()));
});
self.addEventListener('fetch', (e) => {
  if (e.request.method !== 'GET') return;
  e.respondWith(caches.match(e.request, {ignoreSearch: true}).then((hit) => hit || fetch(e.request).then((res) => {
    const copy = res.clone();
    caches.open(CACHE).then((c) => c.put(e.request, copy));
    return res;
  }).catch(() => caches.match('./index.html'))));
});
