<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { currentUser, isAdmin, isSignedIn, signOut } from '@/lib/auth'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import NewsBell from '@/components/site/NewsBell.vue'
import { key, lang, setLang, t } from '@/lib/i18n'
import { ITEMS, LOGO } from '@/lib/sprites'
import { trackSignOut } from '@/lib/track'

const route = useRoute()
const router = useRouter()
const menuOpen = ref(false)
const accountOpen = ref(false)
const account = ref<HTMLElement>()

const exploreOpen = ref(false)
const explore = ref<HTMLElement>()

/** What people come for has its own place in the bar; what they browse is together under Explore, at the end. */
const links = computed(() => [
  { to: '/courses', label: key('Courses') },
  // It lists the courses someone has, so only with an account.
  ...(isSignedIn.value ? [{ to: '/assignments', label: key('Assignments') }] : []),
  { to: '/services', label: key('Services') },
  { to: '/about', label: key('About') },
])
const browse = [
  { to: '/paths', label: key('Paths'), text: key('One big map with bosses'), item: ITEMS.map },
  { to: '/feeds', label: key('Feeds'), text: key('One idea in under a minute'), item: ITEMS.phone },
  { to: '/videos', label: key('Videos'), text: key('What I learned making them'), item: ITEMS.idea },
  { to: '/articles', label: key('Articles'), text: key('Worth reading slowly'), item: ITEMS.book },
  { to: '/events', label: key('Events'), text: key('Join live and ask me'), item: ITEMS.rocket },
]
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
  if (exploreOpen.value && !explore.value?.contains(event.target as Node)) exploreOpen.value = false
}
function onKey(event: KeyboardEvent) {
  if (event.key !== 'Escape') return
  // Back to the button that opened it, not to the top of the page.
  if (exploreOpen.value && explore.value?.contains(document.activeElement)) explore.value.querySelector('button')?.focus()
  exploreOpen.value = false
  menuOpen.value = false
  accountOpen.value = false
}
/** Leaving the panel with the Tab key closes it. */
function onLeave(event: FocusEvent) {
  if (event.relatedTarget && !explore.value?.contains(event.relatedTarget as Node)) exploreOpen.value = false
}
watch(() => route.fullPath, () => {
  exploreOpen.value = false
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
        <RouterLink v-for="link in links" :key="link.to" :to="link.to" class="link" :class="{ active: isActive(link.to) }">{{ t(link.label) }}</RouterLink>
        <div ref="explore" class="explore" @focusout="onLeave">
          <button type="button" class="link" :class="{ active: browse.some((link) => isActive(link.to)), on: exploreOpen }" :aria-expanded="exploreOpen" aria-controls="explore" @click="exploreOpen = !exploreOpen">{{ t('Explore') }}<PixelIcon :name="exploreOpen ? 'up' : 'down'" :scale="1.5" /></button>
          <div id="explore" class="tiles" :class="{ open: exploreOpen }">
            <RouterLink v-for="link in browse" :key="link.to" :to="link.to" class="tile" :class="{ here: isActive(link.to) }" @click="exploreOpen = false">
              <span class="item"><PixelSprite :sprite="link.item" :scale="2" /></span>
              <span class="words"><b>{{ t(link.label) }}</b><small>{{ t(link.text) }}</small></span>
            </RouterLink>
          </div>
        </div>
        <RouterLink v-if="isSignedIn" to="/learn" class="link mobile-only" :class="{ active: isActive('/learn') }">{{ t('My learning') }}</RouterLink>
        <RouterLink v-if="isSignedIn" to="/projects" class="link mobile-only" :class="{ active: isActive('/projects') }">{{ t('My projects') }}</RouterLink>
        <RouterLink v-if="!isSignedIn" :to="{ path: '/auth', query: { mode: 'register', redirect: redirectTarget } }" class="link mobile-only">{{ t('Sign up') }}</RouterLink>
        <button class="mobile-only language" :lang="other.lang" @click="setLang(other.lang)">{{ other.name }}</button>
      </nav>

      <div class="actions">
        <!-- Signed in, it is in the account menu: a language is chosen once. -->
        <button v-if="!isSignedIn" class="language desktop-only" :lang="other.lang" @click="setLang(other.lang)">{{ other.name }}</button>
        <template v-if="isSignedIn">
          <NewsBell />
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
              <RouterLink to="/bosses">{{ t('My bosses') }}</RouterLink>
              <RouterLink to="/monsters">{{ t('Monster album') }}</RouterLink>
              <RouterLink to="/learn#payments">{{ t('Payments') }}</RouterLink>
              <RouterLink to="/learn#account">{{ t('Account settings') }}</RouterLink>
              <RouterLink v-if="isAdmin" to="/admin">{{ t('Admin panel') }}</RouterLink>
              <button :lang="other.lang" @click="setLang(other.lang)">{{ other.name }}</button>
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
.link { position: relative; display: flex; align-items: center; gap: .5rem; height: 100%; padding: 0; border: 0; background: none; color: var(--color-muted-ink); text-decoration: none; font-family: var(--font-pixel); font-weight: 450; font-size: 1.45rem; line-height: 1; white-space: nowrap; }
.link:hover, .link.active, .link.on { color: var(--color-ink); }
.link.active::after { content: ''; position: absolute; inset: auto 0 0; height: 4px; background: var(--color-gold); }

/* Like the bag in a game: everything in it has its picture. */
.explore { position: relative; }
.tiles { --px: 4px; display: none; position: absolute; z-index: 5; top: calc(100% + 1rem); inset-inline-end: -1rem; grid-template-columns: repeat(2, 16rem); gap: .5rem; padding: .75rem; background: var(--color-surface); box-shadow: var(--outline), inset 0 -4px 0 #1f1044; }
.tiles.open { display: grid; animation: drop .16s steps(4); }
@keyframes drop { from { transform: translateY(-14px); opacity: 0; } }
.tile { display: flex; align-items: center; gap: .9rem; min-width: 0; padding: .6rem; color: var(--color-ink); text-decoration: none; }
.tile:hover { background: var(--color-surface-raised); }
.tile:focus-visible { outline-offset: -3px; }
.item { --px: 3px; flex: none; display: grid; place-items: center; width: 48px; height: 48px; margin: 3px; background: var(--color-well); box-shadow: var(--outline); }
.tile:hover .item, .tile.here .item { --line-color: var(--color-gold); }
.tile:hover .item svg { animation: hop .4s steps(3); }
@keyframes hop { 50% { transform: translateY(-6px); } }
.words { display: grid; gap: .2rem; min-width: 0; }
.words b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.45rem; line-height: 1.1; }
.tile.here b { color: var(--color-gold); }
.words small { color: var(--color-muted-ink); font-size: .85rem; line-height: 1.35; }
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
@media (max-width: 1100px) { .tiles { grid-template-columns: repeat(2, 14.5rem); } }
/* Below this width the links no longer fit next to the buttons; the Arabic ones are the longest. */
@media (max-width: 980px) {
  .desktop-only { display: none; }
  .menu-btn { display: grid; }
  .nav { display: none; position: absolute; top: 100%; left: 0; right: 0; flex-direction: column; margin: 0; padding: .5rem 1.25rem 1rem; background: var(--color-canvas); border-block: 4px solid var(--color-line); }
  .nav.open { display: flex; }
  .nav { gap: 0; max-height: calc(100dvh - 4.5rem); overflow-y: auto; }
  .nav .link, .nav .mobile-only { display: flex; height: auto; padding: .8rem 0; font-size: 1.6rem; }
  /* There is room here, so the bag is open. */
  .explore .link { display: none; }
  .tiles, .tiles.open { display: grid; position: static; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: .5rem; margin: .5rem 4px .75rem; padding: .4rem; animation: none; }
  .nav .language { color: var(--color-gold); }
  .link.active { color: var(--color-gold); }
  .link.active::after { display: none; }
}
@media (max-width: 560px) { .tile { gap: .6rem; padding: .4rem; } .item { width: 40px; height: 40px; } .words b { font-size: 1.3rem; } .words small { display: none; } }
@media (max-width: 480px) { .brand { font-size: 1.5rem; } .bar { gap: .5rem; } }
@media (max-width: 380px) { .brand { gap: .5rem; font-size: 1.3rem; } .actions { gap: .15rem; } .menu-btn { width: 2.25rem; } }
</style>
