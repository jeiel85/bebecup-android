uniform float uFade;
in vec2 vAt; out vec4 o;
float box(vec2 q, vec2 b) { vec2 d = abs(q) - b; return length(max(d, 0.0)) + min(max(d.x, d.y), 0.0); }
void main() {
  vec2 q = spin(vAt - uPose.xy, -uPose.w); vec2 c = spin(castAt(vAt), -uPose.w); float z = max(0.0, uPose.z);
  for (int i = 0; i < 3; i++) z = max(0.0, lift(clamp(q - c * z, -uSize, uSize)));         // 이 자리에 그림자를 드리우는 종이의 높이를 더듬어 찾는다
  float soft = uDp * 1.0 + z * 0.42; float d = box(q - c * z, uSize); float core = 1.0 - smoothstep(-soft, soft, d); core *= mix(0.80, 0.50, clamp(z / (uDp * 90.0), 0.0, 1.0));
  float z0 = max(0.0, lift(clamp(q, -uSize, uSize))); float ao = exp(-max(box(q, uSize), 0.0) / (uDp * 5.0 + z0 * 0.8)) * 0.46 / (1.0 + z0 / (uDp * 12.0));          // 바닥에 닿은 둘레가 어둡다
  float a = (1.0 - (1.0 - core) * (1.0 - ao)) * uFade; vec3 tint = mix(vec3(0.15, 0.22, 0.21), vec3(0.10, 0.09, 0.13), uNight); o = vec4(mix(vec3(1.0), tint, a), 1.0);
}
