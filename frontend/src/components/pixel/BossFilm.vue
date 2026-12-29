<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import type { Boss } from '@/lib/bosses'
import { CUES, drawBossFilm, FILM_FPS, TICKS } from '@/lib/bossFilm'
import { filmSize } from '@/lib/bossPlace'
import { createBossSound } from '@/lib/bossSound'
import { t } from '@/lib/i18n'
import { usePixelLoop } from '@/lib/pixelLoop'
import type { SceneName } from '@/lib/sprites'

/** A boss falls: half a minute on the whole screen, with sound, and then what to do with the victory. The slot holds the buttons. */
const props = defineProps<{ boss: Boss; scene?: SceneName; /** The course it guarded. */ title: string }>()
const emit = defineEmits<{ close: [] }>()

const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const box = ref<HTMLElement>()
const panel = ref<HTMLElement>()
const canvas = ref<HTMLCanvasElement>()
const zoom = ref(4)
const wide = ref(0)
const now = ref(0)
const done = ref(still)
const audible = ref(false)
const hasSound = ref(false)
let time = 0
let sound: ReturnType<typeof createBossSound> | undefined

const caption = computed(() =>
  now.value >= CUES.name && now.value < CUES.nameOff ? 'name' : now.value >= CUES.light + 3 && now.value < CUES.blow - 4 ? 'approved' : null)

async function finish() {
  if (done.value) return
  if (time * TICKS < CUES.panel) {
    time = CUES.panel / TICKS
    sound?.jump(CUES.panel)
  }
  done.value = true
  await nextTick()
  panel.value?.querySelector<HTMLElement>('a, button')?.focus()
}
function again() {
  time = 0
  now.value = 0
  done.value = false
  sound?.jump(0)
  box.value?.focus()
}
const { resize } = usePixelLoop(canvas, {
  width: 112, height: 100, fps: FILM_FPS,
  step: (seconds) => {
    time += seconds
    now.value = time * TICKS
    sound?.follow(now.value)
    if (now.value >= CUES.panel) void finish()
  },
  draw: (image, motionless) => drawBossFilm(image, { boss: props.boss, scene: props.scene, width: image.width, height: image.height }, motionless ? CUES.panel : Math.floor(time * FILM_FPS) / (FILM_FPS / TICKS)),
})
function fit() {
  const { width, height, scale } = filmSize(window.innerWidth, window.innerHeight)
  zoom.value = scale
  wide.value = width
  resize(width, height)
}
const toggleSound = () => (audible.value ? sound?.mute() : void sound?.start())
const onHidden = () => sound?.hidden(document.hidden)
function onKey(event: KeyboardEvent) {
  if (event.key === 'Escape') {
    if (done.value) emit('close')
    else void finish()
  }
  if (event.key !== 'Tab') return
  // The page behind it can't be reached.
  const stops = [...box.value!.querySelectorAll<HTMLElement>('a, button')]
  const edge = event.shiftKey ? stops[0] : stops.at(-1)
  if (document.activeElement === edge || !box.value!.contains(document.activeElement)) {
    event.preventDefault()
    ;(event.shiftKey ? stops.at(-1) : stops[0])?.focus()
  }
}
let before: Element | null = null
onMounted(() => {
  before = document.activeElement
  fit()
  box.value?.focus()
  document.documentElement.style.overflow = 'hidden'
  window.addEventListener('resize', fit)
  window.addEventListener('keydown', onKey)
  if (still) return
  try {
    sound = createBossSound(props.boss, (on) => (audible.value = on))
    hasSound.value = true
    document.addEventListener('visibilitychange', onHidden)
  } catch {
    // A browser without sound shows a silent film.
  }
})
onBeforeUnmount(() => {
  document.documentElement.style.overflow = ''
  window.removeEventListener('resize', fit)
  window.removeEventListener('keydown', onKey)
  document.removeEventListener('visibilitychange', onHidden)
  sound?.finish()
  ;(before as HTMLElement | null)?.focus?.()
})
</script>

