// 사진 한 장의 자세. 그림자와 사진이 같은 식을 쓴다.
uniform vec4 uPose;     // 가운데 x y, 높이, 도는 각
uniform vec2 uSize;     // 반 폭, 반 키
uniform vec4 uBend;     // 휘는 쪽(cos, sin), 휜 만큼(화소), 물결
uniform vec2 uTilt;     // 가로세로 기울기(가장자리 높이, 화소)
uniform vec4 uCurl;     // 말린 귀퉁이 쪽(-1~1, -1~1), 시작하는 몫, 말린 높이(화소)

vec2 spin(vec2 v, float a) { float c = cos(a), s = sin(a); return vec2(c * v.x - s * v.y, s * v.x + c * v.y); }
/** 사진 위의 자리 q(가운데가 0, 화소)에서 종이의 높이 */
float lift(vec2 q) {
  vec2 n = q / uSize; float t = dot(n, uBend.xy); float z = uPose.z + dot(n, uTilt) + uBend.z * (t * t - 0.33) + uBend.w * sin(t * 4.2 + 0.6);
  float e = max(0.0, dot(n, uCurl.xy) / max(dot(uCurl.xy, uCurl.xy), 0.01) - uCurl.z); return z + uCurl.w * e * e / ((1.0 - uCurl.z) * (1.0 - uCurl.z));
}
