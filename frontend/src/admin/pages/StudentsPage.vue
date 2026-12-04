<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import AModal from '../components/AModal.vue'
import { formatDate, methodLabel, money, price, sourceLabel, statusLabel, timeAgo } from '../format'
import type { AdminCourse, Page, StudentDetail, StudentRow } from '../types'
import { confirm, copy, run } from '../ui'

const route = useRoute()
const router = useRouter()
const query = ref((route.query.q as string) ?? '')
const page = ref(0)
const result = ref<Page<StudentRow>>()
const loading = ref(false)
const courses = ref<AdminCourse[]>([])

const detail = ref<StudentDetail>()
const grantCourseId = ref('')
const creating = ref(false)
const form = ref({ name: '', email: '', password: '' })

const studentId = computed(() => route.params.studentId as string | undefined)
const grantableCourses = computed(() => {
  const owned = new Set(detail.value?.enrollments.map((item) => item.courseId))
  return courses.value.filter((course) => !owned.has(course.id))
})

async function load() {
  loading.value = true
  const params = new URLSearchParams({ page: String(page.value), size: '25' })
  if (query.value.trim()) params.set('q', query.value.trim())
  result.value = (await run(() => api<Page<StudentRow>>(`/admin/students?${params}`))) ?? result.value
  loading.value = false
}
async function loadDetail() {
  grantCourseId.value = ''
  detail.value = studentId.value ? await run(() => api<StudentDetail>(`/admin/students/${studentId.value}`)) : undefined
}

let timer: ReturnType<typeof setTimeout>
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(() => {
    page.value = 0
    void router.replace({ query: query.value ? { q: query.value } : {} })
    void load()
  }, 200)
})
watch(page, load)
watch(studentId, loadDetail)
onMounted(async () => {
  await Promise.all([load(), loadDetail()])
  courses.value = (await run(() => api<AdminCourse[]>('/admin/courses'))) ?? []
})

const open = (row: StudentRow) => router.push({ path: `/admin/students/${row.id}`, query: route.query })
const close = () => router.push({ path: '/admin/students', query: route.query })

