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

    /** 网格构造辅助：顺序累积顶点与三角形索引。 */
    private static final class Builder {
        private float[] p = new float[512 * 3];
        private float[] n = new float[512 * 3];
        private short[] ind = new short[1024];
        private int vc = 0;
        private int ic = 0;

        int vert(float x, float y, float z, float nx, float ny, float nz) {
            if (vc >= p.length / 3) {
                float[] np = new float[p.length * 2];
                float[] nn = new float[n.length * 2];
                System.arraycopy(p, 0, np, 0, p.length);
                System.arraycopy(n, 0, nn, 0, n.length);
                p = np;
                n = nn;
            }
            p[vc * 3] = x;
            p[vc * 3 + 1] = y;
            p[vc * 3 + 2] = z;
            n[vc * 3] = nx;
            n[vc * 3 + 1] = ny;
            n[vc * 3 + 2] = nz;
            return vc++;
        }

        void tri(int a, int b, int c) {
            if (ic + 3 > ind.length) {
                short[] ni = new short[ind.length * 2];
                System.arraycopy(ind, 0, ni, 0, ind.length);
                ind = ni;
            }
            ind[ic++] = (short) a;
            ind[ic++] = (short) b;
            ind[ic++] = (short) c;
        }

        void quad(int a, int b, int c, int d) {
            tri(a, b, c);
            tri(a, c, d);
        }

        /** 添加独立三角面：按需翻转绕序保证法线与面朝外，返回平面法线。 */
        float[] addFlatTri(float[] a, float[] b, float[] c, float[] center) {
            float ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2];
            float wx = c[0] - a[0], wy = c[1] - a[1], wz = c[2] - a[2];
            float nx = uy * wz - uz * wy;
            float ny = uz * wx - ux * wz;
            float nz = ux * wy - uy * wx;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (len < 1e-9f) len = 1f;
            nx /= len; ny /= len; nz /= len;
            float fx = (a[0] + b[0] + c[0]) / 3f - center[0];
            float fy = (a[1] + b[1] + c[1]) / 3f - center[1];
            float fz = (a[2] + b[2] + c[2]) / 3f - center[2];
            int i1 = 1, i2 = 2;
            if (nx * fx + ny * fy + nz * fz < 0f) {
                nx = -nx; ny = -ny; nz = -nz;
                i1 = 2; i2 = 1;
            }
            float[][] src = {a, b, c};
            float[][] use = {src[0], src[i1], src[i2]};
            int base = vc;
            for (int k = 0; k < 3; k++) {
                vert(use[k][0], use[k][1], use[k][2], nx, ny, nz);
            }
            tri(base, base + 1, base + 2);
            return new float[]{nx, ny, nz};
        }

        Mesh build() {
            float[] pp = new float[vc * 3];
            float[] nn = new float[vc * 3];
            short[] ii = new short[ic];
            System.arraycopy(p, 0, pp, 0, pp.length);
            System.arraycopy(n, 0, nn, 0, nn.length);
            System.arraycopy(ind, 0, ii, 0, ii.length);
            return new Mesh(pp, nn, ii);
        }
    }

    /** 圆柱体：Y 轴方向，半径 0.35、半高 0.355（外接半径 0.5），侧面平滑、端盖平面。 */
    static Mesh cylinder(int seg) {
        final float r = 0.35f;
        final float h = 0.355f;
        Builder b = new Builder();
        int side = b.vc;
        for (int j = 0; j <= seg; j++) {
            double a = 2.0 * Math.PI * j / seg;
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            b.vert(ca * r, h, sa * r, ca, 0f, sa);
            b.vert(ca * r, -h, sa * r, ca, 0f, sa);
        }
        for (int j = 0; j < seg; j++) {
            int a = side + j * 2;
            int c = a + 2;
            b.quad(a, c, c + 1, a + 1);
        }
        for (int cap = 0; cap < 2; cap++) {
            float y = cap == 0 ? h : -h;
            float ny = cap == 0 ? 1f : -1f;
            int center = b.vert(0f, y, 0f, 0f, ny, 0f);
            int ring = b.vc;
            for (int j = 0; j <= seg; j++) {
                double a = 2.0 * Math.PI * j / seg;
                b.vert((float) Math.cos(a) * r, y, (float) Math.sin(a) * r, 0f, ny, 0f);
            }
            for (int j = 0; j < seg; j++) {
                if (cap == 0) b.tri(center, ring + j + 1, ring + j);
                else b.tri(center, ring + j, ring + j + 1);
            }
        }
        return b.build();
    }

    /** 圆锥体：底半径 0.40、顶点 y=+0.5、底面 y=-0.30（外接半径 0.5），侧面平滑、底面平面。 */
    static Mesh cone(int seg) {
        final float R = 0.40f;
        final float topY = 0.5f;
        final float botY = -0.30f;
        final float H = topY - botY;
        final float nl = (float) Math.sqrt(H * H + R * R);
        Builder b = new Builder();
        int apex = b.vert(0f, topY, 0f, R / nl, H / nl, 0f);
        int side = b.vc;
        for (int j = 0; j <= seg; j++) {
            double a = 2.0 * Math.PI * j / seg;
            float ca = (float) Math.cos(a);
            float sa = (float) Math.sin(a);
            b.vert(ca * R, botY, sa * R, ca * H / nl, R / nl, sa * H / nl);
        }
        for (int j = 0; j < seg; j++) {
            b.tri(apex, side + j + 1, side + j);
        }
        int center = b.vert(0f, botY, 0f, 0f, -1f, 0f);
        int ring = b.vc;
        for (int j = 0; j <= seg; j++) {
            double a = 2.0 * Math.PI * j / seg;
            b.vert((float) Math.cos(a) * R, botY, (float) Math.sin(a) * R, 0f, -1f, 0f);
        }
        for (int j = 0; j < seg; j++) {
            b.tri(center, ring + j, ring + j + 1);
        }
        return b.build();
    }

    /** 胶囊体：柱半径 0.32、柱半高 0.18，两端半球帽，总高 1.0。 */
    static Mesh capsule(int seg, int capLat) {
        final float r = 0.32f;
        final float h = 0.18f;
        Builder b = new Builder();
        // 上半球帽（顶点 -> 赤道）
        for (int i = 0; i <= capLat; i++) {
            double phi = Math.PI * 0.5 * i / capLat;
            float sp = (float) Math.sin(phi);
            float cp = (float) Math.cos(phi);
            for (int j = 0; j <= seg; j++) {
                double a = 2.0 * Math.PI * j / seg;
                float nx = cp * (float) Math.cos(a);
                float ny = sp;
                float nz = cp * (float) Math.sin(a);
                b.vert(nx * r, h + ny * r, nz * r, nx, ny, nz);
            }
        }
        // 下半球帽（赤道 -> 底点）
        int lower = b.vc;
        for (int i = 0; i <= capLat; i++) {
            double phi = Math.PI * 0.5 * i / capLat;
            float sp = (float) Math.sin(phi);
            float cp = (float) Math.cos(phi);
            for (int j = 0; j <= seg; j++) {
                double a = 2.0 * Math.PI * j / seg;
                float nx = cp * (float) Math.cos(a);
                float ny = -sp;
                float nz = cp * (float) Math.sin(a);
                b.vert(nx * r, -h + ny * r, nz * r, nx, ny, nz);
            }
        }
        int cols = seg + 1;
        int upperEq = 0; // 上半球第 0 行为赤道（phi=0）
        for (int j = 0; j < seg; j++) {
            // 中段圆柱侧面（上赤道 -> 下赤道）
            int ua = upperEq + j;
            int ub = ua + 1;
            int la = lower + j;
            int lb = la + 1;
            b.tri(ua, la, lb);
            b.tri(ua, lb, ub);
            // 上半球
            for (int i = 0; i < capLat; i++) {
                int a = i * cols + j;
                int d = (i + 1) * cols + j;
                b.quad(a, d, d + 1, a + 1);
            }
            // 下半球（注意自下而上排列，反向绕序保持外法线）
            for (int i = 0; i < capLat; i++) {
                int a = lower + i * cols + j;
                int d = lower + (i + 1) * cols + j;
                b.quad(a + 1, d + 1, d, a);
            }
        }
        return b.build();
    }

    /** 星形（星形八面体）：正八面体 8 个面各伸出尖刺，顶点距离 0.5。 */
    static Mesh star() {
        float[][] ov = {
                {0.30f, 0f, 0f}, {-0.30f, 0f, 0f}, {0f, 0.30f, 0f},
                {0f, -0.30f, 0f}, {0f, 0f, 0.30f}, {0f, 0f, -0.30f}
        };
        int[][] faces = {
                {0, 2, 4}, {2, 1, 4}, {1, 3, 4}, {3, 0, 4},
                {2, 0, 5}, {1, 2, 5}, {3, 1, 5}, {0, 3, 5}
        };
        Builder b = new Builder();
        float[] center = {0f, 0f, 0f};
        for (int f = 0; f < 8; f++) {
            float[] a = ov[faces[f][0]];
            float[] c1 = ov[faces[f][1]];
            float[] c2 = ov[faces[f][2]];
            float cx = a[0] + c1[0] + c2[0];
            float cy = a[1] + c1[1] + c2[1];
            float cz = a[2] + c1[2] + c2[2];
            float len = (float) Math.sqrt(cx * cx + cy * cy + cz * cz);
            float[] apex = {cx / len * 0.5f, cy / len * 0.5f, cz / len * 0.5f};
            b.addFlatTri(a, c1, apex, center);
            b.addFlatTri(c1, c2, apex, center);
            b.addFlatTri(c2, a, apex, center);
        }
        return b.build();
    }

    /** 正二十面体：12 顶点 20 平面三角形，外接半径 0.5。 */
    static Mesh icosahedron() {
        final float phi = (1f + (float) Math.sqrt(5f)) / 2f;
        final float s = 0.5f / (float) Math.sqrt(1f + phi * phi);
        float[][] v = {
                {-s, phi * s, 0f}, {s, phi * s, 0f}, {-s, -phi * s, 0f}, {s, -phi * s, 0f},
                {0f, -s, phi * s}, {0f, s, phi * s}, {0f, -s, -phi * s}, {0f, s, -phi * s},
                {phi * s, 0f, -s}, {phi * s, 0f, s}, {-phi * s, 0f, -s}, {-phi * s, 0f, s}
        };
        int[][] faces = {
                {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
                {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
                {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
                {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
        };
        Builder b = new Builder();
        float[] center = {0f, 0f, 0f};
        for (int f = 0; f < 20; f++) {
            b.addFlatTri(v[faces[f][0]], v[faces[f][1]], v[faces[f][2]], center);
        }
        return b.build();
    }

    /** 钻石（双锥）：8 边棱面，顶 / 底点 y=±0.5，腰环半径 0.38，平面切割法线。 */
    static Mesh diamond(int seg) {
        final float r = 0.38f;
        Builder b = new Builder();
        float[] center = {0f, 0f, 0f};
        float[] top = {0f, 0.5f, 0f};
        float[] bot = {0f, -0.5f, 0f};
        for (int j = 0; j < seg; j++) {
            double a0 = 2.0 * Math.PI * j / seg;
            double a1 = 2.0 * Math.PI * (j + 1) / seg;
            float[] p0 = {(float) Math.cos(a0) * r, 0f, (float) Math.sin(a0) * r};
            float[] p1 = {(float) Math.cos(a1) * r, 0f, (float) Math.sin(a1) * r};
            b.addFlatTri(top, p0, p1, center);
            b.addFlatTri(bot, p1, p0, center);
        }
        return b.build();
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
