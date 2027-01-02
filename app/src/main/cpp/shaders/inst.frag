#version 450
layout(set = 0, binding = 0) uniform Camera {
    mat4 viewProj;
    vec4 eye;
    vec4 lPos[6];
    vec4 lCol[6];
    vec4 lInfo;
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
layout(location = 3) in vec4 vColor;
layout(location = 4) in vec4 vParams;
layout(location = 5) in float vMode;
layout(location = 0) out vec4 fragColor;
void main() {
    vec3 n = normalize(vNormal);
    vec3 v = normalize(cam.eye.xyz - vWorld);
    vec3 base = vColor.rgb;
    if (vMode < 0.5 && vParams.w > 0.5) {
        float cap = smoothstep(0.45, 0.62, abs(vObj.y));
        base = mix(base, vec3(0.06, 0.45, 1.0), cap * 0.85);
    }
    vec3 l = normalize(vec3(-0.35, 0.9, 0.35));
    float diff = max(dot(n, l), 0.0);
    vec3 h = normalize(l + v);
    float nh = max(dot(n, h), 0.0);
    float spec = (pow(nh, 48.0) + 0.30 * pow(nh, 9.0)) * vParams.x * cam.lInfo.z;
    float rim = pow(1.0 - max(dot(n, v), 0.0), 2.5) * vParams.y;
    float hemi = 0.30 + 0.12 * (n.y * 0.5 + 0.5);
    float fill = max(dot(n, normalize(vec3(0.65, -0.15, -0.75))), 0.0) * 0.15;
    vec3 col = base * hemi + base * (0.70 * diff + fill) + vec3(spec) + base * rim + base * vColor.a;
    float glow = cam.lInfo.x;
    int nL = int(cam.lInfo.y + 0.5);
    float acc = 0.0;
    for (int i = 0; i < 6; i++) {
        if (i >= nL) break;
        vec3 lp = cam.lPos[i].xyz;
        float radius = cam.lPos[i].w;
        vec3 d = lp - vWorld;
        float dist = length(d);
        float att = clamp(1.0 - dist / max(radius, 0.001), 0.0, 1.0);
        att = att * att * glow;
        if (att <= 0.0) continue;
        vec3 ld = d / max(dist, 0.0001);
        float nl = max(dot(n, ld), 0.0);
        float sp = pow(max(dot(n, normalize(ld + v)), 0.0), 24.0) * vParams.x * cam.lInfo.z;
        vec3 lc = cam.lCol[i].rgb;
        col += lc * att * (1.2 * nl * base + sp * 0.9);
        acc += att * nl;
    }
    if (vMode < 0.5) col += base * min(acc, 1.0) * 0.04;
    float fog = smoothstep(30.0, 62.0, length(vWorld - cam.eye.xyz));
    col = mix(col, vec3(0.012, 0.02, 0.05), fog);
    fragColor = vec4(col, vParams.z);
}
