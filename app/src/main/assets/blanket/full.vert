out vec2 vAt;
void main() { vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2); vAt = vec2(p.x, 1.0 - p.y) * uRes; gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); }
