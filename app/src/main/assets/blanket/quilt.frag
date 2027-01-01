uniform sampler2D uQuilt;
in vec2 vAt; out vec4 o;
void main() {
  vec2 uv = (vAt + uScroll) / (uDp * vec2(256.0, 395.64)); vec3 c = texture(uQuilt, uv).rgb;
  o = vec4(c * lightAt(vAt) * mix(1.0, 0.62, uNight), 1.0);      // 밤의 이불은 사진과 글자가 도드라지게 어둡게 둔다(Quilt.kt의 DIM)
}