async function grant() {
  if (!detail.value || !grantCourseId.value) return
  const course = courses.value.find((item) => item.id === grantCourseId.value)
  const updated = await run(
    () => api<StudentDetail>(`/admin/students/${detail.value!.student.id}/courses`, { method: 'POST', body: JSON.stringify({ courseId: grantCourseId.value }) }),
    `${course?.title ?? 'Course'} is now open for ${detail.value.student.name}.`,
  )
  if (updated) {
    detail.value = updated
    grantCourseId.value = ''
    void load()
  }
}
async function revoke(courseId: string, title: string) {
  if (!detail.value) return
  const ok = await confirm({ title: 'Remove access?', message: `${detail.value.student.name} will no longer be able to watch “${title}”. Their progress is kept if you grant it again later.`, confirmLabel: 'Remove access', danger: true })
  if (!ok) return
  const updated = await run(() => api<StudentDetail>(`/admin/students/${detail.value!.student.id}/courses/${courseId}`, { method: 'DELETE' }), 'Access removed.')
  if (updated) {
    detail.value = updated
    void load()
  }
}
async function remove() {
  if (!detail.value) return
  const student = detail.value.student
  const ok = await confirm({
    title: `Delete ${student.name}?`,
    message: 'This permanently deletes the account, their enrollments, progress and reviews. Payment records are kept for your bookkeeping.',
    confirmLabel: 'Delete account',
    danger: true,
    typeToConfirm: student.email,
  })
  if (!ok) return
  if (await run(() => api(`/admin/students/${student.id}`, { method: 'DELETE' }).then(() => true), 'Student deleted.')) {
    await close()
    void load()
  }
}
async function create() {
  const created = await run(() => api<{ id: string }>('/admin/students', { method: 'POST', body: JSON.stringify(form.value) }), 'Student account created.')
  if (!created) return
  creating.value = false
  form.value = { name: '', email: '', password: '' }
  void load()
  void router.push(`/admin/students/${created.id}`)
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Students</h1>
        <p>Find anyone by name or email, open courses for them, or remove accounts.</p>
      </div>
      <button class="a-btn" @click="creating = true">+ Add student</button>
    </div>

    <input v-model="query" class="a-input search" type="search" placeholder="Search by name or email…" autofocus />

    <section class="a-card" style="margin-top: 14px">
      <div v-if="loading && !result" class="a-card-pad a-stack"><div v-for="n in 5" :key="n" class="a-skeleton" style="height: 34px" /></div>
      <div v-else-if="!result?.items.length" class="a-empty"><b>No students found</b>{{ query ? `Nobody matches “${query}”.` : 'Students appear here when they sign up.' }}</div>
      <div v-else class="a-table-wrap">
        <table class="a-table">
          <thead><tr><th>Name</th><th>Email</th><th>Courses</th><th>Joined</th></tr></thead>
          <tbody>
            <tr v-for="row in result.items" :key="row.id" class="a-clickable" @click="open(row)">
              <td><b>{{ row.name }}</b> <span v-if="row.admin" class="a-badge a-badge-accent">Admin</span></td>
              <td class="a-muted">{{ row.email }}</td>
              <td>{{ row.enrollmentCount }}</td>
              <td class="a-muted">{{ timeAgo(row.joinedAt) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="result && result.totalPages > 1" class="a-row a-card-pad" style="justify-content: flex-end">
        <span class="a-muted a-small">{{ result.totalItems }} students · page {{ result.page + 1 }} of {{ result.totalPages }}</span>
        <button class="a-btn a-btn-sm" :disabled="page === 0" @click="page--">Previous</button>
        <button class="a-btn a-btn-sm" :disabled="page + 1 >= result.totalPages" @click="page++">Next</button>
      </div>
    </section>

    <AModal v-if="detail" :title="detail.student.name" width="min(620px, 100vw)" side @close="close">
      <div class="a-stack">
        <dl class="a-kv">
          <dt>Email</dt><dd class="a-row">{{ detail.student.email }}<button class="a-btn a-btn-ghost a-btn-sm" @click="copy(detail.student.email)">Copy</button></dd>
          <dt>Joined</dt><dd>{{ formatDate(detail.student.joinedAt) }}</dd>
        </dl>

        <div class="a-card">
          <div class="a-card-head"><h3>Courses ({{ detail.enrollments.length }})</h3></div>
          <div v-if="!detail.enrollments.length" class="a-empty" style="padding: 20px">No courses yet.</div>
          <div v-for="item in detail.enrollments" :key="item.enrollmentId" class="line">
            <div style="min-width: 0">
              <b>{{ item.courseTitle }}</b>
              <div class="a-small a-muted">{{ sourceLabel[item.source] }} · {{ formatDate(item.enrolledAt) }}</div>
              <div class="progress" :title="`${item.completedLessons} of ${item.totalLessons} lessons`">
                <span :style="{ width: item.totalLessons ? `${(100 * item.completedLessons) / item.totalLessons}%` : '0' }" />
              </div>
            </div>
            <span class="a-small a-muted">{{ item.completedLessons }}/{{ item.totalLessons }}</span>
            <button class="a-btn a-btn-ghost a-btn-sm" @click="revoke(item.courseId, item.courseTitle)">Remove</button>
          </div>
          <div class="a-row a-card-pad" style="border-top: 1px solid var(--a-border)">
            <select v-model="grantCourseId" class="a-select" style="flex: 1; min-width: 200px">
              <option value="">Give free access to a course…</option>
              <option v-for="course in grantableCourses" :key="course.id" :value="course.id">{{ course.title }} ({{ price(course.price) }})</option>
            </select>
            <button class="a-btn a-btn-primary" :disabled="!grantCourseId" @click="grant">Give access</button>
          </div>
        </div>

        <div class="a-card">
          <div class="a-card-head"><h3>Payments ({{ detail.payments.length }})</h3></div>
          <div v-if="!detail.payments.length" class="a-empty" style="padding: 20px">No payments.</div>
          <RouterLink v-for="payment in detail.payments" :key="payment.id" :to="`/admin/payments/${payment.id}`" class="line link">
            <div><b>{{ payment.courseTitle }}</b><div class="a-small a-muted">{{ methodLabel[payment.method] }} · {{ formatDate(payment.createdAt) }}</div></div>
            <b>{{ money(payment.amount, payment.currency) }}</b>
            <span class="a-badge">{{ statusLabel[payment.status] }}</span>
          </RouterLink>
        </div>

        <button v-if="!detail.student.admin" class="a-btn a-btn-danger" @click="remove">Delete this account…</button>
      </div>
    </AModal>

    <AModal v-if="creating" title="Add a student" @close="creating = false">
      <form id="create-student" @submit.prevent="create">
        <div class="a-field"><label class="a-label" for="studentspage-f1">Name</label><input id="studentspage-f1" v-model="form.name" class="a-input" required /></div>
        <div class="a-field"><label class="a-label" for="studentspage-f2">Email</label><input id="studentspage-f2" v-model="form.email" class="a-input" type="email" required /></div>
        <div class="a-field"><label class="a-label" for="studentspage-f3">Temporary password</label><input id="studentspage-f3" v-model="form.password" class="a-input" minlength="8" required /><p class="a-hint">At least 8 characters. Share it with the student; they can change it later.</p></div>
      </form>
      <template #footer>
        <button class="a-btn" @click="creating = false">Cancel</button>
        <button class="a-btn a-btn-primary" form="create-student">Create account</button>
      </template>
    </AModal>
  </div>
</template>

<style scoped>
.search { max-width: 520px; padding: 12px 14px; font-size: 15px; }
.line { display: flex; align-items: center; gap: 12px; padding: 12px 18px; border-bottom: 1px solid var(--a-border); }
.line > :first-child { flex: 1; }
.link:hover { background: var(--a-raised); }
.progress { height: 4px; border-radius: 4px; background: var(--a-border); margin-top: 7px; max-width: 240px; overflow: hidden; }
.progress span { display: block; height: 100%; background: var(--color-primary); }
</style>
