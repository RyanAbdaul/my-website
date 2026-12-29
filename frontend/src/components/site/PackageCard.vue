<script setup lang="ts">
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import CourseCover from '@/components/pixel/CourseCover.vue'
import { PATH_NEWS } from '@/lib/courseStatus'
import { t } from '@/lib/i18n'
import { isSoon, pageOf, type Path } from '@/lib/paths'
import PathPrice from './PathPrice.vue'

/** A few courses sold together: which ones, and what that saves. */
const props = defineProps<{ path: Path }>()
const SHOWN = 5
const more = props.path.courses.length - SHOWN
</script>

<template>
  <component :is="path.status === 'COMING_SOON' ? 'div' : 'RouterLink'" v-bind="path.status === 'COMING_SOON' ? {} : { to: pageOf(path) }" class="s-card card" :class="{ 's-card-link': path.status !== 'COMING_SOON' }">
    <div class="covers" aria-hidden="true"><CourseCover v-for="{ course } in path.courses.slice(0, 3)" :key="course.id" :title="course.title" :image="course.thumbnailLink" /></div>
    <span v-if="PATH_NEWS[path.status] && path.status !== 'COMPLETED'" class="s-chip state" :class="PATH_NEWS[path.status]!.chip">{{ t(PATH_NEWS[path.status]!.label) }}</span>
    <div class="body">
      <h3 class="s-h2" dir="auto">{{ path.title }}</h3>
      <p v-if="path.description" class="s-muted" dir="auto">{{ path.description }}</p>
      <ul>
        <li v-for="item in path.courses.slice(0, SHOWN)" :key="item.course.id"><PixelIcon :name="isSoon(item) ? 'hourglass' : 'check'" /><span dir="auto">{{ item.course.title }}</span></li>
        <li v-if="more > 0" class="s-muted">{{ t('and {count} more', { count: more }) }}</li>
      </ul>
      <PathPrice class="total" :path="path" />
    </div>
  </component>
</template>

<style scoped>
.card { position: relative; display: flex; flex-direction: column; }
.covers { display: flex; border-bottom: 4px solid var(--color-line); }
.covers > * { flex: 1; min-width: 0; }
.covers > * + * { border-inline-start: 4px solid var(--color-line); }
.state { position: absolute; top: .75rem; inset-inline-end: .75rem; box-shadow: 0 0 0 3px var(--color-line); }
.body { display: flex; flex: 1; flex-direction: column; gap: .8rem; padding: 1.15rem 1.35rem 1.4rem; }
.body p { margin: 0; line-height: 1.6; }
ul { display: grid; gap: .5rem; margin: 0; padding: 0; list-style: none; line-height: 1.4; }
li { display: flex; align-items: baseline; gap: .6rem; }
li svg { flex: none; color: var(--color-ok); }
.body .total { margin-top: auto; padding-top: .3rem; line-height: 1.1; }
</style>
