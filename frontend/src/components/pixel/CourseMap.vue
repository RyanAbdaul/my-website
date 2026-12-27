<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { dots, layOut, lengthOfWay, placeOn, route, type Place, type Stop } from '@/lib/courseMap'
import { isSolved, monsterFor } from '@/lib/duel'
import { duration } from '@/lib/format'
import { lang, t } from '@/lib/i18n'
import { MONSTERS } from '@/lib/monsters'
import type { BoardTask, Lesson, Section } from '@/lib/types'
import { DECOR, FLAG, GATE, SWORD_IN_STONE, STONE, WALKER } from '@/lib/worldArt'
import MonsterSprite from './MonsterSprite.vue'
import PixelIcon from './PixelIcon.vue'
import PixelSprite from './PixelSprite.vue'

/**
 * A course as a small world: every video is a stop on the road, the boy walks to the one that is open, and the monster
 * of a class stands next to it until its assignments are approved. `tall` runs down the page, for phones.
 */
const props = defineProps<{
  sections: Section[]
  completed?: Set<string>
  currentId?: string | null
  /** The student's assignments by video. Without them the monsters are only there to be seen. */
  tasks?: Map<string, BoardTask[]>
  tall?: boolean
  /** How much larger than usual. 1.5 keeps the pixels whole. */
  zoom?: number
}>()
const emit = defineEmits<{ open: [Lesson]; gate: []; ending: [] }>()

const map = computed(() => layOut(props.sections, !!props.tall))
const road = computed(() => dots(map.value))
const done = (lesson: Lesson) => !!props.completed?.has(lesson.id)
const finished = computed(() => map.value.stops.length > 0 && map.value.stops.every((stop) => done(stop.lesson)))
const here = computed(() => {
  const index = map.value.stops.findIndex((stop) => stop.lesson.id === props.currentId)
  return index < 0 ? null : index
})
const at = (place: Place) => (props.tall ? { top: `${place.along}px`, insetInlineStart: `${place.across}px` } : { insetInlineStart: `${place.along}px`, top: `${place.across}px` })
/** `size` null: to the end, which is further away than the road when the course is short. */
const span = (from: number, size: number | null) => (props.tall ? { top: `${from}px`, ...(size === null ? { bottom: 0 } : { height: `${size}px` }) } : { insetInlineStart: `${from}px`, ...(size === null ? { insetInlineEnd: 0 } : { width: `${size}px` }) })

const roadPath = (gold: boolean) => road.value
  .filter((dot) => {
    const goal = map.value.stops[dot.after]
    return gold === (goal ? done(goal.lesson) || dot.after === here.value : finished.value)
  })
  .map((dot) => (props.tall ? [dot.across, dot.along] : [dot.along, dot.across]))
  .map(([x, y]) => `M${Math.round(x! / 2) * 2 - 3} ${Math.round(y! / 2) * 2 - 3}h6v6h-6z`).join('')

/** Trees and stones beside the road; always the same ones. */
const decor = computed(() => {
  const things: (Place & { art: string[] })[] = []
  for (let along = 96, n = 0; along < map.value.size - 60; along += 58 + ((n * 37) % 41), n++) {
    const up = n % 2 === 0
    const across = props.tall ? 26 : up ? 78 : 176
    const near = (place: Place | null) => !!place && Math.abs(place.along - along) < 46
    if (up && !props.tall && map.value.stops.some((stop) => near(stop.guard) || (near(stop) && stop.across < 110))) continue
    if (near(map.value.gate) || near(map.value.end) || (props.tall && map.value.worlds.some((world) => along - world.from < 74 && along >= world.from))) continue
    things.push({ along, across, art: DECOR[(n * 5) % DECOR.length]! })
  }
  return things
})

// ------------------------------------------------------------ the monsters
const tasksOf = (stop: Stop) => props.tasks?.get(stop.lesson.id) ?? []
const beaten = (stop: Stop) => tasksOf(stop).length > 0 && tasksOf(stop).every(isSolved)
const monsterName = (stop: Stop) => t(MONSTERS[monsterFor(stop.lesson.id)]!.label)

// ------------------------------------------------------------ the boy
const FRAME = 80
const still = window.matchMedia('(prefers-reduced-motion: reduce)').matches
const boy = ref<Place>(map.value.start)
const leg = ref(0)
const back = ref(false)
let request: number | undefined

