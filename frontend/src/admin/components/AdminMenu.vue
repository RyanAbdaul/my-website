<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/lib/api'
import { pendingPayments, pendingProjects, pendingSubmissions, waitingClients } from '../notifications'
import { run } from '../ui'

/** The admin's menu: what you pinned on top, and everything else in groups that fold away. */
type Item = { to: string; label: string; icon: string }
const TODAY: Item = { to: '/admin', label: 'Today', icon: 'M3 12l9-8 9 8M5 10v10h14V10' }
const GROUPS: { name: string; items: Item[] }[] = [
  {
    name: 'Clients and money',
    items: [
      { to: '/admin/payments', label: 'Payments', icon: 'M3 7h18v10H3zM3 11h18M7 15h3' },
      { to: '/admin/requests', label: 'Clients', icon: 'M4 5h16v11H9l-5 4zM8 9h8M8 12h5' },
      { to: '/admin/service-prices', label: 'Services', icon: 'M4 4h8l8 8-8 8-8-8zM8 8v.01' },
    ],
  },
  {
    name: 'Teaching',
    items: [
      { to: '/admin/submissions', label: 'Review code', icon: 'M9 5h6M9 3h6v4H9zM6 5H5v16h14V5h-1M9 13l2 2 4-4' },
      { to: '/admin/projects-to-review', label: 'Review projects', icon: 'M5 4l9 9M14 13l2-2M12 15l2-2M14 14l5 5M19 4l-9 9M8 11l2 2M6 13l2 2M10 14l-5 5' },
      { to: '/admin/paths', label: 'Paths & packages', icon: 'M6 20a2 2 0 1 0 0-4 2 2 0 0 0 0 4M18 8a2 2 0 1 0 0-4 2 2 0 0 0 0 4M8 18h7a3.5 3.5 0 0 0 0-7H9a3.5 3.5 0 0 1 0-7h7' },
      { to: '/admin/courses', label: 'Courses', icon: 'M4 5h16v11H4zM8 20h8M12 16v4M10 8.5v4l3.5-2z' },
      { to: '/admin/students', label: 'Students', icon: 'M16 19v-1a4 4 0 0 0-8 0v1M12 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6M20 19v-1a3 3 0 0 0-2-2.8M16 5.2a3 3 0 0 1 0 5.6' },
      { to: '/admin/access-codes', label: 'Access codes', icon: 'M15 7a4 4 0 1 1-3.9 5H8v3H5v-3H3V10h8.1A4 4 0 0 1 15 7z' },
      { to: '/admin/events', label: 'Events', icon: 'M4 6h16v14H4zM4 10h16M8 3v4M16 3v4M9 15l2 2 4-4' },
    ],
  },
  {
    name: 'Posts',
    items: [
      { to: '/admin/articles', label: 'Articles', icon: 'M5 4h10l4 4v12H5zM14 4v5h5M8 13h8M8 17h6' },
      { to: '/admin/feeds', label: 'Feeds', icon: 'M7 3h10v18H7zM11 9.5v5l4-2.5z' },
      { to: '/admin/pins', label: 'Pinned on the site', icon: 'M4 9v6h3l8 4V5L7 9zM18 9a4 4 0 0 1 0 6' },
      { to: '/admin/translations', label: 'Translations', icon: 'M4 6h9M8.5 4v2M11 6c-1 4-4 7-7 8M6 9c1 2 3 4 5 5M12 20l4-9 4 9M13.5 17h5' },
    ],
  },
  {
    name: 'About you',
    items: [
      { to: '/admin/profile', label: 'Profile & LinkedIn', icon: 'M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8M4 21a8 8 0 0 1 16 0' },
      { to: '/admin/portfolio', label: 'Portfolio', icon: 'M4 8h16v11H4zM9 8V5h6v3' },
      { to: '/admin/social', label: 'Social links', icon: 'M10 14l4-4M8.5 11.5l-2 2a3 3 0 0 0 4 4l2-2M15.5 12.5l2-2a3 3 0 0 0-4-4l-2 2' },
    ],
  },
  {
    name: 'The website',
    items: [
      { to: '/admin/home-page', label: 'Home page art', icon: 'M4 5h16v14H4zM8 15l3-3 3 3 2-2 4 4M9 9.5a1 1 0 1 0 0-.01' },
      { to: '/admin/site-status', label: 'Open or closed', icon: 'M5 21V4h14v17M3 21h18M14.5 12v.01' },
      { to: '/admin/claude', label: 'Claude', icon: 'M12 3v6M12 15v6M3 12h6M15 12h6M6 6l3.5 3.5M14.5 14.5L18 18M18 6l-3.5 3.5M9.5 14.5L6 18' },
      { to: '/admin/activity', label: 'Log', icon: 'M12 7v5l3 2M4 12a8 8 0 1 0 2.5-5.8M4 4v4h4' },
      { to: '/admin/trash', label: 'Trash', icon: 'M5 7h14M9 7V4h6v3M7 7l1 13h8l1-13' },
    ],
  },
]
const PIN = 'M9 3h6l-1 6 4 4H6l4-4zM12 13v8'
const FOLD = 'M6 9l6 6 6-6'
const COUNTS: Record<string, { value: number }> = { '/admin/payments': pendingPayments, '/admin/submissions': pendingSubmissions, '/admin/projects-to-review': pendingProjects, '/admin/requests': waitingClients }
const count = (items: Item[]) => items.reduce((sum, item) => sum + (COUNTS[item.to]?.value ?? 0), 0)

