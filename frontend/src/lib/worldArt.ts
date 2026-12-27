import { HEAD, LEGS, TORSO } from './bugFight'
import { MONSTERS } from './monsters'
import { ITEMS, PALETTE, rows, spritePaths } from './sprites'

/** What stands on the course map, and the pieces of the course ending and the treasure chest. */

/** The boy without his sword, for walking. Two frames. */
export const WALKER: string[][] = [[...HEAD, ...TORSO, ...LEGS.stand], [...HEAD, ...TORSO, ...LEGS.jump]]

const TREE = rows(`
  ....KKKK....
  ..KKVVVVKK..
  .KVLLVVVVVK.
  KVLLVVVVVVVK
  KVLVVVVVVV0K
  KVVVVVVVV00K
  KVVVVVVV000K
  .KVVVVV000K.
  ..KKKTTKKK..
  ....KXTK....
  ....KXTK....
  ...KXTTTK...
  ....KKKK....
`)
const PINE = rows(`
  .....KK.....
  ....KLVK....
  ....KVVK....
  ...KLVV0K...
  ..KLVVV00K..
  ...KVVV0K...
  ..KLVVV00K..
  .KLVVVV000K.
  ..KKVVV0KK..
  .KLVVVV000K.
  KLVVVVV0000K
  .KKKKTTKKKK.
  ....KXTK....
  ....KKKK....
`)
const ROCK = rows(`
  ...KKKKK....
  ..K33311KK..
  .K33111112K.
  K3311111122K
  K3111111222K
  K1111122222K
  .KKKKKKKKKK.
`)
const MUSHROOM = rows(`
  ...KKKK...
  .KKRRRRKK.
  .KRWWRRRK.
  KRRWWRRWWK
  KRRRRRRWWK
  KMMRRRRMMK
  .KKBBBBKK.
  ..KBBBZK..
  ..KBBZZK..
  ...KKKK...
`)
const CRYSTAL = rows(`
  ....K....
  ...KIK...
  ..KICUK..
  ..KICUK..
  .KIICUUK.
  .KICCUUK.
  .KICCUNK.
  KIICCUNNK
  KCCCUUNNK
  .KKKKKKK.
`)
const TUFT = rows(`
  .L...L..
  .L.L.VL.
  VL.V.VL.
  .VVVVVV.
`)
export const DECOR = [TREE, TUFT, ROCK, PINE, TUFT, MUSHROOM, TREE, CRYSTAL, TUFT, PINE, ROCK, TUFT]

/** A castle gate with its bars down and a lock on them. */
export const GATE = rows(`
  KKKK.KKKK.KKKK.KKKK.KKKK
  K31K.K31K.K31K.K31K.K31K
  K31KKK31KKK31KKK31KKK31K
  K3311111111111111111112K
  K3111122111112211111122K
  K3111111111111111111112K
  K3122KKKKKKKKKKKKKK2212K
  K311KEEKEEKEEKEEKEEK112K
  K311KEEKEEKEEKEEKEEK112K
  K322KKKKKKKKKKKKKKKK222K
  K311KEEKEEKKKKEEKEEK112K
  K311KEEKEKGGGGKEKEEK112K
  K322KKKKKKGKKGKKKKKK222K
  K311KEEKKGGGGGGKKEEK112K
  K311KEEKKGGKKGGKKEEK112K
  K322KKKKKAGKKGAKKKKK222K
  K311KEEKKAAAAAAKKEEK112K
  K311KEEKEKKKKKKEKEEK112K
  K322KKKKKKKKKKKKKKKK222K
  K311KEEKEEKEEKEEKEEK112K
  KKKKKKKKKKKKKKKKKKKKKKKK
`)
/** Stands where a monster was beaten. */
export const FLAG = rows(`
  .KK........
  KYGKKKK....
  KGAKLLLKKK.
  .K1KLLLLLLK
  .K1KLLLWLLK
  .K1KLWWLLVK
  .K1KLLWLLVK
  .K1KVVVLLVK
  .K1KKKKVVVK
  .K1K...KKK.
  .K1K.......
  .K1K.......
  .K2K.......
  KK2KK......
  K222K......
  KKKKK......
`)
const HILT = rows(`
  .........KKKK.........
  ........KGYGAK........
  .........KXTK.........
  .........KXTK.........
  .....KKKKKXTKKKKK.....
  .....KGGGYGGGGGAK.....
  .....KKKKKKKKKKKK.....
  ........KICUK.........
  ........KICUK.........
`)
export const STONE = rows(`
  .....KKKKKKKKKKK......
  ...KK33311KK1112KK....
  ..K333111111111122K...
  .K33311111111111222KK.
  .K3311112211111112222K
  K331111222211111122222K
  K311111122111112211222K
  KKKKKKKKKKKKKKKKKKKKKKK
`).map((line) => line.padEnd(23, '.'))
/** At the end of every course. */
export const SWORD_IN_STONE = [...HILT.map((line) => line.padEnd(23, '.')), ...STONE]

export const CHEST_LID = ITEMS.chest.slice(0, 6)
export const CHEST_BASE = ITEMS.chest.slice(6, 15)
export const CHEST_OPEN_LID = rows(`
  ..KKKKKKKKKKKK..
  .KXXXXXXXXXXXXK.
  .KGGGGGGGGGGGAK.
  KXEEEEEEEEEEEETK
  KXEEYEEEYEEYEETK
  KYYYYYYYYYYYYYYK
`)
export const COIN = rows(`
  .KKK.
  KYGGK
  KGGAK
  KGAAK
  .KKK.
`)

/** A monster's picture as SVG paths, in its own colours, or all in one `ink`. */
export function monsterPaths(monster: number, frame: 0 | 1, ink?: string) {
  const { frames, swap } = MONSTERS[monster]!
  const colour = (key: string) => {
    const own = swap[key] ?? key
    return PALETTE[own] ?? own
  }
  return spritePaths(frames[frame]).map(({ key, d }) => ({ key, d, fill: ink ?? colour(key) }))
}
