package com.rimebreakout;

import android.opengl.GLES20;
import android.opengl.GLES30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/**
 * GPU 常驻网格：位置/法线交错存入 VBO，索引存入 IBO，绘制全部通过 VAO + 整数偏移执行。
 * 严禁在 GL_ARRAY_BUFFER 已绑定 VBO 时混用 Buffer 指针版 glVertexAttribPointer（会被驱动当作 VBO 内字节偏移）。
 */
final class Mesh {
    static final int ATTR_POS = 0;
    static final int ATTR_NORMAL = 1;
    private static final int VERTEX_STRIDE_BYTES = 6 * 4;

    private final int vertexCount;
    private final int indexCount;
    private final float[] interleaved;
    private final short[] indices;

    private int vbo = 0;
    private int ibo = 0;
    private int vaoObj = 0;
    private int vaoInst = 0;

    private Mesh(float[] p, float[] n, short[] ind) {
        vertexCount = p.length / 3;
        indexCount = ind.length;
        indices = ind;
        interleaved = new float[vertexCount * 6];
        for (int i = 0; i < vertexCount; i++) {
            interleaved[i * 6] = p[i * 3];
            interleaved[i * 6 + 1] = p[i * 3 + 1];
            interleaved[i * 6 + 2] = p[i * 3 + 2];
            interleaved[i * 6 + 3] = n[i * 3];
            interleaved[i * 6 + 4] = n[i * 3 + 1];
            interleaved[i * 6 + 5] = n[i * 3 + 2];
        }
    }