<template>
  <Teleport to="body">
    <div ref="box" class="film" role="dialog" aria-modal="true" :aria-label="t('{boss} is beaten!', { boss: t(boss.name) })" tabindex="-1">
      <canvas ref="canvas" :style="{ width: `${wide * zoom}px` }" aria-hidden="true" />
      <Transition name="slam">
        <div v-if="!done && caption === 'name'" class="card">
          <strong>{{ t(boss.name) }}</strong>
          <span>“{{ t(boss.taunt) }}”</span>
        </div>
        <div v-else-if="!done && caption === 'approved'" class="card gold">
          <strong>{{ t('Your project was approved!') }}</strong>
          <span>{{ t('Its light goes into your sword.') }}</span>
        </div>
      </Transition>
      <div class="buttons">
        <button v-if="hasSound" type="button" class="s-btn s-btn-sm" @click="toggleSound">{{ audible ? t('Mute') : t('Play with sound') }}</button>
        <button v-if="!done" type="button" class="s-btn s-btn-sm" @click="finish">{{ t('Skip') }}</button>
      </div>
      <div v-if="done" ref="panel" class="s-card panel">
        <p class="small">{{ t('Boss beaten') }}</p>
        <h2 class="s-h2">{{ t(boss.name) }}</h2>
        <p class="s-muted"><bdi>{{ title }}</bdi></p>
        <div class="row">
          <slot />
          <button v-if="!still" type="button" class="s-btn" @click="again">{{ t('Watch it again') }}</button>
          <button type="button" class="s-btn" @click="emit('close')">{{ t('Close') }}</button>
        </div>
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.film { position: fixed; inset: 0; z-index: 1000; overflow: hidden; background: #000; outline: none; }
canvas { position: absolute; top: 0; left: 0; display: block; max-width: none; image-rendering: pixelated; pointer-events: none; }
.card { --px: clamp(3px, .5vw, 6px); position: absolute; top: clamp(4rem, 15vh, 9rem); left: 0; right: 0; display: grid; justify-items: center; gap: .9rem; padding: 0 1rem; text-align: center; pointer-events: none; }
.card strong { padding: .2em .7em .3em; background: #e5484d; color: #fff; box-shadow: var(--outline); font-family: var(--font-pixel); font-weight: 600; font-size: clamp(2.2rem, 7vw, 6rem); line-height: 1.05; text-wrap: balance; }
.card span { padding: .3em .8em .4em; background: #0d0620; color: #f2ecff; font-family: var(--font-pixel); font-weight: 450; font-size: clamp(1.25rem, 2.6vw, 2.2rem); line-height: 1.2; }
.card.gold strong { background: var(--color-gold); color: #2b1759; }
/* On a wide screen the sky is free on his side, not over its face. */
@media (orientation: landscape) { .card { right: 50%; left: 0; padding: 0 0 0 3vw; } .card strong { font-size: clamp(1.8rem, 5vw, 5.2rem); } }
.slam-enter-active { animation: slam .3s steps(5); }
.slam-leave-active { animation: slam .15s steps(3) reverse; }
@keyframes slam { from { transform: scale(2.6); opacity: 0; } }
.buttons { position: absolute; z-index: 2; display: flex; gap: .6rem; inset-inline-end: 1rem; bottom: max(1rem, env(safe-area-inset-bottom)); }
.panel { position: absolute; top: clamp(1rem, 5vh, 3rem); left: 50%; width: min(38rem, 100% - 2rem); box-sizing: border-box; padding: 1.1rem 1.4rem 1.4rem; text-align: center; transform: translateX(-50%); animation: drop .4s steps(6); }
@keyframes drop { from { transform: translate(-50%, -130%); } }
.panel p { margin: 0; }
.small { color: var(--color-gold); font-family: var(--font-pixel); font-weight: 500; font-size: 1.35rem; line-height: 1.2; }
.row { display: flex; flex-wrap: wrap; justify-content: center; gap: .6rem; margin-top: 1rem; }
@media (min-aspect-ratio: 5/4) { .panel { top: 50%; left: 4vw; width: min(34rem, 44vw); transform: translateY(-50%); animation-name: slide; } }
@keyframes slide { from { transform: translate(-120%, -50%); } }
@media (max-height: 520px) { .panel { padding: .6rem 1rem .8rem; } .panel .s-muted { display: none; } .row { margin-top: .5rem; } }
</style>
