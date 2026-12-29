<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import CourseMap from '@/components/pixel/CourseMap.vue'
import CurriculumList from '@/components/site/CurriculumList.vue'
import VideoFrame from '@/components/site/VideoFrame.vue'
import CourseCover from '@/components/pixel/CourseCover.vue'
import PathPrice from '@/components/site/PathPrice.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import BossLair from '@/components/pixel/BossLair.vue'
import { api } from '@/lib/api'
import { currentUser, isAdmin, isSignedIn } from '@/lib/auth'
import { coursePrice, duration, formatDate, isFree } from '@/lib/format'
import { plural, t } from '@/lib/i18n'
import { STATUS_NEWS } from '@/lib/courseStatus'
import { bossOf } from '@/lib/bosses'
import { isBeaten, isPackage, loadPaths, loadProject, sceneOf, type CourseProject, type Path } from '@/lib/paths'
import type { Course, CourseProgress, Lesson, MyPayment, Review, Section } from '@/lib/types'

const route = useRoute()
const router = useRouter()
const courseId = String(route.params.courseId)

const course = ref<Course | null>(null)
const sections = ref<Section[]>([])
const reviews = ref<Review[]>([])
const enrolled = ref(false)
const payments = ref<MyPayment[]>([])
const notFound = ref(false)
const busy = ref(false)
const actionError = ref('')
const code = ref('')
const showCode = ref(false)
const preview = ref<Lesson | null>(null)
const review = ref({ rating: 5, comment: '' })
const reviewDone = ref(false)

const free = computed(() => !!course.value && isFree(course.value))
/** It has no price of its own: only a path opens it. */
const onlyWithPath = computed(() => !!course.value && !free.value && Number(course.value.price) === 0)
/** Paths and packages with this course that can be bought. */
const offers = ref<Path[]>([])
onMounted(() => loadPaths().then((list) => (offers.value = list.filter((path) => path.forSale && !path.owned && path.courses.some((item) => item.course.id === courseId)))).catch(() => undefined))
const news = computed(() => course.value && STATUS_NEWS[course.value.status])
const pending = computed(() => payments.value.find((p) => p.courseId === courseId && p.status === 'PENDING'))
const rejected = computed(() => {
  const latest = payments.value.find((p) => p.courseId === courseId)
  return latest && (latest.status === 'REJECTED' || latest.status === 'REFUNDED') ? latest : undefined
})
const sectionCount = computed(() => sections.value.length)
const rating = computed(() => (reviews.value.length ? reviews.value.reduce((sum, r) => sum + r.rating, 0) / reviews.value.length : 0))
const freeLessons = computed(() => sections.value.flatMap((s) => s.units.flatMap((u) => u.lessons)).filter((l) => l.free))
const alreadyReviewed = computed(() => !!currentUser.value?.name && reviews.value.some((r) => r.studentName === currentUser.value?.name))
const signInLink = computed(() => ({ path: '/auth', query: { mode: 'register', redirect: route.fullPath } }))

onMounted(async () => {
  try {
    const [details, outline, list] = await Promise.all([
      api<Course>(`/courses/${courseId}`),
      api<Section[]>(`/courses/${courseId}/curriculum`).catch(() => []),
      api<Review[]>(`/courses/${courseId}/reviews`).catch(() => []),
    ])
    course.value = details
    sections.value = outline
    reviews.value = list
    document.title = `${details.title} · Ryan Abdaul`
  } catch {
    notFound.value = true
    return
  }
  if (isSignedIn.value) {
    const [isEnrolled, mine] = await Promise.all([
      api<boolean>(`/enrollments/courses/${courseId}/me`).catch(() => false),
      api<MyPayment[]>('/payments/me').catch(() => []),
    ])
    enrolled.value = isEnrolled
    payments.value = mine
    if (isEnrolled) progress.value = await api<CourseProgress>(`/progress/course/${courseId}/me`).catch(() => null)
  }
})

// ------------------------------------------------------------ the boss at the end
const project = ref<CourseProject | null>(null)
const boss = computed(() => bossOf(project.value?.boss, courseId))
onMounted(() => loadProject(courseId).then((found) => (project.value = found)).catch(() => undefined))

