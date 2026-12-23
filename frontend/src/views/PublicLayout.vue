<script setup lang="ts">
import SiteFooter from '@/components/SiteFooter.vue'
import SiteHeader from '@/components/SiteHeader.vue'
</script>

<template>
  <a href="#main" class="skip">Skip to content</a>
  <SiteHeader />
  <main id="main"><RouterView /></main>
  <SiteFooter />
</template>

<style scoped>
.skip { position: absolute; left: -999px; top: .75rem; z-index: 60; padding: .6rem 1rem; background: var(--color-gold); color: #000; }
.skip:focus { left: .75rem; }
main { min-height: calc(100svh - 4.5rem); }
</style>
