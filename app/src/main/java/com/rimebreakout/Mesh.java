package com.rimebreakout;

import android.opengl.GLES20;
import android.opengl.GLES30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

final class Mesh {
    static final int ATTR_POS = 0;
    static final int ATTR_NORMAL = 1;

    private final FloatBuffer pos;
    private final FloatBuffer normal;
    private final ShortBuffer idx;
    private final int indexCount;

    private Mesh(float[] p, float[] n, short[] ind) {
        pos = floatBuffer(p);
        normal = floatBuffer(n);
        idx = shortBuffer(ind);
        indexCount = ind.length;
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

    void draw() {
        pos.position(0);
        normal.position(0);
        idx.position(0);
        GLES20.glEnableVertexAttribArray(ATTR_POS);
        GLES20.glEnableVertexAttribArray(ATTR_NORMAL);
        GLES20.glVertexAttribPointer(ATTR_POS, 3, GLES20.GL_FLOAT, false, 0, pos);
        GLES20.glVertexAttribPointer(ATTR_NORMAL, 3, GLES20.GL_FLOAT, false, 0, normal);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, idx);
    }

    /** 使用当前绑定的实例 VBO 与字节偏移进行一次实例化绘制。 */
    void drawInstanced(int primcount, int instByteOffset) {
        pos.position(0);
        normal.position(0);
        idx.position(0);
        GLES20.glEnableVertexAttribArray(ATTR_POS);
        GLES20.glEnableVertexAttribArray(ATTR_NORMAL);
        GLES20.glVertexAttribPointer(ATTR_POS, 3, GLES20.GL_FLOAT, false, 0, pos);
        GLES20.glVertexAttribPointer(ATTR_NORMAL, 3, GLES20.GL_FLOAT, false, 0, normal);
        int stride = 16 * 4;
        GLES20.glVertexAttribPointer(2, 4, GLES20.GL_FLOAT, false, stride, instByteOffset);
        GLES20.glVertexAttribPointer(3, 4, GLES20.GL_FLOAT, false, stride, instByteOffset + 16);
        GLES20.glVertexAttribPointer(4, 4, GLES20.GL_FLOAT, false, stride, instByteOffset + 32);
        GLES20.glVertexAttribPointer(5, 4, GLES20.GL_FLOAT, false, stride, instByteOffset + 48);
        GLES30.glDrawElementsInstanced(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, idx, primcount);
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
