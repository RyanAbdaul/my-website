<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { items, markAllRead, markRead, unread } from '../notifications'
import { timeAgo } from '../format'
import type { AdminNotification } from '../types'

const open = ref(false)
const root = ref<HTMLElement>()
const router = useRouter()

function openNotification(notification: AdminNotification) {
  void markRead(notification)
  open.value = false
  if (notification.link) void router.push(notification.link)
}
function onDocumentClick(event: MouseEvent) {
  if (open.value && root.value && !root.value.contains(event.target as Node)) open.value = false
}
onMounted(() => document.addEventListener('mousedown', onDocumentClick))
onBeforeUnmount(() => document.removeEventListener('mousedown', onDocumentClick))
</script>

<template>
  <div ref="root" class="bell">
    <button class="a-btn a-btn-ghost" :aria-label="`Notifications, ${unread} unread`" @click="open = !open">
      <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true">
        <path d="M18 8a6 6 0 1 0-12 0c0 7-3 9-3 9h18s-3-2-3-9" /><path d="M13.7 21a2 2 0 0 1-3.4 0" />
      </svg>
      <span v-if="unread" class="a-count">{{ unread > 99 ? '99+' : unread }}</span>
    </button>
    <div v-if="open" class="panel a-card">
      <div class="a-card-head">
        <h3>Notifications</h3>
        <button v-if="unread" class="a-btn a-btn-ghost a-btn-sm" @click="markAllRead">Mark all read</button>
      </div>
      <div v-if="!items.length" class="a-empty"><b>All quiet</b>New payments will show up here instantly.</div>
      <button v-for="item in items" :key="item.id" class="item" :class="{ unread: !item.read }" @click="openNotification(item)">
        <strong>{{ item.title }}</strong>
        <span v-if="item.body" class="a-muted">{{ item.body }}</span>
        <small class="a-muted">{{ timeAgo(item.createdAt) }}</small>
      </button>
    </div>
  </div>
</template>

<style scoped>
.bell { position: relative; }
.panel { position: absolute; right: 0; top: calc(100% + 8px); width: min(380px, calc(100vw - 24px)); max-height: 70svh; overflow: auto; z-index: 50; box-shadow: 0 20px 60px rgb(0 0 0 / 55%); }
.item { display: grid; gap: 3px; width: 100%; text-align: left; padding: 12px 16px; border: 0; border-bottom: 1px solid var(--a-border); background: transparent; color: inherit; cursor: pointer; }
.item:hover { background: var(--a-raised); }
.item.unread { box-shadow: inset 3px 0 0 var(--color-primary); }
.item.unread strong::after { content: ''; display: inline-block; width: 7px; height: 7px; border-radius: 50%; background: var(--color-accent); margin-left: 8px; vertical-align: middle; }
</style>
