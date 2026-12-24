import type { Router } from 'vue-router'
import { authToken, isAdmin } from './auth'

/**
 * Tells the server which pages are opened and which buttons are pressed, for the admin's log. Never what someone types,
 * and nothing about the admin. The visit id is random and is gone when the tab closes, so it can't follow anyone around.
 */
type Event = { type: 'VIEW' | 'CLICK' | 'SIGN_OUT'; label?: string; path?: string; at: number }

const KEY = 'visit'
const EVERY = 5_000
const MOST = 40
let queue: Event[] = []
let timer: ReturnType<typeof setTimeout> | undefined

function makeId() {
  // randomUUID only exists on https and localhost.
  return crypto.randomUUID?.() ?? Array.from(crypto.getRandomValues(new Uint8Array(16)), (byte) => byte.toString(16).padStart(2, '0')).join('')
}
export const visitId = (() => {
  try {
    const known = sessionStorage.getItem(KEY)
    if (known) return known
    const id = makeId()
    sessionStorage.setItem(KEY, id)
    return id
  } catch {
    return makeId()
  }
})()

/** The address of a client's project is also its key, so it stays out of the log. */
const safePath = (path: string) => path.replace(/^(\/services\/(?:project|pay))\/.+/, '$1/…')

function flush() {
  clearTimeout(timer)
  timer = undefined
  // They wait a little to travel together, so each says how long ago it was.
  const events = queue.splice(0, MOST).map(({ at, ...event }) => ({ ...event, ago: Math.min(600_000, Math.round(performance.now() - at)) }))
  if (!events.length) return
  const headers: Record<string, string> = { 'Content-Type': 'application/json', 'X-Visit': visitId }
  if (authToken.value) headers.Authorization = `Bearer ${authToken.value}`
  // keepalive: still arrives when the page is being closed. It is only a log, so a failure is ignored.
  void fetch('/api/site/events', { method: 'POST', headers, body: JSON.stringify({ events }), keepalive: true }).catch(() => undefined)
}
function add(event: Omit<Event, 'at'>) {
  if (location.pathname.startsWith('/admin') || queue.length >= MOST) return
  queue.push({ ...event, path: safePath(location.pathname), at: performance.now() })
  timer ??= setTimeout(send, EVERY)
}
function send() {
  if (isAdmin.value) queue = []
  flush()
}

/** Before the token is thrown away, so the log knows who left. */
export function trackSignOut() {
  queue.push({ type: 'SIGN_OUT', at: performance.now() })
  flush()
}

export function startTracking(router: Router) {
  router.afterEach((to, from) => {
    if (to.path === from.path && from.matched.length) return
    // The page sets its own title once it has loaded.
    setTimeout(() => location.pathname === to.path && add({ type: 'VIEW', label: document.title.replace(/ · Ryan Abdaul$/, '').slice(0, 200) }), 1500)
  })
  document.addEventListener('click', (event) => {
    const pressed = (event.target as Element | null)?.closest?.('a, button, summary, label, [role="button"]')
    if (!pressed || pressed.closest('.admin')) return
    const words = pressed.getAttribute('aria-label') || (pressed as HTMLElement).innerText || pressed.getAttribute('title') || ''
    const label = words.replace(/\s+/g, ' ').trim().slice(0, 80)
    if (label) add({ type: 'CLICK', label })
  }, true)
  window.addEventListener('pagehide', send)
}
