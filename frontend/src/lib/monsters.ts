import { BUG } from './bugFight'
import { key } from './i18n'
import { PALETTE, rows } from './sprites'

/** The bosses of the class fights, looking left at the character. `hover`: how far it floats above the ground. */
export type Monster = { label: string; frames: [string[], string[]]; hover: number; swap: Record<string, string>; crumbs: [string, string] }

/** The second frame when only the last rows (legs, flames) differ. */
const withEnd = (art: string[], end: string) => [...art.slice(0, -rows(end).length), ...rows(end)]
const withStart = (art: string[], start: string) => [...rows(start), ...art.slice(rows(start).length)]

const slime = rows(`
  .....KKKKKK.....
  ...KKLLLLLLKK...
  ..KLLWWLLLLLLK..
  .KLLWWLLLLLLLLK.
  .KLLLLLLLLLLLLK.
  KLLKKLLLKKLLLLLK
  KLLKWLLLKWLLLLLK
  KLLKKLLLKKLLLLVK
  KLLLLLLLLLLLLVVK
  KLLLLKKKLLLLVVVK
  KVVLLLLLLLVVVVVK
  .KKKKKKKKKKKKKK.
`)
const slimeFlat = rows(`
  ................
  ................
  .....KKKKKK.....
  ...KKLWWLLLKK...
  ..KLLWWLLLLLLK..
  .KLLLLLLLLLLLLK.
  KLLKKLLLKKLLLLLK
  KLLKWLLLKWLLLLVK
  KLLKKLLLKKLLLVVK
  KLLLLKKKLLLLVVVK
  KVVLLLLLLVVVVVVK
  .KKKKKKKKKKKKKK.
`)
const mosquito = rows(`
  .......KKK..KKK...
  ......KIIIKKIIIK..
  ......KIIIKIIIK...
  .......KIIKIIK....
  ....KKKKKKKKKKK...
  ...KRRKGGKGGKGGK..
  ...KWRRGGKGGKGGAK.
  .KKKRRKAAKAAKAAK..
  K...KKKKKKKKKKK...
  .....K..K..K......
  ....K..K..K.......
`)
const spider = rows(`
  ..KK............KK..
  .K..K..KKKKKK..K..K.
  K...KKKPPPPPPKKK...K
  K..K.KPFFPPPPOK.K..K
  ..K.KPFFPPPPPOOK.K..
  .K.KKPPRRPPRRPOKK.K.
  .K.KPPPRWPPRWPOOK.K.
  K.KKPPPPPRRPPPOOKK.K
  K.K.KPPPPPPPPOOK.K.K
  ..K.KKPWKPPKWOKK.K..
  .K...KKWKKKKWKK...K.
  .K..K..........K..K.
  K...K..........K...K
`)
/** Black legs would get lost on a dark page. */
const purpleLegs = (art: string[]) => art.map((line, y) => line.replace(/K/g, (key, x: number) => (x < 4 || x > 15 || y > 10 ? 'O' : key)))
const ghost = rows(`
  .....KKKKKK.....
  ...KKWWWWWWKK...
  ..KWWWWWWWWWWK..
  .KWWWWWWWWWWWBK.
  .KWKKKWWKKKWWBK.
  KWWKRKWWKRKWWBZK
  KWWKKKWWKKKWWBZK
  KWWWWWWWWWWWWBZK
  KWWWWKKKKWWWWBZK
  KWWWKMMMMKWWBBZK
  KWWWKMRRMKWWBZZK
  KWWWWKKKKWWWBZFK
  KWWWWWWWWWWBZZFK
  KWWBWWWBWWBZZFFK
  KWBKBWBKBBKZZKFK
  .KK.KKK.KK.KK.K.
`)
const dragon = rows(`
  ...K..K....................
  ..KGKKGK.........KKKK......
  ..KGRRRKK......KKMRRMKK....
  .KRRRRRRRK....KMRRMRRRMK...
  KRRGKRRRRRK..KMRRMRRMRRMK..
  KRRKKRRRRRRKKMRRMRRMRRMMMK.
  KWRRRRRRRRRKKMRMRRMRRMKKMK.
  KKWKWKRRRRRRKKRRMKKMRK..K..
  .KMMMRRKRRRRRKKKK..KK......
  ..KKKKKKRRRRRRRRKK.........
  ......KGGRRRRRRRRRK......K.
  .....KGGYRRRRRRRRRRK....KGK
  .....KGYYYRRRRRRRRRRK...KRK
  .....KGGYYRRRRRRRRRMK..KRRK
  ......KGGYRRMRRRRRRMMKKRRK.
  ......KRKKRMKKRRRMRRMRRRK..
  .....KRRK.KK.KRRKKMMRRKK...
  .....KGGK....KGGK.KKKK.....
  .....KKKK....KKKK..........
`)
const golem = rows(`
  .......KKKKKKKKK......
  ......K333333331K.....
  .....K33333333311K....
  .....K3KKK33KKK31K....
  .....K3KLK33KLK31K....
  .....K33333333311K....
  .....K11K3K3K3K11K....
  .KKKKKKKKKKKKKKKKKKK..
  K3331K3333333331K1112K
  K3311K333LK33311K1122K
  K3311K3333LK3311K1122K
  K1111K333LK33111K1222K
  .K31KK33333311112K12K.
  .K31K.K111111122K.K2K.
  K3331KK3311K1122KK112K
  K3131KK331KKK112KK122K
  K1K1KK.K31K.K12K.K2K2K
  .K.K..K331KKK1122KK.K.
  ......KKKKK.KKKKKK....
`)
const skull = rows(`
  .......K.....K......
  ..K...KGK...KGK..K..
  .KGK.KGGK..KGGK.KGK.
  .KGGKGYGGKKGYGGKGGK.
  .KGYGGYYGGGYYGGGYGK.
  ..KGYKKKKKKKKKKYGK..
  .KGYKBBBBBBBBBZKYGK.
  KGYKBBBBBBBBBBZZKYGK
  KGYKBKKKBBKKKBZZKYGK
  .KGKBKRKBBKRKBZZKGK.
  .KGKBKKKBBKKKBZZKGK.
  ..KKBBBBKKBBBBZZKK..
  ...KBBBBKKBBBZZK....
  ....KBBBBBBBBZK.....
  ....KWKWKWKWKZK.....
  ....KKKKKKKKKKK.....
  ....KBWKWKWKWZK.....
  .....KBBBBBBZK......
  ......KKKKKKK.......
`)

