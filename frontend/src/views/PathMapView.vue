<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BossSprite from '@/components/pixel/BossSprite.vue'
import PathLand from '@/components/pixel/PathLand.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PathPrice from '@/components/site/PathPrice.vue'
import { api } from '@/lib/api'
import { isAdmin, isSignedIn } from '@/lib/auth'
import { PATH_NEWS } from '@/lib/courseStatus'
import { bossOf, type Boss } from '@/lib/bosses'
import { isSolved, monsterFor } from '@/lib/duel'
import { duration } from '@/lib/format'
import { t } from '@/lib/i18n'
import { MONSTERS } from '@/lib/monsters'
import { whereNow } from '@/lib/pathMap'
import { isPackage, isSoon, loadPath, pageOf, sceneOf, type Path, type PathCourse } from '@/lib/paths'
import { SCENES, type SceneName } from '@/lib/sprites'
import type { BoardCourse, BoardTask, CourseProgress, Lesson, MyCourse, Section } from '@/lib/types'

/** A path on the whole page: one long map, with a land for every course. */
type Region = { item: PathCourse; boss: Boss; scene: SceneName; sections: Section[]; lessons: Lesson[]; mine: boolean; done: Set<string>; lastLessonId: string | null }
const route = useRoute()
const router = useRouter()
const path = ref<Path | null>(null)
const regions = ref<Region[]>([])
const tasks = ref(new Map<string, BoardTask[]>())
const ready = ref(false)
const failed = ref(false)

onMounted(async () => {
  try {
    path.value = await loadPath(String(route.params.pathId))
    if (isPackage(path.value)) return void router.replace(pageOf(path.value)) // It has no map.
    document.title = `${path.value.title} · Ryan Abdaul`
    const [mine, board, outlines] = await Promise.all([
      isSignedIn.value ? api<MyCourse[]>('/enrollments/me').catch(() => []) : [],
      isSignedIn.value ? api<BoardCourse[]>('/assignments/board').catch(() => []) : [],
      Promise.all(path.value.courses.map((item) => (isSoon(item) ? [] : api<Section[]>(`/courses/${item.course.id}/curriculum`).catch(() => [])))),
    ])
    const have = new Set(mine.map((item) => item.course.id))
    const progress = await Promise.all(path.value.courses.map(({ course }) => (have.has(course.id) ? api<CourseProgress>(`/progress/course/${course.id}/me`).catch(() => null) : null)))
    tasks.value = new Map(board.flatMap((course) => course.classes.map((item) => [item.lessonId, item.assignments])))
    regions.value = path.value.courses.map((item, n) => ({
      item, boss: bossOf(item.boss, item.course.id), scene: sceneOf(item.scene, n), sections: outlines[n]!, lessons: outlines[n]!.flatMap((section) => section.units.flatMap((unit) => unit.lessons)),
      mine: have.has(item.course.id), done: new Set(progress[n]?.completedLessonIds ?? []), lastLessonId: progress[n]?.lastLessonId ?? null,
    }))
    ready.value = true
    await nextTick()
    toHim('instant')
  } catch {
    failed.value = true
  }
})

// ------------------------------------------------------------ the size of the map
const map = ref<HTMLElement>()
const width = ref(document.documentElement.clientWidth)
let observer: ResizeObserver | undefined
onMounted(() => {
  observer = new ResizeObserver(() => map.value && (width.value = map.value.clientWidth))
  observer.observe(map.value!)
})
onBeforeUnmount(() => observer?.disconnect())

// ------------------------------------------------------------ where he is
const now = computed(() => whereNow(regions.value.map(({ lessons, done, lastLessonId, mine, item }) => ({ lessons, done, lastLessonId, mine, beaten: !!item.beatenAt, hasBoss: item.hasProject }))))
const nameOf = ({ item }: Region) => (isSoon(item) ? `${item.course.title}${t(', ')}${t('Coming soon')}` : item.course.title)
const landOf = (n: number) => map.value?.querySelectorAll<HTMLElement>('.land')[n]
function toLand(n: number) {
  landOf(n)?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}
