/** Hand-drawn sprites, one character per pixel ('.' is transparent). Colours live in PALETTE. */
export const rows = (art: string) => art.trim().split('\n').map((line) => line.trim())

export const PALETTE: Record<string, string> = {
  K: '#000000', H: '#4b3a73', S: '#b0602f', D: '#7f3f1d', W: '#ffffff', E: '#2a1408',
  O: '#8328e6', P: '#a45cf5', Q: '#5a1aa8', Z: '#e4d8ff', J: '#33457f', B: '#f2ecff',
  G: '#ffc540', A: '#c07a12', Y: '#fff0b8', C: '#4db5ff', U: '#1c6be8', N: '#0f3fa8', I: '#c4e8ff',
  R: '#e5484d', M: '#8c1f2b', L: '#5fd38d', V: '#25855a', F: '#c9a6ff', T: '#6b3a1f', X: '#8f5530',
  0: '#0f2a22', 1: '#8b93a7', 2: '#565d73', 3: '#d5daea',
}

// ------------------------------------------------------------ logo
export const LOGO = rows(`
  .....PP.......
  ....PPP.......
  ...PPP.F......
  ..PPP.FFF.....
  .PPP.P.FFF....
  PPP.PPP.FFF...
  PP.PPPPP.FFF..
  ..PPP.PPP.FFF.
  .PPP...PPP.FF.
  .PP.....PP....
`)

// ------------------------------------------------------------ mascot (a small version of the hero boy)
const HEAD = `
  .....K..K.K.......
  ..K.KKKKKKK.K.....
  ..KKKKKKKKKKKK.K..
  .KKKHHKKKKHHKKKK..
  KKKHKKKKKKKKHKKK..
  .KKKKKKKKKKKKKKKK.
  KKKKKSKKKSSKKSKKK.
  .KKKSSSKSSSSSSKK..
`
const EYES_OPEN = `
  .KDSSWESSSSWESSDK.
  .KDSSWESSSSWESSDK.
`
const EYES_SHUT = `
  .KDSSSSSSSSSSSSDK.
  .KDSSDDSSSSDDSSDK.
`
const FACE = `
  ..KSSSSSSSSSSSSK..
  ..KKSSSWWWWSSSKK..
  ...KKDSSSSSSDKK...
`
const BODY = `
  ...KQODDDDDDOQK...
  ..KOOPOQZZQOPOOK..
  ..KOOPOOZZOOPOOK..
  ..KOQOOOZZOOOQOK..
  ..KSKQOOZZOOQKSK..
  ...KKKKKKKKKKKK...
  ...KJJJJKKJJJJK...
  ...KBBBBKKBBBBK...
  ...KKKKKKKKKKKK...
`
const CHEER = `
  KSKKQODDDDDDOQKKSK
  KOOKPOQZZZZQOPKOOK
  .KOOPPOOZZOOPPOOK.
  ..KKOOOOZZOOOOKK..
  ...KQOOOZZOOOQK...
  ...KKKKKKKKKKKK...
  ...KJJJJKKJJJJK...
  ...KBBBBKKBBBBK...
  ...KKKKKKKKKKKK...
`
const READ = `
  ...KQODDDDDDOQK...
  ..KOOPOQZZQOPOOK..
  ..KOKKKKKKKKKKOK..
  ..KOKUUUCCUUUKOK..
  ..KSKUIUCCUIUKSK..
  ..KSKUUUCCUUUKSK..
  ...KKKKKKKKKKKK...
  ...KBBBBKKBBBBK...
  ...KKKKKKKKKKKK...
`
/** The teacher look from the shorts: same boy, with glasses. */
const GLASSES = [
  '.KKSKKKKSSKKKKSK..',
  '.KDSKWEKKKKWEKSDK.',
  '.KDSKWEKSSKWEKSDK.',
  '..KSKKKKSSKKKKSK..',
]
const withGlasses = (sprite: string[], shut = false) =>
  sprite.map((line, y) => (y < 7 || y > 10 ? line : shut ? GLASSES[y - 7]!.replace(/WE/g, y === 8 ? 'SS' : 'DD') : GLASSES[y - 7]!))