// ------------------------------------------------------------ the map
const progress = ref<CourseProgress | null>(null)
const completed = computed(() => new Set(progress.value?.completedLessonIds ?? []))
/** On a phone the map runs down the page: a piece of it first, the rest on demand. */
const narrow = window.matchMedia('(max-width: 760px)')
const phone = ref(narrow.matches)
const wholeMap = ref(false)
const onWidth = () => (phone.value = narrow.matches)
onMounted(() => narrow.addEventListener('change', onWidth))
onBeforeUnmount(() => narrow.removeEventListener('change', onWidth))
const buy = ref<HTMLElement>()
const toBuy = () => buy.value?.scrollIntoView({ behavior: 'smooth', block: 'center' })
/** What someone may watch opens; anything else shows how to get it. */
function visit(lesson: Lesson) {
  if (enrolled.value || isAdmin.value) void router.push({ name: 'course-content', params: { courseId }, query: { lesson: lesson.id } })
  else if (lesson.locked) toBuy()
  else preview.value = lesson
}

const onKey = (event: KeyboardEvent) => {
  if (event.key === 'Escape') preview.value = null
}
onMounted(() => document.addEventListener('keydown', onKey))
onBeforeUnmount(() => document.removeEventListener('keydown', onKey))

async function enrollFree() {
  busy.value = true
  actionError.value = ''
  try {
    await api(`/enrollments/courses/${courseId}/me`, { method: 'POST' })
    await router.push({ name: 'course-content', params: { courseId } })
  } catch (reason) {
    actionError.value = reason instanceof Error ? reason.message : t('Could not enroll.')
  } finally {
    busy.value = false
  }
}

async function redeem() {
  if (!code.value.trim()) return
  busy.value = true
  actionError.value = ''
  try {
    await api('/access-codes/redeem', { method: 'POST', body: JSON.stringify({ code: code.value.trim() }) })
    await router.push({ name: 'course-content', params: { courseId } })
  } catch (reason) {
    actionError.value = reason instanceof Error ? reason.message : t('This code could not be used.')
  } finally {
    busy.value = false
  }
}

async function submitReview() {
  try {
    const created = await api<Review>('/reviews', { method: 'POST', body: JSON.stringify({ courseId, ...review.value }) })
    reviews.value = [created, ...reviews.value]
    reviewDone.value = true
  } catch (reason) {
    actionError.value = reason instanceof Error ? reason.message : t('Could not save your review.')
  }
}
</script>

