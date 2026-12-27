<script lang="ts">
import { ref as shared } from 'vue'
/** The class whose last blow is on the whole screen. The others wait for their turn. */
const onScreen = shared<string | null>(null)
</script>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import PixelIcon from './PixelIcon.vue'
import { blowsSince, heroHealth, monsterFor, monsterHealth, scoreOf, statusOf, type Score, type Task } from '@/lib/duel'
import { drawDuel, DUEL_FPS, landsAt, lengthOf, speaksAt, type Act } from '@/lib/duelArt'
import { FINISHERS } from '@/lib/finishers'
import { lang, t } from '@/lib/i18n'
import { MONSTERS } from '@/lib/monsters'
import { usePixelLoop } from '@/lib/pixelLoop'
import { VICTORY_LINES } from '@/lib/victoryLines'
import { FILM_W, STAGE_H, STAGE_W } from '@/lib/stage'

/**
 * The fight of one class. A review that came in since the last visit is played once, as a blow, and then the bars go
 * down. The last blow is a short film on the whole screen.
 */
const props = defineProps<{ lessonId: string; tasks: Task[]; /** Another boss than the class's own, to try them out. */ boss?: number }>()

/** How long they face each other before a blow. */
const BREATH = 10
const box = ref<HTMLElement>()
const canvas = ref<HTMLCanvasElement>()
/** On a phone held upright the film is lower than the screen: a dark copy of it fills the rest. */
const around = ref<HTMLCanvasElement>()
const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const now = computed(() => scoreOf(props.tasks))
const total = computed(() => props.tasks.length)
const seenKey = `class-fight:${props.lessonId}`
/** What the bars say: behind `now` until the blow has landed. */
const shown = ref<Score>(still ? now.value : lastSeen())
/** The blows he drank a potion for. Kept in this browser, like what was last seen. */
const healed = ref(lastHealed())
const act = ref<Act>(shown.value.hits >= total.value ? 'won' : 'spar')
const film = computed(() => act.value === 'kill')
const shot = ref(0)
const quip = ref('')
const speaking = ref(false)
let time = 0
let landed = false

function lastSeen(): Score {
  try {
    const seen = JSON.parse(localStorage.getItem(seenKey) ?? '') as Score
    // Fewer than last time when a review was changed.
    return { hits: Math.min(seen.hits, now.value.hits), hurts: Math.min(seen.hurts, now.value.hurts) }
  } catch {
    return { hits: 0, hurts: 0 }
  }
}
function lastHealed(): number {
  try {
    return Math.min(Number(JSON.parse(localStorage.getItem(seenKey) ?? '').healed) || 0, shown.value.hurts)
  } catch {
    return 0
  }
}
function show(score: Score) {
  shown.value = score
  healed.value = Math.min(healed.value, score.hurts)
  try {
    localStorage.setItem(seenKey, JSON.stringify({ ...score, healed: healed.value }))
  } catch {
    /* storage blocked: it plays again next time */
  }
}
/** Starts anywhere, then goes through all the films and lines before one comes back. */
function pickFilm() {
  let last = Math.floor(Math.random() * FINISHERS.length * VICTORY_LINES.length)
  try {
    last = Number(localStorage.getItem('class-fight-film') ?? last) || 0
    localStorage.setItem('class-fight-film', String(last + 1))
  } catch {
    /* storage blocked: a random one every time */
  }
  shot.value = (last * 7) % FINISHERS.length
  quip.value = VICTORY_LINES[(last * 7 + 3) % VICTORY_LINES.length]!
}
function begin(next: Act) {
  if (next === 'kill') {
    pickFilm()
    onScreen.value = props.lessonId
  } else if (film.value) onScreen.value = null
  act.value = next
  time = 0
  landed = false
  speaking.value = false
}
function drink() {
  healed.value = shown.value.hurts
  show(shown.value)
}
function heal() {
  if (!still) return begin('heal')
  drink()
  redraw()
}
const resting = () => begin(shown.value.hits >= total.value ? 'won' : 'spar')

