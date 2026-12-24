<script setup lang="ts">
import { onMounted, ref } from 'vue'
import CourseCard from '@/components/site/CourseCard.vue'
import BugFight from '@/components/pixel/BugFight.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { isSignedIn } from '@/lib/auth'
import { excerpt, formatDate } from '@/lib/format'
import { key, t } from '@/lib/i18n'
import type { Article, Course, OwnerProfile } from '@/lib/types'
import PinnedStrip from '@/components/site/PinnedStrip.vue'
import HeroArt from '@/components/site/HeroArt.vue'
import { cachedHero, DEFAULT_HERO, loadHero, type HeroSettings } from '@/lib/hero'

const courses = ref<Course[] | null>(null)
const coursesFailed = ref(false)
const articles = ref<Article[]>([])
const profile = ref<OwnerProfile | null>(null)
// Show the last known art instantly; first-time visitors wait briefly so custom art doesn't flash.
const hero = ref<HeroSettings | null>(cachedHero())

onMounted(() => {
  // Independent requests: each section shows as soon as its own data arrives.
  api<Course[]>('/courses/featured').then((list) => (courses.value = list)).catch(() => {
    courses.value = []
    coursesFailed.value = true
  })
  api<Article[]>('/articles?video=false').then((list) => (articles.value = list.slice(0, 3))).catch(() => undefined)
  loadHero().then((h) => (hero.value = h)).catch(() => (hero.value ??= DEFAULT_HERO))
  api<OwnerProfile>('/profile').then((p) => (profile.value = p)).catch(() => undefined)
})

const steps = [
  { title: key('Pick a course'), text: key('Start with the fundamentals or jump straight into building APIs. Every course is beginner-friendly.') },
  { title: key('Get access'), text: key('Free courses open instantly. For paid ones, pay with InstaPay or Vodafone Cash and upload the receipt.') },
  { title: key('Learn at your pace'), text: key('Short videos, organised into units. Your progress is saved so you can continue anytime, on any device.') },
]
</script>

