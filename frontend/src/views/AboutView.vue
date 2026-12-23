<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import type { Certificate, OwnerProfile, Project, WorkExperience } from '@/lib/types'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import boy from '@/assets/hero/coding-boy-640.webp'

const profile = ref<OwnerProfile | null>(null)
const experiences = ref<WorkExperience[]>([])
const projects = ref<Project[]>([])
const certificates = ref<Certificate[]>([])

onMounted(() => {
  api<OwnerProfile>('/profile').then((p) => (profile.value = p)).catch(() => undefined)
  api<WorkExperience[]>('/work-experiences').then((list) => (experiences.value = list)).catch(() => undefined)
  api<Project[]>('/projects').then((list) => (projects.value = list)).catch(() => undefined)
  api<Certificate[]>('/certificates').then((list) => (certificates.value = list)).catch(() => undefined)
})

const monthYear = new Intl.DateTimeFormat('en', { month: 'short', year: 'numeric' })
const period = (item: WorkExperience) =>
  `${monthYear.format(new Date(item.startDate))} – ${item.endDate ? monthYear.format(new Date(item.endDate)) : 'Present'}`
</script>

<template>
  <section class="s-section intro">
    <div class="s-container grid">
      <div>
        <h1 class="s-h1">Hi, I'm {{ profile?.name ?? 'Ryan' }}</h1>
        <p v-if="profile?.headline" class="headline">{{ profile.headline }}</p>
        <p v-if="profile?.biography" class="s-lead" style="white-space: pre-line">{{ profile.biography }}</p>
        <div class="links">
          <a v-if="experiences.length" href="#experience" class="s-btn s-btn-sm">Experience</a>
          <a v-if="projects.length" href="#projects" class="s-btn s-btn-sm">Projects</a>
          <a v-if="certificates.length" href="#certificates" class="s-btn s-btn-sm">Certificates</a>
          <RouterLink to="/courses" class="s-btn s-btn-sm s-btn-primary">My courses</RouterLink>
        </div>
      </div>
      <div class="photo">
        <img v-if="profile?.photoUrl" class="real" :src="profile.photoUrl" :alt="profile.name" width="520" height="620" decoding="async" />
        <template v-else><img class="drawn" :src="boy" alt="" width="640" height="640" decoding="async" /><div class="s-ground" aria-hidden="true" /></template>
      </div>
    </div>
  </section>

  <section v-if="experiences.length" id="experience" class="s-section">
    <div class="s-container">
      <h2 class="s-h2">Where I've worked</h2>
      <ol class="timeline">
        <li v-for="item in experiences" :key="item.id">
          <span class="dot" aria-hidden="true" />
          <p class="s-small s-muted when">{{ period(item) }}</p>
          <h3 class="s-h3">{{ item.role }} <span class="company">at {{ item.company }}</span></h3>
          <p class="s-muted summary">{{ item.summary }}</p>
          <ul v-if="item.highlights?.length" class="highlights">
            <li v-for="point in item.highlights" :key="point">{{ point }}</li>
          </ul>
        </li>
      </ol>
    </div>
  </section>

  <section v-if="projects.length" id="projects" class="s-section">
    <div class="s-container">
      <h2 class="s-h2">Things I've built</h2>
      <div class="s-grid-cards" style="margin-top: 2rem">
        <a v-for="project in projects" :key="project.id" :href="project.projectUrl" target="_blank" rel="noopener" class="s-card s-card-link project">
          <img v-if="project.imagePath" :src="project.imagePath" :alt="project.title" loading="lazy" decoding="async" />
          <div class="s-card-pad">
            <h3 class="s-h3">{{ project.title }} <PixelIcon name="external" class="ext" /></h3>
            <p v-if="project.description" class="s-muted" style="margin: .6rem 0 0; line-height: 1.6">{{ project.description }}</p>
          </div>
        </a>
      </div>
    </div>
  </section>

  <section v-if="certificates.length" id="certificates" class="s-section">
    <div class="s-container">
      <h2 class="s-h2">Certificates</h2>
      <div class="s-grid-cards" style="margin-top: 2rem">
        <a v-for="certificate in certificates" :key="certificate.id" :href="certificate.imagePath" target="_blank" rel="noopener" class="s-card s-card-link cert">
          <img :src="certificate.imagePath" :alt="certificate.title" loading="lazy" decoding="async" />
          <div class="s-card-pad"><b>{{ certificate.title }}</b><p v-if="certificate.issuer" class="s-small s-muted" style="margin: .3rem 0 0">{{ certificate.issuer }}</p></div>
        </a>
      </div>
    </div>
  </section>
</template>

<style scoped>
.grid { display: grid; grid-template-columns: 1.15fr .85fr; gap: 3.5rem; align-items: center; }
@media (max-width: 860px) { .grid { grid-template-columns: 1fr; } }
.headline { margin: 1.25rem 0 0; font-size: 1.25rem; line-height: 1.5; }
.links { display: flex; flex-wrap: wrap; gap: .6rem; margin: 2rem 0 0 -4px; }
.photo { position: relative; width: calc(100% - 8px); max-width: 28rem; margin: 4px; justify-self: center; aspect-ratio: 1; overflow: hidden; display: grid; align-items: end; background: var(--color-canvas) url('@/assets/pixel/sky.png') left 36% bottom 32px / 1920px 570px; image-rendering: pixelated; box-shadow: var(--outline); }
.photo .real { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; image-rendering: auto; }
.photo .drawn { width: 100%; height: auto; }
.photo .s-ground { position: absolute; inset: auto 0 0; height: 48px; }
.timeline { list-style: none; margin: 2.75rem 0 0; padding: 0 0 0 2.5rem; display: grid; gap: 3rem; background: repeating-linear-gradient(var(--color-secondary) 0 6px, transparent 6px 16px) 7px 0 / 6px 100% no-repeat; }
.timeline > li { position: relative; }
.dot { position: absolute; left: -2.5rem; top: 0; width: 20px; height: 20px; background: var(--color-gold); box-shadow: 0 0 0 4px var(--color-line), 0 0 0 8px var(--color-canvas), inset 0 -4px 0 #c07a12; }
.when { margin: 0 0 .5rem; }
.company { color: var(--color-accent); }
.summary { margin: .7rem 0 0; line-height: 1.7; max-width: 46rem; }
.highlights { margin: .8rem 0 0; padding-left: 1.2rem; list-style: square; color: var(--color-muted-ink); line-height: 1.7; max-width: 46rem; }
.highlights li::marker { color: var(--color-gold); }
.ext { color: var(--color-gold); }
.project img { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; display: block; border-bottom: 4px solid var(--color-line); }
.cert img { width: 100%; aspect-ratio: 1.55; object-fit: cover; display: block; border-bottom: 4px solid var(--color-line); }
</style>
