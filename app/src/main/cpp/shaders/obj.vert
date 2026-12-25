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
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 0) out vec3 vWorld;
layout(location = 1) out vec3 vNormal;
layout(location = 2) out vec3 vObj;
void main() {
    vec3 local = aPos * pc.pScale.xyz;
    vec3 world = pc.pPos.xyz + mat3(pc.pRot) * local;
    vWorld = world;
    vNormal = normalize(mat3(pc.pRot) * (aNormal / max(pc.pScale.xyz, vec3(0.0001))));
    vObj = aPos;
    gl_Position = cam.viewProj * vec4(world, 1.0);
}
