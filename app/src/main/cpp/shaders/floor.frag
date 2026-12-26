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
    float md = max(abs(vObj.x), abs(vObj.z));
    float alpha = smoothstep(0.5, 0.43, md);
    col += vec3(0.05, 0.30, 0.48) * smoothstep(0.40, 0.47, md) * 0.35;
    vec3 pn = vec3(0.0, 1.0, 0.0);
    vec3 pv = normalize(cam.eye.xyz - vWorld);
    float gl = cam.lInfo.x;
    int nL = int(cam.lInfo.y + 0.5);
    for (int i = 0; i < 6; i++) {
        if (i >= nL) break;
        vec3 lp = cam.lPos[i].xyz;
        float radius = cam.lPos[i].w;
        vec3 dl = lp - vWorld;
        float ll = length(dl);
        float att = clamp(1.0 - ll / max(radius, 0.001), 0.0, 1.0);
        att = att * att * gl;
        if (att <= 0.0) continue;
        vec3 ld = dl / max(ll, 0.0001);
        float nl = max(dot(pn, ld), 0.0);
        float sp = pow(max(dot(pn, normalize(ld + pv)), 0.0), 32.0);
        col += cam.lCol[i].rgb * att * (nl * 0.16 + sp * 0.22);
    }
    float fog = smoothstep(28.0, 60.0, length(vWorld - cam.eye.xyz));
    col = mix(col, vec3(0.012, 0.02, 0.05), fog);
    fragColor = vec4(col, alpha);
}
