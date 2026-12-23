<script setup lang="ts">
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { t } from '@/lib/i18n'
</script>

<template>
  <section class="s-section s-narrow lost">
    <PixelMascot :scale="7" />
    <div class="s-ground floor" aria-hidden="true" />
    <h1 class="s-h1">{{ t('This page doesn\'t exist') }}</h1>
    <p class="s-lead">{{ t('The link may be old or mistyped.') }}</p>
    <div class="row">
      <RouterLink to="/" class="s-btn s-btn-primary">{{ t('Go home') }}</RouterLink>
      <RouterLink to="/courses" class="s-btn">{{ t('Browse courses') }}</RouterLink>
    </div>
  </section>
</template>

<style scoped>
.lost { text-align: center; }
.floor { width: 256px; height: 48px; margin: 0 auto 2.5rem; border: 4px solid var(--color-line); border-top: 0; }
.s-lead { margin-inline: auto; }
.row { display: flex; flex-wrap: wrap; gap: .75rem; justify-content: center; margin-top: 2rem; }
</style>
