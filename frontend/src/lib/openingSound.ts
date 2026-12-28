import { CUES, STOMPS } from './opening'

/**
 * The sounds of the opening film, made by the browser itself, without any files. Each starts at a moment of the film.
 * `play` gets the time of the audio clock at which that moment is.
 */
export type Sound = { name: string; at: number; play: (desk: Desk, at: number) => void }
export type Desk = ReturnType<typeof createDesk>
/** The blocks that fall apart when the page opens. */
export const WIPE_LASTS = 0.28

/** The mixing desk: everything goes through one volume and a limiter, so loud moments don't crackle. */
export function createDesk(audio: BaseAudioContext) {
  const master = audio.createGain()
  master.gain.value = 0.5
  const limiter = audio.createDynamicsCompressor()
  limiter.threshold.value = -14
  limiter.knee.value = 8
  limiter.ratio.value = 12
  limiter.attack.value = 0.002
  limiter.release.value = 0.16
  // Not louder than a visitor expects from a website.
  const outlet = audio.createGain()
  outlet.gain.value = 0.6
  master.connect(limiter).connect(outlet).connect(audio.destination)

  const hiss = audio.createBuffer(1, audio.sampleRate * 2, audio.sampleRate)
  const samples = hiss.getChannelData(0)
  for (let i = 0, seed = 7; i < samples.length; i++) {
    seed = (seed * 16807) % 2147483647
    samples[i] = (seed / 2147483647) * 2 - 1
  }
  const curve = new Float32Array(257).map((_, i) => Math.tanh(((i - 128) / 128) * 3.2))

  /** Volume over time: pairs of seconds after the start and level. Between them it glides. */
  const level = (at: number, steps: readonly (readonly [number, number])[]) => {
    const gain = audio.createGain()
    gain.gain.setValueAtTime(0, at)
    for (const [after, value] of steps) gain.gain.linearRampToValueAtTime(value, at + after)
    return gain
  }
  type Wave = {
    at: number; type?: OscillatorType
    /** Its pitch at the start and at the end. */
    from: number; to?: number
    /** How long the pitch takes to get there; as long as it sounds, unless given. */
    glide?: number
    steps: readonly (readonly [number, number])[]
    rough?: boolean
  }
  function wave({ at, type = 'sine', from, to = from, glide, steps, rough }: Wave) {
    const lasts = steps.at(-1)![0]
    const source = audio.createOscillator()
    source.type = type
    source.frequency.setValueAtTime(from, at)
    if (to !== from) source.frequency.exponentialRampToValueAtTime(to, at + (glide ?? lasts))
    const volume = level(at, steps)
    if (rough) {
      const drive = audio.createWaveShaper()
      drive.curve = curve
      source.connect(drive).connect(volume)
    } else source.connect(volume)
    volume.connect(master)
    source.start(at)
    source.stop(at + lasts + 0.02)
  }
  type Noise = {
    at: number; filter?: BiquadFilterType; from: number; to?: number; q?: number
    steps: readonly (readonly [number, number])[]
    /** Shakes the volume this many times a second. */
    flutter?: number
  }
  function noise({ at, filter = 'bandpass', from, to = from, q = 0.8, steps, flutter }: Noise) {
    const lasts = steps.at(-1)![0]
    const source = audio.createBufferSource()
    source.buffer = hiss
    source.loop = true
    const shape = audio.createBiquadFilter()
    shape.type = filter
    shape.Q.value = q
    shape.frequency.setValueAtTime(from, at)
    if (to !== from) shape.frequency.exponentialRampToValueAtTime(to, at + lasts)
    const volume = level(at, steps)
    source.connect(shape).connect(volume)
    if (flutter) {
      const shaken = audio.createGain()
      shaken.gain.value = 0.7
      const shaker = audio.createOscillator()
      const depth = audio.createGain()
      depth.gain.value = 0.3
      shaker.frequency.value = flutter
      shaker.connect(depth).connect(shaken.gain)
      volume.connect(shaken).connect(master)
      shaker.start(at)
      shaker.stop(at + lasts)
    } else volume.connect(master)
    source.start(at, (from % 13) / 13)
    source.stop(at + lasts + 0.02)
  }
  /** Struck steel: tones that don't belong to one another, the high ones gone first. */
  function steel(at: number, pitch: number, volume: number, lasts: number) {
    for (const [ratio, part] of [[1, 1], [1.51, 0.7], [2.32, 0.55], [3.17, 0.4], [4.43, 0.28], [5.76, 0.18]] as const)
      wave({ at, from: pitch * ratio, to: pitch * ratio * 0.995, steps: [[0.003, volume * part], [lasts * 0.25, volume * part * 0.35], [lasts / ratio ** 0.4, 0]] })
  }
  /** A thud you feel more than you hear. */
  const thud = (at: number, pitch: number, volume: number, lasts: number) => {
    wave({ at, from: pitch, to: Math.max(28, pitch / 4), steps: [[0.004, volume], [lasts * 0.4, volume * 0.6], [lasts, 0]], rough: true })
    noise({ at, filter: 'lowpass', from: 1400, to: 160, steps: [[0.003, volume * 0.8], [lasts * 0.5, 0]] })
  }
  return { audio, master, wave, noise, steel, thud }
}