function land() {
  landed = true
  if (act.value === 'heal') drink()
  else if (act.value === 'hurt') show({ ...shown.value, hurts: shown.value.hurts + 1 })
  else show({ ...shown.value, hits: Math.min(now.value.hits, shown.value.hits + 1) })
}
function step(seconds: number) {
  time += seconds
  const frame = time * DUEL_FPS
  if (act.value === 'spar' || act.value === 'won') {
    const [next] = blowsSince(shown.value, now.value, total.value)
    if (next && frame >= BREATH && !(next === 'kill' && onScreen.value)) begin(next)
    else if (frame >= lengthOf(act.value, 0)) time = 0
    return
  }
  if (!landed && frame >= landsAt(act.value, shot.value)) land()
  if (film.value) speaking.value = frame >= speaksAt(shot.value)
  if (frame >= lengthOf(act.value, shot.value)) resting()
}
function skip() {
  if (!film.value) return
  if (!landed) land()
  resting()
}

const monster = computed(() => props.boss ?? monsterFor(props.lessonId))
const name = computed(() => t(MONSTERS[monster.value]!.label))
const you = computed(() => heroHealth(shown.value, total.value, healed.value))
const its = computed(() => monsterHealth(shown.value, total.value))

const { redraw, resize } = usePixelLoop(canvas, {
  width: STAGE_W,
  height: STAGE_H,
  fps: DUEL_FPS,
  step,
  draw: (image) => {
    drawDuel(image, { act: act.value, frame: Math.min(lengthOf(act.value, shot.value) - 1, Math.floor(time * DUEL_FPS)), monster: monster.value, weak: you.value <= 30, shot: shot.value })
    const copy = around.value
    if (!copy) return
    if (copy.width !== image.width) copy.width = image.width
    copy.getContext('2d')?.putImageData(image, 0, 0)
  },
})
watch([now, monster], () => {
  if (still) show(now.value)
  else if (now.value.hits < shown.value.hits || now.value.hurts < shown.value.hurts) show({ hits: Math.min(shown.value.hits, now.value.hits), hurts: Math.min(shown.value.hurts, now.value.hurts) })
  if (act.value === 'spar' || act.value === 'won') resting()
  redraw()
})

