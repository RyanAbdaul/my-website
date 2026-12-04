<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '@/lib/api'
import { isSignedIn } from '@/lib/auth'
import { formatDate } from '@/lib/format'
import type { FeedComment, FeedShort, FeedTag, PageOf } from '@/lib/types'

const route = useRoute()

const shorts = ref<FeedShort[] | null>(null)
const tags = ref<FeedTag[]>([])
const selected = ref<string[]>(([] as string[]).concat((route.query.tag as string | string[]) ?? []))
const active = ref(0)
const page = ref(0)
const totalPages = ref(0)
const loadingMore = ref(false)
const scroller = ref<HTMLElement>()
/*
 * Sound: shorts play with sound by default. Browsers only allow autoplay *with sound* once the visitor
 * has interacted with the page (a click anywhere on the site counts, so arriving from another page is fine).
 * When they land here directly, the first short starts muted and is unmuted at their first tap/key press.
 * Their own mute choice (the speaker button) is remembered.
 */
const MUTE_KEY = 'feeds-muted'
const userMuted = ref(localStorage.getItem(MUTE_KEY) === 'true')
const canPlaySound = ref(hasUserActivation())
/** Whether the current player is actually muted right now. */
const muted = ref(userMuted.value || !canPlaySound.value)
const player = ref<HTMLIFrameElement | null>(null)
/** Player URL for the visible short; set when the visible short changes so mute changes never restart it. */
const playerSrc = ref('')

function hasUserActivation() {
  const activation = (navigator as Navigator & { userActivation?: { hasBeenActive: boolean } }).userActivation
  return activation ? activation.hasBeenActive : false
}
const YT_ORIGIN = 'https://www.youtube-nocookie.com'
/** Sends a command to the YouTube player (needs enablejsapi=1 and the "listening" handshake). */
function command(func: string, args: unknown[] = []) {
  player.value?.contentWindow?.postMessage(JSON.stringify({ event: 'command', func, args, id: 1, channel: 'widget' }), YT_ORIGIN)
}
function applySound() {
  muted.value = userMuted.value || !canPlaySound.value
  if (muted.value) command('mute')
  else {
    command('unMute')
    command('setVolume', [100])
    command('playVideo')
  }
}
function toggleSound() {
  canPlaySound.value = true // clicking the button is itself an interaction
  userMuted.value = !muted.value
  localStorage.setItem(MUTE_KEY, String(userMuted.value))
  applySound()
}
/** Tells the YouTube player we want to talk to it; it answers with onReady, then we apply the sound setting. */
function onPlayerLoad() {
  player.value?.contentWindow?.postMessage(JSON.stringify({ event: 'listening', id: 1, channel: 'widget' }), YT_ORIGIN)
}
function onPlayerMessage(event: MessageEvent) {
  if (event.origin !== YT_ORIGIN || event.source !== player.value?.contentWindow) return
  try {
    const data = JSON.parse(String(event.data)) as { event?: string }
    if (data.event === 'onReady') applySound()
  } catch {
    /* not a player message */
  }
}
const current = computed(() => shorts.value?.[active.value] ?? null)

// ------------------------------------------------------------ loading

function feedPath(pageNumber: number) {
  const params = new URLSearchParams()
  selected.value.forEach((tag) => params.append('tag', tag))
  params.set('page', String(pageNumber))
  return `/feeds?${params}`
}

async function fetchPage(pageNumber: number) {
  const result = await api<PageOf<FeedShort>>(feedPath(pageNumber))
  page.value = result.page
  totalPages.value = result.totalPages
  return result.items
}

/** Loads the feed; when a short is in the URL, keeps loading pages until it is found (or puts it first). */
async function load(openShortId?: string) {
  shorts.value = null
  active.value = 0
  let items: FeedShort[] = []
  try {
    items = await fetchPage(0)
    if (openShortId) {
      while (!items.some((s) => s.id === openShortId) && page.value + 1 < totalPages.value && page.value < 10) {
        items = items.concat(await fetchPage(page.value + 1))
      }
      if (!items.some((s) => s.id === openShortId)) {
        const single = await api<FeedShort>(`/feeds/${openShortId}`).catch(() => null)
        if (single) items = [single, ...items]
      }
    }
  } catch {
    items = []
  }
  shorts.value = items
  const index = openShortId ? Math.max(0, items.findIndex((s) => s.id === openShortId)) : 0
  await nextTick()
  scrollToIndex(index, 'instant')
  active.value = index
  updatePlayer()
  syncUrl()
}

