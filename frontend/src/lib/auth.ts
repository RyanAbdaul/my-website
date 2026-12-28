import { computed, ref } from 'vue'

const TOKEN_KEY = 'portfolio-auth-token'

function readToken() {
  return typeof window === 'undefined' ? '' : sessionStorage.getItem(TOKEN_KEY) ?? localStorage.getItem(TOKEN_KEY) ?? ''
}

export const authToken = ref(readToken())
export type CurrentUser = { studentId?: string | null; name?: string | null; email: string; role: string }
export const currentUser = ref<CurrentUser | null>(null)
export const isAdmin = computed(() => currentUser.value?.role === 'ADMIN')
export const isSignedIn = computed(() => Boolean(authToken.value))

/** `remember` keeps the sign-in after the browser closes, until the token itself ends (24 hours). */
export function setAuthToken(token: string, role?: string, remember = false) {
  authToken.value = token
  sessionStorage.setItem(TOKEN_KEY, token)
  if (remember) localStorage.setItem(TOKEN_KEY, token)
  else localStorage.removeItem(TOKEN_KEY)
  if (role) currentUser.value = { email: '', role }
}

/** The server ended every sign-in and gave this browser a new one; it is kept for as long as the old one was. */
export function renewAuthToken(token: string) {
  setAuthToken(token, undefined, localStorage.getItem(TOKEN_KEY) !== null)
}

export function signOut() {
  authToken.value = ''
  currentUser.value = null
  sessionStorage.removeItem(TOKEN_KEY)
  localStorage.removeItem(TOKEN_KEY)
}

export async function verifyAdminAccess() {
  if (!authToken.value) {
    return false
  }

  try {
    const response = await fetch('/api/auth/me', {
      headers: { Authorization: `Bearer ${authToken.value}` },
    })
    if (!response.ok) {
      // Only the server's own no ends the sign-in, not a closed site or a server that is being updated.
      if (response.status < 500) signOut()
      return false
    }
    currentUser.value = await response.json()
    return isAdmin.value
  } catch {
    return false
  }
}
