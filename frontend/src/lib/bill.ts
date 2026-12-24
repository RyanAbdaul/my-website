import { EMAIL, WHATSAPP } from './contact'
import { billNumber, formatDate, price } from './format'
import { lang, t } from './i18n'
import { ITEMS, LOGO, PALETTE, spriteSize } from './sprites'
import type { Bill } from './types'

/**
 * A bill as an A4 PDF. The page is drawn on a canvas, because the browser already joins
 * Arabic letters and has the site's fonts, and that picture becomes the PDF.
 */
export async function billPdf(bill: Bill) {
  return pdf(await Promise.all((await draw(bill)).map(jpeg)))
}

// A4 at 150 dots per inch, drawn sharper than that. A whole number, so the pixels of the drawings have no seams.
const WIDTH = 1240
const HEIGHT = 1754
const SHARPER = 2
const EDGE = 110
const LAST = HEIGHT - 200
const INK = '#1c0f3a'
const SOFT = '#56427f'

/** The pages of the bill; nearly always one. */
async function draw(bill: Bill) {
  const arabic = lang.value === 'ar'
  const start = arabic ? WIDTH - EDGE : EDGE
  const end = WIDTH - start
  const forward = arabic ? -1 : 1
  const css = getComputedStyle(document.documentElement)
  const pixel = (size: number, weight = 500) => `${weight} ${size}px ${css.getPropertyValue('--font-pixel')}`
  const plain = (size: number, weight = 400) => `${weight} ${size}px ${css.getPropertyValue('--font-sans')}`

  // ---------------------------------------------- the words
  const newest = bill.payments[0]!
  const facts: [string, string][] = [
    [t('Bill number'), billNumber(newest.id)],
    [t('Bill date'), formatDate(newest.reviewedAt ?? newest.createdAt)],
    ...(bill.name ? [[t('Name'), bill.name] as [string, string]] : []),
  ]
  const paid = [...bill.payments].reverse().map((payment) => ({
    what: `${formatDate(payment.createdAt)}${t(', ')}${payment.method === 'INSTAPAY' ? t('InstaPay') : t('Vodafone Cash')}`,
    number: billNumber(payment.id),
    amount: price(payment.amount, payment.currency),
  }))
  const sum = price(bill.payments.reduce((all, payment) => all + payment.amount, 0), newest.currency)
  const due = bill.due ? price(bill.due, newest.currency) : ''
  const note = t('Keep this bill with you. If there is ever a problem, send me the bill number and I will look it up.')
  // Fonts arrive in parts, each for some letters, so they are asked for with the texts themselves.
  const words = [bill.title, note, sum, due, t('Bill'), t('Paid'), t('Total paid'), t('Still to pay'), t('What you paid'), ...facts.flat(),
    ...bill.lines.flatMap((line) => [line.name, line.cost]), ...paid.flatMap((row) => Object.values(row))].join(' ') + ' Ryan Abdaul 0123456789'
  await Promise.all([pixel(40), pixel(40, 600), plain(30), plain(30, 600)].map((font) => document.fonts.load(font, words)))

  // ---------------------------------------------- the pen
  const pages: HTMLCanvasElement[] = []
  let context!: CanvasRenderingContext2D
  let y = 0
  const text = (value: string, x: number, at: number, font: string, colour: string, align: CanvasTextAlign = 'start') => {
    context.font = font
    context.fillStyle = colour
    context.textAlign = align
    context.fillText(value, x, at)
  }
  const box = (x: number, at: number, width: number, height: number, colour: string) => {
    context.fillStyle = colour
    context.fillRect(x, at, width, height)
  }
  const sprite = (art: string[], x: number, at: number, scale: number) =>
    art.forEach((line, row) => [...line].forEach((key, column) => PALETTE[key] && box(x + column * scale, at + row * scale, scale, scale, PALETTE[key])))
  const dashes = (at: number) => {
    for (let x = EDGE; x < WIDTH - EDGE; x += 24) box(x, at, 14, 5, '#b9a7dd')
  }
  /** Writes a text over as many lines as it needs, from `y` down. */
  const paragraph = (value: string, x: number, width: number, line: number, font: string, colour: string) => {
    let current = ''
    context.font = font
    for (const word of value.split(/\s+/)) {
      if (current && context.measureText(`${current} ${word}`).width > width) {
        text(current, x, y, font, colour)
        y += line
        current = word
      } else current = current ? `${current} ${word}` : word
    }
    text(current, x, y, font, colour)
    y += line
  }
  const newPage = () => {
    const canvas = document.createElement('canvas')
    canvas.width = WIDTH * SHARPER
    canvas.height = HEIGHT * SHARPER
    context = canvas.getContext('2d')!
    context.scale(SHARPER, SHARPER)
    box(0, 0, WIDTH, HEIGHT, '#ffffff')
    dashes(HEIGHT - 170)
    // Numbers and addresses read from the left in both languages.
    context.direction = 'ltr'
    text(EMAIL, EDGE, HEIGHT - 105, plain(26), SOFT, 'left')
    text(`WhatsApp ${WHATSAPP.label}`, WIDTH - EDGE, HEIGHT - 105, plain(26), SOFT, 'right')
    context.direction = arabic ? 'rtl' : 'ltr'
    pages.push(canvas)
    y = 150
  }
  const room = (height: number) => {
    if (y + height > LAST) newPage()
  }

  // ---------------------------------------------- the head: a night sky with steps at the bottom
  newPage()
  box(0, 0, WIDTH, 270, INK)
  for (let x = 0; x < WIDTH; x += 40) box(x, 270, 20, 20, INK)
  for (const [x, at] of [[330, 48], [505, 205], [640, 70], [830, 226], [905, 40], [1130, 60], [60, 225]] as const) box(x, at, 6, 6, '#c9a6ff')
  const logo = spriteSize(LOGO).width * 8
  sprite(LOGO, arabic ? start - logo : start, 92, 8)
  text('Ryan Abdaul', start + forward * (logo + 28), 156, pixel(64, 600), '#ffffff')
  text(t('Bill'), end, 160, pixel(92, 600), '#ffc540', 'end')

  // ---------------------------------------------- the facts, two beside each other
  y = 375
  facts.forEach(([label, value], index) => {
    const x = index % 2 ? start + forward * 540 : start
    text(label, x, y, plain(25), SOFT)
    text(value, x, y + 44, plain(33, 600), INK)
    if (index % 2 || index === facts.length - 1) y += 110
  })

  // ---------------------------------------------- what they have, and what they paid
  dashes(y)
  y += 68
  paragraph(bill.title, start, WIDTH - 2 * EDGE, 52, plain(37, 600), INK)
  for (const line of bill.lines) {
    room(44)
    text(line.name, start, y, plain(27), INK)
    text(line.cost, end, y, plain(27), SOFT, 'end')
    y += 44
  }
  room(200)
  dashes(y)
  y += 62
  text(t('What you paid'), start, y, pixel(44), INK)
  y += 56
  for (const row of paid) {
    room(48)
    text(row.what, start, y, plain(28), INK)
    text(row.number, start + forward * 540, y, plain(25), SOFT)
    text(row.amount, end, y, plain(28, 600), INK, 'end')
    y += 48
  }

  room(due ? 270 : 200)
  dashes(y)
  y += 92
  text(t('Total paid'), start, y, pixel(56), INK)
  text(sum, end, y + 6, pixel(84, 600), INK, 'end')
  if (due) {
    y += 70
    text(t('Still to pay'), start, y, pixel(44), '#9a5a00')
    text(due, end, y, pixel(52, 600), '#9a5a00', 'end')
    y += 60
  } else {
    // The stamp.
    y += 45
    context.font = pixel(56, 600)
    const wide = context.measureText(t('Paid')).width + 76
    const left = arabic ? start - wide : start
    box(left, y, wide, 90, '#25855a')
    box(left + 7, y + 7, wide - 14, 76, '#ffffff')
    text(t('Paid'), left + wide / 2, y + 64, pixel(56, 600), '#25855a', 'center')
    y += 135
  }

  // ---------------------------------------------- the note, with a chest to keep the bill in
  room(210)
  box(EDGE, y, WIDTH - 2 * EDGE, 200, '#000000')
  box(EDGE + 7, y + 7, WIDTH - 2 * EDGE - 14, 186, '#f2ecff')
  const chest = ITEMS.chest
  const chestWidth = spriteSize(chest).width * 7
  sprite(chest, arabic ? start - 45 - chestWidth : start + 45, y + Math.round(100 - (spriteSize(chest).height * 7) / 2), 7)
  y += 88
  paragraph(note, start + forward * (chestWidth + 85), WIDTH - 2 * EDGE - chestWidth - 135, 50, plain(31, 600), INK)
  return pages
}

