<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { t } from '@/lib/i18n'
import { drawOpening, OPENING_FPS, OPENING_LASTS, openingSize } from '@/lib/opening'
import { rememberOpening } from '@/lib/openingSeen'
import { createSoundtrack } from '@/lib/openingSound'

/** The film before the home page, on the whole screen. It says `done` once: at its end, or when it is skipped. */
const emit = defineEmits<{ done: [] }>()
const canvas = ref<HTMLCanvasElement>()
const skip = ref<HTMLButtonElement>()
let context: CanvasRenderingContext2D | null = null
let image: ImageData | undefined
let request: number | undefined
let time = 0
let last: number | undefined
/** Not there in a browser without sound. */
let soundtrack: ReturnType<typeof createSoundtrack> | undefined
const hasSound = ref(false)
const audible = ref(false)

function finish() {
  if (request !== undefined) cancelAnimationFrame(request)
  request = undefined
  soundtrack?.finish()
  soundtrack = undefined
  emit('done')
}
/** The film is short, so with sound it starts from the beginning. */
async function toggleSound() {
  if (audible.value) return soundtrack?.mute()
  await soundtrack?.start()
  soundtrack?.rewind()
  time = 0
  last = undefined
}
const onHidden = () => soundtrack?.hidden(document.hidden)
function fit() {
  const box = canvas.value
  if (!box || !context) return
  const { width, height, scale } = openingSize(window.innerWidth, window.innerHeight)
  box.width = width
  box.height = height
  box.style.width = `${width * scale}px`
  box.style.height = `${height * scale}px`
  image = context.createImageData(width, height)
  render()
}
function render() {
  if (!context || !image) return
  drawOpening(image, time)
  context.putImageData(image, 0, 0)
}
function tick(now: number) {
  request = requestAnimationFrame(tick)
  // Only now: in a tab that was opened behind another one, nobody has seen it yet.
  if (last === undefined) rememberOpening()
  last ??= now
  // A little slack, so a 60 Hz screen doesn't skip every other frame.
  if (now - last < 1000 / OPENING_FPS - 3) return
  // On a slow device, or in a tab that was hidden, the film waits instead of jumping ahead.
  time += Math.min(now - last, 100) / 1000
  last = now
  if (time >= OPENING_LASTS) return finish()
  soundtrack?.follow(time)
  try {
    render()
  } catch {
    // Whatever happens to the film, the page must open.
    finish()
  }
}
const onKey = (event: KeyboardEvent) => event.key === 'Escape' && finish()

onMounted(() => {
  context = canvas.value!.getContext('2d')
  if (!context) return finish()
  try {
    soundtrack = createSoundtrack((on) => (audible.value = on))
    hasSound.value = true
  } catch {
    // Then it is a silent film.
  }
  fit()
  skip.value?.focus({ preventScroll: true })
  window.addEventListener('resize', fit)
  window.addEventListener('keydown', onKey)
  document.addEventListener('visibilitychange', onHidden)
  request = requestAnimationFrame(tick)
})
onBeforeUnmount(() => {
  if (request !== undefined) cancelAnimationFrame(request)
  window.removeEventListener('resize', fit)
  window.removeEventListener('keydown', onKey)
  document.removeEventListener('visibilitychange', onHidden)
  soundtrack?.finish()
})
</script>

<template>
  <div class="opening">
    <canvas ref="canvas" aria-hidden="true" />
    <div class="buttons">
      <button v-if="hasSound" type="button" class="s-btn s-btn-sm" :class="{ 's-btn-primary': !audible }" @click="toggleSound">{{ audible ? t('Mute') : t('Play with sound') }}</button>
      <button ref="skip" type="button" class="s-btn s-btn-sm" :aria-label="t('Skip the opening scene')" @click="finish">{{ t('Skip') }}</button>
    </div>
  </div>
</template>

<style scoped>
/* Under the wall of blocks (90), over everything else. */
.opening { position: fixed; inset: 0; z-index: 89; overflow: hidden; background: #000; }
canvas { position: absolute; top: 0; left: 0; image-rendering: pixelated; }
.buttons { position: absolute; display: flex; gap: .5rem; inset-inline-end: 1rem; bottom: max(1rem, env(safe-area-inset-bottom)); }
</style>
