<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { api } from '@/lib/api'
import BossSprite from '@/components/pixel/BossSprite.vue'
import { bossOf } from '@/lib/bosses'
import AModal from '../components/AModal.vue'
import SavedReplies from '../components/SavedReplies.vue'
import { formatDateTime, timeAgo } from '../format'
import { pendingProjects, refreshPending, submissionsVersion } from '../notifications'
import type { Page, ProjectDetail, ProjectRow, SubmissionStatus } from '../types'
import { run } from '../ui'

/** Projects that students sent to beat the boss of a course. Approving one is the last blow. */
type Filter = SubmissionStatus | 'ALL'
const tabs: { id: Filter; label: string }[] = [{ id: 'PENDING', label: 'To review' }, { id: 'NEEDS_WORK', label: 'Needs work' }, { id: 'APPROVED', label: 'Boss beaten' }, { id: 'ALL', label: 'All' }]
const statusText: Record<SubmissionStatus, string> = { PENDING: 'Waiting', APPROVED: 'Boss beaten', NEEDS_WORK: 'Needs work' }
const statusClass: Record<SubmissionStatus, string> = { PENDING: 'a-badge-warn', APPROVED: 'a-badge-ok', NEEDS_WORK: 'a-badge-danger' }
const route = useRoute()
const router = useRouter()
const filter = ref<Filter>((route.query.status as Filter) || 'PENDING')
const page = ref(0)
const result = ref<Page<ProjectRow>>()
const detail = ref<ProjectDetail>()
const feedback = ref('')
const busy = ref(false)
const selectedId = computed(() => route.params.submissionId as string | undefined)
const md = (text: string) => DOMPurify.sanitize(marked.parse(text, { async: false }) as string)
const overdue = (row: ProjectRow) => row.status === 'PENDING' && new Date(row.feedbackDueBy).getTime() < Date.now()