async function loadMore() {
  if (loadingMore.value || !shorts.value || page.value + 1 >= totalPages.value) return
  loadingMore.value = true
  try {
    const next = await fetchPage(page.value + 1)
    const known = new Set(shorts.value.map((s) => s.id))
    shorts.value.push(...next.filter((s) => !known.has(s.id)))
  } finally {
    loadingMore.value = false
  }
}

// ------------------------------------------------------------ which short is on screen

// Every card is exactly one scroller-height tall, so the visible one follows from the scroll position.
let frame = 0
function onScroll() {
  cancelAnimationFrame(frame)
  frame = requestAnimationFrame(() => {
    const el = scroller.value
    if (!el || !el.clientHeight || !shorts.value?.length) return
    active.value = Math.min(shorts.value.length - 1, Math.max(0, Math.round(el.scrollTop / el.clientHeight)))
  })
}

watch(active, (index) => {
  updatePlayer()
  syncUrl()
  if (shorts.value && index >= shorts.value.length - 3) void loadMore()
  if (commentsOpen.value) void loadComments(true)
})

function scrollToIndex(index: number, behavior: ScrollBehavior = 'smooth') {
  const el = scroller.value
  if (el) el.scrollTo({ top: index * el.clientHeight, behavior })
}
function step(delta: number) {
  if (!shorts.value?.length) return
  scrollToIndex(Math.min(shorts.value.length - 1, Math.max(0, active.value + delta)))
}

/**
 * Keeps the address bar on the visible short (/feeds/:id?tag=..) without a router navigation,
 * so scrolling never re-renders the page or jumps the window.
 */
function syncUrl() {
  const params = new URLSearchParams()
  selected.value.forEach((tag) => params.append('tag', tag))
  const query = params.size ? `?${params}` : ''
  const path = `/feeds${current.value ? `/${current.value.id}` : ''}${query}`
  if (window.location.pathname + window.location.search !== path) {
    window.history.replaceState({ ...window.history.state, current: path }, '', path)
  }
  document.title = current.value ? `${current.value.title} · Feeds · BashMobarmeg Academy` : 'Feeds · BashMobarmeg Academy'
}

// ------------------------------------------------------------ tags

function toggle(tag: string) {
  selected.value = selected.value.includes(tag) ? selected.value.filter((t) => t !== tag) : [...selected.value, tag]
  void load()
}
function clearTags() {
  selected.value = []
  void load()
}

// ------------------------------------------------------------ keyboard

function onKey(event: KeyboardEvent) {
  const target = event.target as HTMLElement | null
  if (target && (target.closest('input, textarea, select, [contenteditable]') || event.metaKey || event.ctrlKey || event.altKey)) return
  if (event.key === 'ArrowDown' || event.key === 'j' || event.key === 'PageDown') {
    event.preventDefault()
    step(1)
  } else if (event.key === 'ArrowUp' || event.key === 'k' || event.key === 'PageUp') {
    event.preventDefault()
    step(-1)
  } else if (event.key === 'Escape' && commentsOpen.value) {
    commentsOpen.value = false
  }
}
function markInteracted() {
  if (canPlaySound.value) return
  canPlaySound.value = true
  applySound()
}

// ------------------------------------------------------------ share

const copiedId = ref<string | null>(null)
/** Clipboard API first; the old execCommand route where it is blocked (e.g. some in-app browsers). */
async function copyText(text: string) {
  try {
    await navigator.clipboard.writeText(text)
    return true
  } catch {
    const field = document.createElement('textarea')
    field.value = text
    field.setAttribute('readonly', '')
    field.style.cssText = 'position:fixed;opacity:0;pointer-events:none'
    document.body.appendChild(field)
    field.select()
    const ok = document.execCommand('copy')
    field.remove()
    return ok
  }
}
async function share(short: FeedShort) {
  const url = `${window.location.origin}/feeds/${short.id}`
  const touch = window.matchMedia('(pointer: coarse)').matches
  if (touch && navigator.share) {
    try {
      await navigator.share({ title: short.title, text: short.title, url })
      return
    } catch (reason) {
      if ((reason as DOMException)?.name === 'AbortError') return
    }
  }
  if (!(await copyText(url))) {
    window.prompt('Copy this link:', url)
    return
  }
  copiedId.value = short.id
  setTimeout(() => (copiedId.value = copiedId.value === short.id ? null : copiedId.value), 2000)
}

