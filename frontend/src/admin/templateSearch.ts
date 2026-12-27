/** Texts to paste into the boxes of a client's project. `box` is where one was written; every box offers all of them. */
export type Template = { id: string; box: string; name: string; text: string; uses: number }

/** Without accents, tashkeel and hamzas, so "اهلا" finds "أهلًا". */
const plain = (text: string) => text.normalize('NFKD').replace(/\p{M}/gu, '').toLowerCase()

/** The most used first; between equals, the ones written for this box. */
export const byUse = (list: Template[], box: string) => [...list].sort((a, b) => b.uses - a.uses || Number(b.box === box) - Number(a.box === box))

/** Titles with a word that starts with the typed letters, then titles that have them inside, then (when asked) texts that have them. Each keeps the given order. */
export function matching(list: Template[], typed: string, inTexts = false) {
  const term = plain(typed.trim())
  if (!term) return list
  const place = ({ name, text }: Template) => (` ${plain(name)}`.includes(` ${term}`) ? 0 : plain(name).includes(term) ? 1 : inTexts && plain(text).includes(term) ? 2 : 3)
  return [0, 1, 2].flatMap((group) => list.filter((template) => place(template) === group))
}

/** The "/title" being typed right before the caret. A slash inside a word or a link is just a slash. */
export function slashBefore(text: string, caret: number) {
  const found = /(?:^|\s)\/((?!\s)[^\n/]*)$/.exec(text.slice(0, caret))
  return found ? { from: caret - found[1]!.length - 1, to: caret, term: found[1]! } : undefined
}
