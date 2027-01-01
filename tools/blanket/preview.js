// 앱의 BlanketRenderer.kt와 같은 셰이더를 같은 순서로 그린다. 한쪽을 고치면 다른 쪽도 고친다.
const say = t => { const p = document.createElement('pre'); p.textContent = t; document.body.append(p); };
window.onerror = (m, s, l, c) => say(m + ' ' + l + ':' + c);
function shot(o) {
  const W = o.w, H = o.h, cv = document.createElement('canvas'); cv.width = W; cv.height = H; document.body.append(cv);
  const gl = cv.getContext('webgl2', { antialias: false, alpha: false, preserveDrawingBuffer: true }); if (!gl) return say('WebGL2 없음');
  const head = '#version 300 es\nprecision highp float;precision highp int;\n' + SRC['common.glsl'];
  const program = (v, f, sheet) => { const p = gl.createProgram();
    for (const [t, n] of [[gl.VERTEX_SHADER, v], [gl.FRAGMENT_SHADER, f]]) { const s = gl.createShader(t); gl.shaderSource(s, head + (sheet ? SRC['sheet.glsl'] : '') + SRC[n]); gl.compileShader(s); if (!gl.getShaderParameter(s, gl.COMPILE_STATUS)) say(n + ': ' + gl.getShaderInfoLog(s)); gl.attachShader(p, s); }
    gl.linkProgram(p); if (!gl.getProgramParameter(p, gl.LINK_STATUS)) say(v + '+' + f + ': ' + gl.getProgramInfoLog(p)); return p; };
  const quilt = program('full.vert', 'quilt.frag'), shade = program('shade.vert', 'shade.frag', 1), print = program('print.vert', 'print.frag', 1), prop = program('prop.vert', 'prop.frag', 1), propshade = program('prop.vert', 'propshade.frag', 1);
  const tex = {}; const texture = (name, repeat) => { if (tex[name]) return tex[name]; const im = document.getElementById(name); const t = gl.createTexture(); gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, t); gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, true);
    gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, im); gl.generateMipmap(gl.TEXTURE_2D); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR_MIPMAP_LINEAR); gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    for (const k of [gl.TEXTURE_WRAP_S, gl.TEXTURE_WRAP_T]) gl.texParameteri(gl.TEXTURE_2D, k, repeat ? gl.REPEAT : gl.CLAMP_TO_EDGE); return tex[name] = { t, w: im.naturalWidth, h: im.naturalHeight }; };
  const sun = texture('sun'), cloth = texture('quilt', 1); gl.activeTexture(gl.TEXTURE1); gl.bindTexture(gl.TEXTURE_2D, sun.t);
  const NX = 24, NY = 32, grid = []; const at = (i, j) => [i / NX * 2 - 1, j / NY * 2 - 1];
  for (let j = 0; j < NY; j++) for (let i = 0; i < NX; i++) for (const [a, b] of [[0, 0], [1, 0], [0, 1], [1, 0], [1, 1], [0, 1]]) grid.push(...at(i + a, j + b));
  const va = gl.createVertexArray(), none = gl.createVertexArray(), vb = gl.createBuffer(); gl.bindVertexArray(va); gl.bindBuffer(gl.ARRAY_BUFFER, vb); gl.bufferData(gl.ARRAY_BUFFER, new Float32Array(grid), gl.STATIC_DRAW); gl.enableVertexAttribArray(0); gl.vertexAttribPointer(0, 2, gl.FLOAT, false, 0, 0);
  const dp = o.dp, use = p => { gl.useProgram(p); const u = n => gl.getUniformLocation(p, n); gl.uniform2f(u('uRes'), W, H); gl.uniform1f(u('uDp'), dp); gl.uniform2f(u('uScroll'), 0, o.scroll || 0); gl.uniform1f(u('uNight'), o.night || 0); gl.uniform1f(u('uTime'), o.t || 0); gl.uniform4f(u('uGlow'), ...(o.glow ? [o.glow[0] * W, o.glow[1] * H, o.glow[2] * W, o.glow[3]] : [0, 0, 1, 0])); gl.uniform1i(u('uSun'), 1); gl.uniform1i(u('uQuilt'), 0); gl.uniform1i(u('uPhoto'), 0); return u; };
  const sheet = (u, s, hw, hh) => { gl.uniform4f(u('uPose'), s.x * W, s.y * H, (s.z || 0) * dp, (s.rot || 0) * Math.PI / 180); gl.uniform2f(u('uSize'), hw, hh); const b = s.bend || [0, 0, 0]; gl.uniform4f(u('uBend'), Math.cos(b[0] * Math.PI / 180), Math.sin(b[0] * Math.PI / 180), b[1] * dp, (b[2] || 0) * dp); gl.uniform2f(u('uTilt'), (s.tilt?.[0] || 0) * dp, (s.tilt?.[1] || 0) * dp); const c = s.curl || [1, 1, 0.5, 0]; gl.uniform4f(u('uCurl'), c[0], c[1], c[2], c[3] * dp); gl.uniform1f(u('uFade'), s.fade ?? 1); };
  const photo = t => { gl.activeTexture(gl.TEXTURE0); gl.bindTexture(gl.TEXTURE_2D, t.t); };
  gl.viewport(0, 0, W, H); gl.disable(gl.DEPTH_TEST); gl.bindVertexArray(none); use(quilt); photo(cloth); gl.drawArrays(gl.TRIANGLES, 0, 3); gl.enable(gl.BLEND);
  for (const s of o.items) {
    const t = texture(s.img), wide = s.w * W;
    if (s.prop) {
      const hw = wide / 2, hh = hw * t.h / t.w; gl.bindVertexArray(none); photo(t); gl.blendFunc(gl.DST_COLOR, gl.ZERO); let u = use(propshade); sheet(u, s, hw, hh); gl.uniform1f(u('uGrow'), 1.5); gl.uniform1f(u('uTall'), (s.tall || 10) * dp); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
      gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA); u = use(prop); sheet(u, s, hw, hh); gl.uniform1f(u('uGrow'), 1); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4); continue;
    }
    const b = Math.min(wide, wide * t.h / t.w) * 0.038, hw = wide / 2, hh = (wide - 2 * b) * t.h / t.w / 2 + b;
    gl.bindVertexArray(none); gl.blendFunc(gl.DST_COLOR, gl.ZERO); let u = use(shade); sheet(u, s, hw, hh); gl.drawArrays(gl.TRIANGLE_STRIP, 0, 4);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA); gl.bindVertexArray(va); photo(t); u = use(print); sheet(u, s, hw, hh); gl.uniform4f(u('uCrop'), 0, 0, 1, 1); gl.uniform1f(u('uBorder'), b); gl.uniform1f(u('uHas'), 1); gl.drawArrays(gl.TRIANGLES, 0, NX * NY * 6);
  }
  const e = gl.getError(); if (e) say('GL 오류 ' + e);
}
window.onload = () => SHOTS.forEach(s => shot(s));
