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
layout(location = 2) in vec4 iPos;
layout(location = 3) in vec4 iScale;
layout(location = 4) in vec4 iColor;
layout(location = 5) in vec4 iParams;
layout(location = 0) out vec3 vWorld;
layout(location = 1) out vec3 vNormal;
layout(location = 2) out vec3 vObj;
layout(location = 3) out vec4 vColor;
layout(location = 4) out vec4 vParams;
layout(location = 5) out float vMode;
void main() {
    vec3 local = aPos * iScale.xyz;
    vec3 world = iPos.xyz + local;
    vWorld = world;
    vNormal = normalize(aNormal / max(iScale.xyz, vec3(0.0001)));
    vObj = aPos;
    vColor = iColor;
    vParams = vec4(iParams.x, iParams.y, iScale.w, iPos.w);
    vMode = iParams.z;
    gl_Position = cam.viewProj * vec4(world, 1.0);
}
