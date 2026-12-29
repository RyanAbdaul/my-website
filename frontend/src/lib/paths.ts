import { api, ApiError } from './api'
import { SCENES, type SceneName } from './sprites'
import type { Course, CourseStatus, SubmissionStatus } from './types'

/**
 * Paths, course projects and bosses, as the server sends them. The server knows a boss only by its id; everything else
 * about it is in bossCatalog.ts. docs/superpowers/specs/2026-12-29-paths-and-bosses.md describes every endpoint.
 */
/** `boss` and `scene` are null when the admin hasn't chosen one. `beatenAt`: when this student's project was approved. */
export type PathCourse = { course: Course; boss: string | null; scene: string | null; hasProject: boolean; beatenAt: string | null }
export type Path = { id: string; title: string; description: string; status: Exclude<CourseStatus, 'ARCHIVED'>; courses: PathCourse[] }
export type ProjectSubmission = {
  id: string
  repoUrl: string
  liveUrl: string | null
  studentNote: string | null
  status: SubmissionStatus
  feedback: string | null
  submittedAt: string
  reviewedAt: string | null
}
/** `instructions` are only there for those who have the course. `submissions`: of this student, the newest first. */
export type CourseProject = { id: string; courseId: string; courseTitle: string; title: string; instructions: string | null; boss: string | null; scene: string | null; canSubmit: boolean; submissions: ProjectSubmission[] }
/** Every boss that stands in a published course. */
export type MetBoss = { boss: string | null; courseId: string; courseTitle: string; beatenAt: string | null }

/** An older server has no paths yet: then there are none, and nothing is broken. */
const orNothing = <T>(nothing: T) => (reason: unknown) => {
  if (reason instanceof ApiError && (reason.status === 404 || reason.status === 401)) return nothing
  throw reason
}
export const loadPaths = () => api<Path[]>('/paths').catch(orNothing<Path[]>([]))
export const loadPath = (id: string) => api<Path>(`/paths/${id}`)
export const loadProject = (courseId: string) => api<CourseProject | undefined>(`/courses/${courseId}/project`).then((found) => found ?? null).catch(orNothing<CourseProject | null>(null))
export const loadBosses = () => api<MetBoss[]>('/bosses/me').catch(orNothing<MetBoss[]>([]))
export const sendProject = (projectId: string, answer: { repoUrl: string; liveUrl: string | null; note: string | null }) =>
  api<ProjectSubmission>(`/course-projects/${projectId}/submissions`, { method: 'POST', body: JSON.stringify(answer) })

/** Announced, but not open yet: it has no videos, no page and no boss to fight. */
export const isSoon = (item: PathCourse) => item.course.status === 'COMING_SOON'

/** One colour for each course of a path, in turn, unless the admin chose one. */
const LANDS: SceneName[] = ['forest', 'ocean', 'desert', 'rose', 'lagoon', 'sunset', 'violet', 'steel']
export const sceneOf = (scene: string | null | undefined, place = 0): SceneName => (scene && Object.hasOwn(SCENES, scene) ? (scene as SceneName) : LANDS[place % LANDS.length]!)

export const isBeaten = (project: CourseProject) => project.submissions.some((answer) => answer.status === 'APPROVED')

// ------------------------------------------------------------ the film plays once for each boss
const seenKey = (courseId: string) => `boss-beaten:${courseId}`
export function sawDefeat(courseId: string) {
  try {
    return localStorage.getItem(seenKey(courseId)) === '1'
  } catch {
    return true
  }
}
export function rememberDefeat(courseId: string) {
  try {
    localStorage.setItem(seenKey(courseId), '1')
  } catch {
    /* storage blocked: it doesn't start by itself then */
  }
}
