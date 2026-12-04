<script setup lang="ts">
import { onMounted } from 'vue'
import { RouterView } from 'vue-router'
import AmbientOrbs from './components/AmbientOrbs.vue'
import { verifyAdminAccess } from './lib/auth'

onMounted(() => {
  void verifyAdminAccess()
})
</script>

<template>
  <RouterView v-slot="{ Component, route }">
    <!-- The admin panel has its own layout and stays mounted while moving between its pages. -->
    <component :is="Component" v-if="route.meta.admin" />
    <div v-else :key="route.fullPath" class="app-shell relative isolate overflow-hidden">
      <AmbientOrbs />
      <component :is="Component" class="relative z-10" />
    </div>
  </RouterView>
</template>
