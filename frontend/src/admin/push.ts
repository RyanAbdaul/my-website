import { ref } from 'vue'
import { api } from '@/lib/api'
import type { PushSettings } from './types'

/**
 * Alerts on this phone or computer, also while the site is closed (Web Push).
 * On an iPhone they only exist once the admin panel was added to the Home Screen.
 */
export const pushSettings = ref<PushSettings>()
/** The push address of this browser, when alerts are on here. */
export const thisDevice = ref<string>()

export const pushSupported = 'serviceWorker' in navigator && 'PushManager' in window && 'Notification' in window
export const isIphone = /iPhone|iPad|iPod/.test(navigator.userAgent) || (navigator.userAgent.includes('Mac') && navigator.maxTouchPoints > 1)

function deviceName() {
  const agent = navigator.userAgent
  const device = /iPhone/.test(agent) ? 'iPhone' : isIphone ? 'iPad' : /Android/.test(agent) ? 'Android phone' : /Mac/.test(agent) ? 'Mac' : /Windows/.test(agent) ? 'Windows PC' : 'Computer'
  const browser = /Edg\//.test(agent) ? 'Edge' : /Firefox\//.test(agent) ? 'Firefox' : /Chrome\//.test(agent) ? 'Chrome' : 'Safari'
  return `${device}, ${browser}`
}
function bytes(base64url: string) {
  const text = atob(base64url.replace(/-/g, '+').replace(/_/g, '/'))
  return Uint8Array.from(text, (char) => char.charCodeAt(0))
}

export async function loadPush() {
  pushSettings.value = await api<PushSettings>('/admin/push')
  if (!pushSupported) return
  const registration = await navigator.serviceWorker.getRegistration('/admin')
  const endpoint = (await registration?.pushManager.getSubscription())?.endpoint
  // Both sides must agree, or alerts would look on while nothing arrives.
  thisDevice.value = pushSettings.value.devices.some((device) => device.endpoint === endpoint) ? endpoint : undefined
}

/** Must run from a tap: phones only then ask for permission. */
export async function turnOnPush() {
  if ((await Notification.requestPermission()) !== 'granted') throw new Error('Alerts are blocked. Allow notifications for this site in your phone’s settings, then try again.')
  await navigator.serviceWorker.register('/admin-sw.js', { scope: '/admin' })
  const registration = await navigator.serviceWorker.getRegistration('/admin')
  if (!registration) throw new Error('This browser could not start alerts.')
  await waitUntilActive(registration)
  const { publicKey } = pushSettings.value ?? (await api<PushSettings>('/admin/push'))
  await (await registration.pushManager.getSubscription())?.unsubscribe()
  const subscription = await registration.pushManager.subscribe({ userVisibleOnly: true, applicationServerKey: bytes(publicKey) })
  const { keys } = subscription.toJSON()
  pushSettings.value = await api<PushSettings>('/admin/push/subscriptions', {
    method: 'POST',
    body: JSON.stringify({ endpoint: subscription.endpoint, p256dh: keys?.p256dh, auth: keys?.auth, device: deviceName() }),
  })
  thisDevice.value = subscription.endpoint
}

function waitUntilActive(registration: ServiceWorkerRegistration) {
  const worker = registration.installing ?? registration.waiting
  if (registration.active || !worker) return Promise.resolve()
  return new Promise<void>((resolve) => worker.addEventListener('statechange', () => worker.state === 'activated' && resolve()))
}

export async function removeDevice(id: string, endpoint: string) {
  pushSettings.value = await api<PushSettings>(`/admin/push/subscriptions/${id}`, { method: 'DELETE' })
  if (endpoint !== thisDevice.value) return
  const registration = await navigator.serviceWorker.getRegistration('/admin')
  await (await registration?.pushManager.getSubscription())?.unsubscribe()
  thisDevice.value = undefined
}
