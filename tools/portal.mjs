// The portal swirl: an animated, translucent 16 x 16 texture, drawn with maths (original, not Mojang's).
//   node tools/portal.mjs           →  assets/bookrooms/textures/block/portal.png (+ .mcmeta), with PICK below
//   node tools/portal.mjs preview   →  build/portal-preview/index.html: every palette and style side by side
//
// Like the pre-1.5 game drew its nether portal: each frame, two swirls (one centred on the tile, one on
// its corners) turn a step; sine waves along their spiral arms give a brightness, which picks a colour
// from a palette and an opacity. Everything repeats smoothly every 16 pixels, so tiles join seamlessly. The frames are stacked into one strip
// and the .mcmeta tells the game to play them, a frame every FRAMETIME ticks. The alpha channel is what
// makes the block translucent: the game notices it by itself.
import { execFileSync } from 'node:child_process'
import { existsSync, mkdirSync, writeFileSync } from 'node:fs'
import { homedir } from 'node:os'
import { dirname, join } from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { deflateSync } from 'node:zlib'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const SIZE = 16

/** Colours from darkest to brightest; brightness 0 to 1 is spread across them. */
export const PALETTES = {
  bookbinding: ['#2e1a0c', '#5c3518', '#8b5a2b', '#b9824a', '#e2b878'],
  amber: ['#3a1e06', '#7a3f0c', '#b8680f', '#e89a2a', '#ffd36b'],
  paper: ['#4a3a28', '#7d6446', '#a88a62', '#d2b98c', '#f2e2bd'],
  oak: ['#1c120a', '#3b2614', '#5e3e22', '#86603a', '#b08a5c'],
}

/**
 * Shapes of swirl: arms per swirl, how tightly they wind, how strongly the arms stand out (contrast),
 * how much grain, and the opacity range.
 */
export const STYLES = {
  classic: { arms: 2, twist: 7, contrast: 0.55, grain: 0.22, alpha: [0.6, 0.9] },
  calm: { arms: 1, twist: 5, contrast: 0.45, grain: 0.14, alpha: [0.55, 0.85] },
  busy: { arms: 3, twist: 10, contrast: 0.8, grain: 0.25, alpha: [0.65, 0.92] },
}

/** What goes in the jar. */
export const PICK = { palette: 'paper', style: 'calm', frames: 32, frametime: 1, interpolate: false }

/** A fixed pseudo-random number in [0, 1) for each pixel and frame, so every run draws the same texture. */
function hash(x, y, f) {
  let h = Math.imul(x * 374761393 + y * 668265263 + f * 2147483647, 1274126177)
  h = Math.imul(h ^ (h >>> 13), 1274126177)
  return ((h ^ (h >>> 16)) >>> 0) / 4294967296
}

function rgb(hex) {
  const n = parseInt(hex.slice(1), 16)
  return [n >> 16, (n >> 8) & 255, n & 255]
}

export function colour(palette, v) {
  const stops = palette.map(rgb)
  const p = Math.min(Math.max(v, 0), 1) * (stops.length - 1)
  const i = Math.min(Math.floor(p), stops.length - 2), t = p - i
  return stops[i].map((c, k) => Math.round(c + (stops[i + 1][k] - c) * t))
}

/**
 * Brightness 0 to 1 of pixel x, y in frame f of n.
 *
 * Built only from sines and cosines that repeat every 16 pixels, so the edge of one tile carries on
 * smoothly into the next and a whole portal reads as one surface. The height field
 * psi = cos X + cos Y has a peak on the tile's corners and a dip in its middle: the two swirl
 * centres. The angle of its flow (the way water would circle round a peak or a dip) winds once
 * round each centre, so arms follow that angle, and psi itself winds them into spirals, opposite
 * ways round the two centres. The flow angle has no jumps anywhere except exactly on a centre or
 * between them, points that fall on pixel corners, never on a pixel.
 */
export function brightness(x, y, f, n, style) {
  const X = 2 * Math.PI * (x + 0.5) / SIZE, Y = 2 * Math.PI * (y + 0.5) / SIZE
  const psi = Math.cos(X) + Math.cos(Y)
  const flow = Math.atan2(Math.sin(X), -Math.sin(Y))
  // Whole turns per loop, so the last frame leads into the first.
  const turn = 2 * Math.PI * f / n
  // psi falls by 2 from a centre to the middle of an edge, so twist is still the winding from centre to edge.
  const s = Math.sin(style.arms * flow + style.twist * psi / 2 - turn) * 0.5 + 0.5
  const v = 0.5 + (s - 0.5) * style.contrast
  return v + (hash(x, y, 0) - 0.5) * style.grain + (hash(x, y, f + 1) - 0.5) * style.grain * 0.5
}

