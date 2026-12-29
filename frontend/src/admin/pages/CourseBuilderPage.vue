<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { api } from '@/lib/api'
import AddVideosModal from '../components/AddVideosModal.vue'
import CourseEndEditor from '../components/CourseEndEditor.vue'
import CourseForm from '../components/CourseForm.vue'
import LessonExtrasModal from '../components/LessonExtrasModal.vue'
import LessonModal from '../components/LessonModal.vue'
import PinButton from '../components/PinButton.vue'
import { coursePrice, courseStatusLabel, formatDate, minutes, sourceLabel } from '../format'
import type { CourseEnrollment, CourseInput, Curriculum, Lesson, Section, Unit } from '../types'
import { confirm, deletedToast, run, toast, type TrashKind } from '../ui'
import { hasYouTubeLength, useVideoLengths } from '../videoLength'

type CourseDetails = CourseInput & { id: string; free: boolean; lessonCount: number; totalMinutes: number }

const route = useRoute()
const router = useRouter()
const courseId = route.params.courseId as string

const tab = ref<'content' | 'details' | 'boss' | 'students'>(route.query.tab === 'boss' ? 'boss' : 'content')
const course = ref<CourseDetails>()
const curriculum = ref<Curriculum>()
const enrollments = ref<CourseEnrollment[]>()
const busy = ref(false)

const addVideosFor = ref<{ unitId?: string } | null>(null)
const editingLesson = ref<Lesson | null>(null)
const extrasFor = ref<{ lesson: Lesson; tab?: 'resources' | 'assignments' } | null>(null)
async function reloadCurriculum() {
  curriculum.value = (await run(() => api<Curriculum>(`/admin/courses/${courseId}/curriculum`))) ?? curriculum.value
}
const renaming = ref<{ kind: 'section' | 'unit'; id: string; title: string } | null>(null)
const addingUnitTo = ref<string | null>(null)
const newTitle = ref('')
const newSectionTitle = ref('')
const collapsed = ref(new Set<string>())

const totals = computed(() => {
  const lessons = curriculum.value?.sections.flatMap((s) => s.units.flatMap((u) => u.lessons)) ?? []
  return { lessons: lessons.length, minutes: lessons.reduce((sum, lesson) => sum + (lesson.durationMinutes ?? 0), 0) }
})

// Without every length, visitors see no total time.
const everyLesson = computed(() => (curriculum.value ? [...curriculum.value.sections.flatMap((s) => s.units.flatMap((u) => u.lessons)), ...curriculum.value.unassignedLessons] : []))
const withoutLength = computed(() => everyLesson.value.filter((lesson) => lesson.videoLink && lesson.durationMinutes == null))
const readable = computed(() => withoutLength.value.filter((lesson) => hasYouTubeLength(lesson.videoLink)))
const { done: lengthsRead, read: readLengths } = useVideoLengths()
const readingLengths = ref(0)
const unread = ref<string[]>([])
async function fillLengths() {
  const asked = readable.value
  readingLengths.value = asked.length
  unread.value = []
  const found = await readLengths(asked)
  const saved = !found.size || (await change(`/admin/courses/${courseId}/lesson-lengths`, 'PUT', { minutes: Object.fromEntries([...found].map(([lesson, length]) => [lesson.id, length])) }))
  readingLengths.value = 0
  if (!saved) return
  unread.value = asked.filter((lesson) => !found.has(lesson)).map((lesson) => lesson.title)
  if (found.size) toast(`Got the length of ${found.size} video${found.size === 1 ? '' : 's'}.`)
  else toast('YouTube gave no lengths. Try again in a moment.', 'error')
}

async function load() {
  const [details, outline] = await Promise.all([
    run(() => api<CourseDetails>(`/courses/${courseId}`)),
    run(() => api<Curriculum>(`/admin/courses/${courseId}/curriculum`)),
  ])
  course.value = details
  curriculum.value = outline
}
onMounted(async () => {
  await load()
  // Coming from “Drafts to finish”: open that video right away.
  const wanted = route.query.lesson
  editingLesson.value = curriculum.value?.sections.flatMap((s) => s.units.flatMap((u) => u.lessons)).find((lesson) => lesson.id === wanted) ?? null
})

