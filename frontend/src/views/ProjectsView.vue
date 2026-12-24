<script setup lang="ts">
import { onMounted, ref } from 'vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import ProjectList from '@/components/site/ProjectList.vue'
import { api } from '@/lib/api'
import { t } from '@/lib/i18n'
import type { MyProject } from '@/lib/types'

const projects = ref<MyProject[] | null>(null)
const failed = ref(false)
onMounted(async () => {
  projects.value = await api<MyProject[]>('/services/mine').catch(() => {
    failed.value = true
    return []
  })
})
</script>

<template>
  <section class="s-section">
    <div class="s-container">
      <div class="s-head-row">
        <h1 class="s-h1">{{ t('My projects') }}</h1>
        <RouterLink v-if="projects?.length" to="/services" class="s-btn">{{ t('Start another one') }}</RouterLink>
      </div>
      <div v-if="projects === null" class="s-skeleton list" style="height: 160px" />
      <div v-else-if="!projects.length" class="s-card s-empty list">
        <PixelMascot />
        <template v-if="failed"><b>{{ t('The page couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</template>
        <template v-else>
          <b>{{ t('No projects yet') }}</b>{{ t('What you ask for while signed in shows here. If you sent a request before, open it with its link.') }}
          <div style="margin-top: 1rem"><RouterLink to="/services" class="s-btn s-btn-primary">{{ t('See the services') }}</RouterLink></div>
        </template>
      </div>
      <div v-else class="s-card s-card-pad list"><ProjectList :projects="projects" /></div>
    </div>
  </section>
</template>

<style scoped>
.list { margin-top: 2rem; }
.list :deep(ul) { margin-top: 0; }
.list :deep(li:first-child) { border-top: 0; }
</style>
