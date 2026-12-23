<script setup lang="ts">
import PixelMascot from './PixelMascot.vue'

/** Course progress with the boy standing at the point the student has reached. He walks when it changes. */
defineProps<{ percent: number; label: string }>()
</script>

<template>
  <div class="trail" role="progressbar" :aria-label="label" :aria-valuenow="percent" aria-valuemin="0" aria-valuemax="100">
    <div class="track">
      <div class="walker" :style="{ left: `${percent}%` }"><PixelMascot :pose="percent >= 100 ? 'cheer' : 'stand'" :scale="2" /></div>
      <div class="s-progress"><span :style="{ width: `${percent}%` }" /></div>
    </div>
  </div>
</template>

<style scoped>
.trail { padding: 47px 18px 3px; }
.track { position: relative; }
.track .s-progress { margin: 0 -18px; }
.walker { position: absolute; bottom: 15px; transform: translateX(-50%); transition: left .9s steps(9); }
</style>
