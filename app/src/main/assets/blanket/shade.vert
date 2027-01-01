// 사진 그림자가 닿을 만한 네모
out vec2 vAt;
void main() {
  vec2 k = vec2(gl_VertexID & 1, gl_VertexID >> 1) * 2.0 - 1.0; float z = max(0.0, uPose.z) + abs(uBend.z) + abs(uBend.w) + uCurl.w + abs(uTilt.x) + abs(uTilt.y);
  vec2 p = uPose.xy + spin(k * uSize, uPose.w) + castAt(uPose.xy) * z * 0.5 + k * (z * 1.4 + uDp * 22.0);
  vAt = p; gl_Position = toClip(vec3(p, 0.0));
}
