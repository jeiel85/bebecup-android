layout(location = 0) in vec2 aAt;      // -1~1
out vec2 vQ; out vec2 vAt; out vec3 vN;
void main() {
  vec2 q = aAt * (uSize + 1.5); float z = lift(q); vec2 e = vec2(uSize.x * 0.03, 0.0), f = vec2(0.0, uSize.x * 0.03);
  vec2 g = vec2(lift(q + e) - lift(q - e), lift(q + f) - lift(q - f)) / (uSize.x * 0.06);
  vec2 fold = q / sqrt(1.0 + g * g * 0.35);                                      // 일어선 만큼 위에서 본 폭이 준다
  vQ = q; vN = vec3(spin(-g, uPose.w), 1.0); vAt = uPose.xy + spin(fold, uPose.w); gl_Position = toClip(vec3(vAt, max(z, 0.0)));
}
