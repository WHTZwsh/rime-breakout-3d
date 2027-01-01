package com.rime.physics;

public final class RimeSpringInfo {
    public final int bodyA;
    public final int bodyB;
    public final float length;
    public final float distance;
    public final float force;

    RimeSpringInfo(int bodyA, int bodyB, float length, float distance, float force) {
        this.bodyA = bodyA;
        this.bodyB = bodyB;
        this.length = length;
        this.distance = distance;
        this.force = force;
    }

    @Override
    public String toString() {
        return "RimeSpringInfo{a=" + bodyA + ", b=" + bodyB + ", length=" + length
                + ", distance=" + distance + ", force=" + force + "}";
    }
}
