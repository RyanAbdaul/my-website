<script setup lang="ts">
import { onMounted } from 'vue'
import { RouterView } from 'vue-router'
import { verifyAdminAccess } from './lib/auth'

// Loads who is signed in (name, role) once on start-up.
onMounted(() => void verifyAdminAccess())
</script>

<template>
  <RouterView />
</template>