// The bodies below are drawn in 'a' (light), 'b' (its colour) and 'c' (shade), so every look can have its own colours.
const snake = rows(`
  ....KKKKK...........
  ...KabbbbK..........
  ..KabWKbbbK.........
  ..KbbKKbbbK.........
  RRKbbbbbbbK.........
  ..KKKbbbbcK.....KK..
  ....KabbcK.....KbcK.
  ...KKabbcKKKK..KbcK.
  ..KaabbbcabbbKKbbcK.
  .KabbbbbbbbbbbbbcK..
  .KbbcKKKKKKKKKKKKKK.
  KabbbbbbbbbbbbbbbbcK
  KbbbcbbbcbbbcbbbcbcK
  .KccccccccccccccccK.
  ..KKKKKKKKKKKKKKKK..
`)
const octopus = rows(`
  .....KKKKKKKK.....
  ...KKaabbbbbbKK...
  ..KaabbbbbbbbbcK..
  ..KabbbbbbbbbbcK..
  .KabKKKbbKKKbbbcK.
  .KbbKWKbbKWKbbbcK.
  .KbbKKKbbKKKbbbcK.
  .KbbbbbbbbbbbbccK.
  ..KbbbKKKKbbbccK..
  ..KKbbbbbbbbccKK..
  .KbKKbKbbKbcKKbcK.
  KbcK.KbKKbKbcK.KbcK
  KbK.KbcK.KbcKKK.KbK
  .KK.KbK..KbcKbcKKK.
  .....KK...KKK.KK...
`)
const bat = rows(`
  ........K....K........
  .KK....KbK..KbK....KK.
  KbbKK..KbbKKbbK..KKbcK
  KabbbKKKbbbbbbKKKbbbcK
  .KabbbbKbbbbbbKbbbbcK.
  .KabbbbKRKbbRKKbbbbcK.
  .KbbbbbKKKbbKKKbbbbcK.
  ..KbKKbbbbbbbbbbKKcK..
  ..KK..KbWKKKKWbcK.KK..
  .......KbKWWKbcK......
  ........KbbbbcK.......
  .........KKKKK........
`)
const batDown = [...bat.slice(0, 1), ...rows(`
  .......KbK..KbK.......
  .......KbbKKbbK.......
  ..KKKKKKbbbbbbKKKKKK..
  .KabbbbKbbbbbbKbbbbcK.
  KabbbbbKRKbbRKKbbbbbcK
  KabbbbbKKKbbKKKbbbbbcK
  KbbKbbbbbbbbbbbbbbKbcK
  KbK.KKKbWKKKKWbcKK.KcK
`), ...bat.slice(9)]
const mushroom = rows(`
  .....KKKKKKKK.....
  ...KKabbbbWWbKK...
  ..KaabbWbbWWbbcK..
  .KabbbWWWbbbbbbcK.
  KabWbbbWbbbbbWbccK
  KbbbbbbbbbWbbbbccK
  KKbbbbbbbbbbbbccKK
  .KKKKKKKKKKKKKKKK.
  ...KBBBBBBBBBZK...
  ...KBKKBBKKBBZK...
  ...KBKKBBKKBBZK...
  ...KBBBBBBBBZZK...
  ...KBKWKWKBBZZK...
  ..KKBBBBBBBZZZKK..
  .KTTKKKKKKKKKTTTK.
  ..KKK.......KKKK..
`)
const crab = rows(`
  .KKK............KKK.
  KabbK..KK..KK..KabbK
  KbKbK.KWK..KWK.KbKbK
  KbK.K.KKK..KKK.K.KbK
  KbbK...KK..KK...KbbK
  .KbKKKKKKKKKKKKKKbK.
  ..KbabbbbbbbbbbcbK..
  ...KabbbbbbbbbbcK...
  ..KabbKKbbbbKKbbcK..
  ..KbbbbKKKKKKbbbcK..
  ..KbbbbbbbbbbbbccK..
  .KKKccccccccccccKKK.
  KbK.KKKKKKKKKKKK.KbK
  KK.KbK.KbKKbK.KbK.KK
  ...KK..KK..KK..KK...
`)
const monitor = rows(`
  ..KKKKKKKKKKKKKKKK..
  .K1111111111111112K.
  .K1KKKKKKKKKKKKKK2K.
  .K1KbbbbbbbbbbbbK2K.
  .K1KbWWbbbWWbbabK2K.
  .K1KbWWbbbWWbaabK2K.
  .K1KbbbbbbbbbbbbK2K.
  .K1KbbbWWWWbbbbbK2K.
  .K1KbbWbbbbWbbbcK2K.
  .K1KbbbbbbbbbbccK2K.
  .K1KKKKKKKKKKKKKK2K.
  .K1222222222222R22K.
  ..KKKKKKKKKKKKKKKK..
  .......K1222K.......
  ....KKKK1222KKKK....
  ....K1111111122K....
  ....KKKKKKKKKKKK....
`)
const cactus = rows(`
  .......KKKK.......
  ......KabbcK......
  .KK..KabbbbcK.....
  KabK.KaKbbKcK..KK.
  KabK.KbbbbbcK.KabK
  KabK.KKKbKKKK.KabK
  KabK.KWRbWRcK.KbcK
  KabbKKbbbbbcK.KbcK
  .KabbbbbKbbcKKbbcK
  ..KKKbbKWKbcbbbcK.
  ....KabbKbbcKKKK..
  ....KabKbbbcK.....
  ....KabbbbKcK.....
  ..KKKKKKKKKKKKK...
  ..KTXXXXXXXXXTK...
  ...KTXXXXXXXTK....
  ....KKKKKKKKK.....
`)
const eye = rows(`
  .....KKKKKKKK.....
  ...KKBBBBBBBBKK...
  ..KBBBBBBBBBBBZK..
  .KBBKKKKKBBBRBBZK.
  .KBKabbbbKBBBRBZK.
  KBKabKKbbcKBBBRBZK
  KBKbKKKKbcKBBBBBZK
  KBKbKKWKbcKBBBBBZK
  KBKbbKKbbcKBBBRBZK
  .KBKbbbbcKBBBRBZK.
  .KBBKKKKKBBBBBBZK.
  ..KBBBBBBBBBBBZK..
  ...KKZZZZZZZZKK...
  .....KKKKKKKK.....
`)
const snail = rows(`
  .K..K.................
  KWKKWK....KKKKKKK.....
  .KK.KK..KKaabbbbcKK...
  ..K.K..KaabbbbbbbbcK..
  .KKKKK.KabbKKKKKbbcK..
  KBBBBBKabbKabbbcKbbcK.
  KKBKBBKabKabKKbbcKbcK.
  KBBBBBKabKabKbKbcKbcK.
  KBWWWBKabKabbbKbcKbcK.
  KBBBBZKabbKKKKbbKbbcK.
  .KBBBBBKabbbbbbbbbcK..
  .KBBBBBBKKbbbbbbccKK..
  ..KBBBBBBBKKKKKKKBBZK.
  ...KZZZZZZZZZZZZZZZZZK
  ....KKKKKKKKKKKKKKKKK.
`)
const jelly = rows(`
  .....KKKKKK.....
  ...KKaaabbbKK...
  ..KaaWabbbbbcK..
  .KaaWabbbbbbbcK.
  .KabbbbbbbbbbcK.
  KabbKKbbbKKbbbcK
  KabbKKbbbKKbbbcK
  KbbbbbKKKbbbbccK
  KcbbbbbbbbbbccK.
  .KKKKKKKKKKKKKK.
  ..KbK.KbK.KbcK..
  ..KbK.KbcK.KbK..
  .KbK...KbK.KbcK.
  .KbK..KbK...KbK.
  ..K....K.....K..
`)
const mummy = rows(`
  ....KKKKKKKK....
  ...KWWBBBBBBK...
  ..KWBBBBBKKBZK..
  ..KKKKKKKKKKKK..
  ..KbKKKKbKKKKK..
  ..KKWRKKWRKKBK..
  ..KBBKKKKKBBZK..
  ..KWWBBBBKKBZK..
  ...KKBBBBBBKKK..
  KKKKWWBBKKBBZK..
  KBBBBKKBBBBBBZK.
  KKKKKWWBBBBKKZK.
  ...KKKBBKKBBBZK.
  ...KWWBBBBBBZK..
  ...KBBKKKKBBZK..
  ...KWBK..KBBZK..
  ..KBBBK.KBBBZK..
  ..KKKKK.KKKKKK..
`)
const worm = rows(`
  ...KKKK...............
  ..KabbbK......KKKK....
  .KabbbbbK....KabbcK...
  .KKWbKWbK...KabbbbcK..
  .KKKbKKbK..KabbbbbcK..
  .KbbbbbbK..KabbKKbbcK.
  .KbKKKbbcK.KabcK.KbbcK
  ..KbbbbbcKKabbcK.KabcK
  ...KabbbbbbbbcK..KabcK
  ....KabbbbbbcK...KbbcK
  .....KKccccKK...KKbccK
  .......KKKK....KKKKKK.
`)
const pumpkin = rows(`
  .........KKK......
  .......KKLVK......
  ...KKKKKLVKKKKK...
  ..KabbKbbbKbbbcK..
  .KabbKabbbbKbbbcK.
  KabbKabbbbbbKbbbcK
  KabKKKbbbbKKKbbbcK
  KabKYKKbbKKYKbbbcK
  KabKKKKbbKKKKbbbcK
  KabbKbbKKbbbKbbbcK
  KabKKbbbbbbbKKbbcK
  KabKYKYKYKYKYKbbcK
  .KabKYKYKYKYKbbcK.
  .KbbbKKKKKKKbbccK.
  ..KKccKcccKccccK..
  ....KKKKKKKKKKK...
`)
const fish = rows(`
  ..........KK........
  ........KKbcK.....KK
  .....KKKKbbcKK...KbK
  ...KKaaabbbbbcKKKbcK
  ..KaaWWKbbbbbbbKbbcK
  .KabbWKKbbbcbbbbbbK.
  KKbbbKKbbbcbbbcbbcK.
  KWKWKbbbcbbbcbbbbbcK
  KKWKWKKbbbbbbbbcKbcK
  .KKKKKbbcbbbccKK.KbK
  ..KccbbbbbccKK....KK
  ...KKKKccKKK........
  .....KKKK...........
`)
const rat = rows(`
  .KKK....KKK...........
  KabbK..KabbK..........
  KaRRKKKKaRRK..........
  .KbbbbbbbbK...........
  .KWKbbWKbbbKKKKKK.....
  .KKKbbKKbbabbbbbbKK...
  KRKbbbbbbbbbbbbbbbcK..
  KKKKKbbbbbbbbbbbbbbcK.
  ..KWWKbbbbbbbbbbbbbcKK
  ...KKKbbbbbbbbbbbbbcKRK
  .....KbbbbbbbbbbbbccKRK
  .....KccKKKKKKKKKccKKRK
  .....KRRK......KRRKKRK
  .....KKKK......KKKK.K.
`)
const chest = rows(`
  ....KKKKKKKKKKKKKK..
  ..KKaabbbbGGbbbbbbKK
  .KaabbbbbbGGbbbbbbcK
  .KabbbbbbbGGbbbbbbcK
  .KGGGGGGGGGGGGGGGGAK
  .KKWKWKKWKWKKWKWKKKK
  ..KKKKKKKKKKKKKKKKK.
  KRRKYKKKKKKKKYKKKKK.
  KRRRRKKKKKKKKKKKKKK.
  .KRRRRKWKKWKWKKWKWKK
  .KKRRKGGGGGGGGGGGGAK
  .KabbKKbbGKKGbbbbbcK
  .KabbbbbbGKKGbbbbbcK
  .KabbbbbbbGGbbbbbbcK
  .KGGGGGGGGGGGGGGGGAK
  .KKKKKKKKKKKKKKKKKK.
`)
const cloud = rows(`
  .......KKKKKK.......
  .....KKaaaabbKK.....
  ..KKKaaaabbbbbbKKK..
  .KaaaaabbbbbbbbbbcK.
  KaabbbbbbbbbbbbbbbcK
  KabbKKbbbbbKKbbbbbcK
  KabbbKKbbbKKbbbbbbcK
  KbbbKWKbbbKWKbbbbccK
  KbbbbbbKKKbbbbbbbccK
  .KcbbbKRRRKbbbbcccK.
  ..KKcccKKKccccccKK..
  ....KKKKKKKKKKKK....
  .....KGK...KGK......
  ....KGK...KGGK......
  .....KGK...KGK......
  .....KK....KK.......
`)
const cup = rows(`
  ....1.....1.......
  .....1.....1......
  ....1.....1.......
  ..................
  .KKKKKKKKKKKKKK...
  KTTTTTTTTTTTTTTK..
  KaKKKKKKKKKKKKcKK.
  KabbbbbbbbbbbbcKbK
  KabKKbbbbKKbbbcKKbK
  KabbKKbbKKbbbbcK.KbK
  KabbKWKbKWKbbbcK.KbK
  KabbbbbbbbbbbbcKKbK
  KabbbKKKKKbbbccKbK.
  .KabKWKWKWKbbcKKK..
  .KabbbbbbbbbccK....
  ..KccccccccccK.....
  ...KKKKKKKKKK......
`)
const scorpion = rows(`
  ............KKKK....
  ...........KabbbK...
  ..........KRKKbbbK..
  ..........KRK.KabcK.
  ...........K...KbcK.
  .KKK...........KbcK.
  KabcK.KKKKKKKKKKbcK.
  KbKbKKabbbbbbbbbbcK.
  KK.KbKKWKbWKbbcbbcK.
  KKKbcKKKKbKKbbcbccK.
  KabcKKbbbbbbbbcccK..
  .KKK.KKcccccccKKK...
  ....KbK.KbKKbK.KbK..
  ...KbK.KbK..KbK.KbK.
  ...KK..KK....KK..KK.
`)

