<script setup lang="ts">
import { onMounted, ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { excerpt, formatDate } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isPinned, loadPins, pinnedFirst } from '@/lib/pins'
import type { Article, Pin } from '@/lib/types'

const videos = ref<Article[] | null>(null)
const failed = ref(false)
const pins = ref<Pin[]>([])

onMounted(async () => {
  const [list, pinned] = await Promise.all([
    api<Article[]>('/articles?video=true').catch(() => {
      failed.value = true
      return []
    }),
    loadPins(),
  ])
  pins.value = pinned
  videos.value = pinnedFirst(list, pinned, 'ARTICLE')
})
</script>

<template>
  <section class="s-section" style="padding-bottom: 2rem">
    <div class="s-container">
      <h1 class="s-h1">{{ t('Looking back at my videos') }}</h1>
      <p class="s-lead">{{ t('What I learned making each one, what I would change, and the code.') }}</p>
    </div>
  </section>
  <section class="s-container">
    <div v-if="videos === null" class="s-grid-cards"><div v-for="n in 3" :key="n" class="s-skeleton" style="height: 300px" /></div>
    <div v-else-if="!videos.length" class="s-card s-empty">
      <PixelMascot pose="read" />
      <template v-if="failed"><b>{{ t('The videos couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
      <template v-else><b>{{ t('Nothing here yet') }}</b>{{ t('Check back soon.') }}</template>
    </div>
    <div v-else class="s-grid-cards">
      <RouterLink v-for="video in videos" :key="video.id" :to="`/videos/${video.id}`" class="s-card s-card-link card">
        <div class="cover">
          <img :src="`https://i.ytimg.com/vi/${video.youtubeId}/hqdefault.jpg`" alt="" loading="lazy" decoding="async" />
          <span class="play" aria-hidden="true"><PixelIcon name="play" /></span>
          <span v-if="isPinned(video.id, pins, 'ARTICLE')" class="s-chip s-chip-warn badge">{{ t('Pinned') }}</span>
        </div>
        <div class="body">
          <h2 class="s-h3" dir="auto">{{ video.title }}</h2>
          <p class="s-muted" dir="auto">{{ excerpt(video.content, 120) }}</p>
          <span class="s-small s-muted">{{ formatDate(video.createTime) }}</span>
        </div>
      </RouterLink>
    </div>
  </section>
</template>

<style scoped>
.cover { position: relative; aspect-ratio: 16 / 9; border-bottom: 4px solid var(--color-line); background: var(--color-well); overflow: hidden; }
.cover img { width: 100%; height: 100%; object-fit: cover; }
.play { position: absolute; inset: auto auto 12px 12px; display: grid; place-items: center; width: 40px; height: 40px; background: var(--color-gold); color: #000; box-shadow: var(--outline); --px: 3px; }
.badge { position: absolute; top: .75rem; inset-inline-end: .75rem; box-shadow: 0 0 0 3px var(--color-line); }
.body { display: grid; gap: .7rem; padding: 1.15rem 1.25rem 1.35rem; }
.body p { margin: 0; line-height: 1.6; font-size: .95rem; }
</style>