const route = useRoute()
const isActive = (item: Item) => (item === TODAY ? route.path === item.to : route.path === item.to || route.path.startsWith(`${item.to}/`))

/** Kept on this device: what the menu looked like last time. */
function remembered(key: string, otherwise: string[]): string[] {
  try {
    const saved: unknown = JSON.parse(localStorage.getItem(key) ?? 'null')
    return Array.isArray(saved) ? saved.filter((item) => typeof item === 'string') : otherwise
  } catch {
    return otherwise
  }
}
function remember(key: string, value: string[]) {
  try {
    localStorage.setItem(key, JSON.stringify(value))
  } catch {
    /* storage blocked: it lasts until the page closes */
  }
}

// ------------------------------------------------------------ pinned: saved on the server, the same on every device
const nameOf = (item: Item) => item.to.slice('/admin/'.length)
const pinned = ref(remembered('admin-pinned', []))
watch(pinned, (names) => remember('admin-pinned', names))
onMounted(async () => {
  const saved = await api<{ pinned: string[] }>('/admin/menu').catch(() => undefined)
  if (saved && !saving.value) pinned.value = saved.pinned
})
const every = GROUPS.flatMap((group) => group.items)
const pins = computed(() => pinned.value.map((name) => every.find((item) => nameOf(item) === name)).filter((item) => !!item))
const saving = ref(false)
async function togglePin(item: Item) {
  if (saving.value) return
  saving.value = true
  const before = pinned.value
  const name = nameOf(item)
  pinned.value = before.includes(name) ? before.filter((other) => other !== name) : [...before, name]
  const saved = await run(() => api<{ pinned: string[] }>('/admin/menu', { method: 'PUT', body: JSON.stringify({ pinned: pinned.value }) }))
  pinned.value = saved?.pinned ?? before
  saving.value = false
}

// ------------------------------------------------------------ groups
const open = ref(remembered('admin-menu-open', ['Clients and money', 'Teaching']))
watch(open, (names) => remember('admin-menu-open', names))
const toggle = (name: string) => (open.value = open.value.includes(name) ? open.value.filter((other) => other !== name) : [...open.value, name])
/** A pinned tab stands on top only, not twice. */
const groups = computed(() => GROUPS.map((group) => ({ ...group, items: group.items.filter((item) => !pinned.value.includes(nameOf(item))) })).filter((group) => group.items.length))
/** Coming to a page inside a folded group opens it, so the menu always shows where you are. */
watch(() => route.path, () => {
  const here = groups.value.find((group) => group.items.some(isActive))
  if (here && !open.value.includes(here.name)) toggle(here.name)
}, { immediate: true })

