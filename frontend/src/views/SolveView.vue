<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import ClassFight from '@/components/pixel/ClassFight.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import AssignmentExamples from '@/components/site/AssignmentExamples.vue'
import CodeEditor from '@/components/site/CodeEditor.vue'
import Phrase from '@/components/site/Phrase.vue'
import { api } from '@/lib/api'
import { LEVEL_CLASS, LEVEL_TEXT, STATUS_CLASS, STATUS_TEXT, taskOf } from '@/lib/assignments'
import { currentTask, isSolved, monsterFor, plainTitle, statusOf } from '@/lib/duel'
import { formatDate } from '@/lib/format'
import { plural, t } from '@/lib/i18n'
import { MONSTERS } from '@/lib/monsters'
import type { LessonExtras, Submission, SubmissionStatus } from '@/lib/types'

/** One assignment on the whole screen: the question on the left, the code on the right. */
const route = useRoute()
const router = useRouter()
const lessonId = computed(() => String(route.params.lessonId))
const extras = ref<LessonExtras | null>(null)
const error = ref('')

async function load() {
  try {
    extras.value = await api<LessonExtras>(`/lessons/${lessonId.value}/extras`)
    error.value = ''
  } catch (reason) {
    if (!extras.value) error.value = reason instanceof Error ? reason.message : t('The assignments couldn\'t be loaded')
  }
}
/** The review may have come in while the student was in another tab. */
const onReturn = () => document.visibilityState === 'visible' && void load()
onMounted(() => document.addEventListener('visibilitychange', onReturn))
onBeforeUnmount(() => document.removeEventListener('visibilitychange', onReturn))
watch(lessonId, () => {
  extras.value = null
  void load()
}, { immediate: true })

const tasks = computed(() => (extras.value?.assignments ?? []).map(taskOf).map((task) => ({ ...task, statuses: pretend.value[task.id] ?? task.statuses })))
/** On the developer's machine only: reviews that exist on this page alone, to see the fight without sending anything. */
const TRY = import.meta.env.DEV && { note: 'Only on localhost, nothing is saved:', approve: 'Approve', reject: 'Reject', boss: 'Next boss', reset: 'Reset' }
const pretend = ref<Record<string, SubmissionStatus[]>>({})
const boss = ref<number>()
function review(status: 'APPROVED' | 'NEEDS_WORK') {
  const task = tasks.value[place.value]!
  const before = task.statuses.filter((old) => old !== 'PENDING' && (old !== 'APPROVED' || status === 'APPROVED'))
  pretend.value = { ...pretend.value, [task.id]: [status, ...before] }
  // On to the next one, so the whole class is a few clicks.
  if (status === 'APPROVED') {
    const open = tasks.value.find((other) => !isSolved(other))
    if (open) void router.replace({ name: 'assignment', params: { lessonId: lessonId.value, assignmentId: open.id }, query: route.query })
  }
}
function reset() {
  pretend.value = Object.fromEntries(tasks.value.map((task) => [task.id, []]))
}
const assignment = computed(() => {
  const id = route.params.assignmentId || currentTask(tasks.value)?.id
  return extras.value?.assignments.find((item) => item.id === id)
})
const place = computed(() => tasks.value.findIndex((task) => task.id === assignment.value?.id))
const next = computed(() => tasks.value[place.value + 1])
const status = computed(() => (assignment.value ? statusOf(tasks.value[place.value]!) : null))
/** The approved attempt, or else the newest. */
const answer = computed<Submission | undefined>(() => assignment.value?.submissions.find((attempt) => attempt.status === 'APPROVED') ?? assignment.value?.submissions[0])
const earlier = computed(() => assignment.value?.submissions.filter((attempt) => attempt !== answer.value) ?? [])
const writing = computed(() => status.value === null || status.value === 'NEEDS_WORK')

const draftKey = computed(() => `assignment-draft:${assignment.value?.id}`)
const code = ref('')
const note = ref('')
const busy = ref(false)
const problem = ref('')

// A new assignment, or a review of this one, brings its own code into the editor; typing stays through a refresh.
watch(() => [assignment.value?.id, answer.value?.id, status.value], () => {
  if (!assignment.value) return
  problem.value = ''
  const before = answer.value?.code ?? assignment.value.starterCode ?? ''
  code.value = writing.value ? localStorage.getItem(draftKey.value) ?? before : before
  document.title = `${plainTitle(assignment.value.title)} · Ryan Abdaul`
})
watch(() => assignment.value?.id, () => (note.value = ''))
watch(code, (value) => {
  if (!assignment.value || !writing.value) return
  if (value === (answer.value?.code ?? assignment.value.starterCode ?? '')) localStorage.removeItem(draftKey.value)
  else localStorage.setItem(draftKey.value, value)
})

