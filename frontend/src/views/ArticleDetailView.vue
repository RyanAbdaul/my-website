<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import { api } from '@/lib/api'
import { formatDate, readingMinutes } from '@/lib/format'
import type { Article } from '@/lib/types'

const route = useRoute()
const article = ref<Article | null>(null)
const notFound = ref(false)
const html = computed(() => DOMPurify.sanitize(marked.parse(article.value?.content ?? '', { async: false }) as string))

onMounted(async () => {
  try {
    article.value = await api<Article>(`/articles/${route.params.articleId}`)
    document.title = `${article.value.title} · BashMobarmeg Academy`
  } catch {
    notFound.value = true
  }
})

async function share() {
  if (!article.value) return
  const data = { title: article.value.title, url: location.href }
  if (navigator.share) await navigator.share(data).catch(() => undefined)
  else await navigator.clipboard.writeText(location.href).catch(() => undefined)
}
</script>

<template>
  <article class="s-narrow s-section">
    <RouterLink to="/articles" class="s-small s-muted" style="text-decoration: none">← All articles</RouterLink>
    <div v-if="notFound" class="s-empty"><b>Article not found</b></div>
    <div v-else-if="!article" class="s-skeleton" style="height: 420px; margin-top: 2rem" />
    <template v-else>
      <div class="chips"><RouterLink v-for="tag in article.tags" :key="tag" :to="{ path: '/articles', query: { tag } }" class="s-chip">{{ tag }}</RouterLink></div>
      <h1 class="s-h1" style="font-size: clamp(2.2rem, 5.5vw, 3.6rem)">{{ article.title }}</h1>
      <p class="s-muted meta">{{ formatDate(article.createTime) }} · {{ readingMinutes(article.content) }} min read · <button class="link" @click="share">Share</button></p>
      <!-- eslint-disable-next-line vue/no-v-html -- sanitized with DOMPurify -->
      <div class="s-prose" v-html="html" />
      <div class="s-card s-card-pad cta">
        <b>Want to learn this hands-on?</b>
        <RouterLink to="/courses" class="s-btn s-btn-primary s-btn-sm">Browse courses →</RouterLink>
      </div>
    </template>
  </article>
</template>

<style scoped>
.chips { display: flex; flex-wrap: wrap; gap: .4rem; margin-top: 2rem; }
.chips a { text-decoration: none; }
.meta { margin: 1rem 0 2.5rem; }
.link { background: none; border: 0; padding: 0; color: var(--color-accent); cursor: pointer; font: inherit; }
.cta { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 1rem; margin-top: 3.5rem; }
</style>
