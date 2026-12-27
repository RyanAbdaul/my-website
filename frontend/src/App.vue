<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import NewsToast from './components/site/NewsToast.vue'
import OpeningScene from './components/pixel/OpeningScene.vue'
import PageWipe from './components/pixel/PageWipe.vue'
import ClosedSite from './components/site/ClosedSite.vue'
import { isAdmin, verifyAdminAccess } from './lib/auth'
import { t } from './lib/i18n'
import { playsOpening } from './lib/openingSeen'
import { serverDown, siteClosed, siteStatus, suspectDown } from './lib/siteStatus'

const route = useRoute()
/** Until we know who this is, the admin mustn't see the closed page flash by. */
const accountKnown = ref(false)
onMounted(() => {
  // Loads who is signed in (name, role) once on start-up.
  void verifyAdminAccess().finally(() => (accountKnown.value = true))
  void suspectDown()
})
const inAdmin = computed(() => route.path.startsWith('/admin'))
const stopped = computed(() => serverDown.value || (siteClosed.value && accountKnown.value && !isAdmin.value && !inAdmin.value))
/** The film plays once: the first time somebody opens the home page. */
const opening = ref(playsOpening(window.location.pathname, window.location.search) && !window.matchMedia('(prefers-reduced-motion: reduce)').matches)
const wall = ref<InstanceType<typeof PageWipe>>()
/** The page appears from behind the same wall of blocks as when somebody goes to another page. */
function open() {
  if (!opening.value) return
  wall.value?.wipe()
  opening.value = false
}
/** The page stays underneath with whatever was typed in it, but can't be used. */
watch(() => stopped.value || opening.value, (on) => {
  document.getElementById('app')!.inert = on
  document.documentElement.style.overflow = on ? 'hidden' : ''
}, { immediate: true })
</script>

<template>
  <RouterView />
  <PageWipe ref="wall" />
  <NewsToast v-if="!inAdmin" />
  <Teleport to="body">
    <OpeningScene v-if="opening && !stopped" @done="open" />
    <ClosedSite v-if="stopped" :status="serverDown ? null : siteStatus" />
    <RouterLink v-else-if="siteClosed && isAdmin && !inAdmin" to="/admin/site-status" class="only-you">{{ t('Closed for visitors. Only you can see the site.') }}</RouterLink>
  </Teleport>
</template>

<style scoped>
.only-you { position: fixed; z-index: 65; inset-inline: 0; bottom: 0; padding: .6rem 1rem .75rem; background: var(--color-gold); color: #000; font-family: var(--font-pixel); font-weight: 500; font-size: 1.25rem; line-height: 1.1; text-align: center; }
</style>
