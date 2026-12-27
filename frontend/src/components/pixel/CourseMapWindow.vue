<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { t } from '@/lib/i18n'
import type { BoardTask, Lesson, Section } from '@/lib/types'
import CourseMap from './CourseMap.vue'
import PixelIcon from './PixelIcon.vue'

/**
 * The map over the course player. Opened by hand it stays until it is closed. With `from`, the video that was just
 * finished, it is a short scene: that stop turns gold, the boy walks to the current one, and it closes by itself.
 */
const props = defineProps<{ sections: Section[]; completed: Set<string>; currentId: string | null; tasks?: Map<string, BoardTask[]>; from?: string | null }>()
const emit = defineEmits<{ close: []; open: [Lesson]; gate: []; ending: [] }>()

const GOLD_AT = 300
const WALK_AT = 600
const LASTS = 2200
const scene = !!props.from
const gold = ref(!scene)
const walked = ref(!scene)
const here = computed(() => (walked.value ? props.currentId : props.from))
const done = computed(() => (gold.value ? props.completed : new Set([...props.completed].filter((id) => id !== props.from))))
const goal = computed(() => props.sections.flatMap((s) => s.units.flatMap((u) => u.lessons)).find((lesson) => lesson.id === props.currentId))

/** Phones: down the page. */
const narrow = window.matchMedia('(max-width: 760px)')
const tall = ref(narrow.matches)
const onWidth = () => (tall.value = narrow.matches)

const box = ref<HTMLElement>()
const timers: ReturnType<typeof setTimeout>[] = []
let before: Element | null = null
function onKey(event: KeyboardEvent) {
  if (event.key === 'Escape' || (scene && !event.repeat && !event.metaKey && !event.ctrlKey && !event.altKey)) {
    event.preventDefault()
    return emit('close')
  }
  if (event.key !== 'Tab') return
  // The page behind it can't be reached.
  const stops = [...box.value!.querySelectorAll<HTMLElement>('a, button')].filter((stop) => stop.tabIndex >= 0)
  const edge = event.shiftKey ? stops[0] : stops.at(-1)
  if (document.activeElement !== edge && box.value!.contains(document.activeElement)) return
  event.preventDefault()
  ;(event.shiftKey ? stops.at(-1) : stops[0])?.focus()
}
onMounted(() => {
  before = document.activeElement
  narrow.addEventListener('change', onWidth)
  window.addEventListener('keydown', onKey)
  document.documentElement.style.overflow = 'hidden'
  if (scene) timers.push(setTimeout(() => (gold.value = true), GOLD_AT), setTimeout(() => (walked.value = true), WALK_AT), setTimeout(() => emit('close'), LASTS))
  else (box.value?.querySelector<HTMLElement>('.node.here') ?? box.value?.querySelector<HTMLElement>('.close'))?.focus({ preventScroll: true })
})
onBeforeUnmount(() => {
  timers.forEach(clearTimeout)
  narrow.removeEventListener('change', onWidth)
  window.removeEventListener('keydown', onKey)
  document.documentElement.style.overflow = ''
  ;(before as HTMLElement | null)?.focus?.({ preventScroll: true })
})
</script>

<template>
  <Teleport to="body">
    <div class="veil" :class="{ scene, tall }" @click="(scene || $event.target === $event.currentTarget) && emit('close')">
      <div ref="box" class="s-card window" :role="scene ? 'status' : 'dialog'" :aria-modal="scene ? undefined : true" :aria-label="scene ? undefined : t('Map of the course')">
        <div class="head">
          <h2 v-if="scene && goal" class="s-h3">{{ t('Next') }}: <bdi>{{ goal.title }}</bdi></h2>
          <template v-else>
            <h2 class="s-h3">{{ t('Map of the course') }}</h2>
            <button type="button" class="s-btn s-btn-sm close" @click="emit('close')"><PixelIcon name="close" />{{ t('Close') }}</button>
          </template>
        </div>
        <CourseMap
          :key="tall ? 'tall' : 'wide'" class="chart" :tall="tall" :zoom="tall ? 1 : 1.5" :sections="sections" :completed="done" :current-id="here" :tasks="tasks"
          :inert="scene" @open="(lesson) => emit('open', lesson)" @gate="emit('gate')" @ending="emit('ending')"
        />
      </div>
    </div>
  </Teleport>
</template>

<style scoped>
.veil { position: fixed; inset: 0; z-index: 70; display: grid; align-items: center; justify-items: center; padding: 1.25rem; background: rgb(10 4 24 / 88%); animation: show .15s steps(3); }
.window { display: flex; flex-direction: column; width: min(76rem, 100%); max-height: 100%; min-width: 0; overflow: hidden; }
.head { display: flex; flex: none; align-items: center; justify-content: space-between; gap: 1rem; min-height: 3.25rem; padding: .6rem 1.1rem; border-bottom: 4px solid var(--color-line); }
.head h2 { min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; line-height: 1.25; }
.close { flex: none; }
.scene { cursor: pointer; }
.scene .head { justify-content: center; color: var(--color-gold); }
/* The head says it already. */
.scene :deep(.line) { display: none; }
.tall { padding: 0; }
.tall .window { width: 100%; height: 100%; box-shadow: none; }
.tall .chart { flex: 1; min-height: 0; }
@keyframes show { from { opacity: 0; } }
</style>
