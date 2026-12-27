<script lang="ts">
/** The open windows, the newest last: Escape closes only that one. */
const openWindows: symbol[] = []
</script>

<script setup lang="ts">
import { onBeforeUnmount, onMounted } from 'vue'

const props = withDefaults(defineProps<{ title: string; width?: string; side?: boolean }>(), { width: '520px', side: false })
const emit = defineEmits<{ close: [] }>()

const me = Symbol('window')

function onKey(event: KeyboardEvent) {
  if (event.key === 'Escape' && openWindows.at(-1) === me) emit('close')
}
onMounted(() => {
  openWindows.push(me)
  window.addEventListener('keydown', onKey)
})
onBeforeUnmount(() => {
  openWindows.splice(openWindows.indexOf(me), 1)
  window.removeEventListener('keydown', onKey)
})
</script>

<template>
  <Teleport to="body">
    <div class="admin a-overlay" :class="{ side: props.side }" @mousedown.self="emit('close')">
      <section class="a-dialog a-card" role="dialog" aria-modal="true" :aria-label="title" :style="{ width: props.width }">
        <header class="a-card-head">
          <h2>{{ title }}</h2>
          <button class="a-btn a-btn-ghost a-icon-btn" aria-label="Close" @click="emit('close')">✕</button>
        </header>
        <div class="a-dialog-body"><slot /></div>
        <footer v-if="$slots.footer" class="a-dialog-foot"><slot name="footer" /></footer>
      </section>
    </div>
  </Teleport>
</template>

<style scoped>
.a-overlay { position: fixed; inset: 0; z-index: 60; min-height: 0; background: rgb(10 4 24 / 82%); display: grid; grid-template-columns: minmax(0, 1fr); place-items: center; padding: 16px; }
.a-dialog { max-width: 100%; max-height: calc(100svh - 32px); display: flex; flex-direction: column; }
.a-dialog-body { padding: 18px; overflow: auto; }
.a-dialog-foot { display: flex; justify-content: flex-end; gap: 8px; padding: 14px 18px; border-top: 1px solid var(--a-border); }
@media (max-width: 900px) {
  .a-dialog-foot { flex-wrap: wrap; padding: 10px 14px calc(10px + env(safe-area-inset-bottom)); }
  .a-dialog-body { padding: 14px; }
  .side .a-card-head { padding-top: calc(14px + env(safe-area-inset-top)); }
}
.side { place-items: stretch end; padding: 0; }
.side .a-dialog { height: 100svh; max-height: 100svh; border-width: 0 0 0 3px; }
</style>
