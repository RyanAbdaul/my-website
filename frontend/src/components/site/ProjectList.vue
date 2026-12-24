<script setup lang="ts">
import { formatDate, price } from '@/lib/format'
import { key, t } from '@/lib/i18n'
import { projectTitle } from '@/lib/services'
import type { MyProject, RequestStatus } from '@/lib/types'

/** The signed-in client's projects, each with what is waiting for them. */
defineProps<{ projects: MyProject[] }>()
const STATUS: Record<RequestStatus, { text: string; tone: string }> = {
  NEW: { text: key('Received'), tone: 's-chip-plain' }, CONTACTED: { text: key('Received'), tone: 's-chip-plain' },
  AGREED: { text: key('Agreed'), tone: '' }, IN_PROGRESS: { text: key('Building'), tone: '' }, REVIEW: { text: key('Your review'), tone: 's-chip-warn' },
  DONE: { text: key('Delivered'), tone: 's-chip-ok' }, DECLINED: { text: key('Not accepted'), tone: 's-chip-danger' },
}
const paused = (project: MyProject) => project.onHold && project.status !== 'DECLINED' && project.status !== 'DONE'
function waiting(project: MyProject) {
  return [
    project.offers && t('An offer for you'),
    project.newMessage && t('I wrote to you'),
    project.waitingFor && t('I need something from you'),
    project.toAgree && t('Read the terms and agree'),
    project.amountDue && t('{price} to pay', { price: price(project.amountDue) }),
  ].filter((item): item is string => !!item)
}
</script>

<template>
  <ul>
    <li v-for="project in projects" :key="project.id">
      <div>
        <RouterLink :to="`/services/project/${project.id}`"><b>{{ projectTitle(project) }}</b></RouterLink>
        <span class="s-small s-muted">{{ formatDate(project.createdAt) }}</span>
        <span v-for="item in waiting(project)" :key="item" class="s-small to-do">{{ item }}</span>
      </div>
      <span class="open"><span class="s-chip" :class="paused(project) ? 's-chip-warn' : STATUS[project.status].tone">{{ paused(project) ? t('Paused') : t(STATUS[project.status].text) }}</span><RouterLink :to="`/services/project/${project.id}`" class="s-btn s-btn-sm">{{ t('Open') }}</RouterLink></span>
    </li>
  </ul>
</template>

<style scoped>
ul { list-style: none; margin: 1.1rem 0 0; padding: 0; }
li { display: flex; justify-content: space-between; align-items: flex-start; gap: 1rem; padding: 1rem 0; border-top: 3px solid var(--color-line); }
li > div { display: grid; gap: .25rem; min-width: 0; }
li > div a { color: inherit; text-decoration: none; }
li > div a:hover { color: var(--color-gold); }
.to-do { color: var(--color-gold); }
.open { display: flex; flex-wrap: wrap; align-items: center; justify-content: flex-end; gap: .75rem; }
</style>