const pose = (body: string) => ({ open: rows(HEAD + EYES_OPEN.trim() + '\n' + FACE + body).filter(Boolean), shut: rows(HEAD + EYES_SHUT.trim() + '\n' + FACE + body).filter(Boolean) })
const reader = pose(READ)
export const MASCOT = {
  stand: pose(BODY),
  cheer: pose(CHEER),
  read: { open: withGlasses(reader.open), shut: withGlasses(reader.shut, true) },
}
export type MascotPose = keyof typeof MASCOT

// ------------------------------------------------------------ course items
export const ITEMS = {
  database: rows(`
    ....KKKKKKKK....
    ..KKIIIIIIIIKK..
    .KIICCCCCCCCIIK.
    .KCIIIIIIIIIICK.
    .KUCCCCCCCCCCNK.
    .KKUUUUUUUUNNKK.
    .KIKKKKKKKKKKNK.
    .KCIIIIIIIICCNK.
    .KUCCCCGGCCCUNK.
    .KKUUUUUUUUNNKK.
    .KIKKKKKKKKKKNK.
    .KCIIIIIIIICCNK.
    .KUCCCCGGCCCUNK.
    .KNUUUUUUUUUNNK.
    ..KKNNNNNNNNKK..
    ....KKKKKKKK....`),
  python: rows(`
    ....KKKKKK......
    ...KCCCCCCK.....
    ..KCWKCCCCCK....
    ..KCKKCCCCUK....
    ..KCCCCCCUUK....
    RRKKKKCCCUUK....
    .....KCCCUK.....
    ...KKCCCUUKKK...
    ..KGGGKUUKGGGK..
    .KGGAAGKKGGAAGK.
    .KGAKKAGGGAKKGGK
    .KGAK.KKKK.KKGAK
    .KGGAKKKKKKKGGAK
    ..KGGGGGGGGGGAK.
    ...KAAAAAAAAAK..
    ....KKKKKKKKK...`),
  java: rows(`
    .....W....W.....
    ....W....W......
    .....W....W.....
    ......W....W....
    .....W....W.....
    ................
    .KKKKKKKKKKKK...
    .KTTTTTTTTTTKKK.
    .KRRRRRRRRRRKRRK
    .KRYRRRRRRRMK.RK
    .KRYRRRRRRRMK.RK
    .KRRRRRRRRRMKRRK
    .KRRRRRRRRMMKKK.
    ..KMRRRRRMMK....
    .KKKKKKKKKKKKK..
    .KBBBBBBBBBBBK..`),
  spring: rows(`
    .............KK.
    ..........KKKLK.
    .......KKKLLLLK.
    .....KKLLLLLWVK.
    ....KLLLLLLWLVK.
    ...KLLLLLLWLLVK.
    ..KLLLLLLWLLVVK.
    ..KLLWLLWLLLVK..
    ..KLLLWWLLLLVK..
    ..KLLLWLLLLVK...
    ..KVLWLWWLVVK...
    ..KVWLLLLVVK....
    ..KWVVVVVKK.....
    .KVKKKKKK.......
    KVK.............
    KK..............`),
  web: rows(`
    KKKKKKKKKKKKKKKK
    KQQQQQQQQQQQQQQK
    KQRQGQLQQQQQQQQK
    KQQQQQQQQQQQQQQK
    KKKKKKKKKKKKKKKK
    KBBBBBBBBBBBBBBK
    KBBBUBBBUBUBBBBK
    KBBUBBBUBBBUBBBK
    KBUBBBBUBBBBUBBK
    KBBUBBUBBBBUBBBK
    KBBBUBUBBBUBBBBK
    KBBBBBBBBBBBBBBK
    KBGGGGGGBBCCCBBK
    KBBBBBBBBBBBBBBK
    KKKKKKKKKKKKKKKK
    ................`),
  book: rows(`
    ..KKKKKKKKKKKK..
    .KOOOOOOOOOOOPK.
    .KOPPPPPPPPPPOK.
    .KOPGGGGGGGGPOK.
    .KOPGYYYYYYAPOK.
    .KOPGYKYYKYAPOK.
    .KOPGKYYYYKAPOK.
    .KOPGYKYYKYAPOK.
    .KOPGYYYYYYAPOK.
    .KOPAAAAAAAAPOK.
    .KOPPPPPPPPPPOK.
    .KQOOOOOOOOOOQK.
    .KQKKKKKKKKKKKK.
    .KBBBBBBBBBBBBK.
    ..KQQQQQQQQQQQK.
    ...KKKKKKKKKKK..`),
  terminal: rows(`
    ................
    KKKKKKKKKKKKKKKK
    K22222222222222K
    K2R2G2L22222222K
    KKKKKKKKKKKKKKKK
    K00000000000000K
    K0L000000000000K
    K00L00000000000K
    K000L0000000000K
    K00L00000000000K
    K0L00LLLL000000K
    K00000000000000K
    K0VVVVV0VVV0000K
    K00000000000000K
    KKKKKKKKKKKKKKKK
    ................`),
  laptop: rows(`
    ................
    ..KKKKKKKKKKKK..
    ..K2222222222K..
    ..K2UUUUUUUU2K..
    ..K2UWUUUUUU2K..
    ..K2UUWUUUUU2K..
    ..K2UWUUWWWU2K..
    ..K2UUUUUUUU2K..
    ..K2CCCCUUUU2K..
    ..K2222222222K..
    ..KKKKKKKKKKKK..
    .K333333333333K.
    .K313131313131K.
    K33333322333333K
    KKKKKKKKKKKKKKKK
    ................`),
  robot: rows(`
    .......KK.......
    ......KRRK......
    .......KK.......
    ...KKKKKKKKKK...
    ..K3333333333K..
    ..K3KKKKKKKK3K..
    KKK3KCCKKCCK3KKK
    K1K3KCIKKICK3K1K
    KKK3KKKKKKKK3KKK
    ..K3KLKLKLKK3K..
    ..K1333333331K..
    ...KKKKKKKKKK...
    ....K333333K....
    ...K33G33R33K...
    ...K11111111K...
    ...KKKKKKKKKK...`),
  gear: rows(`
    ......KKKK......
    ..KK..K33K..KK..
    .K33KKK33KKK33K.
    .K333333333333K.
    ..K3333113333K..
    ..K331KKKK133K..
    KKK31K....K13KKK
    K333K......K333K
    K333K......K333K
    KKK31K....K13KKK
    ..K331KKKK133K..
    ..K3333113333K..
    .K133333333331K.
    .K11KKK33KKK11K.
    ..KK..K11K..KK..
    ......KKKK......`),
  cloud: rows(`
    ................
    ................
    ......KKKKK.....
    .....KWWWWWK....
    ....KWWWWWWWKK..
    ..KKKWWWWWWWWWK.
    .KWWWWWWWWWWWWWK
    KWWWWWWWWWWWWWIK
    KWWWWWWWWWWWWIIK
    KIWWWWWWWWWWIIIK
    .KIIIIIIIIIIIIK.
    ..KKKKKKKKKKKK..
    ................
    ....C...C...C...
    ...C...C...C....
    ................`),
  shield: rows(`
    .KKKKKKKKKKKKKK.
    .KCCCCCCUUUUUUK.
    .KCIIIIIUUUUUNK.
    .KCICCCCUUUUUNK.
    .KCICCWWWWUUUNK.
    .KCICWCCUUWUUNK.
    .KCICWCCUUWUUNK.
    .KCIGGGGAAAAUNK.
    .KCCGGGKKAAAUNK.
    ..KCGGGKKAAANK..
    ..KCGGGGAAAANK..
    ...KCCCCUUUNK...
    ....KCCCUUNK....
    .....KCCUNK.....
    ......KCUK......
    .......KK.......`),
  phone: rows(`
    ....KKKKKKKK....
    ...K22222222K...
    ...K2KKKKKK2K...
    ...KOOOOOOOOK...
    ...KOGGOLLOOK...
    ...KOGGOLLOOK...
    ...KOOOOOOOOK...
    ...KOCCORROOK...
    ...KOCCORROOK...
    ...KOOOOOOOOK...
    ...KPPPPPPPPK...
    ...KPWWWWWWPK...
    ...KPPPPPPPPK...
    ...K222KK222K...
    ...K22222222K...
    ....KKKKKKKK....`),
  gamepad: rows(`
    ................
    ................
    ..KKKKK..KKKKK..
    .KPPPPPKKPPPPPK.
    KPPKPPPOOPPPRPPK
    KPKKKPPOOPPGPLPK
    KPPKPPPOOPPPCPPK
    KPPPPPPOOPPPPPPK
    KOOOOOOOOOOOOOOK
    KOOOKKKKKKKKOOOK
    KOOOK......KOOOK
    KOOK........KOOK
    KQQK........KQQK
    .KK..........KK.
    ................
    ................`),
  git: rows(`
    ..KKKK....KKKK..
    .KGGGGK..KLLLLK.
    .KGWWGK..KLWWLK.
    .KGWWGK..KLWWLK.
    .KGGGGK..KLLLLK.
    ..KKKK....KKKK..
    ...KBK....KBK...
    ...KBK...KKBK...
    ...KBKKKKBBK....
    ...KBBBBBBK.....
    ...KBKKKKK......
    ..KKKK..........
    .KRRRRK.........
    .KRWWRK.........
    .KRRRRK.........
    ..KKKK..........`),
  bug: rows(`
    ...K........K...
    ....K......K....
    .....KKKKKK.....
    ....KKHHHHKK....
    ....KWKKKKWK....
    .KK.KKKKKKKK.KK.
    ...KRRRRRRRRK...
    ..KRRRRKKRRRRK..
    KKKRKKRKKRKKRKKK
    ..KRKKRKKRKKRK..
    ..KRRRRKKRRRRK..
    KKKRKRRKKRRKRKKK
    ..KMRRRKKRRRMK..
    ...KMMMKKMMMK...
    .KK.KKKKKKKK.KK.
    ................`),
  rocket: rows(`
    .......KK.......
    ......KRRK......
    .....KRRRRK.....
    ....KRRRRMMK....
    ....KWWWWW3K....
    ....KWKKKK3K....
    ....KWKCCK3K....
    ....KWKCUK3K....
    ....KWKKKK3K....
    ...KKWWWWW3KK...
    ..KRKWWWWW3KMK..
    .KRRKWWWWW3KMMK.
    .KRRKKKKKKKKMMK.
    .KKK.KGYYGK.KKK.
    ......KGGK......
    .......KK.......`),
  trophy: rows(`
    ................
    ..KKKKKKKKKKKK..
    KKKYGGGGGGGGAKKK
    KGKYGGGGGGGGAKAK
    KGKYGGGWWGGGAKAK
    KGKYGGWWWWGGAKAK
    KGGKYGGWWGGAKAAK
    .KGKYGGGGGGAKAK.
    ..KKKYGGGGAKKK..
    .....KYGGAK.....
    ......KGAK......
    ......KGAK......
    .....KGGAAK.....
    ....KKKKKKKK....
    ....KTTTTTTK....
    ....KKKKKKKK....`),
  chest: rows(`
    ................
    ..KKKKKKKKKKKK..
    .KXXXXXXXXXXXXK.
    KXXXXXXXXXXXXXTK
    KXTTTTTTTTTTTTTK
    KGGGGGGGGGGGGGAK
    KKKKKKGYYGKKKKKK
    KXXXXKGKKGKXXXTK
    KXXXXKGKKGKXXXTK
    KXXXXKAGGAKXXXTK
    KXTTTTKKKKTTTTTK
    KXXXXXXXXXXXXXTK
    KGGGGGGGGGGGGGAK
    KTTTTTTTTTTTTTTK
    KKKKKKKKKKKKKKKK
    ................`),
  sword: rows(`
    .............KKK
    ............KIIK
    ...........KIWCK
    ..........KIWCK.
    .........KIWCK..
    ........KIWCK...
    .......KIWCK....
    ..KK..KIWCK.....
    ..KGKKIWCK......
    ...KGGKCK.......
    ....KGGK........
    ...KXKGGK.......
    ..KXTKKGGK......
    KKXTK..KKK......
    KGAK............
    KKKK............`),
  potion: rows(`
    ......KKKK......
    ......KXXK......
    .....KKKKKK.....
    ......K33K......
    ......KWIK......
    ......KWIK......
    .....KWIIIK.....
    ....KWIIIIIK....
    ...KWPPPPPPIK...
    ..KWPPFPPPPPIK..
    ..KPPPPPPFPPOK..
    ..KPFPPPPPPPOK..
    ..KPPPPPFPPOOK..
    ..KOPPPPPPOOOK..
    ...KOOOOOOOOK...
    ....KKKKKKKK....`),
  whale: rows(`
    ................
    ......KKKKKK....
    ......KGGLLK....
    ......KGGLLK....
    ..KKKKKKKKKK.K.K
    ..KRRCCPPRRKKCKC
    ..KRRCCPPRRK.KCK
    .KKKKKKKKKKKKCCK
    KCCCCCCCCCCCCCCK
    KCKWCCCCCCCCCCUK
    KCKKCCCCCCCCCUUK
    KUCCCCCCCCCCUUK.
    .KUUIIIIIUUUUK..
    ..KKUUUUUUUKK...
    ....KKKKKKK.....
    ................`),
  map: rows(`
    ................
    .KKKKKKKKKKKKKK.
    KYYYYAYYYYAYYYYK
    KYLLYAYYYYAYCCYK
    KYLLLAYYYYAYCCCK
    KYYLYAYYRYAYYCYK
    KYYYYARYYYAYYYYK
    KYYRYAYYYYAYRYRK
    KYRYYAYYYYAYYRYK
    KYYYYAYYYYAYRYRK
    KYYYYAYLLYAYYYYK
    KYCYYALLLYAYYYYK
    KYYYYAYYYYAYYYYK
    .KKKKKKKKKKKKKK.
    ................
    ................`),
  idea: rows(`
    .....KKKKKK.....
    ...KKYYYYYYKK...
    ..KYYWWYYYYYGK..
    ..KYWWYYYYYYGK..
    .KYYWYYYYYYYGGK.
    .KYYYYYYYYYYGGK.
    .KYYYAYYYYAYGGK.
    ..KYYAYAAYAGGK..
    ..KGYYAYYAGGGK..
    ...KGYAYYAGGK...
    ....KGAYYAGK....
    .....KKKKKK.....
    .....K3311K.....
    .....KKKKKK.....
    .....K3311K.....
    ......KKKK......`),
}
export type ItemName = keyof typeof ITEMS

