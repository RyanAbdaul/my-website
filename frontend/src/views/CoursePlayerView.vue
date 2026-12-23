<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import LessonExtrasPanel from '@/components/site/LessonExtrasPanel.vue'
import VideoFrame from '@/components/site/VideoFrame.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import ProgressTrail from '@/components/pixel/ProgressTrail.vue'
import { api } from '@/lib/api'
import { isAdmin, isSignedIn } from '@/lib/auth'
import { duration } from '@/lib/format'
import { t } from '@/lib/i18n'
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
    error.value = reason instanceof Error ? reason.message : t('This course could not be loaded.')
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
      <RouterLink :to="`/courses/${courseId}`" class="back" :aria-label="t('Back to the course page')"><PixelIcon name="left" /></RouterLink>
      <div class="title">
        <b dir="auto">{{ course?.title ?? t('Loading…') }}</b>
        <span v-if="canTrack" class="s-small s-muted">{{ t('{done} of {total} videos done', { done: completed.size, total: lessons.length }) }}</span>
      </div>
      <button class="s-btn s-btn-sm outline-btn" :aria-expanded="outlineOpen" @click="outlineOpen = !outlineOpen">{{ t('Contents') }}</button>
    </header>

    <p v-if="error" class="s-error" style="padding: 2rem">{{ error }}</p>

    <div v-else class="body">
      <main class="stage">
        <template v-if="current">
          <div v-if="current.locked" class="locked s-card">
            <PixelIcon name="lock" :scale="6" class="lock" />
            <h1 class="s-h3" dir="auto">{{ current.title }}</h1>
            <p class="s-muted">{{ t('This video is part of the full course.') }}</p>
            <RouterLink :to="`/courses/${courseId}`" class="s-btn s-btn-primary">{{ isSignedIn ? t('Get access') : t('Sign up to get access') }}</RouterLink>
          </div>
          <VideoFrame v-else :key="current.id" :link="current.videoLink" :title="current.title" />

          <div class="lesson-head">
            <div>
              <p v-if="unitOf" class="s-small s-muted crumbs">{{ unitOf.section.title }} / {{ unitOf.unit.title }}</p>
              <h1 class="lesson-title" dir="auto">{{ current.title }}</h1>
            </div>
            <div class="actions">
              <button class="s-btn s-btn-sm" :disabled="!previous" @click="previous && (currentId = previous.id)"><PixelIcon name="left" />{{ t('Previous') }}</button>
              <template v-if="canTrack && !current.locked">
                <button v-if="completed.has(current.id)" class="s-btn s-btn-sm" @click="setComplete(current, false)"><PixelIcon name="check" />{{ t('Completed') }}</button>
                <button v-else class="s-btn s-btn-sm s-btn-primary" @click="completeAndNext">{{ next ? t('Mark complete and continue') : t('Mark complete') }}</button>
              </template>
              <button v-else class="s-btn s-btn-sm" :disabled="!next" @click="next && (currentId = next.id)">{{ t('Next') }}<PixelIcon name="right" /></button>
            </div>
          </div>
          <LessonExtrasPanel v-if="!current.locked && ((current.resourceCount ?? 0) + (current.assignmentCount ?? 0)) > 0" :key="current.id" :lesson-id="current.id" :initial-tab="route.query.tab === 'assignments' ? 'assignments' : undefined" />
          <p v-if="canTrack && completed.size === lessons.length && lessons.length" class="finished s-card s-card-pad"><PixelMascot pose="cheer" :scale="3" /><span><b>{{ t('You finished the course!') }}</b><RouterLink :to="`/courses/${courseId}#reviews`" class="s-accent">{{ t('Leave a review') }}</RouterLink></span></p>
        </template>
        <div v-else-if="course" class="s-empty"><PixelMascot /><b>{{ t('No videos yet') }}</b>{{ t('Check back soon.') }}</div>
      </main>

      <aside class="lesson-list" :class="{ open: outlineOpen }" :aria-label="t('Course contents')">
        <ProgressTrail v-if="canTrack" class="my-progress" :percent="percent" :label="t('{percent}% complete', { percent })" />
        <div v-for="section in sections" :key="section.id" class="sec">
          <p class="sec-title" dir="auto">{{ section.title }}</p>
          <div v-for="unit in section.units" :key="unit.id">
            <p class="unit-title" dir="auto">{{ unit.title }}</p>
            <button
              v-for="lesson in unit.lessons" :key="lesson.id" class="item"
              :class="{ active: lesson.id === currentId, locked: lesson.locked }"
              :aria-current="lesson.id === currentId ? 'true' : undefined"
              @click="currentId = lesson.id"
            >
              <span class="state" :class="{ done: completed.has(lesson.id) }" aria-hidden="true"><PixelIcon v-if="lesson.locked || completed.has(lesson.id)" :name="lesson.locked ? 'lock' : 'check'" :scale="1.5" /></span>
              <span class="name" dir="auto">{{ lesson.title }}<span v-if="lesson.assignmentCount" class="badge" :title="t('Has an assignment')"><PixelIcon name="pencil" :scale="1.5" /><span class="s-sr-only">{{ t('has an assignment') }}</span></span></span>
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
.bar { position: sticky; top: 0; z-index: 10; display: flex; align-items: center; gap: 1rem; height: 4.25rem; padding: 0 1rem; background: var(--color-canvas); border-bottom: 4px solid var(--color-line); }
.back { --px: 3px; display: grid; place-items: center; flex: none; width: 2.5rem; height: 2.5rem; margin: 3px; color: var(--color-ink); background: var(--color-surface-raised); box-shadow: var(--outline), inset 0 -3px 0 #23124a; }
.back:hover { background: #4a2c93; }
.title { display: grid; gap: .2rem; min-width: 0; }
.title b { font-family: var(--font-pixel); font-size: 1.6rem; font-weight: 500; line-height: 1; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.outline-btn { display: none; }
.body { flex: 1; display: grid; grid-template-columns: minmax(0, 1fr) 23rem; }
.stage { padding: clamp(1rem, 2.5vw, 2rem); max-width: 72rem; width: 100%; margin: 0 auto; }
.locked.s-card { aspect-ratio: 16 / 9; display: grid; place-content: center; justify-items: center; gap: .7rem; text-align: center; padding: 1rem; }
.locked.s-card p { margin: 0 0 .6rem; }
.lock { color: var(--color-gold); }
.lesson-head { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: flex-start; gap: 1.25rem; margin-top: 1.5rem; }
.crumbs { margin: 0 0 .4rem; }
.lesson-title { margin: 0; font-family: var(--font-pixel); font-weight: 600; font-size: clamp(2rem, 3vw, 2.6rem); line-height: 1; }
.actions { display: flex; flex-wrap: wrap; gap: .5rem; }
.finished { display: flex; align-items: center; gap: 1.25rem; margin: 2rem 0 0; }
.finished > span:last-child { display: grid; gap: .3rem; }
.finished b { font-family: var(--font-pixel); font-size: 1.75rem; line-height: 1; }
.lesson-list { border-inline-start: 4px solid var(--color-line); background: var(--color-well); overflow-y: auto; max-height: calc(100svh - 4.25rem); position: sticky; top: 4.25rem; padding: .5rem 0 2rem; }
.my-progress { margin: .75rem 1rem 1.25rem; }
.sec-title { margin: 1.25rem 1rem .35rem; font-family: var(--font-pixel); font-weight: 600; font-size: 1.6rem; line-height: 1; }
.unit-title { margin: .9rem 1rem .35rem; font-family: var(--font-pixel); font-weight: 450; font-size: 1.25rem; line-height: 1; color: var(--color-accent); }
.item { display: flex; align-items: center; gap: .75rem; width: 100%; padding: .65rem 1rem; background: none; border: 0; border-inline-start: 4px solid transparent; color: inherit; text-align: start; font-size: .95rem; }
.item:hover { background: var(--color-surface); }
.item:focus-visible { outline-offset: -3px; }
.item.active { background: var(--color-surface-raised); border-inline-start-color: var(--color-gold); }
.item.locked .name { color: var(--color-muted-ink); }
.name { flex: 1; min-width: 0; }
.badge { margin-inline-start: .5rem; color: var(--color-steel); }
.state { display: grid; place-items: center; flex: none; width: 20px; height: 20px; background: var(--color-canvas); box-shadow: 0 0 0 2px #6d55a3; color: var(--color-muted-ink); line-height: 0; }
.state.done { background: var(--color-gold); box-shadow: 0 0 0 2px #000; color: #000; }
.item.locked .state { background: none; box-shadow: none; }
@media (max-width: 960px) {
  .body { grid-template-columns: 1fr; }
  .outline-btn { display: inline-flex; margin-inline-start: auto; }
  .lesson-list { display: none; position: fixed; inset: 4.25rem 0 0 auto; width: min(23rem, 90vw); max-height: none; z-index: 20; }
  .lesson-list.open { display: block; }
}
</style>
