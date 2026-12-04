<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import type { Certificate, OwnerProfile, Project, WorkExperience } from '@/lib/types'
import placeholder from '@/assets/profile-placeholder.svg'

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
        <p class="s-kicker">About</p>
        <h1 class="s-h1">Hi, I'm {{ profile?.name ?? 'Ryan' }}.</h1>
        <p v-if="profile?.headline" class="headline">{{ profile.headline }}</p>
        <p v-if="profile?.biography" class="s-lead" style="white-space: pre-line">{{ profile.biography }}</p>
        <div class="links">
          <a v-if="experiences.length" href="#experience" class="s-btn s-btn-sm">Experience</a>
          <a v-if="projects.length" href="#projects" class="s-btn s-btn-sm">Projects</a>
          <a v-if="certificates.length" href="#certificates" class="s-btn s-btn-sm">Certificates</a>
          <RouterLink to="/courses" class="s-btn s-btn-sm s-btn-primary">My courses →</RouterLink>
        </div>
      </div>
      <img class="photo" :src="profile?.photoUrl || placeholder" :alt="profile?.name ?? 'Profile photo'" width="520" height="620" decoding="async" />
    </div>
  </section>

  <section v-if="experiences.length" id="experience" class="s-section">
    <div class="s-container">
      <p class="s-kicker">Experience</p>
      <h2 class="s-h2">Where I've worked.</h2>
      <ol class="timeline">
        <li v-for="item in experiences" :key="item.id">
          <span class="dot" aria-hidden="true" />
          <p class="s-small s-muted when">{{ period(item) }}</p>
          <h3 class="s-h3">{{ item.role }} <span class="s-muted">· {{ item.company }}</span></h3>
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
      <p class="s-kicker">Projects</p>
      <h2 class="s-h2">Things I've built.</h2>
      <div class="s-grid-cards" style="margin-top: 2rem">
        <a v-for="project in projects" :key="project.id" :href="project.projectUrl" target="_blank" rel="noopener" class="s-card s-card-link project">
          <img v-if="project.imagePath" :src="project.imagePath" :alt="project.title" loading="lazy" decoding="async" />
          <div class="s-card-pad">
            <h3 class="s-h3">{{ project.title }} <span class="s-accent">↗</span></h3>
            <p v-if="project.description" class="s-muted" style="margin: .6rem 0 0; line-height: 1.6">{{ project.description }}</p>
          </div>
        </a>
      </div>
    </div>
  </section>

  <section v-if="certificates.length" id="certificates" class="s-section">
    <div class="s-container">
      <p class="s-kicker">Learning</p>
      <h2 class="s-h2">Certificates.</h2>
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
.intro { background: radial-gradient(circle at 80% 30%, color-mix(in srgb, var(--color-primary) 22%, transparent), transparent 34rem); }
.grid { display: grid; grid-template-columns: 1.1fr .9fr; gap: 3rem; align-items: center; }
@media (max-width: 860px) { .grid { grid-template-columns: 1fr; } }
.headline { margin: 1rem 0 0; font-size: 1.3rem; color: color-mix(in srgb, var(--color-ink) 85%, transparent); }
.links { display: flex; flex-wrap: wrap; gap: .6rem; margin-top: 2rem; }
.photo { width: 100%; max-width: 30rem; height: auto; justify-self: center; object-fit: cover; aspect-ratio: 5 / 6; border-radius: 1.5rem; mask-image: linear-gradient(to bottom, #000 85%, transparent); }
.timeline { list-style: none; margin: 2.5rem 0 0; padding: 0 0 0 1.75rem; border-left: 2px solid color-mix(in srgb, var(--color-primary) 45%, transparent); display: grid; gap: 2.5rem; }
.timeline > li { position: relative; }
.dot { position: absolute; left: calc(-1.75rem - 7px); top: .3rem; width: 12px; height: 12px; border-radius: 50%; background: var(--color-primary); box-shadow: 0 0 0 4px var(--color-canvas), 0 0 14px var(--color-primary); }
.when { margin: 0 0 .3rem; }
.summary { margin: .6rem 0 0; line-height: 1.7; max-width: 48rem; }
.highlights { margin: .8rem 0 0; padding-left: 1.2rem; color: var(--color-muted-ink); line-height: 1.7; max-width: 48rem; }
.project, .cert { overflow: hidden; }
.project img { width: 100%; aspect-ratio: 16 / 9; object-fit: cover; display: block; }
.cert img { width: 100%; aspect-ratio: 1.55; object-fit: cover; display: block; }
</style>
