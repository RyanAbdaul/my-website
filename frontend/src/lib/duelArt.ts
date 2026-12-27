import { ARCS, GUARD, SWINGS, type Move } from './bugFight'
import type { Blow } from './duel'
import { CLOSE_UP, drawCheck, drawCloseUp, FINISHERS } from './finishers'
import { rows } from './sprites'
import { along, createStage, GROUND, outAndBack, STAGE_H, type Pose, type Stage } from './stage'

/**
 * Draws the fight of one class: the small boy on the left, the monster on the right. Everything is worked out from
 * the act and its frame number, so any frame can be shown on its own.
 */
export const DUEL_FPS = 12
/** `spar`: nobody gets hurt. The blows are played once each, when a review came in. `heal`: he drinks a potion. `won`: the monster is gone. */
export type Act = 'spar' | Blow | 'heal' | 'won'
/** `weak`: he can hardly stand. `shot`: which of the finishers a kill is. */
export type Scene = { act: Act; frame: number; monster: number; weak: boolean; shot: number }

const LENGTHS: Record<Exclude<Act, 'kill'>, number> = { spar: 104, hurt: 32, hit: 32, heal: 36, won: 72 }
const finisher = (shot: number) => FINISHERS[shot % FINISHERS.length]!
export const lengthOf = (act: Act, shot: number) => (act === 'kill' ? finisher(shot).end + CLOSE_UP : LENGTHS[act])
/** The frame of an attack on which it lands, and a bar goes down. */
const LANDS = 14
export const landsAt = (act: Act, shot: number) => (act === 'kill' ? finisher(shot).lands : LANDS)
/** From here on he says something. */
export const speaksAt = (shot: number) => finisher(shot).end + 4

const POTION = rows(`
  ..KKK..
  ..KTK..
  .KKIKK.
  KIILIIK
  KLLLLLK
  KWLLLVK
  KLLLVVK
  .KKKKK.
`)
/** Where the two attacks of a round of sparring start. */
const HIS_TURN = 12
const ITS_TURN = 62

function swingAt(move: Move, f: number): Pose {
  const keys = SWINGS[move]
  if (f < keys[0]!.f || f > keys.at(-1)!.f) return GUARD
  const i = Math.max(0, keys.filter((key) => key.f <= f).length - 1)
  const a = keys[i]!
  const b = keys[i + 1] ?? a
  const t = b.f === a.f ? 0 : (f - a.f) / (b.f - a.f)
  return { hx: a.hx + (b.hx - a.hx) * t, hy: a.hy + (b.hy - a.hy) * t, angle: a.angle + (b.angle - a.angle) * t }
}

/** `image` is as wide as the page wants and STAGE_H high. */
export function drawDuel(image: { data: Uint8ClampedArray }, scene: Scene) {
  const s = createStage(image.data, scene.monster, scene.frame)
  if (scene.act !== 'kill') return drawRound(s, scene)
  const { end, draw } = finisher(scene.shot)
  if (scene.frame < end) draw(s, scene.frame)
  else drawCloseUp(s, scene.frame - end, scene.shot)
  s.bars(Math.min(3, scene.frame))
}

