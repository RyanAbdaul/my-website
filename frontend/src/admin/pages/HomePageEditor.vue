<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { api } from '@/lib/api'
import HeroArt from '@/components/site/HeroArt.vue'
import { DEFAULT_HERO, rememberHero, type HeroLayer, type HeroSettings } from '@/lib/hero'
import ImageUpload from '../components/ImageUpload.vue'
import { confirm, run } from '../ui'

type LayerName = 'character' | 'sword'
const labels: Record<LayerName, string> = { character: 'Character', sword: 'Sword' }

const clone = (hero: HeroSettings): HeroSettings => JSON.parse(JSON.stringify(hero))
const saved = ref<HeroSettings>()
const draft = ref<HeroSettings>()
const selected = ref<LayerName>('character')
const busy = ref(false)
const box = ref<HTMLElement>()

const layer = computed<HeroLayer>(() => draft.value![selected.value])
const dirty = computed(() => !!draft.value && JSON.stringify(draft.value) !== JSON.stringify(saved.value))
const imageUrl = computed({
  get: () => layer.value.imageUrl ?? '',
  set: (value: string) => (layer.value.imageUrl = value || null),
})

onMounted(async () => {
  const hero = await run(() => api<HeroSettings>('/site/hero'))
  saved.value = clone(hero ?? DEFAULT_HERO)
  draft.value = clone(saved.value)
  window.addEventListener('beforeunload', warnOnUnload)
})
onBeforeUnmount(() => window.removeEventListener('beforeunload', warnOnUnload))
function warnOnUnload(event: BeforeUnloadEvent) {
  if (dirty.value) event.preventDefault()
}
onBeforeRouteLeave(async () => !dirty.value || (await confirm({ title: 'Leave without saving?', message: 'Your changes to the home page art will be lost.', confirmLabel: 'Leave', danger: true })))

// ------------------------------------------------------------------ dragging with the mouse

const clamp = (value: number, min: number, max: number) => Math.min(max, Math.max(min, value))
const round = (value: number) => Math.round(value * 100) / 100
let drag: { name: LayerName; startX: number; startY: number; x: number; y: number } | null = null

function onPointerDown(event: PointerEvent) {
  const element = (event.target as HTMLElement).closest<HTMLElement>('[data-layer]')
  if (!element || !draft.value) return
  const name = element.dataset.layer as LayerName
  selected.value = name
  drag = { name, startX: event.clientX, startY: event.clientY, x: draft.value[name].x, y: draft.value[name].y }
  box.value?.setPointerCapture(event.pointerId)
  event.preventDefault()
}
function onPointerMove(event: PointerEvent) {
  if (!drag || !box.value || !draft.value) return
  const rect = box.value.getBoundingClientRect()
  const target = draft.value[drag.name]
  target.x = round(clamp(drag.x + ((event.clientX - drag.startX) / rect.width) * 100, -50, 150))
  target.y = round(clamp(drag.y + ((event.clientY - drag.startY) / rect.height) * 100, -50, 150))
}
function onPointerUp(event: PointerEvent) {
  drag = null
  if (box.value?.hasPointerCapture(event.pointerId)) box.value.releasePointerCapture(event.pointerId)
}
/** Mouse wheel resizes the selected picture; Shift + wheel rotates it. */
function onWheel(event: WheelEvent) {
  if (!draft.value) return
  event.preventDefault()
  const direction = event.deltaY < 0 ? 1 : -1
  if (event.shiftKey) layer.value.rotation = clamp(layer.value.rotation + direction * 2, -180, 180)
  else layer.value.width = round(clamp(layer.value.width + direction * 2, 5, 200))
}
/** Arrow keys nudge the selected picture (hold Shift for bigger steps). */
function onKey(event: KeyboardEvent) {
  const step = event.shiftKey ? 2 : 0.5
  const moves: Record<string, [number, number]> = { ArrowLeft: [-step, 0], ArrowRight: [step, 0], ArrowUp: [0, -step], ArrowDown: [0, step] }
  const move = moves[event.key]
  if (!move) return
  event.preventDefault()
  layer.value.x = round(clamp(layer.value.x + move[0], -50, 150))
  layer.value.y = round(clamp(layer.value.y + move[1], -50, 150))
}

// ------------------------------------------------------------------ resets & saving