<template>
  <PinnedStrip show="announcements" />
  <section class="hero">
    <div class="s-container hero-grid">
      <div class="copy">
        <h1 class="s-h1">{{ t('Master the basics.') }}<br />{{ t('Put AI to work.') }}</h1>
        <p class="s-lead">{{ t('Anyone can ask AI for code. You stand out when you understand it. Learn programming by building real projects, explained simply from the first line.') }}</p>
        <div class="cta">
          <RouterLink to="/courses" class="s-btn s-btn-primary">{{ t('Browse courses') }}</RouterLink>
          <RouterLink v-if="isSignedIn" to="/learn" class="s-btn">{{ t('Continue learning') }}</RouterLink>
          <a v-else href="#how" class="s-btn">{{ t('How it works') }}</a>
        </div>
      </div>
      <!-- Before the art, so the bugs pass behind the big character. -->
      <BugFight class="bug-fight" />
      <div class="art" aria-hidden="true">
        <HeroArt v-if="hero" :hero="hero" />
      </div>
    </div>
    <div class="s-ground hero-ground" aria-hidden="true" />
  </section>

  <PinnedStrip show="items" />

  <section class="s-section">
    <div class="s-container">
      <div class="s-head-row">
        <h2 class="s-h2">{{ t('Popular courses') }}</h2>
        <RouterLink to="/courses" class="s-btn s-btn-sm">{{ t('All courses') }}</RouterLink>
      </div>
      <div class="s-grid-cards" style="margin-top: 2rem">
        <template v-if="courses === null"><div v-for="n in 3" :key="n" class="s-skeleton" style="height: 330px" /></template>
        <CourseCard v-for="course in courses" v-else :key="course.id" :course="course" />
      </div>
      <p v-if="coursesFailed" class="s-muted">{{ t('The courses couldn\'t be loaded. Refresh the page to try again.') }}</p>
      <p v-else-if="courses && !courses.length" class="s-muted">{{ t('New courses are on the way.') }}</p>
    </div>
  </section>

  <section id="how" class="s-section how">
    <div class="s-container">
      <h2 class="s-h2">{{ t('Three steps to your first project') }}</h2>
      <ol class="steps">
        <li v-for="(step, index) in steps" :key="step.title">
          <span class="num" aria-hidden="true">{{ index + 1 }}</span>
          <h3 class="s-h3">{{ t(step.title) }}</h3>
          <p class="s-muted">{{ t(step.text) }}</p>
        </li>
      </ol>
    </div>
  </section>

  <section v-if="profile" class="s-section">
    <div class="s-container">
      <div class="teacher s-card">
        <div class="portrait">
          <img v-if="profile.photoUrl" :src="profile.photoUrl" :alt="profile.name" loading="lazy" decoding="async" />
          <template v-else><div class="s-ground" aria-hidden="true" /><PixelMascot pose="read" :scale="6" /></template>
        </div>
        <div class="teacher-text">
          <h2 class="s-h2">{{ t('Hi, I\'m {name}, your teacher', { name: profile.name }) }}</h2>
          <p v-if="profile.headline" class="s-lead" dir="auto">{{ profile.headline }}</p>
          <RouterLink to="/about" class="s-btn" style="margin-top: 1.5rem">{{ t('More about me') }}</RouterLink>
        </div>
      </div>
    </div>
  </section>

  <section v-if="articles.length" class="s-section" style="padding-top: 1rem">
    <div class="s-container">
      <div class="s-head-row">
        <h2 class="s-h2">{{ t('Latest articles') }}</h2>
        <RouterLink to="/articles" class="s-btn s-btn-sm">{{ t('All articles') }}</RouterLink>
      </div>
      <div class="s-grid-cards articles">
        <RouterLink v-for="article in articles" :key="article.id" :to="`/articles/${article.id}`" class="s-card s-card-link s-card-pad article">
          <h3 class="s-h3" dir="auto">{{ article.title }}</h3>
          <p class="s-muted" dir="auto">{{ excerpt(article.content, 140) }}</p>
          <span class="s-small s-muted">{{ formatDate(article.createTime) }}</span>
        </RouterLink>
      </div>
    </div>
  </section>

  <section class="s-section" style="padding-bottom: 1rem">
    <div class="s-container">
      <div class="final s-card">
        <div class="s-perch"><PixelMascot :scale="5" /></div>
        <h2 class="s-h2">{{ t('Ready to write your first program?') }}</h2>
        <p class="s-lead">{{ t('Free courses are open to everyone. Create an account and start today.') }}</p>
        <div class="cta">
          <RouterLink to="/courses" class="s-btn s-btn-primary">{{ t('Find your course') }}</RouterLink>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.hero { position: relative; overflow: hidden; background: var(--color-canvas) url('@/assets/pixel/sky.png') center bottom 48px / 2560px 760px repeat-x; image-rendering: pixelated; }
.hero-grid { position: relative; display: grid; grid-template-columns: 1.05fr .95fr; gap: 2rem; min-height: min(46rem, calc(100svh - 4.5rem)); padding-bottom: 64px; }
.copy { position: relative; z-index: 2; align-self: center; padding-block: 2.5rem 9.5rem; }
.cta { display: flex; flex-wrap: wrap; gap: .75rem; margin: 2rem 0 0; margin-inline-start: -4px; }
/* The boy stands behind the ground, so his picture's cut edge never shows. */
.art { position: relative; align-self: end; justify-self: end; aspect-ratio: 1; max-width: 560px; width: 100%; }
.bug-fight { position: absolute; left: 0; bottom: 64px; width: 2560px; max-width: none; }
/* In Arabic the big character stands on the left, so the fight starts beside him. The bugs always come from the right edge. */
[dir='rtl'] .bug-fight { left: calc(min(560px, 47%) - 60px); }
.hero-ground { position: absolute; z-index: 1; inset: auto 0 0; height: 64px; border-bottom: 4px solid var(--color-line); }
@media (max-width: 860px) {
  /* Phones: the big character fills the ground, so the fight gets a tunnel underneath it. */
  .hero { --tunnel: 168px; background-position: center bottom calc(48px + var(--tunnel)); }
  .hero::after { content: ''; position: absolute; inset: auto 0 0; height: var(--tunnel); background: linear-gradient(var(--color-line) 0 4px, transparent 4px), url('@/assets/pixel/edge.png') 0 100% / 64px 16px repeat-x, var(--color-well); image-rendering: pixelated; }
  .hero-ground { bottom: var(--tunnel); }
  .bug-fight, [dir='rtl'] .bug-fight { z-index: 1; left: -16px; bottom: 16px; width: 1920px; }
  .hero-grid { grid-template-columns: 1fr; gap: 0; min-height: 0; padding-bottom: calc(64px + var(--tunnel)); }
  .copy { padding-block: 2.5rem 1rem; }
  .art { justify-self: center; max-width: min(300px, 74vw); margin-top: 3.5rem; }
}

