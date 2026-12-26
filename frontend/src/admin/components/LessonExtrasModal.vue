<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { downloadWithAuth, fileSize } from '@/lib/download'
import CodeEditor from '@/components/site/CodeEditor.vue'
import AModal from './AModal.vue'
import type { AdminAssignment, AdminLessonExtras } from '../types'
import { confirm, run, toast } from '../ui'

/** Resources and assignments of one video. */
const props = defineProps<{ lessonId: string; lessonTitle: string; startTab?: 'resources' | 'assignments' }>()
const emit = defineEmits<{ close: []; changed: [] }>()

const languages = ['java', 'python', 'sql', 'javascript', 'typescript', 'html', 'css', 'text']
const extras = ref<AdminLessonExtras>()
const tab = ref<'resources' | 'assignments'>(props.startTab ?? 'resources')
const busy = ref(false)

const link = ref({ title: '', url: '' })
const fileTitle = ref('')
const fileInput = ref<HTMLInputElement>()

type Draft = { id: string | null; title: string; instructions: string; language: string; starterCode: string; solution: string; solutionExplanation: string }
const editing = ref<Draft | null>(null)

onMounted(async () => {
  extras.value = await run(() => api<AdminLessonExtras>(`/admin/lessons/${props.lessonId}/extras`))
})

async function change(action: () => Promise<AdminLessonExtras>, success: string) {
  busy.value = true
  const result = await run(action, success)
  busy.value = false
  if (result) {
    extras.value = result
    emit('changed')
  }
  return result
}

const addLink = () =>
  change(() => api(`/admin/lessons/${props.lessonId}/resources`, { method: 'POST', body: JSON.stringify(link.value) }), 'Link added.').then(
    (r) => r && (link.value = { title: '', url: '' }),
  )

async function addFile(event: Event) {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  if (file.size > 20 * 1024 * 1024) return void toast('Files must be 20 MB or smaller.', 'error')
  const form = new FormData()
  form.append('file', file)
  if (fileTitle.value.trim()) form.append('title', fileTitle.value.trim())
  await change(() => api(`/admin/lessons/${props.lessonId}/resources/file`, { method: 'POST', body: form }), 'File uploaded.')
  fileTitle.value = ''
  if (fileInput.value) fileInput.value.value = ''
}

async function removeResource(id: string, title: string) {
  if (await confirm({ title: `Remove “${title}”?`, confirmLabel: 'Remove', danger: true })) {
    await change(() => api(`/admin/resources/${id}`, { method: 'DELETE' }), 'Removed.')
  }
}

function newAssignment() {
  editing.value = {
    id: null,
    title: '',
    instructions: 'Write a program that:\n\n1. …\n2. …\n3. …\n\n**Example**\n\n```\nInput: …\nOutput: …\n```',
    language: 'java',
    starterCode: '',
    solution: '',
    solutionExplanation: '',
  }
}
function edit(a: AdminAssignment) {
  editing.value = {
    id: a.id,
    title: a.title,
    instructions: a.instructions,
    language: a.language,
    starterCode: a.starterCode ?? '',
    solution: a.solution ?? '',
    solutionExplanation: a.solutionExplanation ?? '',
  }
}
async function saveAssignment() {
  const draft = editing.value
  if (!draft) return
  const body = JSON.stringify({ ...draft, id: undefined })
  const path = draft.id ? `/admin/assignments/${draft.id}` : `/admin/lessons/${props.lessonId}/assignments`
  if (await change(() => api(path, { method: draft.id ? 'PUT' : 'POST', body }), 'Assignment saved.')) editing.value = null
}
async function removeAssignment(a: AdminAssignment) {
  const ok = await confirm({
    title: `Delete “${a.title}”?`,
    message: a.submissions ? `Its ${a.submissions} student submission(s) are deleted too.` : undefined,
    confirmLabel: 'Delete assignment',
    danger: true,
  })
  if (ok) await change(() => api(`/admin/assignments/${a.id}`, { method: 'DELETE' }), 'Assignment deleted.')
}
</script>