/** Drawings for the Services page, next to the course items. They aren't course covers, so they need no share pictures. */
/** Three small websites that share nothing but the window: every client gets their own look. */
export const BRANDS = {
  shop: rows(`
    .KKKKKKKKKKKKKKKKKK.
    KRWRWRRRRRRRRRRRRRRK
    KKKKKKKKKKKKKKKKKKKK
    KRRRWWWRRRWWWRRRWWWK
    KRRRWWWRRRWWWRRRWWWK
    KMMMWWWMMMWWWMMMWWWK
    KWWWWWWWWWWWWWWWWWWK
    KWRRRRWWRRRRWWGGGGWK
    KWRYYRWWRMMRWWGAAGWK
    KWRYYRWWRMMRWWGAAGWK
    KWRRRRWWRRRRWWGGGGWK
    KWWWWWWWWWWWWWWWWWWK
    KWMMWWWWMMWWWWMMWWWK
    KWWWWWWWWWWWWWWWWWWK
    .KKKKKKKKKKKKKKKKKK.`),
  centre: rows(`
    .KKKKKKKKKKKKKKKKKK.
    KUIUIUUUUUUUUUUUUUUK
    KKKKKKKKKKKKKKKKKKKK
    KNNNNNNNNNNNNNNNNNNK
    KNNCCCCNNNIIIIIIINNK
    KNCCCCCCNNNNNNNNNNNK
    KNCCWWCCNNIIIIINNNNK
    KNCCCCCCNNNNNNNNNNNK
    KNNCCCCNNNGGGGNNNNNK
    KNNNNNNNNNNNNNNNNNNK
    KWWWWWWWWWWWWWWWWWWK
    KWUUUUWWUUUUWWUUUUWK
    KW3333WW3333WW3333WK
    KWWWWWWWWWWWWWWWWWWK
    .KKKKKKKKKKKKKKKKKK.`),
  app: rows(`
    .KKKKKKKKKKKKKKKKKK.
    KVLVLVVVVVVVVVVVVVVK
    KKKKKKKKKKKKKKKKKKKK
    K0000000VVVVV000000K
    K00000VVGGGGGVV0000K
    K0000VVGGYYYGGVV000K
    K0000VVGYYYYYGVV000K
    K0000VVGGYYYGGVV000K
    K00000VVGGGGGVV0000K
    K0000000VVVVV000000K
    K000000000000000000K
    K000LLLLLLLLLLLL000K
    K000LVVVVVVVVVVL000K
    K000LLLLLLLLLLLL000K
    .KKKKKKKKKKKKKKKKKK.`),
}

