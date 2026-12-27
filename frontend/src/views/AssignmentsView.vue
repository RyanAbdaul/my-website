<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import CourseCover from '@/components/pixel/CourseCover.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import ClassAssignments from '@/components/site/ClassAssignments.vue'
import { api } from '@/lib/api'
import { isSolved } from '@/lib/duel'
import { t } from '@/lib/i18n'
import type { BoardClass, BoardCourse } from '@/lib/types'

/** Every assignment of the student's courses in one place: first the courses, then one course with its classes. */
const route = useRoute()
const courses = ref<BoardCourse[] | null>(null)
const failed = ref(false)

async function load() {
  try {
    courses.value = await api<BoardCourse[]>('/assignments/board')
    failed.value = false
  } catch {
    if (courses.value) return
    failed.value = true
    courses.value = []
  }
}
/** A review may have come in while the student was in another tab. */
const onReturn = () => document.visibilityState === 'visible' && void load()
onMounted(() => {
  void load()
  document.addEventListener('visibilitychange', onReturn)
})
onBeforeUnmount(() => document.removeEventListener('visibilitychange', onReturn))

const course = computed(() => courses.value?.find((item) => item.courseId === route.params.courseId))
const sections = computed(() => {
  const found: { title: string; classes: BoardClass[] }[] = []
  for (const item of course.value?.classes ?? []) {
    if (found.at(-1)?.title !== item.sectionTitle) found.push({ title: item.sectionTitle, classes: [] })
    found.at(-1)!.classes.push(item)
  }
  return found
})
const solved = (item: BoardClass) => item.assignments.filter(isSolved).length
function countsOf(item: BoardCourse) {
  const total = item.classes.reduce((sum, one) => sum + one.assignments.length, 0)
  const done = item.classes.reduce((sum, one) => sum + solved(one), 0)
  return { total, done, percent: Math.round((100 * done) / total), beaten: item.classes.filter((one) => solved(one) === one.assignments.length).length }
}
</script>

<template>
  <section class="s-section" style="padding-bottom: 2rem">
    <div class="s-container">
      <RouterLink v-if="route.params.courseId" to="/assignments" class="s-back"><PixelIcon name="left" />{{ t('All assignments') }}</RouterLink>
      <template v-if="course">
        <h1 class="s-h1 course-title" dir="auto">{{ course.title }}</h1>
        <p class="s-lead">{{ t('{done} of {total} assignments approved, {beaten} of {classes} monsters beaten', { done: countsOf(course).done, total: countsOf(course).total, beaten: countsOf(course).beaten, classes: course.classes.length }) }}</p>
      </template>
      <template v-else-if="!route.params.courseId">
        <h1 class="s-h1">{{ t('Assignments') }}</h1>
        <p class="s-lead">{{ t('Know a topic already? Skip the video and prove it. Every class has a monster, and each approved answer hits it.') }}</p>
        <RouterLink to="/monsters" class="s-btn album">{{ t('Monster album') }}</RouterLink>
      </template>
    </div>
  </section>

  <section class="s-container">
    <div v-if="courses === null" class="list"><div v-for="n in 3" :key="n" class="s-skeleton" style="height: 170px" /></div>

    <div v-else-if="failed || !courses.length || (route.params.courseId && !course)" class="s-card s-empty">
      <PixelMascot />
      <template v-if="failed"><b>{{ t('The assignments couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
      <template v-else>
        <b>{{ t('Nothing to fight here yet') }}</b>{{ t('Open a course first, and its assignments show up here.') }}
        <div style="margin-top: 1rem"><RouterLink to="/courses" class="s-btn s-btn-primary">{{ t('Browse courses') }}</RouterLink></div>
      </template>
    </div>

    <div v-else-if="course">
      <div v-for="section in sections" :key="section.classes[0]!.lessonId" class="section">
        <h2 class="s-h2 section-title" dir="auto">{{ section.title }}</h2>
        <div class="list">
          <article v-for="item in section.classes" :key="item.lessonId" class="s-card s-card-pad">
            <ClassAssignments :lesson-id="item.lessonId" :tasks="item.assignments">
              <div class="class-head">
                <h3 class="s-h3" dir="auto">{{ item.title }}</h3>
                <RouterLink :to="{ name: 'course-content', params: { courseId: course.courseId }, query: { lesson: item.lessonId } }" class="s-small s-accent">{{ t('Watch the video') }}</RouterLink>
              </div>
            </ClassAssignments>
          </article>
        </div>
      </div>
    </div>

    <div v-else class="list">
      <article v-for="item in courses" :key="item.courseId" class="s-card mine">
        <CourseCover class="cover" :title="item.title" :image="item.thumbnailLink" />
        <div class="info">
          <h2 class="s-h3" dir="auto">{{ item.title }}</h2>
          <div class="s-progress" role="progressbar" :aria-label="t('Approved assignments')" :aria-valuenow="countsOf(item).percent" aria-valuemin="0" aria-valuemax="100"><span :style="{ width: `${countsOf(item).percent}%` }" /></div>
          <p class="s-small s-muted">{{ t('{done} of {total} assignments approved, {beaten} of {classes} monsters beaten', { done: countsOf(item).done, total: countsOf(item).total, beaten: countsOf(item).beaten, classes: item.classes.length }) }}</p>
        </div>
        <RouterLink :to="{ name: 'assignments', params: { courseId: item.courseId } }" class="s-btn s-btn-primary">{{ t('Open') }}</RouterLink>
      </article>
    </div>
  </section>
</template>

<style scoped>
.list { display: grid; gap: 1.75rem; }
.album { margin-top: 1.25rem; }
.list > * { min-width: 0; }
.course-title { margin-top: 1.25rem; font-size: clamp(2.5rem, 5.5vw, 4.25rem); }
.section + .section { margin-top: 3.5rem; }
.section-title { margin-bottom: 1.5rem; }
.class-head { display: flex; flex-wrap: wrap; align-items: baseline; justify-content: space-between; gap: .5rem 1.25rem; margin-bottom: .75rem; padding-inline: .6rem; }
.mine { display: grid; grid-template-columns: 13rem 1fr auto; gap: 1.75rem; align-items: center; padding-inline-end: 1.5rem; }
.cover { align-self: stretch; aspect-ratio: auto; min-height: 9rem; border-inline-end: 4px solid var(--color-line); }
.info { padding-block: 1.25rem 1.4rem; min-width: 0; }
.info .s-progress { max-width: 30rem; margin-top: 1rem; }
.info p { margin: .7rem 0 0; }
@media (max-width: 760px) { .mine { grid-template-columns: 1fr; gap: 0; padding: 0 1.25rem 1.4rem; } .cover { display: none; } .mine .s-btn { justify-self: start; } }
</style>
