<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import CourseCover from '@/components/pixel/CourseCover.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PicturePopup from '@/components/site/PicturePopup.vue'
import VideoFrame from '@/components/site/VideoFrame.vue'
import { api } from '@/lib/api'
import { EMAIL } from '@/lib/contact'
import { locale, t } from '@/lib/i18n'
import { isPictureUrl } from '@/lib/sprites'
import type { Project } from '@/lib/types'

/** Everything about one project of the portfolio. A part the owner left empty doesn't show. */
const route = useRoute()
const projects = ref<Project[]>()
const failed = ref(false)
onMounted(async () => {
  projects.value = await api<Project[]>('/projects').catch(() => ((failed.value = true), []))
})
const place = computed(() => projects.value?.findIndex((item) => item.id === route.params.projectId) ?? -1)
const project = computed(() => projects.value?.[place.value])
const next = computed(() => (projects.value && projects.value.length > 1 ? projects.value[(place.value + 1) % projects.value.length] : undefined))
watch(project, (item) => item && (document.title = `${item.title} · Ryan Abdaul`))

const month = (date: string) => new Intl.DateTimeFormat(locale.value, { month: 'short', year: 'numeric' }).format(new Date(date))
const period = computed(() => {
  const { startedOn: from, finishedOn: to } = project.value ?? {}
  if (from && to) return month(from) === month(to) ? month(to) : `${month(from)} – ${month(to)}`
  return from ? `${month(from)} – ${t('Present')}` : to ? month(to) : ''
})
/** "Fast: opens in a second" is a title and its explanation; a line without a colon is only a title. */
const highlights = computed(() => (project.value?.highlights ?? []).map((line) => {
  const [, title = line, text = ''] = line.match(/^([^:]{1,80}):\s+(.+)$/s) ?? []
  return { title, text }
}))
const story = computed(() => [
  { title: t('How it\'s built'), text: project.value?.howBuilt },
  { title: t('The hardest part, and how I solved it'), text: project.value?.challenge },
  { title: t('What I learned'), text: project.value?.learned },
].filter((part) => part.text))

/** The cover opens too, when it is a real picture. */
const cover = computed(() => (isPictureUrl(project.value?.imagePath) ? project.value!.imagePath! : null))
const pictures = computed(() => [...(cover.value ? [cover.value] : []), ...(project.value?.screenshots ?? [])].map((src) => ({ src, title: project.value!.title })))
const open = ref<number | null>(null)
watch(place, () => (open.value = null))
</script>

<template>
  <div class="s-container s-section page">
    <RouterLink to="/about#projects" class="s-back"><PixelIcon name="left" />{{ t('All projects') }}</RouterLink>
    <div v-if="!projects" class="s-skeleton" style="height: 420px; margin-top: 2rem" />
    <div v-else-if="!project" class="s-empty">
      <PixelMascot pose="read" />
      <b>{{ failed ? t('The project couldn\'t be loaded') : t('Project not found') }}</b>{{ failed ? t('Check your connection and refresh the page.') : t('It may have been removed.') }}
    </div>
    <article v-else :key="project.id">
      <header class="top">
        <div class="copy">
          <h1 class="s-h1" dir="auto">{{ project.title }}</h1>
          <p v-if="project.description" class="s-lead description" dir="auto">{{ project.description }}</p>
          <div class="links">
            <a v-if="project.projectUrl" :href="project.projectUrl" target="_blank" rel="noopener" class="s-btn s-btn-primary">{{ t('Live site') }} <PixelIcon name="external" /></a>
            <a v-if="project.repoUrl" :href="project.repoUrl" target="_blank" rel="noopener" class="s-btn"><PixelIcon name="code" /> {{ t('Code') }}</a>
          </div>
        </div>
        <button v-if="cover" class="s-card cover" :aria-label="t('Open the picture')" @click="open = 0"><img :src="cover" alt="" decoding="async" /></button>
        <CourseCover v-else class="s-card cover" :title="`${project.title} ${project.technologies.join(' ')}`" :image="project.imagePath" />
      </header>

      <dl v-if="project.technologies.length || project.role || period" class="facts s-card s-card-pad">
        <div v-if="project.technologies.length" class="wide"><dt>{{ t('Built with') }}</dt><dd class="tech"><span v-for="name in project.technologies" :key="name" class="s-chip" dir="ltr">{{ name }}</span></dd></div>
        <div v-if="project.role"><dt>{{ t('My part in it') }}</dt><dd dir="auto">{{ project.role }}</dd></div>
        <div v-if="period"><dt>{{ t('When') }}</dt><dd>{{ period }}</dd></div>
      </dl>

      <section v-if="project.purpose" class="part">
        <h2 class="s-h2">{{ t('What it\'s for') }}</h2>
        <p class="long" dir="auto">{{ project.purpose }}</p>
      </section>

      <section v-if="highlights.length" class="part">
        <h2 class="s-h2">{{ t('The best parts') }}</h2>
        <ul class="best">
          <li v-for="item in highlights" :key="item.title" class="s-card s-card-pad"><PixelIcon name="star" :scale="3" /><h3 class="s-h3" dir="auto">{{ item.title }}</h3><p v-if="item.text" class="s-muted" dir="auto">{{ item.text }}</p></li>
        </ul>
      </section>

      <section v-if="project.features?.length" class="part">
        <h2 class="s-h2">{{ t('What it can do') }}</h2>
        <ul class="features"><li v-for="feature in project.features" :key="feature"><PixelIcon name="check" /><span dir="auto">{{ feature }}</span></li></ul>
      </section>

      <section v-if="project.videoUrl" class="part">
        <h2 class="s-h2">{{ t('See it working') }}</h2>
        <VideoFrame class="video" :link="project.videoUrl" :title="project.title" />
      </section>

      <section v-if="project.screenshots?.length" class="part">
        <h2 class="s-h2">{{ t('Pictures') }}</h2>
        <div class="shots">
          <button v-for="(shot, index) in project.screenshots" :key="shot" class="s-card shot" :aria-label="t('Open picture {n}', { n: index + 1 })" @click="open = index + (cover ? 1 : 0)"><img :src="shot" alt="" loading="lazy" decoding="async" /></button>
        </div>
      </section>

      <section v-for="part in story" :key="part.title" class="part">
        <h2 class="s-h2">{{ part.title }}</h2>
        <p class="long" dir="auto">{{ part.text }}</p>
      </section>

      <section class="s-card end">
        <div class="s-perch"><PixelMascot pose="read" :scale="5" /></div>
        <h2 class="s-h2">{{ t('Want something like this?') }}</h2>
        <p class="s-lead">{{ t('Tell me your idea and I build it for you. Hiring? Write to me too.') }}</p>
        <div class="links">
          <RouterLink to="/services" class="s-btn s-btn-primary">{{ t('See my services') }}</RouterLink>
          <a :href="`mailto:${EMAIL}?subject=${encodeURIComponent(project.title)}`" class="s-btn"><PixelIcon name="mail" /> {{ t('Email me') }}</a>
        </div>
      </section>

      <RouterLink v-if="next" :to="`/about/projects/${next.id}`" class="s-card s-card-link next"><span><small>{{ t('Next project') }}</small><b dir="auto">{{ next.title }}</b></span><PixelIcon name="right" :scale="3" /></RouterLink>
    </article>

    <PicturePopup v-if="open !== null && pictures.length" v-model="open" :pictures="pictures" @close="open = null" />
  </div>
