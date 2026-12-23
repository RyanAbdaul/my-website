<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { api } from '@/lib/api'
import { formatDate } from '@/lib/format'
import { key, plural, t } from '@/lib/i18n'
import type { Assignment, Submission } from '@/lib/types'
import CodeEditor from './CodeEditor.vue'
import Phrase from './Phrase.vue'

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
  if (!code.value.trim()) return void (error.value = t('Write your answer first.'))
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
    error.value = reason instanceof Error ? reason.message : t('Could not submit.')
  } finally {
    busy.value = false
  }
}

const statusText = { PENDING: key('Waiting for review'), APPROVED: key('Approved'), NEEDS_WORK: key('Needs work') } as const
const statusClass = { PENDING: 's-chip-warn', APPROVED: 's-chip-ok', NEEDS_WORK: 's-chip-danger' } as const
</script>

<template>
  <article :id="`assignment-${assignment.id}`" class="s-card card">
    <header class="head">
      <h3 class="s-h3" dir="auto">{{ assignment.title }}</h3>
      <span v-if="latest" class="s-chip" :class="statusClass[latest.status]">{{ t(statusText[latest.status]) }}</span>
    </header>

    <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
    <div class="s-prose task" v-html="md(assignment.instructions)" />

    <!-- Waiting for review -->
    <div v-if="latest?.status === 'PENDING' && !writing" class="stack">
      <div class="s-notice s-notice-warn"><span><PixelIcon name="hourglass" class="inline" /><Phrase text="Submitted {sent}. You'll get feedback by {due}."><template #sent>{{ formatDate(latest.submittedAt) }}</template><template #due><strong>{{ formatDate(latest.feedbackDueBy) }}</strong></template></Phrase></span></div>
      <CodeEditor :model-value="latest.code" :language="assignment.language" readonly filename="your-answer" min-height="120px" :label="t('Your submitted answer')" />
    </div>

    <!-- Reviewed -->
    <div v-else-if="latest && !writing" class="stack">
      <div class="s-notice" :class="latest.status === 'APPROVED' ? 's-notice-ok' : 's-notice-danger'">
        <b>{{ latest.status === 'APPROVED' ? t('Approved') : t('Not quite yet') }}</b>
        <span class="s-small s-muted">{{ t('reviewed {date}', { date: formatDate(latest.reviewedAt) }) }}</span>
        <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
        <div class="s-prose" v-html="md(latest.feedback)" />
      </div>
      <details open>
        <summary>{{ t('Your answer') }}</summary>
        <CodeEditor :model-value="latest.code" :language="assignment.language" readonly filename="your-answer" min-height="100px" :label="t('Your answer')" />
      </details>
      <details v-if="latest.correctedSolution" open>
        <summary>{{ t('Your answer, corrected') }}</summary>
        <CodeEditor :model-value="latest.correctedSolution" :language="assignment.language" readonly filename="corrected" min-height="100px" :label="t('Corrected answer')" />
      </details>
      <details v-if="assignment.solution" :open="latest.status === 'NEEDS_WORK'">
        <summary>{{ t('Model solution') }}</summary>
        <CodeEditor :model-value="assignment.solution" :language="assignment.language" readonly filename="solution" min-height="100px" :label="t('Model solution')" />
        <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
        <div v-if="assignment.solutionExplanation" class="s-prose explanation" v-html="md(assignment.solutionExplanation)" />
      </details>
      <button v-if="canSubmit && latest.status === 'NEEDS_WORK'" class="s-btn s-btn-primary s-btn-sm" @click="tryAgain">{{ t('Fix it and submit again') }}</button>
    </div>

    <!-- Writing an answer -->
    <form v-if="writing" class="stack" @submit.prevent="submit">
      <CodeEditor v-model="code" :language="assignment.language" min-height="240px" :label="t('Your answer for {assignment}', { assignment: assignment.title })">
        <template #actions>
          <button v-if="assignment.starterCode" type="button" class="reset" @click="resetToStarter">{{ t('Reset to starter code') }}</button>
        </template>
      </CodeEditor>
      <label class="s-field">
        <span class="s-label">{{ t('Note for the teacher (optional)') }}</span>
        <input v-model="note" class="s-input" maxlength="2000" :placeholder="t('e.g. I wasn\'t sure about step 3')" />
      </label>
      <p v-if="error" class="s-error" role="alert">{{ error }}</p>
      <div class="row">
        <button class="s-btn s-btn-primary" :disabled="busy || !canSubmit">{{ busy ? t('Submitting…') : t('Submit for review') }}</button>
        <button v-if="latest" type="button" class="s-btn s-btn-sm" @click="writing = false">{{ t('Cancel') }}</button>
        <span class="s-small s-muted">{{ canSubmit ? t('Feedback within 3 days. Your draft is saved on this device.') : t('Enroll in the course to submit.') }}</span>
      </div>
    </form>

    <div v-if="history.length" class="history">
      <button class="link" @click="showHistory = !showHistory">{{ showHistory ? t('Hide') : t('Show') }} {{ plural(history.length, 'earlier attempt') }}</button>
      <div v-if="showHistory" class="stack">
        <div v-for="attempt in history" :key="attempt.id" class="attempt">
          <p class="s-small"><span class="s-chip" :class="statusClass[attempt.status]">{{ t(statusText[attempt.status]) }}</span> {{ formatDate(attempt.submittedAt) }}</p>
          <p v-if="attempt.feedback" class="s-small s-muted" dir="auto">{{ attempt.feedback }}</p>
          <CodeEditor :model-value="attempt.code" :language="assignment.language" readonly filename="attempt" min-height="80px" :label="t('Earlier attempt')" />
        </div>
      </div>
    </div>
  </article>
</template>

<style scoped>
.card { padding: clamp(1.15rem, 2.5vw, 1.65rem); display: grid; gap: 1.1rem; }
.card > * { min-width: 0; }
.head { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; }
.task { font-size: 1rem; }
.task :deep(> :first-child), .s-notice :deep(.s-prose > :first-child) { margin-top: 0; }
.stack { display: grid; gap: 1rem; min-width: 0; }
.stack > * { min-width: 0; }
.stack > .s-btn { justify-self: start; }
.inline { margin-inline-end: .6rem; }
.row { display: flex; flex-wrap: wrap; align-items: center; gap: .75rem; }
.s-notice .s-prose { font-size: .98rem; color: inherit; }
details { min-width: 0; }
summary { margin-bottom: .6rem; font-family: var(--font-pixel); font-size: 1.35rem; font-weight: 450; line-height: 1; }
summary:hover { color: var(--color-gold); }
summary::marker { color: var(--color-gold); }
.explanation { margin-top: .75rem; font-size: .98rem; }
.reset { background: none; border: 0; color: var(--color-gold); font: inherit; }
.history { border-top: 3px solid var(--color-line); padding-top: 1rem; }
.link { background: none; border: 0; padding: 0; color: var(--color-accent); text-decoration: underline; text-decoration-thickness: 2px; text-underline-offset: 4px; }
.attempt { display: grid; gap: .5rem; margin-top: .75rem; }
.attempt p { margin: 0; }
</style>