function resetPosition(name: LayerName = selected.value) {
  const original = DEFAULT_HERO[name]
  Object.assign(draft.value![name], { x: original.x, y: original.y, width: original.width, rotation: original.rotation })
}
async function resetAll() {
  const ok = await confirm({
    title: 'Reset the home page art?',
    message: 'This brings back the original character and sword in their original places. Nothing is saved until you click Save.',
    confirmLabel: 'Reset all',
  })
  if (ok) draft.value = clone(DEFAULT_HERO)
}
function discard() {
  draft.value = clone(saved.value!)
}
async function save() {
  if (!draft.value) return
  busy.value = true
  const result = await run(
    () => api<HeroSettings>('/admin/site/hero', { method: 'PUT', body: JSON.stringify(draft.value) }),
    'Saved — the home page now shows this.',
  )
  busy.value = false
  if (result) {
    saved.value = clone(result)
    draft.value = clone(result)
    rememberHero(result)
  }
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Home page art</h1>
        <p>Change the character and the sword, and drag them where you want. Visitors see it after you save.</p>
      </div>
      <div class="a-row">
        <a href="/" target="_blank" rel="noopener" class="a-btn">View home page ↗</a>
        <button class="a-btn" :disabled="!dirty || busy" @click="discard">Discard changes</button>
        <button class="a-btn a-btn-primary" :disabled="!dirty || busy" @click="save">{{ busy ? 'Saving…' : dirty ? 'Save' : 'Saved' }}</button>
      </div>
    </div>

    <div v-if="!draft" class="a-skeleton" style="height: 520px" />
    <div v-else class="editor">
      <div>
        <div
          ref="box" class="stage" tabindex="0" aria-label="Hero preview. Drag a picture to move it, scroll to resize, Shift+scroll to rotate, arrow keys to nudge."
          @pointerdown="onPointerDown" @pointermove="onPointerMove" @pointerup="onPointerUp" @pointercancel="onPointerUp"
          @wheel="onWheel" @keydown="onKey"
        >
          <HeroArt :hero="draft" :selected="selected" editing />
        </div>
        <p class="a-hint tips">
          <b>Drag</b> to move · <b>scroll</b> to resize · <b>Shift + scroll</b> to rotate · <b>arrow keys</b> to nudge.
          The square is the art area on the home page; it scales the same on phones.
        </p>
      </div>

      <aside class="a-card a-card-pad a-stack panel">
        <div class="a-tabs" role="tablist">
          <button v-for="name in (['character', 'sword'] as const)" :key="name" class="a-tab" role="tab" :aria-selected="selected === name" @click="selected = name">{{ labels[name] }}</button>
        </div>

        <template v-if="selected === 'sword'">
          <label class="a-check"><input v-model="draft.swordVisible" type="checkbox" />Show the sword</label>
          <label class="a-check"><input v-model="draft.swordFloat" type="checkbox" :disabled="!draft.swordVisible" />Gentle floating animation</label>
        </template>

        <div :class="{ off: selected === 'sword' && !draft.swordVisible }" class="a-stack">
          <ImageUpload v-model="imageUrl" folder="site" :label="`${labels[selected]} picture`" aspect="1" :max-dimension="1400" :removable="false" />
          <button v-if="layer.imageUrl" class="a-btn a-btn-ghost a-btn-sm" @click="layer.imageUrl = null">Use the original {{ labels[selected].toLowerCase() }}</button>
          <p class="a-hint">PNG or WebP with a transparent background looks best.</p>

          <div>
            <label class="a-label" :for="`size-${selected}`">Size — {{ Math.round(layer.width) }}%</label>
            <input :id="`size-${selected}`" v-model.number="layer.width" type="range" min="5" max="200" step="0.5" class="range" />
          </div>
          <div>
            <label class="a-label" :for="`rotation-${selected}`">Rotation — {{ Math.round(layer.rotation) }}°</label>
            <input :id="`rotation-${selected}`" v-model.number="layer.rotation" type="range" min="-180" max="180" step="1" class="range" />
          </div>
          <div class="xy">
            <div><label class="a-label" :for="`x-${selected}`">Left ↔ right (%)</label><input :id="`x-${selected}`" v-model.number="layer.x" class="a-input" type="number" min="-50" max="150" step="0.5" /></div>
            <div><label class="a-label" :for="`y-${selected}`">Top ↕ bottom (%)</label><input :id="`y-${selected}`" v-model.number="layer.y" class="a-input" type="number" min="-50" max="150" step="0.5" /></div>
          </div>
          <button class="a-btn" @click="resetPosition()">↺ Reset {{ labels[selected].toLowerCase() }} position</button>
        </div>

        <hr />
        <button class="a-btn a-btn-ghost" @click="resetAll">Reset all to default…</button>
        <p class="a-hint" style="margin: 0">{{ dirty ? 'You have unsaved changes.' : 'Everything is saved.' }}</p>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.editor { display: grid; grid-template-columns: minmax(0, 560px) minmax(280px, 1fr); gap: 22px; align-items: start; }
@media (max-width: 960px) { .editor { grid-template-columns: 1fr; } }
.stage {
  position: relative; overflow: hidden; border-radius: 16px; outline: none; user-select: none; touch-action: none;
  border: 1px solid var(--a-border-strong);
  background: radial-gradient(circle at 20% 3%, color-mix(in srgb, var(--color-primary) 22%, transparent), transparent 60%), #000;
  background-image: radial-gradient(circle at 20% 3%, color-mix(in srgb, var(--color-primary) 22%, transparent), transparent 60%),
    linear-gradient(color-mix(in srgb, var(--color-ink) 5%, transparent) 1px, transparent 1px),
    linear-gradient(90deg, color-mix(in srgb, var(--color-ink) 5%, transparent) 1px, transparent 1px);
  background-size: auto, 10% 10%, 10% 10%;
}
.stage:focus-visible { box-shadow: 0 0 0 2px var(--color-accent); }
.tips { line-height: 1.6; }
.panel { position: sticky; top: 70px; }
.range { width: 100%; accent-color: var(--color-primary); }
.xy { display: grid; grid-template-columns: 1fr 1fr; gap: 10px; }
.off { opacity: .4; pointer-events: none; }
hr { border: 0; border-top: 1px solid var(--a-border); margin: 4px 0; }
</style>
