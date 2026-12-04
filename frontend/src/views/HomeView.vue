<script setup lang="ts">
import { onMounted, ref } from 'vue'
import CourseCard from '@/components/site/CourseCard.vue'
import { api } from '@/lib/api'
import { excerpt, formatDate } from '@/lib/format'
import type { Article, Course, OwnerProfile } from '@/lib/types'
import boy640 from '@/assets/hero/coding-boy-640.webp'
import boy1100 from '@/assets/hero/coding-boy-1100.webp'
import sword700 from '@/assets/hero/coding-sword-700.webp'
import sword1300 from '@/assets/hero/coding-sword-1300.webp'

const courses = ref<Course[] | null>(null)
const articles = ref<Article[]>([])
const profile = ref<OwnerProfile | null>(null)

onMounted(() => {
  // Independent requests: each section shows as soon as its own data arrives.
  api<Course[]>('/courses/featured').then((list) => (courses.value = list)).catch(() => (courses.value = []))
  api<Article[]>('/articles').then((list) => (articles.value = list.slice(0, 3))).catch(() => undefined)
  api<OwnerProfile>('/profile').then((p) => (profile.value = p)).catch(() => undefined)
})

const steps = [
  { title: 'Pick a course', text: 'Start with the fundamentals or jump straight into building APIs. Every course is beginner-friendly.' },
  { title: 'Get access', text: 'Free courses open instantly. For paid ones, pay with InstaPay or Vodafone Cash and upload the receipt.' },
  { title: 'Learn at your pace', text: 'Short videos, organised into units. Your progress is saved so you can continue anytime, on any device.' },
]
</script>

<template>
  <section class="hero">
    <div class="s-container hero-grid">
      <div class="copy">
        <p class="s-kicker">✦ BashMobarmeg Academy</p>
        <h1 class="s-h1">Code. <span class="s-gradient-text">Learn.</span><br />Build the future.</h1>
        <p class="s-lead">Project-first programming courses that take you from your first line of code to real, working applications — explained simply.</p>
        <div class="cta">
          <RouterLink to="/courses" class="s-btn s-btn-primary">Browse courses →</RouterLink>
          <a href="#how" class="s-btn">How it works</a>
        </div>
      </div>
      <div class="art" aria-hidden="true">
        <div class="halo" />
        <img class="boy" :srcset="`${boy640} 640w, ${boy1100} 1100w`" sizes="(max-width: 860px) 80vw, 560px" :src="boy1100" alt="" width="1100" height="1100" fetchpriority="high" decoding="async" />
        <img class="sword" :srcset="`${sword700} 700w, ${sword1300} 1300w`" sizes="(max-width: 860px) 70vw, 520px" :src="sword1300" alt="" width="1300" height="650" decoding="async" />
      </div>
    </div>
  </section>

  <section class="s-section">
    <div class="s-container">
      <div class="s-head-row">
        <div><p class="s-kicker">Start here</p><h2 class="s-h2">Popular courses.</h2></div>
        <RouterLink to="/courses" class="s-btn s-btn-sm">All courses →</RouterLink>
      </div>
      <div class="s-grid-cards" style="margin-top: 2rem">
        <template v-if="courses === null"><div v-for="n in 3" :key="n" class="s-skeleton" style="height: 330px" /></template>
        <CourseCard v-for="course in courses" v-else :key="course.id" :course="course" />
      </div>
      <p v-if="courses && !courses.length" class="s-muted">New courses are on the way.</p>
    </div>
  </section>

  <section id="how" class="s-section how">
    <div class="s-container">
      <p class="s-kicker">How it works</p>
      <h2 class="s-h2">Three steps to your first project.</h2>
      <ol class="steps">
        <li v-for="(step, index) in steps" :key="step.title" class="s-card s-card-pad">
          <span class="num">{{ index + 1 }}</span>
          <h3 class="s-h3">{{ step.title }}</h3>
          <p class="s-muted">{{ step.text }}</p>
        </li>
      </ol>
    </div>
  </section>

  <section v-if="profile" class="s-section">
    <div class="s-container teacher s-card">
      <img v-if="profile.photoUrl" :src="profile.photoUrl" :alt="profile.name" loading="lazy" decoding="async" />
      <div>
        <p class="s-kicker">Your teacher</p>
        <h2 class="s-h2">Hi, I'm {{ profile.name }}.</h2>
        <p v-if="profile.headline" class="s-lead">{{ profile.headline }}</p>
        <RouterLink to="/about" class="s-btn" style="margin-top: 1.5rem">More about me →</RouterLink>
      </div>
    </div>
  </section>

  <section v-if="articles.length" class="s-section">
    <div class="s-container">
      <div class="s-head-row">
        <div><p class="s-kicker">Writing</p><h2 class="s-h2">Latest articles.</h2></div>
        <RouterLink to="/articles" class="s-btn s-btn-sm">All articles →</RouterLink>
      </div>
      <div class="s-grid-cards" style="margin-top: 2rem">
        <RouterLink v-for="article in articles" :key="article.id" :to="`/articles/${article.id}`" class="s-card s-card-link s-card-pad article">
          <span class="s-small s-muted">{{ formatDate(article.createTime) }}</span>
          <h3 class="s-h3">{{ article.title }}</h3>
          <p class="s-muted">{{ excerpt(article.content, 140) }}</p>
        </RouterLink>
      </div>
    </div>
  </section>

  <section class="s-section">
    <div class="s-container final s-card">
      <h2 class="s-h2">Ready to write your first program?</h2>
      <p class="s-lead">Free courses are open to everyone. Create an account and start today.</p>
      <div class="cta" style="justify-content: center">
        <RouterLink to="/courses" class="s-btn s-btn-primary">Find your course →</RouterLink>
      </div>
    </div>
  </section>