/** One pixel of the drawing on the page: whole on the page, whatever fills the screen in the film. */
const zoom = ref(4)
const place = ref(0)
function fit() {
  if (!box.value) return
  const inPage = Math.min(5, Math.max(2, Math.floor(box.value.clientWidth / STAGE_W)))
  place.value = inPage * STAGE_H
  const width = film.value ? window.innerWidth : box.value.clientWidth
  zoom.value = film.value ? Math.min(window.innerHeight / STAGE_H, width / FILM_W) : inPage
  resize(Math.max(FILM_W, Math.ceil(width / zoom.value - 0.01)), STAGE_H)
}
let observer: ResizeObserver | undefined
const onKey = (event: KeyboardEvent) => event.key === 'Escape' && skip()
onMounted(() => {
  fit()
  observer = new ResizeObserver(fit)
  observer.observe(box.value!)
  window.addEventListener('resize', fit)
  window.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => {
  observer?.disconnect()
  window.removeEventListener('resize', fit)
  window.removeEventListener('keydown', onKey)
  if (film.value) onScreen.value = null
})
watch(film, fit, { flush: 'post' })

const caption = computed(() => {
  if (its.value === 0) return t('It\'s gone! You finished this class.')
  if (props.tasks.some((task) => statusOf(task) === 'NEEDS_WORK')) return you.value <= 30 ? t('You can barely stand! Fix your answers to hit back.') : t('Ouch! Fix the answer that came back and hit it.')
  if (props.tasks.some((task) => statusOf(task) === 'PENDING')) return t('Your sword is ready. It lands when your answer is approved.')
  return shown.value.hits ? t('Good hit! Get the rest approved to finish it.') : t('Get every answer approved to beat it.')
})
const busy = computed(() => act.value !== 'spar' && act.value !== 'won')
</script>

<template>
  <div ref="box" class="fight">
    <div class="place" :style="{ height: `${place}px` }">
      <Teleport to="body" :disabled="!film">
        <div class="stage" :class="{ film }" @click="skip" @wheel="film && $event.preventDefault()" @touchmove="film && $event.preventDefault()">
          <canvas v-if="film" ref="around" class="around" :height="STAGE_H" aria-hidden="true" />
          <div class="picture" :style="{ height: `${zoom * STAGE_H}px` }">
            <canvas ref="canvas" :style="{ height: `${zoom * STAGE_H}px` }" aria-hidden="true" />
            <p v-if="film && speaking" class="quip" role="status" :dir="lang === 'ar' ? 'rtl' : 'ltr'">{{ t(quip) }}</p>
          </div>
          <button v-if="film" type="button" class="s-btn s-btn-sm skip">{{ t('Skip') }}</button>
          <div v-else class="bars">
            <div class="side">
              <span class="who">{{ t('You') }}</span>
              <div class="health" :class="{ low: you <= 30 }" role="meter" :aria-label="t('Your health')" :aria-valuenow="you" aria-valuemin="0" aria-valuemax="100"><i :style="{ width: `${you}%` }" /></div>
            </div>
            <div class="side its">
              <span class="who">{{ name }}</span>
              <div class="health foe" role="meter" :aria-label="t('Health of the {monster}', { monster: name })" :aria-valuenow="its" aria-valuemin="0" aria-valuemax="100">
                <i :style="{ width: `${its}%` }" /><b v-for="n in total - 1" :key="n" :style="{ left: `${(100 * n) / total}%` }" />
              </div>
            </div>
          </div>
        </div>
      </Teleport>
    </div>
    <div class="caption">
      <p>{{ caption }}</p>
      <button v-if="you < 100" type="button" class="s-btn s-btn-sm" :disabled="busy" @click="heal"><PixelIcon name="potion" class="potion" />{{ t('Heal yourself') }}</button>
      <button v-if="its === 0 && !still" type="button" class="s-btn s-btn-sm" :disabled="busy || !!onScreen" @click="begin('kill')"><PixelIcon name="play" />{{ t('Another finish') }}</button>
    </div>
  </div>
</template>

<style scoped>
/* He always stands on the left, in Arabic too: the drawing isn't mirrored. */
.fight { direction: ltr; min-width: 0; margin: var(--px); background: #190d33; box-shadow: var(--outline); overflow: hidden; }
.stage { position: relative; direction: ltr; }
.picture { position: relative; overflow: hidden; }
canvas { display: block; image-rendering: pixelated; pointer-events: none; }
.bars { position: absolute; inset: 0 0 auto; display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.7fr); gap: 1.25rem; padding: .7rem .8rem 0; }
.side { display: grid; gap: .3rem; align-content: start; min-width: 0; }
.its { text-align: right; }
.who { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-family: var(--font-pixel); font-weight: 450; font-size: 1.2rem; line-height: 1.15; unicode-bidi: plaintext; }
.health { --px: 2px; position: relative; height: 10px; margin: 2px; background: #46307a; box-shadow: var(--outline); }
.health i { display: block; height: 100%; background: linear-gradient(#b5f5cd 0 2px, var(--color-ok) 2px 8px, #25855a 8px); transition: width .4s steps(5); }
.health.low i { background: linear-gradient(#ffe39b 0 2px, var(--color-gold) 2px 8px, #c07a12 8px); animation: low 1s step-end infinite; }
.health.foe i { margin-left: auto; background: linear-gradient(#ff9c9c 0 2px, #e5484d 2px 8px, #8c1f2b 8px); }
.health b { position: absolute; top: 0; bottom: 0; width: 2px; margin-left: -1px; background: #000; }
@keyframes low { 50% { opacity: .35; } }
.caption { display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: .5rem 1rem; padding: .55rem .8rem .7rem; background: var(--color-tertiary); border-top: 4px solid var(--color-line); font-size: .9rem; line-height: 1.4; text-align: center; }
.caption p { margin: 0; text-wrap: balance; unicode-bidi: plaintext; }
.potion { color: var(--color-ok); }

/* The last blow. */
.film { position: fixed; inset: 0; z-index: 1000; display: grid; align-content: center; background: #000; overflow: hidden; cursor: pointer; touch-action: none; }
.around { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; filter: brightness(.35); }
.skip { position: absolute; right: 1rem; bottom: 1rem; }
.quip { --px: clamp(3px, .5vw, 7px); position: absolute; left: 50%; top: 16%; width: max-content; max-width: 44%; margin: 0; padding: .5em .8em .6em; background: #f2ecff; color: #2b1759; box-shadow: var(--outline); font-family: var(--font-pixel); font-weight: 500; font-size: clamp(1.35rem, 4vw, 4rem); line-height: 1.15; text-align: center; text-wrap: balance; animation: pop .25s steps(3); }
.quip::before { content: ''; position: absolute; top: calc(100% - 1.5em); right: 100%; width: calc(var(--px) * 3); height: calc(var(--px) * 2); background: #f2ecff; box-shadow: 0 calc(var(--px) * -1) 0 #000, 0 var(--px) 0 #000, calc(var(--px) * -1) 0 0 #000; }
@keyframes pop { from { transform: scale(.4); } }
@media (prefers-reduced-motion: reduce) { .health.low i { animation: none; } }
</style>
