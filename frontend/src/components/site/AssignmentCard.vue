<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { api } from '@/lib/api'
import { formatDate } from '@/lib/format'
import type { Assignment, Submission } from '@/lib/types'
import CodeEditor from './CodeEditor.vue'

const props = defineProps<{ assignment: Assignment; canSubmit: boolean }>()
const emit = defineEmits<{ submitted: [Submission] }>()

const md = (text: string | null) => DOMPurify.sanitize(marked.parse(text ?? '', { async: false }) as string)
const latest = computed<Submission | undefined>(() => props.assignment.submissions[0])
const history = computed(() => props.assignment.submissions.slice(1))
const draftKey = computed(() => `assignment-draft:${props.assignment.id}`)

const writing = ref(!latest.value)
const code = ref(localStorage.getItem(draftKey.value) ?? latest.value?.code ?? props.assignment.starterCode ?? '')
const note = ref('')
const busy = ref(false)
const error = ref('')
const showHistory = ref(false)

watch(code, (value) => localStorage.setItem(draftKey.value, value))

function tryAgain() {
  code.value = latest.value?.code ?? props.assignment.starterCode ?? ''
  writing.value = true
}
function resetToStarter() {
  code.value = props.assignment.starterCode ?? ''
}

async function submit() {
  if (!code.value.trim()) return void (error.value = 'Write your answer first.')
  busy.value = true
  error.value = ''
  try {
    const submission = await api<Submission>(`/assignments/${props.assignment.id}/submissions`, {
      method: 'POST',
      body: JSON.stringify({ code: code.value, note: note.value || null }),
    })
    localStorage.removeItem(draftKey.value)
    writing.value = false
    note.value = ''
    emit('submitted', submission)
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : 'Could not submit.'
  } finally {
    busy.value = false
  }
}

const statusText = { PENDING: 'Waiting for review', APPROVED: 'Approved', NEEDS_WORK: 'Needs work' } as const
const statusClass = { PENDING: 's-chip-warn', APPROVED: 's-chip-ok', NEEDS_WORK: 's-chip-danger' } as const
</script>