</template>

<style scoped>
.hero { position: relative; overflow: hidden; border-bottom: 1px solid color-mix(in srgb, var(--color-secondary) 45%, transparent); }
.hero-grid { display: grid; grid-template-columns: 1.05fr .95fr; align-items: center; gap: 2rem; min-height: min(46rem, calc(100svh - 4.25rem)); padding-block: 3rem; }
.cta { display: flex; flex-wrap: wrap; gap: .75rem; margin-top: 2rem; }
.art { position: relative; aspect-ratio: 1; max-width: 560px; width: 100%; justify-self: end; }
.halo { position: absolute; inset: 12%; border-radius: 50%; background: radial-gradient(circle, color-mix(in srgb, var(--color-primary) 45%, transparent), transparent 68%); }
.boy { position: relative; width: 100%; height: auto; }
.sword { position: absolute; width: 85%; height: auto; left: 8%; bottom: 2%; animation: float 3.6s ease-in-out infinite; }
@keyframes float { 50% { transform: translateY(-10px); } }
@media (max-width: 860px) {
  .hero-grid { grid-template-columns: 1fr; text-align: center; min-height: 0; padding-block: 2.5rem 1rem; }
  .copy .s-lead { margin-inline: auto; }
  .cta { justify-content: center; }
  .art { justify-self: center; max-width: 420px; }
}
.how { background: linear-gradient(180deg, transparent, color-mix(in srgb, var(--color-tertiary) 35%, transparent), transparent); }
.steps { list-style: none; padding: 0; margin: 2rem 0 0; display: grid; gap: 1.1rem; grid-template-columns: repeat(auto-fit, minmax(min(100%, 16rem), 1fr)); }
.steps p { margin: .6rem 0 0; line-height: 1.6; }
.num { display: inline-grid; place-items: center; width: 2.4rem; height: 2.4rem; margin-bottom: 1rem; border-radius: .8rem; background: color-mix(in srgb, var(--color-primary) 22%, transparent); color: var(--color-accent); font-weight: 800; }
.teacher { display: grid; grid-template-columns: 220px 1fr; gap: 2rem; align-items: center; padding: clamp(1.25rem, 3vw, 2.25rem); }
.teacher img { width: 100%; aspect-ratio: 1; object-fit: cover; border-radius: 1rem; }
@media (max-width: 640px) { .teacher { grid-template-columns: 1fr; } .teacher img { max-width: 220px; } }
.article { display: grid; gap: .6rem; }
.article p { margin: 0; line-height: 1.6; font-size: .95rem; }
.final { text-align: center; padding: clamp(2rem, 5vw, 3.5rem); background: radial-gradient(circle at 50% 0%, color-mix(in srgb, var(--color-primary) 28%, transparent), transparent 70%), var(--color-surface); }
.final .s-lead { margin-inline: auto; }
</style>