/* The three steps really are a sequence: blocks joined by a dotted trail. */
.how { background: var(--color-well); border-block: 4px solid var(--color-line); }
.steps { list-style: none; padding: 0; margin: 2.75rem 0 0; display: grid; gap: 2.5rem; grid-template-columns: repeat(3, 1fr); }
.steps li { position: relative; }
.steps p { margin: .6rem 0 0; line-height: 1.65; max-width: 22rem; }
.num { position: relative; z-index: 1; display: grid; place-items: center; width: 3.5rem; height: 3.5rem; margin: 4px 4px 1.4rem; background: var(--color-gold); box-shadow: var(--outline), inset 0 -4px 0 #c07a12, inset 0 4px 0 #fff0b8; color: #000; font-family: var(--font-pixel); font-weight: 700; font-size: 2.4rem; line-height: 1; }
.steps li:not(:last-child)::before { content: ''; position: absolute; top: 1.85rem; inset-inline-start: 4.75rem; inset-inline-end: -1.5rem; height: 6px; background: repeating-linear-gradient(90deg, var(--color-secondary) 0 6px, transparent 6px 18px); }
@media (max-width: 760px) {
  .steps { grid-template-columns: 1fr; gap: 2rem; }
  .steps li { padding-inline-start: 5rem; }
  .num { position: absolute; inset-inline-start: 0; top: 0; }
  .steps li:not(:last-child)::before { top: 4.6rem; bottom: -1.4rem; inset-inline-start: 1.7rem; inset-inline-end: auto; width: 6px; height: auto; background: repeating-linear-gradient(var(--color-secondary) 0 6px, transparent 6px 18px); }
}

.teacher { display: grid; grid-template-columns: 15rem 1fr; }
.portrait { position: relative; min-height: 15rem; display: grid; align-items: end; justify-items: center; border-inline-end: 4px solid var(--color-line); background: url('@/assets/pixel/sky.png') left 30% bottom 48px / 1280px 380px; image-rendering: pixelated; overflow: hidden; }
.portrait .s-ground { position: absolute; inset: auto 0 0; height: 48px; }
.portrait .mascot { margin-bottom: 48px; }
.portrait img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; image-rendering: auto; }
.teacher-text { padding: clamp(1.5rem, 4vw, 2.75rem); align-self: center; }
@media (max-width: 640px) { .teacher { grid-template-columns: 1fr; } .portrait { border-inline-end: 0; border-bottom: 4px solid var(--color-line); } }

.articles { margin-top: 2rem; grid-template-columns: repeat(auto-fit, minmax(min(100%, 18rem), 1fr)); }
.article { display: grid; gap: .7rem; align-content: start; }
.article p { margin: 0; line-height: 1.6; font-size: .95rem; }

.final { position: relative; margin-top: 5rem; text-align: center; padding: clamp(2.25rem, 5vw, 3.5rem) 1.5rem; }
.final .s-perch { left: 50%; transform: translateX(-50%); }
.final .s-lead { margin-inline: auto; }
.final .cta { justify-content: center; margin-inline-start: 0; }
</style>
