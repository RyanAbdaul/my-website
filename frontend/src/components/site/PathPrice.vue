<script setup lang="ts">
import { computed } from 'vue'
import { isFree, price } from '@/lib/format'
import { t } from '@/lib/i18n'
import { isSoon, type Path } from '@/lib/paths'

/** "X instead of Y" for a path or a package. A path without a price only says that it is free when all its open courses are. */
const props = defineProps<{ path: Path; small?: boolean }>()
const open = computed(() => props.path.courses.filter((item) => !isSoon(item)))
const free = computed(() => !props.path.price && !!open.value.length && open.value.every((item) => isFree(item.course)))
</script>

<template>
  <p v-if="path.owned" class="price free">{{ t('You have it') }}</p>
  <p v-else-if="path.price" class="price" :class="{ small }">
    <b>{{ price(path.price) }}</b>
    <span v-if="path.regularPrice">{{ t('instead of') }} <s>{{ price(path.regularPrice) }}</s></span>
  </p>
  <p v-else-if="free" class="price free" :class="{ small }">{{ t('Free') }}</p>
</template>

<style scoped>
.price { display: flex; flex-wrap: wrap; align-items: baseline; gap: .2rem .7rem; margin: 0; color: var(--color-gold); font-family: var(--font-pixel); font-weight: 500; font-size: 1.8rem; line-height: 1.1; }
.price b { font-weight: 600; }
.price span { color: var(--color-muted-ink); font-weight: 450; font-size: .72em; }
.price.small { font-size: 1.4rem; }
.price.free { color: var(--color-ok); }
</style>
