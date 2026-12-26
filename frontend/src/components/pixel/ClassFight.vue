<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { blowsSince, currentTask, heroHealth, isSolved, monsterFor, monsterHealth, scoreOf, statusOf, type Score, type Task } from '@/lib/duel'
import { drawDuel, DUEL_FPS, DUEL_H, DUEL_W, LENGTHS, type Act } from '@/lib/duelArt'
import { t } from '@/lib/i18n'
import { MONSTER_ART } from '@/lib/monsters'
import { usePixelLoop } from '@/lib/pixelLoop'

/** The fight of one class. A review that came in since the last visit is played once, as a blow, and then the bars go down. */
const props = defineProps<{ lessonId: string; tasks: Task[]; /** The assignment on the page, when there is one. */ taskId?: string }>()

const LANDS = 14
/** How long they face each other before a blow. */
const BREATH = 10
const canvas = ref<HTMLCanvasElement>()
const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches

const now = computed(() => scoreOf(props.tasks))
const total = computed(() => props.tasks.length)
const seenKey = `class-fight:${props.lessonId}`
/** What the bars say: behind `now` until the blow has landed. */
const shown = ref<Score>(still ? now.value : lastSeen())
const act = ref<Act>(shown.value.hits >= total.value ? 'won' : 'spar')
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
function show(score: Score) {
  shown.value = score
  try {
    localStorage.setItem(seenKey, JSON.stringify(score))
  } catch {
    /* storage blocked: it plays again next time */
  }
}
function begin(next: Act) {
  act.value = next
  time = 0
  landed = false
}
const resting = () => begin(shown.value.hits >= total.value ? 'won' : 'spar')

function step(seconds: number) {
  time += seconds
  const frame = time * DUEL_FPS
  if (act.value === 'spar' || act.value === 'won') {
    const [next] = blowsSince(shown.value, now.value, total.value)
    if (next && frame >= BREATH) begin(next)
    else if (frame >= LENGTHS[act.value]) time = 0
    return
  }
  if (!landed && frame >= LANDS) {
    landed = true
    show(act.value === 'hurt' ? { ...shown.value, hurts: shown.value.hurts + 1 } : { ...shown.value, hits: shown.value.hits + 1 })
  }
  if (frame >= LENGTHS[act.value]) resting()
}

/** On the class's own card it is the monster of the assignment that was just approved, then the next one. */
const foe = computed(() => props.tasks.find((task) => task.id === props.taskId) ?? props.tasks.filter(isSolved)[shown.value.hits] ?? currentTask(props.tasks)!)
const monster = computed(() => monsterFor(foe.value))
const name = computed(() => t(MONSTER_ART[monster.value].label))
const you = computed(() => heroHealth(shown.value, total.value))
const its = computed(() => monsterHealth(shown.value, total.value))

const { redraw } = usePixelLoop(canvas, {
  width: DUEL_W,
  height: DUEL_H,
  fps: DUEL_FPS,
  step,
  draw: (image) => drawDuel(image, { act: act.value, frame: Math.min(LENGTHS[act.value] - 1, Math.floor(time * DUEL_FPS)), monster: monster.value, weak: you.value <= 30 }),
})
watch([now, monster], () => {
  if (still) show(now.value)
  else if (now.value.hits < shown.value.hits || now.value.hurts < shown.value.hurts) show({ hits: Math.min(shown.value.hits, now.value.hits), hurts: Math.min(shown.value.hurts, now.value.hurts) })
  if (act.value === 'spar' || act.value === 'won') resting()
  redraw()
})

const caption = computed(() => {
  if (its.value === 0) return t('It\'s gone! You finished this class.')
  if (props.tasks.some((task) => statusOf(task) === 'NEEDS_WORK')) return you.value <= 30 ? t('You can barely stand! Fix your answers to hit back.') : t('Ouch! Fix the answer that came back and hit it.')
  if (props.tasks.some((task) => statusOf(task) === 'PENDING')) return t('Your sword is ready. It lands when your answer is approved.')
  return shown.value.hits ? t('Good hit! Get the rest approved to finish it.') : t('Get every answer approved to beat it.')
})
</script>

<template>
  <div class="fight">
    <div class="bars">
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
    <canvas ref="canvas" :width="DUEL_W" :height="DUEL_H" aria-hidden="true" />
    <div class="s-ground ground" aria-hidden="true" />
    <p class="caption">{{ caption }}</p>
  </div>
</template>

<style scoped>
/* He always stands on the left, in Arabic too: the drawing isn't mirrored. */
.fight { --zoom: 3; direction: ltr; width: calc(104px * var(--zoom)); max-width: 100%; margin: var(--px); background: var(--color-well); box-shadow: var(--outline); overflow: hidden; }
canvas { display: block; width: calc(104px * var(--zoom)); height: calc(44px * var(--zoom)); margin-top: -.75rem; image-rendering: pixelated; pointer-events: none; }
.ground { height: 16px; }
.bars { display: grid; grid-template-columns: 1fr 1fr; gap: 1.5rem; padding: .7rem .8rem 0; }
.side { display: grid; gap: .3rem; align-content: start; min-width: 0; }
.its { text-align: right; }
.who { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-family: var(--font-pixel); font-weight: 450; font-size: 1.15rem; line-height: 1.15; unicode-bidi: plaintext; }
.health { --px: 2px; position: relative; height: 8px; margin: 2px; background: #46307a; box-shadow: var(--outline); }
.health i { display: block; height: 100%; background: linear-gradient(#b5f5cd 0 2px, var(--color-ok) 2px 6px, #25855a 6px); transition: width .4s steps(5); }
.health.low i { background: linear-gradient(#ffe39b 0 2px, var(--color-gold) 2px 6px, #c07a12 6px); animation: low 1s step-end infinite; }
.health.foe i { margin-left: auto; background: linear-gradient(#ff9c9c 0 2px, #e5484d 2px 6px, #8c1f2b 6px); }
.health b { position: absolute; top: 0; bottom: 0; width: 2px; margin-left: -1px; background: #000; }
@keyframes low { 50% { opacity: .35; } }
.caption { direction: ltr; margin: 0; padding: .55rem .8rem .7rem; background: var(--color-tertiary); border-top: 3px solid var(--color-line); font-size: .85rem; line-height: 1.4; text-align: center; text-wrap: balance; unicode-bidi: plaintext; }
@media (max-width: 420px) { .fight { --zoom: 2.5; } }
@media (prefers-reduced-motion: reduce) { .health.low i { animation: none; } }
</style>
