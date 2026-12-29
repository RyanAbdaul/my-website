<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CourseCover from '@/components/pixel/CourseCover.vue'
import { api } from '@/lib/api'
import AModal from '../components/AModal.vue'
import CourseForm from '../components/CourseForm.vue'
import { courseStatusLabel, coursePrice, minutes } from '../format'
import type { AdminCourse, CourseInput } from '../types'
import { run } from '../ui'

const route = useRoute()
const router = useRouter()
const courses = ref<AdminCourse[]>()
const creating = ref(route.query.new === '1')
const busy = ref(false)
const query = ref('')

const visible = computed(() =>
  (courses.value ?? []).filter((course) => course.title.toLowerCase().includes(query.value.trim().toLowerCase())),
)

onMounted(async () => {
  courses.value = (await run(() => api<AdminCourse[]>('/admin/courses'))) ?? []
})

async function create(input: CourseInput) {
  busy.value = true
  const created = await run(() => api<{ id: string }>('/admin/courses', { method: 'POST', body: JSON.stringify(input) }), 'Course created — now add its content.')
  busy.value = false
  if (created) void router.push(`/admin/courses/${created.id}`)
}

const statusClass = (status: AdminCourse['status']) =>
  ({ DRAFT: '', COMING_SOON: 'a-badge-warn', ACTIVE: 'a-badge-ok', PAUSED: 'a-badge-warn', ON_HOLD: 'a-badge-warn', COMPLETED: 'a-badge-accent', ARCHIVED: 'a-badge-warn' })[status]
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Courses</h1>
        <p>Open a course to organise its sections, units and videos.</p>
      </div>
      <div class="a-row">
        <input v-model="query" class="a-input" type="search" placeholder="Filter courses…" style="width: 220px" />
        <button class="a-btn a-btn-primary" @click="creating = true">+ New course</button>
      </div>
    </div>

    <div v-if="!courses" class="grid"><div v-for="n in 3" :key="n" class="a-skeleton" style="height: 220px" /></div>
    <div v-else-if="!courses.length" class="a-card a-empty"><b>No courses yet</b>Create your first course to start adding videos.</div>
    <div v-else class="grid">
      <RouterLink v-for="course in visible" :key="course.id" :to="`/admin/courses/${course.id}`" class="a-card course">
        <div class="cover-box">
          <CourseCover :title="course.title" :image="course.thumbnailLink" />
          <span class="a-badge" :class="statusClass(course.status)">{{ courseStatusLabel[course.status] }}</span>
        </div>
        <div class="a-card-pad">
          <h2>{{ course.title }}</h2>
          <div class="meta">
            <span><b>{{ coursePrice(course) }}</b></span>
            <span>{{ course.lessonCount }} videos</span>
            <span>{{ minutes(course.totalMinutes) }}</span>
            <span>{{ course.enrollmentCount }} students</span>
          </div>
        </div>
      </RouterLink>
    </div>

    <AModal v-if="creating" title="New course" width="680px" @close="creating = false">
      <CourseForm submit-label="Create and add content" :busy="busy" @submit="create" />
    </AModal>
  </div>
</template>

<style scoped>
.grid { display: grid; gap: 14px; grid-template-columns: repeat(auto-fill, minmax(260px, 1fr)); }
.course { overflow: hidden; transition: border-color .15s, transform .15s; }
.course:hover { border-color: var(--color-accent); transform: translateY(-2px); }
.cover-box { position: relative; border-bottom: 2px solid #000; }
.cover-box .a-badge { position: absolute; top: 10px; right: 10px; background: rgb(0 0 0 / 80%); }
.meta { display: flex; flex-wrap: wrap; gap: 4px 14px; margin-top: 10px; color: var(--a-muted); font-size: 13px; }
</style>
