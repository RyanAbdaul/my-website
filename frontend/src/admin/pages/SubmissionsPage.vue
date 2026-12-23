<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { api } from '@/lib/api'
import CodeEditor from '@/components/site/CodeEditor.vue'
import AModal from '../components/AModal.vue'
import SavedReplies from '../components/SavedReplies.vue'
import { formatDateTime, timeAgo } from '../format'
import { refreshPending, submissionsVersion } from '../notifications'
import type { Page, SubmissionDetail, SubmissionRow, SubmissionStatus } from '../types'
import { run } from '../ui'

type Filter = SubmissionStatus | 'ALL'
const tabs: { id: Filter; label: string }[] = [
  { id: 'PENDING', label: 'To review' },
  { id: 'NEEDS_WORK', label: 'Needs work' },
  { id: 'APPROVED', label: 'Approved' },
  { id: 'ALL', label: 'All' },
]
const statusText: Record<SubmissionStatus, string> = { PENDING: 'Waiting', APPROVED: 'Approved', NEEDS_WORK: 'Needs work' }
const statusClass: Record<SubmissionStatus, string> = { PENDING: 'a-badge-warn', APPROVED: 'a-badge-ok', NEEDS_WORK: 'a-badge-danger' }

const route = useRoute()
const router = useRouter()
const filter = ref<Filter>((route.query.status as Filter) || 'PENDING')
const page = ref(0)
const result = ref<Page<SubmissionRow>>()
const pendingCount = ref(0)
const detail = ref<SubmissionDetail>()
const feedback = ref('')
const corrected = ref('')
const busy = ref(false)
/** Long lines wrap on phones; indentation-sensitive code can be scrolled sideways instead. */
const wrap = ref(window.matchMedia('(max-width: 900px)').matches)

const selectedId = computed(() => route.params.submissionId as string | undefined)
const md = (text: string | null) => DOMPurify.sanitize(marked.parse(text ?? '', { async: false }) as string)
const overdue = (row: SubmissionRow) => row.status === 'PENDING' && new Date(row.feedbackDueBy).getTime() < Date.now()

async function load() {
  const params = new URLSearchParams({ page: String(page.value), size: '20' })
  if (filter.value !== 'ALL') params.set('status', filter.value)
  await run(async () => {
    const [list, pending] = await Promise.all([
      api<Page<SubmissionRow>>(`/admin/submissions?${params}`),
      api<Page<SubmissionRow>>('/admin/submissions?status=PENDING&size=1'),
    ])
    result.value = list
    pendingCount.value = pending.totalItems
  })
}
async function open() {
  detail.value = selectedId.value ? await run(() => api<SubmissionDetail>(`/admin/submissions/${selectedId.value}`)) : undefined
  document.querySelector('.a-dialog-body')?.scrollTo(0, 0)
  feedback.value = detail.value?.feedback ?? ''
  corrected.value = detail.value?.correctedSolution ?? ''
}
watch(filter, () => {
  page.value = 0
  void router.replace({ query: filter.value === 'PENDING' ? {} : { status: filter.value } })
  void load()
})
watch(page, load)
watch(selectedId, open)
watch(submissionsVersion, load)
onMounted(() => Promise.all([load(), open()]))

const close = () => router.push({ path: '/admin/submissions', query: route.query })

