<script setup lang="ts">
import { computed } from 'vue'
import { isPictureUrl, ITEM_SCENE, itemFor, ITEMS, parseCover, SCENES } from '@/lib/sprites'
import PixelSprite from './PixelSprite.vue'

/** A course's cover: an uploaded picture, a cover chosen from the gallery, or one that suits the title. */
const props = defineProps<{ title: string; image?: string | null }>()
const picture = computed(() => (isPictureUrl(props.image) ? props.image : null))
const drawn = computed(() => {
  const chosen = parseCover(props.image)
  if (chosen) return chosen
  const item = itemFor(props.title)
  return { item, scene: ITEM_SCENE[item] }
})
</script>

<template>
  <div class="cover" :style="{ '--glow': SCENES[drawn.scene].glow }">
    <img v-if="picture" :src="picture" alt="" loading="lazy" decoding="async" />
    <template v-else>
      <PixelSprite class="item" :sprite="ITEMS[drawn.item]" />
      <span class="floor" aria-hidden="true" />
    </template>
  </div>
</template>

<style scoped>
.cover {
  position: relative; aspect-ratio: 16 / 9; overflow: hidden; display: grid; place-items: center;
  background: linear-gradient(#24134c 0 30%, color-mix(in srgb, var(--glow) 45%, #24134c) 30% 55%, color-mix(in srgb, var(--glow) 75%, #24134c) 55% 75%, var(--glow) 75%);
}
.cover img { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
.item { width: 30%; margin-bottom: 4%; }
.floor { position: absolute; inset: auto 0 0; height: 14%; background: url('@/assets/pixel/tiles.png') 0 0 / 64px 32px; border-top: 3px solid #000; image-rendering: pixelated; }
</style>
