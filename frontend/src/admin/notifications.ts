import { ref } from 'vue'
import { api } from '@/lib/api'
import { authToken } from '@/lib/auth'
import type { AdminNotification } from './types'
import { toast } from './ui'

/**
 * Live admin notifications over Server-Sent Events (read with fetch so the JWT can be sent).
 * Reconnects with backoff; a slow poll keeps the payment badge correct even if streaming is blocked.
 */
export const unread = ref(0)
export const items = ref<AdminNotification[]>([])
export const pendingPayments = ref(0)
/** Bumped whenever something payment-related happens, so open pages can refresh. */
export const paymentsVersion = ref(0)
export const pendingSubmissions = ref(0)
/** Projects that wait for a review. */
export const pendingProjects = ref(0)
/** Bumped when a new assignment submission or project arrives. */
export const submissionsVersion = ref(0)
/** New requests, and projects where a client waits for an answer. */
export const waitingClients = ref(0)
/** Bumped when a client asks for a service, writes or agrees. */
export const requestsVersion = ref(0)

const WAITING: Record<string, { value: number }> = { '/admin/payments': pendingPayments, '/admin/submissions': pendingSubmissions, '/admin/projects-to-review': pendingProjects, '/admin/requests': waitingClients }
/** How many things wait for the admin on these pages together. */
export const waitingOn = (pages: { to: string }[]) => pages.reduce((sum, page) => sum + (WAITING[page.to]?.value ?? 0), 0)

let controller: AbortController | null = null
let retryDelay = 3000
let pollTimer: ReturnType<typeof setInterval> | undefined
let baseTitle = ''

export async function refreshPending() {
  try {
    const [payments, submissions, projects, requests] = await Promise.all([
      api<{ totalItems: number }>('/admin/payments?status=PENDING&size=1'),
      api<{ totalItems: number }>('/admin/submissions?status=PENDING&size=1'),
      api<{ totalItems: number }>('/admin/project-submissions?status=PENDING&size=1'),
      api<{ count: number }>('/admin/service-requests/waiting'),
    ])
    pendingPayments.value = payments.totalItems
    pendingSubmissions.value = submissions.totalItems
    pendingProjects.value = projects.totalItems
    waitingClients.value = requests.count
  } catch {
    /* ignore: shown on next refresh */
  }
}

export async function loadNotifications() {
  const [list, count] = await Promise.all([
    api<AdminNotification[]>('/admin/notifications?limit=30'),
    api<{ unread: number }>('/admin/notifications/unread-count'),
  ])
  items.value = list
  setUnread(count.unread)
}

export async function markRead(notification: AdminNotification) {
  if (notification.read) return
  notification.read = true
  setUnread(Math.max(0, unread.value - 1))
  await api(`/admin/notifications/${notification.id}/read`, { method: 'POST' }).catch(() => undefined)
}

export async function markAllRead() {
  items.value.forEach((item) => (item.read = true))
  setUnread(0)
  await api('/admin/notifications/read-all', { method: 'POST' }).catch(() => undefined)
}

export function startNotifications() {
  if (controller) return
  baseTitle = document.title
  void loadNotifications().catch(() => undefined)
  void refreshPending()
  pollTimer = setInterval(refreshPending, 60_000)
  if ('Notification' in window && Notification.permission === 'default') void Notification.requestPermission()
  void connect()
}

export function stopNotifications() {
  controller?.abort()
  controller = null
  clearInterval(pollTimer)
  document.title = baseTitle || document.title
}

async function connect() {
  controller = new AbortController()
  const signal = controller.signal
  try {
    const response = await fetch('/api/admin/notifications/stream', {
      headers: { Authorization: `Bearer ${authToken.value}`, Accept: 'text/event-stream' },
      signal,
    })
    if (!response.ok || !response.body) throw new Error(`stream ${response.status}`)
    retryDelay = 3000
    const reader = response.body.pipeThrough(new TextDecoderStream()).getReader()
    let buffer = ''
    for (;;) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += value
      let boundary: number
      while ((boundary = buffer.indexOf('\n\n')) >= 0) {
        handleEvent(buffer.slice(0, boundary))
        buffer = buffer.slice(boundary + 2)
      }
    }
  } catch {
    if (signal.aborted) return
  }
  if (signal.aborted || !authToken.value) return
  controller = null
  setTimeout(() => {
    if (!controller && authToken.value) void connect()
  }, retryDelay)
  retryDelay = Math.min(retryDelay * 2, 30_000)
}

function handleEvent(raw: string) {
  let name = 'message'
  const data: string[] = []
  for (const line of raw.split('\n')) {
    if (line.startsWith('event:')) name = line.slice(6).trim()
    else if (line.startsWith('data:')) data.push(line.slice(5).trimStart())
  }
  if (!data.length) return
  const payload = JSON.parse(data.join('\n'))
  if (name === 'unread') setUnread(payload.unread)
  if (name === 'notification') {
    const notification = payload as AdminNotification
    items.value = [notification, ...items.value.filter((item) => item.id !== notification.id)].slice(0, 30)
    setUnread(unread.value + 1)
    toast(notification.title, 'info')
    if (notification.type.startsWith('PAYMENT')) paymentsVersion.value++
    if (notification.type.startsWith('ASSIGNMENT') || notification.type.startsWith('PROJECT')) submissionsVersion.value++
    if (notification.type.startsWith('SERVICE')) requestsVersion.value++
    void refreshPending()
    void showWhileHidden(notification)
  }
}

/** For computers without phone-style alerts; with them, the same news already arrives that way. */
async function showWhileHidden(notification: AdminNotification) {
  if (!('Notification' in window) || Notification.permission !== 'granted' || !document.hidden) return
  const registration = await navigator.serviceWorker?.getRegistration('/admin')
  if (await registration?.pushManager?.getSubscription()) return
  new Notification(notification.title, { body: notification.body ?? undefined, tag: notification.id })
}

function setUnread(count: number) {
  unread.value = count
  if (!baseTitle) baseTitle = document.title
  document.title = count ? `(${count}) ${baseTitle}` : baseTitle
}
