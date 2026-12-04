<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { confirmState } from '../ui'
import AModal from './AModal.vue'

const typed = ref('')
const request = computed(() => confirmState.current)
watch(request, () => (typed.value = ''))
const canConfirm = computed(() => !request.value?.typeToConfirm || typed.value.trim() === request.value.typeToConfirm)

function finish(value: boolean) {
  request.value?.resolve(value)
  confirmState.current = null
}
</script>

<template>
  <AModal v-if="request" :title="request.title" width="440px" @close="finish(false)">
    <p v-if="request.message" class="a-muted" style="margin: 0 0 12px; line-height: 1.5">{{ request.message }}</p>
    <div v-if="request.typeToConfirm" class="a-field">
      <label class="a-label" for="confirmhost-f1">Type <b class="a-mono">{{ request.typeToConfirm }}</b> to confirm</label>
      <input id="confirmhost-f1" v-model="typed" class="a-input" autofocus @keydown.enter="canConfirm && finish(true)" />
    </div>
    <template #footer>
      <button class="a-btn" @click="finish(false)">Cancel</button>
      <button class="a-btn" :class="request.danger ? 'a-btn-danger' : 'a-btn-primary'" :disabled="!canConfirm" @click="finish(true)">
        {{ request.confirmLabel ?? 'Confirm' }}
      </button>
    </template>
  </AModal>
</template>
