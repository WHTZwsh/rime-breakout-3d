package com.rimebreakout;

import android.view.Surface;

final class VulkanNative {
    static {
        System.loadLibrary("game_vk");
    }

    private VulkanNative() {
    }

    static native long create(Surface surface);

    static native int render(long handle, float[] scene, int width, int height);

    static native void setLighting(long handle, float glow);

    static native int setBackground(long handle, int[] argb, int width, int height);

    static native void destroy(long handle);
}
