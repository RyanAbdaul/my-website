<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/lib/api'
import { authToken, currentUser, isAdmin, setAuthToken, signOut, verifyAdminAccess } from '@/lib/auth'
import ConfirmHost from './components/ConfirmHost.vue'
import NotificationBell from './components/NotificationBell.vue'
import ToastHost from './components/ToastHost.vue'
import { pendingPayments, pendingSubmissions, startNotifications, stopNotifications } from './notifications'
import { errorMessage } from './ui'
import './admin.css'

const route = useRoute()
const checking = ref(true)
const email = ref('')
const password = ref('')
const loginError = ref('')
const signingIn = ref(false)
const menuOpen = ref(false)

const nav = [
  { to: '/admin', label: 'Dashboard', icon: 'M3 12l9-8 9 8M5 10v10h14V10', exact: true },
  { to: '/admin/payments', label: 'Payments', icon: 'M3 7h18v10H3zM3 11h18M7 15h3', badge: 'payments' },
  { to: '/admin/submissions', label: 'Assignments', icon: 'M9 5h6M9 3h6v4H9zM6 5H5v16h14V5h-1M9 13l2 2 4-4', badge: 'submissions' },
  { to: '/admin/students', label: 'Students', icon: 'M16 19v-1a4 4 0 0 0-8 0v1M12 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6M20 19v-1a3 3 0 0 0-2-2.8M16 5.2a3 3 0 0 1 0 5.6' },
  { to: '/admin/courses', label: 'Courses', icon: 'M4 5h16v11H4zM8 20h8M12 16v4M10 8.5v4l3.5-2z' },
  { to: '/admin/access-codes', label: 'Access codes', icon: 'M15 7a4 4 0 1 1-3.9 5H8v3H5v-3H3V10h8.1A4 4 0 0 1 15 7z' },
  { to: '/admin/articles', label: 'Articles', icon: 'M5 4h10l4 4v12H5zM14 4v5h5M8 13h8M8 17h6' },
  { to: '/admin/feeds', label: 'Feeds', icon: 'M7 3h10v18H7zM11 9.5v5l4-2.5z' },
  { to: '/admin/home-page', label: 'Home page art', icon: 'M4 5h16v14H4zM8 15l3-3 3 3 2-2 4 4M9 9.5a1 1 0 1 0 0-.01' },
  { to: '/admin/portfolio', label: 'Portfolio', icon: 'M4 8h16v11H4zM9 8V5h6v3' },
  { to: '/admin/profile', label: 'Profile & LinkedIn', icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8M4 21a8 8 0 0 1 16 0' },
]

function isActive(item: (typeof nav)[number]) {
  return item.exact ? route.path === item.to : route.path.startsWith(item.to)
}

async function signIn() {
  signingIn.value = true
  loginError.value = ''
  try {
    const auth = await api<{ token: string; role: string }>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email: email.value, password: password.value }),
    })
    setAuthToken(auth.token, auth.role)
    if (!(await verifyAdminAccess())) {
      signOut()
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
  signOut()
}

watch(isAdmin, (admin) => (admin ? startNotifications() : stopNotifications()))
watch(() => route.fullPath, () => (menuOpen.value = false))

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
        <p class="a-small" style="color: var(--color-accent); font-weight: 700; margin: 0">BashMobarmeg Academy</p>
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
        <p v-if="loginError" style="color: var(--a-danger); margin: 12px 0 0">{{ loginError }}</p>
        <button class="a-btn a-btn-primary" style="width: 100%; margin-top: 18px; padding: 11px" :disabled="signingIn">
          {{ signingIn ? 'Signing in…' : 'Sign in' }}
        </button>
        <RouterLink to="/" class="a-small a-muted" style="display: block; margin-top: 16px; text-align: center">← Back to the website</RouterLink>
      </form>
    </main>

    <div v-else class="shell" :class="{ 'menu-open': menuOpen }">
      <aside class="sidebar">
        <RouterLink to="/admin" class="brand">BashMobarmeg<span>Admin</span></RouterLink>
        <nav>
          <RouterLink v-for="item in nav" :key="item.to" :to="item.to" class="nav-item" :class="{ active: isActive(item) }">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="item.icon" /></svg>
            <span>{{ item.label }}</span>
            <span v-if="item.badge === 'payments' && pendingPayments" class="a-count" :title="`${pendingPayments} waiting for review`">{{ pendingPayments }}</span>
            <span v-if="item.badge === 'submissions' && pendingSubmissions" class="a-count" :title="`${pendingSubmissions} assignments to review`">{{ pendingSubmissions }}</span>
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
          <button class="a-btn a-btn-ghost menu-btn" aria-label="Menu" @click="menuOpen = !menuOpen">☰</button>
          <div class="a-spacer" />
          <RouterLink v-if="pendingPayments" to="/admin/payments" class="a-badge a-badge-warn">
            {{ pendingPayments }} payment{{ pendingPayments === 1 ? '' : 's' }} to review
          </RouterLink>
          <NotificationBell />
        </header>
        <RouterView />
      </div>
    </div>

    <ConfirmHost />
    <ToastHost />
  </div>
</template>

<style scoped>
.center { min-height: 100svh; display: grid; place-items: center; padding: 16px; }
.login { width: min(400px, 100%); padding: 28px; }
.shell { display: grid; grid-template-columns: 240px 1fr; min-height: 100svh; }
.sidebar { position: sticky; top: 0; height: 100svh; display: flex; flex-direction: column; gap: 18px; padding: 18px 12px; border-right: 1px solid var(--a-border); background: #05030a; }
.brand { font-weight: 800; font-size: 15px; padding: 4px 10px; }
.brand span { margin-left: 6px; color: var(--color-accent); font-weight: 700; }
nav { display: grid; gap: 2px; }
.nav-item { display: flex; align-items: center; gap: 11px; padding: 9px 10px; border-radius: 9px; color: var(--a-muted); font-weight: 550; }
.nav-item:hover { color: var(--color-ink); background: var(--a-raised); }
.nav-item.active { color: var(--color-ink); background: color-mix(in srgb, var(--color-primary) 18%, transparent); }
.nav-item.active svg { color: var(--color-accent); }
.nav-item .a-count { margin-left: auto; }
.sidebar-foot { margin-top: auto; display: grid; gap: 6px; }
.who { padding: 0 10px; overflow: hidden; text-overflow: ellipsis; }
.main { min-width: 0; }
.topbar { position: sticky; top: 0; z-index: 20; display: flex; align-items: center; gap: 10px; padding: 10px clamp(16px, 3vw, 40px); border-bottom: 1px solid var(--a-border); background: color-mix(in srgb, var(--a-bg) 88%, transparent); backdrop-filter: blur(8px); }
.menu-btn { display: none; }
.scrim { display: none; }
@media (max-width: 900px) {
  .shell { grid-template-columns: 1fr; }
  .sidebar { position: fixed; z-index: 40; width: 250px; transform: translateX(-100%); transition: transform .2s; }
  .menu-open .sidebar { transform: none; }
  .menu-open .scrim { display: block; position: fixed; inset: 0; z-index: 30; background: rgb(0 0 0 / 55%); }
  .menu-btn { display: inline-flex; }
}
</style>
