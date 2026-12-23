<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { cairoTime, isFull, isOver } from '@/lib/events'
import { formatDate } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isPinned, loadPins, pinnedFirst } from '@/lib/pins'
import type { Pin, SiteEvent } from '@/lib/types'

const events = ref<SiteEvent[] | null>(null)
const failed = ref(false)
const pins = ref<Pin[]>([])
onMounted(async () => {
  const [list, pinned] = await Promise.all([
    api<SiteEvent[]>('/events').catch(() => {
      failed.value = true
      return []
    }),
    loadPins(),
  ])
  pins.value = pinned
  events.value = list
})
/** The next one first; the server sends the latest date first. */
const upcoming = computed(() => pinnedFirst((events.value ?? []).filter((event) => !isOver(event)).reverse(), pins.value, 'EVENT'))
const past = computed(() => (events.value ?? []).filter((event) => isOver(event) && !event.cancelled))
</script>

<template>
  <section class="s-section" style="padding-bottom: 2rem">
    <div class="s-container">
      <h1 class="s-h1">{{ t('Live events') }}</h1>
      <p class="s-lead">{{ t('Join live, ask your questions, or watch the recording later.') }}</p>
    </div>
  </section>
  <section class="s-container">
    <div v-if="events === null" class="s-skeleton" style="height: 200px" />
    <template v-else>
      <div v-if="!upcoming.length" class="s-card s-empty">
        <PixelMascot />
        <template v-if="failed"><b>{{ t('The events couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
        <template v-else><b>{{ t('No events planned right now') }}</b>{{ t('Check back soon.') }}</template>
      </div>
      <div v-else class="list">
        <RouterLink v-for="event in upcoming" :key="event.id" :to="`/events/${event.id}`" class="s-card s-card-link s-card-pad event">
          <div class="chips">
            <span v-if="event.cancelled" class="s-chip s-chip-danger">{{ t('Cancelled') }}</span>
            <span v-else-if="event.signedUp" class="s-chip s-chip-ok">{{ t('You\'re in') }}</span>
            <span v-else-if="isFull(event)" class="s-chip s-chip-warn">{{ t('Full') }}</span>
            <span v-if="isPinned(event.id, pins, 'EVENT')" class="s-chip s-chip-warn">{{ t('Pinned') }}</span>
          </div>
          <h2 class="s-h2" dir="auto">{{ event.title }}</h2>
          <p class="when"><PixelIcon name="clock" />{{ t('{time}, Cairo time', { time: cairoTime(event.startsAt) }) }}</p>
        </RouterLink>
      </div>
      <template v-if="past.length">
        <h2 class="s-h2" style="margin-top: 3.5rem">{{ t('Past events') }}</h2>
        <div class="s-grid-cards" style="margin-top: 1.5rem">
          <RouterLink v-for="event in past" :key="event.id" :to="`/events/${event.id}`" class="s-card s-card-link s-card-pad past">
            <h3 class="s-h3" dir="auto">{{ event.title }}</h3>
            <span class="s-small s-muted">{{ formatDate(event.startsAt) }}</span>
            <span v-if="event.recordingUrl" class="s-chip" style="justify-self: start"><PixelIcon name="play" :scale="1.5" />{{ t('Recording') }}</span>
          </RouterLink>
        </div>
      </template>
    </template>
  </section>
</template>

<style scoped>
.list { display: grid; gap: 1.5rem; }
.event { display: grid; gap: .8rem; }
.chips { display: flex; flex-wrap: wrap; gap: .5rem; }
.chips:empty { display: none; }
.when { display: flex; align-items: center; gap: .6rem; margin: 0; color: var(--color-gold); font-family: var(--font-pixel); font-size: 1.4rem; line-height: 1.15; }
.past { display: grid; gap: .7rem; align-content: start; }
</style>
