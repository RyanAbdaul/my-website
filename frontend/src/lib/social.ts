import { api } from './api.ts'
import { rows } from './sprites.ts'

/** The owner's pages on other sites. `icon` is "pixel:tiktok" or an uploaded picture, `color` what stands behind it. */
export type SocialLink = { name: string; url: string; icon: string; color: string }

/** `profile` is where a user name goes after, so "@ryan" is enough to make the link. */
type Site = { label: string; color: string; profile?: string; art: string[] }
export const SOCIAL_SITES = {
  tiktok: { label: 'TikTok', color: '#e0245e', profile: 'https://www.tiktok.com/@', art: rows(`
    ........###...
    ........###...
    ........####..
    ........######
    ........######
    ........###.##
    ...####.###...
    ..#####.###...
    .######.###...
    ####....###...
    ###.....###...
    ###.....###...
    ####...####...
    .##########...
    ..########....
    ....####......`) },
  youtube: { label: 'YouTube', color: '#e02020', profile: 'https://www.youtube.com/@', art: rows(`
    .##############.
    ################
    ######.#########
    ######...#######
    ######.....#####
    ######......####
    ######......####
    ######.....#####
    ######...#######
    ######.#########
    ################
    .##############.`) },
  instagram: { label: 'Instagram', color: '#c13584', profile: 'https://www.instagram.com/', art: rows(`
    ..############..
    .##############.
    ###..........###
    ##.........##.##
    ##.........##.##
    ##....####....##
    ##...######...##
    ##..###..###..##
    ##..##....##..##
    ##..##....##..##
    ##..###..###..##
    ##...######...##
    ##....####....##
    ###..........###
    .##############.
    ..############..`) },
  facebook: { label: 'Facebook', color: '#1c6be8', profile: 'https://www.facebook.com/', art: rows(`
    ....######
    ...#######
    ..########
    ..####....
    ..####....
    ##########
    ##########
    #########.
    ..####....
    ..####....
    ..####....
    ..####....
    ..####....
    ..####....
    ..####....`) },
  x: { label: 'X', color: '#3a3f4b', profile: 'https://x.com/', art: rows(`
    #####.......##
    .#..##.....##.
    .##..#....##..
    ..#..##..##...
    ..##..#.##....
    ...#..###.....
    ...##..#......
    ......#..##...
    .....###..#...
    ....##.#..##..
    ...##..##..#..
    ..##....#..##.
    .##.....##..#.
    ##.......#####`) },
  github: { label: 'GitHub', color: '#6e5494', profile: 'https://github.com/', art: rows(`
    .....######.....
    ...##########...
    ..###.####.###..
    .####......####.
    .####......####.
    ####........####
    ###..........###
    ###..........###
    ####........####
    ####........####
    ######....######
    .##.###..######.
    .###.......####.
    ..#####..#####..
    ...####..####...
    .....##..##.....`) },
  linkedin: { label: 'LinkedIn', color: '#0a66c2', profile: 'https://www.linkedin.com/in/', art: rows(`
    ###...........
    ###...........
    ###...........
    ..............
    ###.###.####..
    ###.#########.
    ###.##########
    ###.####..####
    ###.###....###
    ###.###....###
    ###.###....###
    ###.###....###
    ###.###....###`) },
  whatsapp: { label: 'WhatsApp', color: '#1f9d55', profile: 'https://wa.me/', art: rows(`
    .....######.....
    ...##########...
    ..###......###..
    .##..........##.
    .##.##.......##.
    ##.####.......##
    ##.###........##
    ##.####.......##
    ##..####.##...##
    ##...#######..##
    .##...#####..##.
    .##..........##.
    .####......###..
    .############...
    ###..######.....
    ##..............`) },
  telegram: { label: 'Telegram', color: '#2a9bd6', profile: 'https://t.me/', art: rows(`
    .............###
    ..........######
    .......######.##
    ....#######..###
    .########...###.
    #######....####.
    .#####....#####.
    ...###...######.
    ....##..#######.
    ....#..########.
    ....#.#########.
    ....###..#####..
    ....##....####..
    ...........##...`) },
  discord: { label: 'Discord', color: '#5865f2', art: rows(`
    ...##......##...
    ..############..
    .##############.
    .##############.
    ################
    ####..####..####
    ###....##....###
    ###....##....###
    ####..####..####
    ################
    .####......####.
    ..##........##..`) },
  threads: { label: 'Threads', color: '#4b3a73', profile: 'https://www.threads.net/@', art: rows(`
    ....######....
    ..####..####..
    .###......###.
    .##........##.
    ##....###.....
    ##..#######...
    ##..#....##...
    ##.......##...
    ##...########.
    ##..###..##.##
    ##.##....##.##
    ##.##...###.##
    .#..######..##
    .##..####..##.
    ..####...###..
    ....######....`) },
  snapchat: { label: 'Snapchat', color: '#fffc00', profile: 'https://www.snapchat.com/add/', art: rows(`
    .....######.....
    ....########....
    ...##########...
    ...##########...
    ...##########...
    .##############.
    .##############.
    ..############..
    ...##########...
    ...##########...
    ..############..
    .##############.
    ################
    ..############..
    .....######.....
    ......####......`) },
  twitch: { label: 'Twitch', color: '#8f45f5', profile: 'https://www.twitch.tv/', art: rows(`
    ..############
    .#############
    ###.........##
    ##..........##
    ##...##..##.##
    ##...##..##.##
    ##...##..##.##
    ##...##..##.##
    ##..........##
    ##.........###
    ##........###.
    ############..
    ###########...
    ...####.......
    ...###........
    ...##.........`) },
  reddit: { label: 'Reddit', color: '#e8500a', profile: 'https://www.reddit.com/user/', art: rows(`
    ..........###...
    .......######...
    .......##.###...
    .......##.......
    ##...######...##
    ################
    .##############.
    ###..######..###
    ###..######..###
    ################
    .##############.
    .###.######.###.
    ..###......###..
    ...##########...
    .....######.....`) },
  website: { label: 'Website', color: '#2f7f86', art: rows(`
    .....#####.....
    ...##.###.##...
    ..#..##.##..#..
    .#..##...##..#.
    .#############.
    #...#.....#...#
    #...#.....#...#
    ###############
    #...#.....#...#
    #...#.....#...#
    .#############.
    .#..##...##..#.
    ..#..##.##..#..
    ...##.###.##...
    .....#####.....`) },
  link: { label: 'Any link', color: '#8328e6', art: rows(`
    .........#####..
    ........#######.
    .......###...###
    ......###.....##
    ......##..##..##
    .........###.###
    ..####..###.###.
    .####..###.###..
    ..###.###..####.
    .###.###..####..
    ###.###.........
    ##..##..##......
    ##.....###......
    ###...###.......
    .#######........
    ..#####.........`) },
} satisfies Record<string, Site>
export type SocialSite = keyof typeof SOCIAL_SITES

