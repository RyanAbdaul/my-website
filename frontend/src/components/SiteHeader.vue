<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { currentUser, isAdmin, isSignedIn, signOut } from '@/lib/auth'
import logo from '@/assets/logo-160.webp'

const route = useRoute()
const router = useRouter()
const menuOpen = ref(false)
const accountOpen = ref(false)
const account = ref<HTMLElement>()

const links = [
  { to: '/courses', label: 'Courses' },
  { to: '/feeds', label: 'Feeds' },
  { to: '/articles', label: 'Articles' },
  { to: '/about', label: 'About' },
]
/** On the sign-in page itself, keep pointing back to where the visitor came from. */
const redirectTarget = computed(() => (route.path === '/auth' ? (route.query.redirect as string | undefined) : route.fullPath))
const isActive = (to: string) => route.path === to || route.path.startsWith(`${to}/`)

function logOut() {
  signOut()
  accountOpen.value = false
  void router.push('/')
}
function onDocumentClick(event: MouseEvent) {
  if (accountOpen.value && account.value && !account.value.contains(event.target as Node)) accountOpen.value = false
}
watch(() => route.fullPath, () => {
  menuOpen.value = false
  accountOpen.value = false
})
onMounted(() => document.addEventListener('mousedown', onDocumentClick))
onBeforeUnmount(() => document.removeEventListener('mousedown', onDocumentClick))
</script>

<template>
  <header class="site-header">
    <div class="s-container bar">
      <RouterLink to="/" class="brand" aria-label="BashMobarmeg Academy home">
        <img :src="logo" alt="" width="36" height="36" />
        <span>BashMobarmeg <span class="s-accent">Academy</span></span>
      </RouterLink>

      <nav class="nav" :class="{ open: menuOpen }" aria-label="Main">
        <RouterLink v-for="link in links" :key="link.to" :to="link.to" :class="{ active: isActive(link.to) }">{{ link.label }}</RouterLink>
        <RouterLink v-if="isSignedIn" to="/learn" class="mobile-only" :class="{ active: isActive('/learn') }">My learning</RouterLink>
      </nav>

      <div class="actions">
        <template v-if="isSignedIn">
          <RouterLink to="/learn" class="s-btn s-btn-sm desktop-only">My learning</RouterLink>
          <div ref="account" class="account">
            <button class="avatar" :aria-expanded="accountOpen" aria-label="Account menu" @click="accountOpen = !accountOpen">
              {{ (currentUser?.name || currentUser?.email || '?').slice(0, 1).toUpperCase() }}
            </button>
            <div v-if="accountOpen" class="menu s-card">
              <p v-if="currentUser?.email" class="who"><b>{{ currentUser.name }}</b><span>{{ currentUser.email }}</span></p>
              <RouterLink to="/learn">My learning</RouterLink>
              <RouterLink to="/learn#assignments">Assignments</RouterLink>
              <RouterLink to="/learn#payments">Payments</RouterLink>
              <RouterLink to="/learn#account">Account settings</RouterLink>
              <RouterLink v-if="isAdmin" to="/admin">Admin panel</RouterLink>
              <button @click="logOut">Log out</button>
            </div>
          </div>
        </template>
        <template v-else>
          <RouterLink :to="{ path: '/auth', query: { mode: 'login', redirect: redirectTarget } }" class="s-btn s-btn-sm">Log in</RouterLink>
          <RouterLink :to="{ path: '/auth', query: { mode: 'register', redirect: redirectTarget } }" class="s-btn s-btn-sm s-btn-primary desktop-only">Sign up</RouterLink>
        </template>
        <button class="menu-btn" :aria-expanded="menuOpen" aria-label="Menu" @click="menuOpen = !menuOpen">
          <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path :d="menuOpen ? 'M6 6l12 12M18 6L6 18' : 'M4 7h16M4 12h16M4 17h16'" /></svg>
        </button>
      </div>
    </div>
  </header>
</template>

<style scoped>
.site-header { position: sticky; top: 0; z-index: 40; border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 9%, transparent); background: color-mix(in srgb, var(--color-canvas) 86%, transparent); backdrop-filter: saturate(140%) blur(10px); }
.bar { display: flex; align-items: center; gap: 1.5rem; height: 4.25rem; }
.brand { display: flex; align-items: center; gap: .65rem; color: inherit; text-decoration: none; font-family: var(--font-serif); font-weight: 700; font-size: 1.15rem; letter-spacing: -.03em; white-space: nowrap; }
.brand img { border-radius: .7rem; }
.nav { display: flex; gap: 1.75rem; margin-left: 1rem; }
.nav a { position: relative; color: var(--color-muted-ink); text-decoration: none; font-weight: 600; font-size: .95rem; transition: color .2s; }
.nav a:hover, .nav a.active { color: var(--color-ink); }
.nav a.active::after { content: ''; position: absolute; left: 0; right: 0; bottom: -.55rem; height: 2px; border-radius: 2px; background: var(--color-primary); box-shadow: 0 0 10px var(--color-primary); }
.actions { margin-left: auto; display: flex; align-items: center; gap: .6rem; }
.account { position: relative; }
.avatar { width: 2.3rem; height: 2.3rem; border-radius: 50%; border: 1px solid color-mix(in srgb, var(--color-accent) 50%, transparent); background: linear-gradient(135deg, var(--color-secondary), var(--color-primary)); color: #fff; font-weight: 700; cursor: pointer; }
.menu { position: absolute; right: 0; top: calc(100% + .6rem); min-width: 14rem; padding: .4rem; display: grid; box-shadow: 0 20px 50px rgb(0 0 0 / 55%); }
.menu a, .menu button { padding: .6rem .75rem; border-radius: .6rem; color: var(--color-ink); text-decoration: none; text-align: left; background: none; border: 0; font-size: .92rem; cursor: pointer; }
.menu a:hover, .menu button:hover { background: var(--color-surface-raised); }
.who { margin: 0 0 .3rem; padding: .6rem .75rem; border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 10%, transparent); display: grid; font-size: .85rem; }
.who span { color: var(--color-muted-ink); overflow: hidden; text-overflow: ellipsis; }
.menu-btn { display: none; background: none; border: 0; color: var(--color-ink); padding: .4rem; cursor: pointer; }
.mobile-only { display: none; }
@media (max-width: 760px) {
  .brand > span { display: none; }
  .desktop-only { display: none; }
  .menu-btn { display: inline-flex; }
  .mobile-only { display: block; }
  .nav { display: none; position: absolute; top: 4.25rem; left: 0; right: 0; flex-direction: column; gap: 0; margin: 0; padding: .5rem 1.25rem 1rem; background: var(--color-canvas); border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 10%, transparent); }
  .nav.open { display: flex; }
  .nav a { padding: .85rem 0; font-size: 1.05rem; }
  .nav a.active::after { display: none; }
}
</style>
