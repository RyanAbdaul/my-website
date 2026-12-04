<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import LessonExtrasPanel from '@/components/site/LessonExtrasPanel.vue'
import VideoFrame from '@/components/site/VideoFrame.vue'
import { api } from '@/lib/api'
import { isAdmin, isSignedIn } from '@/lib/auth'
import { duration } from '@/lib/format'
import type { Course, CourseProgress, Lesson, Section } from '@/lib/types'

const route = useRoute()
const router = useRouter()
const courseId = String(route.params.courseId)

const course = ref<Course | null>(null)
const sections = ref<Section[]>([])
const enrolled = ref(false)
const completed = ref(new Set<string>())
const currentId = ref<string | null>(null)
const outlineOpen = ref(false)
const error = ref('')

const lessons = computed(() => sections.value.flatMap((s) => s.units.flatMap((u) => u.lessons)))
const index = computed(() => lessons.value.findIndex((l) => l.id === currentId.value))
const current = computed<Lesson | null>(() => lessons.value[index.value] ?? null)
const previous = computed(() => (index.value > 0 ? lessons.value[index.value - 1] : null))
const next = computed(() => (index.value >= 0 ? lessons.value[index.value + 1] ?? null : null))
const percent = computed(() => (lessons.value.length ? Math.round((100 * completed.value.size) / lessons.value.length) : 0))
const canTrack = computed(() => isSignedIn.value && enrolled.value)
const unitOf = computed(() => {
  for (const section of sections.value) for (const unit of section.units) if (unit.lessons.some((l) => l.id === currentId.value)) return { section, unit }
  return null
})

onMounted(async () => {
  try {
    const [details, outline, isEnrolled] = await Promise.all([
      api<Course>(`/courses/${courseId}`),
      api<Section[]>(`/courses/${courseId}/curriculum`),
      isSignedIn.value ? api<boolean>(`/enrollments/courses/${courseId}/me`).catch(() => false) : Promise.resolve(false),
    ])
    course.value = details
    sections.value = outline
    enrolled.value = isEnrolled
    document.title = `${details.title} · BashMobarmeg Academy`
    let resume: string | null = null
    if (canTrack.value) {
      const progress = await api<CourseProgress>(`/progress/course/${courseId}/me`).catch(() => null)
      completed.value = new Set(progress?.completedLessonIds ?? [])
      resume = progress?.lastLessonId ?? null
    }
    const requested = route.query.lesson as string | undefined
    const firstOpen = lessons.value.find((l) => !l.locked && !completed.value.has(l.id)) ?? lessons.value.find((l) => !l.locked)
    currentId.value = [requested, resume].find((id) => id && lessons.value.some((l) => l.id === id)) ?? firstOpen?.id ?? lessons.value[0]?.id ?? null
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : 'This course could not be loaded.'
  }
})

watch(currentId, (id) => {
  if (!id) return
  void router.replace({ query: { lesson: id, tab: route.query.lesson === id ? route.query.tab : undefined } })
  outlineOpen.value = false
  if (canTrack.value && !current.value?.locked) {
    api(`/progress/course/${courseId}/last-lesson`, { method: 'PUT', body: JSON.stringify({ lessonId: id }) }).catch(() => undefined)
  }
})

async function setComplete(lesson: Lesson, value: boolean) {
  const nextSet = new Set(completed.value)
  if (value) nextSet.add(lesson.id)
  else nextSet.delete(lesson.id)
  completed.value = nextSet
  if (canTrack.value) {
    await api(`/progress/lesson/${lesson.id}/me`, { method: 'PUT', body: JSON.stringify({ isComplete: value }) }).catch(() => undefined)
  }
}
async function completeAndNext() {
  if (!current.value) return
  await setComplete(current.value, true)
  if (next.value) currentId.value = next.value.id
}
</script>

