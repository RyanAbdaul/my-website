<script setup lang="ts">
import PixelPortrait from '@/components/pixel/PixelPortrait.vue'
import type { PhotoPlace } from '@/lib/types'

/** The photo on the About page in front of its moon. The admin panel shows the same, to place the photo. */
defineProps<{ src: string | null; alt: string; place: PhotoPlace }>()
const emit = defineEmits<{ error: [] }>()
</script>

<template>
  <div class="art">
    <PixelPortrait v-if="src" class="me" :src="src" :alt="alt" :place="place" @error="emit('error')" />
  </div>
</template>

<style scoped>
/* A stepped moon behind the photo lifts the dark hair and jacket off the night sky. */
.art { position: relative; align-self: end; display: grid; justify-items: center; padding-top: 2.5rem; min-height: 24rem; align-items: end; }
.art::before {
  content: ''; position: absolute; left: 50%; bottom: -10%; width: min(100%, 34rem); aspect-ratio: 1; transform: translateX(-50%);
  background: var(--color-primary);
  clip-path: polygon(30% 0, 70% 0, 70% 4%, 80% 4%, 80% 10%, 90% 10%, 90% 20%, 96% 20%, 96% 30%, 100% 30%, 100% 100%, 0 100%, 0 30%, 4% 30%, 4% 20%, 10% 20%, 10% 10%, 20% 10%, 20% 4%, 30% 4%);
}
.me { position: relative; width: min(100%, 31rem); image-rendering: auto; }
@media (max-width: 860px) {
  .art { padding-top: 2rem; min-height: 0; }
  .me { width: min(88%, 24rem); }
  .art::before { width: min(96%, 26rem); }
}
</style>
