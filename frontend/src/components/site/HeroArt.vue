<script setup lang="ts">
import { computed } from 'vue'
import type { HeroLayer, HeroSettings } from '@/lib/hero'
import boy640 from '@/assets/hero/coding-boy-640.webp'
import boy1100 from '@/assets/hero/coding-boy-1100.webp'
import sword700 from '@/assets/hero/coding-sword-700.webp'
import sword1300 from '@/assets/hero/coding-sword-1300.webp'

/**
 * The home-page hero art: a character and a sword layered in a square box.
 * In the admin editor, `selected` highlights a layer and the layer elements carry
 * `data-layer` so the editor can drag them.
 */
const props = defineProps<{ hero: HeroSettings; selected?: 'character' | 'sword' | null; editing?: boolean }>()

const style = (layer: HeroLayer) => ({
  left: `${layer.x}%`,
  top: `${layer.y}%`,
  width: `${layer.width}%`,
  transform: `translate(-50%, -50%) rotate(${layer.rotation}deg)`,
})
const character = computed(() => props.hero.character)
const sword = computed(() => props.hero.sword)
</script>

<template>
  <div class="hero-art" :class="{ editing }">
    <div class="halo" aria-hidden="true" />
    <div class="layer" data-layer="character" :class="{ selected: selected === 'character' }" :style="style(character)">
      <img v-if="character.imageUrl" :src="character.imageUrl" alt="" draggable="false" fetchpriority="high" decoding="async" />
      <img v-else :srcset="`${boy640} 640w, ${boy1100} 1100w`" sizes="(max-width: 860px) 80vw, 560px" :src="boy1100" alt="" width="1100" height="1100" draggable="false" fetchpriority="high" decoding="async" />
    </div>
    <div v-if="hero.swordVisible" class="layer" data-layer="sword" :class="{ selected: selected === 'sword' }" :style="style(sword)">
      <div :class="{ float: hero.swordFloat && !editing }">
        <img v-if="sword.imageUrl" :src="sword.imageUrl" alt="" draggable="false" decoding="async" />
        <img v-else :srcset="`${sword700} 700w, ${sword1300} 1300w`" sizes="(max-width: 860px) 70vw, 520px" :src="sword1300" alt="" width="1300" height="650" draggable="false" decoding="async" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.hero-art { position: relative; aspect-ratio: 1; width: 100%; }
.halo { position: absolute; inset: 12%; border-radius: 50%; background: radial-gradient(circle, color-mix(in srgb, var(--color-primary) 45%, transparent), transparent 68%); pointer-events: none; }
.layer { position: absolute; }
.layer img { display: block; width: 100%; height: auto; user-select: none; -webkit-user-drag: none; }
.float { animation: float 3.6s ease-in-out infinite; }
@keyframes float { 50% { transform: translateY(-10px); } }
.editing .layer { cursor: grab; touch-action: none; }
.editing .layer:active { cursor: grabbing; }
.editing .layer.selected { outline: 2px dashed var(--color-accent); outline-offset: 4px; }
</style>
