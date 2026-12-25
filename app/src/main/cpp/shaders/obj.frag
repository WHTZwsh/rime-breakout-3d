#version 450
layout(set = 0, binding = 0) uniform Camera {
    mat4 viewProj;
    vec4 eye;
} cam;
layout(push_constant) uniform PC {
    vec4 pPos;
    mat4 pRot;
    vec4 pScale;
    vec4 pColor;
    vec4 pParams;
} pc;
layout(location = 0) in vec3 vWorld;
layout(location = 1) in vec3 vNormal;
layout(location = 2) in vec3 vObj;
layout(location = 0) out vec4 fragColor;
void main() {
    vec3 n = normalize(vNormal);
    vec3 v = normalize(cam.eye.xyz - vWorld);
    vec3 l = normalize(vec3(-0.35, 0.9, 0.35));
    float diff = max(dot(n, l), 0.0);
    vec3 h = normalize(l + v);
    float spec = pow(max(dot(n, h), 0.0), 48.0) * pc.pParams.x;
    float rim = pow(1.0 - max(dot(n, v), 0.0), 2.5) * pc.pParams.y;
    vec3 base = pc.pColor.rgb;
    if (pc.pScale.w > 0.5) {
        float cap = smoothstep(0.45, 0.62, abs(vObj.y));
        base = mix(base, vec3(0.06, 0.45, 1.0), cap * 0.85);
    }
    vec3 col = base * (0.34 + 0.70 * diff) + vec3(spec) + base * rim + base * pc.pColor.a;
    float fog = smoothstep(30.0, 62.0, length(vWorld - cam.eye.xyz));
    col = mix(col, vec3(0.012, 0.02, 0.05), fog);
    fragColor = vec4(col, pc.pParams.z);
}
