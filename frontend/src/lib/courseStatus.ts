import { key } from './i18n'
import type { CourseStatus } from './types'

/** What students read about a course that isn't simply open. The admin's words are in admin/format.ts. */
export const STATUS_NEWS: Partial<Record<CourseStatus, { label: string; text: string; chip: string }>> = {
  PAUSED: { label: key('Paused'), text: key('New videos are taking a break. Everything that is here stays open.'), chip: 's-chip-warn' },
  ON_HOLD: { label: key('On hold'), text: key('Nobody new can join for now. If you have the course, carry on as usual.'), chip: 's-chip-danger' },
  COMPLETED: { label: key('Complete'), text: key('All the videos are here.'), chip: 's-chip-ok' },
}
