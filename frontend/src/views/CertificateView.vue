<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import PixelIcon from '@/components/pixel/PixelIcon.vue'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api, ApiError } from '@/lib/api'
import { certificatePicture } from '@/lib/certificate'
import { saveFile } from '@/lib/download'
import { formatDate } from '@/lib/format'
import { lang, t } from '@/lib/i18n'
import type { CourseCertificate } from '@/lib/types'

/** A certificate, for the student who earned it and for everyone they send the link to. */
const route = useRoute()
const certificate = ref<CourseCertificate | null>(null)
const picture = ref<{ url: string; file: File } | null>(null)
const missing = ref(false)
const failed = ref(false)
const copied = ref(false)

function forget() {
  if (picture.value) URL.revokeObjectURL(picture.value.url)
  picture.value = null
}
watch([() => route.params.certificateId, lang], async ([id]) => {
  try {
    const found = await api<CourseCertificate>(`/course-certificates/${id}`)
    certificate.value = found
    document.title = `${t('Certificate')}: ${found.courseTitle} · Ryan Abdaul`
    const blob = await certificatePicture(found)
    forget()
    picture.value = { url: URL.createObjectURL(blob), file: new File([blob], 'certificate-ryan-abdaul.png', { type: 'image/png' }) }
  } catch (reason) {
    if (reason instanceof ApiError && (reason.status === 404 || reason.status === 400)) missing.value = true
    else failed.value = true
  }
}, { immediate: true })
onBeforeUnmount(forget)

const alt = computed(() => (certificate.value ? t('{name} finished the course {course} on {date}.', { name: certificate.value.studentName, course: certificate.value.courseTitle, date: formatDate(certificate.value.issuedAt) }) : ''))
/** The phone's own share sheet with the picture in it, or else the link. */
async function share() {
  const link = window.location.href
  const file = picture.value!.file
  if (navigator.share) {
    try {
      const whole = { files: [file], text: `${alt.value} ${link}` }
      await navigator.share(navigator.canShare?.(whole) ? whole : { url: link, text: alt.value })
    } catch {
      /* they closed the sheet */
    }
    return
  }
  try {
    await navigator.clipboard.writeText(link)
    copied.value = true
    setTimeout(() => (copied.value = false), 2500)
  } catch {
    window.prompt(t('Copy the link'), link)
  }
}
</script>

<template>
  <section class="s-section">
    <div v-if="missing || failed" class="s-narrow s-empty">
      <PixelMascot />
      <b>{{ missing ? t('This certificate doesn\'t exist') : t('The certificate couldn\'t be loaded') }}</b>{{ missing ? t('The link may be old or mistyped.') : t('Check your connection and refresh the page.') }}
    </div>
    <div v-else class="s-container page">
      <img v-if="picture" class="picture" :src="picture.url" width="1600" height="1131" :alt="alt" />
      <div v-else class="s-skeleton picture" />
      <div v-if="certificate && picture" class="row">
        <button type="button" class="s-btn s-btn-primary" @click="share"><PixelIcon name="share" />{{ copied ? t('Link copied') : t('Share it') }}</button>
        <button type="button" class="s-btn" @click="saveFile(picture.file, picture.file.name)"><PixelIcon name="download" />{{ t('Download it') }}</button>
        <RouterLink :to="`/courses/${certificate.courseId}`" class="s-btn">{{ t('See the course') }}</RouterLink>
      </div>
    </div>
  </section>
</template>

<style scoped>
.page { display: grid; justify-items: center; gap: 1.75rem; }
.picture { display: block; width: min(100% - 8px, 60rem); height: auto; aspect-ratio: 1600 / 1131; box-shadow: var(--outline); }
.row { display: flex; flex-wrap: wrap; justify-content: center; gap: .6rem; }
</style>
