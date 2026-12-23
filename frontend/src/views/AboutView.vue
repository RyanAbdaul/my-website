<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { api } from '@/lib/api'
import { EMAIL, WHATSAPP } from '@/lib/contact'
import { locale, t } from '@/lib/i18n'
import type { Certificate, OwnerProfile, Project, WorkExperience } from '@/lib/types'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PixelPortrait from '@/components/pixel/PixelPortrait.vue'
import ProjectCard from '@/components/site/ProjectCard.vue'
import ryan from '@/assets/about/ryan.webp'

/** How many results of each job are shown before the "more" toggle. */
const SHOWN_HIGHLIGHTS = 2

const profile = ref<OwnerProfile | null>(null)
const profileReady = ref(false)
const photoFailed = ref(false)
const experiences = ref<WorkExperience[]>([])
const projects = ref<Project[]>([])
const certificates = ref<Certificate[]>([])

onMounted(() => {
  // The photo waits for this answer, so the built-in one doesn't flash before an uploaded one.
  api<OwnerProfile>('/profile').then((p) => (profile.value = p)).catch(() => undefined).finally(() => (profileReady.value = true))
  api<WorkExperience[]>('/work-experiences').then((list) => (experiences.value = list)).catch(() => undefined)
  api<Project[]>('/projects').then((list) => (projects.value = list)).catch(() => undefined)
  api<Certificate[]>('/certificates').then((list) => (certificates.value = list)).catch(() => undefined)
})

const name = computed(() => profile.value?.name ?? 'Ryan Mohammed')
const photo = computed(() => (!photoFailed.value && profile.value?.photoUrl) || ryan)
/** "Backend Engineer | Instructor" reads as one main role and the rest. */
const roles = computed(() => (profile.value?.headline ?? '').split(/\s*[|·•]\s*/).map((role) => role.trim()).filter(Boolean))
const cvFileName = computed(() => `${name.value.trim().replace(/\s+/g, '-')}-CV.pdf`)

const monthYear = computed(() => new Intl.DateTimeFormat(locale.value, { month: 'short', year: 'numeric' }))
const month = (date: string) => monthYear.value.format(new Date(date))
const period = (item: WorkExperience) => `${month(item.startDate)} – ${item.endDate ? month(item.endDate) : t('Present')}`
</script>

