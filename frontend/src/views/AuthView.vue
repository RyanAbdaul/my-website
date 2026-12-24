<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import HumanCheck from '@/components/site/HumanCheck.vue'
import { api } from '@/lib/api'
import { isAdmin, setAuthToken, verifyAdminAccess } from '@/lib/auth'
import { useHumanCheck } from '@/lib/humanCheck'
import { lang, t } from '@/lib/i18n'

/** `forgot` asks for a reset email; `reset` is where the link in that email leads. */
type Mode = 'login' | 'register' | 'forgot' | 'reset'

const route = useRoute()
const router = useRouter()
const mode = computed<Mode>(() => (['register', 'forgot', 'reset'].includes(String(route.query.mode)) ? (route.query.mode as Mode) : 'login'))
const name = ref('')
const email = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)
const showPassword = ref(false)
const emailSent = ref(false)
const { options, siteKey, answer, box, load, send } = useHumanCheck()
const canReset = computed(() => options.value?.passwordReset ?? false)
/** The reset link is proof enough. */
const checked = computed(() => !!siteKey.value && mode.value !== 'reset')
/** The reset link's secret. It is taken out of the address bar so it can't be shared or left in the history by accident. */
const resetToken = ref('')

const newPassword = computed(() => mode.value === 'register' || mode.value === 'reset')

onMounted(load)
watch(() => route.hash, (hash) => {
  const token = mode.value === 'reset' && new URLSearchParams(hash.slice(1)).get('token')
  if (!token) return
  resetToken.value = token
  void router.replace({ query: route.query })
}, { immediate: true })
watch(mode, () => {
  error.value = ''
  password.value = ''
  emailSent.value = false
})

/** Only allow redirects inside this site. */
const redirect = computed(() => {
  const target = route.query.redirect
  return typeof target === 'string' && target.startsWith('/') && !target.startsWith('//') && !target.startsWith('/auth') ? target : null
})

type Session = { token: string; role: string }

async function submit() {
  loading.value = true
  error.value = ''
  try {
    if (mode.value === 'forgot') {
      await send('/auth/password-reset', { email: email.value, language: lang.value })
      emailSent.value = true
      return
    }
    const session = mode.value === 'register' ? await send<Session>('/auth/students', { name: name.value, email: email.value, password: password.value })
      : mode.value === 'reset' ? await api<Session>('/auth/password-reset/confirm', { method: 'POST', body: JSON.stringify({ token: resetToken.value, newPassword: password.value }) })
        : await send<Session>('/auth/login', { email: email.value, password: password.value })
    setAuthToken(session.token, session.role)
    await verifyAdminAccess()
    await router.replace(redirect.value ?? (isAdmin.value ? '/admin' : '/learn'))
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : t('Something went wrong.')
  } finally {
    loading.value = false
  }
}
const switchTo = (next: Mode) => ({ path: '/auth', query: { ...route.query, mode: next } })

const text = computed(() => ({
  login: { title: t('Welcome back'), intro: t('Log in to continue learning.'), button: t('Log in') },
  register: { title: t('Create your account'), intro: t('Free courses open right after you sign up.'), button: t('Create account') },
  forgot: { title: t('Forgot your password?'), intro: t('Enter your email and we\'ll send you a link to choose a new one.'), button: t('Send the link') },
  reset: { title: t('Choose a new password'), intro: t('You\'ll be signed out on your other devices.'), button: t('Save and log in') },
})[mode.value])
</script>

<template>
  <section class="s-section">
    <div class="s-card box">
      <div class="s-perch"><PixelMascot :key="mode" :pose="mode === 'forgot' || mode === 'reset' ? 'read' : 'stand'" :scale="5" /></div>

      <div v-if="mode === 'forgot' && emailSent" role="status">
        <h1 class="s-h2">{{ t('Check your email') }}</h1>
        <p class="s-muted">{{ t('If an account uses this email, a link is on its way. It works for 30 minutes. Look in your spam folder too.') }}</p>
      </div>
      <div v-else-if="mode === 'reset' && !resetToken">
        <h1 class="s-h2">{{ t('This link isn\'t complete') }}</h1>
        <p class="s-muted">{{ t('Open the newest link from your email again, or ask for a new one.') }}</p>
        <RouterLink :to="switchTo('forgot')" class="s-btn s-btn-primary" style="margin-top: 1.5rem">{{ t('Ask for a new link') }}</RouterLink>
      </div>

      <template v-else>
        <h1 class="s-h2">{{ text.title }}</h1>
        <p class="s-muted">{{ text.intro }}</p>
        <form @submit.prevent="submit">
          <label v-if="mode === 'register'" class="s-field"><span class="s-label">{{ t('Name') }}</span><input v-model="name" class="s-input" required maxlength="120" autocomplete="name" /></label>
          <label v-if="mode !== 'reset'" class="s-field"><span class="s-label">{{ t('Email') }}</span><input v-model="email" class="s-input" type="email" required autocomplete="email" /></label>
          <template v-if="mode !== 'forgot'">
            <label class="s-field">
              <span class="s-label">{{ mode === 'reset' ? t('New password') : t('Password') }}</span>
              <input v-model="password" class="s-input" dir="ltr" :type="showPassword ? 'text' : 'password'" required :minlength="newPassword ? 8 : undefined" :autocomplete="newPassword ? 'new-password' : 'current-password'" />
              <span v-if="newPassword" class="s-hint">{{ t('At least 8 characters.') }}</span>
            </label>
            <div class="under">
              <label class="show s-check"><input v-model="showPassword" type="checkbox" />{{ t('Show password') }}</label>
              <RouterLink v-if="mode === 'login' && canReset" :to="switchTo('forgot')" class="s-accent">{{ t('Forgot your password?') }}</RouterLink>
            </div>
          </template>
          <HumanCheck v-if="checked" :key="mode" ref="box" v-model="answer" :site-key="siteKey!" />
          <p v-if="error" class="s-error" role="alert">{{ error }}</p>
          <button class="s-btn s-btn-primary s-btn-block" style="margin-top: 1.5rem" :disabled="loading">{{ loading ? t('Please wait…') : text.button }}</button>
        </form>
      </template>

      <p class="s-small s-muted switch">
        <template v-if="mode === 'login'">{{ t('New here?') }} <RouterLink :to="switchTo('register')" class="s-accent">{{ t('Create an account') }}</RouterLink></template>
        <template v-else-if="mode === 'register'">{{ t('Already have an account?') }} <RouterLink :to="switchTo('login')" class="s-accent">{{ t('Log in') }}</RouterLink></template>
        <RouterLink v-else :to="switchTo('login')" class="s-accent">{{ t('Back to login') }}</RouterLink>
      </p>
    </div>
  </section>
</template>

<style scoped>
.box { position: relative; width: min(28rem, 100% - 2.5rem); margin: 4.5rem auto 0; padding: clamp(1.5rem, 4vw, 2.5rem); }
.box .s-perch { left: 50%; transform: translateX(-50%); }
.box h1 { font-size: 2.9rem; }
.box h1 + p { margin: .6rem 0 0; line-height: 1.6; }
form { margin-top: 1.75rem; }
.under { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: .5rem 1rem; margin-top: .8rem; font-size: .9rem; }
.show { display: inline-flex; align-items: center; gap: .6rem; color: var(--color-muted-ink); }
.switch { margin: 1.5rem 0 0; text-align: center; }
</style>
