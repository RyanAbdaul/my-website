<script setup lang="ts">
import { computed } from 'vue'
import type { HeroLayer, HeroSettings } from '@/lib/hero'
import boy640 from '@/assets/hero/coding-boy-640.webp'
import boy1100 from '@/assets/hero/coding-boy-1100.webp'
import PixelSword from '@/components/pixel/PixelSword.vue'

/**
 * The home-page hero art: a character and the 3D pixel sword layered in a square box.
 * A sword picture uploaded in the admin replaces the 3D one.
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
    <div class="layer" data-layer="character" :class="{ selected: selected === 'character' }" :style="style(character)">
      <img v-if="character.imageUrl" :src="character.imageUrl" alt="" draggable="false" fetchpriority="high" decoding="async" />
      <img v-else :srcset="`${boy640} 640w, ${boy1100} 1100w`" sizes="(max-width: 860px) 80vw, 560px" :src="boy1100" alt="" width="1100" height="1100" draggable="false" fetchpriority="high" decoding="async" />
    </div>
    <div v-if="hero.swordVisible" class="layer" data-layer="sword" :class="{ selected: selected === 'sword' }" :style="style(sword)">
      <div v-if="sword.imageUrl" :class="{ float: hero.swordFloat && !editing }">
        <img :src="sword.imageUrl" alt="" draggable="false" decoding="async" />
      </div>
      <PixelSword v-else :animate="hero.swordFloat && !editing" />
    </div>
  </div>
</template>

<style scoped>
.hero-art { position: relative; aspect-ratio: 1; width: 100%; }
.layer { position: absolute; }
.layer img { display: block; width: 100%; height: auto; user-select: none; -webkit-user-drag: none; }
.float { animation: float 3.6s steps(6) infinite alternate; }
@keyframes float { to { transform: translateY(-12px); } }
.editing .layer { cursor: grab; touch-action: none; }
.editing .layer:active { cursor: grabbing; }
.editing .layer.selected { outline: 3px dashed var(--color-gold); outline-offset: 4px; }
</style>
