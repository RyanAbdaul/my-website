import { formatDate } from './format'
import { lang, plural, t } from './i18n'
import { itemFor, ITEMS, LOGO, MASCOT, PALETTE, spriteSize } from './sprites'
import type { CourseCertificate } from './types'

/** A certificate as a picture, drawn on a canvas in the language of the page. 1600 by 1131 is the shape of A4 paper. */
const WIDTH = 1600
const HEIGHT = 1131

export async function certificatePicture(certificate: CourseCertificate): Promise<Blob> {
  const canvas = document.createElement('canvas')
  canvas.width = WIDTH
  canvas.height = HEIGHT
  const context = canvas.getContext('2d')!
  const arabic = lang.value === 'ar'
  const css = getComputedStyle(document.documentElement)
  const pixel = (size: number, weight = 500) => `${weight} ${size}px ${css.getPropertyValue('--font-pixel')}`
  const plain = (size: number, weight = 400) => `${weight} ${size}px ${css.getPropertyValue('--font-sans')}`

  const words = [t('Certificate'), t('finished every video of the course'), certificate.studentName, certificate.courseTitle, plural(certificate.lessonCount, 'video'), formatDate(certificate.issuedAt), 'Ryan Abdaul 0123456789'].join(' ')
  // Fonts arrive in parts, each for some letters, so they are asked for with the texts themselves.
  await Promise.all([pixel(40), pixel(40, 600), plain(30)].map((font) => document.fonts.load(font, words)))

  const box = (x: number, y: number, width: number, height: number, colour: string) => {
    context.fillStyle = colour
    context.fillRect(Math.round(x), Math.round(y), Math.round(width), Math.round(height))
  }
  const sprite = (art: string[], x: number, y: number, scale: number) =>
    art.forEach((line, row) => [...line].forEach((key, column) => PALETTE[key] && box(x + column * scale, y + row * scale, scale, scale, PALETTE[key])))
  /** In the middle, and smaller when it wouldn't fit. */
  const text = (value: string, y: number, font: (size: number) => string, size: number, colour: string) => {
    context.font = font(size)
    const most = WIDTH - 360
    const wide = context.measureText(value).width
    if (wide > most) context.font = font(Math.max(26, (size * most) / wide))
    context.fillStyle = colour
    context.textAlign = 'center'
    context.direction = /[\u0600-\u06ff]/.test(value) ? 'rtl' : 'ltr'
    context.fillText(value, WIDTH / 2, y, most)
  }

  // ---------------------------------------------- the night
  const sky = ['#170b30', '#1c0f3a', '#231248', '#2b1759', '#351c70']
  sky.forEach((colour, n) => box(0, (n * HEIGHT) / sky.length, WIDTH, HEIGHT / sky.length + 1, colour))
  for (let n = 1; n < sky.length; n++) for (let x = 0; x < WIDTH; x += 16) box(x, (n * HEIGHT) / sky.length - 8, 8, 8, sky[n]!)
  for (let n = 0; n < 70; n++) {
    const size = n % 5 ? 4 : 8
    box(Math.floor(((n * 7919) % 1600) / 8) * 8, Math.floor(((n * 4987) % 760) / 8) * 8, size, size, n % 3 ? '#5a3d94' : '#c9a6ff')
  }

  // ---------------------------------------------- the ground they stand on
  const floor = HEIGHT - 150
  box(0, floor, WIDTH, 150, '#34167a')
  box(0, floor, WIDTH, 8, '#c9a6ff')
  box(0, floor + 8, WIDTH, 16, '#8328e6')
  for (let y = 0; y < 4; y++) {
    box(0, floor + 24 + y * 32, WIDTH, 4, '#23104f')
    for (let x = y % 2 ? 48 : 0; x < WIDTH; x += 96) box(x, floor + 24 + y * 32, 4, 32, '#23104f')
  }

  // ---------------------------------------------- the frame
  for (const [inset, thick, colour] of [[28, 20, '#000000'], [34, 8, '#ffc540']] as const) {
    box(inset, inset, WIDTH - 2 * inset, thick, colour)
    box(inset, HEIGHT - inset - thick, WIDTH - 2 * inset, thick, colour)
    box(inset, inset, thick, HEIGHT - 2 * inset, colour)
    box(WIDTH - inset - thick, inset, thick, HEIGHT - 2 * inset, colour)
  }
  for (const x of [28, WIDTH - 76]) for (const y of [28, HEIGHT - 76]) {
    box(x, y, 48, 48, '#000000')
    box(x + 8, y + 8, 32, 32, '#ffc540')
    box(x + 16, y + 16, 16, 16, '#fff0b8')
  }

  // ---------------------------------------------- the words
  const mark = spriteSize(LOGO)
  sprite(LOGO, WIDTH / 2 - (mark.width * 9) / 2, 100, 9)
  text(t('Certificate'), 300, (size) => pixel(size, 600), 112, '#ffc540')
  text(certificate.studentName, 440, (size) => pixel(size, 600), 124, '#ffffff')
  for (let x = WIDTH / 2 - 300; x < WIDTH / 2 + 300; x += 24) box(x, 482, 14, 6, '#8328e6')
  text(t('finished every video of the course'), 552, (size) => plain(size), 38, '#c5b8e2')
  text(certificate.courseTitle, 646, (size) => pixel(size), 76, '#ffffff')
  text([plural(certificate.lessonCount, 'video'), formatDate(certificate.issuedAt)].join(arabic ? '، ' : ', '), 722, (size) => plain(size), 34, '#c5b8e2')

  // ---------------------------------------------- the boy, what he learned, and who taught it
  const boy = MASCOT.cheer.open
  const item = ITEMS[itemFor(certificate.courseTitle)]
  const boyX = arabic ? WIDTH - 180 - spriteSize(boy).width * 11 : 180
  const itemX = arabic ? 200 : WIDTH - 200 - 16 * 11
  sprite(boy, boyX, floor - spriteSize(boy).height * 11, 11)
  sprite(item, itemX, floor - 16 * 11, 11)
  text('Ryan Abdaul', 890, (size) => pixel(size, 600), 64, '#ffffff')

  return new Promise((resolve, reject) => canvas.toBlob((blob) => (blob ? resolve(blob) : reject(new Error('The browser could not draw the certificate.'))), 'image/png'))
}