const BLAST = CUES.over - CUES.thrown
const SLIDE = CUES.stop - CUES.land
/** The time between two of his steps when he runs: see `running` in opening.ts. */
export const STEP = Math.PI / 25

export const SOUNDS: readonly Sound[] = [
  {
    name: 'steps', at: 0.02,
    play({ thud, noise, wave }, at) {
      // Something very heavy comes nearer.
      STOMPS.forEach((step, n) => {
        const near = 0.7 + n * 0.15
        thud(at + step - 0.02, 78, near, 0.32)
        noise({ at: at + step, filter: 'lowpass', from: 600, to: 90, steps: [[0.01, 0.55 * near], [0.3, 0]] })
      })
      wave({ at, type: 'sawtooth', from: 38, to: 44, steps: [[0.15, 0.13], [CUES.angry - 0.1, 0.18], [CUES.angry, 0]], rough: true })
      // Its small, friendly voice, while it still has its friendly face.
      wave({ at: at + 0.68, type: 'square', from: 620, to: 930, steps: [[0.004, 0.07], [0.05, 0.05], [0.07, 0]] })
      wave({ at: at + 0.77, type: 'square', from: 930, to: 740, steps: [[0.004, 0.07], [0.05, 0.05], [0.08, 0]] })
    },
  },
  {
    name: 'roar', at: CUES.angry,
    play({ wave, noise }, at) {
      const roar = (volume: number) => [[0.03, volume], [0.4, volume * 0.75], [0.8, 0]] as const
      wave({ at, type: 'sawtooth', from: 165, to: 52, steps: roar(0.4), rough: true })
      wave({ at, type: 'sawtooth', from: 117, to: 39, steps: roar(0.32), rough: true })
      noise({ at, from: 900, to: 260, q: 1.1, steps: roar(0.7), flutter: 31 })
      // The clay cracks.
      for (let n = 0; n < 9; n++) noise({ at: at + n * 0.034, filter: 'highpass', from: 1900 + ((n * 7) % 5) * 520, steps: [[0.002, 0.34], [0.022, 0]] })
    },
  },
  {
    name: 'charge', at: CUES.angry + 0.2,
    play({ wave, noise }, at) {
      const until = CUES.fire - CUES.angry - 0.22
      // Its mouth fills up.
      wave({ at, type: 'sawtooth', from: 46, to: 62, steps: [[0.15, 0.2], [until - 0.1, 0.26], [until, 0]], rough: true })
      wave({ at, type: 'sawtooth', from: 80, to: 1250, steps: [[0.3, 0.05], [until - 0.1, 0.17], [until, 0]] })
      wave({ at, from: 160, to: 2500, steps: [[0.3, 0.04], [until - 0.1, 0.16], [until, 0]] })
      noise({ at, from: 500, to: 6000, q: 2, steps: [[0.4, 0.08], [until - 0.1, 0.3], [until, 0]] })
      // The ones and zeros, faster and faster.
      for (let n = 0, after = 0.05; after < until - 0.05; n++, after += 0.1 - 0.065 * (after / until))
        wave({ at: at + after, type: 'square', from: n % 3 ? 740 + (n % 4) * 185 : 1480, steps: [[0.004, 0.06], [0.03, 0]] })
    },
  },
  {
    name: 'shot', at: CUES.fire,
    play({ wave, noise, thud }, at) {
      thud(at, 190, 1, 0.9)
      wave({ at, type: 'sawtooth', from: 1900, to: 70, glide: 0.4, steps: [[0.004, 0.42], [0.45, 0]], rough: true })
      noise({ at, filter: 'lowpass', from: 9000, to: 260, steps: [[0.004, 0.95], [0.3, 0.5], [1.1, 0]] })
    },
  },
  {
    name: 'beam', at: CUES.thrown,
    play({ wave, noise }, at) {
      const power = [[0.08, 1], [BLAST - 0.35, 0.85], [BLAST, 0]] as const
      const times = (volume: number) => power.map(([after, value]) => [after, value * volume] as const)
      noise({ at, filter: 'lowpass', from: 1500, to: 700, steps: times(0.5), flutter: 21 })
      noise({ at, from: 2600, to: 1700, q: 1.4, steps: times(0.2), flutter: 13 })
      wave({ at, type: 'sawtooth', from: 74, to: 48, steps: times(0.24), rough: true })
      wave({ at, type: 'sawtooth', from: 75.5, to: 48.7, steps: times(0.18), rough: true })
    },
  },
  {
    name: 'damage', at: CUES.thrown + 0.01,
    play({ wave, noise }, at) {
      // The hit of an old game: a square tone that falls, twice.
      wave({ at, type: 'square', from: 620, to: 90, steps: [[0.003, 0.34], [0.13, 0.2], [0.17, 0]] })
      wave({ at: at + 0.07, type: 'square', from: 410, to: 60, steps: [[0.003, 0.26], [0.16, 0]] })
      noise({ at, from: 1500, to: 300, q: 0.7, steps: [[0.002, 0.8], [0.12, 0]] })
    },
  },
  {
    name: 'landing', at: CUES.land,
    play({ steel, thud }, at) {
      thud(at, 150, 0.95, 0.4)
      // The beam meets the sword.
      steel(at + 0.07, 910, 0.27, 1.1)
      steel(at + 0.085, 1370, 0.14, 0.7)
    },
  },
  {
    name: 'skid', at: CUES.land + 0.04,
    play({ noise, wave }, at) {
      const lasts = SLIDE - 0.1
      // His shoes scrape over the ground, lower as he slows down.
      noise({ at, from: 2700, to: 480, q: 1.1, steps: [[0.05, 0.62], [lasts * 0.55, 0.42], [lasts, 0]], flutter: 34 })
      noise({ at, filter: 'lowpass', from: 420, to: 110, steps: [[0.05, 0.6], [lasts * 0.6, 0.4], [lasts, 0]] })
      // Sparks and small stones, fewer and fewer.
      for (let n = 0, after = 0.03; after < lasts - 0.15; n++, after += 0.022 + 0.075 * (after / lasts) + ((n * 7) % 5) * 0.006)
        noise({ at: at + after, filter: 'highpass', from: 3200 + ((n * 37) % 11) * 380, steps: [[0.002, 0.3 * (1 - (after / lasts) * 0.7)], [0.02, 0]] })
      // The blade trembles under the beam.
      for (let after = 0.25; after < CUES.over - CUES.land - 0.2; after += 0.21) wave({ at: at + after, from: 1830 + after * 160, steps: [[0.004, 0.05], [0.16, 0]] })
    },
  },
  {
    name: 'shield breaks', at: CUES.over - 0.06,
    play({ wave, noise }, at) {
      noise({ at, filter: 'highpass', from: 4200, steps: [[0.003, 0.32], [0.3, 0]] })
      for (let n = 0; n < 11; n++) wave({ at: at + n * 0.033, type: 'triangle', from: 1500 + ((n * 5) % 11) * 310, steps: [[0.003, 0.13 * (1 - n / 14)], [0.22, 0]] })
      // The beam runs out of power.
      wave({ at, type: 'sawtooth', from: 420, to: 38, steps: [[0.01, 0.2], [0.55, 0]] })
    },
  },
  {
    name: 'heart', at: CUES.face,
    play({ thud }, at) {
      thud(at + 0.02, 74, 0.72, 0.2)
      thud(at + 0.17, 62, 0.5, 0.2)
    },
  },
  {
    name: 'eyes open', at: CUES.wake,
    play({ wave, noise, steel }, at) {
      // Light runs along the blade.
      steel(at + 0.03, 1960, 0.16, 0.85)
      noise({ at, from: 2200, to: 9500, q: 3.5, steps: [[0.22, 0.5], [0.4, 0]] })
      wave({ at: at + 0.02, from: 2100, to: 4300, glide: 0.35, steps: [[0.05, 0.08], [0.5, 0]] })
      wave({ at, type: 'sawtooth', from: 55, to: 110, steps: [[0.3, 0.2], [0.55, 0]], rough: true })
    },
  },
  {
    name: 'swing', at: CUES.back + 0.03,
    play: ({ noise }, at) => noise({ at, from: 700, to: 2600, q: 1.5, steps: [[0.09, 0.75], [0.22, 0]] }),
  },
  {
    name: 'leap', at: CUES.go,
    play({ thud, noise, wave }, at) {
      thud(at, 170, 1, 0.5)
      noise({ at: at + 0.02, from: 2400, to: 420, q: 1, steps: [[0.06, 0.6], [CUES.meet - CUES.go, 0]] })
      wave({ at, type: 'square', from: 130, to: 520, glide: 0.18, steps: [[0.01, 0.12], [0.2, 0]] })
      // Quick feet, further and further away.
      for (let n = 1; n * STEP < CUES.meet - CUES.go - 0.05; n++) {
        const left = 1 - (n * STEP) / (CUES.meet - CUES.go) * 0.75
        noise({ at: at + n * STEP, filter: 'lowpass', from: 1100, to: 200, steps: [[0.003, 0.8 * left], [0.06, 0]] })
        wave({ at: at + n * STEP, from: 120, to: 50, steps: [[0.003, 0.5 * left], [0.06, 0]] })
      }
    },
  },
  {
    name: 'growl', at: CUES.meet + 0.02,
    play({ wave, noise }, at) {
      // It has seen him.
      wave({ at, type: 'sawtooth', from: 58, to: 96, steps: [[0.05, 0.34], [0.36, 0.34], [0.42, 0]], rough: true })
      noise({ at, from: 320, to: 620, q: 1.2, steps: [[0.05, 0.5], [0.36, 0.45], [0.42, 0]], flutter: 27 })
      // He comes closer.
      noise({ at: at + 0.1, from: 500, to: 5200, q: 1.3, steps: [[0.26, 0.7], [0.36, 0]] })
    },
  },
  {
    name: 'cut', at: CUES.cut,
    play({ steel, noise, thud, wave }, at) {
      noise({ at, filter: 'highpass', from: 2600, to: 7000, steps: [[0.002, 0.95], [0.1, 0.35], [0.26, 0]] })
      steel(at, 1240, 0.34, 1.2)
      steel(at + 0.012, 2090, 0.16, 0.8)
      thud(at, 130, 0.7, 0.25)
      wave({ at, from: 5200, to: 900, glide: 0.1, steps: [[0.002, 0.22], [0.14, 0]] })
    },
  },
  {
    name: 'upper half comes off', at: CUES.off - 0.16,
    play({ noise, wave }, at) {
      // The clay grinds over itself, then the fire inside crackles.
      wave({ at, type: 'sawtooth', from: 190, to: 74, steps: [[0.05, 0.22], [0.3, 0.16], [0.44, 0]], rough: true })
      wave({ at: at + 0.05, type: 'sawtooth', from: 283, to: 118, steps: [[0.05, 0.14], [0.36, 0]], rough: true })
      for (let n = 0; n < 12; n++) noise({ at: at + 0.06 + n * 0.042 + ((n * 5) % 4) * 0.008, filter: 'highpass', from: 2500 + ((n * 7) % 5) * 700, steps: [[0.002, 0.42], [0.018, 0]] })
      // Its voice winds down.
      wave({ at: at + 0.12, type: 'square', from: 700, to: 60, steps: [[0.02, 0.1], [0.5, 0]] })
    },
  },
  {
    name: 'his eyes', at: CUES.eyes,
    play({ wave, thud, noise }, at) {
      const lasts = CUES.burst - CUES.eyes
      // Quiet: his heart, a low tone, and the half that whirls away.
      wave({ at, from: 58, to: 82, steps: [[0.1, 0.07], [lasts - 0.12, 0.13], [lasts - 0.04, 0]] })
      for (const after of [0.06, 0.24, 0.72, 0.9]) thud(at + after, 70, after % 0.66 < 0.1 ? 0.55 : 0.38, 0.17)
      for (let n = 0; n < 7; n++) noise({ at: at + 0.12 + n * 0.15, from: 520 + n * 60, to: 900 + n * 80, q: 2.4, steps: [[0.05, 0.34 - n * 0.03], [0.13, 0]] })
      // Faster and faster: it is about to go.
      for (let after = 0.45, gap = 0.17; after < lasts - 0.06; after += gap, gap = Math.max(0.04, gap * 0.8)) wave({ at: at + after, type: 'square', from: 1320, steps: [[0.003, 0.08], [0.026, 0]] })
    },
  },
  {
    name: 'explosion', at: CUES.burst,
    play({ thud, noise, wave }, at) {
      const lasts = CUES.end - CUES.burst
      thud(at, 160, 1.1, lasts)
      thud(at + 0.09, 95, 0.9, lasts - 0.1)
      noise({ at, filter: 'lowpass', from: 7500, to: 180, steps: [[0.004, 1.1], [0.22, 0.75], [lasts, 0]], flutter: 19 })
      wave({ at, type: 'square', from: 260, to: 34, steps: [[0.004, 0.28], [0.4, 0]] })
      for (let n = 0; n < 14; n++) noise({ at: at + 0.12 + n * 0.038, filter: 'highpass', from: 2000 + ((n * 11) % 7) * 420, steps: [[0.002, 0.26 * (1 - n / 16)], [0.03, 0]] })
    },
  },
]

