<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import SocialIcon from '@/components/pixel/SocialIcon.vue'
import { api } from '@/lib/api'
import { drawnIcon, fullUrl, siteOf, SOCIAL_SITES, type SocialLink, type SocialSite } from '@/lib/social'
import ImageUpload from '../components/ImageUpload.vue'
import { confirm, run } from '../ui'

/** The icons in the footer and on the About page. Nothing changes on the site until "Save". */
type Row = SocialLink & { visible: boolean; key: number }
const MAX_LINKS = 20
const sites = Object.keys(SOCIAL_SITES) as SocialSite[]
const COLORS = ['#8328e6', '#1c6be8', '#2f7f86', '#1f9d55', '#ffc540', '#e8500a', '#e02020', '#c13584', '#3a3f4b', '#ffffff']

const rows = ref<Row[]>()
const saved = ref('')
const editing = ref<number | null>(null)
const ownPicture = ref(false)
const busy = ref(false)
let nextKey = 1

const plain = (list: Row[]) => list.map(({ key: _key, ...link }) => link)
const dirty = computed(() => !!rows.value && JSON.stringify(plain(rows.value)) !== saved.value)
const shown = computed(() => rows.value?.filter((row) => row.visible) ?? [])

function show(links: Omit<Row, 'key'>[]) {
  saved.value = JSON.stringify(links)
  rows.value = links.map((link) => ({ ...link, key: nextKey++ }))
}
onMounted(async () => {
  window.addEventListener('beforeunload', warnOnUnload)
  const links = await run(() => api<Omit<Row, 'key'>[]>('/admin/site/social'))
  if (links) show(links)
})
onBeforeUnmount(() => window.removeEventListener('beforeunload', warnOnUnload))
function warnOnUnload(event: BeforeUnloadEvent) {
  if (dirty.value) event.preventDefault()
}
onBeforeRouteLeave(async () => !dirty.value || (await confirm({ title: 'Leave without saving?', message: 'Your changes to the social links will be lost.', confirmLabel: 'Leave', danger: true })))

async function add(site: SocialSite) {
  const { label, color } = SOCIAL_SITES[site]
  const row: Row = { name: site === 'link' ? '' : label, url: '', icon: drawnIcon(site), color, visible: true, key: nextKey++ }
  rows.value!.push(row)
  await nextTick()
  document.getElementById(`${site === 'link' ? 'name' : 'url'}-${row.key}`)?.focus()
}
function move(index: number, by: number) {
  const list = rows.value!
  list.splice(index + by, 0, ...list.splice(index, 1))
}
function toggleEditor(row: Row) {
  editing.value = editing.value === row.key ? null : row.key
  ownPicture.value = !row.icon.startsWith('pixel:')
}
/** A new icon brings its own colour and name, unless those were changed by hand. */
function pick(row: Row, site: SocialSite) {
  const before = siteOf(row.icon)
  if (!before || row.color === SOCIAL_SITES[before].color) row.color = SOCIAL_SITES[site].color
  if (site !== 'link' && (!row.name || (before && row.name === SOCIAL_SITES[before].label))) row.name = SOCIAL_SITES[site].label
  row.icon = drawnIcon(site)
}
function placeholder(row: Row) {
  const site = siteOf(row.icon)
  const profile = site && (SOCIAL_SITES[site] as { profile?: string }).profile
  return profile ? `@yourname or ${profile}…` : 'https://…'
}

async function save() {
  rows.value!.forEach((row) => (row.url = fullUrl(row.url, row.icon)))
  await nextTick()
  busy.value = true
  const links = await run(() => api<Omit<Row, 'key'>[]>('/admin/site/social', { method: 'PUT', body: JSON.stringify({ links: plain(rows.value!) }) }), 'Saved. The site shows it now.')
  busy.value = false
  if (!links) return
  editing.value = null
  show(links)
}
</script>

