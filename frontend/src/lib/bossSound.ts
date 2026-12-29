import { blowOf, type Boss } from './bosses'
import { BLOW, BLOWS } from './bossBlows'
import { CUES, TICKS } from './bossFilm'
import { createDesk, rememberSound, wantsSound, type Desk } from './openingSound'

/** The sounds of a boss that falls, made by the browser like those of the opening film. `at` is in twelfths of a second. */
type Sound = { at: number; play: (desk: Desk, at: number) => void }

const roar = ({ wave, noise }: Desk, at: number, size = 1) => {
  wave({ at, type: 'sawtooth', from: 118 / size, to: 44 / size, steps: [[0.08, 0.5], [0.7, 0.42], [1.25, 0]], rough: true })
  wave({ at, type: 'sawtooth', from: 171 / size, to: 61 / size, steps: [[0.1, 0.3], [0.8, 0.22], [1.2, 0]], rough: true })
  noise({ at, from: 900, to: 260, q: 1.2, steps: [[0.06, 0.55], [0.7, 0.4], [1.3, 0]], flutter: 27 })
}
const thunder = ({ noise, thud }: Desk, at: number) => {
  noise({ at, filter: 'highpass', from: 2600, steps: [[0.002, 0.8], [0.12, 0]] })
  thud(at + 0.03, 110, 0.9, 1.2)
}
/** Power fills up, then goes off. */
const shot = ({ wave, noise, thud }: Desk, at: number) => {
  wave({ at: at - 0.7, type: 'sawtooth', from: 90, to: 900, steps: [[0.5, 0.12], [0.68, 0.16], [0.7, 0]] })
  thud(at, 170, 0.8, 0.6)
  noise({ at, filter: 'lowpass', from: 5200, to: 300, steps: [[0.01, 0.7], [0.6, 0.4], [1.15, 0]], flutter: 17 })
}
const jump = ({ noise, wave }: Desk, at: number) => {
  noise({ at, from: 600, to: 2400, q: 1.4, steps: [[0.07, 0.5], [0.24, 0]] })
  wave({ at, type: 'square', from: 180, to: 560, glide: 0.16, steps: [[0.01, 0.1], [0.18, 0]] })
}
/** A chord of the old consoles, one note after the other. */
const chord = ({ wave }: Desk, at: number, notes: readonly number[], gap: number, lasts: number, volume = 0.13) =>
  notes.forEach((note, n) => {
    wave({ at: at + n * gap, type: 'square', from: note, steps: [[0.005, volume], [lasts * 0.5, volume * 0.6], [lasts, 0]] })
    wave({ at: at + n * gap, type: 'triangle', from: note / 2, steps: [[0.005, volume * 1.5], [lasts, 0]] })
  })

