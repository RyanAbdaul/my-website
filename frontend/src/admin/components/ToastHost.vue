<script setup lang="ts">
import { toasts } from '../ui'
</script>

<template>
  <div class="toasts" aria-live="polite">
    <TransitionGroup name="toast">
      <div v-for="item in toasts" :key="item.id" class="toast" :class="item.kind" role="status">
        <span>{{ item.kind === 'error' ? '⚠' : item.kind === 'info' ? '•' : '✓' }}</span>{{ item.message }}
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.toasts { position: fixed; right: 16px; bottom: 16px; z-index: 80; display: grid; gap: 8px; max-width: min(420px, calc(100vw - 32px)); }
.toast { display: flex; gap: 10px; align-items: flex-start; padding: 11px 14px; border-radius: 11px; background: var(--a-raised); border: 1px solid var(--a-border-strong); box-shadow: 0 10px 30px rgb(0 0 0 / 45%); line-height: 1.4; }
.toast.success span { color: var(--a-ok); }
.toast.error { border-color: color-mix(in srgb, var(--a-danger) 50%, transparent); }
.toast.error span { color: var(--a-danger); }
.toast.info span { color: var(--color-accent); }
.toast-enter-active, .toast-leave-active { transition: all .2s ease; }
.toast-enter-from, .toast-leave-to { opacity: 0; transform: translateY(8px); }
</style>
