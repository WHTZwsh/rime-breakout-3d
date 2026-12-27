#version 450
layout(set = 0, binding = 0) uniform Camera {
    mat4 viewProj;
    vec4 eye;
} cam;
layout(push_constant) uniform PC {
    vec4 pPos;
    mat4 pRot;
    vec4 pScale;   // xyz = scale, w = shape
    vec4 pColor;   // rgb, emissive
    vec4 pParams;  // spec, rim, alpha, pattern
} pc;
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 0) out vec3 vWorld;
layout(location = 1) out vec3 vNormal;
layout(location = 2) out vec3 vObj;
void main() {
    vec3 local = aPos * pc.pScale.xyz;
    vec3 world = pc.pPos.xyz + local;
    vWorld = world;
    vNormal = normalize(aNormal / max(pc.pScale.xyz, vec3(0.0001)));
    vObj = aPos;
    gl_Position = cam.viewProj * vec4(world, 1.0);
}