async function load() {
  const params = new URLSearchParams({ page: String(page.value), size: '20' })
  if (filter.value !== 'ALL') params.set('status', filter.value)
  result.value = (await run(() => api<Page<ProjectRow>>(`/admin/project-submissions?${params}`))) ?? result.value
}
async function open() {
  detail.value = selectedId.value ? await run(() => api<ProjectDetail>(`/admin/project-submissions/${selectedId.value}`)) : undefined
  feedback.value = detail.value?.feedback ?? ''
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
const close = () => router.push({ path: '/admin/projects-to-review', query: route.query })

async function review(status: 'APPROVED' | 'NEEDS_WORK') {
  busy.value = true
  const updated = await run(() => api<ProjectDetail>(`/admin/project-submissions/${detail.value!.submission.id}/review`, { method: 'POST', body: JSON.stringify({ status, feedback: feedback.value }) }),
    status === 'APPROVED' ? 'Approved. The boss falls the next time the student looks.' : 'Sent back with your feedback.')
  busy.value = false
  if (!updated) return
  void refreshPending()
  await load()
  void close()
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head"><div><h1>Review projects</h1><p>The project at the end of a course. When you approve one, the student sees the boss fall. You promised feedback within 3 days.</p></div></div>
    <div class="a-tabs" role="tablist" style="margin-bottom: 14px">
      <button v-for="tab in tabs" :key="tab.id" class="a-tab" role="tab" :aria-selected="filter === tab.id" @click="filter = tab.id">{{ tab.label }} <span v-if="tab.id === 'PENDING' && pendingProjects" class="a-count">{{ pendingProjects }}</span></button>
    </div>
    <section class="a-card">
      <div v-if="!result" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
      <div v-else-if="!result.items.length" class="a-empty"><b>{{ filter === 'PENDING' ? 'Nothing to review' : 'Nothing here' }}</b>{{ filter === 'PENDING' ? 'New projects appear here and in the bell right away.' : '' }}</div>
      <div v-else class="a-table-wrap">
        <table class="a-table">
          <thead><tr><th>Student</th><th>Project</th><th>Sent</th><th>Feedback due</th><th>Status</th></tr></thead>
          <tbody>
            <tr v-for="row in result.items" :key="row.id" class="a-clickable" @click="router.push({ path: `/admin/projects-to-review/${row.id}`, query: route.query })">
              <td><b>{{ row.studentName }}</b><div class="a-small a-muted">attempt {{ row.attempt }}</div></td>
              <td><span dir="auto">{{ row.projectTitle }}</span><div class="a-small a-muted">{{ row.courseTitle }}</div></td>
              <td class="a-muted" :title="formatDateTime(row.submittedAt)">{{ timeAgo(row.submittedAt) }}</td>
              <td :style="overdue(row) ? { color: 'var(--a-danger)', fontWeight: 650 } : {}">{{ row.status === 'PENDING' ? formatDateTime(row.feedbackDueBy) + (overdue(row) ? ', overdue' : '') : '' }}</td>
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

    <AModal v-if="detail" :title="`${detail.submission.studentName}: ${detail.submission.projectTitle}`" width="min(760px, 100vw)" side @close="close">
      <div class="a-stack">
        <div class="a-row fight">
          <BossSprite :boss="bossOf(detail.submission.boss, detail.submission.courseId).id" :scale="1.5" />
          <div><b>{{ bossOf(detail.submission.boss, detail.submission.courseId).name }}</b><p class="a-small a-muted">{{ detail.submission.courseTitle }} · attempt {{ detail.submission.attempt }} · {{ formatDateTime(detail.submission.submittedAt) }}</p><span class="a-badge" :class="statusClass[detail.submission.status]">{{ statusText[detail.submission.status] }}</span></div>
        </div>
        <div class="a-row"><a :href="detail.repoUrl" target="_blank" rel="noopener noreferrer" class="a-btn a-btn-primary">Open the code ↗</a><a v-if="detail.liveUrl" :href="detail.liveUrl" target="_blank" rel="noopener noreferrer" class="a-btn">Open the running project ↗</a></div>
        <p class="a-small a-muted link">{{ detail.repoUrl }}<template v-if="detail.liveUrl"><br />{{ detail.liveUrl }}</template></p>
        <p v-if="detail.studentNote" class="a-card a-card-pad" style="margin: 0"><span class="a-label">Their note</span><span dir="auto">{{ detail.studentNote }}</span></p>
        <details class="a-card a-card-pad">
          <summary><b>The task</b></summary>
          <!-- eslint-disable-next-line vue/no-v-html -- sanitized -->
          <div class="task" dir="auto" v-html="md(detail.instructions)" />
        </details>
        <details v-if="detail.previousAttempts.length" class="a-card a-card-pad">
          <summary><b>{{ detail.previousAttempts.length }} other attempt(s)</b></summary>
          <div v-for="attempt in detail.previousAttempts" :key="attempt.id" style="margin-top: 12px">
            <span class="a-small a-muted">{{ formatDateTime(attempt.submittedAt) }} · {{ statusText[attempt.status] }}</span>
            <p class="a-small link"><a :href="attempt.repoUrl" target="_blank" rel="noopener noreferrer">{{ attempt.repoUrl }}</a></p>
            <p v-if="attempt.feedback" class="a-small" style="margin: 0">Your feedback: {{ attempt.feedback }}</p>
          </div>
        </details>
        <div>
          <SavedReplies v-model="feedback" />
          <label class="a-label" for="project-feedback">Your feedback: what was good, what to fix and why</label>
          <textarea id="project-feedback" v-model="feedback" class="a-textarea" rows="7" dir="auto" />
        </div>
      </div>
      <template #footer>
        <span class="left a-small a-muted">{{ feedback.trim() ? '' : 'Write feedback first.' }}</span>
        <button class="a-btn a-btn-danger" :disabled="busy || !feedback.trim()" @click="review('NEEDS_WORK')">Needs work</button>
        <button class="a-btn a-btn-ok" :disabled="busy || !feedback.trim()" @click="review('APPROVED')">✓ Approve, beat the boss</button>
      </template>
    </AModal>
  </div>
</template>

<style scoped>
.fight { flex-wrap: nowrap; padding: 12px; background: #24154a; }
.fight p { margin: 4px 0 8px; }
.link { margin: 0; overflow-wrap: anywhere; }
.left { margin-right: auto; align-self: center; }
.task { line-height: 1.6; margin-top: 8px; }
summary { cursor: var(--cursor-pointer); }
</style>
