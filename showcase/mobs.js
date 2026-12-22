'use strict';
// The mob viewers. Each mob is drawn from the game's own model file and texture (window.MODELS, made
// by tools/models.py from assets/bookrooms/entity_models), the way the game draws them: the same
// boxes, pivots and places on the texture. Only the movement is written again here, to match
// client/.../ArchivistRenderer.java and BookRenderer.java. The Chainwarden, the Marionette and the
// Soulwick move by the code of their design pages (window.RIGS, copied into models.js), which is the twin of their renderers.
(() => {
  // ---------- matrices (column-major 4x4) ----------
  const M = {
    mul(a, b) { const o = new Array(16); for (let c = 0; c < 4; c++) for (let r = 0; r < 4; r++) { let s = 0; for (let k = 0; k < 4; k++) s += a[k*4+r] * b[c*4+k]; o[c*4+r] = s; } return o; },
    tr: (x, y, z) => [1,0,0,0, 0,1,0,0, 0,0,1,0, x,y,z,1],
    sc: (x, y, z) => [x,0,0,0, 0,y,0,0, 0,0,z,0, 0,0,0,1],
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
  // ---------- the lantern mobs: what the server would be doing, tick by tick (20 a second), handed to their own movement ----------
  const R = window.RIGS || {}, between = (q, from, length) => q >= from && q < from + length ? q - from : -1;
  // The Chainwarden's and the Soulwick's movement writes the game's own fields on each part (x, xRot, xScale, visible).
  const posed = (p, pose, s) => {
    for (const n of Object.values(p)) { [n.x, n.y, n.z] = n.home; n.xRot = n.yRot = n.zRot = 0; n.xScale = n.yScale = n.zScale = 1; n.visible = true; }
    pose(p, s);
    for (const n of Object.values(p)) { n.pivot = [n.x, n.y, n.z]; n.rot = [n.xRot, n.yRot, n.zRot]; n.scale = [n.xScale, n.yScale, n.zScale]; }
  };
  const warden = at => (p, t) => {
    const C = R.chainwarden, q = t * 20;
    const s = { age: q, walkPos: 0, walkSpeed: 0, kind: C.NORMAL, kindTime: 0, slam: -1, pull: -1, pullX: 0, pullY: -16, pullZ: -44, anchor: 64, headYaw: 0, headPitch: 0 };
    at(s, q, C);
    posed(p, C.pose, s);
  };
  // The Marionette's fills a row a part (pivot, degrees, scale) and says how long its chain is. It hangs from a ceiling 4 blocks up.
  const ROOM = 4, rows = Array.from({ length: 21 }, () => new Array(9).fill(0)), smooth = x => ease(x);
  const reelTicks = 44, unfoldAt = reel => Math.max(0, Math.min(1, reel / reelTicks)), heightAt = reel => ROOM - 1 - 2 * unfoldAt(reel) - (ROOM - 3) * smooth(reel / reelTicks);
  const puppet = at => (p, t) => {
    const P = R.marionette, q = t * 20;
    const f = { y: 0, unfold: 1, state: P.NORMAL, t: q, strike: -1, aggro: 0, walkPos: 0, walkSpeed: 0, ...at(q, P) };
    const chain = P.pose(rows, (ROOM - f.y) * 16, f.unfold, f.state, f.t, q, f.walkPos, f.walkSpeed, f.strike, f.aggro, 0, 0, 0);
    for (let i = 0; i < P.PARTS; i++) { const n = p[P.NAMES[i]], r = rows[i]; n.pivot = [r[0], r[1], r[2]]; n.rot = [rad(r[3]), rad(r[4]), rad(r[5])]; n.scale = [r[6], r[7], r[8]]; }
    p.all.pivot = [0, 24 - f.y * 16, 0];
    p.lamp.links = Math.ceil(Math.max(0, chain - 0.01) / 16); p.lamp.frame = Math.floor(q / 8) % 3;
  };
  const wraith = at => (p, t) => {
    const W = R.soulwick, q = t * 20;
    const s = { age: q, walkPos: 0, walkSpeed: 0, kind: W.NORMAL, kindTime: 0, slash: -1, aggro: 0, hurt: 0, death: 0, headYaw: 0, headPitch: 0 };
    at(s, q, W);
    posed(p, W.pose, s);
    p.all.burn = W.burn(s);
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
    chainwarden: { camera: { distance: 128, height: 21 }, poses: {
      Idle: warden((s, q) => { s.headYaw = Math.sin(q / 23) * 28; s.headPitch = Math.sin(q / 37) * 6; }),
      Walk: warden((s, q) => { s.walkSpeed = 0.42; s.walkPos = q * 0.42; }),
      Slam: warden((s, q, C) => { s.slam = between(q % 50, 10, C.SLAM_TICKS); }),
      'Chain pull': warden((s, q, C) => {
        // What it pulls stands in front of it, and is dragged in while the chain holds.
        const a = q % 60 - 10; s.pull = a >= 0 && a < C.PULL_TICKS ? a : -1;
        s.pullZ = -(44 - 14 * ease((a - C.PULL_HIT) / (C.PULL_DRAG_END - C.PULL_HIT)));
      }),
      // Down into a lantern standing on the floor, and out of it again as it does when it wakes.
      Fold: warden((s, q, C) => {
        const c = q % 150;
        if (c < 20) return;
        if (c < 80) { s.kind = C.SETTLING; s.kindTime = Math.min(C.SETTLE_TICKS, c - 20); }
        else if (c < 80 + C.UNFOLD_TICKS) { s.kind = C.UNFOLDING; s.kindTime = c - 80; }
      }),
    } },
    soulwick: { camera: { distance: 100, height: 17 }, poses: {
      Idle: wraith((s, q) => { s.headYaw = Math.sin(q / 29) * 30; }),
      Drift: wraith((s, q) => { s.walkSpeed = 0.42; s.walkPos = q * 0.42; }),
      // It sees prey, comes after it with its arms up, and claws it.
      Claw: wraith((s, q, W) => { s.aggro = 1; s.slash = between(q % 44, 14, W.SLASH_TICKS); }),
      // Down into a lantern on the floor, and out of it again as it does when it wakes.
      Fold: wraith((s, q, W) => {
        const c = q % 140;
        if (c < 20) return;
        if (c < 70) { s.kind = W.SETTLING; s.kindTime = Math.min(W.SETTLE_TICKS, c - 20); }
        else if (c < 70 + W.EMERGE_TICKS) { s.kind = W.EMERGING; s.kindTime = c - 70; }
      }),
    } },
    marionette: { camera: { distance: 160, height: 36 }, poses: {
      Idle: puppet(() => ({})),
      Move: puppet(q => ({ aggro: 1, walkSpeed: 0.85, walkPos: q * 0.85 })),
      Strike: puppet(q => { const c = q % 44; return { aggro: 1, strike: c >= 8 && c < 24 ? (c - 8) / 16 : -1 }; }),
      // It takes hold, reels itself up a block (all this ceiling allows), shakes, throws, and comes back down.
      Hoist: puppet((q, P) => {
        let c = q % 84; const up = ROOM - 3;
        if (c < 8) return { t: c, state: P.GRABBING, aggro: 1 };
        if ((c -= 8) < 16) return { t: c, state: P.LIFTING, aggro: 1, y: Math.min(up, 0.12 * c) };
        if ((c -= 16) < 10) return { t: c, state: P.HOLDING, aggro: 1, y: up };
        if ((c -= 10) < 10) return { t: c, state: P.THROWING, aggro: 1, y: up };
        return { aggro: 1, y: Math.max(0, up - 0.3 * (c - 10)) };
      }),
      // Folded away into its lantern at the ceiling, and out again.
      Fold: puppet((q, P) => {
        const c = q % 190, reel = c < 20 ? reelTicks : c < 64 ? reelTicks - (c - 20) : c < 100 ? 0 : Math.min(reelTicks, c - 100);
        return { state: c < 100 ? P.RETURNING : P.WAKING, y: heightAt(reel), unfold: unfoldAt(reel) };
      }),
    } },
  };

  // ---------- one viewer per mob on the page: a canvas, its pose buttons, drag to turn and tilt ----------
  function viewer(box, mob, model, image) {
    const canvas = box.querySelector('canvas'), gl = canvas.getContext('webgl', { antialias: true, alpha: true, premultipliedAlpha: false });
    if (!gl) { box.classList.add('no-gl'); return; }
    const sh = (type, src) => { const s = gl.createShader(type); gl.shaderSource(s, src); gl.compileShader(s); return s; };
    const prog = gl.createProgram();
    gl.attachShader(prog, sh(gl.VERTEX_SHADER, 'attribute vec3 p; attribute vec2 uv; attribute float l; uniform mat4 m; uniform vec2 shift; varying vec2 v; varying float w; void main(){ v = uv + shift; w = l; gl_Position = m * vec4(p, 1.0); }'));
    gl.attachShader(prog, sh(gl.FRAGMENT_SHADER, 'precision mediump float; varying vec2 v; varying float w; uniform sampler2D t; uniform float unlit, burn; void main(){ vec4 c = texture2D(t, v); if (c.a < 0.02) discard; gl_FragColor = vec4(c.rgb * mix(w, 1.0, unlit), mix(1.0, c.a * burn, unlit)); }'));
    gl.linkProgram(prog); gl.useProgram(prog);
    const loc = { p: gl.getAttribLocation(prog, 'p'), uv: gl.getAttribLocation(prog, 'uv'), l: gl.getAttribLocation(prog, 'l'), m: gl.getUniformLocation(prog, 'm'), shift: gl.getUniformLocation(prog, 'shift'), unlit: gl.getUniformLocation(prog, 'unlit'), burn: gl.getUniformLocation(prog, 'burn') };
    // What glows only faintly is laid over what is under it (the canvas itself stays solid there).
    gl.blendFuncSeparate(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA, gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    gl.enable(gl.DEPTH_TEST); gl.depthFunc(gl.LEQUAL);
    function texture(source) {
      const t = gl.createTexture(); gl.bindTexture(gl.TEXTURE_2D, t); gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, source);
      for (const [k, v] of [[gl.TEXTURE_MIN_FILTER, gl.NEAREST], [gl.TEXTURE_MAG_FILTER, gl.NEAREST], [gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE], [gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE]]) gl.texParameteri(gl.TEXTURE_2D, k, v);
      return t;
    }
    // The skin, and what some mobs have besides: what glows, and the game's lantern and chain. Those come when they have loaded.
    const skin = texture(image), more = {};
    for (const [name, src] of Object.entries({ glow: model.glow, ...model.blocks })) if (src) { const i = new Image(); i.onload = () => { more[name] = texture(i); }; i.src = src; }
    const mesh = v => { const buf = gl.createBuffer(); gl.bindBuffer(gl.ARRAY_BUFFER, buf); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(v), gl.STATIC_DRAW); return { buf, count: v.length / 6 }; };
    function show(me, m, tex, shift = 0) {
      gl.bindTexture(gl.TEXTURE_2D, tex); gl.uniform2f(loc.shift, 0, shift); gl.uniformMatrix4fv(loc.m, false, new Float32Array(m));
      gl.bindBuffer(gl.ARRAY_BUFFER, me.buf);
      for (const [a, size, offset] of [[loc.p, 3, 0], [loc.uv, 2, 12], [loc.l, 1, 20]]) { gl.enableVertexAttribArray(a); gl.vertexAttribPointer(a, size, gl.FLOAT, false, 24, offset); }
      gl.drawArrays(gl.TRIANGLES, 0, me.count);
    }
    // A block model's elements (the game's JSON, block pixels with y up), as the game draws them inside a mob: centred on a part's pivot, standing up from it.
    function block(elements, textureHeight) {
      const v = [], light = { up: 1, down: 0.5, north: 0.8, south: 0.8, west: 0.6, east: 0.6 };
      for (const { from: [x0, y0, z0], to: [x1, y1, z1], turn, faces } of elements) {
        const corners = {
          north: [[x1, y1, z0], [x1, y0, z0], [x0, y0, z0], [x0, y1, z0]], south: [[x0, y1, z1], [x0, y0, z1], [x1, y0, z1], [x1, y1, z1]],
          west: [[x0, y1, z0], [x0, y0, z0], [x0, y0, z1], [x0, y1, z1]], east: [[x1, y1, z1], [x1, y0, z1], [x1, y0, z0], [x1, y1, z0]],
          up: [[x0, y1, z0], [x0, y1, z1], [x1, y1, z1], [x1, y1, z0]], down: [[x0, y0, z1], [x0, y0, z0], [x1, y0, z0], [x1, y0, z1]],
        };
        for (const [name, [u0, v0, u1, v1]] of Object.entries(faces)) {
          const at = [[u0, v0], [u0, v1], [u1, v1], [u1, v0]];
          for (const i of [0, 1, 2, 0, 2, 3]) {
            let [x, y, z] = corners[name][i];
            x -= 8; z -= 8;
            if (turn) { const c = Math.cos(rad(turn)), s = Math.sin(rad(turn)); [x, z] = [x * c + z * s, -x * s + z * c]; }
            v.push(-x, -y, z, at[i][0] / 16, at[i][1] / textureHeight, turn ? 1 : light[name]);
          }
        }
      }
      return mesh(v);
    }
    const blocks = model.blocks && {
      lantern: block([
        { from: [5, 1, 5], to: [11, 8, 11], faces: { down: [0, 9, 6, 15], up: [0, 9, 6, 15], north: [0, 2, 6, 9], south: [0, 2, 6, 9], west: [0, 2, 6, 9], east: [0, 2, 6, 9] } },
        { from: [6, 8, 6], to: [10, 10, 10], faces: { down: [1, 10, 5, 14], up: [1, 10, 5, 14], north: [1, 0, 5, 2], south: [1, 0, 5, 2], west: [1, 0, 5, 2], east: [1, 0, 5, 2] } },
        { from: [6.5, 11, 8], to: [9.5, 15, 8], turn: 45, faces: { north: [14, 1, 11, 5], south: [11, 1, 14, 5] } },
        { from: [8, 10, 6.5], to: [8, 16, 9.5], turn: 45, faces: { west: [14, 6, 11, 12], east: [11, 6, 14, 12] } }], 48),
      chain: block([
        { from: [6.5, 0, 8], to: [9.5, 16, 8], turn: 45, faces: { north: [3, 0, 0, 16], south: [0, 0, 3, 16] } },
        { from: [8, 0, 6.5], to: [8, 16, 9.5], turn: 45, faces: { west: [6, 0, 3, 16], east: [3, 0, 6, 16] } }], 16),
    };

    // A box's six faces, as the game makes them (ModelPart.Cube): which corners, which rectangle of the texture, and a fixed light per side.
    const parts = {};
    function build(part, [tw, th] = model.size, named = parts) {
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
      const node = { home: [...part.pivot], pivot: [...part.pivot], rot: [0, 0, 0], scale: [1, 1, 1], visible: true, ...mesh(v), kids: part.children.map(p => build(p, [tw, th], named)) };
      return named[part.name] = node;
    }
    const roots = model.parts.map(p => build(p));
    // Armour: a second model with the same parts, moved the same way, in the kind the menu beside the poses says ('' for none).
    const worn = {}, plates = model.armor ? model.armor.parts.map(p => build(p, model.armor.size, worn)) : [], menu = box.querySelector('[data-armor]');
    let armor = null;
    const dress = () => {
      const kind = menu.value;
      if (!kind) { armor = null; return; }
      const i = new Image(); i.onload = () => { if (menu.value === kind) armor = texture(i); }; i.src = model.armor.images[kind];
    };
    if (menu && model.armor) { menu.addEventListener('change', dress); dress(); }
    function draw(n, parent, tex) {
      if (!n.visible) return;
      let m = M.mul(parent, M.tr(...n.pivot));
      m = M.mul(M.mul(M.mul(M.mul(m, M.rz(n.rot[2])), M.ry(n.rot[1])), M.rx(n.rot[0])), M.sc(...n.scale));
      n.world = m;
      if (n.count && (n.scale[0] > 0.001 || n.scale[1] > 0.001)) show(n, m, tex);
      n.kids.forEach(k => draw(k, m, tex));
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
      const now = still.matches ? 0.75 : ms / 1000;
      mob.poses[pose](parts, now);
      if (armor) mob.poses[pose](worn, now);
      const far = mob.camera.distance * (w < h ? h / w : 1) / view.zoom;
      let m = M.mul(M.persp(rad(35), w / h, 1, 1000), M.tr(0, 0, -far));
      m = M.mul(M.mul(M.mul(M.mul(m, M.rx(rad(view.tilt))), M.ry(rad(view.turn))), M.tr(0, -mob.camera.height, 0)), M.upright);
      gl.uniform1f(loc.unlit, 0);
      roots.forEach(r => draw(r, m, skin));
      if (armor) plates.forEach(r => draw(r, m, armor));
      // What glows is drawn again over the rest, at full brightness.
      if (more.glow) {
        gl.uniform1f(loc.unlit, 1); gl.uniform1f(loc.burn, parts.all && parts.all.burn !== undefined ? parts.all.burn : 1); gl.enable(gl.BLEND);
        roots.forEach(r => draw(r, m, more.glow));
        gl.disable(gl.BLEND); gl.uniform1f(loc.unlit, 0);
      }
      // The game's own lantern, standing up from the lamp's pivot, and its chain above it, a block at a time.
      if (blocks && more.lantern && more.chain && parts.lamp.world) {
        show(blocks.lantern, parts.lamp.world, more.lantern, (parts.lamp.frame || 0) / 3);
        for (let i = 0; i < (parts.lamp.links || 0); i++) show(blocks.chain, M.mul(parts.lamp.world, M.tr(0, -16 * (i + 1), 0)), more.chain);
      }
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