const placeOf = (index: number | null) => (index === null ? map.value.start : map.value.stops[index]!)
function stay() {
  if (request !== undefined) cancelAnimationFrame(request)
  request = undefined
  leg.value = 0
  boy.value = placeOf(here.value)
}
function walk(from: number | null, to: number | null) {
  stay()
  if (still) return
  const way = route(map.value, from, to)
  const length = lengthOfWay(way)
  const time = Math.min(2000, Math.max(500, length * 6))
  let began: number | undefined
  let shown = -1
  boy.value = way[0]!
  const tick = (now: number) => {
    began ??= now
    const frame = Math.floor((now - began) / FRAME)
    if (now - began >= time) {
      stay()
      back.value = false
      return
    }
    request = requestAnimationFrame(tick)
    if (frame === shown) return
    shown = frame
    const next = placeOn(way, (length * frame * FRAME) / time)
    // Down a phone he turns to the side the road bends to.
    const side = props.tall ? next.across - boy.value.across : next.along - boy.value.along
    if (Math.abs(side) > 0.5) back.value = side < 0
    boy.value = next
    leg.value = frame % 2
  }
  request = requestAnimationFrame(tick)
}
watch(here, (to, from) => {
  // The page has just found out where he was: he is there already.
  const known = from != null
  if (known) walk(from, to)
  else stay()
  void nextTick(() => follow(known))
})
watch(map, stay)

// ------------------------------------------------------------ the camera
const scroller = ref<HTMLElement>()
function follow(smooth: boolean) {
  const box = scroller.value
  if (!box) return
  const along = placeOf(here.value).along * (props.zoom ?? 1)
  const behavior = smooth && !still ? 'smooth' : 'instant'
  if (props.tall) box.scrollTo({ top: along - box.clientHeight / 2, behavior })
  else box.scrollTo({ left: (along - box.clientWidth / 2) * (lang.value === 'ar' ? -1 : 1), behavior })
}
onMounted(() => {
  stay()
  follow(false)
})
onBeforeUnmount(() => request !== undefined && cancelAnimationFrame(request))

/** A mouse can't swipe, so it drags the map. */
let grabbed: { x: number; left: number } | undefined
let dragged = false
function onDown(event: PointerEvent) {
  dragged = false
  if (event.pointerType === 'mouse' && event.button === 0 && !props.tall) grabbed = { x: event.clientX, left: scroller.value!.scrollLeft }
}
function onMove(event: PointerEvent) {
  if (!grabbed) return
  if (!event.buttons) return void (grabbed = undefined)
  if (Math.abs(event.clientX - grabbed.x) > 6) dragged = true
  if (dragged) scroller.value!.scrollLeft = grabbed.left - (event.clientX - grabbed.x)
}
function onClick(event: MouseEvent) {
  grabbed = undefined
  if (!dragged) return
  event.preventDefault()
  event.stopPropagation()
}

// ------------------------------------------------------------ keyboard: one stop of the Tab key, then the arrows
const list = ref<HTMLElement>()
function onKey(event: KeyboardEvent) {
  const forward = lang.value === 'ar' ? 'ArrowLeft' : 'ArrowRight'
  const buttons = [...list.value!.querySelectorAll<HTMLElement>('.node')]
  const now = buttons.indexOf(event.target as HTMLElement)
  if (now < 0) return
  const to = event.key === 'Home' ? 0 : event.key === 'End' ? buttons.length - 1
    : event.key === forward || event.key === 'ArrowDown' ? now + 1
      : event.key === 'ArrowLeft' || event.key === 'ArrowRight' || event.key === 'ArrowUp' ? now - 1 : null
  if (to === null) return
  event.preventDefault()
  buttons[Math.min(buttons.length - 1, Math.max(0, to))]?.focus()
}

// ------------------------------------------------------------ the line of text
const pointed = ref<Stop | null>(null)
const shown = computed(() => pointed.value ?? (here.value === null ? null : map.value.stops[here.value]!))
const state = (stop: Stop) => (stop.lesson.locked ? t('Locked') : done(stop.lesson) ? t('Watched') : duration(stop.lesson.durationMinutes))
const label = (stop: Stop) => [`${stop.number}. ${stop.lesson.title}`, state(stop)].filter(Boolean).join(t(', '))
</script>

