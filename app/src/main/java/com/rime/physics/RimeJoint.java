package com.rime.physics;

public final class RimeJoint {
    public final int bodyA;
    public final int bodyB;
    public final float length;
    public final float distance;

    RimeJoint(int bodyA, int bodyB, float length, float distance) {
        this.bodyA = bodyA;
        this.bodyB = bodyB;
        this.length = length;
        this.distance = distance;
    }

    @Override
    public String toString() {
        return "RimeJoint{a=" + bodyA + ", b=" + bodyB + ", length=" + length + ", distance=" + distance + "}";
    }
}
