import { api } from './api'

/** A picture in the home-page hero; numbers are % of the square art box (x/y = centre). */
export type HeroLayer = { imageUrl: string | null; x: number; y: number; width: number; rotation: number }
export type HeroSettings = { character: HeroLayer; sword: HeroLayer; swordVisible: boolean; swordFloat: boolean }

/** The original layout; also what "Reset position" goes back to. */
export const DEFAULT_HERO: HeroSettings = {
  character: { imageUrl: null, x: 50, y: 50, width: 100, rotation: 0 },
  sword: { imageUrl: null, x: 50.5, y: 76.75, width: 85, rotation: 0 },
  swordVisible: true,
  swordFloat: true,
}

const CACHE_KEY = 'site-hero'

/** Last known settings, so returning visitors see the right art instantly. */
export function cachedHero(): HeroSettings | null {
  try {
    const raw = localStorage.getItem(CACHE_KEY)
    return raw ? (JSON.parse(raw) as HeroSettings) : null
  } catch {
    return null
  }
}

export async function loadHero(): Promise<HeroSettings> {
  const hero = await api<HeroSettings>('/site/hero')
  try {
    localStorage.setItem(CACHE_KEY, JSON.stringify(hero))
  } catch {
    /* storage full or blocked: fine */
  }
  return hero
}

export function rememberHero(hero: HeroSettings) {
  try {
    localStorage.setItem(CACHE_KEY, JSON.stringify(hero))
  } catch {
    /* ignore */
  }
}
