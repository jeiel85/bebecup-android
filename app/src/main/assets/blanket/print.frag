uniform sampler2D uPhoto;
uniform vec4 uCrop;      // 사진에서 쓸 자리(u0 v0 u1 v1)
uniform float uBorder;   // 흰 테두리(화소)
uniform float uFade;
uniform float uHas;      // 사진을 읽었으면 1
in vec2 vQ; in vec2 vAt; in vec3 vN; out vec4 o;
float hash(vec2 p) { p = fract(p * vec2(0.1031, 0.1030)); p += dot(p, p.yx + 33.33); return fract((p.x + p.y) * p.x); }
/** 반들거리는 겉에 비치는 창. r은 비친 쪽(가로, 세로) */
float pane(vec2 r, float soft) {
  r -= mix(vec2(-0.34, -0.40), vec2(-0.30, -0.34), uNight); r.x += r.y * 0.16; vec2 b = vec2(0.20, 0.27); vec2 e = smoothstep(b + soft, b - soft, abs(r));
  float bars = smoothstep(0.010, 0.010 + soft * 0.7, abs(r.x)) * smoothstep(0.010, 0.010 + soft * 0.7, abs(r.y + 0.03)); return e.x * e.y * mix(bars, 1.0, uNight);
}
void main() {
  vec2 half_ = uSize; vec2 d = half_ - abs(vQ); float edge = min(d.x, d.y); float a = clamp(edge / max(fwidth(edge), 0.3) + 0.5, 0.0, 1.0) * uFade; if (a <= 0.0) discard;
  vec2 in_ = half_ - uBorder; vec2 uv = mix(uCrop.xy, uCrop.zw, clamp(vQ / in_, -1.0, 1.0) * 0.5 + 0.5); float k = min(in_.x - abs(vQ.x), in_.y - abs(vQ.y)); float ink = clamp(k / max(fwidth(k), 0.3) + 0.5, 0.0, 1.0);
  float grain = hash(floor(vQ * 0.9)) - 0.5; vec3 paper = vec3(0.985, 0.975, 0.950) + grain * 0.012; vec3 c = mix(paper, mix(vec3(0.90, 0.88, 0.84), texture(uPhoto, uv).rgb, uHas), ink);
  vec3 n = normalize(vN); vec3 l = normalize(vec3(-castAt(vAt), 1.25)); float lam = dot(n, l) / l.z; lam = mix(1.0, lam, 0.85); vec3 light = lightAt(vAt); light = mix(light, sqrt(light), uNight * 0.62);      // 밤에도 사진은 알아볼 만큼 밝다
  c *= mix(light, vec3(dot(light, vec3(0.333))), 0.35) * clamp(lam, 0.35, 1.32);           // 종이 흰빛이 지나치게 물들지 않게
  // 두께: 볕 드는 모서리는 반짝이고 반대쪽은 어둡다.
  vec2 side = spin(vQ / half_, uPose.w); float rim = smoothstep(uDp * 1.1, 0.0, edge); vec2 out_ = spin(d.x < d.y ? vec2(sign(vQ.x), 0.0) : vec2(0.0, sign(vQ.y)), uPose.w); c *= 1.0 + rim * (dot(out_, normalize(-castAt(vAt))) * 0.16 - 0.05);
  vec3 eye = normalize(vec3((vAt - uRes * 0.5) / uRes.y * 0.62, 1.0)); vec3 v = vec3(-eye.xy, eye.z); vec2 rough = vec2(hash(floor(vQ * 0.55)), hash(floor(vQ * 0.55) + 71.0)) - 0.5;
  vec3 nn = normalize(n + vec3(rough * 0.012, 0.0)); vec3 r = reflect(-v, nn); float wash = pane(r.xy, 0.16), sharp = pane(r.xy, 0.035); float gloss = mix(0.45, 1.0, ink);
  c += gloss * (0.10 * wash + 0.20 * sharp * ink) * mix(vec3(1.0, 0.985, 0.94), vec3(1.0, 0.72, 0.42) * 0.8, uNight);
  o = vec4(clamp(c, 0.0, 1.0) * a, a);
}
