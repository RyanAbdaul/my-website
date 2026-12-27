const KEY = 'opening-seen'

/** The film is for somebody's first time on the home page. `/?opening` shows it again, to check it. */
export function playsOpening(path: string, search: string): boolean {
  if (path !== '/') return false
  if (new URLSearchParams(search).has('opening')) return true
  try {
    return localStorage.getItem(KEY) === null
  } catch {
    // Without storage every visit would look like the first one.
    return false
  }
}
export function rememberOpening() {
  try {
    localStorage.setItem(KEY, '1')
  } catch {
    /* storage blocked: it wasn't shown either */
  }
}
