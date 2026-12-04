<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CourseCard from '@/components/site/CourseCard.vue'
import { api } from '@/lib/api'
import { isSignedIn } from '@/lib/auth'
import type { Course, MyCourse } from '@/lib/types'

type Filter = 'all' | 'free' | 'paid' | 'mine'
const route = useRoute()
const router = useRouter()
const courses = ref<Course[] | null>(null)
const mine = ref<Map<string, MyCourse>>(new Map())
const query = ref((route.query.q as string) ?? '')
const filter = ref<Filter>((route.query.filter as Filter) ?? 'all')

onMounted(async () => {
  const [list, enrolled] = await Promise.all([
    api<Course[]>('/courses').catch(() => []),
    isSignedIn.value ? api<MyCourse[]>('/enrollments/me').catch(() => []) : Promise.resolve([]),
  ])
  mine.value = new Map(enrolled.map((item) => [item.course.id, item]))
  courses.value = list
})

const visible = computed(() => {
  const term = query.value.trim().toLowerCase()
  return (courses.value ?? []).filter((course) => {
    if (term && !`${course.title} ${course.description}`.toLowerCase().includes(term)) return false
    if (filter.value === 'free') return Number(course.price) === 0
    if (filter.value === 'paid') return Number(course.price) > 0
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
      <p class="s-kicker">Courses</p>
      <h1 class="s-h1">Build your next skill.</h1>
      <p class="s-lead">Beginner-friendly courses made of short, focused videos. Free ones open instantly.</p>

      <div class="toolbar">
        <label class="search">
          <span class="s-sr-only">Search courses</span>
          <input v-model="query" class="s-input" type="search" placeholder="Search courses…" />
        </label>
        <div class="filters" role="group" aria-label="Filter courses">
          <button class="s-chip s-chip-plain" :aria-pressed="filter === 'all'" @click="setFilter('all')">All</button>
          <button class="s-chip s-chip-plain" :aria-pressed="filter === 'free'" @click="setFilter('free')">Free</button>
          <button class="s-chip s-chip-plain" :aria-pressed="filter === 'paid'" @click="setFilter('paid')">Paid</button>
          <button v-if="isSignedIn" class="s-chip s-chip-plain" :aria-pressed="filter === 'mine'" @click="setFilter('mine')">My courses</button>
        </div>
      </div>
    </div>
  </section>

  <section class="s-container">
    <div v-if="courses === null" class="s-grid-cards"><div v-for="n in 6" :key="n" class="s-skeleton" style="height: 330px" /></div>
    <div v-else-if="!visible.length" class="s-card s-empty">
      <b>No courses match</b>
      <button class="s-btn s-btn-sm" style="margin-top: 1rem" @click="(query = ''), setFilter('all')">Clear filters</button>
    </div>
    <div v-else class="s-grid-cards">
      <CourseCard v-for="course in visible" :key="course.id" :course="course" :enrolled="mine.has(course.id)" :progress="progressOf(course)" />
    </div>
  </section>
</template>

<style scoped>
.toolbar { display: flex; flex-wrap: wrap; gap: 1rem; align-items: center; margin-top: 2rem; }
.search { flex: 1 1 18rem; max-width: 28rem; }
.filters { display: flex; flex-wrap: wrap; gap: .5rem; }
.filters .s-chip { padding: .5rem .9rem; font-size: .85rem; }
</style>