// ------------------------------------------------------------ comments

const commentsOpen = ref(false)
const comments = ref<FeedComment[] | null>(null)
const commentsPage = ref(0)
const commentsTotalPages = ref(0)
const commentsShortId = ref<string | null>(null)
const draft = ref('')
const posting = ref(false)
const commentError = ref('')

async function loadComments(reset = false) {
  const short = current.value
  if (!short) return
  if (reset || commentsShortId.value !== short.id) {
    comments.value = null
    commentsPage.value = 0
    commentsShortId.value = short.id
    commentError.value = ''
  }
  const pageNumber = comments.value ? commentsPage.value + 1 : 0
  try {
    const result = await api<PageOf<FeedComment>>(`/feeds/${short.id}/comments?page=${pageNumber}`)
    if (commentsShortId.value !== short.id) return
    comments.value = pageNumber === 0 ? result.items : [...(comments.value ?? []), ...result.items]
    commentsPage.value = result.page
    commentsTotalPages.value = result.totalPages
  } catch {
    comments.value = comments.value ?? []
  }
}
function openComments() {
  commentsOpen.value = true
  if (commentsShortId.value !== current.value?.id || comments.value === null) void loadComments(true)
}
async function postComment() {
  const short = current.value
  const body = draft.value.trim()
  if (!short || !body) return
  posting.value = true
  commentError.value = ''
  try {
    const created = await api<FeedComment>(`/feeds/${short.id}/comments`, { method: 'POST', body: JSON.stringify({ body }) })
    comments.value = [created, ...(comments.value ?? [])]
    short.commentCount += 1
    draft.value = ''
  } catch (reason) {
    commentError.value = reason instanceof Error ? reason.message : 'Could not post your comment.'
  } finally {
    posting.value = false
  }
}

// ------------------------------------------------------------ helpers

const thumb = (id: string) => `https://i.ytimg.com/vi/${id}/hqdefault.jpg`
function updatePlayer() {
  const id = current.value?.youtubeId
  if (!id) return
  const params = new URLSearchParams({
    autoplay: '1', mute: muted.value ? '1' : '0', playsinline: '1', loop: '1', playlist: id, rel: '0', modestbranding: '1',
    enablejsapi: '1', origin: window.location.origin,
  })
  playerSrc.value = `https://www.youtube-nocookie.com/embed/${id}?${params}`
}
const signInLink = computed(() => ({ path: '/auth', query: { mode: 'login', redirect: current.value ? `/feeds/${current.value.id}` : '/feeds' } }))

onMounted(() => {
  void load(route.params.shortId as string | undefined)
  api<FeedTag[]>('/feeds/tags').then((list) => (tags.value = list)).catch(() => undefined)
  document.body.classList.add('feeds-page')
  window.addEventListener('keydown', onKey)
  // Events that count as a user interaction for the browser's autoplay rules.
  window.addEventListener('pointerdown', markInteracted)
  window.addEventListener('keydown', markInteracted)
  window.addEventListener('touchend', markInteracted)
  window.addEventListener('message', onPlayerMessage)
})
onBeforeUnmount(() => {
  cancelAnimationFrame(frame)
  document.body.classList.remove('feeds-page')
  window.removeEventListener('keydown', onKey)
  window.removeEventListener('pointerdown', markInteracted)
  window.removeEventListener('keydown', markInteracted)
  window.removeEventListener('touchend', markInteracted)
  window.removeEventListener('message', onPlayerMessage)
})
</script>