export const SERVICE_ITEMS = {
  ...ITEMS,
  wallet: rows(`
    ....KKKKKKKKK...
    ...KLLLYLLLLVK..
    .KKKKKKKKKKKKKK.
    KXXXXXXXXXXXXXTK
    KXSSSSSSSSSSSXTK
    KXXXXXXXXXXXXXTK
    KXXXXXXXXKKKKKKK
    KXXXXXXXKGGGGGGK
    KXXXXXXXKGYKKGAK
    KXXXXXXXKGYKKGAK
    KXXXXXXXKAAAAAAK
    KXXXXXXXXKKKKKKK
    KXXXXXXXXXXXXXTK
    KTTTTTTTTTTTTTTK
    .KKKKKKKKKKKKKK.`),
  attendance: rows(`
    ...KK......KK...
    ...K3K....K3K...
    .KKK3KKKKKK3KKK.
    KRRR3RRRRRR3RRMK
    KRRRRRRRRRRRRRMK
    KKKKKKKKKKKKKKKK
    KWWWWWWWWWWWWW3K
    KWWWWWWWWWWVWW3K
    KWWWWWWWWWVLWW3K
    KWWVWWWWWVLWWW3K
    KWWLVWWWVLWWWW3K
    KWWWLVWVLWWWWW3K
    KWWWWLVLWWWWWW3K
    KWWWWWLWWWWWWW3K
    K33333333333333K
    .KKKKKKKKKKKKKK.`),
  quran: rows(`
    ..KKKKKKKKKKKK..
    .KVVVVVVVVVVVLK.
    .KVGGGGGGGGGGVK.
    .KVGVVVVVVVVGVK.
    .KVGVVVGGVVVGVK.
    .KVGVGVGGVGVGVK.
    .KVGVVGYYGVVGVK.
    .KVGVGGYYGGVGVK.
    .KVGVVGYYGVVGVK.
    .KVGVGVGGVGVGVK.
    .KVGVVVGGVVVGVK.
    .KVGGGGGGGGGGVK.
    .K0VVVVVVVVVV0K.
    .K0KKKKKKKKKKKK.
    .KYYYYYYYYYYYYK.
    ..KKKKKKKKKKKK..`),
  applicant: rows(`
    ..KKKKKKKKKKKK..
    .KWWWWWWWWWWW3K.
    .KWKKKKWWWWWW3K.
    .KWKSSKWUUUUW3K.
    .KWKSSKWWWWWW3K.
    .KWPPPPWUUUWW3K.
    .KWPPPPWWWWWW3K.
    .KWWWWWWWWWWW3K.
    .KW1111111WWW3K.
    .KWWWWWWWWWWW3K.
    .KW111111WVVV3K.
    .KWWWWWWWVLLLVK.
    .KW1111WWVLWLVK.
    .KWWWWWWWVLLLVK.
    .K33333333VVV3K.
    ..KKKKKKKKKKKK..`),
}
export type ServiceItem = keyof typeof SERVICE_ITEMS