<template>
  <AModal :title="`Extras — ${lessonTitle}`" width="min(900px, 100vw)" side @close="emit('close')">
    <div class="a-tabs" role="tablist" style="margin-bottom: 16px">
      <button class="a-tab" role="tab" :aria-selected="tab === 'resources'" @click="tab = 'resources'">📎 Resources <span class="a-muted">{{ extras?.resources.length ?? 0 }}</span></button>
      <button class="a-tab" role="tab" :aria-selected="tab === 'assignments'" @click="tab = 'assignments'">📝 Assignments <span class="a-muted">{{ extras?.assignments.length ?? 0 }}</span></button>
    </div>

    <div v-if="!extras" class="a-skeleton" style="height: 200px" />

    <!-- Resources -->
    <div v-else-if="tab === 'resources'" class="a-stack">
      <div v-if="!extras.resources.length" class="a-empty" style="padding: 20px"><b>No resources yet</b>Add slides, code, cheat sheets or useful links for this video.</div>
      <div v-for="item in extras.resources" :key="item.id" class="line a-card">
        <span class="kind">{{ item.url ? '↗' : '⤓' }}</span>
        <div style="flex: 1; min-width: 0">
          <b>{{ item.title }}</b>
          <div class="a-small a-muted ellipsis">{{ item.url ?? `${item.fileName} · ${fileSize(item.fileSize)}` }}</div>
        </div>
        <a v-if="item.url" :href="item.url" target="_blank" rel="noopener" class="a-btn a-btn-ghost a-btn-sm">Open</a>
        <button v-else class="a-btn a-btn-ghost a-btn-sm" @click="downloadWithAuth(item.downloadUrl!, item.fileName!)">Download</button>
        <button class="a-btn a-btn-ghost a-btn-sm" @click="removeResource(item.id, item.title)">Remove</button>
      </div>

      <div class="a-card a-card-pad a-stack">
        <h3>Upload a file</h3>
        <div class="a-row">
          <label class="a-label" for="res-file-title" style="margin: 0">Title (optional)</label>
          <input id="res-file-title" v-model="fileTitle" class="a-input" style="flex: 1; min-width: 200px" placeholder="e.g. Lesson slides" />
          <label class="a-btn a-btn-primary">Choose file…<input ref="fileInput" type="file" hidden @change="addFile" /></label>
        </div>
        <p class="a-hint" style="margin: 0">PDF, ZIP, images, text or code files, up to 20 MB. Only students with access can download them.</p>
      </div>

      <form class="a-card a-card-pad a-stack" @submit.prevent="addLink">
        <h3>Add a link</h3>
        <div class="a-row">
          <label class="s-sr-only" for="res-link-title">Link title</label>
          <input id="res-link-title" v-model="link.title" class="a-input" style="flex: 1; min-width: 160px" placeholder="Title, e.g. Official docs" required />
          <label class="s-sr-only" for="res-link-url">Link</label>
          <input id="res-link-url" v-model="link.url" class="a-input" style="flex: 2; min-width: 220px" type="url" placeholder="https://…" required />
          <button class="a-btn" :disabled="busy">Add link</button>
        </div>
      </form>
    </div>

    <!-- Assignments -->
    <div v-else class="a-stack">
      <template v-if="!editing">
        <div v-if="!extras.assignments.length" class="a-empty" style="padding: 20px"><b>No assignments yet</b>Give students a task to practise what this video teaches.</div>
        <div v-for="a in extras.assignments" :key="a.id" class="line a-card">
          <span class="kind">📝</span>
          <div style="flex: 1; min-width: 0">
            <b>{{ a.title }}</b>
            <div class="a-small a-muted">{{ a.language.toUpperCase() }} · {{ a.submissions }} submission{{ a.submissions === 1 ? '' : 's' }}<template v-if="a.pendingSubmissions"> · <span style="color: var(--a-warn)">{{ a.pendingSubmissions }} to review</span></template></div>
          </div>
          <RouterLink v-if="a.pendingSubmissions" to="/admin/submissions" class="a-btn a-btn-sm">Review</RouterLink>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="edit(a)">Edit</button>
          <button class="a-btn a-btn-ghost a-btn-sm" @click="removeAssignment(a)">Delete</button>
        </div>
        <button class="a-btn a-btn-primary" @click="newAssignment">+ New assignment</button>
      </template>

      <form v-else class="a-stack" @submit.prevent="saveAssignment">
        <div class="a-row" style="align-items: flex-start">
          <div style="flex: 1; min-width: 220px"><label class="a-label" for="as-title">Title</label><input id="as-title" v-model="editing.title" class="a-input" required maxlength="255" placeholder="e.g. [Easy] Find the active users" /><p class="a-hint">Start with [Easy], [Medium] or [Hard]. It decides which monster students fight.</p></div>
          <div><label class="a-label" for="as-lang">Language</label>
            <select id="as-lang" v-model="editing.language" class="a-select">
              <option v-for="l in languages" :key="l" :value="l">{{ l === 'sql' ? 'SQL' : l[0]!.toUpperCase() + l.slice(1) }}</option>
            </select></div>
        </div>
        <div>
          <label class="a-label" for="as-instructions">Task — what should the student do? (Markdown: numbered steps work well)</label>
          <textarea id="as-instructions" v-model="editing.instructions" class="a-textarea" rows="7" required />
        </div>
        <div>
          <p class="a-label">Starter code (optional) — what the student's editor starts with</p>
          <CodeEditor v-model="editing.starterCode" :language="editing.language" filename="starter" min-height="120px" label="Starter code" />
        </div>
        <div>
          <p class="a-label">Model solution — shown to the student only after you review their answer</p>
          <CodeEditor v-model="editing.solution" :language="editing.language" filename="solution" min-height="140px" label="Model solution" />
        </div>
        <div>
          <label class="a-label" for="as-explain">Why this is the right solution (optional)</label>
          <textarea id="as-explain" v-model="editing.solutionExplanation" class="a-textarea" rows="4" placeholder="Explain the key idea, common mistakes…" />
        </div>
        <div class="a-row">
          <button class="a-btn a-btn-primary" :disabled="busy">Save assignment</button>
          <button type="button" class="a-btn" @click="editing = null">Cancel</button>
        </div>
      </form>
    </div>
  </AModal>
</template>

<style scoped>
.line { display: flex; align-items: center; gap: 10px; padding: 10px 14px; }
.kind { display: grid; place-items: center; width: 32px; height: 32px; background: color-mix(in srgb, var(--color-primary) 18%, transparent); color: var(--color-accent); flex: none; }
.ellipsis { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
