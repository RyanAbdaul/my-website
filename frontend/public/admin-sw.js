// Shows the admin's alerts while the site is closed. It stores nothing and never touches page loading.
self.addEventListener('install', () => self.skipWaiting())
self.addEventListener('activate', (event) => event.waitUntil(self.clients.claim()))

self.addEventListener('push', (event) => {
  let alert = {}
  try {
    alert = event.data?.json() ?? {}
  } catch {
    // Phones block sites whose pushes show nothing, so show the general text below.
  }
  event.waitUntil(
    self.registration.showNotification(alert.title || 'Something new to review', {
      body: alert.body || '',
      icon: '/apple-touch-icon.png',
      tag: alert.link || 'admin',
      data: { link: alert.link || '/admin' },
    }),
  )
})

self.addEventListener('notificationclick', (event) => {
  event.notification.close()
  const target = new URL(event.notification.data?.link || '/admin', self.location.origin)
  if (target.origin !== self.location.origin) return
  event.waitUntil(
    (async () => {
      const open = await self.clients.matchAll({ type: 'window', includeUncontrolled: true })
      const admin = open.find((client) => new URL(client.url).pathname.startsWith('/admin'))
      if (!admin) return self.clients.openWindow(target.href)
      await admin.focus()
      admin.postMessage({ open: target.pathname + target.search })
    })(),
  )
})
