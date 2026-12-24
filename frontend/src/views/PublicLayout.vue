<script setup lang="ts">
import SiteFooter from '@/components/SiteFooter.vue'
import SiteHeader from '@/components/SiteHeader.vue'
import { lang, t } from '@/lib/i18n'
</script>

<template>
  <a href="#main" class="skip">{{ t('Skip to content') }}</a>
  <SiteHeader />
  <!-- Content comes from the server in one language, so a page starts again when that changes. Pages with a long form keep what was typed. -->
  <main id="main"><RouterView v-slot="{ Component, route }"><component :is="Component" :key="route.meta.bothLanguages ? 'both' : lang" /></RouterView></main>
  <SiteFooter />
</template>

<style scoped>
.skip { position: absolute; inset-inline-start: -999px; top: .75rem; z-index: 60; padding: .6rem 1rem; background: var(--color-gold); color: #000; }
.skip:focus { inset-inline-start: .75rem; }
main { min-height: calc(100svh - 4.5rem); }
</style>
