<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { api } from '@/lib/api'
import type { AdminCourse, Article, Curriculum, YouTubeVideo } from '../types'
import { run, toast } from '../ui'
import { videoMinutes } from '../videoLength'

/** Paste a video link, say what it becomes, and finish it later. Everything starts as a draft. */
type Target = 'LESSON' | 'SHORT' | 'REFLECTION' | 'ARTICLE'
const router = useRouter()
const link = ref('')
const video = ref<YouTubeVideo>()
const looking = ref(false)
const target = ref<Target>('LESSON')
const title = ref('')
const busy = ref(false)

const courses = ref<AdminCourse[]>([])
const courseId = ref('')
const curriculum = ref<Curriculum>()
const unitId = ref('')
const units = computed(() => curriculum.value?.sections.flatMap((section) => section.units.map((unit) => ({ id: unit.id, label: `${section.title} › ${unit.title}` }))) ?? [])

onMounted(async () => {
  courses.value = (await run(() => api<AdminCourse[]>('/admin/courses'))) ?? []
  courseId.value = (courses.value.find((course) => course.lessonCount) ?? courses.value[0])?.id ?? ''
})
watch(courseId, async (id) => {
  curriculum.value = undefined
  unitId.value = ''
  const found = id ? await run(() => api<Curriculum>(`/admin/courses/${id}/curriculum`)) : undefined
  if (courseId.value !== id) return // another course was picked meanwhile
  curriculum.value = found
  unitId.value = units.value.at(-1)?.id ?? ''
})

let timer: ReturnType<typeof setTimeout>
watch(link, (value) => {
  clearTimeout(timer)
  video.value = undefined
  if (/youtu/i.test(value)) timer = setTimeout(lookUp, 250)
})
async function lookUp() {
  const asked = link.value
  looking.value = true
  const found = await run(() => api<YouTubeVideo>(`/admin/youtube?url=${encodeURIComponent(asked.trim())}`))
  looking.value = false
  if (!found || link.value !== asked) return
  video.value = found
  if (found.title) title.value = found.title
  else toast('YouTube gave no title. Write one yourself.', 'info')
  if (found.isShort) target.value = 'SHORT'
}

const targets: { id: Target; label: string; hint: string }[] = [
  { id: 'LESSON', label: 'Lesson', hint: 'A video in one of your courses' },
  { id: 'SHORT', label: 'Short', hint: 'In the Feeds tab' },
  { id: 'REFLECTION', label: 'Reflection', hint: 'The video with your thoughts on it' },
  { id: 'ARTICLE', label: 'Article', hint: 'Text only, no video needed' },
]
const needsVideo = computed(() => target.value !== 'ARTICLE')
const canSave = computed(() => !!title.value.trim() && (!needsVideo.value || !!video.value) && (target.value !== 'LESSON' || !!unitId.value))

async function save() {
  busy.value = true
  const name = title.value.trim()
  const post = <T,>(path: string, body: object) => api<T>(path, { method: 'POST', body: JSON.stringify({ ...body, title: name, draft: true }) })
  const next = await run(async () => {
    if (target.value === 'LESSON') {
      await post(`/admin/units/${unitId.value}/lessons`, { videoLink: video.value!.url, durationMinutes: await videoMinutes(video.value!.url) })
      return `/admin/courses/${courseId.value}`
    }
    if (target.value === 'SHORT') {
      const short = await post<{ id: string }>('/admin/feeds', { url: video.value!.url })
      return `/admin/feeds?edit=${short.id}`
    }
    const reflection = target.value === 'REFLECTION'
    const article = await post<Article>('/admin/articles', { content: reflection ? '## What I learned\n\n\n## What I would change\n\n' : 'Start writing…', videoUrl: reflection ? video.value!.url : null })
    return `/admin/articles/${article.id}`
  }, 'Saved as a draft.')
  busy.value = false
  if (next) void router.push(next)
}
</script>

<template>
  <div class="a-page">
    <div class="a-page-head"><div><h1>Add</h1><p>Saved as a draft. Nobody sees it until you publish it.</p></div></div>
    <form class="a-card a-card-pad" @submit.prevent="save">
      <label class="a-label" for="add-link">YouTube link</label>
      <input id="add-link" v-model="link" class="a-input" type="url" inputmode="url" placeholder="Paste it here" autocomplete="off" />
      <div v-if="looking" class="a-skeleton" style="height: 60px; margin-top: 12px" />
      <img v-else-if="video" :src="`https://i.ytimg.com/vi/${video.youtubeId}/mqdefault.jpg`" alt="" class="thumb" />

      <fieldset>
        <legend class="a-label">What is it?</legend>
        <label v-for="item in targets" :key="item.id" class="target" :class="{ on: target === item.id }">
          <input v-model="target" type="radio" name="target" :value="item.id" class="s-sr-only" /><b>{{ item.label }}</b><small>{{ item.hint }}</small>
        </label>
      </fieldset>

      <div v-if="target === 'LESSON'" class="a-grid-2 a-field">
        <div>
          <label class="a-label" for="add-course">Course</label>
          <select id="add-course" v-model="courseId" class="a-select"><option v-for="course in courses" :key="course.id" :value="course.id">{{ course.title }}</option></select>
        </div>
        <div>
          <label class="a-label" for="add-unit">Unit</label>
          <select id="add-unit" v-model="unitId" class="a-select" :disabled="!units.length"><option v-for="unit in units" :key="unit.id" :value="unit.id">{{ unit.label }}</option></select>
          <p v-if="curriculum && !units.length" class="a-hint">This course has no units yet. <RouterLink :to="`/admin/courses/${courseId}`" style="text-decoration: underline">Add one first</RouterLink>.</p>
        </div>
      </div>
      <div class="a-field"><label class="a-label" for="add-title">Title</label><input id="add-title" v-model="title" class="a-input" maxlength="255" dir="auto" /></div>
      <button class="a-btn a-btn-primary save" :disabled="busy || !canSave">{{ busy ? 'Saving…' : 'Save draft' }}</button>
      <p v-if="needsVideo && !video" class="a-hint">Paste a YouTube link first.</p>
    </form>
    <div class="a-row" style="margin-top: 16px">
      <RouterLink to="/admin/courses?new=1" class="a-btn">New course</RouterLink>
      <RouterLink to="/admin/events?new=1" class="a-btn">New event</RouterLink>
      <RouterLink to="/admin/pins" class="a-btn">Announcement</RouterLink>
      <RouterLink to="/admin/access-codes" class="a-btn">Access code</RouterLink>
    </div>
  </div>
</template>

<style scoped>
.a-card { max-width: 680px; }
.thumb { display: block; width: 180px; margin-top: 12px; border: 2px solid var(--color-line); }
fieldset { border: 0; padding: 0; margin: 18px 0; display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
fieldset .a-label { grid-column: 1 / -1; }
.target { display: grid; gap: 3px; padding: 11px 12px; border: 2px solid var(--color-line); background: var(--a-raised); cursor: var(--cursor-pointer); }
.target b { font-family: var(--font-pixel); font-weight: 500; font-size: 20px; line-height: 1; }
.target small { color: var(--a-muted); line-height: 1.35; }
.target.on { border-color: var(--color-gold); }
.target:focus-within { outline: 2px solid var(--color-accent); outline-offset: 2px; }
.save { width: 100%; margin-top: 18px; }
</style>
