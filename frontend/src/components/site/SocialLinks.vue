<script setup lang="ts">
import { onMounted, ref } from 'vue'
import SocialIcon from '@/components/pixel/SocialIcon.vue'
import { t } from '@/lib/i18n'
import { loadSocialLinks, type SocialLink } from '@/lib/social'

/** The owner's pages on other sites, chosen under Admin → Social links. Shows nothing until there is one. */
const links = ref<SocialLink[]>([])
onMounted(async () => (links.value = await loadSocialLinks()))
</script>

<template>
  <ul v-if="links.length" class="links" :aria-label="t('Follow me')">
    <li v-for="link in links" :key="link.url">
      <a :href="link.url" target="_blank" rel="noopener me" :aria-label="link.name" :title="link.name"><SocialIcon :icon="link.icon" :color="link.color" /></a>
    </li>
  </ul>
</template>

<style scoped>
.links { list-style: none; display: flex; flex-wrap: wrap; gap: .5rem; margin: 0; margin-inline-start: -3px; padding: 0; }
.links a { display: block; }
.links a:hover { --line-color: var(--color-gold); transform: translateY(-3px); }
.links a:active { transform: translateY(1px); }
</style>
