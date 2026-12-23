<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { api } from '@/lib/api'
import { formatDate } from '../format'
import PinButton from '../components/PinButton.vue'
import type { AdminCourse, Article, LinkedInPublication, Tag } from '../types'
import { confirm, deletedToast, run } from '../ui'

const route = useRoute()
const router = useRouter()
const articles = ref<Article[]>()
const tags = ref<Tag[]>([])
const query = ref('')
const form = ref({ title: '', content: '', tags: [] as string[], videoUrl: '', courseId: '' })
/** The article as it was last saved; undefined for a new one. */
const saved = ref<Article>()
const courses = ref<AdminCourse[]>([])
const tagInput = ref('')
const preview = ref(false)
const busy = ref(false)
const linkedIn = ref<LinkedInPublication>()

const articleId = computed(() => route.params.articleId as string | undefined)
const editing = computed(() => route.name === 'admin-article-new' || !!articleId.value)
const visible = computed(() => (articles.value ?? []).filter((a) => a.title.toLowerCase().includes(query.value.toLowerCase())))
const rendered = computed(() => DOMPurify.sanitize(marked.parse(form.value.content || '', { async: false }) as string))
const suggestions = computed(() => {
  const term = tagInput.value.trim().toLowerCase()
  return term ? tags.value.filter((t) => t.name.toLowerCase().includes(term) && !form.value.tags.includes(t.name)).slice(0, 6) : []
})

async function load() {
  articles.value = (await run(() => api<Article[]>('/admin/articles'))) ?? []
}
async function openEditor() {
  preview.value = false
  linkedIn.value = undefined
  const existing = articleId.value ? articles.value?.find((a) => a.id === articleId.value) ?? (await run(() => api<Article>(`/articles/${articleId.value}`))) : undefined
  saved.value = existing
  form.value = existing
    ? { title: existing.title, content: existing.content, tags: [...existing.tags], videoUrl: existing.youtubeId ? `https://youtu.be/${existing.youtubeId}` : '', courseId: existing.courseId ?? '' }
    : { title: '', content: '', tags: [], videoUrl: '', courseId: '' }
  if (existing && !existing.draft) linkedIn.value = await api<LinkedInPublication>(`/linkedin/articles/${existing.id}`).catch(() => undefined)
}
onMounted(async () => {
  await load()
  tags.value = await api<Tag[]>('/tags').catch(() => [])
  courses.value = await api<AdminCourse[]>('/admin/courses').catch(() => [])
  if (editing.value) await openEditor()
})
watch(() => route.fullPath, () => editing.value && openEditor())

function addTag(name = tagInput.value) {
  const clean = name.replace(/,/g, '').trim()
  if (clean && !form.value.tags.some((t) => t.toLowerCase() === clean.toLowerCase())) form.value.tags.push(clean)
  tagInput.value = ''
}
function onTagKey(event: KeyboardEvent) {
  if (event.key === 'Enter' || event.key === ',') {
    event.preventDefault()
    addTag()
  } else if (event.key === 'Backspace' && !tagInput.value) form.value.tags.pop()
}

const publicPath = (article: Article) => `${article.youtubeId ? '/videos' : '/articles'}/${article.id}`