function drawRound(s: Stage, { act, frame, weak }: Scene) {
  // ------------------------------------------------------------ who does what in this frame
  const struck = act === 'hit'
  const his = struck ? frame : act === 'spar' ? frame - HIS_TURN : -1
  const its = act === 'hurt' ? frame : act === 'spar' ? frame - ITS_TURN : -1
  const attacking = his >= 0 && his < 32
  const attacked = its >= 0 && its < 32
  /** Frames since the blow landed. */
  const f = attacking ? his - LANDS : attacked ? its - LANDS : -99

  // ------------------------------------------------------------ the monster
  let x = s.itsHome
  let y = 0
  if (attacking && struck && f >= 0) x += Math.round(5 * outAndBack(f, 0, 2, 8, 14))
  if (attacking && !struck) {
    // It hops out of the sword's way.
    x += Math.round(4 * outAndBack(his, LANDS - 4, LANDS - 1, LANDS + 5, LANDS + 11))
    y = Math.round(7 * Math.sin(Math.PI * along(his, LANDS - 4, LANDS + 6)))
  }
  if (attacked) {
    const reach = s.itsHome - s.home - 13
    x += Math.round(3 * outAndBack(its, 1, 6, 8, 10) - reach * outAndBack(its, 9, LANDS, LANDS + 3, LANDS + 12))
    y = Math.round(5 * Math.sin(Math.PI * along(its, 9, LANDS)))
  }
  if (act === 'won') drawCheck(s, Math.floor(frame / 12) % 2)
  else s.foe({ x, y, ink: struck && f >= 0 && f <= 1 ? 'W' : undefined })
  if (struck) s.burst(x + s.w / 2, s.cy, f - 1, s.crumbs, 10)

  // ------------------------------------------------------------ the boy
  const healed = act === 'heal' && frame >= LANDS
  const cheering = act === 'won' || healed
  const hurt = act === 'hurt' && f >= 0
  const parry = act === 'spar' && attacked && f >= -5 && f <= 5
  const kneel = weak && !attacking && !cheering && !parry && !(act === 'hurt' && f < 0)
  let at = s.home
  if (attacking) at += Math.round((s.near - s.home) * outAndBack(his, 4, LANDS - 1, LANDS + 6, LANDS + 15))
  if (hurt) at -= Math.round(6 * outAndBack(f, 0, 2, 8, 15))
  if (parry && f >= 0) at -= 1
  const winding = attacking && f >= -7 && f <= -2
  const striking = attacking && f >= -1 && f <= 5
  const jump = cheering && Math.floor(frame / 6) % 4 === 0 ? 3 : 0
  const running = attacking && !winding && !striking && his > 3 && his < LANDS + 15
  const pose: Pose = attacking ? swingAt('slash', f)
    : cheering ? { hx: 8, hy: -8, angle: -82 }
      : parry ? { hx: 8, hy: 0, angle: -75 }
        : hurt ? { hx: 6, hy: 1, angle: -20 }
          : kneel ? { hx: 10, hy: -9, angle: 84 }
            : GUARD
  const { top, shoulderX, shoulderY } = s.boy({
    x: at, y: jump, pose, kneel, behind: winding,
    ink: hurt && f <= 1 ? 'W' : undefined,
    sad: hurt || (weak && !cheering),
    lean: striking ? 1 : winding || hurt ? -1 : 0,
    bob: !attacking && !hurt && Math.floor(frame / (weak ? 4 : 7)) % 2 ? 1 : 0,
    legs: jump > 1 ? 'jump' : striking || winding || kneel || hurt ? 'lunge' : running && Math.floor(frame / 2) % 2 ? 'jump' : 'stand',
  })
  if (attacking) s.sweep(shoulderX, shoulderY, ...ARCS.slash, f)

  // ------------------------------------------------------------ the potion
  if (act === 'heal' && !healed) s.sprite(POTION, s.home - 4, Math.round(-8 + (top + 6) * along(frame, 0, LANDS - 1) ** 2))
  if (healed)
    // Green pluses rise around him.
    for (let n = 0; n < 7; n++) {
      const age = frame - LANDS - n * 2
      if (age < 0 || age > 9) continue
      const px = s.home - 14 + ((n * 11) % 29)
      const py = GROUND - 6 - ((n * 5) % 12) - age * 1.6
      for (const [dx, dy] of [[0, 0], [1, 0], [-1, 0], [0, 1], [0, -1]] as const) s.put(px + dx, py + dy, age > 7 ? 'V' : 'L')
    }

  // ------------------------------------------------------------ contact
  if (struck) s.spark(x + 4, GROUND - 10, f)
  if (act === 'hurt') s.spark(s.home + 4, GROUND - 12, f)
  if (parry) s.spark(s.home + 13, GROUND - 14, f)
  if (hurt && f > 2 && f < 17)
    // Stars around his head.
    for (let n = 0; n < 3; n++) {
      const angle = f / 2.2 + (n * Math.PI * 2) / 3
      s.block(at + Math.cos(angle) * 10, top - 1 + Math.sin(angle) * 2.5, 2, 'G')
    }
  else if (kneel && frame % 16 < 9) s.block(at + 9, top + 2 + (frame % 16) / 3, frame % 16 > 2 ? 2 : 1, 'C')
}
