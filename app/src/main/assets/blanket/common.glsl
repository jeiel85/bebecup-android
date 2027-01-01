// 자리는 모두 화면 화소다. 왼쪽 위가 (0,0)이고 높이 z도 화소로 잰다.
uniform vec2 uRes;      // 화면 크기
uniform float uDp;      // 1dp의 화소 수
uniform vec2 uScroll;   // 이불이 밀린 거리
uniform float uNight;   // 0 낮, 1 밤
uniform float uTime;
uniform vec4 uGlow;     // 볕이 모이는 자리 x y, 반지름, 세기
uniform sampler2D uSun;

vec2 lampAt() { return vec2(uRes.x * 0.16, uRes.y * 0.17); }

/** 그 자리에 드는 빛의 빛깔. 이불과 사진과 소품이 모두 이것을 쓴다. */
vec3 lightAt(vec2 p) {
  vec2 q = p / uRes; float wide = max(uRes.x * 2.0, uRes.y);
  vec2 uv = (p - uRes * 0.5) / vec2(wide * 0.5, wide) + 0.5; float sway = smoothstep(0.1, 0.9, uv.x);
  uv += sway * vec2(0.010 * sin(uTime * 0.55 + uv.y * 7.0) + 0.006 * sin(uTime * 1.13 + uv.y * 13.0), 0.005 * sin(uTime * 0.71 + uv.x * 9.0));
  float s = texture(uSun, uv).r; float near = uGlow.w * exp(-dot(p - uGlow.xy, p - uGlow.xy) / (uGlow.z * uGlow.z)); s = clamp(s + near * 0.9, 0.0, 1.0);
  vec3 day = mix(vec3(0.835, 0.865, 0.880), vec3(1.110, 1.070, 0.995), s) + near * vec3(0.06, 0.045, 0.01);
  float r = length(p - lampAt()) / max(uRes.x, uRes.y * 0.5); float lamp = exp(-pow(r / 1.02, 1.5)) * (1.0 + 0.012 * sin(uTime * 1.7)) + near * 0.55;
  return mix(day, vec3(0.165, 0.200, 0.310) + vec3(0.99, 0.70, 0.40) * lamp, uNight);
}
/** 높이 1에 그림자가 옮겨 가는 거리. 낮에는 왼쪽 위 창에서, 밤에는 등에서 온다. */
vec2 castAt(vec2 p) { vec2 d = p - lampAt(); return mix(vec2(0.55, 0.80), d / (length(d) + uRes.x * 0.28) * 1.05, uNight); }
vec4 toClip(vec3 p) { float k = 1.0 + p.z / (uRes.y * 1.6); vec2 c = uRes * 0.5; vec2 q = (c + (p.xy - c) * k) / uRes; return vec4(q.x * 2.0 - 1.0, 1.0 - q.y * 2.0, 0.0, 1.0); }
