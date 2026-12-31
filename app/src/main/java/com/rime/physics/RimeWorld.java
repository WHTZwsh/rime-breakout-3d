package com.rime.physics;

public final class RimeWorld implements AutoCloseable {
    public static final int DYNAMIC = 0;
    public static final int STATIC = 1;
    public static final int KINEMATIC = 2;

    private long ptr;
    private boolean ownsHandle = true;
    private final int[] idBuf = new int[2];
    private final float[] dataBuf = new float[9];
    private final float[] jointDataBuf = new float[2];

    public RimeWorld() {
        ptr = RimeNative.createWorld();
        if (ptr == 0) {
            throw new IllegalStateException("rime world creation failed");
        }
    }

    public RimeWorld(float gx, float gy, float gz) {
        this();
        setGravity(gx, gy, gz);
    }

    private RimeWorld(long existingPtr, boolean owned) {
        if (existingPtr == 0) throw new IllegalArgumentException("null rime world pointer");
        this.ptr = existingPtr;
        this.ownsHandle = owned;
    }

    /** 包装外部（如 Rust 游戏核心）拥有的 World 指针；close 不会销毁底层物理世界。 */
    public static RimeWorld wrap(long ptr) {
        return new RimeWorld(ptr, false);
    }

    public static String version() {
        return RimeNative.version();
    }

    private long p() {
        if (ptr == 0) {
            throw new IllegalStateException("world is closed");
        }
        return ptr;
    }

    public void setGravity(float x, float y, float z) {
        RimeNative.setGravity(p(), x, y, z);
    }

    public float[] getGravity() {
        float[] out = new float[3];
        RimeNative.getGravity(p(), out);
        return out;
    }

    public void setSolver(int velocityIterations, int positionIterations) {
        RimeNative.setSolver(p(), velocityIterations, positionIterations);
    }

    public void setSleepEnabled(boolean enabled) {
        RimeNative.setSleepEnabled(p(), enabled);
    }

    public boolean isSleepEnabled() {
        return RimeNative.isSleepEnabled(p());
    }

    public void setWarmStartEnabled(boolean enabled) {
        RimeNative.setWarmStartEnabled(p(), enabled);
    }

    public boolean isWarmStartEnabled() {
        return RimeNative.isWarmStartEnabled(p());
    }

    public void setNewtonianGravityEnabled(boolean enabled) {
        RimeNative.setNewtonianGravityEnabled(p(), enabled);
    }

    public boolean isNewtonianGravityEnabled() {
        return RimeNative.isNewtonianGravityEnabled(p());
    }

    public void setElectromagneticEnabled(boolean enabled) {
        RimeNative.setElectromagneticEnabled(p(), enabled);
    }

    public boolean isElectromagneticEnabled() {
        return RimeNative.isElectromagneticEnabled(p());
    }

    public void setMagneticField(float x, float y, float z) {
        RimeNative.setMagneticField(p(), x, y, z);
    }

    public float[] getMagneticField() {
        float[] out = new float[3];
        RimeNative.getMagneticField(p(), out);
        return out;
    }

    public void setFluid(float density, float level) {
        RimeNative.setFluid(p(), density, level);
    }

    public float getFluidDensity() {
        return RimeNative.getFluidDensity(p());
    }

    public float getFluidLevel() {
        return RimeNative.getFluidLevel(p());
    }

    public void setAirDensity(float density) {
        RimeNative.setAirDensity(p(), density);
    }

    public float getAirDensity() {
        return RimeNative.getAirDensity(p());
    }

    public void step(float dt) {
        RimeNative.step(p(), dt);
    }

    public int addSphere(float radius, float density, float x, float y, float z, int kind) {
        return RimeNative.addSphere(p(), radius, density, x, y, z, kind);
    }

    public int addSphere(float radius, float density, float x, float y, float z) {
        return addSphere(radius, density, x, y, z, DYNAMIC);
    }

    public int addBox(float hx, float hy, float hz, float density, float x, float y, float z, int kind) {
        return addBox(hx, hy, hz, density, x, y, z, 1f, 0f, 0f, 0f, kind);
    }

    public int addBox(float hx, float hy, float hz, float density, float x, float y, float z, float qw, float qx, float qy, float qz, int kind) {
        return RimeNative.addBox(p(), hx, hy, hz, density, x, y, z, qw, qx, qy, qz, kind);
    }

    public boolean removeBody(int id) {
        return RimeNative.removeBody(p(), id);
    }

    public boolean exists(int id) {
        return RimeNative.bodyExists(p(), id);
    }

    public int bodyCount() {
        return RimeNative.bodyCount(p());
    }

    public long memoryUsage() {
        return RimeNative.memoryUsage(p());
    }

    public void setPosition(int id, float x, float y, float z) {
        RimeNative.setPosition(p(), id, x, y, z);
    }

    public float[] getPosition(int id) {
        float[] out = new float[3];
        RimeNative.getPosition(p(), id, out);
        return out;
    }

    public void setRotation(int id, float qw, float qx, float qy, float qz) {
        RimeNative.setRotation(p(), id, qw, qx, qy, qz);
    }

    public float[] getRotation(int id) {
        float[] out = new float[4];
        RimeNative.getRotation(p(), id, out);
        return out;
    }

    public void setVelocity(int id, float vx, float vy, float vz) {
        RimeNative.setVelocity(p(), id, vx, vy, vz);
    }

