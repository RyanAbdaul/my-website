<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import HumanCheck from '@/components/site/HumanCheck.vue'
import { authToken, currentUser, isAdmin, setAuthToken, signOut, verifyAdminAccess } from '@/lib/auth'
import { useHumanCheck } from '@/lib/humanCheck'
import { siteClosed } from '@/lib/siteStatus'
import { trackSignOut } from '@/lib/track'
import ConfirmHost from './components/ConfirmHost.vue'
import NotificationBell from './components/NotificationBell.vue'
import ToastHost from './components/ToastHost.vue'
import { pendingPayments, pendingSubmissions, startNotifications, stopNotifications, waitingClients } from './notifications'
import { errorMessage } from './ui'
import './admin.css'

const route = useRoute()
const router = useRouter()
const checking = ref(true)
const email = ref('')
const password = ref('')
const remember = ref(true)
const loginError = ref('')
const signingIn = ref(false)
const menuOpen = ref(false)
const { siteKey, answer, box, load, send } = useHumanCheck()

const nav = [
  { to: '/admin', label: 'Today', icon: 'M3 12l9-8 9 8M5 10v10h14V10', exact: true },
  { to: '/admin/payments', label: 'Payments', icon: 'M3 7h18v10H3zM3 11h18M7 15h3', badge: 'payments' },
  { to: '/admin/submissions', label: 'Review code', icon: 'M9 5h6M9 3h6v4H9zM6 5H5v16h14V5h-1M9 13l2 2 4-4', badge: 'submissions' },
  { to: '/admin/requests', label: 'Clients', icon: 'M4 5h16v11H9l-5 4zM8 9h8M8 12h5', badge: 'requests' },
  { to: '/admin/service-prices', label: 'Services', icon: 'M4 4h8l8 8-8 8-8-8zM8 8v.01' },
  { to: '/admin/students', label: 'Students', icon: 'M16 19v-1a4 4 0 0 0-8 0v1M12 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6M20 19v-1a3 3 0 0 0-2-2.8M16 5.2a3 3 0 0 1 0 5.6' },
  { to: '/admin/courses', label: 'Courses', icon: 'M4 5h16v11H4zM8 20h8M12 16v4M10 8.5v4l3.5-2z' },
  { to: '/admin/access-codes', label: 'Access codes', icon: 'M15 7a4 4 0 1 1-3.9 5H8v3H5v-3H3V10h8.1A4 4 0 0 1 15 7z' },
  { to: '/admin/translations', label: 'Translations', icon: 'M4 6h9M8.5 4v2M11 6c-1 4-4 7-7 8M6 9c1 2 3 4 5 5M12 20l4-9 4 9M13.5 17h5' },
  { to: '/admin/articles', label: 'Articles', icon: 'M5 4h10l4 4v12H5zM14 4v5h5M8 13h8M8 17h6' },
  { to: '/admin/events', label: 'Events', icon: 'M4 6h16v14H4zM4 10h16M8 3v4M16 3v4M9 15l2 2 4-4' },
  { to: '/admin/pins', label: 'Pins', icon: 'M9 3h6l-1 6 4 4H6l4-4zM12 13v8' },
  { to: '/admin/feeds', label: 'Feeds', icon: 'M7 3h10v18H7zM11 9.5v5l4-2.5z' },
  { to: '/admin/home-page', label: 'Home page art', icon: 'M4 5h16v14H4zM8 15l3-3 3 3 2-2 4 4M9 9.5a1 1 0 1 0 0-.01' },
  { to: '/admin/portfolio', label: 'Portfolio', icon: 'M4 8h16v11H4zM9 8V5h6v3' },
  { to: '/admin/social', label: 'Social links', icon: 'M10 14l4-4M8.5 11.5l-2 2a3 3 0 0 0 4 4l2-2M15.5 12.5l2-2a3 3 0 0 0-4-4l-2 2' },
  { to: '/admin/profile', label: 'Profile & LinkedIn', icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8M4 21a8 8 0 0 1 16 0' },
  { to: '/admin/activity', label: 'Log', icon: 'M12 7v5l3 2M4 12a8 8 0 1 0 2.5-5.8M4 4v4h4' },
  { to: '/admin/site-status', label: 'Open or closed', icon: 'M5 21V4h14v17M3 21h18M14.5 12v.01' },
  { to: '/admin/trash', label: 'Trash', icon: 'M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13' },
]

/** The bar at the bottom of a phone: what is used every day, within reach of the thumb. */
const bar = [
  { to: '/admin', label: 'Today', icon: 'M3 12l9-8 9 8M5 10v10h14V10', exact: true },
  { to: '/admin/payments', label: 'Payments', icon: 'M3 7h18v10H3zM3 11h18M7 15h3', count: pendingPayments },
  { to: '/admin/submissions', label: 'Review', icon: 'M8 7l-5 5 5 5M16 7l5 5-5 5', count: pendingSubmissions },
  { to: '/admin/add', label: 'Add', icon: 'M12 5v14M5 12h14' },
]

function isActive(item: { to: string; exact?: boolean }) {
  return item.exact ? route.path === item.to : route.path.startsWith(item.to)
}

async function signIn() {
  signingIn.value = true
  loginError.value = ''
  try {
    const auth = await send<{ token: string; role: string }>('/auth/login', { email: email.value, password: password.value })
    setAuthToken(auth.token, auth.role, remember.value)
    if (!(await verifyAdminAccess())) {
      signOut()
      box.value?.again()
      throw new Error('This account is not an administrator.')
    }
    password.value = ''
  } catch (reason) {
    loginError.value = errorMessage(reason)
  } finally {
    signingIn.value = false
  }
}

function logOut() {
  stopNotifications()
  trackSignOut()
  signOut()
}

watch(isAdmin, (admin) => (admin ? startNotifications() : stopNotifications()))
/** The form is about to show, now or after signing out. */
watch(() => !checking.value && !isAdmin.value, (form) => form && void load())
watch(() => route.fullPath, () => (menuOpen.value = false))

/** An alert was tapped while the admin panel was already open. */
function onAlertOpened(event: MessageEvent) {
  const path = (event.data as { open?: unknown } | null)?.open
  if (typeof path === 'string' && path.startsWith('/admin')) void router.push(path)
}
/** Lets phones install the admin panel, not the public site, on the Home Screen. */
const manifest = Object.assign(document.createElement('link'), { rel: 'manifest', href: '/admin.webmanifest' })
/** Draws up to the edges of an iPhone, so the bottom bar can sit right above the home line. */
const viewport = document.querySelector<HTMLMetaElement>('meta[name=viewport]')
const publicViewport = viewport?.content ?? ''
onMounted(() => {
  document.head.append(manifest)
  if (viewport) viewport.content = `${publicViewport}, viewport-fit=cover`
  navigator.serviceWorker?.addEventListener('message', onAlertOpened)
})
onBeforeUnmount(() => {
  manifest.remove()
  if (viewport) viewport.content = publicViewport
  navigator.serviceWorker?.removeEventListener('message', onAlertOpened)
})

onMounted(async () => {
  if (authToken.value) await verifyAdminAccess()
  checking.value = false
  if (isAdmin.value) startNotifications()
})
onBeforeUnmount(stopNotifications)
</script>

<template>
  <div class="admin">
    <div v-if="checking" class="center"><div class="a-skeleton" style="width: 220px; height: 18px" /></div>

    <main v-else-if="!isAdmin" class="center">
      <form class="a-card a-card-pad login" @submit.prevent="signIn">
        <p class="a-small" style="color: var(--color-accent); font-weight: 700; margin: 0">Ryan Abdaul</p>
        <h1 style="margin: 6px 0 4px">Admin sign in</h1>
        <p class="a-muted" style="margin: 0 0 20px">Manage courses, payments and students.</p>
        <div class="a-field">
          <label class="a-label" for="admin-email">Email</label>
          <input id="admin-email" v-model="email" class="a-input" type="email" autocomplete="username" required />
        </div>
        <div class="a-field">
          <label class="a-label" for="admin-password">Password</label>
          <input id="admin-password" v-model="password" class="a-input" type="password" autocomplete="current-password" required />
        </div>
        <label class="a-check" style="margin-top: 14px"><input v-model="remember" type="checkbox" />Stay signed in on this device for a day</label>
        <HumanCheck v-if="siteKey" ref="box" v-model="answer" :site-key="siteKey" />
        <p v-if="loginError" style="color: var(--a-danger); margin: 12px 0 0">{{ loginError }}</p>
        <button class="a-btn a-btn-primary" style="width: 100%; margin-top: 18px; padding: 11px" :disabled="signingIn">
          {{ signingIn ? 'Signing in…' : 'Sign in' }}
        </button>
        <RouterLink to="/" class="a-small a-muted" style="display: block; margin-top: 16px; text-align: center">← Back to the website</RouterLink>
      </form>
    </main>

    <div v-else class="shell" :class="{ 'menu-open': menuOpen }">
      <aside class="sidebar">
        <RouterLink to="/admin" class="brand">Ryan Abdaul<span>Admin</span></RouterLink>
        <nav>
          <RouterLink v-for="item in nav" :key="item.to" :to="item.to" class="nav-item" :class="{ active: isActive(item) }">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="item.icon" /></svg>
            <span>{{ item.label }}</span>
            <span v-if="item.badge === 'payments' && pendingPayments" class="a-count" :title="`${pendingPayments} waiting for review`">{{ pendingPayments }}</span>
            <span v-if="item.badge === 'submissions' && pendingSubmissions" class="a-count" :title="`${pendingSubmissions} assignments to review`">{{ pendingSubmissions }}</span>
            <span v-if="item.badge === 'requests' && waitingClients" class="a-count" :title="`${waitingClients} waiting for you`">{{ waitingClients }}</span>
          </RouterLink>
        </nav>
        <div class="sidebar-foot">
          <RouterLink to="/" class="nav-item"><span>View website ↗</span></RouterLink>
          <div class="a-small a-muted who">{{ currentUser?.email }}</div>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="logOut">Sign out</button>
        </div>
      </aside>
      <div class="scrim" @click="menuOpen = false" />
      <div class="main">
        <header class="topbar">
          <RouterLink to="/admin" class="brand phone-brand">Ryan Abdaul<span>Admin</span></RouterLink>
          <div class="a-spacer" />
          <RouterLink v-if="pendingPayments" to="/admin/payments" class="a-badge a-badge-warn">
            {{ pendingPayments }} payment{{ pendingPayments === 1 ? '' : 's' }} to review
          </RouterLink>
          <NotificationBell />
        </header>
        <RouterLink v-if="siteClosed" to="/admin/site-status" class="shut">The site is closed for visitors. Open it again here.</RouterLink>
        <RouterView />
      </div>
      <nav class="bottom-bar" aria-label="Main">
        <RouterLink v-for="item in bar" :key="item.to" :to="item.to" :class="{ active: isActive(item) }">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path :d="item.icon" /></svg>
          <span>{{ item.label }}</span>
          <span v-if="item.count?.value" class="a-count">{{ item.count.value }}</span>
        </RouterLink>
        <button :aria-expanded="menuOpen" @click="menuOpen = !menuOpen">
          <svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M4 6h16M4 12h16M4 18h16" /></svg>
          <span>More</span>
        </button>
      </nav>
    </div>

    <ConfirmHost />
    <ToastHost />
  </div>
</template>

<style scoped>
.center { min-height: 100svh; display: grid; place-items: center; padding: 16px; }
.login { width: min(400px, 100%); padding: 28px; }
.shell { display: grid; grid-template-columns: 240px 1fr; min-height: 100svh; }
.sidebar { position: sticky; top: 0; height: 100svh; display: flex; flex-direction: column; gap: 18px; overflow-y: auto; padding: 18px 12px; border-right: 3px solid var(--color-line); background: var(--color-well); }
.brand { font-family: var(--font-pixel); font-weight: 600; font-size: 24px; line-height: 1; padding: 4px 10px; }
.brand span { margin-left: 6px; color: var(--color-accent); font-weight: 700; }
.sidebar nav { display: grid; gap: 2px; }
.bottom-bar { display: none; }
.nav-item { display: flex; align-items: center; gap: 11px; padding: 9px 10px; color: var(--a-muted); font-weight: 550; }
.nav-item:hover { color: var(--color-ink); background: var(--a-raised); }
.nav-item.active { color: var(--color-ink); background: var(--a-raised); box-shadow: inset 4px 0 0 var(--color-gold); }
.nav-item.active svg { color: var(--color-gold); }
.nav-item .a-count { margin-left: auto; }
.sidebar-foot { margin-top: auto; display: grid; gap: 6px; }
.who { padding: 0 10px; overflow: hidden; text-overflow: ellipsis; }
.main { min-width: 0; }
.topbar { position: sticky; top: 0; z-index: 20; display: flex; align-items: center; gap: 10px; padding: 10px clamp(16px, 3vw, 40px); border-bottom: 3px solid var(--color-line); background: var(--a-bg); }
.phone-brand { display: none; }
.shut { display: block; padding: 11px clamp(16px, 3vw, 40px) 13px; background: var(--color-gold); color: #000 !important; font-family: var(--font-pixel); font-weight: 500; font-size: 20px; line-height: 1.1; }
@media (max-width: 900px) { .phone-brand { display: block; } .topbar .a-badge { display: none; } }
.scrim { display: none; }
@media (max-width: 900px) {
  .shell { grid-template-columns: 1fr; }
  .sidebar { position: fixed; z-index: 40; width: 250px; transform: translateX(-100%); transition: transform .2s; }
  .menu-open .sidebar { transform: none; }
  .menu-open .scrim { display: block; position: fixed; inset: 0; z-index: 30; background: rgb(0 0 0 / 55%); }
  .main { padding-bottom: calc(64px + env(safe-area-inset-bottom)); }
  .topbar { padding-top: calc(10px + env(safe-area-inset-top)); }
  .sidebar { padding-top: calc(18px + env(safe-area-inset-top)); padding-bottom: calc(18px + env(safe-area-inset-bottom)); }
  .nav-item { min-height: 44px; }
  .bottom-bar { position: fixed; inset: auto 0 0; z-index: 25; display: grid; grid-template-columns: repeat(5, 1fr); border-top: 3px solid var(--color-line); background: var(--color-well); padding-bottom: env(safe-area-inset-bottom); }
  .bottom-bar a, .bottom-bar button { position: relative; display: grid; justify-items: center; align-content: center; gap: 4px; min-height: 60px; padding: 0; border: 0; background: none; color: var(--a-muted); font-family: var(--font-pixel); font-size: 16px; line-height: 1; }
  .bottom-bar .active { color: var(--color-gold); box-shadow: inset 0 3px 0 var(--color-gold); }
  .bottom-bar .a-count { position: absolute; top: 5px; left: calc(50% + 6px); }
}
</style>