/** Light, middle, shade. */
const COLORS = {
  red: ['#ff9c8a', '#e5484d', '#8c1f2b'], green: ['#b5f5cd', '#5fd38d', '#25855a'], violet: ['#e4d8ff', '#a45cf5', '#5a1aa8'],
  blue: ['#c4e8ff', '#4db5ff', '#1c6be8'], gold: ['#fff0b8', '#ffc540', '#c07a12'], pink: ['#ffd0e8', '#ff7ac0', '#b0307a'],
  teal: ['#b8fff2', '#2fc9b4', '#11776f'], orange: ['#ffd2a0', '#ff8a3c', '#a8470f'], gray: ['#ffffff', '#aab2c8', '#565d73'],
  coal: ['#9aa3ba', '#565d78', '#343a50'], lime: ['#f0ffb0', '#b6e03a', '#5f8a10'], ice: ['#ffffff', '#c4e8ff', '#6fb0e8'],
  brown: ['#e0b080', '#a8683a', '#6b3a1f'], cream: ['#ffffff', '#f2ecff', '#c9b8ea'],
} as const
type Color = keyof typeof COLORS

/** What a boss wears; its last row lies on the head. */
const HATS = {
  crown: rows(`
    K..K..K
    KKKGKKK
    KGGRGGK
    KGGGGAK
    KKKKKKK
  `),
  horns: rows(`
    KK.....KK
    KWK...KWK
    KBWK.KWBK
    .KBKKKBK.
  `),
  party: rows(`
    ...KKK...
    ..KGYGK..
    ...KOK...
    ..KCOOK..
    ..KOOCK..
    .KOCOOOK.
    .KKKKKKK.
  `),
  tophat: rows(`
    ..KKKKK..
    ..K222K..
    ..K222K..
    ..KRRRK..
    KKKKKKKKK
  `),
  bow: rows(`
    KKK.KKK
    KRRKRRK
    KRRRRMK
    KRMKMRK
    KKK.KKK
  `),
  halo: rows(`
    ..KKKKKK..
    KKGYYYYGKK
    KGKKKKKKGK
    KKGGGGGGKK
    ..KKKKKK..
    ..........
  `),
  wizard: rows(`
    ....KKK..
    ...KUUUK.
    ...KUUK..
    ..KUGUUK.
    ..KUUUUK.
    .KUUUUGUK
    KKKKKKKKK
  `),
  chef: rows(`
    .KKKKKKK.
    KWWBWWBZK
    KWWBWWBZK
    .KWWWWZK.
    .KKKKKKK.
  `),
  mohawk: rows(`
    ...K.K...
    .KKRKRKK.
    KRRRRRRRK
    .KRRRRRK.
  `),
  antenna: rows(`
    .KKK.
    KRRRK
    .KKK.
    ..K..
    ..K..
  `),
  helmet: rows(`
    ...KRK...
    ..KKRKK..
    .K3331KK.
    K3333312K
    KKKKKKKKK
  `),
} as const
type Hat = keyof typeof HATS

