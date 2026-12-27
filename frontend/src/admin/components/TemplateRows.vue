<script setup lang="ts">
import { nextTick, ref, watch } from 'vue'
import type { Template } from '../templateSearch'

/** Templates to pick from, one marked for Enter. Buttons for each one go in the slot. */
const props = defineProps<{ id: string; options: Template[]; marked: number }>()
const emit = defineEmits<{ pick: [template: Template] }>()
const list = ref<HTMLUListElement>()
watch(() => [props.marked, props.options], () => nextTick(() => list.value?.children[props.marked]?.scrollIntoView({ block: 'nearest' })))
</script>

<template>
  <ul :id="id" ref="list" role="listbox" aria-label="Templates">
    <li v-for="(template, index) in options" :key="template.id" role="presentation" :class="{ marked: index === marked }">
      <button :id="`${id}-${index}`" type="button" class="use" role="option" tabindex="-1" :aria-selected="index === marked" @click="emit('pick', template)">
        <b dir="auto">{{ template.name }}</b><small class="a-muted" dir="auto">{{ template.text }}</small>
      </button>
      <kbd v-if="index === marked" class="a-key">Enter</kbd>
      <slot :template="template" />
    </li>
  </ul>
</template>

<style scoped>
ul { list-style: none; margin: 0; padding: 0; overflow-y: auto; }
li { display: flex; align-items: center; gap: 2px; border-inline-start: 3px solid transparent; }
li + li { border-top: 1px solid var(--a-border); }
li:hover { background: var(--a-raised); }
li.marked { background: var(--a-raised); border-inline-start-color: var(--color-gold); }
.a-key { margin-inline-end: 8px; }
.use { flex: 1; min-width: 0; display: grid; gap: 2px; padding: 9px 10px; border: 0; background: none; color: inherit; font: inherit; text-align: start; cursor: var(--cursor-pointer); }
.use :is(b, small) { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
</style>