const publish = (lesson: Lesson) =>
  change(`/admin/lessons/${lesson.id}`, 'PUT', { title: lesson.title, videoLink: lesson.videoLink, durationMinutes: lesson.durationMinutes, freePreview: lesson.freePreview, draft: false }, 'Published. Students can see it now.')
async function trash(path: string, kind: TrashKind, id: string, message: string) {
  if (await change(path, 'DELETE')) deletedToast(message, kind, id, reloadCurriculum)
}

async function loadEnrollments() {
  tab.value = 'students'
  enrollments.value = (await run(() => api<CourseEnrollment[]>(`/admin/courses/${courseId}/enrollments`))) ?? []
}

/** Every curriculum endpoint returns the updated outline. */
async function change(path: string, method: string, body?: object, success?: string) {
  busy.value = true
  const updated = await run(() => api<Curriculum>(path, { method, body: body ? JSON.stringify(body) : undefined }), success)
  busy.value = false
  if (updated) curriculum.value = updated
  return updated
}

// ------------------------------------------------------------------ sections & units

async function addSection() {
  if (!newSectionTitle.value.trim()) return
  if (await change(`/admin/courses/${courseId}/sections`, 'POST', { title: newSectionTitle.value.trim() }, 'Section added.')) newSectionTitle.value = ''
}
async function addUnit(section: Section) {
  if (!newTitle.value.trim()) return
  if (await change(`/admin/sections/${section.id}/units`, 'POST', { title: newTitle.value.trim() }, 'Unit added.')) {
    newTitle.value = ''
    addingUnitTo.value = null
  }
}
async function saveRename() {
  const item = renaming.value
  if (!item || !item.title.trim()) return
  const path = item.kind === 'section' ? `/admin/sections/${item.id}` : `/admin/units/${item.id}`
  if (await change(path, 'PUT', { title: item.title.trim() })) renaming.value = null
}
const openUnit = (unit: Unit, free: boolean) =>
  change(`/admin/units/${unit.id}`, 'PUT', { title: unit.title, description: unit.description, freePreview: free }, free ? 'Anyone can watch this unit now.' : 'This unit is no longer free.')
const whyFree = (unit: Unit, lesson: Lesson) =>
  lesson.freePreview ? 'Anyone can watch it: you marked this video as free' : unit.freePreview ? 'Anyone can watch it: the whole unit is free' : 'Anyone can watch it: it is one of the first videos of the course'
async function removeSection(section: Section) {
  const count = section.units.reduce((sum, unit) => sum + unit.lessons.length, 0)
  const ok = await confirm({ title: `Delete “${section.title}”?`, message: `This deletes ${section.units.length} unit(s) and ${count} video(s) inside it. You can bring it back from the trash for 30 days.`, confirmLabel: 'Delete section', danger: true })
  if (ok) await trash(`/admin/sections/${section.id}`, 'section', section.id, 'Section deleted.')
}
async function removeUnit(unit: Unit) {
  const ok = await confirm({ title: `Delete “${unit.title}”?`, message: `This deletes the ${unit.lessons.length} video(s) inside it. You can bring it back from the trash for 30 days.`, confirmLabel: 'Delete unit', danger: true })
  if (ok) await trash(`/admin/units/${unit.id}`, 'unit', unit.id, 'Unit deleted.')
}
async function removeLesson(lesson: Lesson) {
  const ok = await confirm({ title: `Delete “${lesson.title}”?`, message: 'You can bring it back from the trash for 30 days, with everyone’s progress.', confirmLabel: 'Delete video', danger: true })
  if (ok) await trash(`/admin/lessons/${lesson.id}`, 'lesson', lesson.id, 'Video deleted.')
}

function reorderSections(dragId: string, targetIndex: number) {
  const ids = curriculum.value!.sections.map((section) => section.id).filter((id) => id !== dragId)
  ids.splice(targetIndex, 0, dragId)
  return change(`/admin/courses/${courseId}/sections/order`, 'PUT', { ids })
}
const moveUnit = (unitId: string, sectionId: string, position: number | null) =>
  change(`/admin/units/${unitId}/move`, 'PUT', { targetId: sectionId, position })
