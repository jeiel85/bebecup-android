// 소품 그림자: 투명도를 흐린 밉맵에서 읽어 부드럽게 드리운다.
uniform sampler2D uPhoto;
uniform float uFade;
uniform float uTall;     // 소품의 두께(화소)
in vec2 vUv; in vec2 vAt; out vec4 o;
float veil(vec2 at, float lod) { vec2 u = (spin(at - uPose.xy, -uPose.w) / uSize) * 0.5 + 0.5; vec2 in_ = step(vec2(0.0), u) * step(u, vec2(1.0)); return textureLod(uPhoto, clamp(u, 0.0, 1.0), lod).a * mix(1.0, in_.x * in_.y, 1.0); }
void main() {
  vec2 c = castAt(vAt); float z = uTall + uPose.z; float a = 0.0;
  for (int i = 0; i < 6; i++) { float t = (float(i) + 0.5) / 6.0; a += veil(vAt - c * (z * t + uPose.z * 0.6), 3.2 + 1.6 * t); }
  a = a / 6.0 * 0.62; float ao = veil(vAt - c * uDp * 1.5, 3.6) * 0.35; a = (1.0 - (1.0 - a) * (1.0 - ao)) * uFade; o = vec4(mix(vec3(1.0), mix(vec3(0.15, 0.22, 0.21), vec3(0.10, 0.09, 0.13), uNight), a), 1.0);
}
