uniform float uGrow;
out vec2 vUv; out vec2 vAt;
void main() { vec2 k = vec2(gl_VertexID & 1, gl_VertexID >> 1) * 2.0 - 1.0; k *= uGrow; vUv = k * 0.5 + 0.5; vAt = uPose.xy + spin(k * uSize, uPose.w); gl_Position = toClip(vec3(vAt, uPose.z * step(uGrow, 1.0))); }
