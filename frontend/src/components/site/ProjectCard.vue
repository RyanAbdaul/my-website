<script setup lang="ts">
import CourseCover from '@/components/pixel/CourseCover.vue'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { t } from '@/lib/i18n'
import type { Project } from '@/lib/types'

/** A portfolio project: the card opens its own page, and there is a button for each link it has. `featured` is the wide version for the first one. */
defineProps<{ project: Project; featured?: boolean }>()
</script>

<template>
  <article class="s-card s-card-link project" :class="{ featured }">
    <CourseCover class="cover" :title="`${project.title} ${project.technologies.join(' ')}`" :image="project.imagePath" />
    <div class="s-card-pad body">
      <h3 :class="featured ? 's-h2' : 's-h3'" ><RouterLink :to="`/about/projects/${project.id}`" class="title" dir="auto">{{ project.title }}</RouterLink></h3>
      <p v-if="project.description" class="s-muted description" dir="auto">{{ project.description }}</p>
      <ul v-if="project.technologies.length" class="tech" :aria-label="t('Built with')">
        <li v-for="name in project.technologies" :key="name" class="s-chip">{{ name }}</li>
      </ul>
      <div class="links">
        <a v-if="project.projectUrl" :href="project.projectUrl" target="_blank" rel="noopener" class="s-btn s-btn-primary" :class="{ 's-btn-sm': !featured }" :aria-label="`${project.title}: open the live site`">{{ t('Live site') }} <PixelIcon name="external" /></a>
        <a v-if="project.repoUrl" :href="project.repoUrl" target="_blank" rel="noopener" class="s-btn" :class="{ 's-btn-sm': !featured }" :aria-label="`${project.title}: view the code`"><PixelIcon name="code" /> {{ t('Code') }}</a>
        <span class="more" aria-hidden="true">{{ t('Read more') }} <PixelIcon name="right" :scale="1.5" /></span>
      </div>
    </div>
  </article>
</template>

<style scoped>
.project { position: relative; display: flex; flex-direction: column; }
/* The title's link covers the card; the buttons lie above it. */
.title { color: inherit; text-decoration: none; }
.title::after { content: ''; position: absolute; inset: 0; z-index: 1; }
.title:focus-visible { outline: 0; }
.project:has(.title:focus-visible) { outline: 3px solid var(--color-gold); outline-offset: 7px; }
.links a { position: relative; z-index: 2; }
.more { display: inline-flex; align-items: center; gap: .5rem; padding-inline: .5rem; font-family: var(--font-pixel); font-size: 1.3rem; font-weight: 450; line-height: 1; color: var(--color-accent); }
.project:hover .more { color: var(--color-gold); }
.cover { flex: none; border-bottom: 4px solid var(--color-line); }
.body { flex: 1; display: flex; flex-direction: column; min-width: 0; overflow-wrap: anywhere; }
.description { margin: .7rem 0 0; line-height: 1.6; white-space: pre-line; }
.tech { list-style: none; display: flex; flex-wrap: wrap; gap: .5rem; margin: 1rem 0 0; padding: 0; }
.links { display: flex; flex-wrap: wrap; align-items: center; gap: .5rem; margin: auto 0 0; margin-inline-start: -4px; padding-top: 1.25rem; }
@media (min-width: 861px) {
  .featured { display: grid; grid-template-columns: 1.2fr 1fr; }
  .featured .cover { height: 100%; min-height: 20rem; aspect-ratio: auto; border-bottom: 0; border-inline-end: 4px solid var(--color-line); }
  .featured .body { padding: 2.25rem; justify-content: center; }
  .featured .description { font-size: 1.1rem; }
  .featured .links { margin-top: 0; padding-top: 1.75rem; }
}
</style>