/** The whole strip as RGBA bytes: n frames of 16 x 16, top to bottom. */
function strip(paletteName, styleName, n) {
  const palette = PALETTES[paletteName], style = STYLES[styleName]
  const px = Buffer.alloc(SIZE * SIZE * n * 4)
  for (let f = 0; f < n; f++) {
    for (let y = 0; y < SIZE; y++) {
      for (let x = 0; x < SIZE; x++) {
        const v = brightness(x, y, f, n, style)
        const [r, g, b] = colour(palette, v)
        const [lo, hi] = style.alpha
        const a = Math.round(255 * (lo + (hi - lo) * Math.min(Math.max(v, 0), 1)))
        px.set([r, g, b, a], ((f * SIZE + y) * SIZE + x) * 4)
      }
    }
  }
  return png(SIZE, SIZE * n, px)
}

// ---- A minimal PNG encoder (RGBA, 8 bits) ----

const CRC = Array.from({ length: 256 }, (_, n) => {
  let c = n
  for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1
  return c >>> 0
})

function crc(buf) {
  let c = 0xffffffff
  for (const b of buf) c = CRC[(c ^ b) & 255] ^ (c >>> 8)
  return (c ^ 0xffffffff) >>> 0
}

function chunk(type, data) {
  const out = Buffer.alloc(12 + data.length)
  out.writeUInt32BE(data.length, 0)
  out.write(type, 4, 'ascii')
  data.copy(out, 8)
  out.writeUInt32BE(crc(out.subarray(4, 8 + data.length)), 8 + data.length)
  return out
}

export function png(w, h, rgba) {
  const header = Buffer.alloc(13)
  header.writeUInt32BE(w, 0)
  header.writeUInt32BE(h, 4)
  header.set([8, 6, 0, 0, 0], 8)
  const raw = Buffer.alloc(h * (w * 4 + 1))
  for (let y = 0; y < h; y++) rgba.copy(raw, y * (w * 4 + 1) + 1, y * w * 4, (y + 1) * w * 4)
  return Buffer.concat([Buffer.from([137, 80, 78, 71, 13, 10, 26, 10]), chunk('IHDR', header),
    chunk('IDAT', deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))])
}

function mcmeta({ frametime, interpolate }) {
  const animation = {}
  if (frametime !== 1) animation.frametime = frametime
  if (interpolate) animation.interpolate = true
  return JSON.stringify({ animation }, null, 2) + '\n'
}

// ---- Output (only when run, not when tools/logo.mjs imports the swirl) ----

const run = process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href
if (!run) { /* imported */ }
else if (process.argv[2] === 'preview') preview()
else {
  const dir = join(root, 'assets/bookrooms/textures/block')
  mkdirSync(dir, { recursive: true })
  writeFileSync(join(dir, 'portal.png'), strip(PICK.palette, PICK.style, PICK.frames))
  writeFileSync(join(dir, 'portal.png.mcmeta'), mcmeta(PICK))
  console.log(`Wrote ${dir}/portal.png (${PICK.palette}, ${PICK.style}, ${PICK.frames} frames)`)
}

function preview() {
  const dir = join(root, 'build/portal-preview')
  mkdirSync(dir, { recursive: true })
  const variants = []
  for (const palette of Object.keys(PALETTES)) {
    for (const style of Object.keys(STYLES)) {
      const file = `${palette}-${style}.png`
      writeFileSync(join(dir, file), strip(palette, style, PICK.frames))
      variants.push({ name: `${palette} · ${style}`, file, frames: PICK.frames })
    }
  }
  // Mojang's texture, only to compare against on this PC: copied from the game jar, never committed.
  const jar = join(homedir(), '.local/share/PrismLauncher/libraries/com/mojang/minecraft/26.4/minecraft-26.4-client.jar')
  if (existsSync(jar)) {
    writeFileSync(join(dir, 'vanilla.png'),
      execFileSync('unzip', ['-p', jar, 'assets/minecraft/textures/block/nether_portal.png']))
    variants.unshift({ name: 'vanilla nether portal', file: 'vanilla.png', frames: 32 })
  }
  writeFileSync(join(dir, 'index.html'), page(variants))
  console.log(`Wrote ${dir}/index.html (${variants.length} swirls)`)
}

