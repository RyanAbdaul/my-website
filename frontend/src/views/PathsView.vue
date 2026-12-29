<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import PackageCard from '@/components/site/PackageCard.vue'
import PathCard from '@/components/site/PathCard.vue'
import { isSignedIn } from '@/lib/auth'
import { t } from '@/lib/i18n'
import { isPackage, loadPaths, type Path } from '@/lib/paths'

const paths = ref<Path[] | null>(null)
const failed = ref(false)
const roads = computed(() => paths.value?.filter((path) => !isPackage(path)) ?? [])
const packages = computed(() => paths.value?.filter(isPackage) ?? [])
onMounted(() => loadPaths().then((list) => (paths.value = list)).catch(() => (failed.value = true)))
</script>

<template>
  <section class="s-section">
    <div class="s-container">
      <h1 class="s-h1">{{ t('Pick your path') }}</h1>
      <p class="s-lead">{{ t('A path is a long road through several courses, with a boss at the end of each one. You always know what comes next.') }}</p>
      <p v-if="isSignedIn"><RouterLink to="/bosses" class="s-btn s-btn-sm">{{ t('My bosses') }}</RouterLink></p>

      <div v-if="failed" class="s-card s-empty gap"><PixelMascot /><b>{{ t('The paths couldn\'t be loaded') }}</b>{{ t('Check your connection and refresh the page.') }}</div>
      <div v-else-if="!paths" class="grid gap"><div v-for="n in 2" :key="n" class="s-skeleton" style="height: 19rem" /></div>
      <div v-else-if="!paths.length" class="s-card s-empty gap">
        <PixelMascot /><b>{{ t('No paths yet') }}</b>{{ t('The courses are open already.') }}<br />
        <RouterLink to="/courses" class="s-btn s-btn-sm" style="margin-top: 1rem">{{ t('Browse courses') }}</RouterLink>
      </div>
      <template v-else>
        <div v-if="roads.length" class="grid gap"><PathCard v-for="path in roads" :key="path.id" :path="path" /></div>
        <template v-if="packages.length">
          <h2 class="s-h2 gap">{{ t('Packages') }}</h2>
          <p class="s-muted">{{ t('A few courses together, for less than one by one.') }}</p>
          <div class="grid gap"><PackageCard v-for="path in packages" :key="path.id" :path="path" /></div>
        </template>
      </template>
    </div>
  </section>
</template>

<style scoped>
.gap { margin-top: 2.25rem; }
.grid { display: grid; gap: 1.75rem; grid-template-columns: repeat(auto-fill, minmax(min(30rem, 100%), 1fr)); }
</style>
