<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { currentUser, isAdmin, isSignedIn, signOut } from '@/lib/auth'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import { key, lang, setLang, t } from '@/lib/i18n'
import { LOGO } from '@/lib/sprites'
import { trackSignOut } from '@/lib/track'

const route = useRoute()
const router = useRouter()
const menuOpen = ref(false)
const accountOpen = ref(false)
const account = ref<HTMLElement>()

const links = computed(() => [
  { to: '/courses', label: key('Courses') },
  // It lists the courses someone has, so only with an account.
  ...(isSignedIn.value ? [{ to: '/assignments', label: key('Assignments') }] : []),
  { to: '/videos', label: key('Videos') },
  { to: '/feeds', label: key('Feeds') },
  { to: '/articles', label: key('Articles') },
  { to: '/events', label: key('Events') },
  { to: '/services', label: key('Services') },
  { to: '/about', label: key('About') },
])
/** The language to switch to, named in that language so its readers recognise it. */
const other = computed(() => (lang.value === 'ar' ? ({ lang: 'en', name: 'English' } as const) : ({ lang: 'ar', name: 'العربية' } as const)))
/** On the sign-in page itself, keep pointing back to where the visitor came from. */
const redirectTarget = computed(() => (route.path === '/auth' ? (route.query.redirect as string | undefined) : route.fullPath))
const isActive = (to: string) => route.path === to || route.path.startsWith(`${to}/`)

