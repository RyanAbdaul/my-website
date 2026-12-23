<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/lib/api'
import type { FeedShort, FeedTag } from '@/lib/types'
import { formatDate, timeAgo } from '../format'
import type { AdminCourse, Page } from '../types'
import PinButton from '../components/PinButton.vue'
import { confirm, deletedToast, run } from '../ui'

type AdminComment = { id: string; shortId: string; authorName: string; authorEmail: string | null; body: string; createdAt: string }
type Form = { url: string; title: string; tags: string[]; courseId: string; publishedAt: string; draft: boolean }
type AdminShort = FeedShort & { draft: boolean }

const shorts = ref<Page<AdminShort>>()
const page = ref(0)
const query = ref('')
const courses = ref<AdminCourse[]>([])
const knownTags = ref<FeedTag[]>([])

const route = useRoute()
const editing = ref<AdminShort | 'new' | null>(null)
const form = ref<Form>(emptyForm())
const tagInput = ref('')
const busy = ref(false)

const commentsFor = ref<FeedShort | null>(null)
const comments = ref<Page<AdminComment>>()

function emptyForm(): Form {
  return { url: '', title: '', tags: [], courseId: '', publishedAt: '', draft: false }
}

/** Same rules as the backend: only YouTube links (shorts, youtu.be, watch, embed). */
function youtubeId(link: string) {
  const match = link.trim().match(/^(?:https?:\/\/)?(?:(?:www\.|m\.)?youtube\.com\/(?:shorts\/|embed\/|live\/|watch\?(?:.*&)?v=)|youtu\.be\/)([\w-]{11})(?:[?&#/].*)?$/i)
  return match?.[1] ?? null
}
const previewId = computed(() => youtubeId(form.value.url))
const urlInvalid = computed(() => form.value.url.trim().length > 0 && !previewId.value)
const suggestions = computed(() => {
  const term = tagInput.value.trim().replace(/^#/, '').toLowerCase()
  return term ? knownTags.value.filter((t) => t.tag.includes(term) && !form.value.tags.includes(t.tag)).slice(0, 6) : []
})

async function load() {
  const params = new URLSearchParams({ page: String(page.value) })
  if (query.value.trim()) params.set('q', query.value.trim())
  shorts.value = await run(() => api<Page<AdminShort>>(`/admin/feeds?${params}`))
}
async function loadTags() {
  knownTags.value = await api<FeedTag[]>('/feeds/tags').catch(() => [])
}
onMounted(async () => {
  await load()
  void loadTags()
  if (route.query.edit) {
    const wanted = await run(() => api<AdminShort>(`/admin/feeds/${String(route.query.edit)}`))
    if (wanted) openEdit(wanted)
  }
  courses.value = (await run(() => api<AdminCourse[]>('/admin/courses'))) ?? []
})
let timer: ReturnType<typeof setTimeout>
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(() => {
    page.value = 0
    void load()
  }, 250)
})

// ------------------------------------------------------------ editor

function toLocalInput(iso: string) {
  const date = new Date(iso)
  return new Date(date.getTime() - date.getTimezoneOffset() * 60000).toISOString().slice(0, 16)
}
function openNew() {
  editing.value = 'new'
  form.value = emptyForm()
  tagInput.value = ''
}
function openEdit(short: AdminShort) {
  editing.value = short
  form.value = {
    url: `https://youtube.com/shorts/${short.youtubeId}`,
    title: short.title,
    tags: [...short.tags],
    courseId: short.course?.id ?? '',
    publishedAt: toLocalInput(short.publishedAt),
    draft: short.draft,
  }
  tagInput.value = ''
}
function addTag(name = tagInput.value) {
  const clean = name.replace(/,/g, '').replace(/^#+/, '').trim().toLowerCase().replace(/\s+/g, '-')
  if (clean && !form.value.tags.includes(clean)) form.value.tags.push(clean)
  tagInput.value = ''
}
function onTagKey(event: KeyboardEvent) {
  if (event.key === 'Enter' || event.key === ',') {
    event.preventDefault()
    addTag()
  } else if (event.key === 'Backspace' && !tagInput.value) form.value.tags.pop()
}

async function save() {
  addTag()
  const existing = editing.value !== 'new' ? editing.value : null
  const body = {
    url: form.value.url.trim(),
    title: form.value.title.trim(),
    tags: form.value.tags,
    courseId: form.value.courseId || null,
    publishedAt: form.value.publishedAt ? new Date(form.value.publishedAt).toISOString() : null,
    draft: form.value.draft,
  }
  busy.value = true
  const saved = await run(
    () => api<FeedShort>(existing ? `/admin/feeds/${existing.id}` : '/admin/feeds', { method: existing ? 'PUT' : 'POST', body: JSON.stringify(body) }),
    form.value.draft ? 'Draft saved.' : existing ? 'Short updated.' : 'Short added to the feed.',
  )
  busy.value = false
  if (!saved) return
  editing.value = null
  await Promise.all([load(), loadTags()])
}
async function remove(short: FeedShort) {
  const ok = await confirm({
    title: `Delete “${short.title}”?`,
    message: `It leaves the feed along with its ${short.commentCount} comment(s). You can bring it back from the trash for 30 days. The YouTube video itself is not touched.`,
    confirmLabel: 'Delete short',
    danger: true,
  })
  if (!ok) return
  if (await run(() => api(`/admin/feeds/${short.id}`, { method: 'DELETE' }).then(() => true))) deletedToast('Short deleted.', 'short', short.id, load)
  if (commentsFor.value?.id === short.id) commentsFor.value = null
  if (editing.value !== 'new' && editing.value?.id === short.id) editing.value = null
  await Promise.all([load(), loadTags()])
}

// ------------------------------------------------------------ comments

async function openComments(short: FeedShort, pageNumber = 0) {
  commentsFor.value = short
  if (pageNumber === 0) comments.value = undefined
  comments.value = await run(() => api<Page<AdminComment>>(`/admin/feeds/${short.id}/comments?page=${pageNumber}`))
}
async function deleteComment(comment: AdminComment) {
  if (!(await confirm({ title: 'Delete this comment?', message: `“${comment.body.slice(0, 140)}” — ${comment.authorName}`, confirmLabel: 'Delete', danger: true }))) return
  const done = await run(() => api(`/admin/feeds/comments/${comment.id}`, { method: 'DELETE' }).then(() => true), 'Comment deleted.')
  if (!done || !commentsFor.value) return
  await openComments(commentsFor.value, comments.value?.page ?? 0)
  await load()
}

const thumb = (id: string) => `https://i.ytimg.com/vi/${id}/hqdefault.jpg`
</script>

<template>
  <div class="a-page">
    <div class="a-page-head">
      <div><h1>Feeds</h1><p>Your YouTube Shorts, shown newest first in the public Feeds tab.</p></div>
      <div class="a-row">
        <input v-model="query" class="a-input" type="search" placeholder="Filter by title…" style="width: 220px" />
        <button class="a-btn a-btn-primary" @click="openNew">+ Add short</button>
        <a href="/feeds" target="_blank" rel="noopener" class="a-btn">View feed ↗</a>
      </div>
    </div>

    <section v-if="editing" class="a-card a-card-pad editor">
      <div class="preview">
        <img v-if="previewId" :src="thumb(previewId)" alt="" />
        <span v-else class="a-small a-muted">Preview appears when the link is valid</span>
      </div>
      <form class="a-stack" @submit.prevent="save">
        <h2>{{ editing === 'new' ? 'Add a short' : 'Edit short' }}</h2>
        <div class="a-field">
          <label class="a-label" for="short-url">YouTube Shorts link</label>
          <input id="short-url" v-model="form.url" class="a-input" placeholder="https://youtube.com/shorts/…  or  https://youtu.be/…" autocomplete="off" required />
          <p v-if="urlInvalid" class="a-hint" style="color: var(--a-danger)">Only YouTube links are accepted (youtube.com/shorts/ID or youtu.be/ID).</p>
        </div>
        <div class="a-field">
          <label class="a-label" for="short-title">Title</label>
          <input id="short-title" v-model="form.title" class="a-input" maxlength="255" required />
        </div>
        <div class="a-field">
          <span class="a-label">Tags</span>
          <div class="tags a-input" @click="($refs.tagField as HTMLInputElement)?.focus()">
            <span v-for="(tag, i) in form.tags" :key="tag" class="a-badge a-badge-accent">#{{ tag }}<button type="button" class="x" :aria-label="`Remove ${tag}`" @click.stop="form.tags.splice(i, 1)">×</button></span>
            <input ref="tagField" v-model="tagInput" placeholder="Add tags… (Enter)" @keydown="onTagKey" @blur="addTag()" />
          </div>
          <div v-if="suggestions.length" class="a-row" style="margin-top: 6px">
            <button v-for="tag in suggestions" :key="tag.tag" type="button" class="a-btn a-btn-sm" @mousedown.prevent="addTag(tag.tag)">#{{ tag.tag }} <span class="a-muted">{{ tag.count }}</span></button>
          </div>
        </div>
        <div class="a-grid-2">
          <div class="a-field">
            <label class="a-label" for="short-course">Course to promote (empty: picked from the tags)</label>
            <select id="short-course" v-model="form.courseId" class="a-select">
              <option value="">— None —</option>
              <option v-for="course in courses" :key="course.id" :value="course.id">{{ course.title }}<template v-if="course.status !== 'ACTIVE'"> ({{ course.status.toLowerCase() }})</template></option>
            </select>
          </div>
          <div class="a-field" style="margin-top: 0">
            <label class="a-label" for="short-date">Published (optional)</label>
            <input id="short-date" v-model="form.publishedAt" class="a-input" type="datetime-local" />
            <p class="a-hint">Orders the feed. Leave empty for “now”.</p>
          </div>
        </div>
        <label class="a-check"><input v-model="form.draft" type="checkbox" />Draft: not in the feed yet</label>
        <div class="a-row">
          <button class="a-btn a-btn-primary" :disabled="busy || !previewId || !form.title.trim()">{{ form.draft ? 'Save draft' : editing === 'new' || editing.draft ? 'Add to feed' : 'Save changes' }}</button>
          <PinButton v-if="editing !== 'new' && !editing.draft" :key="editing.id" kind="SHORT" :target-id="editing.id" where="the Feeds tab" />
          <button type="button" class="a-btn a-btn-ghost" @click="editing = null">Cancel</button>
        </div>
      </form>
    </section>

    <section class="a-card">
      <div v-if="!shorts" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
      <div v-else-if="!shorts.items.length" class="a-empty"><b>No shorts yet</b>Paste a YouTube Shorts link with “+ Add short”.</div>
      <div v-else class="a-table-wrap">
        <table class="a-table">
          <thead><tr><th /><th>Title</th><th>Tags</th><th>Course</th><th>Published</th><th>Comments</th><th /></tr></thead>
          <tbody>
            <tr v-for="short in shorts.items" :key="short.id" class="a-clickable" @click="openEdit(short)">
              <td style="width: 54px"><img class="thumb" :src="thumb(short.youtubeId)" alt="" loading="lazy" /></td>
              <td><b>{{ short.title }}</b><div class="a-small a-muted a-mono">{{ short.youtubeId }} <span v-if="short.draft" class="a-badge a-badge-warn">Draft</span></div></td>
              <td><span v-for="tag in short.tags" :key="tag" class="a-badge" style="margin: 2px">#{{ tag }}</span></td>
              <td class="a-muted">{{ short.course?.title ?? '—' }}</td>
              <td class="a-muted">{{ formatDate(short.publishedAt) }}</td>
              <td><button class="a-btn a-btn-sm" @click.stop="openComments(short)">{{ short.commentCount }} 💬</button></td>
              <td style="text-align: right; white-space: nowrap">
                <a :href="`/feeds/${short.id}`" target="_blank" rel="noopener" class="a-btn a-btn-ghost a-btn-sm" @click.stop>Open ↗</a>
                <button class="a-btn a-btn-ghost a-btn-sm" @click.stop="remove(short)">Delete</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-if="shorts && shorts.totalPages > 1" class="a-row a-card-pad">
        <button class="a-btn a-btn-sm" :disabled="page === 0" @click="page--, load()">← Newer</button>
        <span class="a-small a-muted">Page {{ page + 1 }} of {{ shorts.totalPages }}</span>
        <button class="a-btn a-btn-sm" :disabled="page + 1 >= shorts.totalPages" @click="page++, load()">Older →</button>
      </div>
    </section>

    <section v-if="commentsFor" class="a-card" style="margin-top: 14px">
      <div class="a-card-head">
        <h2>Comments on “{{ commentsFor.title }}”</h2>
        <button class="a-btn a-btn-ghost a-btn-sm" @click="commentsFor = null">Close</button>
      </div>
      <div v-if="!comments" class="a-card-pad"><div class="a-skeleton" style="height: 60px" /></div>
      <div v-else-if="!comments.items.length" class="a-empty"><b>No comments</b>Nobody has commented on this short yet.</div>
      <table v-else class="a-table">
        <thead><tr><th>Student</th><th>Comment</th><th>When</th><th /></tr></thead>
        <tbody>
          <tr v-for="comment in comments.items" :key="comment.id">
            <td><b>{{ comment.authorName }}</b><div class="a-small a-muted">{{ comment.authorEmail }}</div></td>
            <td class="comment">{{ comment.body }}</td>
            <td class="a-muted a-small" style="white-space: nowrap">{{ timeAgo(comment.createdAt) }}</td>
            <td style="text-align: right"><button class="a-btn a-btn-danger a-btn-sm" @click="deleteComment(comment)">Delete</button></td>
          </tr>
        </tbody>
      </table>
      <div v-if="comments && comments.totalPages > 1" class="a-row a-card-pad">
        <button class="a-btn a-btn-sm" :disabled="comments.page === 0" @click="openComments(commentsFor, comments.page - 1)">← Newer</button>
        <span class="a-small a-muted">Page {{ comments.page + 1 }} of {{ comments.totalPages }}</span>
        <button class="a-btn a-btn-sm" :disabled="comments.page + 1 >= comments.totalPages" @click="openComments(commentsFor, comments.page + 1)">Older →</button>
      </div>
    </section>
  </div>
</template>

<style scoped>
.editor { display: grid; grid-template-columns: 180px minmax(0, 1fr); gap: 18px; margin-bottom: 14px; align-items: start; }
@media (max-width: 760px) { .editor { grid-template-columns: 1fr; } .preview { max-width: 180px; } }
.preview { aspect-ratio: 9 / 16; overflow: hidden; background: var(--a-raised); border: 1px solid var(--a-border); display: grid; place-items: center; text-align: center; padding: 0; }
.preview span { padding: 12px; }
.preview img { width: 100%; height: 100%; object-fit: cover; }
.tags { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; cursor: text; }
.tags input { flex: 1; min-width: 120px; border: 0; background: transparent; color: inherit; outline: none; }
.x { border: 0; background: none; color: inherit; cursor: var(--cursor-pointer); padding: 0 0 0 4px; }
.thumb { width: 40px; height: 54px; object-fit: cover; display: block; }
.comment { white-space: pre-wrap; overflow-wrap: anywhere; max-width: 520px; }
</style>