function toHim(behavior: ScrollBehavior = 'smooth') {
  // At the very start there is nothing to look for further down.
  if (!now.value.course && now.value.stop === null) return window.scrollTo({ top: 0, behavior })
  const land = landOf(now.value.course)
  const stop = now.value.stop === null ? undefined : land?.querySelectorAll('.node')[now.value.stop] ?? land?.querySelector('.boss')
  ;(stop ?? land)?.scrollIntoView({ behavior, block: stop ? 'center' : 'start' })
}
const totals = computed(() => ({
  videos: regions.value.reduce((sum, region) => sum + region.lessons.length, 0),
  done: regions.value.reduce((sum, region) => sum + region.lessons.filter((lesson) => region.done.has(lesson.id)).length, 0),
  bosses: regions.value.filter((region) => region.item.hasProject).length,
  beaten: regions.value.filter((region) => region.item.beatenAt).length,
}))
const percent = computed(() => (totals.value.videos ? Math.round((100 * totals.value.done) / totals.value.videos) : 0))

// ------------------------------------------------------------ what was tapped
const chosen = ref<{ region: Region; lesson: Lesson | null } | null>(null)
const chosenId = computed(() => (chosen.value ? chosen.value.lesson?.id ?? `boss ${chosen.value.region.item.course.id}` : null))
function choose(region: Region, what: Lesson | 'boss') {
  const lesson = what === 'boss' ? null : what
  const id = lesson?.id ?? `boss ${region.item.course.id}`
  chosen.value = chosenId.value === id ? null : { region, lesson }
}
const canWatch = (region: Region, lesson: Lesson) => region.mine || isAdmin.value || !lesson.locked
const fightOf = (lesson: Lesson) => {
  const own = tasks.value.get(lesson.id)
  return own?.length ? { monster: t(MONSTERS[monsterFor(lesson.id)]!.label), beaten: own.every(isSolved) } : null
}
const onKey = (event: KeyboardEvent) => event.key === 'Escape' && (chosen.value = null)
onMounted(() => window.addEventListener('keydown', onKey))
onBeforeUnmount(() => window.removeEventListener('keydown', onKey))
function leave() {
  void router.push('/paths')
}
</script>