</template>

<style scoped>
.top { display: grid; grid-template-columns: 1fr 1.1fr; gap: 2rem 3.5rem; align-items: center; margin-top: 2rem; }
.copy { min-width: 0; overflow-wrap: anywhere; }
.s-h1 { font-size: clamp(2.75rem, 6vw, 4.5rem); }
.description, .long { white-space: pre-line; }
.links { display: flex; flex-wrap: wrap; gap: .75rem; margin: 1.75rem 0 0; margin-inline-start: -4px; }
.cover { width: calc(100% - 8px); margin: 4px; padding: 0; border: 0; }
button.cover, .shot { display: block; cursor: zoom-in; overflow: hidden; }
button.cover:hover, .shot:hover { --line-color: var(--color-gold); }
button.cover img { display: block; width: 100%; max-height: 26rem; object-fit: cover; object-position: top; }

.facts { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 13rem), 1fr)); gap: 1.25rem 2.5rem; margin: 2.5rem 4px 0; }
.facts dt { font-family: var(--font-pixel); font-size: 1.2rem; line-height: 1; color: var(--color-accent); }
.facts dd { margin: .6rem 0 0; line-height: 1.5; overflow-wrap: anywhere; }
.facts .tech { display: flex; flex-wrap: wrap; gap: .5rem; }

.part { margin-top: clamp(2.75rem, 6vw, 4rem); }
.long { max-width: 46rem; margin: 1.1rem 0 0; font-size: 1.05rem; line-height: 1.8; color: #e4d8ff; }
.best { list-style: none; display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 17rem), 1fr)); gap: 1.25rem; margin: 1.75rem 4px 0; padding: 0; }
.best svg { color: var(--color-gold); }
.best .s-h3 { margin-top: .9rem; }
.best p { margin: .6rem 0 0; line-height: 1.6; }
.best p::first-letter { text-transform: uppercase; }
.features { list-style: none; columns: 2; column-gap: 3rem; max-width: 60rem; margin: 1.5rem 0 0; padding: 0; line-height: 1.6; }
.features li { display: flex; gap: .75rem; break-inside: avoid; padding-bottom: .75rem; }
.features svg { margin-top: .4rem; color: var(--color-ok); }
.video { max-width: 56rem; margin: 1.75rem 4px 0; }
.shots { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 18rem), 1fr)); gap: 1.25rem; margin: 1.75rem 4px 0; }
.shot { padding: 0; border: 0; aspect-ratio: 16 / 10; }
.shot img { display: block; width: 100%; height: 100%; object-fit: cover; object-position: top; }

.end { position: relative; margin: 10rem 4px 0; padding: clamp(1.75rem, 4vw, 3rem); }
.end .s-perch { inset-inline-end: clamp(1.5rem, 8vw, 6rem); }
.next { display: flex; align-items: center; justify-content: space-between; gap: 1rem; margin: 1.75rem 4px 0; padding: 1.25rem clamp(1.25rem, 4vw, 3rem) 1.4rem; color: inherit; text-decoration: none; }
.next span { display: grid; gap: .45rem; min-width: 0; overflow-wrap: anywhere; }
.next small { color: var(--color-accent); font-size: .95rem; }
.next b { font-family: var(--font-pixel); font-weight: 500; font-size: 1.75rem; line-height: 1; }
@media (max-width: 860px) { .top { grid-template-columns: 1fr; } }
@media (max-width: 640px) { .features { columns: 1; } }
</style>
