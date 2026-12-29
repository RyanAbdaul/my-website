<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, shallowRef, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import HumanCheck from '@/components/site/HumanCheck.vue'
import { authToken, currentUser, isAdmin, setAuthToken, signOut, verifyAdminAccess } from '@/lib/auth'
import { useHumanCheck } from '@/lib/humanCheck'
import { siteClosed } from '@/lib/siteStatus'
import { trackSignOut } from '@/lib/track'
import AdminMenu from './components/AdminMenu.vue'
import ConfirmHost from './components/ConfirmHost.vue'
import NotificationBell from './components/NotificationBell.vue'
import ToastHost from './components/ToastHost.vue'
import { pendingPayments, pendingSubmissions, startNotifications, stopNotifications, waitingOn } from './notifications'
import { TABS, tabOf } from './menu'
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

/** The bar at the bottom of a phone: what is used every day, within reach of the thumb. */
const bar = [
  { to: '/admin', label: 'Overview', icon: 'M3 12l9-8 9 8M5 10v10h14V10', exact: true },
  { to: '/admin/payments', label: 'Payments', icon: 'M3 7h18v10H3zM3 11h18M7 15h3', count: pendingPayments },
  { to: '/admin/submissions', label: 'Review', icon: 'M8 7l-5 5 5 5M16 7l5 5-5 5', count: pendingSubmissions },
  { to: '/admin/add', label: 'Add', icon: 'M12 5v14M5 12h14' },
]

/** The header's tab always follows the page. On a phone you can look into another tab in the menu before you go there. */
const tab = computed(() => tabOf(route.path))
const shownTab = shallowRef(tab.value)
watch([tab, menuOpen], () => (shownTab.value = tab.value))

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
        <AdminMenu v-model="shownTab" />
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
          <nav class="tabs" aria-label="Sections">
            <RouterLink v-for="one in TABS" :key="one.name" :to="one.pages[0]!.to" :class="{ active: one === tab }" :aria-current="one === tab ? 'true' : undefined">
              {{ one.name }}<span v-if="waitingOn(one.pages)" class="a-count" :title="`${waitingOn(one.pages)} waiting for you`">{{ waitingOn(one.pages) }}</span>
            </RouterLink>
          </nav>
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
.bottom-bar { display: none; }
.nav-item { display: flex; align-items: center; gap: 11px; padding: 9px 10px; color: var(--a-muted); font-weight: 550; }
.nav-item:hover { color: var(--color-ink); background: var(--a-raised); }
.sidebar-foot { margin-top: auto; display: grid; gap: 6px; }
.who { padding: 0 10px; overflow: hidden; text-overflow: ellipsis; }
.main { min-width: 0; }
.topbar { position: sticky; top: 0; z-index: 20; display: flex; align-items: center; gap: 10px; min-height: 58px; padding: 0 clamp(16px, 3vw, 40px); border-bottom: 3px solid var(--color-line); background: var(--a-bg); }
.phone-brand { display: none; }
.tabs { flex: 1; min-width: 0; align-self: stretch; display: flex; margin-left: -14px; overflow-x: auto; scrollbar-width: none; }
.tabs a { display: flex; align-items: center; gap: 7px; padding: 0 14px 2px; color: var(--a-muted); font-family: var(--font-pixel); font-weight: 450; font-size: 21px; line-height: 1; white-space: nowrap; }
.tabs a:hover { color: var(--color-ink); background: var(--a-raised); }
.tabs a.active { color: var(--color-ink); background: var(--a-raised); box-shadow: inset 0 -4px 0 var(--color-gold); }
.tabs a:focus-visible { outline-offset: -3px; }
@media (max-width: 1150px) { .tabs a { gap: 5px; padding: 0 8px 2px; font-size: 19px; } }
.shut { display: block; padding: 11px clamp(16px, 3vw, 40px) 13px; background: var(--color-gold); color: #000 !important; font-family: var(--font-pixel); font-weight: 500; font-size: 20px; line-height: 1.1; }
@media (max-width: 900px) { .phone-brand { display: block; margin-right: auto; } .topbar .tabs { display: none; } }
.scrim { display: none; }
@media (max-width: 900px) {
  .shell { grid-template-columns: 1fr; }
  .sidebar { position: fixed; z-index: 40; width: min(320px, 88vw); box-sizing: border-box; transform: translateX(-100%); transition: transform .2s; }
  .menu-open .sidebar { transform: none; }
  .menu-open .scrim { display: block; position: fixed; inset: 0; z-index: 30; background: rgb(0 0 0 / 55%); }
  .main { padding-bottom: calc(64px + env(safe-area-inset-bottom)); }
  .topbar { padding-top: env(safe-area-inset-top); }
  .sidebar { padding-top: calc(18px + env(safe-area-inset-top)); padding-bottom: calc(18px + env(safe-area-inset-bottom)); }
  .nav-item { min-height: 44px; }
  .bottom-bar { position: fixed; inset: auto 0 0; z-index: 25; display: grid; grid-template-columns: repeat(5, 1fr); border-top: 3px solid var(--color-line); background: var(--color-well); padding-bottom: env(safe-area-inset-bottom); }
  .bottom-bar a, .bottom-bar button { position: relative; display: grid; justify-items: center; align-content: center; gap: 4px; min-height: 60px; padding: 0; border: 0; background: none; color: var(--a-muted); font-family: var(--font-pixel); font-size: 16px; line-height: 1; }
  .bottom-bar .active { color: var(--color-gold); box-shadow: inset 0 3px 0 var(--color-gold); }
  .bottom-bar .a-count { position: absolute; top: 5px; left: calc(50% + 6px); }
}
</style>