const moveLesson = (lessonId: string, unitId: string, position: number | null) =>
  change(`/admin/lessons/${lessonId}/move`, 'PUT', { targetId: unitId, position })

// ------------------------------------------------------------------ drag and drop

const drag = ref<{ kind: 'lesson' | 'unit' | 'section'; id: string } | null>(null)
const over = ref('')

function start(event: DragEvent, kind: 'lesson' | 'unit' | 'section', id: string) {
  drag.value = { kind, id }
  event.dataTransfer?.setData('text/plain', id)
  if (event.dataTransfer) event.dataTransfer.effectAllowed = 'move'
}
function end() {
  drag.value = null
  over.value = ''
}
function allow(event: DragEvent, key: string, kinds: string[]) {
  if (!drag.value || !kinds.includes(drag.value.kind)) return
  event.preventDefault()
  over.value = key
}
async function drop(target: { section?: Section; sectionIndex?: number; unit?: Unit; lesson?: Lesson; end?: boolean }) {
  const current = drag.value
  end()
  if (!current) return
  if (current.kind === 'lesson' && target.unit) {
    if (target.lesson?.id === current.id) return
    await moveLesson(current.id, target.unit.id, target.lesson ? target.lesson.orderIndex : null)
  } else if (current.kind === 'unit' && target.section) {
    if (target.unit?.id === current.id) return
    await moveUnit(current.id, target.section.id, target.unit && !target.end ? target.unit.orderIndex : null)
  } else if (current.kind === 'section' && target.sectionIndex != null) {
    await reorderSections(current.id, target.sectionIndex)
  }
}

