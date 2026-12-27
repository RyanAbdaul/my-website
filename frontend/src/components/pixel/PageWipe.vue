<script setup lang="ts">
import { onBeforeUnmount, ref } from 'vue'
import { useRouter } from 'vue-router'
import { lang } from '@/lib/i18n'
import { random } from '@/lib/stage'

/**
 * A new page appears from behind a wall of blocks that falls apart across the screen. The page is there from the first
 * moment, so nobody waits for it, and clicks go through. The opening film ends with it too.
 */
const LASTS = 280
const BLOCK = 48
const router = useRouter()
const canvas = ref<HTMLCanvasElement>()
const on = ref(false)
let request: number | undefined
let giveUp: ReturnType<typeof setTimeout> | undefined

function end() {
  if (request !== undefined) cancelAnimationFrame(request)
  clearTimeout(giveUp)
  request = undefined
  on.value = false
}

function wipe() {
  const box = canvas.value
  const context = box?.getContext('2d')
  if (!box || !context) return
  end()
  const [columns, lines] = [Math.ceil(window.innerWidth / BLOCK), Math.ceil(window.innerHeight / BLOCK)]
  box.width = columns
  box.height = lines
  box.style.width = `${columns * BLOCK}px`
  box.style.height = `${lines * BLOCK}px`
  const mirrored = lang.value === 'ar'
  const draw = (t: number) => {
    context.clearRect(0, 0, columns, lines)
    for (let y = 0; y < lines; y++)
      for (let x = 0; x < columns; x++) {
        const across = (mirrored ? columns - 1 - x : x) / columns
        const left = across * 0.72 + random(x, y) * 0.28 - t * 1.06
        if (left <= 0) continue
        context.fillStyle = left < 0.07 ? '#8328e6' : left < 0.14 ? '#3a2176' : '#1c0f3a'
        context.fillRect(x, y, 1, 1)
      }
  }
  draw(0)
  on.value = true
  let began: number | undefined
  const tick = (now: number) => {
    began ??= now
    const t = (now - began) / LASTS
    if (t >= 1) return end()
    draw(t)
    request = requestAnimationFrame(tick)
  }
  request = requestAnimationFrame(tick)
  // A page that isn't on the screen gets no frames, and must not stay behind the wall.
  giveUp = setTimeout(end, 2 * LASTS)
}
/** Only from one kind of page to another: not at the start, not in the admin panel, not from one short to the next. */
const stop = router.afterEach((to, from, failure) => {
  if (failure || !from.name || to.name === from.name || to.path.startsWith('/admin') || from.path.startsWith('/admin')) return
  if (!window.matchMedia('(prefers-reduced-motion: reduce)').matches) wipe()
})
defineExpose({ wipe })
onBeforeUnmount(() => {
  stop()
  end()
})
</script>

<template>
  <canvas v-show="on" ref="canvas" class="wipe" aria-hidden="true" />
</template>

<style scoped>
.wipe { position: fixed; top: 0; left: 0; z-index: 90; image-rendering: pixelated; pointer-events: none; }
</style>