/** What each item stands for, as shown in the admin's cover gallery. */
export const ITEM_LABELS: Record<ItemName, string> = {
  database: 'Database', python: 'Python', java: 'Java', spring: 'Spring', web: 'Web page', book: 'Book',
  terminal: 'Terminal', laptop: 'Laptop', robot: 'Robot', gear: 'Gear', cloud: 'Cloud', shield: 'Security',
  phone: 'Phone app', gamepad: 'Game', git: 'Git branches', bug: 'Bug', rocket: 'Rocket', trophy: 'Trophy',
  chest: 'Treasure chest', sword: 'Sword', potion: 'Potion', whale: 'Containers', map: 'Roadmap', idea: 'Idea',
}

export const SERVICE_LABELS: Record<ServiceItem, string> = { ...ITEM_LABELS, wallet: 'Wallet', attendance: 'Attendance', quran: 'Quran', applicant: 'Applicant' }

/** Background scenes: the colour the night sky glows with near the ground. */
export const SCENES = {
  violet: { label: 'Violet', glow: '#6a35c9' },
  ocean: { label: 'Ocean', glow: '#1f56b8' },
  lagoon: { label: 'Lagoon', glow: '#2f7f86' },
  forest: { label: 'Forest', glow: '#2c7a56' },
  desert: { label: 'Desert', glow: '#b06a24' },
  sunset: { label: 'Sunset', glow: '#a2473d' },
  rose: { label: 'Rose', glow: '#a83a78' },
  steel: { label: 'Steel', glow: '#56648f' },
} as const
export type SceneName = keyof typeof SCENES

