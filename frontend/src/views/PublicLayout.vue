<script setup lang="ts">
import { useRoute } from 'vue-router'
import CursorGlow from '@/components/CursorGlow.vue'
import SiteFooter from '@/components/SiteFooter.vue'
import SiteHeader from '@/components/SiteHeader.vue'

const route = useRoute()
</script>

<template>
  <a href="#main" class="skip">Skip to content</a>
  <SiteHeader />
  <main id="main"><RouterView /></main>
  <SiteFooter />
  <!-- Pages with video players (Feeds) keep the normal mouse cursor. -->
  <CursorGlow v-if="!route.meta.nativeCursor" />
</template>

<style scoped>
.skip { position: absolute; left: -999px; top: .5rem; z-index: 60; padding: .6rem 1rem; border-radius: .6rem; background: var(--color-primary); color: #fff; }
.skip:focus { left: .5rem; }
main { min-height: calc(100svh - 4.25rem); }
</style>
