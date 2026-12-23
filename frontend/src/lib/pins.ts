import { api } from './api'
import type { Pin } from './types'

let loading: Promise<Pin[]> | undefined

/** What the admin pinned, newest first. Loaded once per visit; without it pages simply show nothing pinned. */
export const loadPins = () => (loading ??= api<Pin[]>('/site/pins').catch(() => []))

/** Moves pinned items to the front and keeps the order of the rest. */
export function pinnedFirst<T extends { id: string }>(items: T[], pins: Pin[], kind: Pin['kind']): T[] {
  const rank = new Map(pins.filter((pin) => pin.kind === kind).map((pin, index) => [pin.targetId, index]))
  return [...items].sort((a, b) => (rank.get(a.id) ?? Infinity) - (rank.get(b.id) ?? Infinity) || 0)
}
export const isPinned = (id: string, pins: Pin[], kind: Pin['kind']) => pins.some((pin) => pin.kind === kind && pin.targetId === id)
