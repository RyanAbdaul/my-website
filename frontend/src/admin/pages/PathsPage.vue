<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import { courseStatusLabel } from '../format'
import type { AdminCourse, AdminPath, PathStatus } from '../types'
import { confirm, deletedToast, run } from '../ui'

const route = useRoute()
const router = useRouter()
const paths = ref<AdminPath[]>()
const courses = ref<AdminCourse[]>([])
const busy = ref(false)
type Form = Omit<AdminPath, 'id'>
const empty = (): Form => ({ title: '', description: '', status: 'DRAFT', courseIds: [] })
const form = ref<Form>(empty())
const adding = ref('')
const statuses: { id: PathStatus; hint: string }[] = [
  { id: 'DRAFT', hint: 'Only you see it' },
  { id: 'COMING_SOON', hint: 'Visitors see its card, locked' },
  { id: 'ACTIVE', hint: 'On the site' },
  { id: 'PAUSED', hint: 'On the site; new courses take a break' },
  { id: 'ON_HOLD', hint: 'On the site; stopped for now' },
  { id: 'COMPLETED', hint: 'On the site; every course is there' },
]
const labelOf = (status: PathStatus) => (status === 'ACTIVE' ? 'Open' : courseStatusLabel[status])
const badge = (status: PathStatus) => ({ DRAFT: '', COMING_SOON: 'a-badge-warn', ACTIVE: 'a-badge-ok', PAUSED: 'a-badge-warn', ON_HOLD: 'a-badge-warn', COMPLETED: 'a-badge-accent' })[status]

const pathId = computed(() => route.params.pathId as string | undefined)
const editing = computed(() => !!pathId.value || route.query.new === '1')
const byId = computed(() => new Map(courses.value.map((course) => [course.id, course])))
const titleOf = (id: string) => byId.value.get(id)?.title ?? 'A course in the trash'
const left = computed(() => courses.value.filter((course) => !form.value.courseIds.includes(course.id)))
const isSoon = (id: string) => byId.value.get(id)?.status === 'COMING_SOON'
const hidden = (id: string) => ['DRAFT', 'ARCHIVED', ''].includes(byId.value.get(id)?.status ?? '')

async function load() {
  const [list, all] = await Promise.all([run(() => api<AdminPath[]>('/admin/paths')), run(() => api<AdminCourse[]>('/admin/courses'))])
  paths.value = list ?? []
  courses.value = all ?? []
  open()
}
function open() {
  const found = paths.value?.find((path) => path.id === pathId.value)
  form.value = found ? { title: found.title, description: found.description, status: found.status, courseIds: [...found.courseIds] } : empty()
}
onMounted(load)
watch(pathId, open)

function add() {
  if (adding.value) form.value.courseIds.push(adding.value)
  adding.value = ''
}
/** Buttons and no dragging, so it works the same with a thumb. */
function move<T>(list: T[], from: number, by: -1 | 1) {
  const [item] = list.splice(from, 1)
  list.splice(from + by, 0, item!)
}
async function movePath(from: number, by: -1 | 1) {
  const list = [...paths.value!]
  move(list, from, by)
  paths.value = (await run(() => api<AdminPath[]>('/admin/paths/order', { method: 'PUT', body: JSON.stringify({ ids: list.map((path) => path.id) }) }))) ?? paths.value
}
async function save() {
  busy.value = true
  const saved = await run(
    () => api<AdminPath>(pathId.value ? `/admin/paths/${pathId.value}` : '/admin/paths', { method: pathId.value ? 'PUT' : 'POST', body: JSON.stringify(form.value) }),
    form.value.status === 'DRAFT' ? 'Draft saved. Only you can see it.' : 'Saved. The path is on the site.',
  )
  busy.value = false
  if (!saved) return
  paths.value = (await run(() => api<AdminPath[]>('/admin/paths'))) ?? paths.value
  if (!pathId.value) void router.replace(`/admin/paths/${saved.id}`)
}
async function remove() {
  const id = pathId.value!
  if (!(await confirm({ title: `Delete “${form.value.title}”?`, message: 'Its courses stay as they are. You can bring the path back from the trash for 30 days.', confirmLabel: 'Delete path', danger: true }))) return
  if (!(await run(() => api(`/admin/paths/${id}`, { method: 'DELETE' }).then(() => true)))) return
  deletedToast('Path deleted.', 'path', id, load)
  void router.push('/admin/paths')
  void load()
}
</script>