<template>
  <div class="map" :class="{ tall }">
    <div ref="scroller" class="scroller" @pointerdown="onDown" @pointermove="onMove" @click.capture="onClick" @dragstart.prevent>
      <div class="land" :style="{ ...(tall ? { height: `${map.size}px` } : { width: `${map.size}px`, minWidth: `${100 / (zoom ?? 1)}%` }), zoom: zoom ?? 1 }">
        <div v-for="(world, n) in map.worlds" :key="world.id" class="world" :style="{ ...span(world.from, n === map.worlds.length - 1 ? null : world.size), '--glow': world.glow }"><b class="sign" dir="auto">{{ world.title }}</b></div>

        <div v-if="map.gate" class="fog" :style="span(map.gate.along, null)" />
        <PixelSprite v-for="(thing, n) in decor" :key="n" class="feet" :sprite="thing.art" :scale="2" :style="at(thing)" />
        <svg class="road" :width="tall ? 200 : map.size" :height="tall ? map.size : 200" shape-rendering="crispEdges" aria-hidden="true"><path :d="roadPath(false)" class="ahead" /><path :d="roadPath(true)" class="walked" /></svg>

        <ol ref="list" :aria-label="t('Map of the course')" @keydown="onKey">
          <li v-for="(stop, index) in map.stops" :key="stop.lesson.id">
            <button
              type="button" class="node" :class="{ done: done(stop.lesson), locked: stop.lesson.locked, here: index === here }" :style="at(stop)"
              :tabindex="index === (here ?? 0) ? 0 : -1" :aria-label="label(stop)" :aria-current="index === here ? 'step' : undefined"
              @click="emit('open', stop.lesson)" @pointerenter="pointed = stop" @pointerleave="pointed = null" @focus="pointed = stop" @blur="pointed = null"
            >
              <PixelIcon v-if="stop.lesson.locked || done(stop.lesson)" :name="stop.lesson.locked ? 'lock' : 'check'" :scale="2" />
              <template v-else>{{ stop.number }}</template>
            </button>
            <span v-if="tall" class="title" :style="{ top: `${stop.along}px`, insetInlineStart: `${stop.across + 30}px` }" aria-hidden="true"><span dir="auto">{{ stop.lesson.title }}</span></span>
            <template v-if="stop.guard">
              <span v-if="beaten(stop)" class="feet flag" :style="at(stop.guard)" :title="t('{monster}: beaten', { monster: monsterName(stop) })"><PixelSprite :sprite="FLAG" :scale="2" /></span>
              <RouterLink v-else-if="tasksOf(stop).length" class="feet monster" :style="at(stop.guard)" :to="{ name: 'assignment', params: { lessonId: stop.lesson.id }, query: { from: 'video' } }" tabindex="-1" :aria-label="t('Fight {monster}', { monster: monsterName(stop) })" :title="t('Fight {monster}', { monster: monsterName(stop) })"><MonsterSprite :monster="monsterFor(stop.lesson.id)" /></RouterLink>
              <span v-else class="feet monster" :style="at(stop.guard)" :title="monsterName(stop)"><MonsterSprite :monster="monsterFor(stop.lesson.id)" /></span>
            </template>
          </li>
        </ol>

        <button v-if="map.gate" type="button" class="feet gate" :style="at({ ...map.gate, ...(tall ? { along: map.gate.along + 34 } : { across: map.gate.across + 24 }) })" :aria-label="t('Open the gate')" :title="t('Open the gate')" @click="emit('gate')"><PixelSprite :sprite="GATE" :scale="3" /></button>

        <button v-if="finished" type="button" class="feet goal won" :style="at({ ...map.end, ...(tall ? { along: map.end.along + 40 } : { across: 146 }) })" :aria-label="t('Watch the ending')" :title="t('Watch the ending')" @click="emit('ending')"><PixelSprite :sprite="STONE" :scale="3" /></button>
        <span v-else class="feet goal" :style="at({ ...map.end, ...(tall ? { along: map.end.along + 40 } : { across: 146 }) })" :title="t('Watch every video and the sword is yours')"><PixelSprite :sprite="SWORD_IN_STONE" :scale="3" /></span>

        <span class="feet boy" :class="{ back }" :style="at({ along: boy.along - (tall ? 3 : 0), across: boy.across - (tall ? 0 : 3) })" aria-hidden="true"><PixelSprite :sprite="WALKER[leg]!" :scale="2" /></span>
      </div>
    </div>
    <p v-if="!tall && shown" class="line"><bdi>{{ label(shown) }}</bdi></p>
  </div>
</template>

<style scoped>
.map { position: relative; background: var(--color-well); }
.scroller { overflow: auto hidden; scrollbar-width: thin; scrollbar-color: var(--color-secondary) var(--color-well); user-select: none; overscroll-behavior-x: contain; }
.land { position: relative; height: 188px; }
.tall .scroller { height: 100%; overflow: hidden auto; }

