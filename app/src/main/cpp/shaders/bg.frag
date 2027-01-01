#version 450
layout(push_constant) uniform BgPC {
    float aspect;
    float glow;
    float vignette;
    float pad;
    vec4 bgTop;
    vec4 bgBottom;
    vec4 glowTint;
} pc;
layout(location = 0) in vec2 vUv;
layout(location = 0) out vec4 fragColor;
void main() {
    float gy = 1.0 - vUv.y;
    vec2 uv = vec2(vUv.x, gy);
    vec3 col = mix(pc.bgBottom.rgb, pc.bgTop.rgb, smoothstep(0.0, 1.0, gy));
    vec2 c = (uv - vec2(0.5, 0.58)) * vec2(pc.aspect, 1.0);
    float glow = exp(-dot(c, c) * 2.2);
    col += pc.glowTint.rgb * glow * 0.9 * pc.glow;
    vec2 vg = (uv - 0.5) * vec2(pc.aspect * 0.7, 1.0);
    float vig = smoothstep(1.25, 0.2, length(vg));
    col *= mix(1.0, 0.5 + 0.5 * vig, clamp(pc.vignette, 0.0, 1.0));
    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    col += dither / 160.0;
    fragColor = vec4(col, 1.0);
}
