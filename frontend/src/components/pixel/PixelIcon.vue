<script setup lang="ts">
import { computed } from 'vue'
import { ICONS, spritePaths, spriteSize, type IconName } from '@/lib/sprites'

/** One-colour pixel icon in the current text colour, drawn on a 9-pixel grid. */
const props = withDefaults(defineProps<{ name: IconName; scale?: number }>(), { scale: 2 })
const size = computed(() => spriteSize(ICONS[props.name]))
const path = computed(() => spritePaths(ICONS[props.name])[0]?.d)
</script>

<template>
  <svg :viewBox="`0 0 ${size.width} ${size.height}`" :width="size.width * scale" :height="size.height * scale" shape-rendering="crispEdges" fill="currentColor" aria-hidden="true" focusable="false" :class="{ arrow: name === 'left' || name === 'right' }">
    <path :d="path" />
  </svg>
</template>

<style scoped>
svg { display: inline-block; flex: none; vertical-align: middle; }
/* Previous and next point the other way in Arabic. */
.arrow:dir(rtl) { transform: scaleX(-1); }
</style>
