// The Bookrooms logo: a hanging lantern in front of the portal swirl, as 16 x 16 pixel art (original).
//   node tools/logo.mjs           →  showcase/logo.svg (and the PNGs via magick, see docs/development.md), with PICK below
//   node tools/logo.mjs preview   →  build/logo-preview/index.html: every variant side by side, at every size
import { mkdirSync, writeFileSync } from 'node:fs'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { PALETTES, PICK as PORTAL, STYLES, brightness, colour } from './portal.mjs'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const C = { m: '#3b3d45', M: '#5a5d68', L: '#ffb43b', l: '#ffd36b', s: '#fff3c4', k: '#15110d' }
const lantern = [
  '................',
  '.......mm.......',
  '......m..m......',
  '......m..m......',
  '.....MMMMMM.....',
  '.....mMMMMm.....',
  '....mmmmmmmm....',
  '....mLLllLLm....',
  '....mLlsslLm....',
  '....mLlsslLm....',
  '....mLLllLLm....',
  '....mLLLLLLm....',
  '....mmmmmmmm....',
  '.....MMMMMM.....',
  '................',
  '................',
]

/**
 * Ways to put the swirl behind the lantern. palette: one of the portal's; shape: square (the whole
 * tile), round (a disc, corners clear) or rounded (square with the corner pixels cut); dark: how far the
 * swirl is pulled towards the night (0 = as bright as the palette); halo: a dark pixel ring round the lantern.
 */
const VARIANTS = {
  'paper square': { palette: 'paper', shape: 'square', dark: 0, halo: false },
  'paper rounded': { palette: 'paper', shape: 'rounded', dark: 0, halo: false },
  'paper round': { palette: 'paper', shape: 'round', dark: 0, halo: false },
  'paper rounded, dimmed': { palette: 'paper', shape: 'rounded', dark: 0.35, halo: false },
  'paper rounded, halo': { palette: 'paper', shape: 'rounded', dark: 0, halo: true },
  'paper round, halo': { palette: 'paper', shape: 'round', dark: 0, halo: true },
  'bookbinding rounded': { palette: 'bookbinding', shape: 'rounded', dark: 0, halo: false },
  'amber rounded, halo': { palette: 'amber', shape: 'rounded', dark: 0, halo: true },
}
const PICK = 'paper rounded'
/** Which frame of the swirl's loop to freeze. */
const FRAME = 0

function inside(shape, x, y) {
  if (shape === 'round') return Math.hypot(x - 7.5, y - 7.5) < 8
  if (shape === 'rounded') return !((x === 0 || x === 15) && (y === 0 || y === 15))
  return true
}

function hex([r, g, b]) {
  return '#' + [r, g, b].map(c => c.toString(16).padStart(2, '0')).join('')
}

function svg({ palette, shape, dark, halo }) {
  const g = lantern.map(r => [...r])
  if (halo) {
    // A one-pixel dark ring hugging the lantern's outline, so it stands off the swirl at small sizes.
    const solid = (x, y) => lantern[y]?.[x] && lantern[y][x] !== '.'
    for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++)
      if (!solid(x, y) && [[1, 0], [-1, 0], [0, 1], [0, -1]].some(([dx, dy]) => solid(x + dx, y + dy))) g[y][x] = 'k'
  }
  let rects = ''
  for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
    let fill = C[g[y][x]]
    if (!fill && inside(shape, x, y)) {
      const rgb = colour(PALETTES[palette], brightness(x, y, FRAME, PORTAL.frames, STYLES[PORTAL.style]))
      fill = hex(rgb.map(c => Math.round(c * (1 - dark) + 0x15 * dark)))
    }
    if (fill) rects += `<rect x="${x}" y="${y}" width="1" height="1" fill="${fill}"/>`
  }
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" shape-rendering="crispEdges">${rects}</svg>\n`
}

if (process.argv[2] === 'preview') {
  const dir = join(root, 'build/logo-preview')
  mkdirSync(dir, { recursive: true })
  const names = ['current (ring)', ...Object.keys(VARIANTS)]
  names.forEach((name, i) => {
    if (i) writeFileSync(join(dir, `${i}.svg`), svg(VARIANTS[name]))
  })
  writeFileSync(join(dir, 'index.html'), page(names))
  console.log(`Wrote ${dir}/index.html (${names.length} logos)`)
} else {
  writeFileSync(join(root, 'showcase/logo.svg'), svg(VARIANTS[PICK]))
  console.log(`Wrote showcase/logo.svg (${PICK})`)
}

function page(names) {
  const sizes = [256, 128, 64, 32, 16]
  const card = (name, i) => {
    const src = i ? `${i}.svg` : '../../showcase/logo.svg'
    const row = bg => `<div class="row" style="background:${bg}">${sizes.map(s => `<img src="${src}" width="${s}" height="${s}">`).join('')}</div>`
    return `<div class="card${name === PICK ? ' pick' : ''}"><h2>${i}. ${name}</h2>${row('#15110d')}${row('#f4f1ea')}</div>`
  }
  return `<!DOCTYPE html>
<html lang="en-GB">
<head>
<meta charset="utf-8">
<title>Bookrooms logo with the portal swirl</title>
<style>
  body { margin: 0; padding: 24px; background: #1d1813; color: #e8dcc8; font: 15px/1.4 system-ui, sans-serif; }
  h1 { font-size: 20px; margin: 0 0 4px; }
  p { margin: 0 0 16px; color: #b7a78e; }
  .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(620px, 1fr)); gap: 16px; }
  .card { background: #211a13; border: 1px solid #3a2e22; border-radius: 8px; padding: 12px; }
  .card.pick { outline: 2px solid #e2b878; }
  .card h2 { font-size: 14px; margin: 0 0 8px; font-weight: 600; }
  .row { display: flex; gap: 16px; align-items: flex-end; padding: 12px; border-radius: 6px; margin-bottom: 8px; }
  img { image-rendering: pixelated; }
  code { color: #e2b878; }
</style>
</head>
<body>
<h1>Bookrooms logo with the portal swirl</h1>
<p>Each logo at 256, 128, 64, 32 and 16 px, on dark and on light (CurseForge and Modrinth show it small on both).
Pick one and set <code>PICK</code> in <code>tools/logo.mjs</code>. The outlined card is the current pick; card 0 is today's logo.</p>
<div class="grid">${names.map(card).join('')}</div>
</body>
</html>
`
}
