import type { Body } from './bossBodies'
import type { Ramp } from './bossClay'
import { demon, kraken } from './bossFiends'
import { dragon, titan } from './bossGiants'
import { reaper, skull } from './bossUndead'
import { beast, crab, knight } from './bossWarriors'
import { mech, spider, watcher } from './bossWatchers'
import { hydra, roc, serpent, treant } from './bossWilds'
import { key } from './i18n'
import type { SceneName } from './sprites'

/**
 * Every boss there is, one on each line. To add one, add a line: it shows up in the admin panel by itself. Its id is what
 * the server saves, so never change the id of a boss that a course uses, and never delete such a line. Its name and what
 * it says need a line each in ar.ts; `npm test` tells when one is missing.
 */
export type Element = 'fire' | 'ice' | 'storm' | 'venom' | 'void' | 'stone' | 'laser' | 'water'

export const COLORS = {
  red: ['#ff9c8a', '#e5484d', '#8c1f2b', '#4a0f1a'], orange: ['#ffd2a0', '#ff8a3c', '#a8470f', '#5c2407'], gold: ['#fff0b8', '#ffc540', '#c07a12', '#6b3a1f'],
  green: ['#b5f5cd', '#5fd38d', '#25855a', '#0f4030'], lime: ['#f0ffb0', '#b6e03a', '#5f8a10', '#2f4708'], teal: ['#b8fff2', '#2fc9b4', '#11776f', '#073d42'],
  blue: ['#c4e8ff', '#4db5ff', '#1c6be8', '#0f3fa8'], ice: ['#ffffff', '#c4e8ff', '#6fb0e8', '#33609c'], violet: ['#e4d8ff', '#a45cf5', '#5a1aa8', '#2f0d5c'],
  pink: ['#ffd0e8', '#ff7ac0', '#b0307a', '#5c1242'], bone: ['#ffffff', '#f2ecff', '#c9b8ea', '#7f6fae'], stone: ['#d5daea', '#8b93a7', '#565d73', '#2c3042'],
  coal: ['#9aa3ba', '#565d78', '#343a50', '#191c2b'], night: ['#7a68b8', '#46347f', '#291c55', '#130b2e'], brown: ['#e0b080', '#a8683a', '#6b3a1f', '#361b0c'],
  lava: ['#fff0b8', '#ff8a3c', '#e5484d', '#8c1f2b'],
} as const satisfies Record<string, Ramp>
type Color = keyof typeof COLORS
const YELLOW = '#ffe94d', RED = '#ff4a4a', CYAN = '#7df3ff', GREEN = '#9dff5c', PINK = '#ff8ae2', AMBER = '#ffc540'

