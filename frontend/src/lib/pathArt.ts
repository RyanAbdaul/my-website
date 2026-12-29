import { rows, type SceneName } from './sprites'
import { DECOR } from './worldArt'

/** What grows and stands in each land of a path. */
const CACTUS = rows(`
  ....KKKK....
  ...KLVVVK...
  ...KLVV0K...
  KK.KLVV0K.KK
  KLKKLVV0KKLK
  KLVKLVV0KLVK
  KLVKLVV0KV0K
  KVVVVVV0V00K
  .KVVVVV000K.
  ..KKLVV0KK..
  ...KLVV0K...
  ...KLVV0K...
  ...KKKKKK...
`)
const BONES = rows(`
  ..KKKKKK....
  .KWWWWBBK...
  KWKKWKKBZK..
  KWKKWKKBZKKK
  KWWKWWBBZKWK
  .KWWWWBZKWK.
  .KWKWKBKKBWK
  ..KKKKK..KK.
`)
const CORAL = rows(`
  .KK...KK..KK.
  KRRK.KRRKKRRK
  KRMK.KRMKKRMK
  KRRKKKRRKRRMK
  .KRRRKRRRRMK.
  ..KKRRRRMKK..
  .KK.KRRMK.KK.
  KRRKKRRMKKRRK
  .KRRRRRMRRMK.
  ..KKKRRMKKK..
  ....KRRMK....
  ...KKKKKKK...
`)
const SHELL = rows(`
  ....KKKK....
  ..KKFWFWKK..
  .KFWFWFWFWK.
  KFWFWFWFWFFK
  KFWOWFWOWFOK
  .KFWOWOWFOK.
  ..KKFOFOKK..
  ....KKKK....
`)
const WAVE = rows(`
  ....IIII......
  ..IICCCCI.....
  .ICC...CCI..I.
  IC......CCII..
  C........CC...
`)
const FLOWER = rows(`
  ...KK.KK...
  ..KRRKRRK..
  .KRRRKRRRK.
  .KRRYYYRRK.
  ..KKYGYKK..
  .KRRYYYRRK.
  .KRMRKRMRK.
  ..KKKVKKK..
  ...KKVK....
  ..KLLVKKK..
  ...KKVLLK..
  ....KVKK...
  ....KKK....
`)
const LILY = rows(`
  ......KK......
  ....KKFFKK....
  ...KFWFFWFK...
  .KKKFFYYFFKKK.
  KLLVKFYYFKLVVK
  KLLLLKKKKLVVVK
  .KVLLLLLVVVVK.
  ..KKKKKKKKKK..
`)
const REED = rows(`
  .KK....KK..
  KXTK..KXTK.
  KXTK..KXTK.
  KXTKKKKXTK.
  .KLKXTKKLK.
  .KVKXTK.KV.
  .KVKXTKKVK.
  ..KVKLKKVK.
  ..KVKVKVK..
  ..KVVVVVK..
  ...KKKKK...
`)
const VENT = rows(`
  ....Y..R....
  ...G.RG.....
  ....GYR.G...
  ...KYGYK....
  ..KTGYGTK...
  ..KTRGRTK...
  .KXTRRRTTK..
  .KXTTRTTTK..
  KXXTTTTTTTK.
  KKKKKKKKKKK.
`)
const DEAD_TREE = rows(`
  .KK....KK...
  KXTK..KXTKK.
  .KXTKKXTKXTK
  ..KXTXTKKTK.
  KK.KXTTK.K..
  KTKKXTTK....
  .KTTXTTK....
  ..KKXTTK....
  ...KXTTK....
  ...KXTTK....
  ..KXXTTTK...
  ..KKKKKKK...
`)
const GRAVE = rows(`
  ...KKKKKK...
  ..K333311K..
  .K33333112K.
  .K33222112K.
  .K33333112K.
  .K33222112K.
  .K33333112K.
  .K33333112K.
  KK33333112KK
  KVKVKKVKVKLK
  .KKKKKKKKKK.
`)
const GEAR = rows(`
  ....KKKK....
  .KK.K33K.KK.
  K33KK31KK31K
  K3333311111K
  .K33KKKK11K.
  KK3K....K1KK
  K33K....K12K
  KK3K....K2KK
  .K31KKKK12K.
  K3311111222K
  K31KK11KK22K
  .KK.K12K.KK.
  ....KKKK....
`)
const SERVER = rows(`
  KKKKKKKKKKK
  K333333311K
  K3KKKKKKK1K
  K3KLLKKRK1K
  K3KKKKKKK1K
  K333333311K
  K3KKKKKKK1K
  K3KCCKKLK1K
  K3KKKKKKK1K
  K333333311K
  K3KKKKKKK1K
  K3KLLKKGK1K
  K1KKKKKKK2K
  K111111222K
  KKKKKKKKKKK
`)
const [TREE, TUFT, ROCK, PINE, , MUSHROOM, , CRYSTAL] = DECOR as [string[], string[], string[], string[], string[], string[], string[], string[]]
export const LAND_DECOR: Record<SceneName, string[][]> = {
  forest: [TREE, TUFT, PINE, MUSHROOM, TUFT, TREE, ROCK],
  ocean: [WAVE, CORAL, WAVE, SHELL, ROCK, WAVE, CORAL],
  desert: [CACTUS, ROCK, BONES, TUFT, CACTUS, ROCK],
  rose: [FLOWER, TUFT, TREE, FLOWER, MUSHROOM, TUFT],
  lagoon: [LILY, REED, WAVE, ROCK, LILY, REED],
  sunset: [VENT, DEAD_TREE, ROCK, VENT, BONES, DEAD_TREE],
  violet: [CRYSTAL, GRAVE, TUFT, DEAD_TREE, CRYSTAL, ROCK],
  steel: [GEAR, SERVER, ROCK, CRYSTAL, SERVER, GEAR],
}
/** A fire to rest at, in two frames. */
const LOGS = `
  ..KKKKKKKKKK..
  .KXTXXTTXXTTK.
  KTKKTXXTTKKXTK
  .KKKKKKKKKKKK.
`.trim()
export const CAMPFIRE = [
  rows(`
    ......R.......
    .....RR..R....
    ....RGR.RR....
    ....RGGRGR....
    ...RGYGGYGR...
    ...RGYYYYGR...
    ....RYWWYR....
  ${LOGS}`),
  rows(`
    ........R.....
    ....R..RR.....
    ....RR.RGR....
    ...RGRGGGR....
    ...RGGYYGGR...
    ...RGYYYYGR...
    ....RYWWYR....
  ${LOGS}`),
]
