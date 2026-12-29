import { attack, ELEMENTS } from './bossAttacks'
import { OUT, UP } from './bossBlows'
import { artOf, type Boss } from './bosses'
import { medal } from './bossFilm'
import { flicker, gather, rays } from './bossLight'
import { placeOf } from './bossPlace'
import type { SceneName } from './sprites'
import { along, createStage, random } from './stage'

/**
 * The fight as it stands, on the page of a boss: nothing sent yet, waiting for the review, sent back, or beaten. It goes
 * round by itself. `f` is in twelfths of a second.
 */
export type Standing = 'open' | 'sent' | 'hurt' | 'beaten'
const ROUND = 168
/** A good moment for visitors who prefer no motion. */
export const LAIR_STILL = 20

export function drawLair(image: { data: Uint8ClampedArray }, { boss, scene = boss.scene, width, height, standing }: { boss: Boss; scene?: SceneName; width: number; height: number; standing: Standing }, f: number) {
  const art = artOf(boss.id)
  const beaten = standing === 'beaten'
  const s = createStage(image.data, art, Math.floor(f), placeOf(scene, beaten ? 'dawn' : 'night', width, height))
  const bob = flicker(f, 7) ? 1 : 0
  if (beaten) {
    rays(s, Math.round(s.W * 0.66), s.ground - 50, 1, f * 0.7, '#fff0b8', 12, s.ground)
    const jump = f % 48 < 12 ? Math.sin((Math.PI * (f % 12)) / 12) * 5 : 0
    const middle = Math.round(s.W / 2)
    s.boy({ x: middle - 9, y: jump, pose: UP, sword: false, legs: jump > 1 ? 'jump' : 'stand' })
    medal(s, middle, s.ground - 48 - jump, boss, f)
    return
  }
  const t = f % ROUND
  const loud = t >= 40 && t < 54
  const strike = t - 104
  const throws = standing !== 'sent' && strike >= 0 && strike < 14
  s.foe({ x: s.itsHome - (throws ? 2 : 0) + (standing === 'sent' && flicker(f, 2) && t > 80 ? 1 : 0), art: loud || throws ? art.roar : undefined })
  if (loud) s.quake(Math.floor(t - 40) % 6, 1)

  const kneel = standing === 'hurt'
  const leap = Math.sin(Math.PI * along(strike, 1, 13)) * 44
  const { tipX, tipY } = s.boy({
    x: s.home + (standing === 'open' ? 6 * along(strike, 1, 13) * (strike < 14 ? 1 : 1 - along(strike, 20, 34)) : 0), y: kneel ? 0 : standing === 'open' ? leap : 0, bob: leap > 1 ? 0 : bob, kneel, sad: kneel,
    pose: kneel ? { hx: 10, hy: -9, angle: 84 } : standing === 'sent' ? UP : throws ? OUT : undefined,
    legs: leap > 1 && !kneel ? 'jump' : 'stand', blade: standing === 'sent' ? ['#ffffff', '#ffc540'] : undefined,
  })
  // The sword is full of light and waits for the review.
  if (standing === 'sent') {
    gather(s, tipX, tipY, 0.5 + 0.2 * Math.sin(f / 5), { core: '#ffffff', main: '#fff0b8', rim: '#ffc540' }, 7)
    for (let n = 0; n < 8; n++) s.put(s.home - 12 + random(n, 2) * 26, s.ground - ((f * 0.8 + n * 7) % 34), n % 2 ? '#ffc540' : '#fff0b8')
  }
  if (standing === 'open') {
    const mouth = [s.itsHome + 10, s.itsTop + s.h * 0.38] as const
    if (strike > -9 && strike < 0) gather(s, mouth[0], mouth[1], along(strike, -9, 0), ELEMENTS[boss.element])
    attack(s, boss.element, mouth, [s.home + 4, s.ground - 8], strike / 14, f)
    if (throws) s.quake(Math.floor(strike) % 4, 1)
  }
}
