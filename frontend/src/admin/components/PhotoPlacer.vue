<script setup lang="ts">
import { computed, ref } from 'vue'
import AboutArt from '@/components/site/AboutArt.vue'
import ryan from '@/assets/about/ryan.webp'
import { PHOTO_PLACE, type PhotoPlace } from '@/lib/types'

/** The photo as the About page shows it: drag it to move it, scroll or slide to resize it. */
defineProps<{ src: string }>()
const place = defineModel<PhotoPlace>({ required: true })
const LIMITS = { size: [20, 250], x: [-50, 150], y: [-50, 200] } as const
const art = ref<HTMLElement>()
const usual = computed(() => JSON.stringify(place.value) === JSON.stringify(PHOTO_PLACE))

function change(changes: Partial<PhotoPlace>) {
  const next = { ...place.value, ...changes }
  for (const key of ['size', 'x', 'y'] as const) next[key] = Math.round(Math.min(LIMITS[key][1], Math.max(LIMITS[key][0], Number(next[key]) || 0)) * 10) / 10
  place.value = next
}

let drag: { startX: number; startY: number; x: number; y: number; side: number } | null = null
function onDown(event: PointerEvent) {
  // The square the percentages are of, which is smaller than the whole picture.
  const side = art.value?.querySelector('.portrait')?.clientWidth
  if (!side) return
  drag = { startX: event.clientX, startY: event.clientY, x: place.value.x, y: place.value.y, side }
  art.value!.setPointerCapture(event.pointerId)
}
function onMove(event: PointerEvent) {
  if (drag) change({ x: drag.x + ((event.clientX - drag.startX) / drag.side) * 100, y: drag.y + ((event.clientY - drag.startY) / drag.side) * 100 })
}
const onWheel = (event: WheelEvent) => change({ size: place.value.size + (event.deltaY < 0 ? 2 : -2) })
function onKey(event: KeyboardEvent) {
  const step = event.shiftKey ? 2 : 0.5
  const moves: Record<string, Partial<PhotoPlace>> = {
    ArrowLeft: { x: place.value.x - step }, ArrowRight: { x: place.value.x + step }, ArrowUp: { y: place.value.y - step }, ArrowDown: { y: place.value.y + step },
  }
  if (!moves[event.key]) return
  event.preventDefault()
  change(moves[event.key]!)
}
</script>

<template>
  <div class="a-stack">
    <div
      ref="art" class="stage" tabindex="0" aria-label="Your photo on the About page. Drag to move it, scroll to resize it, arrow keys to nudge it."
      @pointerdown.prevent="onDown" @pointermove="onMove" @pointerup="drag = null" @pointercancel="drag = null" @wheel.prevent="onWheel" @keydown="onKey"
    >
      <AboutArt :src="src || ryan" alt="" :place="place" />
      <div class="s-ground ground" />
    </div>
    <p class="a-hint" style="margin: 0">This is how it looks on the About page. <b>Drag</b> to move, <b>scroll</b> to resize, <b>arrow keys</b> to nudge.</p>
    <div>
      <label class="a-label" for="photo-size">Size: {{ Math.round(place.size) }}%</label>
      <input id="photo-size" :value="place.size" type="range" :min="LIMITS.size[0]" :max="LIMITS.size[1]" step="1" class="range" @input="change({ size: Number(($event.target as HTMLInputElement).value) })" />
      <p class="a-hint">At 100% the whole photo fits.</p>
    </div>
    <div class="a-row"><slot /><button type="button" class="a-btn" :disabled="usual" @click="place = { ...PHOTO_PLACE }">Reset size and place</button></div>
  </div>
</template>

<style scoped>
.stage { position: relative; overflow: hidden; outline: none; user-select: none; touch-action: none; cursor: grab; border: 1px solid var(--a-border-strong); background: var(--color-canvas) url('@/assets/pixel/sky.png') center bottom 48px / 1920px 570px repeat-x; image-rendering: pixelated; }
.stage:active { cursor: grabbing; }
.stage:focus-visible { box-shadow: 0 0 0 2px var(--color-accent); }
.stage :deep(img) { pointer-events: none; }
.ground { position: relative; height: 48px; }
.range { width: 100%; accent-color: var(--color-primary); }
</style>
