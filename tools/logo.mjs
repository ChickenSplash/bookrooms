// The Bookrooms logo: a hanging lantern ringed with portal brown, as 16 x 16 pixel art (original).
//   node tools/logo.mjs   →   showcase/logo.svg (and the PNGs via magick, see docs/development.md)
import { writeFileSync } from 'node:fs'

const C = { m: '#3b3d45', M: '#5a5d68', L: '#ffb43b', l: '#ffd36b', s: '#fff3c4', o: '#8b5a2b', O: '#b07a42' }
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
const g = lantern.map(r => [...r])
for (let y = 0; y < 16; y++) for (let x = 0; x < 16; x++) {
  const d = Math.hypot(x - 7.5, y - 7.5)
  if (g[y][x] === '.' && d > 6.4 && d < 7.7) g[y][x] = (x + y) % 3 ? 'o' : 'O'
}
let rects = ''
g.forEach((row, y) => row.forEach((ch, x) => { if (C[ch]) rects += `<rect x="${x}" y="${y}" width="1" height="1" fill="${C[ch]}"/>` }))
const svg = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 16 16" shape-rendering="crispEdges">${rects}</svg>\n`
writeFileSync(new URL('../showcase/logo.svg', import.meta.url), svg)
console.log(g.map(r => r.join('')).join('\n'))