<template>
  <article :id="`assignment-${assignment.id}`" class="s-card card">
    <header class="head">
      <div>
        <p class="s-kicker">Assignment</p>
        <h3 class="s-h3">{{ assignment.title }}</h3>
      </div>
      <span v-if="latest" class="s-chip" :class="statusClass[latest.status]">{{ statusText[latest.status] }}</span>
    </header>

    <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
    <div class="s-prose task" v-html="md(assignment.instructions)" />

    <!-- Waiting for review -->
    <div v-if="latest?.status === 'PENDING' && !writing" class="stack">
      <div class="notice warn">⏳ Submitted {{ formatDate(latest.submittedAt) }}. You'll get feedback by <b>{{ formatDate(latest.feedbackDueBy) }}</b>.</div>
      <CodeEditor :model-value="latest.code" :language="assignment.language" readonly filename="your-answer" min-height="120px" label="Your submitted answer" />
    </div>

    <!-- Reviewed -->
    <div v-else-if="latest && !writing" class="stack">
      <div class="feedback" :class="latest.status === 'APPROVED' ? 'ok' : 'bad'">
        <b>{{ latest.status === 'APPROVED' ? '✓ Approved' : '✗ Not quite yet' }}</b>
        <span class="s-small s-muted">reviewed {{ formatDate(latest.reviewedAt) }}</span>
        <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
        <div class="s-prose" v-html="md(latest.feedback)" />
      </div>
      <details open>
        <summary>Your answer</summary>
        <CodeEditor :model-value="latest.code" :language="assignment.language" readonly filename="your-answer" min-height="100px" label="Your answer" />
      </details>
      <details v-if="latest.correctedSolution" open>
        <summary>Your answer, corrected</summary>
        <CodeEditor :model-value="latest.correctedSolution" :language="assignment.language" readonly filename="corrected" min-height="100px" label="Corrected answer" />
      </details>
      <details v-if="assignment.solution" :open="latest.status === 'NEEDS_WORK'">
        <summary>Model solution</summary>
        <CodeEditor :model-value="assignment.solution" :language="assignment.language" readonly filename="solution" min-height="100px" label="Model solution" />
        <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
        <div v-if="assignment.solutionExplanation" class="s-prose explanation" v-html="md(assignment.solutionExplanation)" />
      </details>
      <button v-if="canSubmit && latest.status === 'NEEDS_WORK'" class="s-btn s-btn-primary s-btn-sm" @click="tryAgain">Fix it and submit again</button>
    </div>

    <!-- Writing an answer -->
    <form v-if="writing" class="stack" @submit.prevent="submit">
      <CodeEditor v-model="code" :language="assignment.language" min-height="240px" :label="`Your answer for ${assignment.title}`">
        <template #actions>
          <button v-if="assignment.starterCode" type="button" class="reset" @click="resetToStarter">reset</button>
        </template>
      </CodeEditor>
      <label class="s-field">
        <span class="s-label">Note for the teacher (optional)</span>
        <input v-model="note" class="s-input" maxlength="2000" placeholder="e.g. I wasn't sure about step 3" />
      </label>
      <p v-if="error" class="s-error" role="alert">{{ error }}</p>
      <div class="row">
        <button class="s-btn s-btn-primary" :disabled="busy || !canSubmit">{{ busy ? 'Submitting…' : 'Submit for review' }}</button>
        <button v-if="latest" type="button" class="s-btn s-btn-sm" @click="writing = false">Cancel</button>
        <span class="s-small s-muted">{{ canSubmit ? 'Feedback within 3 days. Your draft is saved on this device.' : 'Enroll in the course to submit.' }}</span>
      </div>
    </form>

    <div v-if="history.length" class="history">
      <button class="link" @click="showHistory = !showHistory">{{ showHistory ? 'Hide' : 'Show' }} {{ history.length }} earlier attempt{{ history.length === 1 ? '' : 's' }}</button>
      <div v-if="showHistory" class="stack">
        <div v-for="attempt in history" :key="attempt.id" class="attempt">
          <p class="s-small"><span class="s-chip" :class="statusClass[attempt.status]">{{ statusText[attempt.status] }}</span> {{ formatDate(attempt.submittedAt) }}</p>
          <p v-if="attempt.feedback" class="s-small s-muted">{{ attempt.feedback }}</p>
          <CodeEditor :model-value="attempt.code" :language="assignment.language" readonly filename="attempt" min-height="80px" label="Earlier attempt" />
        </div>
      </div>
    </div>
  </article>
</template>

<style scoped>
.card { padding: clamp(1rem, 2.5vw, 1.5rem); display: grid; gap: 1rem; }
.head { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; }
.head .s-h3 { margin-top: .3rem; }
.task { font-size: 1rem; }
.task :deep(ol), .task :deep(ul) { margin-top: .5rem; }
.stack { display: grid; gap: .9rem; }
.row { display: flex; flex-wrap: wrap; align-items: center; gap: .75rem; }
.notice { padding: .8rem 1rem; border-radius: .8rem; }
.notice.warn { background: color-mix(in srgb, #fbbf24 10%, transparent); color: #fde68a; }
.feedback { display: grid; gap: .35rem; padding: 1rem 1.1rem; border-radius: .9rem; border: 1px solid; }
.feedback.ok { border-color: color-mix(in srgb, #34d399 40%, transparent); background: color-mix(in srgb, #34d399 8%, transparent); }
.feedback.ok b { color: #6ee7b7; }
.feedback.bad { border-color: color-mix(in srgb, #f87171 40%, transparent); background: color-mix(in srgb, #f87171 7%, transparent); }
.feedback.bad b { color: #fca5a5; }
.feedback .s-prose { font-size: .98rem; }
details { display: grid; gap: .5rem; }
summary { cursor: pointer; font-weight: 650; margin-bottom: .5rem; }
.explanation { margin-top: .75rem; font-size: .98rem; }
.reset { background: none; border: 0; color: #e5c07b; cursor: pointer; font: inherit; }
.history { border-top: 1px solid color-mix(in srgb, var(--color-ink) 9%, transparent); padding-top: .8rem; }
.link { background: none; border: 0; padding: 0; color: var(--color-accent); cursor: pointer; }
.attempt { display: grid; gap: .4rem; }
.attempt p { margin: 0; }
</style>
