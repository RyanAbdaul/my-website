<script setup lang="ts">
/** Payments and where they go: one place for everything about money. */
defineProps<{ current: 'list' | 'settings' }>()
</script>

<template>
  <nav class="a-tabs" aria-label="Payments">
    <RouterLink to="/admin/payments" class="a-tab" :aria-current="current === 'list' ? 'page' : undefined">Received</RouterLink>
    <RouterLink to="/admin/payments/settings" class="a-tab" :aria-current="current === 'settings' ? 'page' : undefined">Where the money goes</RouterLink>
  </nav>
</template>