async function submit() {
  const item = assignment.value
  if (!item) return
  if (!code.value.trim()) return void (problem.value = t('Write your answer first.'))
  busy.value = true
  problem.value = ''
  try {
    const submission = await api<Submission>(`/assignments/${item.id}/submissions`, { method: 'POST', body: JSON.stringify({ code: code.value, note: note.value || null }) })
    localStorage.removeItem(`assignment-draft:${item.id}`)
    note.value = ''
    item.submissions = [submission, ...item.submissions]
  } catch (reason) {
    problem.value = reason instanceof Error ? reason.message : t('Could not submit.')
  } finally {
    busy.value = false
  }
}
const md = (text: string | null) => DOMPurify.sanitize(marked.parse(text ?? '', { async: false }) as string)
const video = computed(() => ({ name: 'course-content', params: { courseId: extras.value?.courseId }, query: { lesson: lessonId.value } }))
/** Back to where the student came from: the assignments under the video, or the course's assignments page. */
const toVideo = computed(() => route.query.from === 'video' || (!!extras.value && !extras.value.canSubmit))
const back = computed(() => {
  if (!extras.value) return '/assignments'
  if (toVideo.value) return { ...video.value, query: { ...video.value.query, tab: 'assignments' } }
  return { name: 'assignments', params: { courseId: extras.value.courseId } }
})
const backText = computed(() => (toVideo.value ? t('Back to the course') : t('Back to the assignments')))
</script>

