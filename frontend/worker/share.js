// Link previews. Apps like WhatsApp and LinkedIn don't run the site's JavaScript, so for them the
// worker writes the page's title, description and picture into the HTML it serves.
import { ITEM_SCENE, isPictureUrl, itemFor, parseCover } from '../src/lib/sprites.ts'

const SITE = 'Ryan Abdaul'
const API_TIMEOUT_MS = 2500
const BOTS = /bot\b|crawl|spider|facebookexternalhit|facebookcatalog|whatsapp|slack|discord|telegram|embedly|preview|pinterest|skype|vkshare|redditbot/i

export const isPreviewBot = (request) => BOTS.test(request.headers.get('user-agent') ?? '')

const card = (item, scene = ITEM_SCENE[item]) => ({ image: `/share/${item}-${scene}.png`, width: 1200, height: 630 })
const cardFor = (text) => card(itemFor(text))

/** Markdown (or plain text) to one short line. */
export function summary(text, length = 180) {
  const line = String(text ?? '')
    .replace(/```[\s\S]*?```/g, ' ')
    .replace(/!\[[^\]]*]\([^)]*\)/g, ' ')
    .replace(/\[([^\]]*)]\([^)]*\)/g, '$1')
    .replace(/[#>*_`~]/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  return line.length > length ? `${line.slice(0, length).trimEnd()}…` : line
}

const PAGES = {
  '/': { title: `${SITE} — learn programming by building`, description: 'Beginner-friendly, project-first programming courses.', image: '/share/home.png', width: 1200, height: 630 },
  '/courses': { title: 'Courses', description: 'Beginner-friendly programming courses made of short, focused videos.', ...card('laptop') },
  '/articles': { title: 'Articles', description: 'Lessons learned while building software and teaching it.', ...card('book') },
  '/videos': { title: 'Video reflections', description: 'What I learned making each video, what I would change, and the code.', ...card('idea') },
  '/events': { title: 'Live events', description: 'Join live, ask your questions, or watch the recording later.', ...card('rocket') },
  '/services': { title: 'Services', description: 'Websites at the price of the server, bug fixes and new features.', ...card('web') },
  '/feeds': { title: 'Programming shorts', description: 'One programming idea at a time, in under a minute.', ...card('phone') },
}

const eventTime = new Intl.DateTimeFormat('en-GB', { timeZone: 'Africa/Cairo', weekday: 'long', day: 'numeric', month: 'long', hour: 'numeric', minute: '2-digit', hour12: true })
const eventLine = (event) => `${event.cancelled ? 'Cancelled. ' : ''}${eventTime.format(new Date(event.startsAt))}, Cairo time. ${summary(event.description, 120)}`.trim()

/** What to show for a page, or null when it has nothing of its own. `load` reads a public API path. */
export async function describe(pathname, load) {
  const path = pathname.replace(/\/+$/, '') || '/'
  if (path === '/about') {
    const owner = await load('/profile')
    return { title: owner?.name ?? 'About', description: summary(owner?.headline) || 'Projects, experience and CV.', image: '/share/about.png', width: 1200, height: 630 }
  }
  if (PAGES[path]) return PAGES[path]

  const [, projectId] = path.match(/^\/about\/projects\/([0-9a-f-]{36})$/i) ?? []
  if (projectId) {
    const project = await load(`/projects/${projectId}`)
    if (!project?.title) return describe('/about', load)
    return { title: project.title, description: summary(project.description || project.purpose), ...(isPictureUrl(project.imagePath) ? { image: project.imagePath } : cardFor(`${project.title} ${(project.technologies ?? []).join(' ')}`)) }
  }

  const [, certificateId] = path.match(/^\/certificates\/([0-9a-f-]{36})$/i) ?? []
  if (certificateId) {
    const certificate = await load(`/course-certificates/${certificateId}`)
    if (!certificate?.courseTitle) return PAGES['/courses']
    return { title: `${certificate.studentName} finished ${certificate.courseTitle}`, description: `A certificate for finishing every video of the course ${certificate.courseTitle}.`, ...cardFor(certificate.courseTitle) }
  }

  const [, kind, id] = path.match(/^\/(courses|articles|videos|events|feeds)\/([0-9a-f-]{36})(?:\/|$)/i) ?? []
  if (!id) return null
  const item = await load(`/${kind === 'videos' ? 'articles' : kind}/${id}`)
  if (!item?.title) return PAGES[`/${kind}`]
  if (kind === 'courses') {
    const cover = parseCover(item.thumbnailLink)
    const picture = isPictureUrl(item.thumbnailLink) ? { image: item.thumbnailLink } : cover ? card(cover.item, cover.scene) : cardFor(item.title)
    return { title: item.title, description: summary(item.description), ...picture }
  }
  if (item.youtubeId && kind !== 'feeds') return { title: item.title, description: summary(item.content), type: 'article', image: `https://i.ytimg.com/vi/${encodeURIComponent(item.youtubeId)}/hqdefault.jpg` }
  if (kind === 'events') return { ...PAGES['/events'], title: item.title, description: eventLine(item) }
  if (kind === 'articles' || kind === 'videos') return { title: item.title, description: summary(item.content), type: 'article', ...cardFor(`${item.title} ${(item.tags ?? []).join(' ')}`) }
  return {
    title: item.title,
    description: item.course ? `A short programming video. Full course: ${item.course.title}` : 'A short programming video.',
    image: `https://i.ytimg.com/vi/${encodeURIComponent(item.youtubeId)}/hqdefault.jpg`,
  }
}

const escape = (value) => String(value).replace(/[&<>"']/g, (c) => `&#${c.charCodeAt(0)};`)

/** Replaces the general tags between the share markers of index.html. */
export function withTags(html, page, url) {
  const link = new URL(url)
  const title = page.title.includes(SITE) ? page.title : `${page.title} · ${SITE}`
  const meta = {
    'og:site_name': SITE,
    'og:type': page.type ?? 'website',
    'og:url': link.origin + link.pathname,
    'og:title': page.title,
    'og:description': page.description,
    'og:image': new URL(page.image, link.origin).href,
    'og:image:width': page.width,
    'og:image:height': page.height,
    'twitter:card': 'summary_large_image',
  }
  const tags = Object.entries(meta).filter(([, value]) => value)
    .map(([name, value]) => `<meta ${name.startsWith('og:') ? 'property' : 'name'}="${name}" content="${escape(value)}" />`)
  const block = [`<title>${escape(title)}</title>`, `<meta name="description" content="${escape(page.description)}" />`, ...tags].join('\n    ')
  // A function, so that "$&" and the like in a title are not treated as replacement patterns.
  return html.replace(/<!-- share:start[\s\S]*?share:end -->/, () => block)
}

/** The page for a preview bot. If anything goes wrong, it still gets the page with the general tags. */
export async function previewPage(request, env) {
  const page = await env.ASSETS.fetch(request)
  if (!page.ok || !(page.headers.get('content-type') ?? '').includes('text/html')) return page
  const load = async (path) => {
    try {
      const response = await fetch(`${env.API_ORIGIN}/api${path}`, { signal: AbortSignal.timeout(API_TIMEOUT_MS) })
      return response.ok ? await response.json() : null
    } catch {
      return null
    }
  }
  const html = await page.text()
  const url = new URL(request.url)
  const info = (await describe(url.pathname, load)) ?? PAGES['/']
  const headers = new Headers(page.headers)
  for (const name of ['content-length', 'etag', 'content-encoding']) headers.delete(name)
  headers.set('vary', 'User-Agent')
  return new Response(withTags(html, info, url), { status: page.status, headers })
}
