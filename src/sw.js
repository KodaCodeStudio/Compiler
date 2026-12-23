const APP='app-__V__';
self.addEventListener('install',()=>self.skipWaiting());
self.addEventListener('activate',e=>e.waitUntil((async()=>{
  for(const k of await caches.keys()) if(k.startsWith('app-')&&k!==APP) await caches.delete(k);
  await clients.claim();
})()));
self.addEventListener('fetch',e=>{
  const r=e.request;
  if(r.method!=='GET'||!r.url.startsWith('http'))return;
  e.respondWith((async()=>{
    const hit=await caches.match(r);
    if(hit)return hit;
    const res=await fetch(r);
    if(res.status===200){const c=await caches.open(APP);e.waitUntil(c.put(r,res.clone()).catch(()=>{}));}
    return res;
  })());
});
