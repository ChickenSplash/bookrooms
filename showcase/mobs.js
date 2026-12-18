'use strict';
// The mob viewers. Each mob is drawn from the game's own model file and texture (window.MODELS, made
// by tools/models.py from assets/bookrooms/entity_models), the way the game draws them: the same
// boxes, pivots and places on the texture. Only the movement is written again here, to match
// client/.../ArchivistRenderer.java and BookRenderer.java.
(() => {
  // ---------- matrices (column-major 4x4) ----------
  const M = {
    mul(a, b) { const o = new Array(16); for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) { let s = 0; for (let k = 0; k < 4; k++) s += a[k*4+r] * b[c*4+k]; o[c*4+r] = s; } return o; },
    tr: (x, y, z) => [1,0,0,0, 0,1,0,0, 0,0,1,0, x,y,z,1],
    rx(a) { const c = Math.cos(a), s = Math.sin(a); return [1,0,0,0, 0,c,s,0, 0,-s,c,0, 0,0,0,1]; },
    ry(a) { const c = Math.cos(a), s = Math.sin(a); return [c,0,-s,0, 0,1,0,0, s,0,c,0, 0,0,0,1]; },
    rz(a) { const c = Math.cos(a), s = Math.sin(a); return [c,s,0,0, -s,c,0,0, 0,0,1,0, 0,0,0,1]; },
    persp(f, asp, n, fa) { const t = 1 / Math.tan(f / 2); return [t/asp,0,0,0, 0,t,0,0, 0,0,(fa+n)/(n-fa),-1, 0,0,2*fa*n/(n-fa),0]; },
    // The game's model space (y down, feet at 24, front towards -z) stood upright with its feet at 0, facing the viewer.
    upright: [1,0,0,0, 0,-1,0,0, 0,0,-1,0, 0,24,0,1],
  };
  const rad = d => d * Math.PI / 180;
  const ease = t => t < 0 ? 0 : t > 1 ? 1 : t * t * (3 - 2 * t);

  // ---------- movement: angles in degrees as the game's renderers write them (about x as the game has it, y and z the other way) ----------
  const set = (p, name, x = 0, y = 0, z = 0) => { p[name].rot = [rad(x), -rad(y), -rad(z)]; };
  const stand = (p, t, hunch = 14) => {
    const b = Math.sin(t * 1.6);
    p.all.pivot = [0, 24, 0];
    set(p, 'torso', hunch + b * 1.2); set(p, 'head', -hunch * 0.6 + b * 1.5, Math.sin(t * 0.5) * 6); set(p, 'cover');
    set(p, 'arm_l', -hunch + 3 + b, 0, -3); set(p, 'arm_r', -hunch + 3 - b, 0, 3); set(p, 'leg_l'); set(p, 'leg_r'); set(p, 'robe');
  };
  const flap = (speed, from, to) => (p, t) => {
    const a = from + (to - from) * (0.5 + 0.5 * Math.sin(t * speed));
    p.upper.rot = [-a, 0, 0]; p.lower.rot = [a, 0, 0];
    // The loose pages: nearer the middle than their halves, and a little behind them.
    const lift = a - Math.min(0.45 * (from + (to - from) * (0.5 + 0.5 * Math.sin(t * speed - 0.6))), a - 0.05);
    p.leaf_upper.rot = [lift, 0, 0]; p.leaf_lower.rot = [-lift, 0, 0];
    p.book.pivot = [0, 20 - Math.sin(t * 2.2) * 1.2, 0]; p.book.rot = [rad(Math.sin(t * 1.3) * 6), 0, rad(Math.sin(t * 0.9) * 5)];
  };
  const mobs = {
    archivist: { camera: { distance: 125, height: 25 }, poses: {
      Idle: stand,
      Walk(p, t) { stand(p, t, 20); const s = Math.sin(t * 5); set(p, 'leg_l', s * 14); set(p, 'leg_r', -s * 14); set(p, 'arm_l', -17 - s * 16, 0, -3); set(p, 'arm_r', -17 + s * 16, 0, 3); p.all.pivot = [0, 24 - Math.abs(Math.cos(t * 5)) * 0.8, 0]; },
      Crawl(p, t) {
        stand(p, t, 0); const s = Math.sin(t * 4), back = 54, liftA = Math.max(0, Math.cos(t * 4)), liftB = Math.max(0, -Math.cos(t * 4));
        set(p, 'torso', 84 + s * 2, 0, s * 3); set(p, 'head', -76, s * 5); set(p, 'robe', back);
        set(p, 'leg_l', back + s * 13 + liftB * 7); set(p, 'leg_r', back - s * 13 + liftA * 7);
        set(p, 'arm_l', -136 - s * 16 - liftA * 9, 0, -4); set(p, 'arm_r', -136 + s * 16 - liftB * 9, 0, 4);
        p.all.pivot = [0, 24 + 30 - 30 * Math.cos(rad(back)), 6];
      },
      Attack(p, t) {
        const q = t % 2.4, open = ease(q / 0.35) * (1 - ease((q - 1.6) / 0.5)), hit = ease((q - 0.6) / 0.18) * (1 - ease((q - 0.85) / 0.5));
        stand(p, t, 14 + open * 6 + hit * 12); set(p, 'cover', 0, open * 115); set(p, 'head', -8 - hit * 8);
        set(p, 'arm_l', -20 - open * 95 - hit * 30, 0, -3 - open * 8); set(p, 'arm_r', -20 - open * 95 - hit * 30, 0, 3 + open * 8);
        p.all.pivot = [0, 24, -hit * 7];
      },
      Summon(p, t) {
        const q = t % 3.2, cast = ease(q / 0.5) * (1 - ease((q - 1.6) / 0.6));
        stand(p, t); set(p, 'cover', 0, cast * 115); set(p, 'head', -8 - cast * 18);
        set(p, 'arm_l', -11 - cast * 154, 0, -3 - cast * 22); set(p, 'arm_r', -11 - cast * 154, 0, 3 + cast * 22);
      },
    } },
    book: { camera: { distance: 42, height: 4 }, poses: { Fly: flap(9, 0.25, 1.35), Angry: flap(18, 0.2, 1.5) } },
  };

  // ---------- one viewer per mob on the page: a canvas, its pose buttons, drag to turn and tilt ----------
  function viewer(box, mob, model, image) {
    const canvas = box.querySelector('canvas'), gl = canvas.getContext('webgl', { antialias: true, alpha: true, premultipliedAlpha: false });
    if (!gl) { box.classList.add('no-gl'); return; }
    const sh = (type, src) => { const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s); return s; };
    const prog = gl.createProgram();
    gl.attachShader(prog, sh(gl.VERTEX_SHADER, 'attribute vec3 p; attribute vec2 uv; attribute float l; uniform mat4 m; varying vec2 v; varying float w; void main(){ v = uv; w = l; gl_Position = m * vec4(p, 1.0); }'));
    gl.attachShader(prog, sh(gl.FRAGMENT_SHADER, 'precision mediump float; varying vec2 v; varying float w; uniform sampler2D t; void main(){ vec4 c = texture2D(t, v); if (c.a < 0.1) discard; gl_FragColor = vec4(c.rgb * w, 1.0); }'));
    gl.linkProgram(prog); gl.useProgram(prog);
    const loc = { p: gl.getAttribLocation(prog, 'p'), uv: gl.getAttribLocation(prog, 'uv'), l: gl.getAttribLocation(prog, 'l'), m: gl.getUniformLocation(prog, 'm') };
    gl.enable(gl.DEPTH_TEST);
    gl.bindTexture(gl.TEXTURE_2D, gl.createTexture()); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, image);
    for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);

    // A box's six faces, as the game makes them (ModelPart.Cube): which corners, which rectangle of the texture, and a fixed light per side.
    const [tw, th] = model.size, parts = {};
    function build(part) {
      const v = [];
      for (const { uv: [u, t], from: [x0, y0, z0], size: [w, h, d], faces: only } of part.boxes) {
        const x1 = x0 + w, y1 = y0 + h, z1 = z0 + d;
        const c = [[x0,y0,z0], [x1,y0,z0], [x1,y1,z0], [x0,y1,z0], [x0,y0,z1], [x1,y0,z1], [x1,y1,z1], [x0,y1,z1]];
        const faces = [
          [[5, 4, 0, 1], u + d, t, u + d + w, t + d, 0.92],                     // the top (the game's y runs down)
          [[2, 3, 7, 6], u + d + w, t + d, u + d + w + w, t, 0.5],              // underneath
          [[0, 4, 7, 3], u, t + d, u + d, t + d + h, 0.78],                     // one side
          [[1, 0, 3, 2], u + d, t + d, u + d + w, t + d + h, 1],                // the front
          [[5, 1, 2, 6], u + d + w, t + d, u + d + w + d, t + d + h, 0.78],     // the other side
          [[4, 5, 6, 7], u + d + w + d, t + d, u + d + w + d + w, t + d + h, 0.62], // the back
        ];
        // The game's names for the six, in this order; a flat sheet names the one it draws.
        const names = ['down', 'up', 'west', 'north', 'east', 'south'];
        for (const [n, [corners, u0, v0, u1, v1, light]] of faces.entries()) {
          if (only && !only.includes(names[n])) continue;
          const at = [[u1, v0], [u0, v0], [u0, v1], [u1, v1]];
          for (const i of [0, 1, 2, 0, 2, 3]) v.push(...c[corners[i]], at[i][0] / tw, at[i][1] / th, light);
        }
      }
      const node = { pivot: [...part.pivot], rot: [0, 0, 0], count: v.length / 6, buf: gl.createBuffer(), kids: part.children.map(build) };
      gl.bindBuffer(gl.ARRAY_BUFFER, node.buf); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(v), gl.STATIC_DRAW);
      return parts[part.name] = node;
    }
    const roots = model.parts.map(build);
    function draw(n, parent) {
      let m = M.mul(parent, M.tr(...n.pivot));
      m = M.mul(M.mul(M.mul(m, M.rz(n.rot[2])), M.ry(n.rot[1])), M.rx(n.rot[0]));
      if (n.count) {
        gl.uniformMatrix4fv(loc.m, false, new Float32Array(m));
        gl.bindBuffer(gl.ARRAY_BUFFER, n.buf);
        for (const [a, size, offset] of [[loc.p, 3, 0], [loc.uv, 2, 12], [loc.l, 1, 20]]) { gl.enableVertexAttribArray(a); gl.vertexAttribPointer(a, size, gl.FLOAT, false, 24, offset); }
        gl.drawArrays(gl.TRIANGLES, 0, n.count);
      }
      n.kids.forEach(k => draw(k, m));
    }

    const view = { turn: -30, tilt: 10, zoom: 1 }, buttons = [...box.querySelectorAll('[data-pose]')];
    let pose = buttons[0].dataset.pose;
    for (const b of buttons) b.addEventListener('click', () => { pose = b.dataset.pose; buttons.forEach(o => o.setAttribute('aria-pressed', o === b)); });
    // Zoom: the + and - buttons, a pinch (two fingers, or a trackpad, which arrives as a wheel with Ctrl held). A plain wheel still scrolls the page.
    const zoom = by => { view.zoom = Math.max(0.5, Math.min(4, view.zoom * by)); };
    for (const b of box.querySelectorAll('[data-zoom]')) b.addEventListener('click', () => zoom(+b.dataset.zoom));
    canvas.addEventListener('wheel', e => { if (!e.ctrlKey) return; e.preventDefault(); zoom(Math.exp(-e.deltaY * 0.01)); }, { passive: false });
    const fingers = new Map(), gap = () => { const [a, b] = [...fingers.values()]; return Math.hypot(a[0] - b[0], a[1] - b[1]); };
    canvas.addEventListener('pointerdown', e => { fingers.set(e.pointerId, [e.clientX, e.clientY]); canvas.setPointerCapture(e.pointerId); });
    for (const end of ['pointerup', 'pointercancel']) canvas.addEventListener(end, e => { fingers.delete(e.pointerId); });
    canvas.addEventListener('pointermove', e => {
      const was = fingers.get(e.pointerId);
      if (!was) return;
      if (fingers.size === 2) { const before = gap(); fingers.set(e.pointerId, [e.clientX, e.clientY]); zoom(gap() / before); return; }
      fingers.set(e.pointerId, [e.clientX, e.clientY]);
      view.turn += (e.clientX - was[0]) * 0.5; view.tilt = Math.max(-90, Math.min(90, view.tilt + (e.clientY - was[1]) * 0.4));
    });

    // Only drawn while it is on screen; one still frame for people who ask for less motion.
    let visible = false; const still = matchMedia('(prefers-reduced-motion: reduce)');
    new IntersectionObserver(es => { visible = es[0].isIntersecting; }).observe(canvas);
    function frame(ms) {
      requestAnimationFrame(frame);
      if (!visible) return;
      const w = Math.round(canvas.clientWidth * devicePixelRatio), h = Math.round(canvas.clientHeight * devicePixelRatio);
      if (canvas.width !== w || canvas.height !== h) { canvas.width = w; canvas.height = h; }
      gl.viewport(0, 0, w, h); gl.clearColor(0, 0, 0, 0); gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
      mob.poses[pose](parts, still.matches ? 0.75 : ms / 1000);
      const far = mob.camera.distance * (w < h ? h / w : 1) / view.zoom;
      let m = M.mul(M.persp(rad(35), w / h, 1, 1000), M.tr(0, 0, -far));
      m = M.mul(M.mul(M.mul(M.mul(m, M.rx(rad(view.tilt))), M.ry(rad(view.turn))), M.tr(0, -mob.camera.height, 0)), M.upright);
      roots.forEach(r => draw(r, m));
    }
    requestAnimationFrame(frame);
  }

  for (const box of document.querySelectorAll('[data-mob]')) {
    const name = box.dataset.mob, model = window.MODELS && window.MODELS[name], image = new Image();
    if (!model) { box.classList.add('no-gl'); continue; }
    const egg = box.querySelector('.egg');
    if (egg) egg.src = model.egg;
    image.onload = () => viewer(box, mobs[name], model, image);
    image.src = model.image;
  }

  // One mob at a time, with arrows either side and a dot each, going round at the ends.
  // (The wiki shows them all at once, with no dots: nothing to do there.)
  const all = [...document.querySelectorAll('[data-mob]')], dots = document.getElementById('mob-dots');
  if (!dots) return;
  let at = 0;
  const go = i => { at = (i + all.length) % all.length; all.forEach((m, n) => { m.hidden = n !== at; }); [...dots.children].forEach((d, n) => d.setAttribute('aria-current', n === at)); };
  all.forEach((m, n) => { const d = document.createElement('button'); d.type = 'button'; d.setAttribute('aria-label', m.querySelector('h2').textContent); d.onclick = () => go(n); dots.append(d); });
  document.querySelector('.mobs .prev').onclick = () => go(at - 1);
  document.querySelector('.mobs .next').onclick = () => go(at + 1);
  go(0);
})();
