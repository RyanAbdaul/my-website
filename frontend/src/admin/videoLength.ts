import { ref } from 'vue'
import { embedUrl } from '@/lib/format'

/**
 * How long a YouTube video is, in minutes. YouTube's own player says it as soon as it has loaded, without playing and
 * without a key, so a small player opens in a corner for a moment.
 */
const PATIENCE = 12_000
/** Loading many players at once slows the page down. */
const AT_ONCE = 4

const youtubeOnly = (link: string | null | undefined) => {
  const url = embedUrl(link)
  return url?.includes('youtube') ? url : null
}
export const hasYouTubeLength = (link: string | null | undefined) => !!youtubeOnly(link)

/** Null when YouTube doesn't say: a deleted or private video, one that can't be shown on other sites, or no connection. */
export function videoMinutes(link: string | null | undefined): Promise<number | null> {
  const url = youtubeOnly(link)
  if (!url) return Promise.resolve(null)
  return new Promise((resolve) => {
    const frame = document.createElement('iframe')
    frame.src = `${url}&enablejsapi=1&origin=${encodeURIComponent(location.origin)}`
    frame.title = 'Reading the length of a video'
    frame.tabIndex = -1
    frame.style.cssText = 'position:fixed;right:0;bottom:0;width:200px;height:200px;border:0;opacity:.01;pointer-events:none'
    const finish = (minutes: number | null) => {
      clearInterval(asking)
      clearTimeout(patience)
      window.removeEventListener('message', onMessage)
      frame.remove()
      resolve(minutes)
    }
    const onMessage = (event: MessageEvent) => {
      if (event.source !== frame.contentWindow || typeof event.data !== 'string') return
      let message: { event?: string; info?: { duration?: number } | number | null }
      try {
        message = JSON.parse(event.data)
      } catch {
        return
      }
      if (message.event === 'onError') return finish(null)
      const seconds = message.info && typeof message.info === 'object' ? message.info.duration : 0
      if (seconds) finish(Math.max(1, Math.round(seconds / 60)))
    }
    window.addEventListener('message', onMessage)
    // The player only answers once it is ready, so keep asking.
    const asking = setInterval(() => frame.contentWindow?.postMessage(JSON.stringify({ event: 'listening', id: 1 }), '*'), 250)
    const patience = setTimeout(() => finish(null), PATIENCE)
    document.body.append(frame)
  })
}

/** Many videos, a few at a time. `done` counts up while it runs. */
export function useVideoLengths() {
  const done = ref(0)
  async function read<T extends { videoLink: string | null }>(videos: T[]) {
    done.value = 0
    const found = new Map<T, number>()
    const queue = [...videos]
    await Promise.all(Array.from({ length: AT_ONCE }, async () => {
      for (let video = queue.shift(); video; video = queue.shift()) {
        const minutes = await videoMinutes(video.videoLink)
        if (minutes) found.set(video, minutes)
        done.value++
      }
    }))
    return found
  }
  return { done, read }
}