/** `draft`: keep it to yourself. The first time it is published, it is also shared on LinkedIn. */
async function save(draft: boolean) {
  busy.value = true
  const wasPublic = saved.value && !saved.value.draft
  const result = await run(
    () => api<Article>(articleId.value ? `/admin/articles/${articleId.value}` : '/admin/articles', { method: articleId.value ? 'PUT' : 'POST', body: JSON.stringify({ ...form.value, videoUrl: form.value.videoUrl.trim() || null, courseId: form.value.courseId || null, draft }) }),
    draft ? (wasPublic ? 'Taken off the site. It is a draft again.' : 'Draft saved.') : wasPublic ? 'Changes are live.' : 'Published. It is shared on LinkedIn if connected.',
  )
  busy.value = false
  if (!result) return
  saved.value = result
  await load()
  if (articleId.value) await openEditor()
  else void router.push(`/admin/articles/${result.id}`)
}
async function remove(article: Article) {
  if (!(await confirm({ title: `Delete “${article.title}”?`, message: 'You can bring it back from the trash for 30 days.', confirmLabel: 'Delete article', danger: true }))) return
  if (await run(() => api(`/admin/articles/${article.id}`, { method: 'DELETE' }).then(() => true))) deletedToast('Article deleted.', 'article', article.id, load)
  await load()
  if (articleId.value === article.id) void router.push('/admin/articles')
}
async function shareOnLinkedIn() {
  if (!articleId.value) return
  linkedIn.value = await run(() => api<LinkedInPublication>(`/linkedin/articles/${articleId.value}/publish`, { method: 'POST' }), 'Sent to LinkedIn.')
}
</script>