const sections = computed(() => [
  { name: '', items: [TODAY], fold: false },
  ...(pins.value.length ? [{ name: 'Pinned', items: pins.value, fold: false }] : []),
  ...groups.value.map((group) => ({ ...group, fold: true })),
])
</script>

<template>
  <nav aria-label="Admin">
    <section v-for="section in sections" :key="section.name">
      <button v-if="section.fold" class="head" :aria-expanded="open.includes(section.name)" @click="toggle(section.name)">
        <span>{{ section.name }}</span>
        <span v-if="!open.includes(section.name) && count(section.items)" class="a-count">{{ count(section.items) }}</span>
        <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" aria-hidden="true"><path :d="FOLD" /></svg>
      </button>
      <p v-else-if="section.name" class="head">{{ section.name }}</p>
      <template v-if="!section.fold || open.includes(section.name)">
        <div v-for="item in section.items" :key="item.to" class="row" :class="{ active: isActive(item) }">
          <RouterLink :to="item.to" class="link">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="item.icon" /></svg>
            <span>{{ item.label }}</span>
            <span v-if="COUNTS[item.to]?.value" class="a-count" :title="`${COUNTS[item.to]!.value} waiting for you`">{{ COUNTS[item.to]!.value }}</span>
          </RouterLink>
          <button v-if="item !== TODAY" class="pin" :class="{ on: section.name === 'Pinned' }" :aria-label="section.name === 'Pinned' ? `Unpin ${item.label}` : `Pin ${item.label} to the top`" :title="section.name === 'Pinned' ? 'Unpin' : 'Pin to the top'" @click="togglePin(item)">
            <svg width="16" height="16" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2" stroke-linejoin="round" aria-hidden="true"><path :d="PIN" /></svg>
          </button>
        </div>
      </template>
    </section>
  </nav>
</template>

<style scoped>
nav { display: grid; gap: 10px; }
section { display: grid; gap: 1px; }
.head { display: flex; align-items: center; gap: 8px; width: 100%; box-sizing: border-box; margin: 0; padding: 5px 10px 6px; border: 0; background: none; color: var(--color-accent); font-family: var(--font-pixel); font-weight: 450; font-size: 18px; line-height: 1; text-align: start; }
button.head { cursor: var(--cursor-pointer); }
button.head:hover { color: var(--color-ink); }
button.head svg { margin-left: auto; }
.head .a-count + svg { margin-left: 0; }
.head .a-count { margin-left: auto; }
.head[aria-expanded='true'] svg { transform: rotate(180deg); }
.row { position: relative; display: flex; align-items: stretch; color: var(--a-muted); font-weight: 550; }
.row:hover { color: var(--color-ink); background: var(--a-raised); }
.row.active { color: var(--color-ink); background: var(--a-raised); box-shadow: inset 4px 0 0 var(--color-gold); }
.row.active .link svg { color: var(--color-gold); }
.link { flex: 1; min-width: 0; display: flex; align-items: center; gap: 11px; padding: 8px 0 8px 10px; }
.link svg { flex: none; }
.link .a-count { margin-left: auto; }
.pin { flex: none; display: grid; place-items: center; width: 34px; padding: 0; border: 0; background: none; color: var(--a-muted); cursor: var(--cursor-pointer); }
.pin svg { fill: none; }
.pin.on { color: var(--color-gold); }
.pin.on svg { fill: currentColor; }
.pin:hover { color: var(--color-gold); }
/* With a mouse the pin waits until you point at the tab; on a phone it is always there. */
@media (hover: hover) and (min-width: 901px) {
  .pin { opacity: 0; }
  .row:hover .pin, .pin:focus-visible { opacity: 1; }
}
@media (max-width: 900px) { .row, button.head { min-height: 44px; } .pin { width: 44px; } }
</style>