/** Each blow sounds different on its way. They all end in the same one. */
const BLOW_SOUNDS: Sound['play'][] = [
  (desk, at) => {
    jump(desk, at + 0.5)
    desk.wave({ at: at + 0.7, type: 'sawtooth', from: 110, to: 660, steps: [[1.2, 0.2], [1.75, 0.26], [1.8, 0]] })
    desk.noise({ at: at + 2.5, from: 400, to: 4200, q: 1.2, steps: [[0.6, 0.8], [0.82, 0]] })
  },
  (desk, at) => {
    jump(desk, at + 0.35)
    desk.steel(at + 1.25, 1760, 0.2, 1.2)
    desk.noise({ at: at + 1.9, filter: 'lowpass', from: 300, to: 5200, steps: [[1.2, 0.85], [1.42, 0]], flutter: 23 })
    desk.wave({ at: at + 1.9, type: 'sawtooth', from: 980, to: 90, steps: [[0.3, 0.12], [1.35, 0.25], [1.42, 0]] })
  },
  (desk, at) => {
    for (let n = 0; n < 22; n++) {
      desk.noise({ at: at + 0.6 + n * 0.088, filter: 'highpass', from: 2400 + ((n * 7) % 5) * 700, steps: [[0.002, 0.5], [0.06, 0]] })
      if (n % 3 === 0) desk.steel(at + 0.6 + n * 0.088, 1100 + ((n * 5) % 7) * 170, 0.12, 0.35)
    }
    desk.steel(at + 3.1, 2400, 0.16, 0.5)
  },
  (desk, at) => {
    shot(desk, at + 0.35)
    desk.noise({ at: at + 0.5, filter: 'lowpass', from: 1700, to: 900, steps: [[0.1, 0.55], [2.4, 0.6], [2.8, 0]], flutter: 21 })
    desk.wave({ at: at + 0.5, type: 'sawtooth', from: 70, to: 190, steps: [[0.2, 0.25], [2.6, 0.35], [2.8, 0]], rough: true })
  },
  (desk, at) => {
    chord(desk, at + 0.6, [523, 587, 659, 784, 880, 988, 1175], 0.13, 0.25, 0.07)
    for (let n = 0; n < 14; n++) {
      desk.noise({ at: at + 1.95 + n * 0.085, from: 3800, to: 900, q: 1.6, steps: [[0.03, 0.4], [0.11, 0]] })
      desk.steel(at + 2.05 + n * 0.085, 900 + ((n * 3) % 8) * 130, 0.12, 0.4)
    }
  },
]
function soundsOf(boss: Boss): Sound[] {
  const { first, second, third } = CUES
  const sounds: Sound[] = [
    { at: 1, play: ({ wave }, at) => wave({ at, from: 48, to: 58, steps: [[0.3, 0.4], [0.9, 0.35], [1.05, 0]] }) },
    { at: CUES.flash, play: thunder },
    { at: CUES.flash + 5, play: thunder },
    { at: CUES.roar, play: (desk, at) => roar(desk, at) },
    // A war drum under the fight.
    ...Array.from({ length: 15 }, (_, n): Sound => ({ at: CUES.nameOff - 12 + n * 6, play: ({ thud }, at) => thud(at, n % 4 ? 70 : 96, n % 4 ? 0.3 : 0.5, 0.25) })),
    ...[first, second, third].map((at): Sound => ({ at: at - 1, play: (desk, when) => shot(desk, when + 1 / TICKS) })),
    { at: first + 1, play: jump }, { at: second - 2, play: ({ noise }, at) => noise({ at, from: 2400, to: 500, q: 1.1, steps: [[0.05, 0.5], [1, 0]], flutter: 30 }) },
    { at: third + 6, play: (desk, at) => { desk.thud(at, 150, 1, 0.5); desk.wave({ at, type: 'square', from: 620, to: 80, steps: [[0.003, 0.3], [0.3, 0]] }) } },
    // Quiet: only his heart. Then the light.
    ...[0, 8].map((n): Sound => ({ at: CUES.down + 4 + n, play: ({ thud }, at) => { thud(at, 72, 0.6, 0.2); thud(at + 0.16, 60, 0.42, 0.2) } })),
    { at: CUES.light, play: (desk, at) => { chord(desk, at, [392, 494, 587, 784, 988, 1175], 0.24, 0.7, 0.07); desk.noise({ at, from: 1200, to: 7800, q: 2.5, steps: [[1.3, 0.3], [1.55, 0]] }) } },
    { at: CUES.rise, play: (desk, at) => { desk.thud(at, 180, 1, 0.8); desk.steel(at, 1480, 0.26, 1.6); chord(desk, at + 0.1, [523, 659, 784, 1047], 0.05, 1.1, 0.1) } },
    { at: CUES.blow, play: BLOW_SOUNDS[blowOf(boss, BLOWS.length)]! },
    { at: CUES.blow + BLOW, play: (desk, at) => { desk.steel(at, 1240, 0.4, 1.8); desk.thud(at, 140, 1.1, 0.5); desk.noise({ at, filter: 'highpass', from: 2600, to: 7000, steps: [[0.002, 1], [0.3, 0]] }) } },
    { at: CUES.land + 8, play: (desk, at) => { roar(desk, at + 0.4, 0.8); desk.wave({ at, type: 'sawtooth', from: 60, to: 1400, steps: [[1.5, 0.16], [2.75, 0.34], [2.8, 0]] }); desk.noise({ at, from: 400, to: 8000, q: 1.2, steps: [[2, 0.35], [2.78, 0.7], [2.82, 0]], flutter: 25 }) } },
    { at: CUES.burst, play: (desk, at) => { desk.thud(at, 170, 1.3, 2.4); desk.thud(at + 0.12, 90, 1.1, 2.2); desk.noise({ at, filter: 'lowpass', from: 8500, to: 120, steps: [[0.004, 1.2], [0.5, 0.8], [2.8, 0]], flutter: 15 }); for (let n = 0; n < 5; n++) desk.thud(at + 0.35 + n * 0.17, 130 - n * 9, 0.55, 0.6) } },
    // The melody of the morning.
    { at: CUES.dawn + 8, play: (desk, at) => { chord(desk, at, [523, 659, 784, 1047, 784, 1047, 1319], 0.19, 0.4, 0.09); chord(desk, at + 1.5, [1047, 1319, 1568], 0, 1.7, 0.1) } },
    { at: CUES.prize, play: (desk, at) => { desk.steel(at, 2090, 0.2, 1.4); chord(desk, at, [1319, 1568, 2093], 0.08, 0.9, 0.08) } },
  ]
  return sounds.sort((a, b) => a.at - b.at)
}

/** Plays along with the film. Silent where the browser doesn't allow sound before a click; `start` is for that click. */
export function createBossSound(boss: Boss, changed: (audible: boolean) => void) {
  const audio = new AudioContext()
  const sounds = soundsOf(boss)
  let desk = createDesk(audio)
  let next = 0
  let muted = !wantsSound()
  const tell = () => changed(audio.state === 'running' && !muted)
  audio.addEventListener('statechange', tell)
  tell()
  function hush() {
    const old = desk.master
    old.gain.setTargetAtTime(0, audio.currentTime, 0.03)
    setTimeout(() => old.disconnect(), 250)
    desk = createDesk(audio)
  }
  return {
    async start() {
      muted = false
      rememberSound(true)
      await audio.resume()
      tell()
    },
    mute() {
      muted = true
      rememberSound(false)
      hush()
      tell()
    },
    /** To another moment of the film: what was sounding stops, and what lies before that moment is left out. */
    jump(f: number) {
      hush()
      next = sounds.findIndex((sound) => sound.at >= f)
      if (next < 0) next = sounds.length
    },
    /** Called for every frame. */
    follow(f: number) {
      while (next < sounds.length && sounds[next]!.at <= f + 0.6) {
        const sound = sounds[next++]!
        if (audio.state === 'running' && !muted && sound.at > f - 2) sound.play(desk, audio.currentTime + 0.01 + Math.max(0, (sound.at - f) / TICKS))
      }
    },
    hidden(away: boolean) {
      if (away) void audio.suspend()
      else if (!muted) void audio.resume()
    },
    finish() {
      audio.removeEventListener('statechange', tell)
      hush()
      setTimeout(() => void audio.close(), 300)
    },
  }
}