/** The wall of blocks falls apart: quick, small steps down. */
export function playWipe({ wave, noise }: Desk, at: number) {
  for (let n = 0; n < 9; n++) wave({ at: at + (n * WIPE_LASTS) / 9, type: 'square', from: 940 * 0.84 ** n, steps: [[0.003, 0.13], [0.035, 0]] })
  noise({ at, from: 3800, to: 500, steps: [[0.02, 0.3], [WIPE_LASTS + 0.05, 0]] })
}

const KEY = 'opening-sound'
/** Somebody who turned the sound off doesn't get it again. */
export function wantsSound(): boolean {
  try {
    return localStorage.getItem(KEY) !== 'off'
  } catch {
    return true
  }
}
export function rememberSound(on: boolean) {
  try {
    localStorage.setItem(KEY, on ? 'on' : 'off')
  } catch {
    /* storage blocked: the choice lasts until the page closes */
  }
}

/**
 * Plays the sounds along with the film. Browsers keep a page silent until the visitor has clicked on something, so it
 * may start `blocked`; `start` has to be called from a click then.
 */
export function createSoundtrack(changed: (audible: boolean) => void) {
  const audio = new AudioContext()
  let desk = createDesk(audio)
  let next = 0
  let muted = !wantsSound()
  const tell = () => changed(audio.state === 'running' && !muted)
  audio.addEventListener('statechange', tell)
  tell()

  /** Everything that is sounding stops; the next sound comes from a new desk. */
  function hush() {
    const old = desk.master
    old.gain.cancelScheduledValues(audio.currentTime)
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
    /** The film starts again. */
    rewind() {
      hush()
      next = 0
    },
    /** Called for every frame: starts what is due now or just after it. */
    follow(time: number) {
      while (next < SOUNDS.length && SOUNDS[next]!.at <= time + 0.05) {
        const sound = SOUNDS[next++]!
        // One that should have started long ago is left out.
        if (audio.state === 'running' && !muted && sound.at > time - 0.15) sound.play(desk, audio.currentTime + Math.max(0.005, sound.at - time))
      }
    },
    /** The film is hidden with its tab, and so is its sound. */
    hidden(away: boolean) {
      if (away) void audio.suspend()
      else if (!muted) void audio.resume()
    },
    finish() {
      audio.removeEventListener('statechange', tell)
      if (audio.state !== 'running' || muted) return void audio.close()
      hush()
      playWipe(desk, audio.currentTime + 0.01)
      setTimeout(() => void audio.close(), 900)
    },
  }
}