async function jpeg(canvas: HTMLCanvasElement) {
  const blob = await new Promise<Blob | null>((done) => canvas.toBlob(done, 'image/jpeg', 0.93))
  if (!blob) throw new Error('The browser could not draw the bill.')
  return { bytes: new Uint8Array(await blob.arrayBuffer()), width: canvas.width, height: canvas.height }
}

type Picture = Awaited<ReturnType<typeof jpeg>>

/** The smallest PDF there is: A4 pages that each show one picture. */
function pdf(pictures: Picture[]) {
  // 1 is the catalogue and 2 the list of pages; then a page, its picture and its instructions, for each picture.
  const objects: (string | [string, Uint8Array<ArrayBuffer>])[] = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    `<< /Type /Pages /Kids [${pictures.map((_, index) => `${3 + index * 3} 0 R`).join(' ')}] /Count ${pictures.length} >>`,
  ]
  const show = 'q 595.28 0 0 841.89 0 0 cm /Bill Do Q'
  pictures.forEach((picture, index) => {
    const id = 3 + index * 3
    objects.push(
      `<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595.28 841.89] /Resources << /XObject << /Bill ${id + 1} 0 R >> >> /Contents ${id + 2} 0 R >>`,
      [`<< /Type /XObject /Subtype /Image /Width ${picture.width} /Height ${picture.height} /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${picture.bytes.length} >>`, picture.bytes],
      `<< /Length ${show.length} >>\nstream\n${show}\nendstream`,
    )
  })
  const parts: (string | Uint8Array<ArrayBuffer>)[] = []
  let size = 0
  const add = (part: string | Uint8Array<ArrayBuffer>) => {
    parts.push(part)
    size += part.length // Only plain ASCII in the texts, so one byte each.
  }
  const places: number[] = []
  add('%PDF-1.4\n')
  objects.forEach((object, index) => {
    places.push(size)
    add(`${index + 1} 0 obj\n`)
    if (typeof object === 'string') add(object)
    else {
      add(`${object[0]}\nstream\n`)
      add(object[1])
      add('\nendstream')
    }
    add('\nendobj\n')
  })
  const table = size
  add(`xref\n0 ${objects.length + 1}\n0000000000 65535 f \n${places.map((place) => `${String(place).padStart(10, '0')} 00000 n \n`).join('')}`)
  add(`trailer\n<< /Size ${objects.length + 1} /Root 1 0 R >>\nstartxref\n${table}\n%%EOF\n`)
  return new Blob(parts, { type: 'application/pdf' })
}