<template>
  <div class="feeds">
    <div v-if="tags.length" class="tagbar" role="group" aria-label="Filter shorts by tag">
      <button class="s-chip s-chip-plain" :aria-pressed="!selected.length" @click="clearTags">All</button>
      <button v-for="tag in tags" :key="tag.tag" class="s-chip s-chip-plain" :aria-pressed="selected.includes(tag.tag)" @click="toggle(tag.tag)">
        #{{ tag.tag }}
      </button>
    </div>

    <div ref="scroller" class="scroller" tabindex="-1" aria-label="Shorts feed" @scroll.passive="onScroll">
      <div v-if="shorts === null" class="card card-state"><div class="frame s-skeleton" /></div>
      <div v-else-if="!shorts.length" class="card card-state">
        <div class="s-card s-empty empty">
          <b>No shorts here yet</b>
          <template v-if="selected.length">Try another tag. <button class="s-btn s-btn-sm" style="margin-top: 1rem" @click="clearTags">Show all</button></template>
          <template v-else>Check back soon.</template>
        </div>
      </div>
      <template v-else>
      <section
        v-for="(short, index) in shorts"
        :key="short.id"
        class="card"
        :aria-label="short.title"
      >
        <div class="info">
          <h2 class="title">{{ short.title }}</h2>
          <div v-if="short.tags.length" class="chips">
            <button v-for="tag in short.tags" :key="tag" class="tag" @click="!selected.includes(tag) && toggle(tag)">#{{ tag }}</button>
          </div>
          <RouterLink v-if="short.course" :to="`/courses/${short.course.id}`" class="s-btn s-btn-sm s-btn-primary course">
            Watch the full course →
            <span class="s-sr-only">: {{ short.course.title }}</span>
          </RouterLink>
        </div>
        <div class="frame">
          <iframe
            v-if="index === active"
            :ref="(el) => (player = el as HTMLIFrameElement | null)"
            :src="playerSrc"
            @load="onPlayerLoad"
            :title="short.title"
            allow="autoplay; encrypted-media; picture-in-picture; clipboard-write; web-share"
            allowfullscreen
          />
          <img v-else :src="thumb(short.youtubeId)" :alt="''" :loading="Math.abs(index - active) <= 1 ? 'eager' : 'lazy'" decoding="async" />
          <button v-if="index === active && !canPlaySound && !userMuted" class="tap-sound" @click="markInteracted">🔇 Tap for sound</button>
        </div>

        <div class="actions">
          <button class="action" :aria-label="`Comments (${short.commentCount})`" @click="active === index ? openComments() : scrollToIndex(index)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16v11H8l-4 4z" /></svg>
            <span>{{ short.commentCount }}</span>
          </button>
          <button class="action" :aria-label="muted ? 'Turn sound on' : 'Mute'" :aria-pressed="!muted" @click="toggleSound">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 9v6h4l5 4V5L8 9z" /><path v-if="muted" d="M16 9l5 6M21 9l-5 6" /><path v-else d="M16 8.5a5 5 0 0 1 0 7M18.5 6a8.5 8.5 0 0 1 0 12" /></svg>
            <span>{{ muted ? 'Sound off' : 'Sound on' }}</span>
          </button>
          <button class="action" aria-label="Share" @click="share(short)">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M12 15V3M7 8l5-5 5 5M5 13v7h14v-7" /></svg>
            <span>{{ copiedId === short.id ? 'Copied!' : 'Share' }}</span>
          </button>
          <span class="s-small s-muted date">{{ formatDate(short.publishedAt) }}</span>
        </div>
      </section>
      </template>
      <div v-if="loadingMore" class="more s-small s-muted">Loading more…</div>
    </div>

    <div class="nav-buttons" aria-hidden="false">
      <button class="action" aria-label="Previous short" :disabled="active === 0" @click="step(-1)">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 15l6-6 6 6" /></svg>
      </button>
      <button class="action" aria-label="Next short" :disabled="!shorts || active >= shorts.length - 1" @click="step(1)">
        <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 9l6 6 6-6" /></svg>
      </button>
    </div>

    <Transition name="drawer">
      <aside v-if="commentsOpen && current" class="drawer s-card" aria-label="Comments">
        <header class="drawer-head">
          <h2 class="s-h3">Comments <span class="s-muted s-small">({{ current.commentCount }})</span></h2>
          <button class="action close" aria-label="Close comments" @click="commentsOpen = false">
            <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6L6 18" /></svg>
          </button>
        </header>
        <div class="drawer-body">
          <div v-if="comments === null" class="s-skeleton" style="height: 4rem" />
          <p v-else-if="!comments.length" class="s-muted s-small">No comments yet. Be the first!</p>
          <ul v-else class="comment-list">
            <li v-for="comment in comments" :key="comment.id">
              <p class="who"><b>{{ comment.authorName }}</b><span class="s-muted">{{ formatDate(comment.createdAt) }}</span></p>
              <p class="body">{{ comment.body }}</p>
            </li>
          </ul>
          <button v-if="comments && commentsPage + 1 < commentsTotalPages" class="s-btn s-btn-sm" @click="loadComments()">Load more</button>
        </div>
        <form v-if="isSignedIn" class="drawer-form" @submit.prevent="postComment">
          <label class="s-sr-only" for="feed-comment">Add a comment</label>
          <textarea id="feed-comment" v-model="draft" class="s-textarea" rows="2" maxlength="1000" placeholder="Add a comment…" @keydown.enter.exact.prevent="postComment" />
          <p v-if="commentError" class="s-error">{{ commentError }}</p>
          <button class="s-btn s-btn-sm s-btn-primary" :disabled="posting || !draft.trim()">{{ posting ? 'Posting…' : 'Post' }}</button>
        </form>
        <p v-else class="drawer-form s-small s-muted">
          <RouterLink :to="signInLink" class="s-accent">Log in</RouterLink> to join the conversation.
        </p>
      </aside>
    </Transition>
  </div>