function toggle(id: string) {
  const next = new Set(collapsed.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  collapsed.value = next
}
const sectionMinutes = (section: Section) => section.units.reduce((sum, unit) => sum + unit.lessons.reduce((s, l) => s + (l.durationMinutes ?? 0), 0), 0)
const sectionVideos = (section: Section) => section.units.reduce((sum, unit) => sum + unit.lessons.length, 0)

// ------------------------------------------------------------------ details

async function saveDetails(input: CourseInput) {
  busy.value = true
  const saved = await run(() => api<CourseDetails>(`/admin/courses/${courseId}`, { method: 'PUT', body: JSON.stringify(input) }), 'Course details saved.')
  busy.value = false
  if (!saved) return
  course.value = saved
  await reloadCurriculum() // the price and the number of free videos change what is free
}
async function deleteCourse() {
  if (!course.value) return
  const ok = await confirm({
    title: 'Delete this course?',
    message: 'Students lose access right away. You can bring it back from the trash for 30 days, with its students and their progress; after that it is gone for good. Payment records are kept.',
    confirmLabel: 'Delete course',
    danger: true,
    typeToConfirm: course.value.title,
  })
  if (ok && (await run(() => api(`/admin/courses/${courseId}`, { method: 'DELETE' }).then(() => true)))) {
    deletedToast('Course deleted.', 'course', courseId, () => router.push(`/admin/courses/${courseId}`))
    void router.push('/admin/courses')
  }
}
</script>

<template>
  <div class="a-page">
    <RouterLink to="/admin/courses" class="a-small a-muted">← All courses</RouterLink>
    <div class="a-page-head" style="margin-top: 8px">
      <div>
        <h1>{{ course?.title ?? 'Loading…' }}</h1>
        <p v-if="course">
          <span class="a-badge">{{ courseStatusLabel[course.status] }}</span>
          &nbsp;{{ coursePrice(course) }} · {{ totals.lessons }} videos · {{ withoutLength.length ? 'total time not complete' : minutes(totals.minutes) }}
        </p>
      </div>
      <div class="a-row">
        <a :href="`/courses/${courseId}`" target="_blank" rel="noopener" class="a-btn">View on site ↗</a>
        <PinButton v-if="course && ['ACTIVE', 'PAUSED', 'ON_HOLD', 'COMPLETED'].includes(course.status)" kind="COURSE" :target-id="courseId" where="the Courses page" />
        <button class="a-btn a-btn-primary" :disabled="!curriculum" @click="addVideosFor = {}">+ Add videos</button>
      </div>
    </div>

    <div class="a-tabs" role="tablist" style="margin-bottom: 16px">
      <button class="a-tab" role="tab" :aria-selected="tab === 'content'" @click="tab = 'content'">Content</button>
      <button class="a-tab" role="tab" :aria-selected="tab === 'details'" @click="tab = 'details'">Details & price</button>
      <button class="a-tab" role="tab" :aria-selected="tab === 'boss'" @click="tab = 'boss'">Boss & project</button>
      <button class="a-tab" role="tab" :aria-selected="tab === 'students'" @click="loadEnrollments">Students</button>
    </div>

    <!-- ============================== CONTENT -->
    <template v-if="tab === 'content'">
      <div v-if="!curriculum" class="a-stack"><div v-for="n in 3" :key="n" class="a-skeleton" style="height: 90px" /></div>
      <template v-else>
        <p class="a-muted a-small" style="margin: 0 0 12px"><span class="mouse">Drag ⋮⋮ handles to reorder or move videos between units. </span>Changes save instantly.<template v-if="course?.freeLessons"> The first {{ course.freeLessons === 1 ? 'video is' : `${course.freeLessons} videos are` }} free. <button class="link" @click="tab = 'details'">Change</button></template></p>

        <section v-if="withoutLength.length" class="a-card a-card-pad lengths">
          <div>
            <b>{{ withoutLength.length }} video{{ withoutLength.length === 1 ? ' has' : 's have' }} no length</b>
            <p class="a-muted a-small">Visitors see the total time of a course once every video has one.<template v-if="unread.length"> YouTube gave none for: {{ unread.join(', ') }}. Open {{ unread.length === 1 ? 'it' : 'them' }} with Edit to check the link or type the minutes.</template></p>
          </div>
          <button v-if="readable.length" class="a-btn a-btn-primary" :disabled="busy || !!readingLengths" @click="fillLengths">{{ readingLengths ? `Reading ${lengthsRead} of ${readingLengths}…` : 'Get the lengths from YouTube' }}</button>
        </section>

        <section v-if="curriculum.unassignedLessons.length" class="a-card unassigned">
          <div class="a-card-head"><h3>Not in a unit yet ({{ curriculum.unassignedLessons.length }})</h3><span class="a-small a-muted">Students can't see these — drag them into a unit or edit to choose one.</span></div>
          <div v-for="lesson in curriculum.unassignedLessons" :key="lesson.id" class="lesson" draggable="true" @dragstart="start($event, 'lesson', lesson.id)" @dragend="end">
            <span class="handle">⋮⋮</span><span class="title">{{ lesson.title }}</span>
            <button class="a-btn a-btn-ghost a-btn-sm" @click="editingLesson = lesson">Edit</button>
          </div>
        </section>

        <div v-if="!curriculum.sections.length" class="a-card a-empty">
          <b>Start with a section</b>Courses are organised as sections → units → videos. Add your first section below, or click “Add videos” to create everything in one go.
        </div>

        <section
          v-for="(section, sectionIndex) in curriculum.sections" :key="section.id"
          class="a-card section" :class="{ over: over === `s:${section.id}` }"
          @dragover="allow($event, `s:${section.id}`, ['section'])" @drop="drop({ sectionIndex })"
        >
          <header class="section-head" @dragover="allow($event, `sh:${section.id}`, ['unit'])" @drop.stop="drop({ section, end: true })">
            <span class="handle" draggable="true" title="Drag to reorder" @dragstart="start($event, 'section', section.id)" @dragend="end">⋮⋮</span>
            <button class="a-btn a-btn-ghost a-icon-btn" :aria-label="collapsed.has(section.id) ? 'Expand' : 'Collapse'" @click="toggle(section.id)">{{ collapsed.has(section.id) ? '▸' : '▾' }}</button>
            <template v-if="renaming?.id === section.id">
              <input v-model="renaming.title" class="a-input" style="max-width: 420px" autofocus @keydown.enter="saveRename" @keydown.esc="renaming = null" />
              <button class="a-btn a-btn-sm a-btn-primary" @click="saveRename">Save</button>
            </template>
            <h2 v-else @dblclick="renaming = { kind: 'section', id: section.id, title: section.title }">
              <span class="a-muted">Section {{ section.orderIndex }} ·</span> {{ section.title }}
            </h2>
            <span class="a-small a-muted">{{ sectionVideos(section) }} videos · {{ minutes(sectionMinutes(section)) }}</span>
            <div class="a-spacer" />
            <button class="a-btn a-btn-ghost a-btn-sm" @click="renaming = { kind: 'section', id: section.id, title: section.title }">Rename</button>
            <button class="a-btn a-btn-ghost a-btn-sm danger" @click="removeSection(section)">Delete</button>
          </header>

          <div v-if="!collapsed.has(section.id)" class="units">
            <div
              v-for="unit in section.units" :key="unit.id" class="unit" :class="{ over: over === `u:${unit.id}` }"
              @dragover.stop="allow($event, `u:${unit.id}`, ['unit'])" @drop.stop="drop({ section, unit })"
            >
              <header class="unit-head">
                <span class="handle" draggable="true" title="Drag to move this unit" @dragstart.stop="start($event, 'unit', unit.id)" @dragend="end">⋮⋮</span>
                <template v-if="renaming?.id === unit.id">
                  <input v-model="renaming.title" class="a-input" style="max-width: 360px" autofocus @keydown.enter="saveRename" @keydown.esc="renaming = null" />
                  <button class="a-btn a-btn-sm a-btn-primary" @click="saveRename">Save</button>
                </template>
                <h3 v-else @dblclick="renaming = { kind: 'unit', id: unit.id, title: unit.title }"><span class="a-muted">Unit {{ section.orderIndex }}.{{ unit.orderIndex }} ·</span> {{ unit.title }}</h3>
                <div class="a-spacer" />
                <label class="a-check a-small" title="Anyone can watch every video in this unit, also the ones you add later"><input type="checkbox" :checked="unit.freePreview" :disabled="busy" @click.prevent="openUnit(unit, !unit.freePreview)" />Free unit</label>
                <button class="a-btn a-btn-sm" @click="addVideosFor = { unitId: unit.id }">+ Videos</button>
                <button class="a-btn a-btn-ghost a-btn-sm" @click="renaming = { kind: 'unit', id: unit.id, title: unit.title }">Rename</button>
                <button class="a-btn a-btn-ghost a-btn-sm danger" @click="removeUnit(unit)">Delete</button>
              </header>

              <div
                v-for="lesson in unit.lessons" :key="lesson.id"
                class="lesson" :class="{ over: over === `l:${lesson.id}`, dragging: drag?.id === lesson.id }"
                draggable="true"
                @dragstart.stop="start($event, 'lesson', lesson.id)" @dragend="end"
                @dragover.stop="allow($event, `l:${lesson.id}`, ['lesson'])" @drop.stop="drop({ unit, lesson })"
              >
                <span class="handle">⋮⋮</span>
                <span class="num a-muted">{{ lesson.orderIndex }}</span>
                <span class="title" @dblclick="editingLesson = lesson">{{ lesson.title }}</span>
                <span v-if="lesson.draft" class="a-badge a-badge-warn">Draft</span>
                <span v-if="lesson.free" class="a-badge a-badge-accent" :title="whyFree(unit, lesson)">Free</span>
                <span v-if="!lesson.videoLink" class="a-badge a-badge-warn">No video link</span>
                <button v-if="lesson.resourceCount" class="a-badge extra" title="Resources" @click="extrasFor = { lesson, tab: 'resources' }">📎 {{ lesson.resourceCount }}</button>
                <button v-if="lesson.assignmentCount" class="a-badge a-badge-accent extra" title="Assignments" @click="extrasFor = { lesson, tab: 'assignments' }">📝 {{ lesson.assignmentCount }}</button>
                <span class="a-small a-muted">{{ lesson.durationMinutes ? `${lesson.durationMinutes} min` : '' }}</span>
                <span class="tools">
                  <button class="a-btn a-btn-ghost a-icon-btn" aria-label="Move up" :disabled="lesson.orderIndex === 1 || busy" @click="moveLesson(lesson.id, unit.id, (lesson.orderIndex ?? 1) - 1)">↑</button>
                  <button class="a-btn a-btn-ghost a-icon-btn" aria-label="Move down" :disabled="lesson.orderIndex === unit.lessons.length || busy" @click="moveLesson(lesson.id, unit.id, (lesson.orderIndex ?? 0) + 1)">↓</button>
                  <a v-if="lesson.videoLink" class="a-btn a-btn-ghost a-btn-sm" :href="lesson.videoLink" target="_blank" rel="noopener">Watch</a>
                  <button v-if="lesson.draft" class="a-btn a-btn-sm a-btn-ok" :disabled="busy" @click="publish(lesson)">Publish</button>
                  <button class="a-btn a-btn-ghost a-btn-sm" @click="extrasFor = { lesson }">Resources & tasks</button>
                  <button class="a-btn a-btn-ghost a-btn-sm" @click="editingLesson = lesson">Edit</button>
                  <button class="a-btn a-btn-ghost a-btn-sm danger" @click="removeLesson(lesson)">Delete</button>
                </span>
              </div>
              <div
                class="dropzone" :class="{ over: over === `ue:${unit.id}`, active: drag?.kind === 'lesson' }"
                @dragover.stop="allow($event, `ue:${unit.id}`, ['lesson'])" @drop.stop="drop({ unit })"
                @click="addVideosFor = { unitId: unit.id }"
              >
                {{ drag?.kind === 'lesson' ? 'Drop here to put it at the end' : unit.lessons.length ? '+ Add videos to this unit' : 'Empty unit — click to add videos' }}
              </div>
            </div>

            <div class="add-unit">
              <template v-if="addingUnitTo === section.id">
                <input v-model="newTitle" class="a-input" placeholder="Unit title, e.g. “Variables & types”" autofocus @keydown.enter="addUnit(section)" @keydown.esc="addingUnitTo = null" />
                <button class="a-btn a-btn-primary" :disabled="!newTitle.trim() || busy" @click="addUnit(section)">Add unit</button>
                <button class="a-btn a-btn-ghost" @click="addingUnitTo = null">Cancel</button>
              </template>
              <button v-else class="a-btn a-btn-ghost a-btn-sm" @click="(addingUnitTo = section.id), (newTitle = '')">+ Add unit to this section</button>
            </div>
          </div>
        </section>

        <div class="a-card a-card-pad a-row" style="margin-top: 14px">
          <input v-model="newSectionTitle" class="a-input" style="flex: 1; min-width: 220px" placeholder="New section title, e.g. “Getting started”" @keydown.enter="addSection" />
          <button class="a-btn" :disabled="!newSectionTitle.trim() || busy" @click="addSection">+ Add section</button>
        </div>
      </template>
    </template>

    <!-- ============================== DETAILS -->
    <section v-else-if="tab === 'details' && course" class="a-card a-card-pad" style="max-width: 760px">
      <CourseForm :key="course.id" :initial="course" submit-label="Save details" :busy="busy" @submit="saveDetails">
        <template #extra><button type="button" class="a-btn a-btn-danger" style="margin-right: auto" @click="deleteCourse">Delete course…</button></template>
      </CourseForm>
    </section>

    <!-- ============================== BOSS -->
    <CourseEndEditor v-else-if="tab === 'boss'" :course-id="courseId" />

    <!-- ============================== STUDENTS -->
    <section v-else-if="tab === 'students'" class="a-card">
      <div v-if="!enrollments" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
      <div v-else-if="!enrollments.length" class="a-empty"><b>No students yet</b>Grant access from a student's page, or share an access code.</div>
      <table v-else class="a-table">
        <thead><tr><th>Student</th><th>How they got access</th><th>Since</th></tr></thead>
        <tbody>
          <tr v-for="row in enrollments" :key="row.enrollmentId" class="a-clickable" @click="router.push(`/admin/students/${row.studentId}`)">
            <td><b>{{ row.studentName }}</b><div class="a-small a-muted">{{ row.studentEmail }}</div></td>
            <td>{{ sourceLabel[row.source] }}</td>
            <td class="a-muted">{{ formatDate(row.enrolledAt) }}</td>
          </tr>
        </tbody>
      </table>
    </section>

    <AddVideosModal v-if="addVideosFor && curriculum" :curriculum="curriculum" :unit-id="addVideosFor.unitId" @close="addVideosFor = null" @saved="(c) => ((curriculum = c), (addVideosFor = null))" />
    <LessonExtrasModal v-if="extrasFor" :lesson-id="extrasFor.lesson.id" :lesson-title="extrasFor.lesson.title" :start-tab="extrasFor.tab" @close="extrasFor = null" @changed="reloadCurriculum" />
    <LessonModal v-if="editingLesson && curriculum" :lesson="editingLesson" :curriculum="curriculum" @close="editingLesson = null" @saved="(c) => ((curriculum = c), (editingLesson = null))" />
  </div>
</template>

<style scoped>
.lengths { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 12px 20px; margin-bottom: 14px; }
.lengths > div { flex: 1 1 280px; }
.lengths p { margin: 4px 0 0; }
.section { margin-bottom: 14px; transition: border-color .15s; }
.section.over { border-color: var(--color-accent); }
.section-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; padding: 12px 14px; border-bottom: 1px solid var(--a-border); }
.units { padding: 12px; display: grid; gap: 10px; }
.unit { border: 1px solid var(--a-border); background: var(--a-bg); overflow: hidden; }
.unit.over { box-shadow: inset 0 3px 0 var(--color-accent); }
.unit-head { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; padding: 9px 12px; border-bottom: 1px solid var(--a-border); background: var(--a-card); }
.lesson { display: flex; align-items: center; gap: 10px; padding: 8px 12px; border-bottom: 1px solid var(--a-border); cursor: grab; }
.lesson:hover { background: var(--a-raised); }
.lesson.over { box-shadow: inset 0 2px 0 var(--color-accent); }
.lesson.dragging { opacity: .4; }
.lesson .title { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.lesson .num { width: 20px; text-align: right; font-size: 12px; }
.tools { display: flex; gap: 2px; opacity: .35; transition: opacity .15s; }
.lesson:hover .tools, .lesson:focus-within .tools { opacity: 1; }
@media (hover: none) { .tools { opacity: 1; } }
.handle { cursor: grab; color: var(--a-muted); letter-spacing: -3px; user-select: none; padding: 0 4px; }
.dropzone { padding: 9px 12px; color: var(--a-muted); font-size: 12.5px; cursor: var(--cursor-pointer); }
.dropzone:hover { color: var(--color-ink); }
.dropzone.active { border: 1px dashed var(--a-border-strong); margin: 6px; text-align: center; }
.dropzone.over { border-color: var(--color-accent); color: var(--color-accent); }
.add-unit { display: flex; gap: 8px; align-items: center; }
.unassigned { margin-bottom: 14px; border-color: color-mix(in srgb, var(--a-warn) 40%, transparent); }
@media (max-width: 900px) {
  /* A finger can't drag here: the arrows and Edit do the same job. */
  .handle, .mouse { display: none; }
  .lesson { flex-wrap: wrap; gap: 6px 10px; cursor: default; }
  .lesson .title { flex: 1 1 60%; white-space: normal; }
  .lesson .tools { flex: 1 1 100%; flex-wrap: wrap; }
  .units { padding: 8px; }
}
.link { background: none; border: 0; padding: 0; color: var(--color-accent); font: inherit; text-decoration: underline; cursor: var(--cursor-pointer); }
.danger:hover { color: var(--a-danger); }
.extra { cursor: var(--cursor-pointer); background: transparent; }
</style>
