<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { excerpt, formatDate, readingMinutes } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isPinned, loadPins, pinnedFirst } from '@/lib/pins'
import type { Article, Pin, Tag } from '@/lib/types'

const route = useRoute()
const router = useRouter()
const articles = ref<Article[] | null>(null)
const tags = ref<Tag[]>([])
const pins = ref<Pin[]>([])
const query = ref((route.query.q as string) ?? '')
const selected = ref<string[]>(([] as string[]).concat((route.query.tag as string | string[]) ?? []))

async function load() {
  const params = new URLSearchParams({ video: 'false' })
  if (query.value.trim()) params.set('query', query.value.trim())
  selected.value.forEach((tag) => params.append('tags', tag))
  try {
    const [list, pinned] = await Promise.all([api<Article[]>(`/articles?${params}`), loadPins()])
    pins.value = pinned
    articles.value = pinnedFirst(list, pinned, 'ARTICLE')
  } catch {
    articles.value = []
  }
  void router.replace({ query: { q: query.value || undefined, tag: selected.value.length ? selected.value : undefined } })
}
onMounted(() => {
  void load()
  api<Tag[]>('/tags').then((list) => (tags.value = list)).catch(() => undefined)
})
let timer: ReturnType<typeof setTimeout>
watch(query, () => {
  clearTimeout(timer)
  timer = setTimeout(load, 250)
})
watch(selected, load, { deep: true })

function toggle(tag: string) {
  selected.value = selected.value.includes(tag) ? selected.value.filter((t) => t !== tag) : [...selected.value, tag]
}
const lead = computed(() => (!query.value && !selected.value.length ? articles.value?.[0] ?? null : null))
const others = computed(() => (lead.value ? articles.value!.slice(1) : articles.value ?? []))
</script>

<template>
  <section class="s-section" style="padding-bottom: 2rem">
    <div class="s-container">
      <h1 class="s-h1">{{ t('Notes from the work') }}</h1>
      <p class="s-lead">{{ t('Lessons learned while building software and teaching it.') }}</p>
      <div class="toolbar">
        <label class="search"><span class="s-sr-only">{{ t('Search articles') }}</span><input v-model="query" class="s-input" type="search" :placeholder="t('Search articles…')" /></label>
        <div v-if="tags.length" class="tags" role="group" :aria-label="t('Filter by tag')">
          <button v-for="tag in tags" :key="tag.id" class="s-chip s-chip-plain" :aria-pressed="selected.includes(tag.name)" @click="toggle(tag.name)">{{ tag.name }}</button>
        </div>
      </div>
    </div>
  </section>

  <section class="s-container">
    <div v-if="articles === null" class="s-grid-cards"><div v-for="n in 3" :key="n" class="s-skeleton" style="height: 220px" /></div>
    <div v-else-if="!articles.length" class="s-card s-empty"><PixelMascot pose="read" /><b>{{ t('No articles found') }}</b>{{ t('Try another search or tag.') }}</div>
    <template v-else>
      <RouterLink v-if="lead" :to="`/articles/${lead.id}`" class="s-card s-card-link lead">
        <span v-if="isPinned(lead.id, pins, 'ARTICLE')" class="s-chip s-chip-warn" style="justify-self: start">{{ t('Pinned') }}</span>
        <h2 class="s-h2" dir="auto">{{ lead.title }}</h2>
        <p class="s-lead" dir="auto">{{ excerpt(lead.content, 260) }}</p>
        <p class="s-small s-muted meta">{{ t('{date}, {minutes} min read', { date: formatDate(lead.createTime), minutes: readingMinutes(lead.content) }) }}</p>
      </RouterLink>
      <div class="s-grid-cards">
        <RouterLink v-for="article in others" :key="article.id" :to="`/articles/${article.id}`" class="s-card s-card-link s-card-pad card">
          <div class="chips"><span v-if="isPinned(article.id, pins, 'ARTICLE')" class="s-chip s-chip-warn">{{ t('Pinned') }}</span><span v-for="tag in article.tags.slice(0, 3)" :key="tag" class="s-chip">{{ tag }}</span></div>
          <h2 class="s-h3" dir="auto">{{ article.title }}</h2>
          <p class="s-muted" dir="auto">{{ excerpt(article.content) }}</p>
          <p class="s-small s-muted meta">{{ t('{date}, {minutes} min read', { date: formatDate(article.createTime), minutes: readingMinutes(article.content) }) }}</p>
        </RouterLink>
      </div>
    </template>
  </section>
</template>

<style scoped>
.toolbar { display: grid; gap: 1rem; margin-top: 2rem; }
.search { max-width: 28rem; }
.tags { display: flex; flex-wrap: wrap; gap: .4rem; }
.lead { display: grid; gap: .4rem; padding: clamp(1.5rem, 4vw, 2.5rem); margin: 0 0 1.75rem; }
.card { display: flex; flex-direction: column; gap: .75rem; }
.card p { margin: 0; line-height: 1.6; font-size: .95rem; }
.chips { display: flex; flex-wrap: wrap; gap: .4rem; }
.lead .meta { margin-top: 1rem; }
.card .meta { margin-top: auto; }
</style>
