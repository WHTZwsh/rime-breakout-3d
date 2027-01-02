package com.rimebreakout;

import android.opengl.GLES20;
import android.opengl.GLES30;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.List;

import com.rimebreakout.mod.Scene;

import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public final class GameRenderer implements GLSurfaceView.Renderer {
    private static final float FOV = 44f;
    private static final float[] EYE = {0f, 8.5f, 4.6f};
    private static final float[] CENTER = {0f, 0.1f, -4.6f};
    private static final float[] IDENT3 = {1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f};
    private static final int MAX_LIGHTS = 6;

    private static final String OBJ_VS =
            "uniform mat4 uViewProj;\n" +
            "uniform vec3 uPos;\n" +
            "uniform mat3 uRot;\n" +
            "uniform vec3 uScale;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "varying vec3 vWorld;\n" +
            "varying vec3 vNormal;\n" +
            "varying vec3 vObj;\n" +
            "void main() {\n" +
            "    vec3 local = aPos * uScale;\n" +
            "    vec3 world = uPos + uRot * local;\n" +
            "    vWorld = world;\n" +
            "    vNormal = normalize(uRot * (aNormal / max(uScale, vec3(0.0001))));\n" +
            "    vObj = aPos;\n" +
            "    gl_Position = uViewProj * vec4(world, 1.0);\n" +
            "}\n";

    private static final String OBJ_FS =
            "precision mediump float;\n" +
            "uniform vec3 uCamera;\n" +
            "uniform vec3 uColor;\n" +
            "uniform float uEmissive;\n" +
            "uniform float uSpec;\n" +
            "uniform float uSpecScale;\n" +
            "uniform float uRim;\n" +
            "uniform float uAlpha;\n" +
            "uniform float uPattern;\n" +
            "uniform vec3 uLightPos[6];\n" +
            "uniform vec3 uLightCol[6];\n" +
            "uniform float uLightRad[6];\n" +
            "uniform float uGlow;\n" +
            "varying vec3 vWorld;\n" +
            "varying vec3 vNormal;\n" +
            "varying vec3 vObj;\n" +
            "void main() {\n" +
            "    vec3 n = normalize(vNormal);\n" +
            "    vec3 v = normalize(uCamera - vWorld);\n" +
            "    vec3 l = normalize(vec3(-0.35, 0.9, 0.35));\n" +
            "    float diff = max(dot(n, l), 0.0);\n" +
            "    vec3 h = normalize(l + v);\n" +
            "    float nh = max(dot(n, h), 0.0);\n" +
            "    float spec = (pow(nh, 48.0) + 0.30 * pow(nh, 9.0)) * uSpec * uSpecScale;\n" +
            "    float rim = pow(1.0 - max(dot(n, v), 0.0), 2.5) * uRim;\n" +
            "    vec3 base = uColor;\n" +
            "    if (uPattern > 0.5) {\n" +
            "        float cap = smoothstep(0.45, 0.62, abs(vObj.y));\n" +
            "        base = mix(uColor, vec3(0.06, 0.45, 1.0), cap * 0.85);\n" +
            "    }\n" +
            "    float hemi = 0.30 + 0.12 * (n.y * 0.5 + 0.5);\n" +
            "    float fill = max(dot(n, normalize(vec3(0.65, -0.15, -0.75))), 0.0) * 0.15;\n" +
            "    vec3 col = base * hemi + base * (0.70 * diff + fill) + vec3(spec) + base * rim + base * uEmissive;\n" +
            "    if (uGlow > 0.001) {\n" +
            "    for (int i = 0; i < 6; i++) {\n" +
            "        vec3 dl = uLightPos[i] - vWorld;\n" +
            "        float ll = length(dl);\n" +
            "        float att = clamp(1.0 - ll / max(uLightRad[i], 0.001), 0.0, 1.0);\n" +
            "        att = att * att * uGlow;\n" +
            "        if (att > 0.0) {\n" +
            "            vec3 ld = dl / max(ll, 0.0001);\n" +
            "            float nl = max(dot(n, ld), 0.0);\n" +
            "            float sp = pow(max(dot(n, normalize(ld + v)), 0.0), 24.0) * uSpec * uSpecScale;\n" +
            "            col += uLightCol[i] * att * (1.2 * nl * base + sp * 0.9);\n" +
            "        }\n" +
            "    }\n" +
            "    }\n" +
            "    float fog = smoothstep(30.0, 62.0, length(vWorld - uCamera));\n" +
            "    col = mix(col, vec3(0.012, 0.02, 0.05), fog);\n" +
            "    gl_FragColor = vec4(col, uAlpha);\n" +
            "}\n";

    private static final String BG_VS =
            "attribute vec2 aPos;\n" +
            "varying vec2 vUv;\n" +
            "void main() {\n" +
            "    vUv = aPos * 0.5 + 0.5;\n" +
            "    gl_Position = vec4(aPos, 0.0, 1.0);\n" +
            "}\n";

    private static final String BG_FS =
            "precision mediump float;\n" +
            "uniform float uAspect;\n" +
            "uniform vec3 uBgTop;\n" +
            "uniform vec3 uBgBottom;\n" +
            "uniform vec3 uGlowTint;\n" +
            "uniform float uGlow;\n" +
            "uniform float uVignette;\n" +
            "varying vec2 vUv;\n" +
            "void main() {\n" +
            "    vec3 col = mix(uBgBottom, uBgTop, smoothstep(0.0, 1.0, vUv.y));\n" +
            "    vec2 c = (vUv - vec2(0.5, 0.58)) * vec2(uAspect, 1.0);\n" +
            "    float glow = exp(-dot(c, c) * 2.2);\n" +
            "    col += uGlowTint * glow * 0.9 * uGlow;\n" +
            "    vec2 vg = (vUv - 0.5) * vec2(uAspect * 0.7, 1.0);\n" +
            "    float vig = smoothstep(1.25, 0.2, length(vg));\n" +
            "    col *= mix(1.0, 0.5 + 0.5 * vig, clamp(uVignette, 0.0, 1.0));\n" +
            "    float dither = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;\n" +
            "    col += dither / 160.0;\n" +
            "    gl_FragColor = vec4(col, 1.0);\n" +
            "}\n";

    private static final String FLOOR_FS =
            "precision mediump float;\n" +
            "uniform vec3 uCamera;\n" +
            "uniform vec3 uLightPos[6];\n" +
            "uniform vec3 uLightCol[6];\n" +
            "uniform float uLightRad[6];\n" +
            "uniform float uGlow;\n" +
            "uniform float uSpecScale;\n" +
            "varying vec3 vWorld;\n" +
            "varying vec3 vNormal;\n" +
            "varying vec3 vObj;\n" +
            "void main() {\n" +
            "    vec2 cell = vWorld.xz * 2.0;\n" +
            "    vec2 g = abs(fract(cell) - 0.5);\n" +
            "    float d = min(g.x, g.y);\n" +
            "    float line = 1.0 - smoothstep(0.0, 0.045, d);\n" +
            "    vec3 dark = vec3(0.016, 0.028, 0.06);\n" +
            "    vec3 glow = vec3(0.05, 0.36, 0.55);\n" +
            "    float dist = length(vWorld.xz - uCamera.xz);\n" +
            "    float fade = 1.0 - smoothstep(10.0, 32.0, dist);\n" +
            "    vec3 col = mix(dark, glow, line * 0.5 * fade);\n" +
            "    float inside = step(abs(vWorld.x), 4.0) * step(vWorld.z, 0.9) * step(-11.0, vWorld.z);\n" +
            "    col += vec3(0.012, 0.03, 0.05) * inside;\n" +
            "    float md = max(abs(vObj.x), abs(vObj.z));\n" +
            "    float alpha = smoothstep(0.5, 0.43, md);\n" +
            "    col += vec3(0.05, 0.30, 0.48) * smoothstep(0.40, 0.47, md) * 0.35;\n" +
            "    vec3 pn = vec3(0.0, 1.0, 0.0);\n" +
            "    vec3 pv = normalize(uCamera - vWorld);\n" +
            "    if (uGlow > 0.001) {\n" +
            "    for (int i = 0; i < 6; i++) {\n" +
            "        vec3 dl = uLightPos[i] - vWorld;\n" +
            "        float ll = length(dl);\n" +
            "        float att = clamp(1.0 - ll / max(uLightRad[i], 0.001), 0.0, 1.0);\n" +
            "        att = att * att * uGlow;\n" +
            "        if (att > 0.0) {\n" +
            "            vec3 ld = dl / max(ll, 0.0001);\n" +
            "            float nl = max(dot(pn, ld), 0.0);\n" +
            "            float sp = pow(max(dot(pn, normalize(ld + pv)), 0.0), 32.0) * uSpecScale;\n" +
            "            col += uLightCol[i] * att * (nl * 0.16 + sp * 0.22);\n" +
            "        }\n" +
            "    }\n" +
            "    }\n" +
            "    float fog = smoothstep(28.0, 60.0, length(vWorld - uCamera));\n" +
            "    col = mix(col, vec3(0.012, 0.02, 0.05), fog);\n" +
            "    gl_FragColor = vec4(col, alpha);\n" +
            "}\n";

    private static final String INST_VS =
            "uniform mat4 uViewProj;\n" +
            "attribute vec3 aPos;\n" +
            "attribute vec3 aNormal;\n" +
            "attribute vec4 iPos;\n" +
            "attribute vec4 iScale;\n" +
            "attribute vec4 iColor;\n" +
            "attribute vec4 iParams;\n" +
            "varying vec3 vWorld;\n" +
            "varying vec3 vNormal;\n" +
            "varying vec3 vObj;\n" +
            "varying vec4 vColor;\n" +
            "varying vec4 vParams;\n" +
            "void main() {\n" +
            "    vec3 local = aPos * iScale.xyz;\n" +
            "    vec3 world = iPos.xyz + local;\n" +
            "    vWorld = world;\n" +
            "    vNormal = normalize(aNormal / max(iScale.xyz, vec3(0.0001)));\n" +
            "    vObj = aPos;\n" +
            "    vColor = iColor;\n" +
            "    vParams = vec4(iScale.w, iParams.x, iParams.y, iPos.w);\n" +
            "    gl_Position = uViewProj * vec4(world, 1.0);\n" +
            "}\n";

    private static final String INST_FS =
            "precision mediump float;\n" +
            "uniform vec3 uCamera;\n" +
            "uniform vec3 uLightPos[6];\n" +
            "uniform vec3 uLightCol[6];\n" +
            "uniform float uLightRad[6];\n" +
            "uniform float uGlow;\n" +
            "uniform float uSpecScale;\n" +
            "varying vec3 vWorld;\n" +
            "varying vec3 vNormal;\n" +
            "varying vec3 vObj;\n" +
            "varying vec4 vColor;\n" +
            "varying vec4 vParams;\n" +
            "void main() {\n" +
            "    vec3 n = normalize(vNormal);\n" +
            "    vec3 v = normalize(uCamera - vWorld);\n" +
            "    vec3 l = normalize(vec3(-0.35, 0.9, 0.35));\n" +
            "    float diff = max(dot(n, l), 0.0);\n" +
            "    vec3 h = normalize(l + v);\n" +
            "    float nh = max(dot(n, h), 0.0);\n" +
            "    float spec = (pow(nh, 48.0) + 0.30 * pow(nh, 9.0)) * vColor.a * uSpecScale;\n" +
            "    float rim = pow(1.0 - max(dot(n, v), 0.0), 2.5) * vParams.y;\n" +
            "    vec3 base = vColor.rgb;\n" +
            "    if (vParams.w > 0.5) {\n" +
            "        float cap = smoothstep(0.45, 0.62, abs(vObj.y));\n" +
            "        base = mix(vColor.rgb, vec3(0.06, 0.45, 1.0), cap * 0.85);\n" +
            "    }\n" +
            "    float hemi = 0.30 + 0.12 * (n.y * 0.5 + 0.5);\n" +
            "    float fill = max(dot(n, normalize(vec3(0.65, -0.15, -0.75))), 0.0) * 0.15;\n" +
            "    vec3 col = base * hemi + base * (0.70 * diff + fill) + vec3(spec) + base * rim + base * vParams.x;\n" +
            "    if (uGlow > 0.001) {\n" +
            "    for (int i = 0; i < 6; i++) {\n" +
            "        vec3 dl = uLightPos[i] - vWorld;\n" +
            "        float ll = length(dl);\n" +
            "        float att = clamp(1.0 - ll / max(uLightRad[i], 0.001), 0.0, 1.0);\n" +
            "        att = att * att * uGlow;\n" +
            "        if (att > 0.0) {\n" +
            "            vec3 ld = dl / max(ll, 0.0001);\n" +
            "            float nl = max(dot(n, ld), 0.0);\n" +
            "            float sp = pow(max(dot(n, normalize(ld + v)), 0.0), 24.0) * vColor.a * uSpecScale;\n" +
            "            col += uLightCol[i] * att * (1.2 * nl * base + sp * 0.9);\n" +
            "        }\n" +
            "    }\n" +
            "    }\n" +
            "    float fog = smoothstep(30.0, 62.0, length(vWorld - uCamera));\n" +
            "    col = mix(col, vec3(0.012, 0.02, 0.05), fog);\n" +
            "    gl_FragColor = vec4(col, vParams.z);\n" +
            "}\n";

    private static final int MAX_INSTANCES = 512;
    private static final int INST_FLOATS = 16;
    private static final int GROUPS = 4;
    private static final int GL_MAX_SAMPLES = 0x8D57;

    private final GameSession session;
    private int progObj;
    private int progBg;
    private int progFloor;
    private int uViewProj;
    private int uCamera;
    private int uPos;
    private int uRot;
    private int uScale;
    private int uColor;
    private int uEmissive;
    private int uSpec;
    private int uRim;
    private int uAlpha;
    private int uPattern;
    private int uObjLightPos;
    private int uObjLightCol;
    private int uObjLightRad;
    private int uObjGlow;
    private int uObjSpecScale;
    private int uFloorSpecScale;
    private int uInstSpecScale;
    private float specScale = GameCore.SPEC_DEFAULT;
    private int uBgAspect;
    private int uBgTop;
    private int uBgBottom;
    private int uGlowTint;
    private int uBgGlow;
    private int uBgVignette;
    private int uFloorViewProj;
    private int uFloorCamera;
    private int uFloorPos;
    private int uFloorRot;
    private int uFloorScale;
    private int uFloorLightPos;
    private int uFloorLightCol;
    private int uFloorLightRad;
    private int uFloorGlow;

    private Mesh cube;
    private Mesh sphere;
    private Mesh plane;
    private Mesh disc;
    private Mesh[] ballMeshes;
    private int bgVbo = 0;
    private int bgVao = 0;
    private final float[] sceneBuf = new float[GameSession.SCENE_FLOATS];

    private final float[] proj = new float[16];
    private final float[] view = new float[16];
    private final float[] viewProj = new float[16];
    private final float[] ballRotMat = new float[9];
    private final float[] lineRot = new float[9];
    private final float[] debugLineBuf = new float[8192];
    private final float[] lightPos = new float[MAX_LIGHTS * 3];
    private final float[] lightCol = new float[MAX_LIGHTS * 3];
    private final float[] lightRad = new float[MAX_LIGHTS];
    private final float[] paddleRgb = new float[3];
    private final float[] ballRgb = new float[3];
    private int[] pickIdx = {-1, -1, -1, -1};
    private float[] pickScore = {-1f, -1f, -1f, -1f};
    private float lightGlow = 1f;
    private float aspect = 20f / 9f;
    private long lastNano = 0L;
    private int viewW = 0;
    private int viewH = 0;
    private int msaaFbo = 0;
    private int msaaColorRbo = 0;
    private int msaaDepthRbo = 0;
    private int msaaSamples = -1;
    private int maxMsaaSamples = 0;

    private int progInst;
    private int uInstViewProj;
    private int uInstCamera;
    private int uInstLightPos;
    private int uInstLightCol;
    private int uInstLightRad;
    private int uInstGlow;
    private boolean instReady = false;
    private final int[] instVbo = new int[1];
    private final float[] instArr = new float[MAX_INSTANCES * INST_FLOATS];
    private final FloatBuffer instUpload = ByteBuffer
            .allocateDirect(MAX_INSTANCES * INST_FLOATS * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer();
    private final int[] instStart = new int[GROUPS];
    private final int[] instCount = new int[GROUPS];
    private int instCursor = 0;

    public GameRenderer(GameSession session) {
        this.session = session;
    }

    private static int compileShader(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) {
            String log = GLES20.glGetShaderInfoLog(s);
            GLES20.glDeleteShader(s);
            throw new RuntimeException("Rime shader compile failed: " + log);
        }
        return s;
    }

    private static int linkProgram(String vs, String fs, String[] attribs) {
        int v = compileShader(GLES20.GL_VERTEX_SHADER, vs);
        int f = compileShader(GLES20.GL_FRAGMENT_SHADER, fs);
        int p = GLES20.glCreateProgram();
        GLES20.glAttachShader(p, v);
        GLES20.glAttachShader(p, f);
        for (int i = 0; i < attribs.length; i++) {
            GLES20.glBindAttribLocation(p, i, attribs[i]);
        }
        GLES20.glLinkProgram(p);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, ok, 0);
        GLES20.glDeleteShader(v);
        GLES20.glDeleteShader(f);
        if (ok[0] == 0) {
            String log = GLES20.glGetProgramInfoLog(p);
            GLES20.glDeleteProgram(p);
            throw new RuntimeException("Rime program link failed: " + log);
        }
        return p;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.008f, 0.018f, 0.05f, 1f);
        GLES20.glDisable(GLES20.GL_CULL_FACE);
        GLES20.glDepthFunc(GLES20.GL_LEQUAL);

        progObj = linkProgram(OBJ_VS, OBJ_FS, new String[]{"aPos", "aNormal"});
        progBg = linkProgram(BG_VS, BG_FS, new String[]{"aPos"});
        progFloor = linkProgram(OBJ_VS, FLOOR_FS, new String[]{"aPos", "aNormal"});

        uViewProj = GLES20.glGetUniformLocation(progObj, "uViewProj");
        uCamera = GLES20.glGetUniformLocation(progObj, "uCamera");
        uPos = GLES20.glGetUniformLocation(progObj, "uPos");
        uRot = GLES20.glGetUniformLocation(progObj, "uRot");
        uScale = GLES20.glGetUniformLocation(progObj, "uScale");
        uColor = GLES20.glGetUniformLocation(progObj, "uColor");
        uEmissive = GLES20.glGetUniformLocation(progObj, "uEmissive");
        uSpec = GLES20.glGetUniformLocation(progObj, "uSpec");
        uRim = GLES20.glGetUniformLocation(progObj, "uRim");
        uAlpha = GLES20.glGetUniformLocation(progObj, "uAlpha");
        uPattern = GLES20.glGetUniformLocation(progObj, "uPattern");
        uObjLightPos = GLES20.glGetUniformLocation(progObj, "uLightPos");
        uObjLightCol = GLES20.glGetUniformLocation(progObj, "uLightCol");
        uObjLightRad = GLES20.glGetUniformLocation(progObj, "uLightRad");
        uObjGlow = GLES20.glGetUniformLocation(progObj, "uGlow");
        uObjSpecScale = GLES20.glGetUniformLocation(progObj, "uSpecScale");
        uFloorSpecScale = GLES20.glGetUniformLocation(progFloor, "uSpecScale");
        uBgAspect = GLES20.glGetUniformLocation(progBg, "uAspect");
        uBgTop = GLES20.glGetUniformLocation(progBg, "uBgTop");
        uBgBottom = GLES20.glGetUniformLocation(progBg, "uBgBottom");
        uGlowTint = GLES20.glGetUniformLocation(progBg, "uGlowTint");
        uBgGlow = GLES20.glGetUniformLocation(progBg, "uGlow");
        uBgVignette = GLES20.glGetUniformLocation(progBg, "uVignette");
        uFloorViewProj = GLES20.glGetUniformLocation(progFloor, "uViewProj");
        uFloorCamera = GLES20.glGetUniformLocation(progFloor, "uCamera");
        uFloorPos = GLES20.glGetUniformLocation(progFloor, "uPos");
        uFloorRot = GLES20.glGetUniformLocation(progFloor, "uRot");
        uFloorScale = GLES20.glGetUniformLocation(progFloor, "uScale");
        uFloorLightPos = GLES20.glGetUniformLocation(progFloor, "uLightPos");
        uFloorLightCol = GLES20.glGetUniformLocation(progFloor, "uLightCol");
        uFloorLightRad = GLES20.glGetUniformLocation(progFloor, "uLightRad");
        uFloorGlow = GLES20.glGetUniformLocation(progFloor, "uGlow");

        cube = Mesh.cube();
        sphere = Mesh.sphere(18, 28);
        plane = Mesh.plane();
        disc = Mesh.disc(28);
        cube.initGl();
        sphere.initGl();
        plane.initGl();
        disc.initGl();
        Mesh octa = Mesh.octahedron();
        Mesh torus = Mesh.torus(36, 18);
        Mesh cylinder = Mesh.cylinder(28);
        Mesh cone = Mesh.cone(28);
        Mesh capsule = Mesh.capsule(28, 8);
        Mesh star = Mesh.star();
        Mesh icosa = Mesh.icosahedron();
        Mesh diamond = Mesh.diamond(8);
        octa.initGl();
        torus.initGl();
        cylinder.initGl();
        cone.initGl();
        capsule.initGl();
        star.initGl();
        icosa.initGl();
        diamond.initGl();
        ballMeshes = new Mesh[]{sphere, cube, octa, torus, cylinder, cone, capsule, star, icosa, diamond};
        initBgQuad();
        initInstancing();
        int[] maxS = new int[1];
        GLES30.glGetIntegerv(GL_MAX_SAMPLES, maxS, 0);
        maxMsaaSamples = maxS[0];
        msaaSamples = -1;
        lastNano = 0L;
    }

    private void initBgQuad() {
        float[] quad = {-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f};
        int[] ids = new int[1];
        GLES20.glGenBuffers(1, ids, 0);
        bgVbo = ids[0];
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bgVbo);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, quad.length * 4, Mesh.floatBuffer(quad), GLES20.GL_STATIC_DRAW);
        int[] vaos = new int[1];
        GLES30.glGenVertexArrays(1, vaos, 0);
        bgVao = vaos[0];
        GLES30.glBindVertexArray(bgVao);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, bgVbo);
        GLES20.glEnableVertexAttribArray(0);
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 8, 0);
        GLES20.glDisableVertexAttribArray(1);
        GLES30.glBindVertexArray(0);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
    }

    private void initInstancing() {
        instReady = false;
        try {
            progInst = linkProgram(INST_VS, INST_FS,
                    new String[]{"aPos", "aNormal", "iPos", "iScale", "iColor", "iParams"});
            uInstViewProj = GLES20.glGetUniformLocation(progInst, "uViewProj");
            uInstCamera = GLES20.glGetUniformLocation(progInst, "uCamera");
            uInstLightPos = GLES20.glGetUniformLocation(progInst, "uLightPos");
            uInstLightCol = GLES20.glGetUniformLocation(progInst, "uLightCol");
            uInstLightRad = GLES20.glGetUniformLocation(progInst, "uLightRad");
            uInstGlow = GLES20.glGetUniformLocation(progInst, "uGlow");
            uInstSpecScale = GLES20.glGetUniformLocation(progInst, "uSpecScale");
            GLES30.glGenBuffers(1, instVbo, 0);
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instVbo[0]);
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, instArr.length * 4, null, GLES30.GL_DYNAMIC_DRAW);
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0);
            instReady = true;
        } catch (Throwable e) {
            instReady = false;
        }
    }

    private void drawBackground(float sceneGlow) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);
        GLES20.glDisable(GLES20.GL_BLEND);
        GLES20.glUseProgram(progBg);
        int tail = Scene.TAIL_POS;
        GLES20.glUniform1f(uBgAspect, aspect);
        GLES20.glUniform3f(uBgTop, sceneBuf[tail + Scene.TAIL_BG_TOP], sceneBuf[tail + Scene.TAIL_BG_TOP + 1], sceneBuf[tail + Scene.TAIL_BG_TOP + 2]);
        GLES20.glUniform3f(uBgBottom, sceneBuf[tail + Scene.TAIL_BG_BOTTOM], sceneBuf[tail + Scene.TAIL_BG_BOTTOM + 1], sceneBuf[tail + Scene.TAIL_BG_BOTTOM + 2]);
        GLES20.glUniform3f(uGlowTint, sceneBuf[tail + Scene.TAIL_GLOW_TINT], sceneBuf[tail + Scene.TAIL_GLOW_TINT + 1], sceneBuf[tail + Scene.TAIL_GLOW_TINT + 2]);
        GLES20.glUniform1f(uBgGlow, sceneGlow);
        GLES20.glUniform1f(uBgVignette, sceneBuf[tail + Scene.TAIL_VIGNETTE]);
        GLES30.glBindVertexArray(bgVao);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES30.glBindVertexArray(0);
    }

    private void drawFloor() {
        GLES20.glUseProgram(progFloor);
        GLES20.glUniformMatrix4fv(uFloorViewProj, 1, false, viewProj, 0);
        GLES20.glUniform3f(uFloorCamera, EYE[0], EYE[1], EYE[2]);
        GLES20.glUniform3f(uFloorPos, 0f, 0f, -4.8f);
        GLES20.glUniformMatrix3fv(uFloorRot, 1, false, IDENT3, 0);
        GLES20.glUniform3f(uFloorScale, 10.8f, 1f, 13.2f);
        uploadLights(uFloorLightPos, uFloorLightCol, uFloorLightRad, uFloorGlow, uFloorSpecScale);
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        plane.draw();
        GLES20.glDisable(GLES20.GL_BLEND);
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        if (width != viewW || height != viewH) {
            viewW = width;
            viewH = height;
            destroyMsaaTarget();
        }
        aspect = height > 0 ? (float) width / (float) height : 20f / 9f;
        Matrix.perspectiveM(proj, 0, FOV, aspect, 0.1f, 150f);
        Matrix.setLookAtM(view, 0, EYE[0], EYE[1], EYE[2], CENTER[0], CENTER[1], CENTER[2], 0f, 1f, 0f);
        Matrix.multiplyMM(viewProj, 0, proj, 0, view, 0);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        if (!session.takeFrameSlot()) return;
        long now = System.nanoTime();
        float dt = lastNano == 0L ? 1f / 60f : (now - lastNano) / 1e9f;
        lastNano = now;
        if (dt < 0.001f) dt = 0.001f;
        if (dt > 0.05f) dt = 0.05f;
        try {
            session.tick(dt);
            draw();
        } catch (Throwable t) {
            // 单帧异常兜底：避免偶发 GL / 场景数据异常直接终止进程
            if (errorCount < 8) {
                errorCount++;
                android.util.Log.e("RimeRenderer", "frame error #" + errorCount, t);
            }
        }
    }

    private int errorCount = 0;

    private void quatToMat3(float[] q, float[] out) {
        float w = q[0];
        float x = q[1];
        float y = q[2];
        float z = q[3];
        out[0] = 1f - 2f * (y * y + z * z);
        out[1] = 2f * (x * y + w * z);
        out[2] = 2f * (x * z - w * y);
        out[3] = 2f * (x * y - w * z);
        out[4] = 1f - 2f * (x * x + z * z);
        out[5] = 2f * (y * z + w * x);
        out[6] = 2f * (x * z + w * y);
        out[7] = 2f * (y * z - w * x);
        out[8] = 1f - 2f * (x * x + y * y);
    }

    private void setLight(int i, float x, float y, float z, float radius, float r, float g, float b) {
        int o = i * 3;
        lightPos[o] = x;
        lightPos[o + 1] = y;
        lightPos[o + 2] = z;
        lightCol[o] = r;
        lightCol[o + 1] = g;
        lightCol[o + 2] = b;
        lightRad[i] = radius;
    }

    private static void unpackPaddleRgb(int argb, float[] out) {
        int v = argb & 0x00FFFFFF;
        if (v == 0) {
            out[0] = 0.30f; out[1] = 0.90f; out[2] = 1.0f;
        } else {
            out[0] = ((v >> 16) & 0xFF) / 255f;
            out[1] = ((v >> 8) & 0xFF) / 255f;
            out[2] = (v & 0xFF) / 255f;
        }
    }

    private void updateLights(GameCore core) {
        lightGlow = session.lighting ? Math.max(0f, Math.min(GameCore.GLOW_MAX, session.glow)) : 0f;
        for (int i = 0; i < MAX_LIGHTS; i++) {
            lightPos[i * 3] = 0f;
            lightPos[i * 3 + 1] = 0f;
            lightPos[i * 3 + 2] = 0f;
            lightCol[i * 3] = 0f;
            lightCol[i * 3 + 1] = 0f;
            lightCol[i * 3 + 2] = 0f;
            lightRad[i] = 0f;
        }
        if (lightGlow <= 0f) return;
        int n = 0;
        setLight(n++, core.ballPos[0], core.ballPos[1], core.ballPos[2], 5.6f, 0.50f, 0.80f, 1.0f);
        unpackPaddleRgb(session.paddleColor, paddleRgb);
        setLight(n++, core.paddleX, 0.5f, -0.9f, 4.4f,
                0.30f + 0.70f * paddleRgb[0], 0.30f + 0.70f * paddleRgb[1], 0.30f + 0.70f * paddleRgb[2]);
        List<GameSession.Particle> ps = session.particles;
        int[] pick = pickIdx;
        float[] pickS = pickScore;
        for (int k = 0; k < 4; k++) {
            pick[k] = -1;
            pickS[k] = -1f;
        }
        int pcount = Math.min(ps.size(), GameSession.MAX_PARTICLES);
        for (int i = 0; i < pcount; i++) {
            GameSession.Particle p = ps.get(i);
            float s = p.size * (0.35f + 0.65f * (p.life / p.maxLife));
            for (int k = 0; k < 4; k++) {
                if (s > pickS[k]) {
                    for (int j = 3; j > k; j--) {
                        pickS[j] = pickS[j - 1];
                        pick[j] = pick[j - 1];
                    }
                    pickS[k] = s;
                    pick[k] = i;
                    break;
                }
            }
        }
        for (int k = 0; k < 4 && n < MAX_LIGHTS; k++) {
            if (pick[k] < 0) continue;
            GameSession.Particle p = ps.get(pick[k]);
            setLight(n++, p.x, p.y, p.z, 2.8f + pickS[k] * 6.0f, p.r, p.g, p.b);
        }
    }

    private void uploadLights(int posLoc, int colLoc, int radLoc, int glowLoc, int specLoc) {
        GLES20.glUniform3fv(posLoc, MAX_LIGHTS, lightPos, 0);
        GLES20.glUniform3fv(colLoc, MAX_LIGHTS, lightCol, 0);
        GLES20.glUniform1fv(radLoc, MAX_LIGHTS, lightRad, 0);
        GLES20.glUniform1f(glowLoc, lightGlow);
        if (specLoc >= 0) GLES20.glUniform1f(specLoc, specScale);
    }

    /** 引擎 1.0 debug_lines：将线段渲染为细长方块（每段 6 个 float），兼容 GLES 与 Vulkan 同一布局。 */
    private void drawDebugLines() {
        if (!session.debugDraw) return;
        int n = session.debugLines(debugLineBuf);
        if (n < 6) return;
        int segs = Math.min(n / 6, debugLineBuf.length / 6);
        for (int s = 0; s < segs; s++) {
            int o = s * 6;
            float x0 = debugLineBuf[o], y0 = debugLineBuf[o + 1], z0 = debugLineBuf[o + 2];
            float x1 = debugLineBuf[o + 3], y1 = debugLineBuf[o + 4], z1 = debugLineBuf[o + 5];
            float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
            float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (!(len > 1e-4f) || Float.isNaN(len) || Float.isInfinite(len)) continue;
            float ax = dx / len, ay = dy / len, az = dz / len;
            float ux = 0f, uy = 1f, uz = 0f;
            if (Math.abs(ay) > 0.95f) { ux = 1f; uy = 0f; uz = 0f; }
            float zx = ay * uz - az * uy;
            float zy = az * ux - ax * uz;
            float zz = ax * uy - ay * ux;
            float zl = (float) Math.sqrt(zx * zx + zy * zy + zz * zz);
            if (!(zl > 1e-4f)) continue;
            zx /= zl; zy /= zl; zz /= zl;
            float yx = zy * az - zz * ay;
            float yy = zz * ax - zx * az;
            float yz = zx * ay - zy * ax;
            lineRot[0] = ax; lineRot[1] = ay; lineRot[2] = az;
            lineRot[3] = yx; lineRot[4] = yy; lineRot[5] = yz;
            lineRot[6] = zx; lineRot[7] = zy; lineRot[8] = zz;
            drawMesh(cube, (x0 + x1) * 0.5f, (y0 + y1) * 0.5f, (z0 + z1) * 0.5f, lineRot,
                    len, 0.018f, 0.018f, 0.25f, 1.0f, 0.55f, 1.4f, 0.1f, 0.0f, 1f, 0f);
        }
    }

    private void drawMesh(Mesh mesh, float px, float py, float pz, float[] rot, float sx, float sy, float sz, float r, float g, float b, float emissive, float spec, float rim, float alpha, float pattern) {
        GLES20.glUniform3f(uPos, px, py, pz);
        GLES20.glUniformMatrix3fv(uRot, 1, false, rot, 0);
        GLES20.glUniform3f(uScale, sx, sy, sz);
        GLES20.glUniform3f(uColor, r, g, b);
        GLES20.glUniform1f(uEmissive, emissive);
        GLES20.glUniform1f(uSpec, spec);
        GLES20.glUniform1f(uRim, rim);
        GLES20.glUniform1f(uAlpha, alpha);
        GLES20.glUniform1f(uPattern, pattern);
        mesh.draw();
    }

    private void drawBox(float cx, float cy, float cz, float sx, float sy, float sz, float r, float g, float b, float emissive, float spec, float rim) {
        drawMesh(cube, cx, cy, cz, IDENT3, sx, sy, sz, r, g, b, emissive, spec, rim, 1f, 0f);
    }

    private void destroyMsaaTarget() {
        if (msaaFbo != 0) {
            int[] f = {msaaFbo};
            GLES20.glDeleteFramebuffers(1, f, 0);
            msaaFbo = 0;
        }
        if (msaaColorRbo != 0) {
            int[] r = {msaaColorRbo};
            GLES20.glDeleteRenderbuffers(1, r, 0);
            msaaColorRbo = 0;
        }
        if (msaaDepthRbo != 0) {
            int[] r = {msaaDepthRbo};
            GLES20.glDeleteRenderbuffers(1, r, 0);
            msaaDepthRbo = 0;
        }
        msaaSamples = -1;
    }

    private int ensureMsaaTarget() {
        int want = session.antialias ? GameCore.clampAaSamples(session.aaSamples) : 0;
        if (want > maxMsaaSamples) want = maxMsaaSamples;
        if (want < 2) want = 0;
        if (want == msaaSamples) return msaaFbo != 0 ? msaaSamples : 0;
        destroyMsaaTarget();
        if (want == 0 || viewW <= 0 || viewH <= 0) {
            msaaSamples = want;
            return 0;
        }
        int[] fbo = new int[1];
        int[] col = new int[1];
        int[] dep = new int[1];
        GLES20.glGenFramebuffers(1, fbo, 0);
        GLES20.glGenRenderbuffers(1, col, 0);
        GLES20.glGenRenderbuffers(1, dep, 0);
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, col[0]);
        GLES30.glRenderbufferStorageMultisample(GLES20.GL_RENDERBUFFER, want, GLES30.GL_RGBA8, viewW, viewH);
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, dep[0]);
        GLES30.glRenderbufferStorageMultisample(GLES20.GL_RENDERBUFFER, want, GLES20.GL_DEPTH_COMPONENT16, viewW, viewH);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, fbo[0]);
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_COLOR_ATTACHMENT0, GLES20.GL_RENDERBUFFER, col[0]);
        GLES20.glFramebufferRenderbuffer(GLES20.GL_FRAMEBUFFER, GLES20.GL_DEPTH_ATTACHMENT, GLES20.GL_RENDERBUFFER, dep[0]);
        int status = GLES20.glCheckFramebufferStatus(GLES20.GL_FRAMEBUFFER);
        GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        GLES20.glBindRenderbuffer(GLES20.GL_RENDERBUFFER, 0);
        if (status != GLES20.GL_FRAMEBUFFER_COMPLETE) {
            int[] f = {fbo[0]};
            GLES20.glDeleteFramebuffers(1, f, 0);
            f[0] = col[0];
            GLES20.glDeleteRenderbuffers(1, f, 0);
            f[0] = dep[0];
            GLES20.glDeleteRenderbuffers(1, f, 0);
            msaaSamples = want;
            return 0;
        }
        msaaFbo = fbo[0];
        msaaColorRbo = col[0];
        msaaDepthRbo = dep[0];
        msaaSamples = want;
        return want;
    }

    private void draw() {
        int samples = ensureMsaaTarget();
        if (samples > 0) {
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, msaaFbo);
        }
        if (instReady) {
            drawInstancedPath();
        } else {
            drawFallback();
        }
        if (samples > 0) {
            GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, msaaFbo);
            GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, 0);
            GLES30.glBlitFramebuffer(0, 0, viewW, viewH, 0, 0, viewW, viewH,
                    GLES20.GL_COLOR_BUFFER_BIT, GLES20.GL_NEAREST);
            GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
        }
    }

    private void putInst(int group, float x, float y, float z, float sx, float sy, float sz,
                         float r, float g, float b, float emissive, float spec, float rim,
                         float alpha, float pattern) {
        if (instCursor >= MAX_INSTANCES) return;
        if (instCount[group] == 0) instStart[group] = instCursor;
        int o = (instStart[group] + instCount[group]) * INST_FLOATS;
        instArr[o] = x;
        instArr[o + 1] = y;
        instArr[o + 2] = z;
        instArr[o + 3] = pattern;
        instArr[o + 4] = sx;
        instArr[o + 5] = sy;
        instArr[o + 6] = sz;
        instArr[o + 7] = emissive;
        instArr[o + 8] = r;
        instArr[o + 9] = g;
        instArr[o + 10] = b;
        instArr[o + 11] = spec;
        instArr[o + 12] = rim;
        instArr[o + 13] = alpha;
        instArr[o + 14] = 0f;
        instArr[o + 15] = 0f;
        instCount[group]++;
        instCursor++;
    }

    private void drawInstGroup(int group) {
        int n = instCount[group];
        if (n <= 0) return;
        Mesh mesh = group == 0 ? cube : group == 1 ? sphere : group == 2 ? plane : disc;
        mesh.drawInstanced(instVbo[0], instStart[group] * INST_FLOATS * 4, n);
    }

    private float scenePaddleHalfX(int tail) {
        float v = sceneBuf[tail + Scene.TAIL_PADDLE_HALF_X];
        if (!(v > 0.05f)) return GameCore.PADDLE_HALF_X;
        return Math.max(GameCore.PADDLE_HALF_X_MIN, Math.min(GameCore.PADDLE_HALF_X_MAX, v));
    }

    private float currentBallRadius() {
        float r = session.ballRadius;
        return r < GameCore.BALL_RADIUS_MIN ? GameCore.BALL_RADIUS_MIN
                : (r > GameCore.BALL_RADIUS_MAX ? GameCore.BALL_RADIUS_MAX : r);
    }

    private Mesh currentBallMesh() {
        Mesh[] list = ballMeshes;
        if (list == null) return sphere;
        int idx = session.ballShape;
        if (idx < 0 || idx >= list.length) idx = 0;
        return list[idx];
    }

    private void currentBallRgb() {
        unpackBallRgb(session.ballColor, ballRgb);
    }

    private static void unpackBallRgb(int argb, float[] out) {
        out[0] = ((argb >> 16) & 0xFF) / 255f;
        out[1] = ((argb >> 8) & 0xFF) / 255f;
        out[2] = (argb & 0xFF) / 255f;
    }

    private void drawInstancedPath() {
        GameCore core = session.core;
        updateLights(core);
        session.packScene(sceneBuf);
        int tail = Scene.TAIL_POS;
        float sceneGlow = sceneBuf[tail + Scene.TAIL_GLOW];
        lightGlow = Math.max(0f, Math.min(GameCore.GLOW_MAX, sceneGlow));
        specScale = GameCore.clampSpecular(sceneBuf[tail + Scene.TAIL_SPECULAR]);
        float paddleHalfX = scenePaddleHalfX(tail);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        drawBackground(sceneGlow);
        drawFloor();

        instCursor = 0;
        for (int g = 0; g < GROUPS; g++) instCount[g] = 0;
        putInst(0, -4.25f, 1.6f, -4.9f, 0.5f, 3.2f, 14.0f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f, 1f, 0f);
        putInst(0, 4.25f, 1.6f, -4.9f, 0.5f, 3.2f, 14.0f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f, 1f, 0f);
        putInst(0, 0f, 1.8f, -11.15f, 9.0f, 3.6f, 0.5f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f, 1f, 0f);
        putInst(0, -4.04f, 0.06f, -4.9f, 0.1f, 0.1f, 14.0f, 0.08f, 0.85f, 1.0f, 1.25f, 0.1f, 0.0f, 1f, 0f);
        putInst(0, 4.04f, 0.06f, -4.9f, 0.1f, 0.1f, 14.0f, 0.08f, 0.85f, 1.0f, 1.25f, 0.1f, 0.0f, 1f, 0f);
        putInst(0, 0f, 1.55f, -10.88f, 8.0f, 0.06f, 0.04f, 0.85f, 0.28f, 1.0f, 1.3f, 0.1f, 0.0f, 1f, 0f);
        for (int i = 0; i < core.bricks.size(); i++) {
            GameCore.Brick b = core.bricks.get(i);
            float v = 0.72f + 0.14f * (b.hp - 1);
            float em = 0.24f + 0.16f * (b.hp - 1);
            putInst(0, b.x, b.y, b.z, GameCore.BRICK_HALF_X * 2f, GameCore.BRICK_HALF_Y * 2f, GameCore.BRICK_HALF_Z * 2f,
                    b.r * v, b.g * v, b.b * v, em, 0.38f, 0.55f, 1f, 0f);
        }
        float pr = sceneBuf[10], pg = sceneBuf[11], pb = sceneBuf[12];
        if (pr + pg + pb < 0.02f) {
            unpackPaddleRgb(session.paddleColor, paddleRgb);
            pr = paddleRgb[0]; pg = paddleRgb[1]; pb = paddleRgb[2];
        }
        putInst(0, sceneBuf[7], GameCore.PADDLE_HALF_Y, GameCore.PADDLE_Z,
                paddleHalfX * 2f, GameCore.PADDLE_HALF_Y * 2f, GameCore.PADDLE_HALF_Z * 2f,
                pr, pg, pb, 0.38f, 0.55f, 0.9f, 1f, 0f);
        List<GameSession.Particle> particles = session.particles;
        for (int i = 0; i < particles.size(); i++) {
            GameSession.Particle p = particles.get(i);
            float s = p.size * (0.35f + 0.65f * (p.life / p.maxLife));
            putInst(0, p.x, p.y, p.z, s, s, s, p.r, p.g, p.b, 1.0f, 0.25f, 0.0f, 1f, 0f);
        }
        int surfCount = Math.min((int) sceneBuf[Scene.SURFACES_COUNT], Scene.MAX_SURFACES);
        for (int g = 0; g < GROUPS; g++) {
            for (int i = 0; i < surfCount; i++) {
                int o = Scene.SURFACES_OFF + i * Scene.SURF_STRIDE;
                if ((int) sceneBuf[o + 3] != g) continue;
                float alpha = sceneBuf[o + 13];
                if (alpha < 1f) continue;
                putInst(g, sceneBuf[o], sceneBuf[o + 1], sceneBuf[o + 2],
                        sceneBuf[o + 4], sceneBuf[o + 5], sceneBuf[o + 6],
                        sceneBuf[o + 7], sceneBuf[o + 8], sceneBuf[o + 9],
                        sceneBuf[o + 10] * Math.max(sceneGlow, 0.15f),
                        sceneBuf[o + 11], sceneBuf[o + 12], alpha, sceneBuf[o + 14]);
            }
        }

        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_BLEND);
        if (instCursor > 0) {
            instUpload.clear();
            instUpload.put(instArr, 0, instCursor * INST_FLOATS);
            instUpload.flip();
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, instVbo[0]);
            GLES30.glBufferSubData(GLES30.GL_ARRAY_BUFFER, 0, instCursor * INST_FLOATS * 4, instUpload);
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0);
        }
        GLES20.glUseProgram(progInst);
        GLES20.glUniformMatrix4fv(uInstViewProj, 1, false, viewProj, 0);
        GLES20.glUniform3f(uInstCamera, EYE[0], EYE[1], EYE[2]);
        uploadLights(uInstLightPos, uInstLightCol, uInstLightRad, uInstGlow, uInstSpecScale);
        for (int g = 0; g < GROUPS; g++) drawInstGroup(g);

        GLES20.glUseProgram(progObj);
        GLES20.glUniformMatrix4fv(uViewProj, 1, false, viewProj, 0);
        GLES20.glUniform3f(uCamera, EYE[0], EYE[1], EYE[2]);
        uploadLights(uObjLightPos, uObjLightCol, uObjLightRad, uObjGlow, uObjSpecScale);
        float ballR = currentBallRadius();
        Mesh ballMesh = currentBallMesh();
        currentBallRgb();
        quatToMat3(core.ballRot, ballRotMat);
        drawMesh(ballMesh, core.ballPos[0], core.ballPos[1], core.ballPos[2], ballRotMat,
                ballR * 2f, ballR * 2f, ballR * 2f,
                ballRgb[0], ballRgb[1], ballRgb[2], 0.22f, 0.95f, 0.8f, 1f, 1f);
        drawDebugLines();

        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDepthMask(false);
        float hFactor = Math.max(0f, Math.min(1f, (core.ballPos[1] - ballR) / 1.0f));
        float shadowD = ballR * 2.5f * (1.0f - 0.25f * hFactor);
        drawMesh(disc, core.ballPos[0], 0.02f, core.ballPos[2], IDENT3, shadowD, 1f, shadowD,
                0f, 0f, 0f, 0f, 0f, 0f, 0.42f - 0.18f * hFactor, 0f);
        GLES20.glDepthMask(true);

        if (surfCount > 0) {
            for (int i = 0; i < surfCount; i++) {
                int o = Scene.SURFACES_OFF + i * Scene.SURF_STRIDE;
                float alpha = sceneBuf[o + 13];
                if (alpha >= 1f) continue;
                int shape = (int) sceneBuf[o + 3];
                Mesh mesh = shape == Scene.SHAPE_SPHERE ? sphere : shape == Scene.SHAPE_PLANE ? plane
                        : shape == Scene.SHAPE_DISC ? disc : cube;
                drawMesh(mesh, sceneBuf[o], sceneBuf[o + 1], sceneBuf[o + 2], IDENT3,
                        sceneBuf[o + 4], sceneBuf[o + 5], sceneBuf[o + 6],
                        sceneBuf[o + 7], sceneBuf[o + 8], sceneBuf[o + 9],
                        sceneBuf[o + 10] * Math.max(sceneGlow, 0.15f),
                        sceneBuf[o + 11], sceneBuf[o + 12], alpha, sceneBuf[o + 14]);
            }
        }
        GLES20.glDisable(GLES20.GL_BLEND);
    }

    private void drawFallback() {
        GameCore core = session.core;
        updateLights(core);
        session.packScene(sceneBuf);
        int tail = Scene.TAIL_POS;
        float sceneGlow = sceneBuf[tail + Scene.TAIL_GLOW];
        lightGlow = Math.max(0f, Math.min(GameCore.GLOW_MAX, sceneGlow));
        specScale = GameCore.clampSpecular(sceneBuf[tail + Scene.TAIL_SPECULAR]);
        float paddleHalfX = scenePaddleHalfX(tail);
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        drawBackground(sceneGlow);
        drawFloor();

        GLES20.glUseProgram(progObj);
        GLES20.glUniformMatrix4fv(uViewProj, 1, false, viewProj, 0);
        GLES20.glUniform3f(uCamera, EYE[0], EYE[1], EYE[2]);
        uploadLights(uObjLightPos, uObjLightCol, uObjLightRad, uObjGlow, uObjSpecScale);

        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(true);

        drawBox(-4.25f, 1.6f, -4.9f, 0.5f, 3.2f, 14.0f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f);
        drawBox(4.25f, 1.6f, -4.9f, 0.5f, 3.2f, 14.0f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f);
        drawBox(0f, 1.8f, -11.15f, 9.0f, 3.6f, 0.5f, 0.085f, 0.13f, 0.26f, 0.04f, 0.5f, 0.35f);

        drawBox(-4.04f, 0.06f, -4.9f, 0.1f, 0.1f, 14.0f, 0.08f, 0.85f, 1.0f, 1.25f, 0.1f, 0.0f);
        drawBox(4.04f, 0.06f, -4.9f, 0.1f, 0.1f, 14.0f, 0.08f, 0.85f, 1.0f, 1.25f, 0.1f, 0.0f);
        drawBox(0f, 1.55f, -10.88f, 8.0f, 0.06f, 0.04f, 0.85f, 0.28f, 1.0f, 1.3f, 0.1f, 0.0f);

        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        GLES20.glDepthMask(false);
        float ballR = currentBallRadius();
        float hFactor = Math.max(0f, Math.min(1f, (core.ballPos[1] - ballR) / 1.0f));
        float shadowD = ballR * 2.5f * (1.0f - 0.25f * hFactor);
        drawMesh(disc, core.ballPos[0], 0.02f, core.ballPos[2], IDENT3, shadowD, 1f, shadowD, 0f, 0f, 0f, 0f, 0f, 0f, 0.42f - 0.18f * hFactor, 0f);
        GLES20.glDepthMask(true);
        GLES20.glDisable(GLES20.GL_BLEND);

        for (int i = 0; i < core.bricks.size(); i++) {
            GameCore.Brick b = core.bricks.get(i);
            float v = 0.72f + 0.14f * (b.hp - 1);
            float em = 0.24f + 0.16f * (b.hp - 1);
            drawMesh(cube, b.x, b.y, b.z, IDENT3, GameCore.BRICK_HALF_X * 2f, GameCore.BRICK_HALF_Y * 2f, GameCore.BRICK_HALF_Z * 2f, b.r * v, b.g * v, b.b * v, em, 0.38f, 0.55f, 1f, 0f);
        }

        float fr = sceneBuf[10], fg = sceneBuf[11], fb = sceneBuf[12];
        if (fr + fg + fb < 0.02f) {
            unpackPaddleRgb(session.paddleColor, paddleRgb);
            fr = paddleRgb[0]; fg = paddleRgb[1]; fb = paddleRgb[2];
        }
        drawBox(core.paddleX, GameCore.PADDLE_HALF_Y, GameCore.PADDLE_Z, paddleHalfX * 2f, GameCore.PADDLE_HALF_Y * 2f, GameCore.PADDLE_HALF_Z * 2f, fr, fg, fb, 0.38f, 0.55f, 0.9f);

        float fbBallR = currentBallRadius();
        Mesh fbBallMesh = currentBallMesh();
        currentBallRgb();
        quatToMat3(core.ballRot, ballRotMat);
        drawMesh(fbBallMesh, core.ballPos[0], core.ballPos[1], core.ballPos[2], ballRotMat, fbBallR * 2f, fbBallR * 2f, fbBallR * 2f, ballRgb[0], ballRgb[1], ballRgb[2], 0.22f, 0.95f, 0.8f, 1f, 1f);
        drawDebugLines();

        List<GameSession.Particle> particles = session.particles;
        for (int i = 0; i < particles.size(); i++) {
            GameSession.Particle p = particles.get(i);
            float s = p.size * (0.35f + 0.65f * (p.life / p.maxLife));
            drawMesh(cube, p.x, p.y, p.z, IDENT3, s, s, s, p.r, p.g, p.b, 1.0f, 0.25f, 0.0f, 1f, 0f);
        }

        // 模组场景表面（盒子/球体/平面/圆盘），stride 16
        int surfCount = Math.min((int) sceneBuf[Scene.SURFACES_COUNT], Scene.MAX_SURFACES);
        if (surfCount > 0) {
            GLES20.glEnable(GLES20.GL_BLEND);
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
            for (int i = 0; i < surfCount; i++) {
                int o = Scene.SURFACES_OFF + i * Scene.SURF_STRIDE;
                int shape = (int) sceneBuf[o + 3];
                float sx = sceneBuf[o + 4], sy = sceneBuf[o + 5], sz = sceneBuf[o + 6];
                float r = sceneBuf[o + 7], g = sceneBuf[o + 8], b = sceneBuf[o + 9];
                float emissive = sceneBuf[o + 10] * Math.max(sceneGlow, 0.15f);
                float spec = sceneBuf[o + 11];
                float rim = sceneBuf[o + 12];
                float alpha = sceneBuf[o + 13];
                float pattern = sceneBuf[o + 14];
                Mesh mesh = shape == Scene.SHAPE_SPHERE ? sphere : shape == Scene.SHAPE_PLANE ? plane : shape == Scene.SHAPE_DISC ? disc : cube;
                drawMesh(mesh, sceneBuf[o], sceneBuf[o + 1], sceneBuf[o + 2], IDENT3, sx, sy, sz, r, g, b, emissive, spec, rim, alpha, pattern);
            }
            GLES20.glDisable(GLES20.GL_BLEND);
        }
    }
}