const DRAWN = 'pixel:'
export const drawnIcon = (site: SocialSite) => `${DRAWN}${site}`
export const siteOf = (icon: string) => {
  const name = icon.startsWith(DRAWN) ? icon.slice(DRAWN.length) : ''
  return Object.hasOwn(SOCIAL_SITES, name) ? (name as SocialSite) : null
}

/** Black or white, whichever is easier to see on the colour. */
export function inkOn(color: string) {
  const [r = 0, g = 0, b = 0] = [1, 3, 5].map((at) => {
    const part = parseInt(color.slice(at, at + 2), 16) / 255
    return part <= 0.04045 ? part / 12.92 : ((part + 0.055) / 1.055) ** 2.4
  })
  const light = 0.2126 * r + 0.7152 * g + 0.0722 * b
  return 1.05 / (light + 0.05) >= 3 ? '#ffffff' : '#000000'
}

/** Completes what was typed: "@ryan" becomes the profile's address and "x.com/ryan" gets its https://. */
export function fullUrl(typed: string, icon: string) {
  const text = typed.trim()
  if (!text || /^[a-z][a-z0-9+.-]*:/i.test(text)) return text
  const site = siteOf(icon)
  const profile = site && (SOCIAL_SITES[site] as Site).profile
  if (text.startsWith('@')) return profile ? profile + text.slice(1) : text
  return `https://${text.replace(/^\/+/, '')}`
}

let loading: Promise<SocialLink[]> | undefined
/** Loaded once per visit; without it the pages simply show no links. */
export const loadSocialLinks = () => (loading ??= api<SocialLink[]>('/site/social').catch(() => []))
