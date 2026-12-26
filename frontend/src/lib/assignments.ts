import type { Level } from './duel'
import { key } from './i18n'
import type { Assignment, BoardTask, SubmissionStatus } from './types'

export const LEVEL_TEXT: Record<Level, string> = { EASY: key('Easy'), MEDIUM: key('Medium'), HARD: key('Hard') }
export const LEVEL_CLASS: Record<Level, string> = { EASY: 's-chip-ok', MEDIUM: 's-chip-warn', HARD: 's-chip-danger' }
export const STATUS_TEXT: Record<SubmissionStatus, string> = { PENDING: key('Waiting for review'), APPROVED: key('Approved'), NEEDS_WORK: key('Needs work') }
export const STATUS_CLASS: Record<SubmissionStatus, string> = { PENDING: 's-chip-warn', APPROVED: 's-chip-ok', NEEDS_WORK: 's-chip-danger' }

export const taskOf = (assignment: Assignment): BoardTask => ({
  id: assignment.id, title: assignment.title, level: assignment.level, language: assignment.language, statuses: assignment.submissions.map((attempt) => attempt.status),
})
