import { key } from './i18n'

/** What the small character says when someone points at him. One is picked at random. */
const QUIPS = [
  key('Not there!'),
  key('Hey, not me! Click the button.'),
  key('Get away from me, I can\'t focus.'),
  key('Shhh, I\'m reading.'),
  key('Careful, that\'s my hair!'),
  key('I\'m not a button.'),
  key('Do you mind? I\'m working here.'),
  key('Stop poking me with that arrow.'),
  key('My code was working until you came.'),
  key('It works on my machine.'),
  key('Do that again and I\'m calling my mum.'),
  key('I\'m not sleeping, I\'m compiling.'),
  key('Who took my semicolon?'),
  key('99 bugs. I fixed one, now there are 127.'),
  key('Bring tea or go away.'),
  key('I get paid in cookies. Browser cookies.'),
  key('Did you save your work? Just asking.'),
  key('You found me! Now go learn something.'),
  key('That tickles!'),
  key('I\'ve been standing here since the page opened.'),
  key('It\'s not a bug, it\'s a feature.'),
  key('Don\'t tell Ryan I was resting.'),
  key('I can see your cursor, you know.'),
  key('The courses are that way.'),
  key('Great, now I have to start over.'),
  key('Have you tried turning it off and on again?'),
  key('Do I know you?'),
  key('Five more minutes, please.'),
  key('Eyes on the page, not on me.'),
  key('Will you click something, or just look at me?'),
]

let waiting: string[] = []
let last = ''
/** Goes through all of them in a random order before one comes back. */
export function nextQuip() {
  if (!waiting.length) {
    waiting = [...QUIPS]
    for (let i = waiting.length - 1; i > 0; i--) {
      const other = Math.floor(Math.random() * (i + 1))
      ;[waiting[i], waiting[other]] = [waiting[other]!, waiting[i]!]
    }
    if (waiting.at(-1) === last) waiting.reverse()
  }
  return (last = waiting.pop()!)
}
