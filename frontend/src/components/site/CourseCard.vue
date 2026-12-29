<script setup lang="ts">
import { coursePrice, duration, isFree } from '@/lib/format'
import { plural, t } from '@/lib/i18n'
import type { Course } from '@/lib/types'
import { STATUS_NEWS } from '@/lib/courseStatus'
import CourseCover from '@/components/pixel/CourseCover.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'

defineProps<{ course: Course; enrolled?: boolean; progress?: number | null; pinned?: boolean }>()
</script>

<template>
  <RouterLink :to="`/courses/${course.id}`" class="s-card s-card-link card">
    <div class="cover">
      <CourseCover :title="course.title" :image="course.thumbnailLink" />
      <span v-if="enrolled" class="s-chip s-chip-ok badge">{{ t('Enrolled') }}</span>
      <span v-else-if="pinned" class="s-chip s-chip-warn badge">{{ t('Pinned') }}</span>
      <span v-if="STATUS_NEWS[course.status]" class="s-chip badge state" :class="STATUS_NEWS[course.status]!.chip">{{ t(STATUS_NEWS[course.status]!.label) }}</span>
    </div>
    <div class="body">
      <h3 class="s-h3" dir="auto">{{ course.title }}</h3>
      <p class="s-muted desc" dir="auto">{{ course.description }}</p>
      <div v-if="progress != null" class="s-progress" :aria-label="t('{percent}% complete', { percent: progress })"><span :style="{ width: `${progress}%` }" /></div>
      <div class="meta">
        <span v-if="course.lessonCount"><PixelIcon name="play" :scale="1.5" />{{ plural(course.lessonCount, 'video') }}</span>
        <span v-if="course.totalMinutes"><PixelIcon name="clock" :scale="1.5" />{{ duration(course.totalMinutes) }}</span>
        <b class="price" :class="{ free: isFree(course) }">{{ enrolled ? t('Continue') : coursePrice(course) }}</b>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.card { display: flex; flex-direction: column; }
.cover { position: relative; border-bottom: 4px solid var(--color-line); }
.badge { position: absolute; top: .75rem; inset-inline-start: .75rem; box-shadow: 0 0 0 3px var(--color-line); }
.badge.state { inset-inline: auto .75rem; }
.body { display: flex; flex-direction: column; gap: .75rem; padding: 1.15rem 1.25rem 1.35rem; flex: 1; }
.desc { margin: 0; font-size: .95rem; line-height: 1.6; display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.meta { margin-top: auto; padding-top: .25rem; display: flex; flex-wrap: wrap; align-items: center; gap: .4rem 1rem; font-family: var(--font-pixel); font-weight: 450; font-size: 1.2rem; line-height: 1; color: var(--color-muted-ink); }
.meta span { display: inline-flex; align-items: center; gap: .4rem; }
.price { margin-inline-start: auto; color: var(--color-gold); font-size: 1.6rem; }
.price.free { color: var(--color-ok); }
</style>
