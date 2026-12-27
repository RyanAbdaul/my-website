<script setup lang="ts">
import ClassFight from '@/components/pixel/ClassFight.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { plainTitle, statusOf } from '@/lib/duel'
import { t } from '@/lib/i18n'
import { LEVEL_CLASS, LEVEL_TEXT, STATUS_CLASS, STATUS_TEXT } from '@/lib/assignments'
import type { BoardTask } from '@/lib/types'

/** The fight of one class next to its assignments. */
defineProps<{ lessonId: string; tasks: BoardTask[]; /** Shown under the video, so the assignment page leads back there. */ underVideo?: boolean }>()
</script>

<template>
  <div class="class">
    <ClassFight :lesson-id="lessonId" :tasks="tasks" />
    <div class="work">
      <slot />
      <ul>
        <li v-for="task in tasks" :key="task.id">
          <RouterLink :to="{ name: 'assignment', params: { lessonId, assignmentId: task.id }, query: underVideo ? { from: 'video' } : undefined }">
            <span class="s-chip" :class="LEVEL_CLASS[task.level]">{{ t(LEVEL_TEXT[task.level]) }}</span>
            <span class="title" dir="auto">{{ plainTitle(task.title) }}</span>
            <span v-if="statusOf(task)" class="s-chip" :class="STATUS_CLASS[statusOf(task)!]">{{ t(STATUS_TEXT[statusOf(task)!]) }}</span>
            <PixelIcon name="right" class="go" />
          </RouterLink>
        </li>
      </ul>
    </div>
  </div>
</template>

<style scoped>
.class { display: grid; grid-template-columns: minmax(0, 24.5rem) minmax(0, 1fr); gap: 1.25rem 1.75rem; align-items: center; }
ul { list-style: none; margin: 0; padding: 0; }
li + li { border-top: 3px solid var(--color-line); }
a { display: flex; align-items: center; gap: .85rem; padding: .8rem .6rem; color: inherit; text-decoration: none; }
a:hover { background: var(--color-surface-raised); }
a:focus-visible { outline-offset: -3px; }
.title { flex: 1; min-width: 0; line-height: 1.4; }
.go { color: var(--color-gold); }
@media (max-width: 860px) { .class { grid-template-columns: minmax(0, 1fr); } }
@media (max-width: 480px) { a { flex-wrap: wrap; gap: .4rem .6rem; } .title { flex-basis: 100%; order: -1; } .go { display: none; } }
</style>
