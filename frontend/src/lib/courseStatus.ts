import { key } from './i18n'
import type { CourseStatus } from './types'

/** What students read about a course that isn't simply open. The admin's words are in admin/format.ts. */
export const STATUS_NEWS: Partial<Record<CourseStatus, { label: string; text: string; chip: string }>> = {
  PAUSED: { label: key('Paused'), text: key('New videos are taking a break. Everything that is here stays open.'), chip: 's-chip-warn' },
  ON_HOLD: { label: key('On hold'), text: key('Nobody new can join for now. If you have the course, carry on as usual.'), chip: 's-chip-danger' },
  COMPLETED: { label: key('Complete'), text: key('All the videos are here.'), chip: 's-chip-ok' },
}
/** The same for a path. Nobody enrolls in one, so the courses that are open stay open. */
export const PATH_NEWS: typeof STATUS_NEWS = {
  COMING_SOON: { label: key('Coming soon'), text: key('We are still drawing this map.'), chip: 's-chip-warn' },
  PAUSED: { label: key('Paused'), text: key('New courses are taking a break. The open ones stay open.'), chip: 's-chip-warn' },
  ON_HOLD: { label: key('On hold for now'), text: key('This path has stopped for now. The open courses stay open.'), chip: 's-chip-danger' },
  COMPLETED: { label: key('Complete'), text: key('All the courses are here.'), chip: 's-chip-ok' },
}
