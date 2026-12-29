<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import BossSprite from './BossSprite.vue'
import MonsterSprite from './MonsterSprite.vue'
import PixelIcon from './PixelIcon.vue'
import PixelSprite from './PixelSprite.vue'
import type { Boss } from '@/lib/bosses'
import { isSolved, monsterFor } from '@/lib/duel'
import { plural, t } from '@/lib/i18n'
import { MONSTERS } from '@/lib/monsters'
import { CAMPFIRE, LAND_DECOR } from '@/lib/pathArt'
import { ARENA, layOutLand, lengthOf, spotOn, stones, wayTo, type Spot, type Stop } from '@/lib/pathMap'
import { STATUS_NEWS } from '@/lib/courseStatus'
import { isSoon, type PathCourse } from '@/lib/paths'
import { SCENES, type SceneName } from '@/lib/sprites'
import type { BoardTask, Lesson, Section } from '@/lib/types'
import { FLAG, WALKER } from '@/lib/worldArt'

/** One course on the map of a path: its own land, with a stop for every video, monsters on the road and the boss at the end. */
const props = defineProps<{
  item: PathCourse
  number: number
  boss: Boss
  scene: SceneName
  sections: Section[]
  width: number
  /** The student has this course. */
  mine: boolean
  done: Set<string>
  tasks: Map<string, BoardTask[]>
  /** Where the boy stands: a stop, null for the start of the road, `undefined` when he isn't in this land. */
  here?: number | null
  chosen: string | null
}>()
const emit = defineEmits<{ choose: [Lesson | 'boss'] }>()

const land = computed(() => layOutLand(props.sections, props.width))
const count = computed(() => land.value.stops.length)
const soon = computed(() => isSoon(props.item))
/** The closed gate of a course that isn't open yet stands in the middle of its road. */
const gate = computed<Spot>(() => ({ x: land.value.road[1]!.x, y: (land.value.road[1]!.y + land.value.road[2]!.y) / 2 }))
const news = computed(() => STATUS_NEWS[props.item.course.status])
const watched = computed(() => land.value.stops.filter((stop) => props.done.has(stop.lesson.id)).length)
const at = (spot: Spot) => ({ insetInlineStart: `${Math.round(spot.x)}px`, top: `${Math.round(spot.y)}px` })

/** Gold up to where he is. */
const walked = (to: number) => props.item.beatenAt !== null || (to < count.value ? props.done.has(land.value.stops[to]!.lesson.id) || (typeof props.here === 'number' && to <= props.here) : count.value > 0 && watched.value === count.value)
const roadPath = (gold: boolean) => stones(land.value).filter((stone) => walked(stone.to) === gold).map(({ x, y }) => `M${Math.round(x / 2) * 2 - 4} ${Math.round(y / 2) * 2 - 4}h8v8h-8z`).join('')

/** Trees and stones, always the same ones, where nothing else stands. */
const decor = computed(() => {
  const art = LAND_DECOR[props.scene]
  const taken: Spot[] = [...land.value.stops, ...land.value.camps, ...land.value.stops.flatMap((stop) => (stop.guard ? [stop.guard] : [])), ...stones(land.value, 40)]
  const things: (Spot & { art: string[]; scale: number })[] = []
  const step = props.width < 700 ? 74 : 92
  for (let row = 0, n = 0; row * 58 < land.value.height - 30; row++)
    for (let column = 0; column * step < props.width; column++, n++) {
      const chance = Math.abs(Math.sin(n * 12.9898 + props.number * 78.233) * 43758.5453) % 1
      if (chance < 0.3) continue
      const spot = { x: column * step + chance * 60, y: 44 + row * 58 + ((chance * 100) % 1) * 30 }
      const inHead = spot.y < 128 && Math.abs(spot.x - props.width / 2) < 230
      const inArena = spot.y > land.value.height - ARENA + 30 && Math.abs(spot.x - props.width / 2) < Math.min(290, props.width * 0.42)
      if (inHead || inArena || land.value.camps.some((camp) => Math.abs(camp.x - spot.x) < 88 && spot.y > camp.y && spot.y - camp.y < 96) || taken.some((other) => Math.abs(other.x - spot.x) < 54 && other.y - spot.y > -46 && other.y - spot.y < 72)) continue
      things.push({ ...spot, art: art[Math.floor(chance * 997) % art.length]!, scale: chance > 0.82 ? 3 : 2 })
    }
  return things
})