.world { position: absolute; inset-block: 0; box-sizing: border-box; border-inline-end: 4px solid var(--color-line); --ground: color-mix(in srgb, var(--glow) 42%, #1c0f3a); background: conic-gradient(color-mix(in srgb, var(--ground) 90%, #000) 25%, var(--ground) 0 50%, color-mix(in srgb, var(--ground) 90%, #000) 0 75%, var(--ground) 0) 0 0 / 48px 48px; }
.tall .world { inset-block: auto; inset-inline: 0; border-inline-end: 0; border-bottom: 4px solid var(--color-line); }
.sign { --px: 3px; position: sticky; inset-inline-start: 14px; display: inline-block; max-width: min(20rem, 100% - 28px); box-sizing: border-box; margin: 9px 14px 0; padding: .15rem .6rem .25rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; background: #6b3a1f; color: #fff0b8; box-shadow: var(--outline), inset 0 -3px 0 #45230f; font-family: var(--font-pixel); font-weight: 500; font-size: 1.25rem; line-height: 1.15; }
.tall .sign { margin: 12px 14px 0; }
/* Behind the gate it is still dark. */
.fog { position: absolute; inset-block: 0; background: repeating-conic-gradient(rgb(10 4 24 / 72%) 0 25%, rgb(10 4 24 / 52%) 0 50%) 0 0 / 8px 8px; }
.tall .fog { inset-block: auto; inset-inline: 0; }

.road { position: absolute; top: 0; inset-inline-start: 0; }
.road:dir(rtl) { transform: scaleX(-1); }
.ahead { fill: #120726; opacity: .55; }
.walked { fill: var(--color-gold); }

ol { list-style: none; margin: 0; padding: 0; }
.node { --px: 3px; position: absolute; z-index: 1; display: grid; place-items: center; width: 34px; height: 34px; margin: -17px; margin-inline-end: 0; padding: 0; border: 0; background: var(--color-primary); color: #fff; box-shadow: var(--outline), inset 0 -4px 0 var(--color-primary-dark), inset 0 3px 0 #b678ff; font-family: var(--font-pixel); font-weight: 600; font-size: 1.35rem; line-height: 1; }
.node:hover { background: var(--color-primary-light); }
.node.done { background: var(--color-gold); color: #000; box-shadow: var(--outline), inset 0 -4px 0 #c07a12, inset 0 3px 0 #fff0b8; }
.node.locked { background: #33265a; color: #a99bc9; box-shadow: var(--outline), inset 0 -4px 0 #1f1640; }
.node.here { --line-color: var(--color-gold); }
.node.done.here { --line-color: #fff; }
.node:focus-visible { outline-offset: 4px; }

/* Stands on its place, the feet in the middle of it. */
.feet { position: absolute; transform: translate(-50%, -100%); line-height: 0; }
.feet:dir(rtl) { transform: translate(50%, -100%); }
/* Facing the way the road runs. */
.boy { z-index: 3; pointer-events: none; }
.boy.back > svg, .boy:not(.back):dir(rtl) > svg, .monster:dir(rtl) > svg { transform: scaleX(-1); }
.boy.back:dir(rtl) > svg { transform: none; }
.monster { z-index: 2; }
a.monster:hover { filter: brightness(1.25); }
.flag { z-index: 2; }
.gate, .goal { z-index: 1; padding: 0; border: 0; background: none; }
.gate:hover, .won:hover { filter: brightness(1.2); }
.won::before { content: ''; position: absolute; inset: -26px 10px 10px; z-index: -1; background: conic-gradient(from 270deg at 4px 4px, #ffe39b 90deg, transparent 0) 0 0 / 14px 14px; animation: rise 1.2s steps(6) infinite; }
@keyframes rise { to { background-position: 0 -14px; } }

.title { position: absolute; z-index: 1; inset-inline-end: 12px; transform: translateY(-50%); pointer-events: none; }
.title > span { display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; font-size: .92rem; line-height: 1.35; text-shadow: 0 2px 0 #0a0418; }

.line { --px: 3px; position: absolute; inset-inline-end: 14px; top: 9px; max-width: min(26rem, 55%); box-sizing: border-box; margin: 0; padding: .15rem .6rem .25rem; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; background: var(--color-canvas); box-shadow: var(--outline); font-family: var(--font-pixel); font-weight: 450; font-size: 1.2rem; line-height: 1.15; pointer-events: none; }
</style>
