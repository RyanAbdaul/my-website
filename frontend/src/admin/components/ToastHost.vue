<script setup lang="ts">
import { closeToast, toasts, type Toast } from '../ui'

function act(item: Toast) {
  closeToast(item.id)
  item.action?.run()
}
</script>

<template>
  <div class="toasts" aria-live="polite">
    <TransitionGroup name="toast">
      <div v-for="item in toasts" :key="item.id" class="toast" :class="item.kind" role="status">
        <span>{{ item.kind === 'error' ? '⚠' : item.kind === 'info' ? '•' : '✓' }}</span>{{ item.message }}
        <button v-if="item.action" class="a-btn a-btn-sm" @click="act(item)">{{ item.action.label }}</button>
      </div>
    </TransitionGroup>
  </div>
</template>

<style scoped>
.toasts { position: fixed; right: 16px; bottom: 16px; z-index: 80; display: grid; gap: 8px; max-width: min(420px, calc(100vw - 32px)); }
.toast { display: flex; gap: 10px; align-items: flex-start; padding: 11px 14px; background: var(--a-raised); border: 1px solid var(--a-border-strong); box-shadow: 0 10px 30px rgb(0 0 0 / 45%); line-height: 1.4; }
.toast .a-btn { margin: -3px -4px -3px auto; }
@media (max-width: 900px) { .toasts { left: 12px; right: 12px; bottom: calc(76px + env(safe-area-inset-bottom)); max-width: none; } }
.toast.success span { color: var(--a-ok); }
.toast.error { border-color: color-mix(in srgb, var(--a-danger) 50%, transparent); }
.toast.error span { color: var(--a-danger); }
.toast.info span { color: var(--color-accent); }
.toast-enter-active, .toast-leave-active { transition: all .2s ease; }
.toast-enter-from, .toast-leave-to { opacity: 0; transform: translateY(8px); }
</style>