function page(variants) {
  const shelf = '../../showcase/textures/bookshelf.png'
  return `<!DOCTYPE html>
<html lang="en-GB">
<head>
<meta charset="utf-8">
<title>Bookrooms portal swirls</title>
<style>
  body { margin: 0; padding: 24px; background: #15110d; color: #e8dcc8; font: 15px/1.4 system-ui, sans-serif; }
  h1 { font-size: 20px; margin: 0 0 4px; }
  p { margin: 0 0 16px; color: #b7a78e; }
  .controls { display: flex; gap: 20px; align-items: center; margin-bottom: 20px; flex-wrap: wrap; }
  .grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(740px, 1fr)); gap: 16px; }
  .card { background: #211a13; border: 1px solid #3a2e22; border-radius: 8px; padding: 12px; }
  .card.pick { outline: 2px solid #e2b878; }
  .card h2 { font-size: 14px; margin: 0 0 8px; font-weight: 600; }
  .row { display: flex; gap: 12px; align-items: flex-start; }
  .row canvas { flex: none; }
  canvas { image-rendering: pixelated; border-radius: 4px; }
  code { color: #e2b878; }
</style>
</head>
<body>
<h1>Bookrooms portal swirls</h1>
<p>Each card: a 3 × 3 patch (to check the tiles join up), a 2 × 3 portal in a bookshelf frame in the dark, and the same in daylight.
Pick one and set <code>PICK</code> in <code>tools/portal.mjs</code>. The outlined card is the current pick.</p>
<div class="controls">
  <label>Frame time <select id="ft"><option value="1">1 tick (vanilla)</option><option value="2">2 ticks</option><option value="3">3 ticks</option></select></label>
  <label><input type="checkbox" id="lerp"> Blend frames (<code>interpolate</code>)</label>
  <label><input type="checkbox" id="pause"> Pause</label>
</div>
<div class="grid" id="grid"></div>
<!-- In the page itself, so it only counts as loaded once every texture has. -->
<div hidden><img id="shelf" src="${shelf}">${variants.map(v => `<img src="${v.file}">`).join('')}</div>
<script>
const variants = ${JSON.stringify(variants)};
const pick = ${JSON.stringify(`${PICK.palette} · ${PICK.style}`)};
const shelf = document.getElementById('shelf');
const S = 16, Z = 4;
const cards = variants.map(v => {
  const card = document.createElement('div');
  card.className = 'card' + (v.name === pick ? ' pick' : '');
  card.innerHTML = '<h2>' + v.name + '</h2><div class="row"></div>';
  const row = card.querySelector('.row');
  const canvases = [[3, 3, null], [4, 5, '#0b0907'], [4, 5, '#8fb7e0']].map(([w, h, bg]) => {
    const c = document.createElement('canvas');
    c.width = w * S; c.height = h * S;
    c.style.width = w * S * Z + 'px';
    row.appendChild(c);
    return { c, ctx: c.getContext('2d'), w, h, bg };
  });
  document.getElementById('grid').appendChild(card);
  const img = document.querySelector('img[src="' + v.file + '"]');
  return { v, img, canvases };
});

function drawFrame(ctx, img, f, alpha, x, y) {
  ctx.globalAlpha = alpha;
  ctx.drawImage(img, 0, f * S, S, S, x, y, S, S);
}

function tile(ctx, img, frames, ticks, ft, lerp, x, y) {
  const step = ticks / ft, f = Math.floor(step) % frames, next = (f + 1) % frames, t = step - Math.floor(step);
  // The game blends by mixing colours; drawing the next frame on top at t is close enough for a preview.
  drawFrame(ctx, img, f, 1, x, y);
  if (lerp && t > 0) drawFrame(ctx, img, next, t, x, y);
  ctx.globalAlpha = 1;
}

let start = performance.now(), paused = 0;
function draw(now) {
  const ft = +document.getElementById('ft').value, lerp = document.getElementById('lerp').checked;
  const ticks = (document.getElementById('pause').checked ? paused : (paused = (now - start) / 50));
  for (const { v, img, canvases } of cards) {
    if (!img.complete) continue;
    for (const { ctx, c, w, h, bg } of canvases) {
      ctx.imageSmoothingEnabled = false;
      ctx.clearRect(0, 0, c.width, c.height);
      if (bg) {
        ctx.fillStyle = bg; ctx.fillRect(0, 0, c.width, c.height);
        for (let i = 0; i < w; i++) for (let j = 0; j < h; j++) {
          const inside = i > 0 && i < w - 1 && j > 0 && j < h - 1;
          if (inside) {
            // Translucent blocks show both faces in game; two layers is the honest look.
            tile(ctx, img, v.frames, ticks, ft, lerp, i * S, j * S);
            tile(ctx, img, v.frames, ticks, ft, lerp, i * S, j * S);
          } else if (shelf.complete) ctx.drawImage(shelf, i * S, j * S, S, S);
        }
      } else {
        for (let i = 0; i < w; i++) for (let j = 0; j < h; j++) tile(ctx, img, v.frames, ticks, ft, lerp, i * S, j * S);
      }
    }
  }
}
function loop(now) {
  draw(now);
  requestAnimationFrame(loop);
}
// Draw once straight away too, for anything that snapshots the page as soon as it has loaded.
addEventListener('load', () => { draw(performance.now()); requestAnimationFrame(loop); });
</script>
</body>
</html>
`
}
