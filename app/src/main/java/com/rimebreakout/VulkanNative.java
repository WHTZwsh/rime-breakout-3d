package com.rimebreakout;

import android.view.Surface;

final class VulkanNative {
    static {
        System.loadLibrary("game_vk");
    }

    private VulkanNative() {
    }

    static native long create(Surface surface, int samples);

    static native int render(long handle, float[] scene, float[] lines, int lineCount, int width, int height);

    static native void setLighting(long handle, float glow);


    static native void destroy(long handle);
}