<template>
  <div class="a-page page">
    <div class="a-page-head"><div><h1>Social links</h1><p>The icons at the bottom of every page and at the top of your About page.</p></div></div>

    <div v-if="!rows" class="a-card a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
    <form v-else @submit.prevent="save">
      <section class="a-card a-card-pad">
        <h2>How it looks</h2>
        <div v-if="shown.length" class="preview"><SocialIcon v-for="row in shown" :key="row.key" :icon="row.icon" :color="row.color" /></div>
        <p v-else class="a-muted none">Nothing to show yet. Add your first one below.</p>
      </section>

      <ol v-if="rows.length" class="list">
        <li v-for="(row, index) in rows" :key="row.key" class="a-card a-card-pad" :class="{ off: !row.visible }">
          <div class="top">
            <button type="button" class="icon" :aria-expanded="editing === row.key" :aria-label="`Change the icon and colour of ${row.name || 'this link'}`" @click="toggleEditor(row)"><SocialIcon :icon="row.icon" :color="row.color" /></button>
            <div class="fields">
              <div><label class="a-label" :for="`name-${row.key}`">Name</label><input :id="`name-${row.key}`" v-model="row.name" class="a-input" maxlength="40" required /></div>
              <div><label class="a-label" :for="`url-${row.key}`">Link</label><input :id="`url-${row.key}`" v-model="row.url" class="a-input" maxlength="500" inputmode="url" autocapitalize="off" autocorrect="off" spellcheck="false" :placeholder="placeholder(row)" required @blur="row.url = fullUrl(row.url, row.icon)" /></div>
            </div>
          </div>

          <div v-if="editing === row.key" class="editor">
            <div class="a-tabs" role="tablist" aria-label="Icon type">
              <button type="button" class="a-tab" role="tab" :aria-selected="!ownPicture" @click="ownPicture = false">Pixel icon</button>
              <button type="button" class="a-tab" role="tab" :aria-selected="ownPicture" @click="ownPicture = true">Upload my own</button>
            </div>
            <div v-if="ownPicture" class="own"><ImageUpload :model-value="siteOf(row.icon) ? '' : row.icon" folder="site" label="Icon picture" aspect="1" :max-dimension="256" :removable="false" @uploaded="row.icon = $event" /></div>
            <div v-else class="options" role="radiogroup" aria-label="Icon">
              <label v-for="site in sites" :key="site" class="option" :title="SOCIAL_SITES[site].label">
                <input type="radio" :name="`icon-${row.key}`" :checked="siteOf(row.icon) === site" :aria-label="SOCIAL_SITES[site].label" @change="pick(row, site)" />
                <SocialIcon :icon="drawnIcon(site)" :color="siteOf(row.icon) === site ? row.color : SOCIAL_SITES[site].color" />
              </label>
            </div>
            <p :id="`color-${row.key}`" class="a-label">Colour</p>
            <div class="options" role="group" :aria-labelledby="`color-${row.key}`">
              <button v-for="color in COLORS" :key="color" type="button" class="swatch" :style="{ background: color }" :aria-label="color" :aria-pressed="row.color === color" @click="row.color = color" />
              <label class="any"><input v-model="row.color" type="color" /> Any colour</label>
            </div>
          </div>

          <div class="tools">
            <label class="a-check"><input v-model="row.visible" type="checkbox" /> Show on the site</label>
            <span class="a-spacer" />
            <button type="button" class="a-btn a-btn-sm" @click="toggleEditor(row)">{{ editing === row.key ? 'Done' : 'Icon & colour' }}</button>
            <button type="button" class="a-btn a-btn-ghost a-btn-sm" :disabled="index === 0" :aria-label="`Move ${row.name} up`" @click="move(index, -1)">↑</button>
            <button type="button" class="a-btn a-btn-ghost a-btn-sm" :disabled="index === rows.length - 1" :aria-label="`Move ${row.name} down`" @click="move(index, 1)">↓</button>
            <button type="button" class="a-btn a-btn-ghost a-btn-sm" @click="rows.splice(index, 1)">Remove</button>
          </div>
        </li>
      </ol>

      <section v-if="rows.length < MAX_LINKS" class="a-card a-card-pad add">
        <h2>Add one</h2>
        <div class="choices">
          <button v-for="site in sites" :key="site" type="button" class="choice" @click="add(site)"><SocialIcon :icon="drawnIcon(site)" :color="SOCIAL_SITES[site].color" /><span>{{ SOCIAL_SITES[site].label }}</span></button>
        </div>
      </section>

      <div v-if="dirty" class="save">
        <span class="a-muted">Not saved yet</span>
        <button class="a-btn a-btn-primary" :disabled="busy">{{ busy ? 'Saving…' : 'Save' }}</button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.page { max-width: 860px; }
.preview, .options { display: flex; flex-wrap: wrap; gap: 8px; }
.preview { margin-top: 12px; padding: 14px; background: var(--color-well); }
.none { margin: 10px 0 0; }
.list { list-style: none; margin: 14px 0 0; padding: 0; display: grid; gap: 12px; }
.off .top { opacity: .55; }
.top { display: flex; gap: 14px; align-items: flex-start; }
.icon { padding: 0; border: 0; background: none; cursor: var(--cursor-pointer); margin-top: 18px; }
.icon:hover { --line-color: var(--color-gold); }
.fields { flex: 1; min-width: 0; display: grid; gap: 12px; grid-template-columns: minmax(0, 1fr) minmax(0, 2fr); }
.editor { display: grid; gap: 14px; justify-items: start; margin-top: 16px; padding: 14px; background: var(--color-well); }
.editor .a-label { margin: 4px 0 -6px; }
.own { width: 140px; }
.option { position: relative; display: block; cursor: var(--cursor-pointer); }
.option input { position: absolute; inset: 0; width: 100%; height: 100%; margin: 0; opacity: 0; cursor: inherit; z-index: 1; }
.option:hover, .option:has(:checked) { --line-color: var(--color-gold); }
.option:has(:focus-visible) { outline: 2px solid #fff; outline-offset: 2px; }
.swatch { width: 38px; height: 38px; border: 3px solid #000; cursor: var(--cursor-pointer); }
.swatch[aria-pressed='true'] { box-shadow: 0 0 0 3px var(--color-gold); }
.any { display: inline-flex; align-items: center; gap: 8px; color: var(--a-muted); cursor: var(--cursor-pointer); }
.any input { width: 44px; height: 38px; padding: 0; border: 3px solid #000; background: none; cursor: inherit; }
.tools { display: flex; flex-wrap: wrap; align-items: center; gap: 6px; margin-top: 14px; }
.add { margin-top: 14px; }
.choices { display: grid; grid-template-columns: repeat(auto-fill, minmax(84px, 1fr)); gap: 12px 6px; margin-top: 14px; }
.choice { display: grid; justify-items: center; gap: 5px; padding: 4px 0; border: 0; background: none; color: var(--a-muted); font-family: var(--font-pixel); font-size: 17px; line-height: 1; cursor: var(--cursor-pointer); }
.choice:hover { color: var(--color-ink); --line-color: var(--color-gold); }
.save { position: sticky; bottom: 12px; z-index: 5; display: flex; align-items: center; justify-content: space-between; gap: 12px; margin-top: 16px; padding: 12px 16px; background: var(--a-raised); border: 2px solid var(--color-gold); }
@media (max-width: 900px) { .save { bottom: calc(72px + env(safe-area-inset-bottom)); } }
@media (max-width: 640px) { .fields { grid-template-columns: 1fr; } .tools .a-check { flex: 1 1 100%; } }
</style>