type Look = [label: string, color: Color, hat?: Hat]
/** `keys`: the letters of its light, middle and shade. `head`: where a hat's middle goes, from the left and the top. */
type Body = { frames: [string[], string[]]; keys?: [string, string, string]; head: [number, number]; hover?: number; looks: Look[] }

/** Breathing: everything above row `at` sinks by one. */
const breathe = (art: string[], at = Math.floor(art.length * 0.6)): [string[], string[]] => [art, ['.'.repeat(art[0]!.length), ...art.slice(0, at), ...art.slice(at + 1)]]
const mosquitoLow = withStart(mosquito, `
  ..................
  ..................
  ......KKKKKKKKKKK.
  .....KIIIIIIIIIIK.
`)
const BODIES: Body[] = [
  {
    frames: [BUG[0]!, BUG[1]!], keys: ['', '1', '2'], head: [8, 1],
    looks: [[key('Typo Beetle'), 'red'], [key('King of Typos'), 'violet', 'crown'], [key('Copy-Paste Beetle'), 'green', 'bow'], [key('Heisenbug'), 'ice', 'wizard']],
  },
  {
    frames: [slime, slimeFlat], keys: ['', 'L', 'V'], head: [8, 1],
    looks: [[key('Syntax Slime'), 'green'], [key('Spaghetti Slime'), 'orange', 'chef'], [key('Memory Leak Slime'), 'blue', 'halo'], [key('Sticky Note Slime'), 'pink', 'bow']],
  },
  {
    frames: [mosquito, mosquitoLow], keys: ['', 'G', 'A'], hover: 5, head: [5, 5],
    looks: [[key('Semicolon Mosquito'), 'gold'], [key('Notification Mosquito'), 'pink'], [key('Popup Mosquito'), 'lime', 'tophat'], [key('Spam Mosquito'), 'orange', 'party']],
  },
  {
    frames: [purpleLegs(spider), purpleLegs(withEnd(spider, `
      ..K..KKWKKKKWKK..K..
      ..K.K..........K.K..
      .K..K..........K..K.
    `))], keys: ['F', 'P', 'O'], head: [10, 1],
    looks: [[key('Loop Spider'), 'violet'], [key('Web Spider'), 'teal', 'antenna'], [key('Recursion Spider'), 'red', 'horns'], [key('Crawler Spider'), 'lime', 'helmet']],
  },
  {
    frames: [ghost, withEnd(ghost, `
      KWWWBWWWBBBZZFFK
      KBKWWBKBWZKBZFKK
      .K.KKK.KKK.KKK..
    `)], keys: ['W', 'B', 'Z'], hover: 3, head: [8, 1],
    looks: [[key('Null Ghost'), 'cream'], [key('Undefined Ghost'), 'ice', 'halo'], [key('Ghost of Deleted Files'), 'green', 'tophat'], [key('404 Ghost'), 'pink', 'bow']],
  },
  {
    frames: [dragon, withStart(dragon, `
      ...K..K....................
      ..KGKKGK...................
      ..KGRRRKK..................
      .KRRRRRRRK......KKKKKK.....
      KRRGKRRRRRK..KKKMRRMRRKK...
      KRRKKRRRRRRKKMRRMRRMRRMRKK.
      KWRRRRRRRRRKKMRMRRMRRMRRMMK
      KKWKWKRRRRRRKKRRMRRMRRMKKK.
      .KMMMRRKRRRRRKKKKKKKKKK....
    `)], keys: ['', 'R', 'M'], head: [5, 2],
    looks: [[key('Deadline Dragon'), 'red'], [key('Production Dragon'), 'coal', 'crown'], [key('Friday Deploy Dragon'), 'green', 'party'], [key('Refactor Dragon'), 'blue', 'helmet']],
  },
  {
    frames: [golem, golem.map((line) => line.replaceAll('L', 'G'))], keys: ['3', '1', '2'], head: [10, 1],
    looks: [[key('Legacy Golem'), 'gray'], [key('Monolith Golem'), 'brown', 'helmet'], [key('Firewall Golem'), 'orange', 'horns'], [key('Mainframe Golem'), 'teal', 'antenna']],
  },
  {
    frames: [skull, withStart(skull, `
      ....K......K......K.
      ...KGK....KGK....KGK
      ..KGGK.K.KGGK.K.KGGK
      .KGGYGKGKGGYGKGKGYGK
      .KGYYGGGGGYYGGGGYYGK
    `)], keys: ['Y', 'G', ''], hover: 3, head: [10, 1],
    looks: [[key('Stack Overflow Skull'), 'gold'], [key('Kernel Panic Skull'), 'blue'], [key('Segfault Skull'), 'green'], [key('Fatal Error Skull'), 'red']],
  },
  {
    frames: breathe(snake, 6), head: [6, 1],
    looks: [[key('Indentation Python'), 'green'], [key('Import Snake'), 'gold', 'tophat'], [key('Lambda Cobra'), 'violet', 'crown'], [key('Snake Case Viper'), 'orange', 'party']],
  },
  {
    frames: breathe(octopus.map((line) => line.padEnd(19, '.')), 7), head: [9, 1],
    looks: [[key('Merge Conflict Octopus'), 'pink'], [key('Multithreaded Octopus'), 'violet', 'helmet'], [key('Dependency Octopus'), 'teal', 'chef'], [key('Rebase Kraken'), 'coal', 'horns']],
  },
  {
frames: [bat, batDown], hover: 6, head: [11, 3],
    looks: [[key('Night Shift Bat'), 'violet'], [key('Dark Mode Bat'), 'coal', 'tophat'], [key('Timeout Bat'), 'red', 'party'], [key('Callback Bat'), 'teal', 'wizard']],
  },
  {
    frames: breathe(mushroom, 11), head: [9, 1],
    looks: [[key('Cache Mushroom'), 'red'], [key('Cookie Mushroom'), 'brown', 'chef'], [key('Plugin Mushroom'), 'blue', 'antenna'], [key('Placeholder Mushroom'), 'green', 'bow']],
  },
  {
    frames: breathe(crab, 9), head: [10, 6],
    looks: [[key('Borrow Checker Crab'), 'orange'], [key('Clickbait Crab'), 'red', 'tophat'], [key('Sideways Scroll Crab'), 'blue', 'party'], [key('Two Factor Crab'), 'pink', 'helmet']],
  },
  {
    frames: [monitor, monitor.map((line, y) => (y === 4 || y === 5 ? line.replaceAll('W', 'b') : line))], head: [10, 1],
    looks: [[key('Blue Screen'), 'blue'], [key('Infinite Loading Screen'), 'violet', 'antenna'], [key('Internal Server Error'), 'red', 'horns'], [key('Forced Update Screen'), 'teal', 'crown']],
  },
  {
    frames: breathe(cactus, 11), head: [9, 1],
    looks: [[key('Edge Case Cactus'), 'green'], [key('Regex Cactus'), 'teal', 'party'], [key('Prickly Client'), 'lime', 'tophat'], [key('Permission Denied Cactus'), 'pink', 'mohawk']],
  },
  {
    frames: [eye, eye.map((line, y) => (y < 3 || y > 10 ? line : line.replace(/^(\.?K)B(K[abcKW]+K)B/, '$1$2BB')))], hover: 5, head: [9, 1],
    looks: [[key('Code Review Eye'), 'green'], [key('Tracking Eye'), 'red', 'antenna'], [key('Watcher Eye'), 'violet', 'wizard'], [key('Debugger Eye'), 'gold', 'helmet']],
  },
  {
    frames: breathe(snail, 10), head: [14, 1],
    looks: [[key('Slow Query Snail'), 'brown'], [key('Slow Internet Snail'), 'blue', 'antenna'], [key('Lazy Loading Snail'), 'pink', 'party'], [key('Build Time Snail'), 'gold', 'helmet']],
  },
  {
    frames: breathe(jelly, 8), hover: 4, head: [8, 1],
    looks: [[key('Async Jellyfish'), 'pink'], [key('Promise Jellyfish'), 'blue', 'halo'], [key('Race Condition Jellyfish'), 'lime', 'helmet'], [key('Floating Point Jellyfish'), 'violet', 'bow']],
  },
  {
    frames: breathe(mummy, 12), keys: ['W', 'B', 'Z'], head: [8, 1],
    looks: [[key('Deprecated Mummy'), 'cream'], [key('Backup Mummy'), 'gray', 'crown'], [key('Comment Mummy'), 'gold', 'tophat'], [key('Zipped File Mummy'), 'red', 'mohawk']],
  },
  {
    frames: breathe(worm, 7), head: [5, 1],
    looks: [[key('Computer Worm'), 'pink'], [key('Bookmark Worm'), 'green', 'wizard'], [key('Wormhole Worm'), 'violet', 'horns'], [key('Email Worm'), 'orange', 'tophat']],
  },
  {
    frames: [pumpkin, pumpkin.map((line, y) => (y > 5 ? line.replaceAll('Y', 'G') : line))], head: [8, 3],
    looks: [[key('Off By One Pumpkin'), 'orange'], [key('Magic Number Pumpkin'), 'violet', 'wizard'], [key('Hardcoded Pumpkin'), 'green', 'helmet'], [key('Pumpkin of Midnight Bugs'), 'coal', 'horns']],
  },
  {
    frames: breathe(fish, 8), hover: 4, head: [9, 3],
    looks: [[key('Phishing Fish'), 'blue'], [key('Data Leak Piranha'), 'red', 'mohawk'], [key('Stream Fish'), 'teal', 'party'], [key('Big Data Whale'), 'gray', 'crown']],
  },
  {
    frames: breathe(rat.map((line) => line.padEnd(23, '.')), 7), head: [6, 2],
    looks: [[key('Cheese Stealing Mouse'), 'gray'], [key('Click Click Mouse'), 'ice', 'antenna'], [key('Trojan Rat'), 'brown', 'helmet'], [key('Cable Eating Rat'), 'coal', 'mohawk']],
  },
  {
    frames: breathe(chest, 11), head: [11, 1],
    looks: [[key('Free Trial Chest'), 'brown'], [key('Loot of Bad Packages'), 'violet', 'crown'], [key('Locked Account Chest'), 'coal', 'halo'], [key('Hidden Fees Chest'), 'green', 'tophat']],
  },
  {
    frames: breathe(cloud, 9), hover: 4, head: [10, 1],
    looks: [[key('Cloud Bill'), 'gray'], [key('Server Down Cloud'), 'coal', 'horns'], [key('Sync Error Cloud'), 'blue', 'antenna'], [key('Storage Full Cloud'), 'pink', 'crown']],
  },
  {
    frames: [cup.map((line) => line.padEnd(20, '.')), cup.map((line, y) => (y < 4 ? `.${line}` : line).slice(0, 20).padEnd(20, '.'))], head: [7, 4],
    looks: [[key('Cold Coffee'), 'cream'], [key('Third Coffee'), 'red'], [key('Java Cup'), 'orange'], [key('Decaf Traitor'), 'teal']],
  },
  {
    frames: breathe(scorpion, 9), head: [9, 6],
    looks: [[key('Breaking Change Scorpion'), 'red'], [key('Exception Scorpion'), 'gold', 'crown'], [key('Hotfix Scorpion'), 'orange', 'helmet'], [key('Rollback Scorpion'), 'violet', 'bow']],
  },
]

