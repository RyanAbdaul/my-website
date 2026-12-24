<script setup lang="ts">
import { computed } from 'vue'
import { inkOn, siteOf, SOCIAL_SITES } from '@/lib/social'
import { spritePaths, spriteSize } from '@/lib/sprites'

/** A coloured pixel tile with a site's sign, or with the owner's own picture. */
const props = withDefaults(defineProps<{ icon: string; color: string; scale?: number }>(), { scale: 2 })
const site = computed(() => siteOf(props.icon))
const art = computed(() => SOCIAL_SITES[site.value ?? 'link'].art)
const size = computed(() => spriteSize(art.value))
const picture = computed(() => (!site.value && !props.icon.startsWith('pixel:') ? props.icon : null))
</script>

<template>
  <span class="tile" :style="{ background: color, color: inkOn(color), '--side': `${scale * 22}px` }" aria-hidden="true">
    <img v-if="picture" :src="picture" alt="" decoding="async" />
    <svg v-else :viewBox="`0 0 ${size.width} ${size.height}`" :width="size.width * scale" :height="size.height * scale" shape-rendering="crispEdges" fill="currentColor" focusable="false">
      <path :d="spritePaths(art)[0]?.d" />
    </svg>
  </span>
</template>

<style scoped>
.tile { --px: 3px; display: grid; place-items: center; flex: none; width: var(--side); height: var(--side); margin: var(--px); overflow: hidden; box-shadow: var(--outline), inset 0 -3px 0 rgb(0 0 0 / .3), inset 0 3px 0 rgb(255 255 255 / .22); }
.tile svg { display: block; }
.tile img { width: 100%; height: 100%; object-fit: cover; }
</style>