    static FloatBuffer floatBuffer(float[] a) {
        FloatBuffer b = ByteBuffer.allocateDirect(a.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        b.put(a);
        b.position(0);
        return b;
    }

    static ShortBuffer shortBuffer(short[] a) {
        ShortBuffer b = ByteBuffer.allocateDirect(a.length * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
        b.put(a);
        b.position(0);
        return b;
    }

    /** 在 GL 线程（onSurfaceCreated）调用一次，上传顶点/索引并构建实例化与非实例化两套 VAO。 */
    void initGl() {
        int[] ids = new int[1];
        GLES20.glGenBuffers(1, ids, 0);
        vbo = ids[0];
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, interleaved.length * 4, floatBuffer(interleaved), GLES20.GL_STATIC_DRAW);

        GLES20.glGenBuffers(1, ids, 0);
        ibo = ids[0];
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.length * 2, shortBuffer(indices), GLES20.GL_STATIC_DRAW);

        // 非实例化 VAO：attr 0=位置、attr 1=法线，divisor 均为 0
        int[] vaos = new int[1];
        GLES30.glGenVertexArrays(1, vaos, 0);
        vaoObj = vaos[0];
        GLES30.glBindVertexArray(vaoObj);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glEnableVertexAttribArray(ATTR_POS);
        GLES20.glVertexAttribPointer(ATTR_POS, 3, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, 0);
        GLES20.glEnableVertexAttribArray(ATTR_NORMAL);
        GLES20.glVertexAttribPointer(ATTR_NORMAL, 3, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, 12);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES30.glBindVertexArray(0);

        // 实例化 VAO：attr 0/1 来自本网格 VBO（divisor 0），attr 2..5 在 drawInstanced 时指向实例 VBO（divisor 1）
        GLES30.glGenVertexArrays(1, vaos, 0);
        vaoInst = vaos[0];
        GLES30.glBindVertexArray(vaoInst);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo);
        GLES20.glEnableVertexAttribArray(ATTR_POS);
        GLES20.glVertexAttribPointer(ATTR_POS, 3, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, 0);
        GLES20.glEnableVertexAttribArray(ATTR_NORMAL);
        GLES20.glVertexAttribPointer(ATTR_NORMAL, 3, GLES20.GL_FLOAT, false, VERTEX_STRIDE_BYTES, 12);
        for (int i = 2; i <= 5; i++) {
            GLES30.glVertexAttribDivisor(i, 1);
            GLES20.glDisableVertexAttribArray(i);
        }
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GLES30.glBindVertexArray(0);

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0);
    }

    /** 非实例化绘制（使用本网格专属 VAO，不污染外部属性状态）。 */
    void draw() {
        if (vaoObj != 0) {
            GLES30.glBindVertexArray(vaoObj);
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0);
            GLES30.glBindVertexArray(0);
        }
    }

    /**
     * 实例化绘制：实例数据位于 instVbo 的 byteOffset 处。
     * attr 2..5 修改只作用于本网格的 vaoInst，不会影响任何普通绘制通道。
     */
    void drawInstanced(int instVbo, int byteOffset, int primcount) {
        if (vaoInst == 0 || primcount <= 0) return;
        GLES30.glBindVertexArray(vaoInst);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, instVbo);
        int stride = 16 * 4;
        GLES20.glEnableVertexAttribArray(2);
        GLES20.glVertexAttribPointer(2, 4, GLES20.GL_FLOAT, false, stride, byteOffset);
        GLES20.glEnableVertexAttribArray(3);
        GLES20.glVertexAttribPointer(3, 4, GLES20.GL_FLOAT, false, stride, byteOffset + 16);
        GLES20.glEnableVertexAttribArray(4);
        GLES20.glVertexAttribPointer(4, 4, GLES20.GL_FLOAT, false, stride, byteOffset + 32);
        GLES20.glEnableVertexAttribArray(5);
        GLES20.glVertexAttribPointer(5, 4, GLES20.GL_FLOAT, false, stride, byteOffset + 48);
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0);
        GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0, primcount);
        GLES30.glBindVertexArray(0);
    }

    static Mesh cube() {
        float[][] nrm = {
                {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}
        };
        float[][] uax = {
                {0, 1, 0}, {0, 1, 0}, {1, 0, 0}, {1, 0, 0}, {1, 0, 0}, {1, 0, 0}
        };
        float[][] vax = {
                {0, 0, 1}, {0, 0, 1}, {0, 0, 1}, {0, 0, 1}, {0, 1, 0}, {0, 1, 0}
        };
        float[] p = new float[24 * 3];
        float[] n = new float[24 * 3];
        short[] ind = new short[36];
        int vi = 0;
        int ii = 0;
        for (int f = 0; f < 6; f++) {
            int base = vi;
            for (int c = 0; c < 4; c++) {
                float su = (c == 0 || c == 3) ? -0.5f : 0.5f;
                float sv = (c == 0 || c == 1) ? -0.5f : 0.5f;
                for (int k = 0; k < 3; k++) {
                    p[vi * 3 + k] = nrm[f][k] * 0.5f + uax[f][k] * su + vax[f][k] * sv;
                    n[vi * 3 + k] = nrm[f][k];
                }
                vi++;
            }
            ind[ii++] = (short) base;
            ind[ii++] = (short) (base + 1);
            ind[ii++] = (short) (base + 2);
            ind[ii++] = (short) base;
            ind[ii++] = (short) (base + 2);
            ind[ii++] = (short) (base + 3);
        }
        return new Mesh(p, n, ind);
    }

    static Mesh sphere(int latSeg, int lonSeg) {
        int rows = latSeg + 1;
        int cols = lonSeg + 1;
        float[] p = new float[rows * cols * 3];
        float[] n = new float[rows * cols * 3];
        int v = 0;
        for (int i = 0; i < rows; i++) {
            double phi = Math.PI * i / latSeg;
            float sp = (float) Math.sin(phi);
            float cp = (float) Math.cos(phi);
            for (int j = 0; j < cols; j++) {
                double theta = 2.0 * Math.PI * j / lonSeg;
                float nx = sp * (float) Math.cos(theta);
                float ny = cp;
                float nz = sp * (float) Math.sin(theta);
                p[v * 3] = nx * 0.5f;
                p[v * 3 + 1] = ny * 0.5f;
                p[v * 3 + 2] = nz * 0.5f;
                n[v * 3] = nx;
                n[v * 3 + 1] = ny;
                n[v * 3 + 2] = nz;
                v++;
            }
        }
        short[] ind = new short[latSeg * lonSeg * 6];
        int ii = 0;
        for (int i = 0; i < latSeg; i++) {
            for (int j = 0; j < lonSeg; j++) {
                int a = i * cols + j;
                int b = a + cols;
                ind[ii++] = (short) a;
                ind[ii++] = (short) b;
                ind[ii++] = (short) (a + 1);
                ind[ii++] = (short) (a + 1);
                ind[ii++] = (short) b;
                ind[ii++] = (short) (b + 1);
            }
        }
        return new Mesh(p, n, ind);
    }

    /** 正八面体：8 个独立三角面，顶点半径 0.5（与球体等外接尺寸），平面法线呈现棱角。 */
    static Mesh octahedron() {
        float[][] v = {
                {0.5f, 0f, 0f}, {-0.5f, 0f, 0f}, {0f, 0.5f, 0f},
                {0f, -0.5f, 0f}, {0f, 0f, 0.5f}, {0f, 0f, -0.5f}
        };
        int[][] faces = {
                {0, 2, 4}, {2, 1, 4}, {1, 3, 4}, {3, 0, 4},
                {2, 0, 5}, {1, 2, 5}, {3, 1, 5}, {0, 3, 5}
        };
        float[] p = new float[24 * 3];
        float[] n = new float[24 * 3];
        short[] ind = new short[24];
        int o = 0;
        for (int f = 0; f < 8; f++) {
            int ia = faces[f][0], ib = faces[f][1], ic = faces[f][2];
            float ax = v[ia][0], ay = v[ia][1], az = v[ia][2];
            float ux = v[ib][0] - ax, uy = v[ib][1] - ay, uz = v[ib][2] - az;
            float wx = v[ic][0] - ax, wy = v[ic][1] - ay, wz = v[ic][2] - az;
            float nx = uy * wz - uz * wy;
            float ny = uz * wx - ux * wz;
            float nz = ux * wy - uy * wx;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-6f) len = 1f;
            nx /= len; ny /= len; nz /= len;
            float cx = v[ia][0] + v[ib][0] + v[ic][0];
            float cy = v[ia][1] + v[ib][1] + v[ic][1];
            float cz = v[ia][2] + v[ib][2] + v[ic][2];
            if (nx * cx + ny * cy + nz * cz < 0f) {
                nx = -nx; ny = -ny; nz = -nz;
                int t = ib; ib = ic; ic = t;
            }
            int[] tri = {ia, ib, ic};
            for (int k = 0; k < 3; k++) {
                p[o * 3] = v[tri[k]][0];
                p[o * 3 + 1] = v[tri[k]][1];
                p[o * 3 + 2] = v[tri[k]][2];
                n[o * 3] = nx;
                n[o * 3 + 1] = ny;
                n[o * 3 + 2] = nz;
                ind[o] = (short) o;
                o++;
            }
        }
        return new Mesh(p, n, ind);
    }

    /** 圆环：外径 1.0，主半径 0.30、管半径 0.20，与球体缩放一致。 */
    static Mesh torus(int majorSeg, int minorSeg) {
        final float majorR = 0.30f;
        final float minorR = 0.20f;
        int cols = minorSeg + 1;
        int count = majorSeg * cols;
        float[] p = new float[count * 3];
        float[] n = new float[count * 3];
        int vi = 0;
        for (int i = 0; i < majorSeg; i++) {
            double u = 2.0 * Math.PI * i / majorSeg;
            float cu = (float) Math.cos(u);
            float su = (float) Math.sin(u);
            for (int j = 0; j < cols; j++) {
                double t = 2.0 * Math.PI * j / minorSeg;
                float ct = (float) Math.cos(t);
                float st = (float) Math.sin(t);
                float rr = majorR + minorR * ct;
                p[vi * 3] = rr * cu;
                p[vi * 3 + 1] = minorR * st;
                p[vi * 3 + 2] = rr * su;
                n[vi * 3] = ct * cu;
                n[vi * 3 + 1] = st;
                n[vi * 3 + 2] = ct * su;
                vi++;
            }
        }
        short[] ind = new short[majorSeg * minorSeg * 6];
        int ii = 0;
        for (int i = 0; i < majorSeg; i++) {
            int i2 = (i + 1) % majorSeg;
            for (int j = 0; j < minorSeg; j++) {
                int a = i * cols + j;
                int b = i2 * cols + j;
                ind[ii++] = (short) a;
                ind[ii++] = (short) (a + 1);
                ind[ii++] = (short) b;
                ind[ii++] = (short) (a + 1);
                ind[ii++] = (short) (b + 1);
                ind[ii++] = (short) b;
            }
        }
        return new Mesh(p, n, ind);
    }

    static Mesh plane() {
        float[] p = {-0.5f, 0f, -0.5f, 0.5f, 0f, -0.5f, 0.5f, 0f, 0.5f, -0.5f, 0f, 0.5f};
        float[] n = {0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f};
        short[] ind = {0, 2, 1, 0, 3, 2};
        return new Mesh(p, n, ind);
    }

    static Mesh disc(int segments) {
        float[] p = new float[(segments + 2) * 3];
        float[] n = new float[(segments + 2) * 3];
        short[] ind = new short[segments * 3];
        p[0] = 0f;
        p[1] = 0f;
        p[2] = 0f;
        n[1] = 1f;
        for (int i = 0; i <= segments; i++) {
            double a = 2.0 * Math.PI * i / segments;
            float x = (float) Math.cos(a) * 0.5f;
            float z = (float) Math.sin(a) * 0.5f;
            p[(i + 1) * 3] = x;
            p[(i + 1) * 3 + 1] = 0f;
            p[(i + 1) * 3 + 2] = z;
            n[(i + 1) * 3 + 1] = 1f;
        }
        for (int i = 0; i < segments; i++) {
            ind[i * 3] = 0;
            ind[i * 3 + 1] = (short) (i + 2);
            ind[i * 3 + 2] = (short) (i + 1);
        }
        return new Mesh(p, n, ind);
    }
}