// ------------------------------------------------------------ the monsters on the road
const tasksOf = (stop: Stop) => props.tasks.get(stop.lesson.id) ?? []
const fallen = (stop: Stop) => tasksOf(stop).length > 0 && tasksOf(stop).every(isSolved)
const monsterName = (stop: Stop) => t(MONSTERS[monsterFor(stop.lesson.id)]!.label)
const label = (stop: Stop) => [`${stop.number}. ${stop.lesson.title}`, stop.lesson.locked ? t('Locked') : props.done.has(stop.lesson.id) ? t('Watched') : ''].filter(Boolean).join(t(', '))

// ------------------------------------------------------------ the boy walks on from where he was seen last
const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const boy = ref<Spot | null>(null)
const leg = ref(0)
const back = ref(false)
let request: number | undefined
const seenKey = computed(() => `path-place:${props.item.course.id}`)
function lastSeen(): number | null | undefined {
  try {
    const seen: unknown = JSON.parse(localStorage.getItem(seenKey.value) ?? '')
    return typeof seen === 'number' ? Math.min(seen, count.value) : null
  } catch {
    return undefined
  }
}
function remember(stop: number | null) {
  try {
    localStorage.setItem(seenKey.value, JSON.stringify(stop))
  } catch {
    /* storage blocked: he simply stands there next time */
  }
}
const standsAt = (stop: number) => wayTo(land.value, stop, stop)[0]!
function stand() {
  if (request !== undefined) cancelAnimationFrame(request)
  request = undefined
  leg.value = 0
  back.value = false
  if (props.here === undefined) return void (boy.value = null)
  boy.value = props.here === null ? land.value.road[1]! : standsAt(props.here)
}
function arrive() {
  const from = lastSeen()
  stand()
  if (props.here === undefined) return
  remember(props.here)
  if (still || from === undefined || from === props.here || props.here === null) return
  const way = wayTo(land.value, from, props.here)
  const length = lengthOf(way)
  const lasts = Math.min(3200, Math.max(700, length * 5))
  let began: number | undefined
  const tick = (now: number) => {
    began ??= now
    if (now - began >= lasts) return stand()
    request = requestAnimationFrame(tick)
    const next = spotOn(way, (length * (now - began)) / lasts)
    if (boy.value && Math.abs(next.x - boy.value.x) > 0.3) back.value = next.x < boy.value.x
    boy.value = next
    leg.value = Math.floor((now - began) / 90) % 2
  }
  boy.value = way[0]!
  request = requestAnimationFrame(tick)
}
onMounted(arrive)
watch(() => props.here, arrive)
watch(land, stand)
onBeforeUnmount(() => request !== undefined && cancelAnimationFrame(request))
</script>

<template>
  <section class="land" :class="{ soon }" :style="{ '--glow': SCENES[scene].glow, height: `${land.height}px`, containIntrinsicHeight: `${land.height}px` }" :aria-label="item.course.title">
    <PixelSprite v-for="(thing, n) in decor" :key="n" class="feet" :sprite="thing.art" :scale="thing.scale" :style="at(thing)" />
    <div class="arena" :class="{ won: item.beatenAt, quiet: !item.hasProject }" :style="{ height: `${ARENA - 60}px` }" />
    <svg class="road" :width="width" :height="land.height" shape-rendering="crispEdges" aria-hidden="true"><path :d="roadPath(false)" class="ahead" /><path :d="roadPath(true)" class="walked" /></svg>

    <header>
      <span class="number">{{ number }}</span>
      <div>
        <h2 dir="auto">{{ item.course.title }}</h2>
        <p v-if="soon" class="when"><PixelIcon name="lock" />{{ t('Coming soon') }}</p>
        <p v-else>{{ mine ? t('{done} of {videos} watched', { done: watched, videos: plural(count, 'video') }) : plural(count, 'video') }}<template v-if="news">{{ t(', ') }}{{ t(news.label) }}</template></p>
      </div>
      <RouterLink v-if="!soon" :to="`/courses/${item.course.id}`" class="s-btn s-btn-sm" :class="{ 's-btn-primary': !mine }">{{ mine || item.course.status === 'ON_HOLD' ? t('The course') : t('Get the course') }}</RouterLink>
    </header>

    <div v-for="(camp, n) in land.camps" :key="camp.id" class="camp" :style="at(camp)">
      <span class="fire"><PixelSprite v-for="(frame, k) in CAMPFIRE" :key="k" :sprite="frame" :scale="3" :class="`flame${k}`" :style="{ animationDelay: `${n * -0.13}s` }" /></span>
      <span class="sign"><bdi>{{ camp.title }}</bdi></span>
    </div>

    <span v-if="soon" class="node locked gate" :style="at(gate)" aria-hidden="true"><PixelIcon name="lock" :scale="3" /></span>
    <ol v-else :aria-label="t('Map of the course')">
      <li v-for="(stop, index) in land.stops" :key="stop.lesson.id">
        <button type="button" class="node" :class="{ done: done.has(stop.lesson.id), locked: stop.lesson.locked, here: index === here, chosen: chosen === stop.lesson.id }" :style="at(stop)" :aria-label="label(stop)" :aria-pressed="chosen === stop.lesson.id" @click="emit('choose', stop.lesson)">
          <PixelIcon v-if="stop.lesson.locked || done.has(stop.lesson.id)" :name="stop.lesson.locked ? 'lock' : 'check'" :scale="2" /><template v-else>{{ stop.number }}</template>
        </button>
        <template v-if="stop.guard">
          <span v-if="fallen(stop)" class="feet guard" :style="at(stop.guard)" :title="t('{monster}: beaten', { monster: monsterName(stop) })"><PixelSprite :sprite="FLAG" :scale="2" /></span>
          <span v-else class="feet guard" :style="at(stop.guard)" :title="monsterName(stop)"><MonsterSprite :monster="monsterFor(stop.lesson.id)" /></span>
        </template>
      </li>
    </ol>

    <button type="button" class="feet boss" :class="{ won: item.beatenAt, quiet: !item.hasProject, chosen: chosen === `boss ${item.course.id}` }" :style="at(land.boss)" :disabled="!item.hasProject" :aria-label="item.hasProject ? t(boss.name) : t('This boss is still asleep')" @click="emit('choose', 'boss')">
      <span v-if="item.beatenAt" class="medal"><BossSprite :boss="boss.id" still /></span>
      <BossSprite v-else :boss="boss.id" :scale="width < 700 ? 3 : 4" :ink="item.hasProject ? undefined : '#0d061c'" />
    </button>
    <p class="plate" :class="{ won: item.beatenAt }" :style="{ insetInlineStart: '0', top: `${land.boss.y + 14}px` }"><span>{{ item.beatenAt ? t('{boss} is beaten!', { boss: t(boss.name) }) : item.hasProject ? t(boss.name) : t('This boss is still asleep') }}</span></p>

    <span v-if="boy" class="feet boy" :class="{ back }" :style="at({ x: boy.x, y: boy.y - 6 })" aria-hidden="true"><PixelSprite :sprite="WALKER[leg]!" :scale="3" /></span>
  </section>
