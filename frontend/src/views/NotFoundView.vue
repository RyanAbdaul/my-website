<script setup lang="ts">
import BugSmash from '@/components/pixel/BugSmash.vue'
import { t } from '@/lib/i18n'
</script>

<template>
  <section class="s-section s-narrow lost">
    <h1 class="s-h1">{{ t('This page doesn\'t exist') }}</h1>
    <p class="s-lead">{{ t('The link may be old or mistyped.') }}</p>
    <div class="row">
      <RouterLink to="/" class="s-btn s-btn-primary">{{ t('Go home') }}</RouterLink>
      <RouterLink to="/courses" class="s-btn">{{ t('Browse courses') }}</RouterLink>
    </div>
    <BugSmash class="game" />
  </section>
</template>

<style scoped>
.lost { text-align: center; }
.s-lead { margin-inline: auto; }
.row { display: flex; flex-wrap: wrap; gap: .75rem; justify-content: center; margin-top: 2rem; }
.game { margin-top: 3rem; }
</style>
