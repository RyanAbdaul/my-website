<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import BossSprite from '@/components/pixel/BossSprite.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { PATH_NEWS } from '@/lib/courseStatus'
import { bossOf } from '@/lib/bosses'
import { plural, t } from '@/lib/i18n'
import { isSoon, sceneOf, type Path } from '@/lib/paths'
import PathPrice from './PathPrice.vue'
import { SCENES } from '@/lib/sprites'

/** A path as a strip of its lands, each with its boss: a shadow until it is beaten. */
const props = defineProps<{ path: Path }>()
const news = computed(() => PATH_NEWS[props.path.status])
/** Its map doesn't open yet, so the card leads nowhere. */
const closed = computed(() => props.path.status === 'COMING_SOON')
const lands = computed(() => props.path.courses.map((item, n) => ({ id: item.course.id, glow: SCENES[sceneOf(item.scene, n)].glow, boss: bossOf(item.boss, item.course.id), beaten: !!item.beatenAt, awake: item.hasProject })))
const videos = computed(() => props.path.courses.reduce((sum, { course }) => sum + course.lessonCount, 0))
const soon = computed(() => props.path.courses.filter(isSoon).length)
const bosses = computed(() => lands.value.filter((land) => land.awake).length)
const beaten = computed(() => lands.value.filter((land) => land.beaten).length)
</script>

<template>
  <component :is="closed ? 'div' : RouterLink" v-bind="closed ? {} : { to: { name: 'path', params: { pathId: path.id } } }" class="s-card card" :class="{ 's-card-link': !closed, closed }">
    <div class="strip" aria-hidden="true">
      <span v-for="land in lands.slice(0, 5)" :key="land.id" :style="{ '--glow': land.glow }"><BossSprite :boss="land.boss.id" :ink="land.beaten ? undefined : '#0d061c'" still /></span>
      <i class="road" />
    </div>
    <span v-if="news" class="s-chip state" :class="news.chip"><PixelIcon v-if="closed" name="lock" />{{ t(news.label) }}</span>
    <div class="body">
      <h3 class="s-h2" dir="auto">{{ path.title }}</h3>
      <p v-if="path.description" class="s-muted" dir="auto">{{ path.description }}</p>
      <p v-if="news" class="s-small">{{ t(news.text) }}</p>
      <PathPrice v-if="!closed" :path="path" />
      <p class="facts"><span>{{ plural(path.courses.length, 'course') }}</span><span v-if="videos">{{ plural(videos, 'video') }}</span><span v-if="soon">{{ t('{count} coming soon', { count: soon }) }}</span><span v-if="beaten" class="won">{{ t('{beaten} of {total} bosses', { beaten, total: bosses }) }}</span><b v-if="!closed">{{ t('Open the map') }}</b></p>
    </div>
  </component>
</template>

<style scoped>
.card { position: relative; display: flex; flex-direction: column; }
.state { position: absolute; top: .75rem; inset-inline-end: .75rem; display: inline-flex; align-items: center; gap: .4rem; box-shadow: 0 0 0 3px var(--color-line); }
.closed .strip span { filter: brightness(.55); }
.strip { position: relative; display: flex; height: 9.5rem; border-bottom: 4px solid var(--color-line); background: #24134c; }
.strip span { --ground: color-mix(in srgb, var(--glow) 55%, #1c0f3a); flex: 1; min-width: 0; display: grid; place-items: end center; padding: 0 .4rem 1.6rem; background: conic-gradient(color-mix(in srgb, var(--ground) 91%, #000) 25%, var(--ground) 0 50%, color-mix(in srgb, var(--ground) 91%, #000) 0 75%, var(--ground) 0) 0 0 / 32px 32px; }
.strip span + span { border-inline-start: 4px solid var(--color-line); }
.strip svg { width: min(100%, 8.5rem); height: auto; }
.road { position: absolute; inset: auto 0 .7rem; height: 6px; background: repeating-linear-gradient(90deg, var(--color-gold) 0 6px, transparent 6px 14px); }
.body { display: flex; flex: 1; flex-direction: column; gap: .7rem; padding: 1.15rem 1.35rem 1.4rem; }
.body p { margin: 0; line-height: 1.6; }
.facts { display: flex; flex-wrap: wrap; align-items: center; gap: .4rem 1.25rem; margin-top: auto !important; padding-top: .3rem; color: var(--color-muted-ink); font-family: var(--font-pixel); font-weight: 450; font-size: 1.25rem; line-height: 1.1 !important; }
.facts .won { color: var(--color-ok); }
.facts b { margin-inline-start: auto; color: var(--color-gold); font-weight: 500; font-size: 1.4rem; }
</style>