async function review(status: 'APPROVED' | 'NEEDS_WORK') {
  if (!detail.value) return
  busy.value = true
  const updated = await run(
    () => api<SubmissionDetail>(`/admin/submissions/${detail.value!.submission.id}/review`, {
      method: 'POST',
      body: JSON.stringify({ status, feedback: feedback.value, correctedSolution: corrected.value || null }),
    }),
    status === 'APPROVED' ? 'Approved — the student can see your feedback.' : 'Sent back with your feedback.',
  )
  busy.value = false
  if (!updated) return
  detail.value = updated
  void refreshPending()
  await load()
  // Jump straight to the next one waiting.
  const next = result.value?.items.find((row) => row.status === 'PENDING' && row.id !== updated.submission.id)
  if (filter.value !== 'PENDING') return
  void router.push({ path: next ? `/admin/submissions/${next.id}` : '/admin/submissions', query: route.query })
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div>
        <h1>Review code</h1>
        <p>Students see your feedback, your corrected version and the model solution. You promised feedback within 3 days.</p>
      </div>
    </div>

    <div class="a-tabs" role="tablist" style="margin-bottom: 14px">
      <button v-for="tab in tabs" :key="tab.id" class="a-tab" role="tab" :aria-selected="filter === tab.id" @click="filter = tab.id">
        {{ tab.label }} <span v-if="tab.id === 'PENDING' && pendingCount" class="a-count">{{ pendingCount }}</span>
      </button>
    </div>

    <section class="a-card">
      <div v-if="!result" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
      <div v-else-if="!result.items.length" class="a-empty">
        <b>{{ filter === 'PENDING' ? 'Nothing to review' : 'Nothing here' }}</b>
        {{ filter === 'PENDING' ? 'New submissions appear here and in the bell right away.' : '' }}
      </div>
      <div v-else class="a-table-wrap">
        <table class="a-table">
          <thead><tr><th>Student</th><th>Assignment</th><th>Submitted</th><th>Feedback due</th><th>Status</th></tr></thead>
          <tbody>
            <tr v-for="row in result.items" :key="row.id" class="a-clickable" @click="router.push({ path: `/admin/submissions/${row.id}`, query: route.query })">
              <td><b>{{ row.studentName }}</b><div class="a-small a-muted">attempt {{ row.attempt }}</div></td>
              <td>{{ row.assignmentTitle }}<div class="a-small a-muted">{{ row.courseTitle }} › {{ row.lessonTitle }}</div></td>
              <td class="a-muted" :title="formatDateTime(row.submittedAt)">{{ timeAgo(row.submittedAt) }}</td>
              <td :style="overdue(row) ? { color: 'var(--a-danger)', fontWeight: 650 } : {}">{{ row.status === 'PENDING' ? formatDateTime(row.feedbackDueBy) + (overdue(row) ? ' — overdue' : '') : '—' }}</td>
              <td><span class="a-badge" :class="statusClass[row.status]">{{ statusText[row.status] }}</span></td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="result && result.totalPages > 1" class="a-row a-card-pad" style="justify-content: flex-end">
        <button class="a-btn a-btn-sm" :disabled="page === 0" @click="page--">Previous</button>
        <button class="a-btn a-btn-sm" :disabled="page + 1 >= result.totalPages" @click="page++">Next</button>
      </div>
    </section>

    <AModal v-if="detail" :title="`${detail.submission.studentName} — ${detail.submission.assignmentTitle}`" width="min(1200px, 100vw)" side @close="close">
      <div class="review">
        <div class="a-stack">
          <div class="a-row">
            <span class="a-badge" :class="statusClass[detail.submission.status]">{{ statusText[detail.submission.status] }}</span>
            <span class="a-small a-muted">{{ detail.submission.courseTitle }} › {{ detail.submission.lessonTitle }} · attempt {{ detail.submission.attempt }} · {{ formatDateTime(detail.submission.submittedAt) }}</span>
          </div>
          <details class="a-card a-card-pad">
            <summary><b>The task</b></summary>
            <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
            <div class="task" v-html="md(detail.instructions)" />
          </details>
          <div>
            <p class="a-label">Student's answer</p>
            <CodeEditor :model-value="detail.code" :language="detail.language" readonly :wrap="wrap" filename="answer" min-height="120px" label="Student's answer">
              <template #actions><button class="wrap-btn" :aria-pressed="wrap" @click="wrap = !wrap">Wrap</button></template>
            </CodeEditor>
          </div>
          <p v-if="detail.studentNote" class="a-card a-card-pad" style="margin: 0"><span class="a-label">Their note</span>{{ detail.studentNote }}</p>
          <details v-if="detail.previousAttempts.length" class="a-card a-card-pad">
            <summary><b>{{ detail.previousAttempts.length }} earlier attempt(s)</b></summary>
            <div v-for="attempt in detail.previousAttempts" :key="attempt.id" class="a-stack" style="margin-top: 10px">
              <span class="a-small a-muted">{{ formatDateTime(attempt.submittedAt) }} · {{ statusText[attempt.status] }}</span>
              <p v-if="attempt.feedback" class="a-small" style="margin: 0">Your feedback: {{ attempt.feedback }}</p>
              <CodeEditor :model-value="attempt.code" :language="detail.language" readonly :wrap="wrap" filename="earlier" min-height="80px" label="Earlier attempt" />
            </div>
          </details>
        </div>

        <div class="a-stack">
          <div v-if="detail.modelSolution">
            <p class="a-label">Model solution (students see it after your review)</p>
            <CodeEditor :model-value="detail.modelSolution" :language="detail.language" readonly :wrap="wrap" filename="solution" min-height="100px" label="Model solution" />
          </div>
          <div>
            <SavedReplies v-model="feedback" />
            <label class="a-label" for="review-feedback">Your feedback — what was good, what's wrong and why</label>
            <textarea id="review-feedback" v-model="feedback" class="a-textarea" rows="7" placeholder="e.g. Good use of WHERE! But step 3 asked for newest first — you need ORDER BY created_at DESC." />
          </div>
          <div>
            <div class="a-row" style="justify-content: space-between">
              <p class="a-label" style="margin: 0">Their answer, corrected (optional)</p>
              <button type="button" class="a-btn a-btn-ghost a-btn-sm" @click="corrected = detail.code">Start from their answer</button>
            </div>
            <CodeEditor v-model="corrected" :language="detail.language" :wrap="wrap" filename="corrected" min-height="140px" label="Corrected answer" />
          </div>
        </div>
      </div>
      <template #footer>
        <span class="left a-small a-muted">{{ !feedback.trim() ? 'Write feedback first.' : pendingCount > 1 ? `${pendingCount} waiting` : '' }}</span>
        <button class="a-btn a-btn-danger" :disabled="busy || !feedback.trim()" @click="review('NEEDS_WORK')">Needs work</button>
        <button class="a-btn a-btn-ok" :disabled="busy || !feedback.trim()" @click="review('APPROVED')">✓ Approve</button>
      </template>
    </AModal>
  </div>
</template>

<style scoped>
.review { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 1fr); gap: 22px; align-items: start; }
@media (max-width: 960px) { .review { grid-template-columns: 1fr; } }
.left { margin-right: auto; align-self: center; }
.wrap-btn { margin: -4px 0; padding: 4px 8px 6px; border: 0; background: transparent; color: inherit; font: inherit; }
.wrap-btn[aria-pressed='true'] { background: var(--color-gold); color: #000; }
.task { line-height: 1.6; margin-top: 8px; }
summary { cursor: var(--cursor-pointer); }
</style>