/** `taunt`: what it says when the fight starts. `main` and `second` are its colours, `extra` what only this one wears. */
export type Line = [id: string, name: string, taunt: string, body: Body, main: Color, second: Color, eye: string, element: Element, scene: SceneName, extra?: string]
export const CATALOG: Line[] = [
  ['outage-dragon', key('Outage Dragon'), key('Your server was tasty. Any more?'), dragon, 'red', 'orange', YELLOW, 'fire', 'sunset', 'crown'],
  ['cold-start-dragon', key('Cold Start Dragon'), key('Wait a moment. I am still waking up.'), dragon, 'ice', 'blue', CYAN, 'ice', 'ocean', 'spikes'],
  ['tech-debt-dragon', key('Tech Debt Dragon'), key('You said you would clean this up later.'), dragon, 'coal', 'violet', PINK, 'void', 'violet'],
  ['monolith-titan', key('Monolith Titan'), key('Nobody can break me into small parts.'), titan, 'stone', 'teal', CYAN, 'stone', 'steel', 'towers'],
  ['burning-build-titan', key('Burning Build Titan'), key('Build failed. And you are next.'), titan, 'coal', 'lava', AMBER, 'fire', 'sunset', 'horns'],
  ['golden-hammer-titan', key('Golden Hammer Titan'), key('Every problem looks like a nail to me.'), titan, 'gold', 'red', RED, 'stone', 'desert', 'crown'],
  ['dependency-kraken', key('Dependency Kraken'), key('You installed one of me. I brought my friends.'), kraken, 'violet', 'pink', YELLOW, 'water', 'ocean', 'crown'],
  ['callback-kraken', key('Callback Kraken'), key('I will call you back. And back. And back.'), kraken, 'teal', 'gold', RED, 'water', 'lagoon'],
  ['thread-kraken', key('Tangled Thread Kraken'), key('Eight arms, eight threads, no locks.'), kraken, 'red', 'bone', YELLOW, 'void', 'rose', 'horns'],
  ['deadlock-demon', key('Deadlock Demon'), key('You first. No, you first.'), demon, 'red', 'coal', YELLOW, 'fire', 'sunset', 'chains'],
  ['scope-creep-demon', key('Scope Creep Demon'), key('Just one more small feature...'), demon, 'violet', 'pink', GREEN, 'void', 'violet', 'gold'],
  ['burnout-demon', key('Burnout Demon'), key('Sleep? You have a deadline.'), demon, 'night', 'lava', RED, 'fire', 'steel', 'fire'],
  ['garbage-collector', key('The Garbage Collector'), key('Nobody points to you any more.'), reaper, 'night', 'violet', GREEN, 'void', 'violet'],
  ['null-reaper', key('Null Reaper'), key('Behind me there is nothing. Really, nothing.'), reaper, 'bone', 'blue', CYAN, 'ice', 'ocean', 'horns'],
  ['deadline-reaper', key('Deadline Reaper'), key('It was due yesterday.'), reaper, 'red', 'gold', RED, 'storm', 'rose', 'crown'],
  ['kernel-panic', key('Kernel Panic'), key('Everybody panic!'), skull, 'bone', 'blue', CYAN, 'storm', 'ocean', 'horns'],
  ['stack-overlord', key('The Stack Overlord'), key('Your question was closed. So are you.'), skull, 'bone', 'orange', AMBER, 'fire', 'sunset', 'crown'],
  ['segfault-skull', key('Segfault the Terrible'), key('You touched memory that is not yours.'), skull, 'lime', 'violet', PINK, 'venom', 'forest', 'fangs'],
  ['infinite-watcher', key('The Infinite Watcher'), key('I see your browser history.'), watcher, 'violet', 'teal', GREEN, 'laser', 'violet', 'horns'],
  ['cookie-eye', key('Lord of the Cookies'), key('Accept all. You have no choice.'), watcher, 'brown', 'gold', AMBER, 'laser', 'desert', 'crown'],
  ['log-eye', key('The Eye of the Logs'), key('I wrote down everything you did.'), watcher, 'teal', 'blue', RED, 'storm', 'lagoon'],
  ['cluster-mech', key('Cluster War Machine'), key('Destroy me, and three more start.'), mech, 'blue', 'ice', CYAN, 'laser', 'steel', 'antenna'],
  ['autoscaler', key('The Autoscaler'), key('Here is your cloud bill.'), mech, 'gold', 'coal', RED, 'laser', 'desert', 'horns'],
  ['pipeline-mech', key('Broken Pipeline Mech'), key('Step 47 of 48 failed. Start again.'), mech, 'green', 'gold', YELLOW, 'stone', 'forest', 'crown'],
  ['web-queen', key('Queen of the Web'), key('Welcome to my website. You cannot leave.'), spider, 'violet', 'pink', RED, 'venom', 'violet', 'crown'],
  ['leak-widow', key('Memory Leak Widow'), key('I only need a little more memory.'), spider, 'coal', 'red', RED, 'venom', 'rose'],
  ['loop-tarantula', key('Infinite Loop Tarantula'), key('We have met before. We will meet again.'), spider, 'brown', 'orange', YELLOW, 'stone', 'desert', 'horns'],
  ['firewall-knight', key('Firewall Knight'), key('You shall not connect.'), knight, 'coal', 'lava', AMBER, 'fire', 'sunset', 'fire'],
  ['root-knight', key('The Root Knight'), key('I have every permission. You have none.'), knight, 'night', 'violet', PINK, 'void', 'violet', 'crown'],
  ['frozen-release-knight', key('Frozen Release Knight'), key('No changes before the holidays.'), knight, 'ice', 'blue', CYAN, 'ice', 'ocean', 'horns'],
  ['brute-force-beast', key('Brute Force Beast'), key('I try everything until it breaks.'), beast, 'coal', 'stone', RED, 'stone', 'forest', 'chains'],
  ['legacy-yeti', key('The Legacy Yeti'), key('I have been here since 1998.'), beast, 'bone', 'ice', CYAN, 'ice', 'steel', 'horns'],
  ['slow-query-king', key('King of Slow Queries'), key('I read the whole table. Twice.'), beast, 'brown', 'orange', YELLOW, 'stone', 'forest', 'crown'],
  ['race-condition-crab', key('Race Condition Crab'), key('First! No, wait. Who was first?'), crab, 'orange', 'red', YELLOW, 'water', 'ocean'],
  ['encryption-crab', key('Encryption Crab'), key('Pay, or never see your files again.'), crab, 'teal', 'coal', GREEN, 'water', 'lagoon', 'horns'],
  ['royal-merge-crab', key('King Merge Crab'), key('I accept both changes. Both!'), crab, 'violet', 'gold', PINK, 'storm', 'rose', 'crown'],
  ['merge-conflict-hydra', key('Merge Conflict Hydra'), key('My heads do not agree. Except about you.'), hydra, 'green', 'gold', YELLOW, 'venom', 'forest', 'spikes'],
  ['regression-hydra', key('Regression Hydra'), key('Fix one bug, and two grow back.'), hydra, 'red', 'coal', YELLOW, 'fire', 'sunset', 'crown'],
  ['microservice-hydra', key('Microservice Hydra'), key('One of my heads is always down.'), hydra, 'blue', 'ice', CYAN, 'water', 'ocean', 'spikes'],
  ['recursion-serpent', key('Recursion Serpent'), key('To beat me, first beat me.'), serpent, 'green', 'lime', YELLOW, 'venom', 'forest'],
  ['injection-cobra', key('Injection Cobra'), key('Your input was not checked. Delicious.'), serpent, 'night', 'pink', GREEN, 'venom', 'violet', 'horns'],
  ['python-emperor', key('The Python Emperor'), key('One wrong space, and you are mine.'), serpent, 'gold', 'blue', RED, 'storm', 'desert', 'crown'],
  ['rollback-phoenix', key('Rollback Phoenix'), key('I always come back. Always.'), roc, 'orange', 'gold', YELLOW, 'fire', 'sunset', 'crown'],
  ['timeout-roc', key('Timeout Thunderbird'), key('You took too long. Goodbye.'), roc, 'blue', 'gold', YELLOW, 'storm', 'ocean', 'horns'],
  ['night-build-raven', key('Night Build Raven'), key('Something broke while you were sleeping.'), roc, 'coal', 'violet', RED, 'void', 'steel'],
  ['binary-treant', key('The Binary Treant'), key('Left or right? Both are wrong.'), treant, 'brown', 'green', YELLOW, 'stone', 'forest'],
  ['rotten-root-treant', key('Rotten Root Folder'), key('Final. Final 2. Final really final.'), treant, 'coal', 'violet', GREEN, 'venom', 'violet', 'horns'],
  ['decision-tree-king', key('King of Decision Trees'), key('If you lose, then I win.'), treant, 'brown', 'orange', RED, 'fire', 'rose', 'crown'],
]