<template>
  <main class="page">
    <div class="hud">
      <button type="button" class="s-btn s-btn-sm" @click="leave"><PixelIcon name="left" />{{ t('Paths') }}</button>
      <div class="title">
        <h1 dir="auto">{{ path?.title }}</h1>
        <span v-if="path && PATH_NEWS[path.status]" class="s-chip state" :class="PATH_NEWS[path.status]!.chip" :title="t(PATH_NEWS[path.status]!.text)">{{ t(PATH_NEWS[path.status]!.label) }}</span>
        <div v-if="ready" class="s-progress" role="progressbar" :aria-label="t('{percent}% complete', { percent })" :aria-valuenow="percent" aria-valuemin="0" aria-valuemax="100"><span :style="{ width: `${percent}%` }" /></div>
      </div>
      <RouterLink v-if="ready && totals.bosses" to="/bosses" class="trophies" :title="t('My bosses')"><PixelIcon name="star" :scale="2" />{{ t('{beaten} of {total} bosses', { beaten: totals.beaten, total: totals.bosses }) }}</RouterLink>
    </div>

    <div v-if="ready && path && path.price && !path.owned" class="deal">
      <PathPrice :path="path" />
      <RouterLink :to="{ name: 'path-offer', params: { pathId: path.id } }" class="s-btn s-btn-sm s-btn-primary">{{ path.forSale ? t('Get the whole path') : t('What is in it') }}</RouterLink>
    </div>

    <div ref="map" class="map">
      <div v-if="failed" class="s-empty lost">
        <PixelMascot /><b>{{ t('This path couldn\'t be found') }}</b>
        <RouterLink to="/paths" class="s-btn" style="margin-top: 1rem">{{ t('All paths') }}</RouterLink>
      </div>
      <div v-else-if="!ready" class="lost" role="status"><PixelMascot pose="read" /><p>{{ t('Drawing the map…') }}</p></div>
      <template v-else>
        <PathLand
          v-for="(region, n) in regions" :key="region.item.course.id" :item="region.item" :number="n + 1" :boss="region.boss" :scene="region.scene" :sections="region.sections" :width="width"
          :mine="region.mine" :done="region.done" :tasks="tasks" :here="now.course === n ? now.stop : undefined" :chosen="chosenId" @choose="(what) => choose(region, what)"
        />
        <div v-if="!regions.length" class="s-empty lost"><PixelMascot /><b>{{ t('No courses here yet') }}</b>{{ t('New courses are on the way.') }}</div>
      </template>
    </div>

    <div v-if="ready && regions.length" class="dock">
      <Transition name="rise">
        <div v-if="chosen" :key="chosenId!" class="s-card pick" role="region" :aria-label="t('What you picked')">
          <template v-if="chosen.lesson">
            <div class="words">
              <b dir="auto">{{ chosen.lesson.title }}</b>
              <span>{{ [chosen.region.done.has(chosen.lesson.id) ? t('Watched') : chosen.lesson.locked ? t('Locked') : '', duration(chosen.lesson.durationMinutes)].filter(Boolean).join(t(', ')) }}</span>
            </div>
            <RouterLink v-if="canWatch(chosen.region, chosen.lesson)" :to="{ name: 'course-content', params: { courseId: chosen.region.item.course.id }, query: { lesson: chosen.lesson.id } }" class="s-btn s-btn-sm s-btn-primary"><PixelIcon name="play" />{{ t('Watch') }}</RouterLink>
            <RouterLink v-else :to="`/courses/${chosen.region.item.course.id}`" class="s-btn s-btn-sm s-btn-primary">{{ t('Open the gate') }}</RouterLink>
            <RouterLink v-if="fightOf(chosen.lesson)" :to="{ name: 'assignment', params: { lessonId: chosen.lesson.id } }" class="s-btn s-btn-sm">{{ fightOf(chosen.lesson)!.beaten ? t('{monster}: beaten', { monster: fightOf(chosen.lesson)!.monster }) : t('Fight {monster}', { monster: fightOf(chosen.lesson)!.monster }) }}</RouterLink>
          </template>
          <template v-else>
            <div class="words"><b>{{ t(chosen.region.boss.name) }}</b><span>{{ chosen.region.item.beatenAt ? t('It is in your collection now.') : `“${t(chosen.region.boss.taunt)}”` }}</span></div>
            <RouterLink :to="{ name: 'boss', params: { courseId: chosen.region.item.course.id } }" class="s-btn s-btn-sm s-btn-primary">{{ chosen.region.item.beatenAt ? t('Watch it fall') : t('To the boss') }}</RouterLink>
          </template>
          <button type="button" class="shut" :aria-label="t('Close')" @click="chosen = null"><PixelIcon name="close" :scale="2" /></button>
        </div>
      </Transition>
      <nav class="lands" :aria-label="t('Courses of this path')">
        <button v-for="(region, n) in regions" :key="region.item.course.id" type="button" class="jump" :class="{ now: now.course === n, won: region.item.beatenAt, soon: isSoon(region.item) }" :style="{ '--glow': SCENES[region.scene].glow }" :title="nameOf(region)" :aria-label="nameOf(region)" @click="toLand(n)">
          <BossSprite :boss="region.boss.id" :ink="region.item.beatenAt ? undefined : '#0d061c'" still /><i>{{ n + 1 }}</i><PixelIcon v-if="isSoon(region.item)" name="lock" class="bolt" />
        </button>
        <button type="button" class="s-btn s-btn-sm me" @click="toHim()">{{ t('Where am I?') }}</button>
      </nav>
    </div>
  </main>
</template>

