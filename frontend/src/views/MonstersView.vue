<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import MonsterSprite from '@/components/pixel/MonsterSprite.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { isSolved, monsterFor } from '@/lib/duel'
import { t } from '@/lib/i18n'
import { MONSTERS } from '@/lib/monsters'
import type { BoardCourse } from '@/lib/types'

/** Every monster there is: the beaten ones in colour, the ones that wait in the student's courses as a shadow. */
type Met = { lessonId: string; title: string }
const courses = ref<BoardCourse[] | null>(null)
const failed = ref(false)
onMounted(() => api<BoardCourse[]>('/assignments/board').then((list) => (courses.value = list)).catch(() => (failed.value = true)))

const album = computed(() => {
  const pages = MONSTERS.map((monster, id) => ({ id, name: monster.label, beaten: [] as Met[], waiting: [] as Met[] }))
  for (const item of courses.value?.flatMap((course) => course.classes) ?? []) {
    pages[monsterFor(item.lessonId)]![item.assignments.every(isSolved) ? 'beaten' : 'waiting'].push(item)
  }
  return pages
})
const beaten = computed(() => album.value.filter((page) => page.beaten.length))
const waiting = computed(() => album.value.filter((page) => !page.beaten.length && page.waiting.length))
const unknown = computed(() => album.value.filter((page) => !page.beaten.length && !page.waiting.length))
</script>

<template>
  <section class="s-section">
    <div class="s-container">
      <RouterLink to="/assignments" class="s-back"><PixelIcon name="left" />{{ t('All assignments') }}</RouterLink>
      <h1 class="s-h1 top">{{ t('Monster album') }}</h1>
      <p class="s-lead">{{ t('Get every answer of a class approved, and its monster moves in here.') }}</p>
      <p><RouterLink to="/bosses" class="s-accent">{{ t('The big bosses have a place of their own') }}</RouterLink></p>

      <div v-if="failed" class="s-card s-empty gap"><PixelMascot /><b>{{ t('The album couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</div>
      <div v-else-if="!courses" class="s-skeleton gap" style="height: 20rem" />
      <template v-else>
        <p class="count"><b>{{ beaten.length }}</b> {{ t('of {total}', { total: MONSTERS.length }) }}</p>
        <div class="s-progress" role="progressbar" :aria-label="t('Monsters in the album')" :aria-valuenow="beaten.length" aria-valuemin="0" :aria-valuemax="MONSTERS.length"><span :style="{ width: `${(100 * beaten.length) / MONSTERS.length}%` }" /></div>

        <h2 class="s-h2 title">{{ t('Beaten') }}</h2>
        <ul v-if="beaten.length" class="grid">
          <li v-for="page in beaten" :key="page.id" class="s-card won">
            <div class="den"><MonsterSprite :monster="page.id" :scale="3" /></div>
            <b>{{ t(page.name) }}</b>
            <RouterLink :to="{ name: 'assignment', params: { lessonId: page.beaten[0]!.lessonId } }" class="s-small s-accent" dir="auto">{{ page.beaten[0]!.title }}</RouterLink>
          </li>
        </ul>
        <p v-else class="s-muted">{{ t('Nobody yet. The first one is waiting for you below.') }}</p>

        <template v-if="waiting.length">
          <h2 class="s-h2 title">{{ t('Waiting in your courses') }}</h2>
          <ul class="grid">
            <li v-for="page in waiting" :key="page.id" class="s-card">
              <div class="den"><MonsterSprite :monster="page.id" :scale="3" ink="#0d061c" /></div>
              <b>{{ t(page.name) }}</b>
              <RouterLink :to="{ name: 'assignment', params: { lessonId: page.waiting[0]!.lessonId } }" class="s-small s-accent" dir="auto">{{ page.waiting[0]!.title }}</RouterLink>
            </li>
          </ul>
        </template>

        <h2 class="s-h2 title">{{ t('Not met yet') }}</h2>
        <ul class="grid small" :aria-label="t('Not met yet')">
          <li v-for="page in unknown" :key="page.id" class="s-card"><div class="den"><MonsterSprite :monster="page.id" ink="#0d061c" /></div></li>
        </ul>
      </template>
    </div>
  </section>
</template>

<style scoped>
.top { margin-top: 1.25rem; }
.gap { margin-top: 2rem; }
.count { margin: 1.75rem 0 .5rem; font-family: var(--font-pixel); font-size: 1.7rem; line-height: 1; }
.count b { color: var(--color-gold); font-size: 3.2rem; font-weight: 600; }
.s-progress { max-width: 34rem; }
.title { margin: 3rem 0 1.25rem; }
.grid { list-style: none; margin: 0; padding: 0; display: grid; gap: 1.25rem; grid-template-columns: repeat(auto-fill, minmax(min(10.5rem, 45%), 1fr)); }
.grid.small { gap: 1rem; grid-template-columns: repeat(auto-fill, minmax(5.5rem, 1fr)); }
.grid li { display: flex; flex-direction: column; gap: .35rem; min-width: 0; padding: 0 .8rem 1rem; text-align: center; }
.grid.small li { padding: 0; }
.den { display: grid; place-items: end center; height: 7rem; margin: 0 -.8rem .5rem; padding-bottom: .8rem; background: #33206b; border-bottom: 4px solid var(--color-line); }
.small .den { height: 4.75rem; margin: 0; border: 0; padding-bottom: .7rem; background: #24154a; }
.won .den { background: linear-gradient(#5a2cb0 0 55%, #6a35c9 55% 80%, #7a45d8 80%); }
.grid b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.3rem; line-height: 1.15; }
.grid a { line-height: 1.4; }
</style>
