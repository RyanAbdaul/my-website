import type { IncomingMessage, ServerResponse } from 'node:http'
import type { Plugin } from 'vite'

/**
 * A stand-in for the part of the backend that isn't written yet: paths, course projects and bosses. Only for the dev
 * server, with `npm run dev:paths`; it is never part of a build. Everything else still comes from the real backend, so
 * the courses are the real ones. It keeps what it is told until the dev server stops, and treats everybody as one student.
 */
const BACKEND = 'http://localhost:8080/api'
type Row = Record<string, unknown> & { id: string }
type Answer = Row & { projectId: string; status: string; feedback: string | null; reviewedAt: string | null }

const paths: Row[] = []
const settings = new Map<string, { boss: string | null; scene: string | null; project: { title: string; instructions: string } | null }>()
const answers: Answer[] = []
let started = false
const now = () => new Date().toISOString()
const newId = () => crypto.randomUUID()

async function backend(path: string, request: IncomingMessage) {
  const response = await fetch(BACKEND + path, { headers: { 'Accept-Language': String(request.headers['accept-language'] ?? 'en') } })
  if (!response.ok) throw new Error(`${path}: ${response.status}`)
  return (await response.json()) as Row[]
}
/** Something to look at: one path with the first courses, each with a project and a boss. */
async function start(request: IncomingMessage) {
  if (started) return
  started = true
  const courses = await backend('/courses', request)
  const chosen = courses.slice(0, 4)
  paths.push({ id: newId(), title: 'Backend from zero', description: 'From your first query to a server that stands on its own.', scene: 'violet', draft: false, courseIds: chosen.map((course) => course.id) })
  const bosses = ['slow-query-king', 'outage-dragon', null, 'kernel-panic']
  chosen.forEach((course, n) => settings.set(course.id, { boss: bosses[n] ?? null, scene: null, project: { title: `Final project ${n + 1}`, instructions: '## Build it yourself\n\nMake a small **library** app: books, readers, and who has which book.\n\n1. Put the code on GitHub.\n2. Write a README that says how to run it.\n3. Send me the link.' } }))
}
const settingsOf = (courseId: string) => settings.get(courseId) ?? { boss: null, scene: null, project: null }
const answersOf = (courseId: string) => answers.filter((answer) => answer.projectId === courseId).reverse()
const beatenAt = (courseId: string) => answersOf(courseId).find((answer) => answer.status === 'APPROVED')?.reviewedAt ?? null

async function read(request: IncomingMessage) {
  let text = ''
  for await (const part of request) text += part
  return (text ? JSON.parse(text) : {}) as Record<string, unknown>
}