/** The same art with a hat on, and as much room above it as the hat needs. */
function wear(art: string[], [x, y]: [number, number], hat?: Hat): string[] {
  if (!hat) return art
  const lines = HATS[hat]
  const width = art[0]!.length
  const above = Math.max(0, lines.length - y)
  const grid = [...Array.from({ length: above }, () => '.'.repeat(width)), ...art].map((line) => [...line])
  const left = Math.min(width - lines[0]!.length, Math.max(0, x - Math.floor(lines[0]!.length / 2)))
  lines.forEach((line, row) => [...line].forEach((pixel, column) => pixel !== '.' && (grid[above + y - lines.length + row]![left + column] = pixel)))
  return grid.map((line) => line.join(''))
}

export const MONSTERS: Monster[] = BODIES.flatMap(({ frames, keys = ['a', 'b', 'c'], head, hover = 0, looks }) => looks.map(([label, color, hat]) => {
  const colors = COLORS[color]
  // A hat keeps its own colours, so the body's letters are changed before it is put on.
  const marks = ['a', 'b', 'c']
  const dressed = frames.map((art, n) => wear(art.map((line) => [...line].map((pixel) => {
    const at = keys.indexOf(pixel)
    return at < 0 || pixel === '.' ? pixel : marks[at]!
  }).join('')), [head[0], head[1] + (n && art[0]!.replaceAll('.', '') === '' ? 1 : 0)], hat)) as [string[], string[]]
  const tall = Math.max(...dressed.map((art) => art.length))
  return {
    label, hover,
    frames: dressed.map((art) => [...Array.from({ length: tall - art.length }, () => '.'.repeat(art[0]!.length)), ...art]) as [string[], string[]],
    swap: { a: colors[0], b: colors[1], c: colors[2], 1: PALETTE[1]!, 2: PALETTE[2]! },
    crumbs: [colors[1], colors[2]],
  }
}))