/** The scene that suits an item when none was chosen. */
export const ITEM_SCENE: Record<ItemName, SceneName> = {
  database: 'ocean', python: 'lagoon', java: 'sunset', spring: 'forest', web: 'rose', book: 'desert',
  terminal: 'steel', laptop: 'violet', robot: 'lagoon', gear: 'desert', cloud: 'ocean', shield: 'steel',
  phone: 'rose', gamepad: 'sunset', git: 'violet', bug: 'forest', rocket: 'violet', trophy: 'rose',
  chest: 'lagoon', sword: 'sunset', potion: 'forest', whale: 'steel', map: 'forest', idea: 'ocean',
}

/** Picks the cover item from a course title. */
export function itemFor(title: string): ItemName {
  const text = title.toLowerCase()
  if (/sql|database|postgres|mongo|redis|\bdata\b/.test(text)) return 'database'
  if (/python|django|flask/.test(text)) return 'python'
  if (/spring/.test(text)) return 'spring'
  if (/javascript|typescript|html|css|react|vue|web|front/.test(text)) return 'web'
  if (/java|kotlin/.test(text)) return 'java'
  if (/docker|kubernetes|container/.test(text)) return 'whale'
  if (/\bgit\b|github/.test(text)) return 'git'
  if (/linux|bash|shell|terminal/.test(text)) return 'terminal'
  if (/\bai\b|machine learning|robot/.test(text)) return 'robot'
  if (/security|hacking/.test(text)) return 'shield'
  if (/android|ios|mobile|flutter/.test(text)) return 'phone'
  if (/\bgames?\b|unity|godot/.test(text)) return 'gamepad'
  if (/\baws\b|cloud|azure/.test(text)) return 'cloud'
  if (/test|debug/.test(text)) return 'bug'
  return 'book'
}

