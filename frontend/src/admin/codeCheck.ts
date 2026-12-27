import type { CheckResult } from './types'

/** What running a student's code showed. Only the admin sees it, and it never approves anything by itself. */
export const CHECK_TEXT: Record<CheckResult, string> = {
  PASSED: 'Passed',
  PASSED_LOOSELY: 'Passed, small differences',
  FAILED: 'Failed',
  WAITING: 'Checking…',
  UNCHECKED: 'Couldn\'t check',
}
export const CHECK_CLASS: Record<CheckResult, string> = {
  PASSED: 'a-badge-ok',
  PASSED_LOOSELY: 'a-badge-warn',
  FAILED: 'a-badge-danger',
  WAITING: 'a-badge-accent',
  UNCHECKED: '',
}
