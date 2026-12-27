<script setup lang="ts">
import { CHEST_BASE, CHEST_LID, CHEST_OPEN_LID, COIN } from '@/lib/worldArt'
import CourseCover from './CourseCover.vue'
import PixelSprite from './PixelSprite.vue'

/** The course that was paid for flies out of a treasure chest. Decorative: the text next to it says the same. */
defineProps<{ title: string; image?: string | null }>()
const coins = Array.from({ length: 14 }, (_, n) => {
  const angle = (-160 + (n * 140) / 13) * (Math.PI / 180)
  const far = 90 + ((n * 53) % 70)
  return { '--x': `${Math.round(Math.cos(angle) * far)}px`, '--y': `${Math.round(Math.sin(angle) * far)}px`, animationDelay: `${0.95 + (n % 4) * 0.05}s` }
})
</script>

<template>
  <div class="scene" aria-hidden="true">
    <div class="rays" />
    <div class="course s-card"><CourseCover :title="title" :image="image" /></div>
    <span v-for="(coin, n) in coins" :key="n" class="coin" :style="coin"><PixelSprite :sprite="COIN" :scale="3" /></span>
    <div class="chest">
      <PixelSprite class="lid" :sprite="CHEST_LID" :scale="7" />
      <PixelSprite class="open" :sprite="CHEST_OPEN_LID" :scale="7" />
      <PixelSprite :sprite="CHEST_BASE" :scale="7" />
    </div>
    <div class="s-ground floor" />
  </div>
</template>

<style scoped>
.scene { position: relative; height: 21rem; overflow: hidden; background: linear-gradient(#1a0e33 0 35%, #24124f 35% 60%, #2f1868 60% 80%, #3d1f85 80%); }
.floor { position: absolute; inset: auto 0 0; height: 32px; }
.chest { position: absolute; left: 50%; bottom: 32px; margin-left: -56px; animation: shake .9s steps(9); }
.open { position: absolute; top: 0; left: 0; visibility: hidden; animation: appear 0s .9s forwards; }
.lid { animation: vanish 0s .9s forwards; }
@keyframes appear { to { visibility: visible; } }
@keyframes vanish { to { visibility: hidden; } }
@keyframes shake { 0%, 30% { transform: none; } 40%, 60%, 80% { transform: translate(-4px, 0); } 50%, 70%, 90% { transform: translate(4px, -4px); } 100% { transform: none; } }

.course { position: absolute; left: 50%; bottom: 9.6rem; width: 15rem; margin-left: -7.5rem; animation: out .6s .9s steps(8) backwards, float 2.4s 1.5s steps(4) infinite alternate; }
@keyframes out { from { transform: translateY(8rem) scale(.08); } 70% { transform: translateY(-1rem) scale(1.08); } }
@keyframes float { to { transform: translateY(-8px); } }

/* Turns behind the cover, in steps like everything else. */
.rays { position: absolute; left: 50%; bottom: 6rem; width: 44rem; height: 44rem; margin: 0 0 -14rem -22rem; background: repeating-conic-gradient(#5a2cb0 0 12deg, transparent 0 24deg); opacity: 0; animation: light 0s .9s forwards, turn 8s .9s steps(48) infinite; }
@keyframes light { to { opacity: .55; } }
@keyframes turn { to { transform: rotate(24deg); } }

.coin { position: absolute; left: 50%; bottom: 7rem; margin-left: -7px; line-height: 0; opacity: 0; animation: coin .9s steps(10); }
@keyframes coin { 0% { opacity: 1; transform: none; } 45% { transform: translate(calc(var(--x) * .7), var(--y)); } 90% { opacity: 1; } 100% { opacity: 0; transform: translate(var(--x), 60px); } }
</style>