function logOut() {
  trackSignOut()
  signOut()
  accountOpen.value = false
  void router.push('/')
}
function onDocumentClick(event: MouseEvent) {
  if (accountOpen.value && account.value && !account.value.contains(event.target as Node)) accountOpen.value = false
}
function onKey(event: KeyboardEvent) {
  if (event.key !== 'Escape') return
  menuOpen.value = false
  accountOpen.value = false
}
watch(() => route.fullPath, () => {
  menuOpen.value = false
  accountOpen.value = false
})
onMounted(() => {
  document.addEventListener('mousedown', onDocumentClick)
  document.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => {
  document.removeEventListener('mousedown', onDocumentClick)
  document.removeEventListener('keydown', onKey)
})
</script>

<template>
  <header class="site-header">
    <div class="s-container bar">
      <RouterLink to="/" class="brand" :aria-label="t('Ryan Abdaul home')">
        <PixelSprite :sprite="LOGO" :scale="3" />
        <span>Ryan <span class="s-accent">Abdaul</span></span>
      </RouterLink>

      <nav class="nav" :class="{ open: menuOpen }" :aria-label="t('Main')">
        <RouterLink v-for="link in links" :key="link.to" :to="link.to" :class="{ active: isActive(link.to) }">{{ t(link.label) }}</RouterLink>
        <RouterLink v-if="isSignedIn" to="/learn" class="mobile-only" :class="{ active: isActive('/learn') }">{{ t('My learning') }}</RouterLink>
        <RouterLink v-if="isSignedIn" to="/projects" class="mobile-only" :class="{ active: isActive('/projects') }">{{ t('My projects') }}</RouterLink>
        <RouterLink v-if="!isSignedIn" :to="{ path: '/auth', query: { mode: 'register', redirect: redirectTarget } }" class="mobile-only">{{ t('Sign up') }}</RouterLink>
        <button class="mobile-only language" :lang="other.lang" @click="setLang(other.lang)">{{ other.name }}</button>
      </nav>

      <div class="actions">
        <button class="language desktop-only" :lang="other.lang" @click="setLang(other.lang)">{{ other.name }}</button>
        <template v-if="isSignedIn">
          <RouterLink to="/learn" class="s-btn s-btn-sm desktop-only">{{ t('My learning') }}</RouterLink>
          <div ref="account" class="account">
            <button class="avatar" :aria-expanded="accountOpen" :aria-label="t('Account menu')" @click="accountOpen = !accountOpen">
              {{ (currentUser?.name || currentUser?.email || '?').slice(0, 1).toUpperCase() }}
            </button>
            <div v-if="accountOpen" class="menu s-card">
              <p v-if="currentUser?.email" class="who"><b>{{ currentUser.name }}</b><span>{{ currentUser.email }}</span></p>
              <RouterLink to="/learn">{{ t('My learning') }}</RouterLink>
              <RouterLink to="/projects">{{ t('My projects') }}</RouterLink>
              <RouterLink to="/assignments">{{ t('Assignments') }}</RouterLink>
              <RouterLink to="/learn#payments">{{ t('Payments') }}</RouterLink>
              <RouterLink to="/learn#account">{{ t('Account settings') }}</RouterLink>
              <RouterLink v-if="isAdmin" to="/admin">{{ t('Admin panel') }}</RouterLink>
              <button @click="logOut">{{ t('Log out') }}</button>
            </div>
          </div>
        </template>
        <template v-else>
          <RouterLink :to="{ path: '/auth', query: { mode: 'login', redirect: redirectTarget } }" class="s-btn s-btn-sm">{{ t('Log in') }}</RouterLink>
          <RouterLink :to="{ path: '/auth', query: { mode: 'register', redirect: redirectTarget } }" class="s-btn s-btn-sm s-btn-primary desktop-only">{{ t('Sign up') }}</RouterLink>
        </template>
        <button class="menu-btn" :aria-expanded="menuOpen" :aria-label="t('Menu')" @click="menuOpen = !menuOpen">
          <PixelIcon :name="menuOpen ? 'close' : 'menu'" />
        </button>
      </div>
    </div>
  </header>
</template>

<style scoped>
.site-header { position: sticky; top: 0; z-index: 40; border-bottom: 4px solid var(--color-line); background: var(--color-canvas); }
.bar { display: flex; align-items: center; gap: 1.5rem; height: 4.25rem; }
.brand { display: flex; align-items: center; gap: .8rem; color: inherit; text-decoration: none; font-family: var(--font-pixel); font-weight: 700; font-size: 1.75rem; line-height: 1; white-space: nowrap; }
.nav { display: flex; gap: 1.75rem; margin-inline-start: .75rem; align-self: stretch; }
.nav a { position: relative; display: flex; align-items: center; color: var(--color-muted-ink); text-decoration: none; font-family: var(--font-pixel); font-weight: 450; font-size: 1.45rem; line-height: 1; white-space: nowrap; }
.nav a:hover, .nav a.active { color: var(--color-ink); }
.nav a.active::after { content: ''; position: absolute; inset: auto 0 0; height: 4px; background: var(--color-gold); }
.actions { margin-inline-start: auto; display: flex; align-items: center; gap: .6rem; }
.account { position: relative; }
.avatar { --px: 3px; width: 2.4rem; height: 2.4rem; margin: 3px; border: 0; background: var(--color-primary); box-shadow: var(--outline), inset 0 -3px 0 var(--color-primary-dark); color: #fff; font-family: var(--font-pixel); font-size: 1.5rem; font-weight: 700; line-height: 1; }
.avatar:hover { background: var(--color-primary-light); }
.menu { position: absolute; inset-inline-end: 4px; top: calc(100% + 1.1rem); min-width: 15rem; padding: .5rem .5rem .75rem; display: grid; }
.menu a, .menu button { padding: .55rem .75rem; color: var(--color-ink); text-decoration: none; text-align: start; background: none; border: 0; font-family: var(--font-pixel); font-weight: 450; font-size: 1.3rem; line-height: 1.1; }
.menu a:hover, .menu button:hover { background: var(--color-gold); color: #000; }
.who { margin: 0 0 .4rem; padding: .4rem .75rem .8rem; border-bottom: 3px solid var(--color-line); display: grid; font-size: .875rem; }
.who b { font-size: 1rem; }
.who span { color: var(--color-muted-ink); overflow: hidden; text-overflow: ellipsis; }
.menu-btn { display: none; place-items: center; width: 2.75rem; height: 2.75rem; background: none; border: 0; color: var(--color-ink); }
.language { padding: .5rem .6rem; background: none; border: 0; color: var(--color-muted-ink); font-family: var(--font-pixel); font-weight: 450; font-size: 1.35rem; line-height: 1; }
.language:hover { color: var(--color-gold); }
.nav .mobile-only { display: none; }
@media (max-width: 1400px) { .bar { gap: 1rem; } .nav { gap: 1rem; } .nav a { font-size: 1.25rem; } }
/* As large as the English links: at 1.25rem the pixels blur and the Arabic dots run together.
   The gaps are a little tighter, because signed out this row is nearly full. */
[dir='rtl'] .bar { gap: .75rem; }
[dir='rtl'] .nav { gap: 1.5rem; }
@media (max-width: 1400px) { [dir='rtl'] .nav { gap: 1.4rem; } [dir='rtl'] .nav a { font-size: 1.35rem; } }
/* Below this width the links no longer fit next to the buttons; the Arabic ones are the longest. */
@media (max-width: 1260px) {
  .desktop-only { display: none; }
  .menu-btn { display: grid; }
  .nav { display: none; position: absolute; top: 100%; left: 0; right: 0; flex-direction: column; margin: 0; padding: .5rem 1.25rem 1rem; background: var(--color-canvas); border-block: 4px solid var(--color-line); }
  .nav.open { display: flex; }
  .nav, [dir='rtl'] .nav { gap: 0; }
  .nav a, .nav .mobile-only, [dir='rtl'] .nav a { display: flex; padding: .85rem 0; font-size: 1.6rem; }
  .nav .language { color: var(--color-gold); }
  .nav a.active { color: var(--color-gold); }
  .nav a.active::after { display: none; }
}
@media (max-width: 480px) { .brand { font-size: 1.5rem; } .bar { gap: .5rem; } }
@media (max-width: 380px) { .brand { gap: .5rem; font-size: 1.3rem; } .actions { gap: .15rem; } .menu-btn { width: 2.25rem; } }
</style>
