<script setup lang="ts">
import { computed } from 'vue'
import { embedUrl, isDirectVideo } from '@/lib/format'
import { t } from '@/lib/i18n'

/** Plays YouTube, Vimeo or a direct video file; otherwise offers the link. */
const props = defineProps<{ link: string | null; title: string }>()
const embed = computed(() => embedUrl(props.link))
</script>

<template>
  <div class="frame">
    <iframe v-if="embed" :src="embed" :title="title" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen" allowfullscreen />
    <video v-else-if="isDirectVideo(link)" :src="link!" controls playsinline preload="metadata" />
    <div v-else class="fallback">
      <p v-if="link">{{ t('This video opens on its own site.') }}</p>
      <p v-else>{{ t('This video isn\'t available yet.') }}</p>
      <a v-if="link" :href="link" target="_blank" rel="noopener" class="s-btn s-btn-primary">{{ t('Open video') }}</a>
    </div>
  </div>
</template>

<style scoped>
.frame { position: relative; aspect-ratio: 16 / 9; width: 100%; background: #000; box-shadow: var(--outline); --line-color: var(--color-secondary); }
iframe, video { position: absolute; inset: 0; width: 100%; height: 100%; border: 0; }
.fallback { position: absolute; inset: 0; display: grid; place-content: center; justify-items: center; gap: 1rem; color: var(--color-muted-ink); text-align: center; padding: 1rem; --line-color: #000; }
.fallback p { margin: 0; }
</style>
