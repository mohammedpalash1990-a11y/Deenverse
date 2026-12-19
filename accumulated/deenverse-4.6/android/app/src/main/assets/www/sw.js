const C='deenverse-v38';
self.addEventListener('install',e=>{e.waitUntil(caches.open(C).then(c=>c.addAll(['./','index.html','download.html','privacy.html','manifest.webmanifest','logo.png','icon-192.png','icon-512.png'])).then(()=>self.skipWaiting()))});
self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(ks=>Promise.all(ks.filter(k=>k!==C).map(k=>caches.delete(k)))).then(()=>self.clients.claim()))});
self.addEventListener('fetch',e=>{
  const u=new URL(e.request.url);
  if(['api.alquran.cloud','cdn.jsdelivr.net','api.aladhan.com','api.quran.com','fonts.googleapis.com','fonts.gstatic.com'].includes(u.hostname)){
    e.respondWith(caches.open(C).then(async c=>{const hit=await c.match(e.request);
      const net=fetch(e.request).then(r=>{if(r.ok||r.type==='opaque')c.put(e.request,r.clone());return r;}).catch(()=>hit);
      return hit||net;}));return;}
  if(u.pathname.endsWith('version.json'))return;
  if(u.origin===location.origin)e.respondWith(caches.match(e.request).then(h=>h||fetch(e.request)));
});
