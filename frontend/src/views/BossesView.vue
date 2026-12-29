<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import BossFilm from '@/components/pixel/BossFilm.vue'
import BossSprite from '@/components/pixel/BossSprite.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { BOSSES, bossOf, type Boss } from '@/lib/bosses'
import { formatDate } from '@/lib/format'
import { t } from '@/lib/i18n'
import { loadBosses, type MetBoss } from '@/lib/paths'
import { SCENES } from '@/lib/sprites'

/** Every boss there is: the beaten ones in colour with their film, those that wait in a course as a shadow, and the rest. */
const met = ref<MetBoss[] | null>(null)
const failed = ref(false)
const film = ref<{ boss: Boss; title: string } | null>(null)
onMounted(() => loadBosses().then((list) => (met.value = list)).catch(() => (failed.value = true)))

const all = computed(() => (met.value ?? []).map((item) => ({ ...item, boss: bossOf(item.boss, item.courseId) })))
/** The same boss may stand in two courses. It is one page of the collection, beaten when one of them is. */
const once = (list: typeof all.value) => [...new Map(list.map((item) => [item.boss.id, item])).values()]
const beaten = computed(() => once(all.value.filter((item) => item.beatenAt)))
const have = computed(() => new Set(beaten.value.map((item) => item.boss.id)))
const waiting = computed(() => once(all.value.filter((item) => !item.beatenAt && !have.value.has(item.boss.id))))
const unknown = computed(() => BOSSES.filter((boss) => !all.value.some((item) => item.boss.id === boss.id)))
</script>

<template>
  <section class="s-section">
    <div class="s-container">
      <RouterLink to="/paths" class="s-back"><PixelIcon name="left" />{{ t('All paths') }}</RouterLink>
      <h1 class="s-h1 top">{{ t('My bosses') }}</h1>
      <p class="s-lead">{{ t('Every course ends with a boss. Get its project approved, and the boss is yours.') }}</p>
      <p><RouterLink to="/monsters" class="s-accent">{{ t('The small monsters are in the monster album') }}</RouterLink></p>

      <div v-if="failed" class="s-card s-empty gap"><PixelMascot /><b>{{ t('Your bosses couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</div>
      <div v-else-if="!met" class="s-skeleton gap" style="height: 20rem" />
      <template v-else>
        <p class="count"><b>{{ beaten.length }}</b> {{ t('of {total}', { total: BOSSES.length }) }}</p>
        <div class="s-progress" role="progressbar" :aria-label="t('Bosses in the collection')" :aria-valuenow="beaten.length" aria-valuemin="0" :aria-valuemax="BOSSES.length"><span :style="{ width: `${(100 * beaten.length) / BOSSES.length}%` }" /></div>

        <h2 class="s-h2 title">{{ t('Beaten') }}</h2>
        <ul v-if="beaten.length" class="grid">
          <li v-for="item in beaten" :key="item.boss.id" class="s-card won" :style="{ '--glow': SCENES[item.boss.scene].glow }">
            <div class="den"><BossSprite :boss="item.boss.id" :scale="3" /></div>
            <b>{{ t(item.boss.name) }}</b>
            <span class="s-small s-muted"><bdi>{{ item.courseTitle }}</bdi>{{ t(', ') }}{{ formatDate(item.beatenAt!) }}</span>
            <button type="button" class="s-btn s-btn-sm" @click="film = { boss: item.boss, title: item.courseTitle }"><PixelIcon name="play" />{{ t('Watch it fall') }}</button>
          </li>
        </ul>
        <p v-else class="s-muted">{{ t('None yet. Your first one is waiting for you.') }}</p>

        <template v-if="waiting.length">
          <h2 class="s-h2 title">{{ t('Waiting in the courses') }}</h2>
          <ul class="grid">
            <li v-for="item in waiting" :key="item.boss.id" class="s-card">
              <div class="den"><BossSprite :boss="item.boss.id" :scale="3" ink="#0d061c" /></div>
              <b>{{ t(item.boss.name) }}</b>
              <RouterLink :to="{ name: 'boss', params: { courseId: item.courseId } }" class="s-small s-accent" dir="auto">{{ item.courseTitle }}</RouterLink>
            </li>
          </ul>
        </template>

        <template v-if="unknown.length">
          <h2 class="s-h2 title">{{ t('Not met yet') }}</h2>
          <ul class="grid small" :aria-label="t('Not met yet')">
            <li v-for="boss in unknown" :key="boss.id" class="s-card"><div class="den"><BossSprite :boss="boss.id" :scale="1.25" ink="#0d061c" /></div></li>
          </ul>
        </template>
      </template>
    </div>
  </section>
  <BossFilm v-if="film" :boss="film.boss" :title="film.title" @close="film = null" />
</template>

<style scoped>
.top { margin-top: 1.25rem; }
.gap { margin-top: 2rem; }
.count { margin: 1.75rem 0 .5rem; font-family: var(--font-pixel); font-size: 1.7rem; line-height: 1; }
.count b { color: var(--color-gold); font-size: 3.2rem; font-weight: 600; }
.s-progress { max-width: 34rem; }
.title { margin: 3rem 0 1.25rem; }
.grid { list-style: none; margin: 0; padding: 0; display: grid; gap: 1.5rem; grid-template-columns: repeat(auto-fill, minmax(min(17rem, 100%), 1fr)); }
.grid.small { gap: 1rem; grid-template-columns: repeat(auto-fill, minmax(7rem, 1fr)); }
.grid li { display: flex; flex-direction: column; align-items: center; gap: .45rem; min-width: 0; padding: 0 1rem 1.1rem; text-align: center; }
.grid.small li { padding: 0; }
.den { box-sizing: border-box; display: grid; place-items: end center; width: calc(100% + 2rem); height: 13.5rem; margin: 0 -1rem .6rem; padding-bottom: 1rem; background: #33206b; border-bottom: 4px solid var(--color-line); }
.small .den { width: 100%; height: 6.5rem; margin: 0; border: 0; padding-bottom: .8rem; background: #24154a; }
.won .den { background: linear-gradient(color-mix(in srgb, var(--glow) 45%, #24134c) 0 45%, color-mix(in srgb, var(--glow) 75%, #24134c) 45% 80%, var(--glow) 80%); }
.grid b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.5rem; line-height: 1.15; }
.grid .s-btn { margin-top: .4rem; }
</style>