<style scoped>
.page { min-height: 100dvh; background: var(--color-well); }
.hud { position: sticky; top: 0; z-index: 20; display: flex; align-items: center; gap: 1rem; padding: .7rem 1rem; background: var(--color-canvas); border-bottom: 4px solid var(--color-line); }
.hud > .s-btn { flex: none; }
.title { flex: 1; min-width: 0; display: flex; align-items: center; gap: .5rem 1.25rem; }
h1 { flex: 0 1 auto; min-width: 0; margin: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; font-family: var(--font-pixel); font-weight: 600; font-size: 1.7rem; line-height: 1.15; }
.title .state { flex: none; justify-self: start; }
.title .s-progress { flex: 1 1 8rem; max-width: 20rem; }
.trophies { flex: none; display: inline-flex; align-items: center; gap: .5rem; color: var(--color-gold); text-decoration: none; font-family: var(--font-pixel); font-weight: 500; font-size: 1.3rem; line-height: 1; }
/* It scrolls away: the map is what the page is for. */
.deal { display: flex; flex-wrap: wrap; align-items: center; justify-content: center; gap: .6rem 1.5rem; padding: .7rem 1rem .9rem; background: var(--color-surface); border-bottom: 4px solid var(--color-line); }
.map { min-height: 70vh; overflow: hidden; }
.map :deep(.land) { scroll-margin-top: 4.25rem; }
.lost { display: grid; justify-items: center; align-content: center; min-height: 70vh; font-family: var(--font-pixel); font-size: 1.4rem; }
/* The road goes on under it. */
.dock { position: sticky; bottom: 0; z-index: 20; }
.lands { display: flex; align-items: center; gap: .85rem; overflow-x: auto; padding: .7rem 1rem max(.7rem, env(safe-area-inset-bottom)); background: var(--color-canvas); border-top: 4px solid var(--color-line); scrollbar-width: none; }
.jump { --px: 3px; position: relative; flex: none; display: grid; place-items: center; width: 62px; height: 52px; padding: 5px; border: 0; background: color-mix(in srgb, var(--glow) 65%, #24134c); box-shadow: var(--outline); }
.jump svg { width: 100%; height: 100%; }
.jump i { position: absolute; bottom: -2px; inset-inline-end: 2px; color: #fff; font-family: var(--font-pixel); font-style: normal; font-weight: 600; font-size: 1.15rem; line-height: 1; text-shadow: 0 2px 0 #000, 2px 0 0 #000, -2px 0 0 #000, 0 -2px 0 #000; }
.jump.soon { background: #33265a; }
.jump .bolt { position: absolute; top: 4px; inset-inline-start: 4px; width: 16px; height: 16px; color: var(--color-gold); }
.jump:hover, .jump.now { --line-color: var(--color-gold); }
.me { flex: none; margin-inline-start: auto; }
.pick { position: absolute; inset-inline: 0; bottom: calc(100% + 1rem); display: flex; flex-wrap: wrap; align-items: center; gap: .75rem 1rem; width: max-content; max-width: min(46rem, 100% - 2rem); box-sizing: border-box; margin-inline: auto; padding: .9rem 3.25rem 1.05rem 1.1rem; }
.pick:dir(rtl) { padding: .9rem 1.1rem 1.05rem 3.25rem; }
.words { display: grid; gap: .2rem; min-width: min(14rem, 100%); flex: 1 1 14rem; }
.words b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.4rem; line-height: 1.15; }
.words span { color: var(--color-muted-ink); font-size: .92rem; line-height: 1.45; }
.shut { position: absolute; top: .55rem; inset-inline-end: .55rem; display: grid; place-items: center; width: 2.4rem; height: 2.4rem; padding: 0; border: 0; background: none; color: var(--color-muted-ink); }
.shut:hover { color: var(--color-gold); }
.rise-enter-active { animation: rise .16s steps(4); }
@keyframes rise { from { transform: translateY(24px); opacity: 0; } }
/* The card is as wide as what is in it. A percentage would count as nothing there, and the buttons would run over the edge. */
@media (min-width: 701px) { .pick { flex-wrap: nowrap; } .pick .s-btn { flex: none; } .words { min-width: 14rem; } }
@media (max-width: 700px) {
  .hud { gap: .7rem; padding: .55rem .7rem; }
  .title { display: grid; }
  .title .s-progress { max-width: none; }
  h1 { font-size: 1.3rem; }
  .trophies { font-size: 1.1rem; }
  .pick { width: auto; }
}
</style>