    public float[] getVelocity(int id) {
        float[] out = new float[3];
        RimeNative.getVelocity(p(), id, out);
        return out;
    }

    public void setAngularVelocity(int id, float wx, float wy, float wz) {
        RimeNative.setAngularVelocity(p(), id, wx, wy, wz);
    }

    public float[] getAngularVelocity(int id) {
        float[] out = new float[3];
        RimeNative.getAngularVelocity(p(), id, out);
        return out;
    }

    public void setFriction(int id, float value) {
        RimeNative.setFriction(p(), id, value);
    }

    public float getFriction(int id) {
        return RimeNative.getFriction(p(), id);
    }

    public void setRestitution(int id, float value) {
        RimeNative.setRestitution(p(), id, value);
    }

    public float getRestitution(int id) {
        return RimeNative.getRestitution(p(), id);
    }

    public void setLinearDamping(int id, float value) {
        RimeNative.setLinearDamping(p(), id, value);
    }

    public void setAngularDamping(int id, float value) {
        RimeNative.setAngularDamping(p(), id, value);
    }

    public void setGravityScale(int id, float value) {
        RimeNative.setGravityScale(p(), id, value);
    }

    public void setCharge(int id, float charge) {
        RimeNative.setCharge(p(), id, charge);
    }

    public float getCharge(int id) {
        return RimeNative.getCharge(p(), id);
    }

    public void setDrag(int id, float coefficient, float area) {
        RimeNative.setDrag(p(), id, coefficient, area);
    }

    public float getDragCoefficient(int id) {
        return RimeNative.getDragCoefficient(p(), id);
    }

    public float getDragArea(int id) {
        return RimeNative.getDragArea(p(), id);
    }

    public void applyImpulse(int id, float ix, float iy, float iz, float px, float py, float pz) {
        RimeNative.applyImpulse(p(), id, ix, iy, iz, px, py, pz);
    }

    public void applyForce(int id, float fx, float fy, float fz, float px, float py, float pz) {
        RimeNative.applyForce(p(), id, fx, fy, fz, px, py, pz);
    }

    public void setUserData(int id, long value) {
        RimeNative.setUserData(p(), id, value);
    }

    public long getUserData(int id) {
        return RimeNative.getUserData(p(), id);
    }

    public float getMass(int id) {
        return RimeNative.getMass(p(), id);
    }

    public boolean isSleeping(int id) {
        return RimeNative.isSleeping(p(), id);
    }

    public void wake(int id) {
        RimeNative.wake(p(), id);
    }

    public void setStaticFriction(int id, float value) {
        RimeNative.setStaticFriction(p(), id, value);
    }

    public float getStaticFriction(int id) {
        return RimeNative.getStaticFriction(p(), id);
    }

    public void setRollingFriction(int id, float value) {
        RimeNative.setRollingFriction(p(), id, value);
    }

    public float getRollingFriction(int id) {
        return RimeNative.getRollingFriction(p(), id);
    }

    public void setCcdEnabled(int id, boolean enabled) {
        RimeNative.setCcdEnabled(p(), id, enabled);
    }

    public boolean getCcdEnabled(int id) {
        return RimeNative.getCcdEnabled(p(), id);
    }

    public int addDistanceJoint(int a, int b,
            float lax, float lay, float laz, float lbx, float lby, float lbz,
            float length, float compliance, float damping) {
        return RimeNative.addDistanceJoint(p(), a, b, lax, lay, laz, lbx, lby, lbz, length, compliance, damping);
    }

    public int addDistanceJoint(int a, int b, float length) {
        return addDistanceJoint(a, b, 0f, 0f, 0f, 0f, 0f, 0f, length, 0f, 0f);
    }

    public boolean removeDistanceJoint(int handle) {
        return RimeNative.removeDistanceJoint(p(), handle);
    }

    public int jointCount() {
        return RimeNative.jointCount(p());
    }

    public RimeJoint getJointInfo(int index) {
        if (RimeNative.getJointInfo(p(), index, idBuf, jointDataBuf)) {
            return new RimeJoint(idBuf[0], idBuf[1], jointDataBuf[0], jointDataBuf[1]);
        }
        return null;
    }

    public int eventCount() {
        return RimeNative.eventCount(p());
    }

    public RimeContact getEvent(int index) {
        if (RimeNative.getEvent(p(), index, idBuf, dataBuf)) {
            return new RimeContact(idBuf[0], idBuf[1], dataBuf[0], dataBuf[1], dataBuf[2], dataBuf[3], dataBuf[4], dataBuf[5], 0f, dataBuf[6], dataBuf[7]);
        }
        return null;
    }

    public int contactCount() {
        return RimeNative.contactCount(p());
    }

    public RimeContact getContact(int index) {
        if (RimeNative.getContact(p(), index, idBuf, dataBuf)) {
            return new RimeContact(idBuf[0], idBuf[1], dataBuf[0], dataBuf[1], dataBuf[2], dataBuf[3], dataBuf[4], dataBuf[5], dataBuf[6], dataBuf[7], dataBuf[8]);
        }
        return null;
    }

    @Override
    public void close() {
        if (ptr != 0) {
            if (ownsHandle) RimeNative.destroyWorld(ptr);
            ptr = 0;
        }
    }
}
