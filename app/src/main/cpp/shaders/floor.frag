#version 450
layout(set = 0, binding = 0) uniform Camera {
    mat4 viewProj;
    vec4 eye;
} cam;
layout(location = 0) in vec3 vWorld;
layout(location = 1) in vec3 vNormal;
layout(location = 2) in vec3 vObj;
layout(location = 0) out vec4 fragColor;
void main() {
    vec2 cell = vWorld.xz * 2.0;
    vec2 g = abs(fract(cell) - 0.5);
    float d = min(g.x, g.y);
    float line = 1.0 - smoothstep(0.0, 0.045, d);
    vec3 dark = vec3(0.016, 0.028, 0.06);
    vec3 glow = vec3(0.05, 0.36, 0.55);
    float dist = length(vWorld.xz - cam.eye.xz);
    float fade = 1.0 - smoothstep(10.0, 32.0, dist);
    vec3 col = mix(dark, glow, line * 0.5 * fade);
    float inside = step(abs(vWorld.x), 4.0) * step(vWorld.z, 0.9) * step(-11.0, vWorld.z);
    col += vec3(0.012, 0.03, 0.05) * inside;
    float fog = smoothstep(28.0, 60.0, length(vWorld - cam.eye.xyz));
    col = mix(col, vec3(0.012, 0.02, 0.05), fog);
    fragColor = vec4(col, 1.0);
}
