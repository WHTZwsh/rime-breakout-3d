package com.rime.physics;

public final class RimeContact {
    public final int bodyA;
    public final int bodyB;
    public final float nx;
    public final float ny;
    public final float nz;
    public final float px;
    public final float py;
    public final float pz;
    public final float penetration;
    public final float normalImpulse;
    public final float tangentImpulse;

    RimeContact(int bodyA, int bodyB, float nx, float ny, float nz, float px, float py, float pz, float penetration, float normalImpulse, float tangentImpulse) {
        this.bodyA = bodyA;
        this.bodyB = bodyB;
        this.nx = nx;
        this.ny = ny;
        this.nz = nz;
        this.px = px;
        this.py = py;
        this.pz = pz;
        this.penetration = penetration;
        this.normalImpulse = normalImpulse;
        this.tangentImpulse = tangentImpulse;
    }

    @Override
    public String toString() {
        return "RimeContact{a=" + bodyA + ", b=" + bodyB + ", n=(" + nx + "," + ny + "," + nz + "), p=(" + px + "," + py + "," + pz + "), pen=" + penetration + ", jn=" + normalImpulse + ", jt=" + tangentImpulse + "}";
    }
}
