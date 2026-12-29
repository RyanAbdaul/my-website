<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import type { Boss } from '@/lib/bosses'
import { FILM_FPS, TICKS } from '@/lib/bossFilm'
import { drawLair, LAIR_STILL, type Standing } from '@/lib/bossLair'
import { filmSize } from '@/lib/bossPlace'
import { usePixelLoop } from '@/lib/pixelLoop'
import type { SceneName } from '@/lib/sprites'

/** The fight with a boss as it stands, as wide and as high as its container. Decorative: the page says the same in words. */
const props = defineProps<{ boss: Boss; scene?: SceneName; standing: Standing }>()
const box = ref<HTMLElement>()
const canvas = ref<HTMLCanvasElement>()
const width = ref(0)
let time = 0
const { resize, redraw } = usePixelLoop(canvas, {
  width: 112, height: 100, fps: FILM_FPS / 2,
  step: (seconds) => (time += seconds),
  draw: (image, still) => drawLair(image, { boss: props.boss, scene: props.scene, width: image.width, height: image.height, standing: props.standing }, still ? LAIR_STILL : time * TICKS),
})
function fit() {
  if (!box.value?.clientWidth) return
  const size = filmSize(box.value.clientWidth, box.value.clientHeight)
  resize(size.width, size.height)
  width.value = size.width * size.scale
}
let observer: ResizeObserver | undefined
onMounted(() => {
  fit()
  observer = new ResizeObserver(fit)
  observer.observe(box.value!)
})
onBeforeUnmount(() => observer?.disconnect())
watch(() => [props.boss, props.scene, props.standing], () => {
  time = 0
  redraw()
})
</script>

<template>
  <div ref="box" class="lair" aria-hidden="true"><canvas ref="canvas" :style="{ width: `${width}px` }" /></div>
</template>

<style scoped>
.lair { position: relative; direction: ltr; overflow: hidden; background: #0d0620; }
canvas { position: absolute; top: 0; left: 0; display: block; max-width: none; image-rendering: pixelated; }
</style>