</template>

<style scoped>
.land { --ground: color-mix(in srgb, var(--glow) 48%, #1c0f3a); position: relative; overflow: hidden; content-visibility: auto; background: conic-gradient(color-mix(in srgb, var(--ground) 91%, #000) 25%, var(--ground) 0 50%, color-mix(in srgb, var(--ground) 91%, #000) 0 75%, var(--ground) 0) 0 0 / 64px 64px; }
/* Not open yet: night lies over it. */
.land.soon { --ground: color-mix(in srgb, var(--glow) 20%, #150a2e); }
.soon > .feet:not(.boss, .boy) { opacity: .45; }
.when { display: flex; align-items: center; gap: .45rem; }
.node.gate { width: 60px; height: 60px; margin: -30px; margin-inline-end: 0; }
/* The lands meet in a ragged edge. */
.land::before { content: ''; position: absolute; inset: 0 0 auto; height: 16px; background: conic-gradient(#000 25%, transparent 0 50%, #000 0 75%, transparent 0) 0 0 / 32px 16px; opacity: .55; }
.road { position: absolute; top: 0; inset-inline-start: 0; }
.road:dir(rtl) { transform: scaleX(-1); }
.ahead { fill: #120726; opacity: .6; }
.walked { fill: var(--color-gold); }

header { --px: 4px; position: absolute; z-index: 4; top: 30px; inset-inline: 0; display: flex; align-items: center; gap: .9rem; width: max-content; max-width: min(34rem, 100% - 2rem); box-sizing: border-box; margin-inline: auto; padding: .7rem .9rem .85rem; background: #6b3a1f; color: #fff0b8; box-shadow: var(--outline), inset 0 -4px 0 #45230f, inset 0 4px 0 #8f5530; }
header > div { min-width: 0; }
.number { flex: none; color: var(--color-gold); font-family: var(--font-pixel); font-weight: 600; font-size: 2.6rem; line-height: 1; }
h2 { margin: 0; font-family: var(--font-pixel); font-weight: 500; font-size: 1.4rem; line-height: 1.1; display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
header p { margin: .25rem 0 0; font-size: .88rem; line-height: 1.3; color: #ffe39b; }
header .s-btn { flex: none; }

ol { list-style: none; margin: 0; padding: 0; }
.node { --px: 4px; position: absolute; z-index: 2; display: grid; place-items: center; width: 46px; height: 46px; margin: -23px; margin-inline-end: 0; padding: 0; border: 0; background: var(--color-primary); color: #fff; box-shadow: var(--outline), inset 0 -5px 0 var(--color-primary-dark), inset 0 4px 0 #b678ff; font-family: var(--font-pixel); font-weight: 600; font-size: 1.6rem; line-height: 1; }
.node:hover { background: var(--color-primary-light); }
.node.done { background: var(--color-gold); color: #000; box-shadow: var(--outline), inset 0 -5px 0 #c07a12, inset 0 4px 0 #fff0b8; }
.node.locked { background: #33265a; color: #a99bc9; box-shadow: var(--outline), inset 0 -5px 0 #1f1640; }
.node.here, .node.chosen { --line-color: var(--color-gold); }
.node.done.here, .node.done.chosen { --line-color: #fff; }

.feet { position: absolute; transform: translate(-50%, -100%); line-height: 0; }
.feet:dir(rtl) { transform: translate(50%, -100%); }
.guard { z-index: 2; pointer-events: none; }
.guard:dir(rtl) > svg { transform: scaleX(-1); }
.boy { z-index: 5; pointer-events: none; }
.boy.back > svg, .boy:not(.back):dir(rtl) > svg { transform: scaleX(-1); }
.boy.back:dir(rtl) > svg { transform: none; }

.camp { position: absolute; z-index: 1; width: 0; height: 0; }
.fire { position: absolute; left: -21px; top: -30px; line-height: 0; }
.fire > svg:last-child { position: absolute; inset: 0; }
.flame0 { animation: one .5s step-end infinite; }
.flame1 { animation: two .5s step-end infinite; }
@keyframes one { 0% { visibility: visible; } 50% { visibility: hidden; } }
@keyframes two { 0% { visibility: hidden; } 50% { visibility: visible; } }
.sign { position: absolute; top: 12px; left: 0; width: 124px; margin-left: -62px; display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; color: #fff; font-family: var(--font-pixel); font-weight: 500; font-size: 1.12rem; line-height: 1.05; text-align: center; text-shadow: 0 2px 0 #000, 2px 0 0 #000, -2px 0 0 #000, 0 -2px 0 #000; }

/* Burnt ground around the boss, and a green meadow once it is gone. */
.arena { position: absolute; inset: auto 0 0; background: repeating-conic-gradient(rgb(10 4 24 / 82%) 0 25%, transparent 0 50%) 0 0 / 8px 8px, linear-gradient(transparent, rgb(10 4 24 / 72%) 28% 82%, transparent); mask: linear-gradient(transparent, #000 30% 80%, transparent); }
.arena.won { background: linear-gradient(transparent, rgb(255 197 64 / 30%) 30% 80%, transparent); }
.arena.quiet { opacity: .6; }
.boss { z-index: 3; padding: 0; border: 0; background: none; }
.boss:not(:disabled):hover, .boss.chosen { filter: brightness(1.18); }
.boss:not(.won):dir(rtl) > svg { transform: scaleX(-1); }
.medal { --px: 6px; display: grid; place-items: center; width: 168px; height: 168px; padding: 24px; box-sizing: border-box; background: #2b1163; box-shadow: inset 0 0 0 12px var(--color-gold), inset 0 0 0 16px #c07a12, 0 0 0 6px #000; clip-path: polygon(30% 0, 70% 0, 70% 6%, 85% 6%, 85% 15%, 94% 15%, 94% 30%, 100% 30%, 100% 70%, 94% 70%, 94% 85%, 85% 85%, 85% 94%, 70% 94%, 70% 100%, 30% 100%, 30% 94%, 15% 94%, 15% 85%, 6% 85%, 6% 70%, 0 70%, 0 30%, 6% 30%, 6% 15%, 15% 15%, 15% 6%, 30% 6%); }
.medal svg { width: 100%; height: 100%; }
.plate { position: absolute; z-index: 3; inset-inline: 0; margin: 0; text-align: center; pointer-events: none; }
.plate span { --px: 4px; display: inline-block; max-width: calc(100% - 3rem); box-sizing: border-box; padding: .2rem .8rem .35rem; background: #8c1f2b; color: #fff; box-shadow: var(--outline); font-family: var(--font-pixel); font-weight: 500; font-size: 1.55rem; line-height: 1.1; }
.plate.won span { background: var(--color-gold); color: #2b1759; }
@media (max-width: 700px) {
  header { gap: .6rem; padding: .55rem .7rem .7rem; }
  h2 { font-size: 1.2rem; }
  .number { font-size: 2rem; }
  .sign { width: 104px; margin-left: -52px; font-size: 1.02rem; }
  .node { width: 42px; height: 42px; margin: -21px; margin-inline-end: 0; }
}
@media (prefers-reduced-motion: reduce) { .flame0 { animation: none; } .flame1 { animation: none; visibility: hidden; } }
</style>
