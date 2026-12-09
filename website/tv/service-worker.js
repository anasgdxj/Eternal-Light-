const CACHE_NAME = "noor-tv-v1.3.1";
const APP_ASSETS = [
  "./",
  "./index.html",
  "./tv.css",
  "./tv.js",
  "./manifest.webmanifest",
  "./data/quran-uthmani.txt",
  "./data/quran-metadata.xml",
  "./data/TANZIL_NOTICE.txt",
  "../assets/mark.svg"
];
const CACHE_URLS = new Set(
  APP_ASSETS.map(asset => new URL(asset, self.registration.scope).href)
);

self.addEventListener("install", event => {
  event.waitUntil(
    caches.open(CACHE_NAME)
      .then(cache => cache.addAll(APP_ASSETS))
      .then(() => self.skipWaiting())
  );
});

self.addEventListener("activate", event => {
  event.waitUntil(
    caches.keys()
      .then(keys => Promise.all(
        keys
          .filter(key => key.startsWith("noor-tv-") && key !== CACHE_NAME)
          .map(key => caches.delete(key))
      ))
      .then(() => self.clients.claim())
  );
});

self.addEventListener("fetch", event => {
  const request = event.request;
  if (request.method !== "GET") return;

  const requestUrl = new URL(request.url);
  if (requestUrl.origin !== self.location.origin || !CACHE_URLS.has(requestUrl.href)) return;

  event.respondWith(
    caches.match(request).then(cached => {
      if (cached) return cached;
      return fetch(request).then(response => {
        const cacheControl = response.headers.get("Cache-Control") || "";
                const mustNotCache = /(?:^|,)\s*(?:no-store|private)\b/i.test(cacheControl);
        if (response.ok && !mustNotCache) {
          const copy = response.clone();
          caches.open(CACHE_NAME).then(cache => cache.put(request, copy));
        }
        return response;
      });
    })
  );
});