<template>
  <section class="hero">
    <div class="s-container hero-grid">
      <div class="copy">
        <h1 class="s-h1">{{ name }}</h1>
        <p v-if="roles.length" class="role" dir="auto">{{ roles[0] }}</p>
        <p v-if="roles.length > 1" class="other-roles" dir="auto">{{ roles.slice(1).join(' · ') }}</p>
        <p v-if="profile?.biography" class="s-lead bio" dir="auto">{{ profile.biography }}</p>
        <div class="cta">
          <a v-if="profile?.cvUrl" :href="profile.cvUrl" :download="cvFileName" class="s-btn s-btn-primary"><PixelIcon name="download" /> {{ t('Download CV') }}</a>
          <a v-if="projects.length" href="#projects" class="s-btn">{{ t('See projects') }}</a>
          <a v-else-if="experiences.length" href="#experience" class="s-btn">{{ t('See experience') }}</a>
        </div>
        <ul class="social">
          <li v-if="profile?.linkedinUrl"><a :href="profile.linkedinUrl" target="_blank" rel="noopener">LinkedIn <PixelIcon name="external" :scale="1.5" /></a></li>
          <li v-if="profile?.githubUrl"><a :href="profile.githubUrl" target="_blank" rel="noopener">GitHub <PixelIcon name="external" :scale="1.5" /></a></li>
          <li><a :href="`mailto:${EMAIL}`">{{ t('Email') }} <PixelIcon name="mail" :scale="1.5" /></a></li>
        </ul>
      </div>
      <div class="art">
        <PixelPortrait v-if="profileReady" class="me" :src="photo" :alt="name" @error="photoFailed = true" />
      </div>
    </div>
    <div class="s-ground ground" aria-hidden="true" />
  </section>

  <section v-if="projects.length" id="projects" class="s-section">
    <div class="s-container">
      <h2 class="s-h2">{{ t('Things I\'ve built') }}</h2>
      <ProjectCard :project="projects[0]!" featured class="first" />
      <div v-if="projects.length > 1" class="s-grid-cards more-projects">
        <ProjectCard v-for="project in projects.slice(1)" :key="project.id" :project="project" />
      </div>
    </div>
  </section>

  <section v-if="experiences.length" id="experience" class="s-section">
    <div class="s-container">
      <h2 class="s-h2">{{ t('Where I\'ve worked') }}</h2>
      <ol class="timeline">
        <li v-for="item in experiences" :key="item.id">
          <span class="dot" aria-hidden="true" />
          <p class="s-small s-muted when">{{ period(item) }}</p>
          <h3 class="s-h3"><bdi>{{ item.role }}</bdi> <span class="company">{{ t('at {company}', { company: item.company }) }}</span></h3>
          <p class="s-muted summary" dir="auto">{{ item.summary }}</p>
          <ul v-if="item.highlights?.length" class="highlights">
            <li v-for="point in item.highlights.slice(0, SHOWN_HIGHLIGHTS)" :key="point"><bdi>{{ point }}</bdi></li>
          </ul>
          <details v-if="item.highlights?.length > SHOWN_HIGHLIGHTS" class="rest">
            <summary><PixelIcon name="down" :scale="1.5" class="arrow" /> {{ t('{count} more', { count: item.highlights.length - SHOWN_HIGHLIGHTS }) }}</summary>
            <ul class="highlights">
              <li v-for="point in item.highlights.slice(SHOWN_HIGHLIGHTS)" :key="point"><bdi>{{ point }}</bdi></li>
            </ul>
          </details>
        </li>
      </ol>
    </div>
  </section>

  <section v-if="certificates.length" id="certificates" class="s-section">
    <div class="s-container">
      <h2 class="s-h2">{{ t('Certificates') }}</h2>
      <div class="certificates">
        <a v-for="certificate in certificates" :key="certificate.id" :href="certificate.imagePath" target="_blank" rel="noopener" class="s-card s-card-link cert">
          <img :src="certificate.imagePath" alt="" loading="lazy" decoding="async" />
          <div class="cert-text">
            <b dir="auto">{{ certificate.title }}</b>
            <p v-if="certificate.issuer || certificate.issuedDate" class="s-small s-muted">{{ [certificate.issuer, certificate.issuedDate && month(certificate.issuedDate)].filter(Boolean).join(', ') }}</p>
          </div>
        </a>
      </div>
    </div>
  </section>

  <section id="contact" class="s-section contact-section">
    <div class="s-container">
      <div class="s-card contact">
        <div class="s-perch"><PixelMascot pose="read" :scale="5" /></div>
        <h2 class="s-h2">{{ t('Let\'s talk') }}</h2>
        <p class="s-lead">{{ t('Hiring, or want to know more about my work? Email is the fastest way to reach me.') }}</p>
        <div class="cta">
          <a :href="`mailto:${EMAIL}`" class="s-btn s-btn-primary"><PixelIcon name="mail" /> {{ t('Email me') }}</a>
          <a :href="WHATSAPP.url" target="_blank" rel="noopener" class="s-btn"><PixelIcon name="chat" /> WhatsApp</a>
          <a v-if="profile?.cvUrl" :href="profile.cvUrl" :download="cvFileName" class="s-btn"><PixelIcon name="download" /> {{ t('Download CV') }}</a>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.hero { position: relative; overflow: hidden; background: var(--color-canvas) url('@/assets/pixel/sky.png') center bottom 48px / 1920px 570px repeat-x; image-rendering: pixelated; }
