#version 450
layout(push_constant) uniform BgPC {
    float aspect;
} pc;
layout(location = 0) in vec2 vUv;
layout(location = 0) out vec4 fragColor;
void main() {
    float gy = 1.0 - vUv.y;
    vec2 uv = vec2(vUv.x, gy);
    vec3 top = vec3(0.008, 0.018, 0.05);
    vec3 bottom = vec3(0.055, 0.018, 0.10);
    vec3 col = mix(bottom, top, smoothstep(0.0, 1.0, gy));
    vec2 c = (uv - vec2(0.5, 0.58)) * vec2(pc.aspect, 1.0);
    float glow = exp(-dot(c, c) * 2.2);
    col += vec3(0.04, 0.13, 0.26) * glow * 0.9;
    vec2 vg = (uv - 0.5) * vec2(pc.aspect * 0.7, 1.0);
    float vig = smoothstep(1.25, 0.2, length(vg));
    col *= 0.5 + 0.5 * vig;
    fragColor = vec4(col, 1.0);
}
