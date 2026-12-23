<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import PixelMascot from '@/components/pixel/PixelMascot.vue'
import { api } from '@/lib/api'
import { isAdmin, setAuthToken, verifyAdminAccess } from '@/lib/auth'

const route = useRoute()
const router = useRouter()
const mode = computed(() => (route.query.mode === 'register' ? 'register' : 'login'))
const name = ref('')
const email = ref('')
const password = ref('')
const error = ref('')
const loading = ref(false)
const showPassword = ref(false)

/** Only allow redirects inside this site. */
const redirect = computed(() => {
  const target = route.query.redirect
  return typeof target === 'string' && target.startsWith('/') && !target.startsWith('//') && !target.startsWith('/auth') ? target : null
})

async function submit() {
  loading.value = true
  error.value = ''
  try {
    const register = mode.value === 'register'
    const auth = await api<{ token: string; role: string }>(register ? '/auth/students' : '/auth/login', {
      method: 'POST',
      body: JSON.stringify(register ? { name: name.value, email: email.value, password: password.value } : { email: email.value, password: password.value }),
    })
    setAuthToken(auth.token, auth.role)
    await verifyAdminAccess()
    await router.replace(redirect.value ?? (isAdmin.value ? '/admin' : '/learn'))
  } catch (reason) {
    error.value = reason instanceof Error ? reason.message : 'Something went wrong.'
  } finally {
    loading.value = false
  }
}
const switchTo = (next: 'login' | 'register') => ({ path: '/auth', query: { ...route.query, mode: next } })
</script>

<template>
  <section class="s-section">
    <div class="s-card box">
      <div class="s-perch"><PixelMascot :scale="5" /></div>
      <h1 class="s-h2">{{ mode === 'register' ? 'Create your account' : 'Welcome back' }}</h1>
      <p class="s-muted">{{ mode === 'register' ? 'Free courses open right after you sign up.' : 'Log in to continue learning.' }}</p>
      <form @submit.prevent="submit">
        <label v-if="mode === 'register'" class="s-field"><span class="s-label">Name</span><input v-model="name" class="s-input" required maxlength="120" autocomplete="name" /></label>
        <label class="s-field"><span class="s-label">Email</span><input v-model="email" class="s-input" type="email" required autocomplete="email" /></label>
        <label class="s-field">
          <span class="s-label">Password</span>
          <input v-model="password" class="s-input" :type="showPassword ? 'text' : 'password'" required :minlength="mode === 'register' ? 8 : undefined" :autocomplete="mode === 'register' ? 'new-password' : 'current-password'" />
          <span v-if="mode === 'register'" class="s-hint">At least 8 characters.</span>
        </label>
        <label class="show s-check"><input v-model="showPassword" type="checkbox" />Show password</label>
        <p v-if="error" class="s-error" role="alert">{{ error }}</p>
        <button class="s-btn s-btn-primary s-btn-block" style="margin-top: 1.5rem" :disabled="loading">
          {{ loading ? 'Please wait…' : mode === 'register' ? 'Create account' : 'Log in' }}
        </button>
      </form>
      <p class="s-small s-muted switch">
        <template v-if="mode === 'login'">New here? <RouterLink :to="switchTo('register')" class="s-accent">Create an account</RouterLink></template>
        <template v-else>Already have an account? <RouterLink :to="switchTo('login')" class="s-accent">Log in</RouterLink></template>
      </p>
    </div>
  </section>
</template>

<style scoped>
.box { position: relative; width: min(28rem, 100% - 2.5rem); margin: 4.5rem auto 0; padding: clamp(1.5rem, 4vw, 2.5rem); }
.box .s-perch { left: 50%; transform: translateX(-50%); }
.box h1 { font-size: 2.9rem; }
.box h1 + p { margin: .6rem 0 0; }
form { margin-top: 1.75rem; }
.show { display: inline-flex; align-items: center; gap: .6rem; margin-top: .8rem; font-size: .9rem; color: var(--color-muted-ink); }
.switch { margin: 1.5rem 0 0; text-align: center; }
</style>