<template>
  <div class="solve">
    <header class="bar">
      <RouterLink :to="back" class="back" :aria-label="backText"><PixelIcon name="left" /></RouterLink>
      <div class="where">
        <b dir="auto">{{ extras?.lessonTitle ?? t('Loading…') }}</b>
        <span class="s-small s-muted" dir="auto">{{ extras?.courseTitle }}</span>
      </div>
      <nav v-if="tasks.length > 1" class="steps" :aria-label="t('Assignments of this class')">
        <RouterLink
          v-for="(task, index) in tasks" :key="task.id" :to="{ name: 'assignment', params: { lessonId, assignmentId: task.id }, query: route.query }" replace
          class="step" :class="[statusOf(task), { here: index === place }]" :aria-current="index === place ? 'page' : undefined" :title="plainTitle(task.title)"
        >{{ index + 1 }}</RouterLink>
      </nav>
      <RouterLink v-if="extras" :to="video" class="s-btn s-btn-sm video"><PixelIcon name="play" />{{ t('Watch the video') }}</RouterLink>
    </header>

    <p v-if="error" class="s-error alone">{{ error }}</p>
    <p v-else-if="extras && !assignment" class="alone">{{ t('This assignment isn\'t here any more.') }}</p>

    <main v-else-if="extras && assignment" class="split">
      <section class="pane question" :aria-label="t('Question')">
        <ClassFight :key="lessonId" :lesson-id="lessonId" :tasks="tasks" :boss="boss" class="duel" />
        <div v-if="TRY" class="try" dir="ltr">
          <span class="s-small s-muted">{{ TRY.note }}</span>
          <button type="button" class="s-btn s-btn-sm" @click="review('APPROVED')">{{ TRY.approve }}</button>
          <button type="button" class="s-btn s-btn-sm" @click="review('NEEDS_WORK')">{{ TRY.reject }}</button>
          <button type="button" class="s-btn s-btn-sm" @click="boss = ((boss ?? monsterFor(lessonId)) + 1) % MONSTERS.length">{{ TRY.boss }}</button>
          <button type="button" class="s-btn s-btn-sm" @click="reset">{{ TRY.reset }}</button>
        </div>

        <div class="chips">
          <span class="s-chip" :class="LEVEL_CLASS[assignment.level]">{{ t(LEVEL_TEXT[assignment.level]) }}</span>
          <span v-if="status" class="s-chip" :class="STATUS_CLASS[status]">{{ t(STATUS_TEXT[status]) }}</span>
        </div>
        <h1 class="name" dir="auto">{{ plainTitle(assignment.title) }}</h1>

        <div v-if="answer && status === 'PENDING'" class="s-notice s-notice-warn"><span><Phrase text="Submitted {sent}. You'll get feedback by {due}."><template #sent>{{ formatDate(answer.submittedAt) }}</template><template #due><strong>{{ formatDate(answer.feedbackDueBy) }}</strong></template></Phrase></span></div>
        <div v-else-if="answer && status" class="s-notice" :class="status === 'APPROVED' ? 's-notice-ok' : 's-notice-danger'">
          <b>{{ status === 'APPROVED' ? t('Approved') : t('Not quite yet') }}</b>
          <span class="s-small s-muted">{{ t('reviewed {date}', { date: formatDate(answer.reviewedAt) }) }}</span>
          <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
          <div class="s-prose" v-html="md(answer.feedback)" />
        </div>

        <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
        <div class="s-prose task" dir="auto" v-html="md(assignment.instructions)" />
        <AssignmentExamples :examples="assignment.examples" :language="assignment.language" />

        <details v-if="answer?.correctedSolution" open>
          <summary>{{ t('Your answer, corrected') }}</summary>
          <CodeEditor :model-value="answer.correctedSolution" :language="assignment.language" readonly filename="corrected" min-height="100px" :label="t('Corrected answer')" />
        </details>
        <details v-if="assignment.solution">
          <summary>{{ t('Model solution') }}</summary>
          <CodeEditor :model-value="assignment.solution" :language="assignment.language" readonly filename="solution" min-height="100px" :label="t('Model solution')" />
          <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
          <div v-if="assignment.solutionExplanation" class="s-prose explanation" dir="auto" v-html="md(assignment.solutionExplanation)" />
        </details>
        <details v-if="earlier.length">
          <summary>{{ plural(earlier.length, 'earlier attempt') }}</summary>
          <div v-for="attempt in earlier" :key="attempt.id" class="attempt">
            <p class="s-small"><span class="s-chip" :class="STATUS_CLASS[attempt.status]">{{ t(STATUS_TEXT[attempt.status]) }}</span> {{ formatDate(attempt.submittedAt) }}</p>
            <p v-if="attempt.feedback" class="s-small s-muted" dir="auto">{{ attempt.feedback }}</p>
            <CodeEditor :model-value="attempt.code" :language="assignment.language" readonly filename="attempt" min-height="80px" :label="t('Earlier attempt')" />
          </div>
        </details>
      </section>

      <form class="pane answer" :aria-label="t('Your answer')" @submit.prevent="submit">
        <CodeEditor v-model="code" class="code" :language="assignment.language" :readonly="!writing" min-height="260px" :label="t('Your answer for {assignment}', { assignment: plainTitle(assignment.title) })">
          <template #actions><button v-if="writing && assignment.starterCode" type="button" class="reset" @click="code = assignment.starterCode">{{ t('Reset to starter code') }}</button></template>
        </CodeEditor>
        <div class="send">
          <template v-if="writing">
            <label class="s-field">
              <span class="s-label">{{ t('Note for the teacher (optional)') }}</span>
              <input v-model="note" class="s-input" maxlength="2000" :placeholder="t('e.g. I wasn\'t sure about step 3')" />
            </label>
            <p v-if="problem" class="s-error" role="alert">{{ problem }}</p>
            <div class="row">
              <button class="s-btn s-btn-primary" :disabled="busy || !extras.canSubmit">{{ busy ? t('Submitting…') : status ? t('Submit again') : t('Submit for review') }}</button>
              <span class="s-small s-muted">{{ extras.canSubmit ? t('Feedback within 3 days. Your draft is saved on this device.') : t('Enroll in the course to submit.') }}</span>
            </div>
          </template>
          <div v-else class="row">
            <p v-if="answer?.studentNote" class="s-small s-muted sent-note" dir="auto">“{{ answer.studentNote }}”</p>
            <RouterLink v-if="next" :to="{ name: 'assignment', params: { lessonId, assignmentId: next.id }, query: route.query }" replace class="s-btn s-btn-primary">{{ t('Next assignment') }}<PixelIcon name="right" /></RouterLink>
            <RouterLink v-else :to="back" class="s-btn">{{ backText }}</RouterLink>
          </div>
        </div>
      </form>
    </main>
    <div v-else class="alone"><div class="s-skeleton" style="height: 60svh" /></div>
  </div>
</template>