<template>
  <div class="a-page">
    <template v-if="!editing">
      <div class="a-page-head">
        <div><h1>Paths</h1><p>Several courses in an order, shown as one big map. A course can be in many paths, or in none.</p></div>
        <RouterLink to="/admin/paths?new=1" class="a-btn a-btn-primary">+ New path</RouterLink>
      </div>
      <section class="a-card">
        <div v-if="!paths" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
        <div v-else-if="!paths.length" class="a-empty"><b>No paths yet</b>Put a few courses together, in the order students should take them.</div>
        <ul v-else class="list">
          <li v-for="(path, n) in paths" :key="path.id">
            <RouterLink :to="`/admin/paths/${path.id}`"><b dir="auto">{{ path.title }}</b><span class="a-small a-muted">{{ path.courseIds.length }} course{{ path.courseIds.length === 1 ? '' : 's' }}</span></RouterLink>
            <span class="a-badge" :class="badge(path.status)">{{ labelOf(path.status) }}</span>
            <button class="a-btn a-btn-ghost a-btn-sm" :disabled="!n" :aria-label="`Move ${path.title} up`" @click="movePath(n, -1)">↑</button>
            <button class="a-btn a-btn-ghost a-btn-sm" :disabled="n === paths.length - 1" :aria-label="`Move ${path.title} down`" @click="movePath(n, 1)">↓</button>
          </li>
        </ul>
      </section>
    </template>

    <template v-else>
      <RouterLink to="/admin/paths" class="a-small a-muted">← All paths</RouterLink>
      <div class="a-page-head" style="margin-top: 8px">
        <h1>{{ pathId ? 'Edit path' : 'New path' }}</h1>
        <div v-if="pathId" class="a-row"><a :href="`/paths/${pathId}`" target="_blank" rel="noopener" class="a-btn">View ↗</a><button class="a-btn a-btn-danger" @click="remove">Delete</button></div>
      </div>
      <form class="a-card a-card-pad a-stack" style="max-width: 760px" @submit.prevent="save">
        <div><label class="a-label" for="path-title">Title</label><input id="path-title" v-model="form.title" class="a-input" maxlength="255" dir="auto" required /></div>
        <div><label class="a-label" for="path-text">What it leads to</label><textarea id="path-text" v-model="form.description" class="a-textarea" rows="3" maxlength="5000" dir="auto" /></div>
        <div>
          <p class="a-label">Courses, in order</p>
          <ol v-if="form.courseIds.length" class="list">
            <li v-for="(id, n) in form.courseIds" :key="id">
              <span class="name"><b dir="auto">{{ n + 1 }}. {{ titleOf(id) }}</b><span v-if="hidden(id)" class="a-small a-muted">{{ byId.get(id) ? courseStatusLabel[byId.get(id)!.status] : 'Deleted' }}: visitors don't see it</span><span v-else-if="isSoon(id)" class="a-small a-muted">Coming soon: visitors see it locked</span></span>
              <RouterLink v-if="byId.has(id)" :to="`/admin/courses/${id}?tab=boss`" class="a-btn a-btn-ghost a-btn-sm">Boss</RouterLink>
              <button type="button" class="a-btn a-btn-ghost a-btn-sm" :disabled="!n" :aria-label="`Move ${titleOf(id)} up`" @click="move(form.courseIds, n, -1)">↑</button>
              <button type="button" class="a-btn a-btn-ghost a-btn-sm" :disabled="n === form.courseIds.length - 1" :aria-label="`Move ${titleOf(id)} down`" @click="move(form.courseIds, n, 1)">↓</button>
              <button type="button" class="a-btn a-btn-ghost a-btn-sm" :aria-label="`Take ${titleOf(id)} out`" @click="form.courseIds.splice(n, 1)">✕</button>
            </li>
          </ol>
          <select v-if="left.length" v-model="adding" class="a-select" aria-label="Add a course" @change="add">
            <option value="">+ Add a course…</option>
            <option v-for="course in left" :key="course.id" :value="course.id">{{ course.title }}</option>
          </select>
        </div>
        <div>
          <label class="a-label" for="path-status">Visibility</label>
          <select id="path-status" v-model="form.status" class="a-select"><option v-for="status in statuses" :key="status.id" :value="status.id">{{ labelOf(status.id) }} — {{ status.hint }}</option></select>
        </div>
        <div><button class="a-btn a-btn-primary" :disabled="busy || (!form.courseIds.length && !['DRAFT', 'COMING_SOON'].includes(form.status))">Save</button></div>
      </form>
    </template>
  </div>
</template>

<style scoped>
.list { list-style: none; margin: 0 0 12px; padding: 0; }
.list li { display: flex; align-items: center; gap: 6px; padding: 10px 14px; border-bottom: 2px solid #000; }
form .list li { padding-inline: 0; }
.list li > a:first-child, .name { flex: 1; min-width: 0; display: grid; gap: 2px; }
@media (max-width: 560px) { .list li { flex-wrap: wrap; } .name { flex-basis: 100%; } }
</style>
