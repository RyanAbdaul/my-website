import { BUG, SHELLS } from './bugFight'
import type { MonsterName } from './duel'
import { key } from './i18n'
import { rows } from './sprites'

/** The monsters of the class fights, looking left at the character. `hover`: how far it floats above the ground. */
export type Monster = { label: string; frames: [string[], string[]]; hover: number; swap?: Record<string, string>; crumbs: [string, string] }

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

export const MONSTER_ART: Record<MonsterName, Monster> = {
  beetle: { label: key('Typo Beetle'), frames: [BUG[0]!, BUG[1]!], hover: 0, swap: { 1: SHELLS.red[0], 2: SHELLS.red[1] }, crumbs: ['R', 'M'] },
  slime: { label: key('Syntax Slime'), frames: [slime, slimeFlat], hover: 0, crumbs: ['L', 'V'] },
  mosquito: {
    label: key('Semicolon Mosquito'), hover: 7, crumbs: ['G', 'I'],
    frames: [mosquito, withStart(mosquito, `
      ..................
      ..................
      ......KKKKKKKKKKK.
      .....KIIIIIIIIIIK.
    `)],
  },
  spider: {
    label: key('Loop Spider'), hover: 0, crumbs: ['P', 'R'],
    frames: [purpleLegs(spider), purpleLegs(withEnd(spider, `
      ..K..KKWKKKKWKK..K..
      ..K.K..........K.K..
      .K..K..........K..K.
    `))],
  },
  ghost: {
    label: key('Null Ghost'), hover: 4, crumbs: ['W', 'F'],
    frames: [ghost, withEnd(ghost, `
      KWWWBWWWBBBZZFFK
      KBKWWBKBWZKBZFKK
      .K.KKK.KKK.KKK..
    `)],
  },
  dragon: {
    label: key('Deadline Dragon'), hover: 0, crumbs: ['R', 'G'],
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
    `)],
  },
  golem: { label: key('Legacy Golem'), frames: [golem, golem.map((line) => line.replaceAll('L', 'G'))], hover: 0, crumbs: ['3', '2'] },
  skull: {
    label: key('Stack Overflow Skull'), hover: 3, crumbs: ['G', 'B'],
    frames: [skull, withStart(skull, `
      ....K......K......K.
      ...KGK....KGK....KGK
      ..KGGK.K.KGGK.K.KGGK
      .KGGYGKGKGGYGKGKGYGK
      .KGYYGGGGGYYGGGGYYGK
    `)],
  },
}
