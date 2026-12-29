<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/lib/api'
import { isOn, TABS, type AdminPage, type AdminTab } from '../menu'
import { waitingOn } from '../notifications'
import { run } from '../ui'

/** The side bar: what you pinned on top, then the pages of one tab. On a phone the tabs are here too, above the pages. */
const tab = defineModel<AdminTab>({ required: true })
const PIN = 'M9 3h6l-1 6 4 4H6l4-4zM12 13v8'

const route = useRoute()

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
const nameOf = (item: AdminPage) => item.to.slice('/admin/'.length)
const pinned = ref(remembered('admin-pinned', []))
watch(pinned, (names) => remember('admin-pinned', names))
onMounted(async () => {
  const saved = await api<{ pinned: string[] }>('/admin/menu').catch(() => undefined)
  if (saved && !saving.value) pinned.value = saved.pinned
})
const every = TABS.flatMap((tab) => tab.pages)
const pins = computed(() => pinned.value.map((name) => every.find((item) => nameOf(item) === name)).filter((item) => !!item))
const saving = ref(false)
async function togglePin(item: AdminPage) {
  if (saving.value) return
  saving.value = true
  const before = pinned.value
  const name = nameOf(item)
  pinned.value = before.includes(name) ? before.filter((other) => other !== name) : [...before, name]
  const saved = await run(() => api<{ pinned: string[] }>('/admin/menu', { method: 'PUT', body: JSON.stringify({ pinned: pinned.value }) }))
  pinned.value = saved?.pinned ?? before
  saving.value = false
}

/** Pinned pages of the other tabs: those of this tab are already in the list below, so nothing stands here twice. */
const pinsElsewhere = computed(() => pins.value.filter((item) => !tab.value.pages.includes(item)))
const sections = computed(() => [...(pinsElsewhere.value.length ? [{ name: 'Pinned', items: pinsElsewhere.value }] : []), { name: tab.value.name, items: tab.value.pages }])
const canPin = (item: AdminPage) => !TABS[0]!.pages.includes(item)
const isPinned = (item: AdminPage) => pinned.value.includes(nameOf(item))
</script>

<template>
  <nav aria-label="Admin">
    <div class="a-tabs tabs">
      <button v-for="one in TABS" :key="one.name" class="a-tab" :aria-pressed="one === tab" @click="tab = one">
        {{ one.name }}<span v-if="waitingOn(one.pages)" class="a-count">{{ waitingOn(one.pages) }}</span>
      </button>
    </div>
    <section v-for="section in sections" :key="section.name">
      <p class="head">{{ section.name }}</p>
      <div v-for="item in section.items" :key="item.to" class="row" :class="{ active: isOn(item, route.path) }">
        <RouterLink :to="item.to" class="link">
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path :d="item.icon" /></svg>
          <span>{{ item.label }}</span>
          <span v-if="waitingOn([item])" class="a-count" :title="`${waitingOn([item])} waiting for you`">{{ waitingOn([item]) }}</span>
        </RouterLink>
        <button v-if="canPin(item)" class="pin" :class="{ on: isPinned(item) }" :aria-label="isPinned(item) ? `Unpin ${item.label}` : `Pin ${item.label}, to see it in every tab`" :title="isPinned(item) ? 'Unpin' : 'Pin, to see it in every tab'" @click="togglePin(item)">
          <svg width="16" height="16" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2" stroke-linejoin="round" aria-hidden="true"><path :d="PIN" /></svg>
        </button>
      </div>
    </section>
  </nav>
</template>

<style scoped>
nav { display: grid; gap: 10px; }
.tabs { display: none; }
section { display: grid; gap: 1px; }
.head { display: flex; align-items: center; gap: 8px; width: 100%; box-sizing: border-box; margin: 0; padding: 5px 10px 6px; border: 0; background: none; color: var(--color-accent); font-family: var(--font-pixel); font-weight: 450; font-size: 18px; line-height: 1; text-align: start; }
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
  .pin:not(.on) { opacity: 0; }
  .row:hover .pin, .pin:focus-visible { opacity: 1; }
}
@media (max-width: 900px) {
  .row { min-height: 44px; }
  .pin { width: 44px; }
  .tabs { display: grid; grid-template-columns: 1fr 1fr; }
  .tabs .a-tab { min-height: 44px; }
  .tabs .a-tab[aria-pressed='true'] { background: var(--a-raised); color: var(--color-ink); box-shadow: inset 0 -3px 0 var(--color-gold); }
}
</style>
