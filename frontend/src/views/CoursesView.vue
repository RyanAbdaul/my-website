<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PackageCard from '@/components/site/PackageCard.vue'
import PathCard from '@/components/site/PathCard.vue'
import CourseCard from '@/components/site/CourseCard.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { isSignedIn } from '@/lib/auth'
import { isFree } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isPinned, loadPins, pinnedFirst } from '@/lib/pins'
import { isPackage, loadPaths, type Path } from '@/lib/paths'
import type { Course, MyCourse, Pin } from '@/lib/types'

type Filter = 'all' | 'free' | 'paid' | 'mine'
const route = useRoute()
const router = useRouter()
const courses = ref<Course[] | null>(null)
/** They are an extra on this page: without them it is the same as before. */
const paths = ref<Path[]>([])
onMounted(() => loadPaths().then((list) => (paths.value = list.filter((path) => path.courses.length))).catch(() => undefined))
const roads = computed(() => paths.value.filter((path) => !isPackage(path)))
const packages = computed(() => paths.value.filter((path) => isPackage(path) && (path.forSale || path.owned)))
const failed = ref(false)
const pins = ref<Pin[]>([])
const mine = ref<Map<string, MyCourse>>(new Map())
const query = ref((route.query.q as string) ?? '')
const filter = ref<Filter>((route.query.filter as Filter) ?? 'all')

onMounted(async () => {
  const [list, enrolled, pinned] = await Promise.all([
    api<Course[]>('/courses').catch(() => {
      failed.value = true
      return []
    }),
    isSignedIn.value ? api<MyCourse[]>('/enrollments/me').catch(() => []) : Promise.resolve([]),
    loadPins(),
  ])
  pins.value = pinned
  mine.value = new Map(enrolled.map((item) => [item.course.id, item]))
  courses.value = pinnedFirst(list, pinned, 'COURSE')
})

const visible = computed(() => {
  const term = query.value.trim().toLowerCase()
  return (courses.value ?? []).filter((course) => {
    if (term && !`${course.title} ${course.description}`.toLowerCase().includes(term)) return false
    if (filter.value === 'free') return isFree(course)
    if (filter.value === 'paid') return !isFree(course)
    if (filter.value === 'mine') return mine.value.has(course.id)
    return true
  })
})

function setFilter(next: Filter) {
  filter.value = next
  void router.replace({ query: { ...route.query, filter: next === 'all' ? undefined : next } })
}
const progressOf = (course: Course) => {
  const item = mine.value.get(course.id)
  return item && course.lessonCount ? Math.round((100 * item.completedLessons) / course.lessonCount) : null
}
</script>

<template>
  <section class="s-section" style="padding-bottom: 2rem">
    <div class="s-container">
      <h1 class="s-h1">{{ t('Build your next skill') }}</h1>
      <p class="s-lead">{{ t('Beginner-friendly courses made of short, focused videos. Free ones open instantly.') }}</p>

      <div class="toolbar">
        <label class="search">
          <span class="s-sr-only">{{ t('Search courses') }}</span>
          <input v-model="query" class="s-input" type="search" :placeholder="t('Search courses…')" />
        </label>
        <div class="filters" role="group" :aria-label="t('Filter courses')">
          <button class="s-chip s-chip-plain" :aria-pressed="filter === 'all'" @click="setFilter('all')">{{ t('All') }}</button>
          <button class="s-chip s-chip-plain" :aria-pressed="filter === 'free'" @click="setFilter('free')">{{ t('Free') }}</button>
          <button class="s-chip s-chip-plain" :aria-pressed="filter === 'paid'" @click="setFilter('paid')">{{ t('Paid') }}</button>
          <button v-if="isSignedIn" class="s-chip s-chip-plain" :aria-pressed="filter === 'mine'" @click="setFilter('mine')">{{ t('My courses') }}</button>
        </div>
      </div>
    </div>
  </section>

  <section v-if="(roads.length || packages.length) && !query.trim() && filter === 'all'" class="s-container paths">
    <template v-if="roads.length">
      <h2 class="s-h2">{{ t('Follow a path') }}</h2>
      <div class="roads"><PathCard v-for="path in roads.slice(0, 2)" :key="path.id" :path="path" /></div>
    </template>
    <template v-if="packages.length">
      <h2 class="s-h2">{{ t('Packages') }}</h2>
      <div class="roads"><PackageCard v-for="path in packages.slice(0, 2)" :key="path.id" :path="path" /></div>
    </template>
    <p v-if="roads.length > 2 || packages.length > 2"><RouterLink to="/paths" class="s-accent">{{ t('All paths') }}</RouterLink></p>
    <h2 class="s-h2">{{ t('All courses') }}</h2>
  </section>

  <section class="s-container">
    <div v-if="courses === null" class="s-grid-cards"><div v-for="n in 6" :key="n" class="s-skeleton" style="height: 330px" /></div>
    <div v-else-if="!visible.length" class="s-card s-empty">
      <PixelMascot />
      <template v-if="failed"><b>{{ t('The courses couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
      <template v-else-if="!courses.length"><b>{{ t('No courses yet') }}</b>{{ t('New courses are on the way.') }}</template>
      <template v-else>
      <b>{{ t('No courses match') }}</b>{{ t('Try another word, or look through all of them.') }}<br />
      <button class="s-btn s-btn-sm" style="margin-top: 1rem" @click="(query = ''), setFilter('all')">{{ t('Show all courses') }}</button>
      </template>
    </div>
    <div v-else class="s-grid-cards">
      <CourseCard v-for="course in visible" :key="course.id" :course="course" :enrolled="mine.has(course.id)" :progress="progressOf(course)" :pinned="isPinned(course.id, pins, 'COURSE')" />
    </div>
  </section>
</template>

<style scoped>
.toolbar { display: flex; flex-wrap: wrap; gap: 1rem; align-items: center; margin-top: 2rem; }
.search { flex: 1 1 18rem; max-width: 28rem; }
.paths { margin-bottom: 1.5rem; }
.roads { display: grid; gap: 1.75rem; grid-template-columns: repeat(auto-fill, minmax(min(30rem, 100%), 1fr)); margin: 1.25rem 0 2.75rem; }
.filters { display: flex; flex-wrap: wrap; gap: .4rem; }
</style>
