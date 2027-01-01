uniform sampler2D uPhoto;
uniform float uFade;
in vec2 vUv; in vec2 vAt; out vec4 o;
void main() { vec4 t = texture(uPhoto, vUv); vec3 light = lightAt(vAt); o = vec4(t.rgb * mix(light, vec3(dot(light, vec3(0.333))), 0.2), t.a) * uFade; }
