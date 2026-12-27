package com.rimebreakout;

import com.rimebreakout.mod.ModRuntime;
import com.rimebreakout.mod.Script;

/**
 * 钩子桥：GameCore 通过它在关键逻辑点调用模组。
 * 未加载任何模组时为纯空操作，不改变原有行为。
 */
public final class Hooks {
    /** 钩子回写的数值参数（最多 3 个）。 */
    public final float[] num = new float[3];
    private ModRuntime runtime;
    private String lastName = "";

    public void attach(ModRuntime rt) {
        this.runtime = rt;
    }

    public ModRuntime runtime() {
        return runtime;
    }

    public String lastName() {
        return lastName;
    }

    public boolean dispatch(String name, double a, double b, double c) {
        ModRuntime rt = runtime;
        if (rt == null || !rt.active() || !rt.hasHook(name)) {
            num[0] = Float.NaN;
            num[1] = Float.NaN;
            num[2] = Float.NaN;
            return false;
        }
        lastName = name;
        return rt.dispatch(name, a, b, c, num);
    }

    public void dispatchVoid(String name, double a, double b, double c) {
        ModRuntime rt = runtime;
        if (rt == null || !rt.active() || !rt.hasHook(name)) return;
        lastName = name;
        rt.dispatch(name, a, b, c, num);
    }

    public float[] last3() {
        return num;
    }
}