/**
 * A chosen cover is saved in the course's thumbnail field as "pixel:item/scene", next to the picture URLs
 * uploaded covers use. Anything unknown falls back to the automatic cover, never to a broken picture.
 */
const COVER_PREFIX = 'pixel:'
export const coverValue = (item: ItemName, scene: SceneName) => `${COVER_PREFIX}${item}/${scene}`
export function parseCover(value: string | null | undefined): { item: ItemName; scene: SceneName } | null {
  if (!value?.startsWith(COVER_PREFIX)) return null
  const [item = '', scene = ''] = value.slice(COVER_PREFIX.length).split('/')
  if (!Object.hasOwn(ITEMS, item)) return null
  return { item: item as ItemName, scene: Object.hasOwn(SCENES, scene) ? (scene as SceneName) : ITEM_SCENE[item as ItemName] }
}
export const isPictureUrl = (value: string | null | undefined): value is string => !!value && !value.startsWith(COVER_PREFIX)

// ------------------------------------------------------------ one-colour icons ('#' is filled)
export const ICONS = {
  bell: rows(`
    ....#....
    ...###...
    ..#####..
    ..#####..
    ..#####..
    ..#####..
    .#######.
    #########
    ...###...`),
  potion: rows(`
    ..#####..
    ...#.#...
    ...#.#...
    ..#...#..
    .#.....#.
    .#######.
    .###.###.
    .#######.
    ..#####..`),
  play: rows(`
    ..##.....
    ..####...
    ..######.
    ..#######
    ..######.
    ..####...
    ..##.....`),
  clock: rows(`
    ..#####..
    .#.....#.
    #...#...#
    #...#...#
    #...###.#
    #.......#
    #.......#
    .#.....#.
    ..#####..`),
  list: rows(`
    ##.######
    ##.######
    .........
    ##.######
    ##.######
    .........
    ##.######
    ##.######`),
  star: rows(`
    ....#....
    ....#....
    ...###...
    #########
    .#######.
    ..#####..
    ..#####..
    .###.###.
    .#.....#.`),
  check: rows(`
    ........#
    .......##
    ......##.
    #....##..
    ##..##...
    .####....
    ..##.....`),
  lock: rows(`
    ..#####..
    .##...##.
    .##...##.
    #########
    #########
    ####.####
    ####.####
    #########
    #########`),
  left: rows(`
    ...##....
    ..##.....
    .########
    #########
    .########
    ..##.....
    ...##....`),
  right: rows(`
    ....##...
    .....##..
    ########.
    #########
    ########.
    .....##..
    ....##...`),
  up: rows(`
    ....#....
    ...###...
    ..#####..
    .###.###.
    ###...###
    ##.....##`),
  down: rows(`
    ##.....##
    ###...###
    .###.###.
    ..#####..
    ...###...
    ....#....`),
  external: rows(`
    ...######
    ...######
    ......###
    .....####
    ##..##.##
    ##.##..##
    ##.......
    ########.
    ########.`),
  download: rows(`
    ...###...
    ...###...
    ...###...
    #########
    .#######.
    ..#####..
    ...###...
    ....#....
    #########`),
  clip: rows(`
    ..#####..
    .##...##.
    .##.#.##.
    .##.#.##.
    .##.#.##.
    .##.#.##.
    .##.#.##.
    ....#.##.
    .#####...`),
  pencil: rows(`
    ......##.
    .....####
    ....#.###
    ...###.#.
    ..#####..
    .#####...
    #.###....
    ##.#.....
    ###......`),
  pause: rows(`
    .........
    .##...##.
    .##...##.
    .##...##.
    .##...##.
    .##...##.
    .##...##.
    .##...##.
    .........`),
  close: rows(`
    ##.....##
    ###...###
    .###.###.
    ..#####..
    ...###...
    ..#####..
    .###.###.
    ###...###
    ##.....##`),
  menu: rows(`
    #########
    #########
    .........
    #########
    #########
    .........
    #########
    #########`),
  chat: rows(`
    #########
    #########
    #.#.#.#.#
    #########
    #########
    ..###....
    ..##.....
    ..#......`),
  sound: rows(`
    ...#...#.
    ..##.#..#
    ####..#.#
    ####..#.#
    ####..#.#
    ..##.#..#
    ...#...#.`),
  mute: rows(`
    ...#.....
    ..##.#.#.
    ####.#.#.
    ####..#..
    ####.#.#.
    ..##.#.#.
    ...#.....`),
  share: rows(`
    ....#....
    ...###...
    ..#####..
    ....#....
    ....#....
    ##..#..##
    ##.....##
    #########
    #########`),
  mail: rows(`
    #########
    #.#####.#
    ##.###.##
    ###.#.###
    ####.####
    #########
    #########`),
  code: rows(`
    ..#...#..
    .##...##.
    ##.....##
    #.......#
    ##.....##
    .##...##.
    ..#...#..`),
  hourglass: rows(`
    #########
    .#.....#.
    .#######.
    ..#####..
    ...###...
    ..#.#.#..
    .#..#..#.
    .#.###.#.
    #########`),
}
export type IconName = keyof typeof ICONS

/** Groups a sprite into one SVG path per colour, merging neighbours so files and DOM stay small. */
export function spritePaths(sprite: string[]) {
  const paths = new Map<string, string>()
  sprite.forEach((line, y) => {
    for (let x = 0; x < line.length; ) {
      const pixel = line[x]!
      let end = x + 1
      while (line[end] === pixel) end++
      if (pixel !== '.') paths.set(pixel, `${paths.get(pixel) ?? ''}M${x} ${y}h${end - x}v1h${x - end}z`)
      x = end
    }
  })
  return [...paths].map(([key, d]) => ({ key, d }))
}
export const spriteSize = (sprite: string[]) => ({ width: Math.max(...sprite.map((line) => line.length)), height: sprite.length })
