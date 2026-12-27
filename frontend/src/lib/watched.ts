/**
 * Notices when a video was really watched: its length is cut into 20 parts, and 18 of them have to have played. So speed
 * doesn't matter, skipping to the end isn't enough, the last words may be left out, and someone can stop and go on tomorrow.
 */
const PARTS = 20
const ENOUGH = 18
/** Further than this between two messages of the player is a jump, not watching. */
const JUMP = 5
const storageKey = (lessonId: string) => `watched:${lessonId}`

function load(lessonId: string): Set<number> {
  try {
    return new Set((localStorage.getItem(storageKey(lessonId)) ?? '').split(',').filter(Boolean).map(Number))
  } catch {
    return new Set()
  }
}
export function forgetWatched(lessonId: string) {
  try {
    localStorage.removeItem(storageKey(lessonId))
  } catch {
    /* storage blocked: there was nothing to forget */
  }
}

/** Give it the player's time whenever it reports one. It answers true once, when enough was watched. */
export function watcher(lessonId: string) {
  const seen = load(lessonId)
  let last: number | null = null
  let told = false
  return (seconds: number, duration: number) => {
    if (told || !(duration > 0) || !Number.isFinite(seconds)) return false
    const before = last
    last = seconds
    if (before === null || seconds <= before || seconds - before > JUMP) return false
    const known = seen.size
    const part = (time: number) => Math.min(PARTS - 1, Math.floor((time / duration) * PARTS))
    for (let n = part(before); n <= part(seconds); n++) seen.add(n)
    if (seen.size !== known) {
      try {
        localStorage.setItem(storageKey(lessonId), [...seen].join())
      } catch {
        /* storage blocked: it counts until the page closes */
      }
    }
    if (seen.size < ENOUGH) return false
    told = true
    forgetWatched(lessonId)
    return true
  }
}