<template>
  <div class="player">
    <header class="bar">
      <RouterLink :to="`/courses/${courseId}`" class="back" aria-label="Back to the course page">←</RouterLink>
      <div class="title">
        <b>{{ course?.title ?? 'Loading…' }}</b>
        <span v-if="canTrack" class="s-small s-muted">{{ completed.size }}/{{ lessons.length }} done · {{ percent }}%</span>
      </div>
      <div v-if="canTrack" class="s-progress bar-progress"><span :style="{ width: `${percent}%` }" /></div>
      <button class="s-btn s-btn-sm outline-btn" :aria-expanded="outlineOpen" @click="outlineOpen = !outlineOpen">Contents</button>
    </header>

    <p v-if="error" class="s-error" style="padding: 2rem">{{ error }}</p>

    <div v-else class="body">
      <main class="stage">
        <template v-if="current">
          <div v-if="current.locked" class="locked s-card">
            <div class="lock" aria-hidden="true">🔒</div>
            <h1 class="s-h3">{{ current.title }}</h1>
            <p class="s-muted">This video is part of the full course.</p>
            <RouterLink :to="`/courses/${courseId}`" class="s-btn s-btn-primary">{{ isSignedIn ? 'Get access' : 'Sign up to get access' }}</RouterLink>
          </div>
          <VideoFrame v-else :key="current.id" :link="current.videoLink" :title="current.title" />

          <div class="lesson-head">
            <div>
              <p v-if="unitOf" class="s-small s-muted crumbs">{{ unitOf.section.title }} › {{ unitOf.unit.title }}</p>
              <h1 class="lesson-title">{{ current.title }}</h1>
            </div>
            <div class="actions">
              <button class="s-btn s-btn-sm" :disabled="!previous" @click="previous && (currentId = previous.id)">← Previous</button>
              <template v-if="canTrack && !current.locked">
                <button v-if="completed.has(current.id)" class="s-btn s-btn-sm" @click="setComplete(current, false)">✓ Completed</button>
                <button v-else class="s-btn s-btn-sm s-btn-primary" @click="completeAndNext">{{ next ? 'Mark complete & next →' : 'Mark complete ✓' }}</button>
              </template>
              <button v-else class="s-btn s-btn-sm" :disabled="!next" @click="next && (currentId = next.id)">Next →</button>
            </div>
          </div>
          <LessonExtrasPanel v-if="!current.locked && ((current.resourceCount ?? 0) + (current.assignmentCount ?? 0)) > 0" :key="current.id" :lesson-id="current.id" :initial-tab="route.query.tab === 'assignments' ? 'assignments' : undefined" />
          <p v-if="canTrack && completed.size === lessons.length && lessons.length" class="done s-card s-card-pad">🎉 You finished the course! <RouterLink :to="`/courses/${courseId}#reviews`" class="s-accent">Leave a review</RouterLink></p>
        </template>
        <div v-else-if="course" class="s-empty"><b>No videos yet</b>Check back soon.</div>
      </main>

      <aside class="outline" :class="{ open: outlineOpen }" aria-label="Course contents">
        <div v-for="section in sections" :key="section.id" class="sec">
          <p class="sec-title">{{ section.title }}</p>
          <div v-for="unit in section.units" :key="unit.id">
            <p class="unit-title">{{ unit.title }}</p>
            <button
              v-for="lesson in unit.lessons" :key="lesson.id" class="item"
              :class="{ active: lesson.id === currentId, locked: lesson.locked }"
              :aria-current="lesson.id === currentId ? 'true' : undefined"
              @click="currentId = lesson.id"
            >
              <span class="state" :class="{ done: completed.has(lesson.id) }" aria-hidden="true">{{ lesson.locked ? '🔒' : completed.has(lesson.id) ? '✓' : '' }}</span>
              <span class="name">{{ lesson.title }}<small v-if="lesson.assignmentCount" class="badge" title="Has an assignment">📝</small></span>
              <span class="s-small s-muted">{{ duration(lesson.durationMinutes) }}</span>
            </button>
          </div>
        </div>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.player { min-height: 100svh; display: flex; flex-direction: column; }
.bar { position: sticky; top: 0; z-index: 10; display: flex; align-items: center; gap: 1rem; height: 3.75rem; padding: 0 1rem; background: color-mix(in srgb, var(--color-canvas) 92%, transparent); border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 9%, transparent); backdrop-filter: blur(8px); }
.back { display: grid; place-items: center; width: 2.25rem; height: 2.25rem; border-radius: .7rem; color: var(--color-ink); text-decoration: none; border: 1px solid color-mix(in srgb, var(--color-ink) 14%, transparent); }
.title { display: grid; min-width: 0; }
.title b { white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.bar-progress { width: 10rem; margin-left: auto; }
.outline-btn { display: none; }
.body { flex: 1; display: grid; grid-template-columns: minmax(0, 1fr) 22rem; }
.stage { padding: clamp(1rem, 2.5vw, 2rem); max-width: 72rem; width: 100%; margin: 0 auto; }
.locked { aspect-ratio: 16 / 9; display: grid; place-content: center; justify-items: center; gap: .6rem; text-align: center; padding: 1rem; }
.locked p { margin: 0 0 .6rem; }
.lock { font-size: 2rem; }
.lesson-head { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-start; gap: 1rem; margin-top: 1.25rem; }
.crumbs { margin: 0 0 .3rem; }
.lesson-title { margin: 0; font-family: var(--font-serif); font-size: clamp(1.4rem, 2.5vw, 1.9rem); letter-spacing: -.02em; }
.actions { display: flex; flex-wrap: wrap; gap: .5rem; }
.done { margin-top: 1.5rem; }
.outline { border-left: 1px solid color-mix(in srgb, var(--color-ink) 9%, transparent); background: color-mix(in srgb, var(--color-surface) 70%, transparent); overflow-y: auto; max-height: calc(100svh - 3.75rem); position: sticky; top: 3.75rem; padding: .75rem 0 2rem; }
.sec-title { margin: 1rem 1rem .25rem; font-weight: 700; }
.unit-title { margin: .75rem 1rem .25rem; font-size: .75rem; font-weight: 700; letter-spacing: .06em; text-transform: uppercase; color: var(--color-muted-ink); }
.item { display: flex; align-items: center; gap: .7rem; width: 100%; padding: .6rem 1rem; background: none; border: 0; border-left: 3px solid transparent; color: inherit; text-align: left; cursor: pointer; font-size: .92rem; }
.item:hover { background: var(--color-surface-raised); }
.item.active { background: color-mix(in srgb, var(--color-primary) 16%, transparent); border-left-color: var(--color-primary); }
.item.locked .name { color: var(--color-muted-ink); }
.name { flex: 1; min-width: 0; }
.badge { margin-left: .35rem; font-size: .75rem; }
.state { display: grid; place-items: center; flex: none; width: 1.25rem; height: 1.25rem; border-radius: 50%; border: 1.5px solid color-mix(in srgb, var(--color-ink) 25%, transparent); font-size: .7rem; }
.state.done { background: #10b981; border-color: #10b981; color: #fff; }
.item.locked .state { border: 0; filter: grayscale(1); }
@media (max-width: 960px) {
  .body { grid-template-columns: 1fr; }
  .outline-btn { display: inline-flex; margin-left: auto; }
  .bar-progress { display: none; }
  .outline { display: none; position: fixed; inset: 3.75rem 0 0 auto; width: min(22rem, 88vw); max-height: none; z-index: 20; background: var(--color-canvas); box-shadow: -20px 0 50px rgb(0 0 0 / 50%); }
  .outline.open { display: block; }
}
</style>