.hero-grid { display: grid; grid-template-columns: 1.05fr .95fr; gap: 2rem 3rem; align-items: center; }
.copy { padding-block: 3.5rem; }
.role { margin: 1.25rem 0 0; font-family: var(--font-pixel); font-size: clamp(1.9rem, 3.6vw, 2.6rem); font-weight: 500; line-height: 1; color: var(--color-gold); }
.other-roles { margin: .6rem 0 0; font-size: 1.1rem; line-height: 1.5; color: #e4d8ff; }
.bio { white-space: pre-line; color: #e4d8ff; }
.cta { display: flex; flex-wrap: wrap; gap: .75rem; margin: 2rem 0 0; margin-inline-start: -4px; }
.social { list-style: none; display: flex; flex-wrap: wrap; gap: .5rem 1.75rem; margin: 1.5rem 0 0; padding: 0; }
.social a { display: inline-flex; align-items: center; gap: .5rem; padding-block: .35rem; font-family: var(--font-pixel); font-size: 1.4rem; font-weight: 450; line-height: 1; color: var(--color-ink); text-decoration: underline; text-decoration-thickness: 2px; text-underline-offset: 5px; }
.social a:hover { color: var(--color-gold); }

/* A stepped moon behind the photo lifts the dark hair and jacket off the night sky. */
.art { position: relative; align-self: end; display: grid; justify-items: center; padding-top: 2.5rem; min-height: 24rem; align-items: end; }
.art::before {
  content: ''; position: absolute; left: 50%; bottom: -10%; width: min(100%, 34rem); aspect-ratio: 1; transform: translateX(-50%);
  background: var(--color-primary);
  clip-path: polygon(30% 0, 70% 0, 70% 4%, 80% 4%, 80% 10%, 90% 10%, 90% 20%, 96% 20%, 96% 30%, 100% 30%, 100% 100%, 0 100%, 0 30%, 4% 30%, 4% 20%, 10% 20%, 10% 10%, 20% 10%, 20% 4%, 30% 4%);
}
.me { position: relative; width: min(100%, 31rem); image-rendering: auto; }
.ground { position: relative; height: 48px; }
@media (max-width: 860px) {
  .hero-grid { grid-template-columns: 1fr; gap: 0; }
  .copy { padding-block: 2.5rem 0; }
  .art { padding-top: 2rem; min-height: 0; }
  .me { width: min(88%, 24rem); aspect-ratio: 1; }
  .art::before { width: min(96%, 26rem); }
}

.first { margin-top: 2rem; }
.more-projects { margin-top: 2rem; }

.timeline { list-style: none; margin: 2.75rem 0 0; padding: 0; padding-inline-start: 2.5rem; display: grid; gap: 3rem; background: repeating-linear-gradient(var(--color-secondary) 0 6px, transparent 6px 16px) 7px 0 / 6px 100% no-repeat; }
.timeline:dir(rtl) { background-position: calc(100% - 7px) 0; }
.timeline > li { position: relative; }
.dot { position: absolute; inset-inline-start: -2.5rem; top: 0; width: 20px; height: 20px; background: var(--color-gold); box-shadow: 0 0 0 4px var(--color-line), 0 0 0 8px var(--color-canvas), inset 0 -4px 0 #c07a12; }
.when { margin: 0 0 .5rem; }
.company { color: var(--color-accent); }
.summary { margin: .7rem 0 0; line-height: 1.7; max-width: 46rem; }
.highlights { margin: .8rem 0 0; padding-inline-start: 1.2rem; list-style: square; color: var(--color-ink); line-height: 1.7; max-width: 46rem; }
.highlights li + li { margin-top: .3rem; }
.highlights li::marker { color: var(--color-gold); }
.rest summary { display: inline-flex; align-items: center; gap: .5rem; margin-top: .8rem; padding-block: .3rem; list-style: none; font-family: var(--font-pixel); font-size: 1.3rem; font-weight: 450; line-height: 1; color: var(--color-accent); }
.rest summary::-webkit-details-marker { display: none; }
.rest summary:hover { color: var(--color-gold); }
.rest[open] .arrow { transform: rotate(180deg); }
.rest .highlights { margin-top: .4rem; }

.certificates { display: grid; gap: 1.5rem; margin-top: 2rem; grid-template-columns: repeat(auto-fill, minmax(min(100%, 15rem), 1fr)); }
.cert img { width: 100%; aspect-ratio: 1.55; object-fit: cover; display: block; border-bottom: 4px solid var(--color-line); }
.cert-text { padding: .9rem 1rem 1.1rem; line-height: 1.4; }
.cert-text p { margin: .3rem 0 0; }

.contact-section { padding-top: 7.5rem; padding-bottom: 1rem; }
.contact { position: relative; padding: clamp(1.75rem, 4vw, 3rem); }
.contact .s-perch { inset-inline-end: clamp(1.5rem, 8vw, 6rem); }
</style>
