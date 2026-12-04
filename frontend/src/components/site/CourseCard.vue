<script setup lang="ts">
import { duration, price } from '@/lib/format'
import type { Course } from '@/lib/types'

defineProps<{ course: Course; enrolled?: boolean; progress?: number | null }>()
</script>

<template>
  <RouterLink :to="`/courses/${course.id}`" class="s-card s-card-link card">
    <div class="cover">
      <img v-if="course.thumbnailLink" :src="course.thumbnailLink" :alt="''" loading="lazy" decoding="async" />
      <span v-else class="placeholder" aria-hidden="true">{{ course.title.slice(0, 1) }}</span>
      <span v-if="enrolled" class="s-chip s-chip-ok badge">Enrolled</span>
    </div>
    <div class="body">
      <h3 class="s-h3">{{ course.title }}</h3>
      <p class="s-muted desc">{{ course.description }}</p>
      <div v-if="progress != null" class="s-progress" :aria-label="`${progress}% complete`"><span :style="{ width: `${progress}%` }" /></div>
      <div class="meta">
        <span v-if="course.lessonCount">{{ course.lessonCount }} video{{ course.lessonCount === 1 ? '' : 's' }}</span>
        <span v-if="course.totalMinutes">{{ duration(course.totalMinutes) }}</span>
        <b class="price" :class="{ free: Number(course.price) === 0 }">{{ enrolled ? 'Continue →' : price(course.price) }}</b>
      </div>
    </div>
  </RouterLink>
</template>

<style scoped>
.card { overflow: hidden; display: flex; flex-direction: column; }
.cover { position: relative; aspect-ratio: 16 / 9; background: radial-gradient(circle at 30% 20%, color-mix(in srgb, var(--color-primary) 55%, transparent), transparent 60%), linear-gradient(135deg, var(--color-tertiary), #0b0613); }
.cover img { width: 100%; height: 100%; object-fit: cover; display: block; }
.placeholder { position: absolute; inset: 0; display: grid; place-items: center; font-family: var(--font-serif); font-size: 4.5rem; font-weight: 700; color: color-mix(in srgb, var(--color-ink) 25%, transparent); }
.badge { position: absolute; top: .75rem; left: .75rem; }
.body { display: flex; flex-direction: column; gap: .7rem; padding: 1.2rem 1.25rem 1.3rem; flex: 1; }
.desc { margin: 0; font-size: .92rem; line-height: 1.55; display: -webkit-box; -webkit-line-clamp: 2; line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.meta { margin-top: auto; display: flex; flex-wrap: wrap; align-items: center; gap: .4rem 1rem; font-size: .85rem; color: var(--color-muted-ink); }
.price { margin-left: auto; color: var(--color-ink); font-size: 1rem; }
.price.free { color: #6ee7b7; }
</style>
