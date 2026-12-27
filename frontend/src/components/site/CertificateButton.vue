<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import { api } from '@/lib/api'
import { t } from '@/lib/i18n'
import type { CourseCertificate } from '@/lib/types'

/** Makes the certificate of a finished course, or opens the one that is there. */
const props = defineProps<{ courseId: string; primary?: boolean }>()
const router = useRouter()
const busy = ref(false)
const problem = ref('')

async function open() {
  busy.value = true
  problem.value = ''
  try {
    const { id } = await api<CourseCertificate>(`/progress/course/${props.courseId}/certificate`, { method: 'POST' })
    await router.push({ name: 'certificate', params: { certificateId: id } })
  } catch (reason) {
    problem.value = reason instanceof Error ? reason.message : t('The certificate couldn\'t be loaded')
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <button type="button" class="s-btn" :class="{ 's-btn-primary': primary }" :disabled="busy" @click="open"><PixelIcon name="star" />{{ busy ? t('One moment…') : t('Get your certificate') }}</button>
  <span v-if="problem" class="s-error" role="alert">{{ problem }}</span>
</template>
