<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import VideoFrame from '@/components/site/VideoFrame.vue'
import { api } from '@/lib/api'
import { formatDate, readingMinutes } from '@/lib/format'
import { t } from '@/lib/i18n'
import type { Article } from '@/lib/types'

const route = useRoute()
const article = ref<Article | null>(null)
const notFound = ref(false)
const copied = ref(false)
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
  else {
    copied.value = await navigator.clipboard.writeText(location.href).then(() => true, () => false)
    setTimeout(() => (copied.value = false), 2000)
  }
}
</script>

<template>
  <article class="s-narrow s-section">
    <RouterLink v-if="article?.youtubeId || route.name === 'video-detail'" to="/videos" class="s-back"><PixelIcon name="left" />{{ t('All videos') }}</RouterLink>
    <RouterLink v-else to="/articles" class="s-back"><PixelIcon name="left" />{{ t('All articles') }}</RouterLink>
    <div v-if="notFound" class="s-empty"><PixelMascot pose="read" /><b>{{ t('Article not found') }}</b>{{ t('It may have been removed.') }}</div>
    <div v-else-if="!article" class="s-skeleton" style="height: 420px; margin-top: 2rem" />
    <template v-else>
      <div class="chips">
        <template v-if="article.youtubeId"><span v-for="tag in article.tags" :key="tag" class="s-chip">{{ tag }}</span></template>
        <template v-else><RouterLink v-for="tag in article.tags" :key="tag" :to="{ path: '/articles', query: { tag } }" class="s-chip">{{ tag }}</RouterLink></template>
      </div>
      <h1 class="s-h1" dir="auto">{{ article.title }}</h1>
      <p class="s-muted meta">{{ t('{date}, {minutes} min read', { date: formatDate(article.createTime), minutes: readingMinutes(article.content) }) }} <button class="s-btn s-btn-sm" @click="share"><PixelIcon name="share" />{{ copied ? t('Link copied') : t('Share') }}</button></p>
      <VideoFrame v-if="article.youtubeId" class="video" :link="`https://youtu.be/${article.youtubeId}`" :title="article.title" />
      <!-- eslint-disable-next-line vue/no-v-html -- sanitized with DOMPurify -->
      <div class="s-prose" dir="auto" v-html="html" />
      <div class="s-card s-card-pad cta">
        <b>{{ t('Want to learn this hands-on?') }}</b>
        <RouterLink v-if="article.courseId && article.courseTitle" :to="`/courses/${article.courseId}`" class="s-btn s-btn-primary s-btn-sm course"><span dir="auto">{{ article.courseTitle }}</span></RouterLink>
        <RouterLink v-else to="/courses" class="s-btn s-btn-primary s-btn-sm">{{ t('Browse courses') }}</RouterLink>
      </div>
    </template>
  </article>
</template>

<style scoped>
.chips { display: flex; flex-wrap: wrap; gap: .5rem; margin-top: 2rem; }
.chips a { text-decoration: none; }
.chips a:hover { background: var(--color-gold); color: #000; }
.s-h1 { margin-top: 1rem; font-size: clamp(2.75rem, 6.5vw, 4.5rem); }
.meta { display: flex; flex-wrap: wrap; align-items: center; gap: .5rem 1.25rem; margin: 1rem 0 2.5rem; }
.video { margin: 0 0 2.5rem; }
.course { white-space: normal; }
.cta { display: flex; flex-wrap: wrap; justify-content: space-between; align-items: center; gap: 1rem; margin: 4rem 0 0; }
.cta b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.75rem; line-height: 1; }
</style>