<template>
  <div v-if="notFound" class="s-narrow s-section s-empty">
    <PixelMascot />
    <b>{{ t('This course doesn\'t exist anymore') }}</b>
    <RouterLink to="/courses" class="s-btn" style="margin-top: 1rem">{{ t('Browse courses') }}</RouterLink>
  </div>

  <template v-else>
    <section class="top">
      <div class="s-container layout">
        <div class="intro">
          <RouterLink to="/courses" class="s-back"><PixelIcon name="left" />{{ t('All courses') }}</RouterLink>
          <div v-if="!course" class="s-skeleton" style="height: 220px; margin-top: 1rem" />
          <template v-else>
            <h1 class="s-h1" dir="auto">{{ course.title }}</h1>
            <p class="s-lead" dir="auto" style="white-space: pre-line">{{ course.description }}</p>
            <div class="facts">
              <span v-if="course.lessonCount"><PixelIcon name="play" />{{ plural(course.lessonCount, 'video') }}</span>
              <span v-if="course.totalMinutes"><PixelIcon name="clock" />{{ t('{time} total', { time: duration(course.totalMinutes) }) }}</span>
              <span v-if="sectionCount"><PixelIcon name="list" />{{ plural(sectionCount, 'section') }}</span>
              <span v-if="reviews.length"><PixelIcon name="star" />{{ rating.toFixed(1) }} ({{ reviews.length }})</span>
            </div>
          </template>
        </div>

        <aside v-if="course" ref="buy" class="s-card buy">
          <CourseCover :title="course.title" :image="course.thumbnailLink" class="thumb" />
          <div class="s-card-pad">
            <p v-if="enrolled" class="amount owned"><PixelIcon name="check" :scale="3" />{{ t('You\'re enrolled') }}</p>
            <p v-else class="amount" :class="{ free }">{{ coursePrice(course) }}</p>

            <div v-if="news" class="s-notice notice" :class="course.status === 'COMPLETED' ? 's-notice-ok' : 's-notice-warn'"><b>{{ t(news.label) }}</b>{{ t(news.text) }}</div>
            <template v-if="enrolled || isAdmin">
              <RouterLink :to="{ name: 'course-content', params: { courseId } }" class="s-btn s-btn-primary s-btn-block">{{ enrolled ? t('Continue learning') : t('Open course (admin)') }}</RouterLink>
            </template>
            <template v-else-if="pending">
              <div class="s-notice s-notice-warn notice"><b>{{ t('Payment under review') }}</b>{{ t('We received your {method} payment on {date}. You\'ll get access within 24–48 hours.', { method: pending.method === 'INSTAPAY' ? t('InstaPay') : t('Vodafone Cash'), date: formatDate(pending.createdAt) }) }}</div>
              <RouterLink :to="{ name: 'checkout', params: { courseId } }" class="s-btn s-btn-block">{{ t('Check the status') }}</RouterLink>
            </template>
            <template v-else-if="course.status === 'ON_HOLD'" />
            <p v-else-if="onlyWithPath" class="s-hint">{{ offers.length ? t('This course comes with a path. Get the path, and it opens with the others.') : t('This course comes with a path, and the path isn\'t on sale right now.') }}</p>
            <template v-else-if="!isSignedIn">
              <RouterLink :to="signInLink" class="s-btn s-btn-primary s-btn-block">{{ free ? t('Sign up to start free') : t('Sign up to buy') }}</RouterLink>
              <p class="s-hint" style="text-align: center">{{ t('Already have an account?') }} <RouterLink :to="{ path: '/auth', query: { mode: 'login', redirect: route.fullPath } }" class="s-accent">{{ t('Log in') }}</RouterLink></p>
            </template>
            <template v-else-if="free">
              <button class="s-btn s-btn-primary s-btn-block" :disabled="busy" @click="enrollFree">{{ busy ? t('Enrolling…') : t('Start learning for free') }}</button>
            </template>
            <template v-else>
              <div v-if="rejected" class="s-notice s-notice-danger notice"><b>{{ t('Your last payment wasn\'t accepted') }}</b><span dir="auto">{{ rejected.adminNote }}</span></div>
              <RouterLink :to="{ name: 'checkout', params: { courseId } }" class="s-btn s-btn-primary s-btn-block">{{ t('Buy course') }}</RouterLink>
              <p class="s-hint">{{ t('Transfer the price with InstaPay or Vodafone Cash, upload a screenshot, and the course opens once we approve it.') }}</p>
            </template>

            <div v-if="offers.length && !enrolled && !isAdmin && !free" class="offers">
              <p v-if="!onlyWithPath" class="s-label">{{ t('Or get it together with others') }}</p>
              <RouterLink v-for="offer in offers" :key="offer.id" :to="{ name: 'path-offer', params: { pathId: offer.id } }" class="offer">
                <b dir="auto">{{ offer.title }}</b>
                <span class="s-small s-muted">{{ isPackage(offer) ? t('Package') : t('Path') }}{{ t(', ') }}{{ plural(offer.courses.length, 'course') }}</span>
                <PathPrice :path="offer" small />
              </RouterLink>
            </div>

            <RouterLink v-if="freeLessons[0] && !enrolled && !isAdmin" :to="{ name: 'course-content', params: { courseId }, query: { lesson: freeLessons[0].id } }" class="s-btn s-btn-block" style="margin-top: .75rem"><PixelIcon name="play" />{{ t('Watch {videos} free', { videos: plural(freeLessons.length, 'video') }) }}</RouterLink>

            <div v-if="isSignedIn && !enrolled && !free && !pending" class="code">
              <button v-if="!showCode" class="link" @click="showCode = true">{{ t('Have an access code?') }}</button>
              <form v-else class="code-form" @submit.prevent="redeem">
                <label class="s-sr-only" for="access-code">{{ t('Access code') }}</label>
                <input id="access-code" v-model="code" class="s-input" placeholder="BASH-XXXX-XXXX" autocomplete="off" />
                <button class="s-btn s-btn-sm" :disabled="busy || !code.trim()">{{ t('Apply') }}</button>
              </form>
            </div>
            <p v-if="actionError" class="s-error" role="alert">{{ actionError }}</p>
          </div>
        </aside>
      </div>
    </section>

    <section v-if="sections.length" class="s-container content">
      <h2 class="s-h2">{{ t('What you\'ll watch') }}</h2>
      <div class="s-card world" :class="{ whole: wholeMap }">
        <CourseMap :key="phone ? 'phone' : 'wide'" :tall="phone" :sections="sections" :completed="completed" :current-id="progress?.lastLessonId" @open="visit" @gate="toBuy" @ending="router.push({ name: 'course-content', params: { courseId } })" />
        <button v-if="phone && !wholeMap" type="button" class="s-btn s-btn-sm more" @click="wholeMap = true">{{ t('Show the whole map') }}</button>
      </div>
      <CurriculumList :sections="sections" style="margin-top: 1.75rem" @preview="(lesson) => (preview = lesson)" />
    </section>

    <section v-if="project" class="s-container content">
      <h2 class="s-h2">{{ t('The boss at the end') }}</h2>
      <RouterLink :to="{ name: 'boss', params: { courseId } }" class="s-card s-card-link world lair">
        <BossLair class="fight" :boss="boss" :scene="project.scene ? sceneOf(project.scene) : boss.scene" :standing="isBeaten(project) ? 'beaten' : 'open'" />
        <span class="caption"><b>{{ isBeaten(project) ? t('{boss} is beaten!', { boss: t(boss.name) }) : t(boss.name) }}</b><span dir="auto">{{ project.title }}</span></span>
      </RouterLink>
    </section>

    <section id="reviews" class="s-container content">
      <h2 class="s-h2">{{ t('Reviews') }}</h2>
      <form v-if="enrolled && !reviewDone && !alreadyReviewed" class="s-card s-card-pad review-form" @submit.prevent="submitReview">
        <p class="s-label">{{ t('Rate this course') }}</p>
        <div class="stars" role="radiogroup" :aria-label="t('Rating')">
          <button v-for="n in 5" :key="n" type="button" role="radio" :aria-checked="review.rating === n" :aria-label="plural(n, 'star')" :class="{ on: n <= review.rating }" @click="review.rating = n"><PixelIcon name="star" :scale="3" /></button>
        </div>
        <label class="s-field" style="margin-top: .75rem"><span class="s-label">{{ t('What did you think? (optional)') }}</span><textarea v-model="review.comment" class="s-textarea" maxlength="4000" /></label>
        <button class="s-btn s-btn-sm s-btn-primary" style="margin-top: .75rem">{{ t('Post review') }}</button>
      </form>
      <p v-if="!reviews.length" class="s-muted">{{ t('No reviews yet.') }}</p>
      <div class="reviews">
        <article v-for="item in reviews" :key="item.id" class="s-card s-card-pad">
          <div class="stars small" :aria-label="t('{rating} out of 5', { rating: item.rating })"><span v-for="n in 5" :key="n" :class="{ on: n <= item.rating }"><PixelIcon name="star" /></span></div>
          <p v-if="item.comment" dir="auto" style="margin: .6rem 0 0; line-height: 1.6">{{ item.comment }}</p>
          <p class="s-small s-muted" style="margin: .75rem 0 0"><bdi>{{ item.studentName }}</bdi>{{ t(', ') }}{{ formatDate(item.createTime) }}</p>
        </article>
      </div>
    </section>

    <div v-if="preview" class="modal" role="dialog" aria-modal="true" :aria-label="preview.title" @click.self="preview = null">
      <div class="modal-box">
        <div class="modal-head"><b dir="auto">{{ preview.title }}</b><button class="s-btn s-btn-sm" @click="preview = null">{{ t('Close') }}</button></div>
        <VideoFrame :link="preview.videoLink" :title="preview.title" />
      </div>
    </div>
  </template>
