<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import DOMPurify from 'dompurify'
import { marked } from 'marked'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import VideoFrame from '@/components/site/VideoFrame.vue'
import { api, ApiError } from '@/lib/api'
import { isSignedIn } from '@/lib/auth'
import { cairoTime, calendarUrl, isFull, isOver, localTime } from '@/lib/events'
import { embedUrl } from '@/lib/format'
import { t } from '@/lib/i18n'
import type { SiteEvent } from '@/lib/types'

const route = useRoute()
const event = ref<SiteEvent | null>(null)
const problem = ref<'missing' | 'failed' | null>(null)
const error = ref('')
const busy = ref(false)
const html = computed(() => DOMPurify.sanitize(marked.parse(event.value?.description ?? '', { async: false }) as string))
const page = window.location.origin + route.path

onMounted(async () => {
  try {
    event.value = await api<SiteEvent>(`/events/${route.params.eventId}`)
    document.title = `${event.value.title} · BashMobarmeg Academy`
  } catch (reason) {
    problem.value = reason instanceof ApiError && reason.status === 404 ? 'missing' : 'failed'
  }
})

async function change(method: 'POST' | 'DELETE') {
  busy.value = true
  error.value = ''
  try {
    event.value = await api<SiteEvent>(`/events/${event.value!.id}/signup`, { method })
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('The request could not be completed.')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <article class="s-narrow s-section">
    <RouterLink to="/events" class="s-back"><PixelIcon name="left" />{{ t('All events') }}</RouterLink>
    <div v-if="problem" class="s-empty">
      <PixelMascot pose="read" />
      <template v-if="problem === 'missing'"><b>{{ t('Event not found') }}</b>{{ t('It may have been removed.') }}</template>
      <template v-else><b>{{ t('The event couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
    </div>
    <div v-else-if="!event" class="s-skeleton" style="height: 420px; margin-top: 2rem" />
    <template v-else>
      <h1 class="s-h1" dir="auto">{{ event.title }}</h1>
      <p class="when"><PixelIcon name="clock" />{{ t('{time}, Cairo time', { time: cairoTime(event.startsAt) }) }}</p>
      <p v-if="localTime(event.startsAt)" class="s-muted" style="margin: .4rem 0 0">{{ t('{time} where you are', { time: localTime(event.startsAt)! }) }}</p>

      <div v-if="event.cancelled" class="s-notice s-notice-danger box"><b>{{ t('This event was cancelled.') }}</b></div>
      <div v-else-if="isOver(event)" class="box">
        <template v-if="event.recordingUrl">
          <VideoFrame v-if="embedUrl(event.recordingUrl)" :link="event.recordingUrl" :title="event.title" />
          <a v-else :href="event.recordingUrl" target="_blank" rel="noopener" class="s-btn s-btn-primary">{{ t('Watch the recording') }}</a>
        </template>
        <div v-else class="s-notice s-notice-warn"><b>{{ t('This event is over.') }}</b>{{ t('If it was recorded, the video will appear here.') }}</div>
      </div>
      <div v-else class="s-card s-card-pad box signup">
        <template v-if="event.signedUp">
          <h2 class="s-h3">{{ t('You\'re in') }}</h2>
          <p class="s-muted">{{ event.joinUrl ? t('Come back here when it starts and press the button.') : t('The join link will appear here before it starts.') }}</p>
          <div class="buttons">
            <a v-if="event.joinUrl" :href="event.joinUrl" target="_blank" rel="noopener" class="s-btn s-btn-primary">{{ t('Join the event') }}</a>
            <a :href="calendarUrl(event, page)" target="_blank" rel="noopener" class="s-btn">{{ t('Add to calendar') }}</a>
            <button class="s-btn s-btn-sm" :disabled="busy" @click="change('DELETE')">{{ t('I can\'t come') }}</button>
          </div>
        </template>
        <template v-else>
          <h2 class="s-h3">{{ isFull(event) ? t('All seats are taken') : t('Want to join?') }}</h2>
          <p class="s-muted">{{ isFull(event) ? t('A seat opens up when someone can\'t come, so check again later.') : event.capacity ? t('{count} seats left. It\'s free.', { count: event.capacity - event.signups }) : t('It\'s free. Sign up to get the join link.') }}</p>
          <div v-if="!isFull(event)" class="buttons">
            <button v-if="isSignedIn" class="s-btn s-btn-primary" :disabled="busy" @click="change('POST')">{{ t('Save my seat') }}</button>
            <RouterLink v-else :to="{ path: '/auth', query: { mode: 'login', redirect: route.fullPath } }" class="s-btn s-btn-primary">{{ t('Log in to save your seat') }}</RouterLink>
          </div>
        </template>
        <p v-if="error" class="s-error" role="alert">{{ error }}</p>
      </div>
      <!-- eslint-disable-next-line vue/no-v-html -- sanitized with DOMPurify -->
      <div class="s-prose" dir="auto" v-html="html" />
    </template>
  </article>
</template>

<style scoped>
.s-h1 { margin-top: 2rem; font-size: clamp(2.75rem, 6.5vw, 4.5rem); }
.when { display: flex; align-items: center; gap: .6rem; margin: 1.25rem 0 0; color: var(--color-gold); font-family: var(--font-pixel); font-size: 1.6rem; line-height: 1.15; }
.box { margin: 2rem 0 2.5rem; }
.signup p { margin: .6rem 0 1.1rem; line-height: 1.6; }
.buttons { display: flex; flex-wrap: wrap; align-items: center; gap: .6rem; margin-inline-start: -4px; }
</style>