</template>

<style scoped>
.feeds { position: relative; display: flex; flex-direction: column; height: calc(100svh - 4.25rem - 1px); }
.tagbar { display: flex; gap: .45rem; overflow-x: auto; padding: .7rem 1.25rem; scrollbar-width: none; flex: none; justify-content: safe center; }
.tagbar::-webkit-scrollbar { display: none; }
.tagbar .s-chip { flex: none; cursor: pointer; }

.scroller { flex: 1; overflow-y: auto; scroll-snap-type: y mandatory; overscroll-behavior: contain; scrollbar-width: none; outline: none; }
.scroller::-webkit-scrollbar { display: none; }
.card { position: relative; height: 100%; scroll-snap-align: start; scroll-snap-stop: always; display: flex; align-items: center; justify-content: center; gap: 1rem; padding: .5rem 1rem 1rem; }

.frame { position: relative; height: 100%; max-height: 52rem; aspect-ratio: 9 / 16; max-width: 100%; border-radius: 1.25rem; overflow: hidden; background: #0b0613; border: 1px solid color-mix(in srgb, var(--color-ink) 10%, transparent); box-shadow: 0 30px 80px -40px var(--color-primary); }
.frame iframe, .frame img { position: absolute; inset: 0; width: 100%; height: 100%; border: 0; object-fit: cover; }
/* Desktop: the caption sits beside the video so it never covers YouTube's own controls. */
.card { display: grid; grid-template-columns: minmax(0, 1fr) auto minmax(0, 1fr); align-items: end; }
.info { justify-self: end; align-self: end; width: min(17rem, 100%); padding-bottom: 1rem; display: grid; gap: .6rem; }
.title { margin: 0; font-family: var(--font-serif); font-size: 1.25rem; line-height: 1.25; }
.chips { display: flex; flex-wrap: wrap; gap: .35rem; }
.tag { border: 0; background: color-mix(in srgb, var(--color-primary) 16%, transparent); color: var(--color-accent); font: inherit; font-size: .8rem; font-weight: 650; padding: .2rem .55rem; border-radius: 999px; cursor: pointer; }
.tag:hover { color: #fff; }
.course { justify-self: start; }
.frame { align-self: center; }

.actions { display: flex; flex-direction: column; align-items: center; gap: 1rem; justify-self: start; align-self: end; padding-bottom: 1rem; }
.tap-sound { position: absolute; left: 50%; top: 1rem; transform: translateX(-50%); z-index: 2; padding: .55rem 1rem; border-radius: 999px; border: 0; background: rgb(0 0 0 / 72%); color: #fff; font: inherit; font-weight: 650; font-size: .9rem; cursor: pointer; backdrop-filter: blur(6px); }
.action { display: grid; justify-items: center; gap: .25rem; border: 0; background: none; color: var(--color-ink); font: inherit; font-size: .75rem; font-weight: 650; cursor: pointer; }
.action svg { width: 2.9rem; height: 2.9rem; padding: .7rem; border-radius: 999px; background: var(--color-surface-raised); border: 1px solid color-mix(in srgb, var(--color-ink) 12%, transparent); fill: none; stroke: currentColor; stroke-width: 2; stroke-linecap: round; stroke-linejoin: round; transition: border-color .2s, color .2s; }
.action:hover svg { border-color: var(--color-accent); color: var(--color-accent); }
.action:disabled { opacity: .35; cursor: default; }
.date { writing-mode: vertical-rl; transform: rotate(180deg); }
.more { text-align: center; padding: 1rem; }
/* Loading and empty states are a single centred box, not the three-column short layout. */
.card.card-state { display: flex; align-items: center; justify-content: center; }
.empty { width: min(28rem, 100%); }

.nav-buttons { position: absolute; right: 1.5rem; top: 50%; transform: translateY(-50%); display: grid; gap: .6rem; }

.drawer { position: absolute; z-index: 5; right: 1rem; top: 1rem; bottom: 1rem; width: min(24rem, calc(100% - 2rem)); display: flex; flex-direction: column; overflow: hidden; box-shadow: 0 30px 80px -30px rgb(0 0 0 / .9); }
.drawer-head { display: flex; align-items: center; justify-content: space-between; padding: .9rem 1rem; border-bottom: 1px solid color-mix(in srgb, var(--color-ink) 10%, transparent); }
.close svg { width: 2.2rem; height: 2.2rem; padding: .5rem; }
.drawer-body { flex: 1; overflow-y: auto; padding: 1rem; display: grid; align-content: start; gap: 1rem; }
.comment-list { list-style: none; margin: 0; padding: 0; display: grid; gap: 1rem; }
.who { margin: 0; display: flex; gap: .5rem; align-items: baseline; font-size: .85rem; }
.who span { font-size: .75rem; }
.body { margin: .25rem 0 0; line-height: 1.5; white-space: pre-wrap; overflow-wrap: anywhere; }
.drawer-form { margin: 0; padding: .9rem 1rem; border-top: 1px solid color-mix(in srgb, var(--color-ink) 10%, transparent); display: grid; gap: .5rem; }
.drawer-form .s-btn { justify-self: end; }
.drawer-form .s-error { margin: 0; }
.drawer-enter-active, .drawer-leave-active { transition: transform .25s ease, opacity .25s ease; }
.drawer-enter-from, .drawer-leave-to { transform: translateX(1.5rem); opacity: 0; }

@media (max-width: 760px) {
  /* Phones: full-screen video with the caption overlaid at the bottom, TikTok style. */
  .card { display: flex; padding: 0; gap: 0; }
  .frame { border-radius: 0; border: 0; width: 100%; aspect-ratio: auto; max-height: none; }
  .info { position: absolute; z-index: 2; left: 0; right: 0; bottom: 0; width: auto; justify-self: stretch; padding: 3rem 4.5rem 1rem 1rem; background: linear-gradient(transparent, rgb(0 0 0 / .85)); pointer-events: none; }
  .info > * { pointer-events: auto; }
  .card:has(iframe) .info { padding-bottom: 4rem; }
  .title { font-size: 1.1rem; text-shadow: 0 1px 8px rgb(0 0 0 / .6); }
  .tag { background: rgb(0 0 0 / .35); }
  .actions { position: absolute; right: .6rem; bottom: 9rem; z-index: 3; padding: 0; }
  .card:has(iframe) .actions { bottom: 11rem; }
  .date { display: none; }
  .nav-buttons { display: none; }
  .drawer { left: 0; right: 0; bottom: 0; top: auto; width: 100%; height: 70%; border-radius: 1.25rem 1.25rem 0 0; }
  .drawer-enter-from, .drawer-leave-to { transform: translateY(2rem); }
}
@media (prefers-reduced-motion: reduce) {
  .drawer-enter-active, .drawer-leave-active { transition: none; }
}
</style>

<style>
/* The feed is a full-screen app: no footer and no page scroll behind it (only the feed scrolls). */
body.feeds-page .site-footer { display: none; }
body.feeds-page main { min-height: 0; }
</style>