type Route = [method: string, pattern: RegExp, answer: (ids: string[], request: IncomingMessage, url: URL) => Promise<unknown> | unknown]
const NOT_FOUND = Symbol('not found')
const shown = async (path: Row, request: IncomingMessage) => {
  const courses = new Map((await backend('/courses', request)).map((course) => [course.id, course]))
  const { draft: _draft, courseIds, ...rest } = path
  return { ...rest, courses: (courseIds as string[]).filter((id) => courses.has(id)).map((id) => ({ course: courses.get(id), boss: settingsOf(id).boss, scene: settingsOf(id).scene, hasProject: !!settingsOf(id).project, beatenAt: beatenAt(id) })) }
}
const titleOf = async (id: string, request: IncomingMessage) => (await backend('/courses', request)).find((course) => course.id === id)?.title ?? ''
const row = async (answer: Answer, request: IncomingMessage) => ({
  id: answer.id, studentName: 'Test student', courseId: answer.projectId, courseTitle: await titleOf(answer.projectId, request), projectTitle: settingsOf(answer.projectId).project?.title ?? '',
  boss: settingsOf(answer.projectId).boss, attempt: answers.filter((other) => other.projectId === answer.projectId).indexOf(answer) + 1, status: answer.status, submittedAt: answer.submittedAt,
})
const detail = async (id: string, request: IncomingMessage) => {
  const answer = answers.find((other) => other.id === id)
  if (!answer) return NOT_FOUND
  return { ...answer, submission: await row(answer, request), instructions: settingsOf(answer.projectId).project?.instructions ?? '', previousAttempts: answersOf(answer.projectId).filter((other) => String(other.submittedAt) < String(answer.submittedAt)) }
}
const ROUTES: Route[] = [
  ['GET', /^\/paths$/, (_ids, request) => Promise.all(paths.filter((path) => !path.draft).map((path) => shown(path, request)))],
  ['GET', /^\/paths\/([^/]+)$/, ([id], request) => { const path = paths.find((other) => other.id === id && !other.draft); return path ? shown(path, request) : NOT_FOUND }],
  ['GET', /^\/courses\/([^/]+)\/project$/, async ([id], request) => {
    const { boss, scene, project } = settingsOf(id!)
    return project ? { id, courseId: id, courseTitle: await titleOf(id!, request), ...project, boss, scene, canSubmit: true, submissions: answersOf(id!) } : undefined
  }],
  ['POST', /^\/course-projects\/([^/]+)\/submissions$/, async ([id], request) => {
    const { repoUrl, liveUrl, note } = await read(request)
    const answer: Answer = { id: newId(), projectId: id!, repoUrl, liveUrl: liveUrl ?? null, studentNote: note ?? null, status: 'PENDING', feedback: null, submittedAt: now(), reviewedAt: null }
    answers.push(answer)
    return answer
  }],
  ['GET', /^\/bosses\/me$/, (_ids, request) => Promise.all([...settings].filter(([, { project }]) => project).map(async ([id, { boss }]) => ({ boss, courseId: id, courseTitle: await titleOf(id, request), beatenAt: beatenAt(id) })))],
  ['GET', /^\/admin\/paths$/, () => paths],
  ['POST', /^\/admin\/paths$/, async (_ids, request) => { const path = { ...(await read(request)), id: newId() }; paths.push(path); return path }],
  ['PUT', /^\/admin\/paths\/order$/, async (_ids, request) => { const { ids } = (await read(request)) as { ids: string[] }; paths.sort((a, b) => ids.indexOf(a.id) - ids.indexOf(b.id)); return paths }],
  ['PUT', /^\/admin\/paths\/([^/]+)$/, async ([id], request) => { const path = paths.find((other) => other.id === id); return path ? Object.assign(path, await read(request), { id }) : NOT_FOUND }],
  ['DELETE', /^\/admin\/paths\/([^/]+)$/, ([id]) => { const at = paths.findIndex((other) => other.id === id); if (at < 0) return NOT_FOUND; paths.splice(at, 1); return undefined }],
  ['GET', /^\/admin\/courses\/([^/]+)\/boss$/, ([id]) => settingsOf(id!)],
  ['PUT', /^\/admin\/courses\/([^/]+)\/boss$/, async ([id], request) => { settings.set(id!, (await read(request)) as never); return settingsOf(id!) }],
  ['GET', /^\/admin\/project-submissions$/, async (_ids, request, url) => {
    const status = url.searchParams.get('status')
    const found = [...answers].reverse().filter((answer) => !status || answer.status === status)
    return { items: await Promise.all(found.map((answer) => row(answer, request))), page: 0, size: 20, totalItems: found.length, totalPages: 1 }
  }],
  ['GET', /^\/admin\/project-submissions\/([^/]+)$/, ([id], request) => detail(id!, request)],
  ['POST', /^\/admin\/project-submissions\/([^/]+)\/review$/, async ([id], request) => {
    const answer = answers.find((other) => other.id === id)
    if (!answer) return NOT_FOUND
    const { status, feedback } = await read(request)
    Object.assign(answer, { status, feedback, reviewedAt: now() })
    return detail(id!, request)
  }],
]

export function fakePaths(): Plugin {
  return {
    name: 'fake-paths',
    apply: 'serve',
    configureServer(server) {
      server.middlewares.use((request: IncomingMessage, response: ServerResponse, next: () => void) => {
        const url = new URL(request.url ?? '/', 'http://localhost')
        const path = url.pathname.replace(/^\/api/, '')
        const route = url.pathname.startsWith('/api/') ? ROUTES.find(([method, pattern]) => method === request.method && pattern.test(path)) : undefined
        if (!route) return next()
        void (async () => {
          try {
            await start(request)
            const body = await route[2](route[1].exec(path)!.slice(1), request, url)
            response.statusCode = body === NOT_FOUND ? 404 : body === undefined ? 204 : 200
            response.setHeader('Content-Type', 'application/json')
            response.end(body === NOT_FOUND ? '{"error":"Not found"}' : body === undefined ? '' : JSON.stringify(body))
          } catch (reason) {
            started = started && paths.length > 0
            response.statusCode = 502
            response.end(JSON.stringify({ error: `The stand-in for paths needs the real backend on port 8080. ${String(reason)}` }))
          }
        })()
      })
    },
  }
}
