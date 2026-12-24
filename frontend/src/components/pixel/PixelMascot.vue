<script setup lang="ts">
import { nextTick, onBeforeUnmount, ref } from 'vue'
import { t } from '@/lib/i18n'
import { nextQuip } from '@/lib/quips'
import { MASCOT, type MascotPose } from '@/lib/sprites'
import PixelSprite from './PixelSprite.vue'

/** The academy's boy as a small sprite. Decorative, so hidden from screen readers. Point at him and he says something, unless he is `quiet` because he is already saying something else. */
const props = withDefaults(defineProps<{ pose?: MascotPose; scale?: number; quiet?: boolean }>(), { pose: 'stand', scale: 4 })

const boy = ref<HTMLElement>()
const bubble = ref<HTMLElement>()
const quip = ref('')
const place = ref({ left: 0, top: 0, tail: 0, below: false })
let timer: ReturnType<typeof setTimeout> | undefined

/** The bubble hangs on the page itself, so no card cuts it off; it stays inside the window and turns below when there is no room above. */
async function talk() {
  if (props.quiet) return
  quip.value = nextQuip()
  clearTimeout(timer)
  window.addEventListener('scroll', hush, { capture: true, passive: true, once: true })
  await nextTick()
  if (!boy.value || !bubble.value) return
  const he = boy.value.getBoundingClientRect()
  const { offsetWidth: width, offsetHeight: height } = bubble.value
  const middle = he.left + he.width / 2
  const left = Math.max(12, Math.min(document.documentElement.clientWidth - width - 12, middle - width / 2))
  const header = document.querySelector('.site-header')?.getBoundingClientRect().bottom ?? 0
  const below = he.top - height - 18 < Math.max(0, header)
  place.value = { left, top: below ? he.bottom + 14 : he.top - height - 14, tail: Math.max(14, Math.min(width - 14, middle - left)), below }
}
function hush() {
  clearTimeout(timer)
  window.removeEventListener('scroll', hush, { capture: true })
  quip.value = ''
}
function onEnter(event: PointerEvent) {
  if (event.pointerType === 'mouse') void talk()
}
function onLeave(event: PointerEvent) {
  if (event.pointerType === 'mouse') hush()
}
/** There is no pointing on a phone, so a tap does it. A click with the mouse brings the next one. */
function onClick() {
  void talk()
  timer = setTimeout(hush, 3000)
}
onBeforeUnmount(hush)
</script>

<template>
  <span ref="boy" class="mascot" :class="pose" aria-hidden="true" @pointerenter="onEnter" @pointerleave="onLeave" @click="onClick">
    <PixelSprite :sprite="MASCOT[pose].open" :scale="scale" />
    <PixelSprite class="blink" :sprite="MASCOT[pose].shut" :scale="scale" />
    <Teleport to="body">
      <span v-if="quip" ref="bubble" class="quip" :class="{ below: place.below }" aria-hidden="true" :style="{ left: `${place.left}px`, top: `${place.top}px`, '--tail': `${place.tail}px` }">{{ t(quip) }}</span>
    </Teleport>
  </span>
</template>

<style scoped>
.mascot { position: relative; display: inline-block; line-height: 0; }
.blink { position: absolute; inset: 0; opacity: 0; animation: blink 4.6s step-end infinite; }
@keyframes blink { 0%, 100% { opacity: 0; } 94% { opacity: 1; } 97% { opacity: 0; } }
.cheer { animation: hop .5s steps(4) 3; }
@keyframes hop { 50% { transform: translateY(-12px); } }

.quip { --px: 3px; position: fixed; z-index: 70; width: max-content; max-width: min(15rem, calc(100vw - 24px)); box-sizing: border-box; padding: .55rem .85rem .7rem; background: #f2ecff; color: #2b1759; box-shadow: var(--outline); font-family: var(--font-pixel); font-weight: 500; font-size: 1.35rem; line-height: 1.1; text-align: center; text-wrap: balance; pointer-events: none; animation: pop .16s steps(3); }
/* The tail: a black step with a lighter one inside. */
.quip::before, .quip::after { content: ''; position: absolute; left: var(--tail); transform: translateX(-50%); }
.quip::before { bottom: -12px; width: 6px; height: 12px; background: #000; box-shadow: -6px -3px 0 #000, 6px -3px 0 #000; }
.quip::after { bottom: -6px; width: 6px; height: 9px; background: #f2ecff; box-shadow: -3px -3px 0 #f2ecff, 3px -3px 0 #f2ecff; }
.quip.below::before { top: -12px; bottom: auto; box-shadow: -6px 3px 0 #000, 6px 3px 0 #000; }
.quip.below::after { top: -6px; bottom: auto; box-shadow: -3px 3px 0 #f2ecff, 3px 3px 0 #f2ecff; }
@keyframes pop { from { transform: scale(.6); } }
@media (prefers-reduced-motion: reduce) { .blink, .cheer, .quip { animation: none; } }
</style>
