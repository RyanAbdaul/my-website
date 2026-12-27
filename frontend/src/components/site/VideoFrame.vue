<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { embedUrl, isDirectVideo } from '@/lib/format'
import { t } from '@/lib/i18n'
import { watcher } from '@/lib/watched'

/** Plays YouTube, Vimeo or a direct video file; otherwise offers the link. With a `lessonId` it says when the video was watched, and when it ended. */
const props = defineProps<{ link: string | null; title: string; lessonId?: string }>()
const emit = defineEmits<{ watched: []; ended: [] }>()
const frame = ref<HTMLIFrameElement>()
const embed = computed(() => {
  const url = embedUrl(props.link)
  if (!url || !props.lessonId || !url.includes('youtube')) return url
  return `${url}&enablejsapi=1&origin=${encodeURIComponent(window.location.origin)}`
})

const note = props.lessonId ? watcher(props.lessonId) : null
let duration = 0
function at(seconds: number | undefined, length: number | undefined) {
  // The longest one it gave: should an advert ever report its own length, a few seconds of it can't pass for the whole video.
  duration = Math.max(duration, length || 0)
  if (seconds !== undefined && note?.(seconds, duration)) emit('watched')
}

const post = (message: object) => frame.value?.contentWindow?.postMessage(JSON.stringify(message), new URL(embed.value!).origin)
/** Both players only talk to a page that asks them to. */
function onLoad() {
  if (!note || !embed.value) return
  if (embed.value.includes('vimeo')) for (const value of ['timeupdate', 'ended']) post({ method: 'addEventListener', value })
  else post({ event: 'listening', id: 1, channel: 'widget' })
}
/** `playerState` 0: it ended. */
type YouTube = { event?: string; info?: { currentTime?: number; duration?: number; playerState?: number } | null }
type Vimeo = { event?: string; data?: { seconds?: number; duration?: number } }
function onMessage(event: MessageEvent) {
  if (!embed.value || event.source !== frame.value?.contentWindow || event.origin !== new URL(embed.value).origin) return
  try {
    const message = (typeof event.data === 'string' ? JSON.parse(event.data) : event.data) as YouTube & Vimeo
    if (message.event === 'timeupdate') at(message.data?.seconds, message.data?.duration)
    else if (message.event === 'ready') onLoad()
    else if (message.event === 'ended') emit('ended')
    else if (message.info) {
      at(message.info.currentTime, message.info.duration)
      if (message.info.playerState === 0) emit('ended')
    }
  } catch {
    /* not a player message */
  }
}
function onTime(event: Event) {
  const video = event.target as HTMLVideoElement
  at(video.currentTime, video.duration)
}
onMounted(() => note && window.addEventListener('message', onMessage))
onBeforeUnmount(() => window.removeEventListener('message', onMessage))
</script>

<template>
  <div class="frame">
    <iframe v-if="embed" ref="frame" :src="embed" :title="title" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; fullscreen" allowfullscreen @load="onLoad" />
    <video v-else-if="isDirectVideo(link)" :src="link!" controls playsinline preload="metadata" @timeupdate="onTime" @ended="emit('ended')" />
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