</template>

<style scoped>
.top { border-bottom: 4px solid var(--color-line); background: var(--color-well); }
.layout { display: grid; grid-template-columns: minmax(0, 1fr) 23rem; gap: 3.5rem; padding-block: 2.5rem 4rem; align-items: start; }
.intro .s-h1 { margin-top: 1.5rem; font-size: clamp(3rem, 6vw, 4.75rem); }
.facts { display: flex; flex-wrap: wrap; gap: .8rem 1.75rem; margin-top: 1.75rem; font-family: var(--font-pixel); font-weight: 450; font-size: 1.4rem; line-height: 1; }
.facts span { display: inline-flex; align-items: center; gap: .55rem; }
.facts svg { color: var(--color-gold); }
.buy { position: sticky; top: 6.25rem; }
@media (max-width: 900px) { .layout { grid-template-columns: 1fr; gap: 2.5rem; } .buy { position: static; } }
.thumb { border-bottom: 4px solid var(--color-line); }
.amount { display: flex; align-items: center; gap: .8rem; margin: 0 0 1rem; font-family: var(--font-pixel); font-size: 3rem; font-weight: 600; line-height: 1; color: var(--color-gold); }
.amount.free, .amount.owned { color: var(--color-ok); }
.amount.owned { font-size: 2.1rem; }
.notice { margin-bottom: 1rem; }
.offers { display: grid; gap: .9rem; margin-top: 1.25rem; }
.offers .s-label { margin: 0; }
.offer { --px: 3px; --line-color: #8a72c8; display: grid; gap: .35rem; margin: 3px; padding: .8rem .95rem .9rem; background: var(--color-well); color: inherit; text-decoration: none; box-shadow: var(--outline); }
.offer:hover { --line-color: var(--color-gold); }
.offer > b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.35rem; line-height: 1.15; }
.code { margin-top: 1.25rem; padding-top: 1.1rem; border-top: 3px solid var(--color-line); }
.link { background: none; border: 0; padding: 0; color: var(--color-accent); font-size: .95rem; text-decoration: underline; text-decoration-thickness: 2px; text-underline-offset: 4px; }
.link:hover { color: var(--color-gold); }
.code-form { display: flex; gap: .5rem; align-items: center; }
.code-form .s-input { min-width: 0; padding: .6rem .8rem; text-transform: uppercase; }
.content { margin-top: 4rem; }
.content > * { max-width: 52rem; }
.content > .world { position: relative; max-width: none; margin: 1.5rem var(--px) 0; overflow: hidden; }
@media (max-width: 760px) {
  .world:not(.whole) { height: 30rem; }
  .world:not(.whole)::after { content: ''; position: absolute; inset: auto 0 0; height: 4.75rem; background: repeating-conic-gradient(var(--color-canvas) 0 25%, transparent 0 50%) 0 0 / 8px 8px, linear-gradient(transparent 0 35%, var(--color-canvas) 35%); pointer-events: none; }
  .more { position: absolute; z-index: 5; bottom: .6rem; inset-inline: 0; width: max-content; margin-inline: auto; }
}
.content > .lair { display: block; max-width: 52rem; }
.fight { height: clamp(13rem, 34vw, 20rem); }
.caption { display: flex; flex-wrap: wrap; justify-content: space-between; gap: .3rem 1.5rem; padding: .85rem 1.2rem 1rem; border-top: 4px solid var(--color-line); }
.caption b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.6rem; line-height: 1.1; }
.review-form { margin: 1.5rem 0; }
.reviews { display: grid; gap: 1.25rem; margin-top: 1.5rem; }
.stars { display: flex; gap: .35rem; color: #6d55a3; }
.stars button { background: none; border: 0; padding: .25rem; color: inherit; line-height: 0; }
.stars .on { color: var(--color-gold); }
.modal { position: fixed; inset: 0; z-index: 70; display: grid; place-items: center; padding: 1.25rem; background: rgb(10 4 24 / 88%); }
.modal-box { width: min(60rem, 100%); }
.modal-head { display: flex; justify-content: space-between; align-items: center; gap: 1rem; margin-bottom: .9rem; font-family: var(--font-pixel); font-size: 1.6rem; }
</style>
