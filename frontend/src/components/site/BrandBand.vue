<script setup lang="ts">
import PixelSprite from '@/components/pixel/PixelSprite.vue'
import { key, t } from '@/lib/i18n'
import { BRANDS } from '@/lib/sprites'

/** Says it where nobody can miss it: a ready-made idea still becomes the client's own brand. */
const SITES = [
  { sprite: BRANDS.shop, name: key('A shop') },
  { sprite: BRANDS.centre, name: key('A centre') },
  { sprite: BRANDS.app, name: key('An app') },
]
</script>

<template>
  <aside class="band">
    <div>
      <h2 class="s-h2">{{ t('Your brand, not a copy') }}</h2>
      <p>{{ t('You can pick a ready idea, like the hiring system or the Quran app, and I still build it for you alone: your name, your logo, your colours and a design of your own. I never take someone\'s website and change the name on it.') }}</p>
    </div>
    <ul>
      <li v-for="site in SITES" :key="site.name"><PixelSprite :sprite="site.sprite" /><span>{{ t(site.name) }}</span></li>
    </ul>
  </aside>
</template>

<style scoped>
.band { display: grid; grid-template-columns: minmax(0, 1fr) minmax(0, 27rem); gap: 1.75rem 3rem; align-items: center; margin-top: 2.25rem; padding: clamp(1.4rem, 3vw, 2rem) clamp(1.25rem, 3vw, 2.25rem); background: var(--color-gold); color: #1c0d3d; box-shadow: var(--outline), inset 0 calc(var(--px) * -1) 0 #c07a12, inset 0 var(--px) 0 #ffe39b; }
p { margin: .9rem 0 0; max-width: 40rem; font-size: 1.08rem; line-height: 1.65; text-wrap: pretty; }
ul { list-style: none; margin: 0; padding: 0; display: grid; grid-template-columns: repeat(3, 1fr); gap: 1.1rem; }
li { display: grid; gap: .5rem; text-align: center; font-family: var(--font-pixel); font-weight: 500; font-size: 1.3rem; line-height: 1.1; }
li svg { width: 100%; height: auto; }
@media (max-width: 860px) { .band { grid-template-columns: minmax(0, 1fr); } ul { max-width: 27rem; } }
</style>