<template>
  <div class="a-page">
    <template v-if="!editing">
      <div class="a-page-head">
        <div><h1>Articles</h1><p>Articles and video reflections, written in Markdown. Publishing shares them on LinkedIn when it's connected.</p></div>
        <div class="a-row">
          <input v-model="query" class="a-input" type="search" placeholder="Filter…" style="width: 220px" />
          <RouterLink to="/admin/articles/new" class="a-btn a-btn-primary">+ New article</RouterLink>
        </div>
      </div>
      <section class="a-card">
        <div v-if="!articles" class="a-card-pad"><div class="a-skeleton" style="height: 120px" /></div>
        <div v-else-if="!visible.length" class="a-empty"><b>No articles</b>Write your first one.</div>
        <table v-else class="a-table">
          <thead><tr><th>Title</th><th>Tags</th><th>Published</th><th /></tr></thead>
          <tbody>
            <tr v-for="article in visible" :key="article.id" class="a-clickable" @click="router.push(`/admin/articles/${article.id}`)">
              <td><b dir="auto">{{ article.title }}</b><div class="a-small a-muted">{{ article.youtubeId ? 'Video reflection' : 'Article' }}</div></td>
              <td><span v-for="tag in article.tags" :key="tag" class="a-badge" style="margin: 2px">{{ tag }}</span></td>
              <td class="a-muted"><span v-if="article.draft" class="a-badge a-badge-warn">Draft</span><template v-else>{{ formatDate(article.createTime) }}</template></td>
              <td style="text-align: right"><button class="a-btn a-btn-ghost a-btn-sm" @click.stop="remove(article)">Delete</button></td>
            </tr>
          </tbody>
        </table>
      </section>
    </template>

    <template v-else>
      <RouterLink to="/admin/articles" class="a-small a-muted">← All articles</RouterLink>
      <div class="a-page-head" style="margin-top: 8px">
        <h1>{{ articleId ? 'Edit' : 'New' }} {{ form.videoUrl ? 'reflection' : 'article' }} <span v-if="saved?.draft" class="a-badge a-badge-warn" style="vertical-align: middle">Draft</span></h1>
        <div class="a-row">
          <template v-if="saved && articleId">
            <PinButton v-if="!saved.draft" :key="saved.id" kind="ARTICLE" :target-id="saved.id" :where="saved.youtubeId ? 'the Videos page' : 'the Articles page'" />
            <a v-if="!saved.draft" :href="publicPath(saved)" target="_blank" rel="noopener" class="a-btn">View ↗</a>
          </template>
          <button class="a-btn" :disabled="busy || !form.title.trim() || !form.content.trim()" @click="save(true)">{{ saved && articleId && !saved.draft ? 'Unpublish' : 'Save draft' }}</button>
          <button class="a-btn a-btn-primary" :disabled="busy || !form.title.trim() || !form.content.trim()" @click="save(false)">{{ saved && articleId && !saved.draft ? 'Save changes' : 'Publish' }}</button>
        </div>
      </div>
      <div class="editor">
        <div class="a-card a-card-pad">
          <input v-model="form.title" class="a-input title" placeholder="Title" />
          <div class="tags a-input" @click="($refs.tagField as HTMLInputElement)?.focus()">
            <span v-for="(tag, i) in form.tags" :key="tag" class="a-badge a-badge-accent">{{ tag }}<button class="x" :aria-label="`Remove ${tag}`" @click.stop="form.tags.splice(i, 1)">×</button></span>
            <input ref="tagField" v-model="tagInput" placeholder="Add tags…" @keydown="onTagKey" @blur="addTag()" />
          </div>
          <div v-if="suggestions.length" class="a-row" style="margin-top: 6px">
            <button v-for="tag in suggestions" :key="tag.id" class="a-btn a-btn-sm" @mousedown.prevent="addTag(tag.name)">{{ tag.name }}</button>
          </div>
          <div class="a-grid-2 a-field">
            <div>
              <label class="a-label" for="article-video">YouTube video (makes it a video reflection)</label>
              <input id="article-video" v-model="form.videoUrl" class="a-input" type="url" inputmode="url" placeholder="https://youtu.be/…" />
            </div>
            <div>
              <label class="a-label" for="article-course">Matching course (optional)</label>
              <select id="article-course" v-model="form.courseId" class="a-select">
                <option value="">None</option>
                <option v-for="course in courses" :key="course.id" :value="course.id">{{ course.title }}</option>
              </select>
            </div>
          </div>
          <div class="a-tabs" style="margin: 14px 0 10px">
            <button class="a-tab" :aria-selected="!preview" @click="preview = false">Write</button>
            <button class="a-tab" :aria-selected="preview" @click="preview = true">Preview</button>
          </div>
          <textarea v-if="!preview" v-model="form.content" class="a-textarea a-mono content" placeholder="Write in Markdown…" />
          <!-- eslint-disable-next-line vue/no-v-html -- sanitized with DOMPurify -->
          <article v-else class="prose" v-html="rendered" />
        </div>
        <aside v-if="saved && articleId && !saved.draft" class="a-card a-card-pad a-stack">
          <h3>LinkedIn</h3>
          <p v-if="!linkedIn" class="a-muted a-small">Loading…</p>
          <template v-else>
            <span class="a-badge" :class="linkedIn.status === 'PUBLISHED' ? 'a-badge-ok' : linkedIn.status === 'FAILED' ? 'a-badge-danger' : ''">{{ linkedIn.status.replace('_', ' ').toLowerCase() }}</span>
            <p v-if="linkedIn.failureMessage" class="a-small a-muted">{{ linkedIn.failureMessage }}</p>
            <button v-if="linkedIn.status !== 'PUBLISHED'" class="a-btn a-btn-sm" @click="shareOnLinkedIn">Share on LinkedIn now</button>
          </template>
        </aside>
      </div>
    </template>
  </div>
</template>

<style scoped>
.editor { display: grid; gap: 14px; grid-template-columns: minmax(0, 1fr) 260px; align-items: start; }
@media (max-width: 900px) { .editor { grid-template-columns: 1fr; } }
.title { font-size: 1.3rem; font-weight: 650; margin-bottom: 10px; }
.tags { display: flex; flex-wrap: wrap; gap: 6px; align-items: center; cursor: text; }
.tags input { flex: 1; min-width: 120px; border: 0; background: transparent; color: inherit; outline: none; }
.x { border: 0; background: none; color: inherit; cursor: var(--cursor-pointer); padding: 0 0 0 4px; }
.content { min-height: 55svh; font-size: 14px; }
.prose { line-height: 1.7; min-height: 55svh; }
.prose :deep(pre) { background: #000; padding: 12px; overflow: auto; }
.prose :deep(a) { color: var(--color-accent); }
</style>