<style scoped>
.solve { min-height: 100svh; display: flex; flex-direction: column; }
.bar { position: sticky; top: 0; z-index: 10; flex: none; display: flex; align-items: center; gap: 1rem; height: 4.25rem; padding: 0 1rem; background: var(--color-canvas); border-bottom: 4px solid var(--color-line); }
.back { --px: 3px; display: grid; place-items: center; flex: none; width: 2.5rem; height: 2.5rem; margin: 3px; color: var(--color-ink); background: var(--color-surface-raised); box-shadow: var(--outline), inset 0 -3px 0 #23124a; }
.back:hover { background: #4a2c93; }
.where { display: grid; gap: .1rem; min-width: 0; margin-inline-end: auto; }
.where > * { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.where b { font-family: var(--font-pixel); font-size: 1.5rem; font-weight: 500; line-height: 1.1; }
.steps { display: flex; gap: .6rem; flex: none; }
.step { --px: 3px; display: grid; place-items: center; width: 2.1rem; height: 2.1rem; background: var(--color-surface); box-shadow: var(--outline); color: var(--color-muted-ink); text-decoration: none; font-family: var(--font-pixel); font-weight: 500; font-size: 1.35rem; line-height: 1; }
.step:hover { background: var(--color-surface-raised); color: #fff; }
.step.PENDING { background: #6b430a; color: #ffe2a0; }
.step.APPROVED { background: #17543a; color: #b5f5cd; }
.step.NEEDS_WORK { background: #6d1f33; color: #ffc9c9; }
.step.here { --line-color: var(--color-gold); color: #fff; }
.alone { padding: 2rem; margin: 0; }

/* The question is on the left and the code on the right in both languages. */
.split { flex: 1; display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1.15fr); direction: ltr; height: calc(100svh - 4.25rem); }
[dir='rtl'] .pane { direction: rtl; }
.pane { min-width: 0; overflow-y: auto; }
.question { display: grid; align-content: start; gap: 1rem; padding: 1.25rem clamp(1rem, 2vw, 1.75rem) 2.5rem; border-right: 4px solid var(--color-line); }
.question > * { min-width: 0; }
/* From edge to edge. */
.duel { margin: -1.25rem calc(-1 * clamp(1rem, 2vw, 1.75rem)) .25rem; box-shadow: none; border-bottom: 4px solid var(--color-line); }
.try { display: flex; flex-wrap: wrap; align-items: center; gap: .3rem .5rem; padding: .5rem; border: 2px dashed var(--color-muted-ink); }
.chips { display: flex; flex-wrap: wrap; gap: .5rem; }
.name { margin: 0; font-weight: 600; font-size: clamp(1.9rem, 2.6vw, 2.5rem); line-height: 1.05; }
[dir='rtl'] .name { line-height: 1.25; }
.s-prose { font-size: 1rem; }
.task :deep(> :first-child), .s-notice :deep(.s-prose > :first-child) { margin-top: 0; }
.s-notice .s-prose { color: inherit; }
summary { margin-bottom: .6rem; font-family: var(--font-pixel); font-size: 1.35rem; font-weight: 450; line-height: 1; }
summary:hover { color: var(--color-gold); }
summary::marker { color: var(--color-gold); }
.explanation, .attempt { margin-top: .75rem; }
.attempt p { margin: 0 0 .5rem; }

.answer { display: flex; flex-direction: column; background: var(--color-well); }
.code { flex: 1; display: flex; flex-direction: column; min-height: 0; margin: 0; box-shadow: none; }
.code :deep(.ide-body) { flex: 1; min-height: 0; overflow: auto; }
.code :deep(.cm-editor) { min-height: 100%; }
.send { flex: none; padding: 1rem 1.25rem 1.25rem; background: var(--color-canvas); border-top: 4px solid var(--color-line); }
.row { display: flex; flex-wrap: wrap; align-items: center; gap: .75rem 1rem; }
.s-field + .row, .s-error + .row { margin-top: .9rem; }
.row .s-small { flex: 1 1 12rem; }
.sent-note { margin: 0; }
.reset { background: none; border: 0; color: var(--color-gold); font: inherit; }
@media (max-width: 900px) {
  .split { grid-template-columns: minmax(0, 1fr); height: auto; }
  .pane { overflow: visible; }
  .question { border-right: 0; border-bottom: 4px solid var(--color-line); }
  .video { display: none; }
}
@media (max-width: 480px) { .bar { gap: .6rem; padding: 0 .6rem; } .step { width: 1.9rem; height: 1.9rem; } }
</style>
