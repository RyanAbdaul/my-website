<script setup lang="ts">
import { computed } from 'vue'
import { translate } from '@/lib/i18n'

/** A translated sentence with bold text or links in it: each {name} in the text is filled by the slot of that name. */
const props = defineProps<{ text: string }>()
const parts = computed(() => translate(props.text).split(/(\{\w+})/).filter(Boolean)
  .map((part) => (/^\{\w+}$/.test(part) ? { slot: part.slice(1, -1) } : { text: part })))
</script>

<template><template v-for="(part, index) in parts" :key="index"><slot v-if="part.slot" :name="part.slot" /><template v-else>{{ part.text }}</template></template></template>
