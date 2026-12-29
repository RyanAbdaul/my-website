<script setup lang="ts">
import { SCENES } from '@/lib/sprites'

/** The colour of something on the map. null: the site picks one. */
const chosen = defineModel<string | null>({ required: true })
defineProps<{ label: string }>()
</script>

<template>
  <div class="colors" role="group" :aria-label="label">
    <button type="button" class="auto" :class="{ on: !chosen }" :aria-pressed="!chosen" @click="chosen = null">Auto</button>
    <button v-for="(scene, name) in SCENES" :key="name" type="button" :class="{ on: chosen === name }" :style="{ background: scene.glow }" :aria-label="scene.label" :title="scene.label" :aria-pressed="chosen === name" @click="chosen = name" />
  </div>
</template>

<style scoped>
.colors { display: flex; flex-wrap: wrap; gap: 8px; }
button { width: 44px; height: 36px; border: 2px solid #000; color: inherit; cursor: var(--cursor-pointer); }
.auto { width: auto; padding: 0 12px; background: var(--a-raised); font: inherit; font-size: 13px; }
.on { border-color: var(--color-gold); box-shadow: inset 0 0 0 2px #000; }
</style>
