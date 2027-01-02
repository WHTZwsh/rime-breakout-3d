package com.rime.physics;

public final class RimeWorld implements AutoCloseable {
    public static final int DYNAMIC = 0;
    public static final int STATIC = 1;
    public static final int KINEMATIC = 2;

    public static final int MATERIAL_CUSTOM = 0;
    public static final int MATERIAL_STEEL = 1;
    public static final int MATERIAL_ALUMINUM = 2;
    public static final int MATERIAL_RUBBER = 3;
    public static final int MATERIAL_WOOD = 4;
    public static final int MATERIAL_GLASS = 5;
    public static final int MATERIAL_ICE = 6;
    public static final int MATERIAL_CONCRETE = 7;
    public static final int MATERIAL_PLASTIC = 8;
    public static final int MATERIAL_LEATHER = 9;
    public static final int MATERIAL_TENNIS_BALL = 10;
    public static final int MATERIAL_BOWLING_BALL = 11;
    public static final int MATERIAL_CORK = 12;

    private long ptr;
    private final boolean ownsHandle;
    private final int[] idBuf = new int[2];
    private final float[] dataBuf = new float[9];
    private final float[] jointDataBuf = new float[2];
    private final float[] springDataBuf = new float[3];

    public RimeWorld() {
        ptr = RimeNative.createWorld();
        ownsHandle = true;
        if (ptr == 0) {
            throw new IllegalStateException("rime world creation failed");
        }
    }

    public RimeWorld(float gx, float gy, float gz) {
        this();
        setGravity(gx, gy, gz);
    }

    /** 包装外部（如 Rust 游戏核心）拥有的 World 指针；close 不会销毁底层物理世界。 */
    public static RimeWorld wrap(long ptr) {
        return new RimeWorld(ptr, false);
    }

    private RimeWorld(long ptr, boolean ownsHandle) {
        this.ptr = ptr;
        this.ownsHandle = ownsHandle;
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

    /** 0.6.0：传感器刚体——只产生接触事件，不产生碰撞响应。 */
    public void setSensor(int id, boolean sensor) {
        RimeNative.setSensor(p(), id, sensor);
    }

    public boolean isSensor(int id) {
        return RimeNative.isSensor(p(), id);
    }

    /** 0.6.0：碰撞过滤——双向掩码均匹配才允许碰撞（group=1/mask=0xFFFF 默认全通过）。 */
    public void setFilter(int id, int group, int mask) {
        RimeNative.setFilter(p(), id, group & 0xFFFF, mask & 0xFFFF);
    }

    public int getFilterGroup(int id) {
        return RimeNative.getFilterGroup(p(), id);
    }

    public int getFilterMask(int id) {
        return RimeNative.getFilterMask(p(), id);
    }

    /** 0.6.0：读取刚体世界空间 AABB（out[0..2] = min，out[3..5] = max）。 */
    public void getAabb(int id, float[] out6) {
        if (out6 == null || out6.length < 6) {
            throw new IllegalArgumentException("out6 must hold 6 floats");
        }
        RimeNative.getAabb(p(), id, out6);
    }

    /** 0.6.0：射线投射。out8 = {handle, t, px, py, pz, nx, ny, nz}；返回是否命中。 */
    public boolean raycast(float ox, float oy, float oz, float dx, float dy, float dz, float maxT, float[] out8) {
        if (out8 == null || out8.length < 8) {
            throw new IllegalArgumentException("out8 must hold 8 floats");
        }
        return RimeNative.raycast(p(), ox, oy, oz, dx, dy, dz, maxT, out8);
    }

    /** 0.6.0：点查询。out8 = {handle, distance, px, py, pz, nx, ny, nz}；返回是否命中。 */
    public boolean pointQuery(float x, float y, float z, float[] out8) {
        if (out8 == null || out8.length < 8) {
            throw new IllegalArgumentException("out8 must hold 8 floats");
        }
        return RimeNative.pointQuery(p(), x, y, z, out8);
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

    /* 0.7.0: 真实物理场、材料库与弹簧关节 */
    private float[] worldVec3(int which) {
        float[] out = new float[3];
        switch (which) {
            case 0: RimeNative.getWind(p(), out); break;
            case 1: RimeNative.getFluidFlow(p(), out); break;
            case 2: RimeNative.getFrameOmega(p(), out); break;
            case 3: RimeNative.getFrameOrigin(p(), out); break;
            default: RimeNative.getFlowGradient(p(), out); break;
        }
        return out;
    }

    public void setWind(float x, float y, float z) { RimeNative.setWind(p(), x, y, z); }
    public float[] getWind() { return worldVec3(0); }
    public void setAirViscosity(float v) { RimeNative.setAirViscosity(p(), v); }
    public float getAirViscosity() { return RimeNative.getAirViscosity(p()); }
    public void setMagnusEnabled(boolean enabled) { RimeNative.setMagnusEnabled(p(), enabled); }
    public boolean isMagnusEnabled() { return RimeNative.isMagnusEnabled(p()); }
    public void setMagnusCoefficient(float v) { RimeNative.setMagnusCoefficient(p(), v); }
    public float getMagnusCoefficient() { return RimeNative.getMagnusCoefficient(p()); }
    public void setAtmosphereEnabled(boolean enabled) { RimeNative.setAtmosphereEnabled(p(), enabled); }
    public boolean isAtmosphereEnabled() { return RimeNative.isAtmosphereEnabled(p()); }
    public void setFluidViscosity(float v) { RimeNative.setFluidViscosity(p(), v); }
    public float getFluidViscosity() { return RimeNative.getFluidViscosity(p()); }
    public void setFluidFlow(float x, float y, float z) { RimeNative.setFluidFlow(p(), x, y, z); }
    public float[] getFluidFlow() { return worldVec3(1); }
    public void setAddedMassEnabled(boolean enabled) { RimeNative.setAddedMassEnabled(p(), enabled); }
    public boolean isAddedMassEnabled() { return RimeNative.isAddedMassEnabled(p()); }
    public void setFrameOmega(float x, float y, float z) { RimeNative.setFrameOmega(p(), x, y, z); }
    public float[] getFrameOmega() { return worldVec3(2); }
    public void setFrameOrigin(float x, float y, float z) { RimeNative.setFrameOrigin(p(), x, y, z); }
    public float[] getFrameOrigin() { return worldVec3(3); }
    public void setFixedSubsteps(int n) { RimeNative.setFixedSubsteps(p(), n); }
    public int getFixedSubsteps() { return RimeNative.getFixedSubsteps(p()); }

    public boolean setMaterial(int id, int preset) { return RimeNative.setMaterial(p(), id, preset); }
    public int getMaterial(int id) { return RimeNative.getMaterial(p(), id); }
    public void setRestitutionThreshold(int id, float v) { RimeNative.setRestitutionThreshold(p(), id, v); }
    public float getRestitutionThreshold(int id) { return RimeNative.getRestitutionThreshold(p(), id); }
    public void setRestitutionDecay(int id, float v) { RimeNative.setRestitutionDecay(p(), id, v); }
    public float getRestitutionDecay(int id) { return RimeNative.getRestitutionDecay(p(), id); }
    public void setStribeckVelocity(int id, float v) { RimeNative.setStribeckVelocity(p(), id, v); }
    public float getStribeckVelocity(int id) { return RimeNative.getStribeckVelocity(p(), id); }
    public void setMagnusFactor(int id, float v) { RimeNative.setMagnusFactor(p(), id, v); }
    public float getMagnusFactor(int id) { return RimeNative.getMagnusFactor(p(), id); }

    public int addSpringJoint(int a, int b,
            float lax, float lay, float laz, float lbx, float lby, float lbz,
            float length, float stiffness, float damping, float hardening, float breakDistance) {
        return RimeNative.addSpringJoint(p(), a, b, lax, lay, laz, lbx, lby, lbz,
                length, stiffness, damping, hardening, breakDistance);
    }

    public int addSpringJoint(int a, int b, float length, float stiffness, float damping) {
        return addSpringJoint(a, b, 0f, 0f, 0f, 0f, 0f, 0f, length, stiffness, damping, 0f, 0f);
    }

    public boolean removeSpringJoint(int handle) { return RimeNative.removeSpringJoint(p(), handle); }
    public int springCount() { return RimeNative.springCount(p()); }

    public RimeSpringInfo getSpringInfo(int index) {
        if (RimeNative.getSpringInfo(p(), index, idBuf, springDataBuf)) {
            return new RimeSpringInfo(idBuf[0], idBuf[1],
                    springDataBuf[0], springDataBuf[1], springDataBuf[2]);
        }
        return null;
    }

    /* 0.8.0: motion optimization, 5 physical laws and thermal state */
    public void setMotionOptimizationEnabled(boolean enabled) { RimeNative.setMotionOptimizationEnabled(p(), enabled); }
    public boolean isMotionOptimizationEnabled() { return RimeNative.isMotionOptimizationEnabled(p()); }
    public void setMaxSpeed(float speed) { RimeNative.setMaxSpeed(p(), speed); }
    public float getMaxSpeed() { return RimeNative.getMaxSpeed(p()); }
    public void setGyroscopicEnabled(boolean enabled) { RimeNative.setGyroscopicEnabled(p(), enabled); }
    public boolean isGyroscopicEnabled() { return RimeNative.isGyroscopicEnabled(p()); }
    public void setBernoulliEnabled(boolean enabled) { RimeNative.setBernoulliEnabled(p(), enabled); }
    public boolean isBernoulliEnabled() { return RimeNative.isBernoulliEnabled(p()); }
    public void setFlowGradient(float x, float y, float z) { RimeNative.setFlowGradient(p(), x, y, z); }
    public float[] getFlowGradient() { return worldVec3(4); }
    public void setGasTemperature(float kelvin) { RimeNative.setGasTemperature(p(), kelvin); }
    public float getGasTemperature() { return RimeNative.getGasTemperature(p()); }
    public void setThermalEnabled(boolean enabled) { RimeNative.setThermalEnabled(p(), enabled); }
    public boolean isThermalEnabled() { return RimeNative.isThermalEnabled(p()); }
    public void setAmbientTemperature(float kelvin) { RimeNative.setAmbientTemperature(p(), kelvin); }
    public float getAmbientTemperature() { return RimeNative.getAmbientTemperature(p()); }
    public void setRadiationEnabled(boolean enabled) { RimeNative.setRadiationEnabled(p(), enabled); }
    public boolean isRadiationEnabled() { return RimeNative.isRadiationEnabled(p()); }
    public void setTemperature(int id, float kelvin) { RimeNative.setTemperature(p(), id, kelvin); }
    public float getTemperature(int id) { return RimeNative.getTemperature(p(), id); }
    public void setHeatCapacity(int id, float capacity) { RimeNative.setHeatCapacity(p(), id, capacity); }
    public float getHeatCapacity(int id) { return RimeNative.getHeatCapacity(p(), id); }
    public void setHeatTransfer(int id, float coeff) { RimeNative.setHeatTransfer(p(), id, coeff); }
    public float getHeatTransfer(int id) { return RimeNative.getHeatTransfer(p(), id); }
    public void setEmissivity(int id, float eps) { RimeNative.setEmissivity(p(), id, eps); }
    public float getEmissivity(int id) { return RimeNative.getEmissivity(p(), id); }
    public float getKineticEnergy(int id) { return RimeNative.getKineticEnergy(p(), id); }

    // ============ 0.9.0 新增：胶囊体 / 刚性关节 / 扩展查询 / 事件 / 快照 ============

    public static final int EVENT_BEGIN = 0;
    public static final int EVENT_END = 1;

    public static int abiVersion() { return RimeNative.abiVersion(); }

    public int addCapsule(float radius, float halfHeight, float density, float x, float y, float z, int kind) {
        return addCapsule(radius, halfHeight, density, x, y, z, 1f, 0f, 0f, 0f, kind);
    }

    public int addCapsule(float radius, float halfHeight, float density, float x, float y, float z,
                          float qw, float qx, float qy, float qz, int kind) {
        return RimeNative.addCapsule(p(), radius, halfHeight, density, x, y, z, qw, qx, qy, qz, kind);
    }

    public int addFixedJoint(int a, int b) { return RimeNative.addFixedJoint(p(), a, b, 0f, 0f, 0f, 0f, 0f, 0f); }

    public int addFixedJoint(int a, int b, float lax, float lay, float laz, float lbx, float lby, float lbz) {
        return RimeNative.addFixedJoint(p(), a, b, lax, lay, laz, lbx, lby, lbz);
    }

    public int addBallSocketJoint(int a, int b, float lax, float lay, float laz, float lbx, float lby, float lbz) {
        return RimeNative.addBallSocketJoint(p(), a, b, lax, lay, laz, lbx, lby, lbz);
    }

    public boolean removeRigidJoint(int handle) { return RimeNative.removeRigidJoint(p(), handle); }

    public int rigidJointCount() { return RimeNative.rigidJointCount(p()); }

    /** 返回 {body_a, body_b, kind, position_error, rotation_error} 或 null。 */
    public float[] rigidJointInfo(int index) {
        float[] out = new float[5];
        return RimeNative.rigidJointInfo(p(), index, out) ? out : null;
    }

    /** 返回按距离升序的命中，每个 8 个 float {handle,t,px,py,pz,nx,ny,nz}。 */
    public float[] raycastAll(float ox, float oy, float oz, float dx, float dy, float dz, float maxT, int cap) {
        float[] hits = new float[Math.max(1, cap) * 8];
        int n = RimeNative.raycastAll(p(), ox, oy, oz, dx, dy, dz, maxT, hits, cap);
        if (n * 8 != hits.length) {
            float[] exact = new float[n * 8];
            System.arraycopy(hits, 0, exact, 0, n * 8);
            return exact;
        }
        return hits;
    }

    public int[] overlapSphere(float x, float y, float z, float radius, int cap) {
        int[] out = new int[Math.max(1, cap)];
        int n = RimeNative.overlapSphere(p(), x, y, z, radius, out, cap);
        return java.util.Arrays.copyOf(out, n);
    }

    public int[] overlapAabb(float minx, float miny, float minz, float maxx, float maxy, float maxz, int cap) {
        int[] out = new int[Math.max(1, cap)];
        int n = RimeNative.overlapAabb(p(), minx, miny, minz, maxx, maxy, maxz, out, cap);
        return java.util.Arrays.copyOf(out, n);
    }

    public int eventInfoCount() { return RimeNative.eventInfoCount(p()); }

    /** 返回 {kind, body_a, body_b, nx,ny,nz, px,py,pz, normal_impulse} 或 null。 */
    public float[] eventInfo(int index) {
        float[] out = new float[10];
        return RimeNative.eventInfo(p(), index, out) ? out : null;
    }

    public byte[] snapshot() {
        int size = RimeNative.snapshotSize(p());
        byte[] buf = new byte[size];
        int written = RimeNative.snapshot(p(), buf);
        if (written != size) throw new IllegalStateException("snapshot size mismatch");
        return buf;
    }

    public boolean restore(byte[] data) { return RimeNative.restore(p(), data, data.length); }

    public void setFieldCutoff(float cutoff) { RimeNative.setFieldCutoff(p(), cutoff); }

    public float getFieldCutoff() { return RimeNative.getFieldCutoff(p()); }

    public boolean lastStepDtClamped() { return RimeNative.lastStepDtClamped(p()); }

    // ============ 1.0.0 新增：完整形状族 / 铰链滑动关节 / 并行 / 调试 / 原点重定位 ============

    public int addCylinder(float radius, float halfHeight, float density, float x, float y, float z, int kind) {
        return addCylinder(radius, halfHeight, density, x, y, z, 1f, 0f, 0f, 0f, kind);
    }

    public int addCylinder(float radius, float halfHeight, float density, float x, float y, float z,
                           float qw, float qx, float qy, float qz, int kind) {
        return RimeNative.addCylinder(p(), radius, halfHeight, density, x, y, z, qw, qx, qy, qz, kind);
    }

    public int addHullAsset(float[] pointsXyz) {
        return RimeNative.addHullAsset(p(), pointsXyz, pointsXyz.length / 3);
    }

    public int addHull(int hullId, float density, float x, float y, float z, int kind) {
        return addHull(hullId, density, x, y, z, 1f, 0f, 0f, 0f, kind);
    }

    public int addHull(int hullId, float density, float x, float y, float z,
                       float qw, float qx, float qy, float qz, int kind) {
        return RimeNative.addHull(p(), hullId, density, x, y, z, qw, qx, qy, qz, kind);
    }

    public int addMeshAsset(float[] verticesXyz, int[] indices) {
        return RimeNative.addMeshAsset(p(), verticesXyz, verticesXyz.length / 3, indices, indices.length);
    }

    public int addMesh(int meshId, float x, float y, float z, int kind) {
        return addMesh(meshId, x, y, z, 1f, 0f, 0f, 0f, kind);
    }

    public int addMesh(int meshId, float x, float y, float z,
                       float qw, float qx, float qy, float qz, int kind) {
        return RimeNative.addMesh(p(), meshId, x, y, z, qw, qx, qy, qz, kind);
    }

    /** parts 每 11 个 float：[类型, a, b, c, px, py, pz, qw, qx, qy, qz]；类型 0球 1盒 2胶囊 3圆柱 4凸包。 */
    public int addCompoundAsset(float[] parts) {
        return RimeNative.addCompoundAsset(p(), parts, parts.length / 11);
    }

    public int addCompound(int compId, float hx, float hy, float hz, float density,
                           float x, float y, float z, int kind) {
        return addCompound(compId, hx, hy, hz, density, x, y, z, 1f, 0f, 0f, 0f, kind);
    }

    public int addCompound(int compId, float hx, float hy, float hz, float density,
                           float x, float y, float z,
                           float qw, float qx, float qy, float qz, int kind) {
        return RimeNative.addCompound(p(), compId, hx, hy, hz, density, x, y, z, qw, qx, qy, qz, kind);
    }

    public int addHingeJoint(int a, int b, float lax, float lay, float laz,
                             float lbx, float lby, float lbz, float ax, float ay, float az) {
        return RimeNative.addHingeJoint(p(), a, b, lax, lay, laz, lbx, lby, lbz, ax, ay, az);
    }

    public boolean configureHinge(int handle, boolean limitEnabled, float minAngle, float maxAngle,
                                  boolean motorEnabled, float motorSpeed, float motorMaxTorque) {
        return RimeNative.configureHinge(p(), handle, limitEnabled, minAngle, maxAngle,
                motorEnabled, motorSpeed, motorMaxTorque);
    }

    public boolean removeHingeJoint(int handle) { return RimeNative.removeHingeJoint(p(), handle); }
    public int hingeJointCount() { return RimeNative.hingeJointCount(p()); }

    public int addSliderJoint(int a, int b, float lax, float lay, float laz,
                              float lbx, float lby, float lbz, float ax, float ay, float az) {
        return RimeNative.addSliderJoint(p(), a, b, lax, lay, laz, lbx, lby, lbz, ax, ay, az);
    }

    public boolean configureSlider(int handle, boolean limitEnabled, float minPos, float maxPos,
                                   boolean motorEnabled, float motorSpeed, float motorMaxForce) {
        return RimeNative.configureSlider(p(), handle, limitEnabled, minPos, maxPos,
                motorEnabled, motorSpeed, motorMaxForce);
    }

    public boolean removeSliderJoint(int handle) { return RimeNative.removeSliderJoint(p(), handle); }
    public int sliderJointCount() { return RimeNative.sliderJointCount(p()); }

    public void setParallel(boolean enabled, int threads) { RimeNative.setParallel(p(), enabled, threads); }

    public void rebase(float x, float y, float z) { RimeNative.rebase(p(), x, y, z); }

    /** 调试线框：返回扁平 float 数组，每 6 个 float 一条线段（x1,y1,z1,x2,y2,z2）。 */
    public float[] debugLines(int capFloats) {
        float[] buf = new float[Math.max(6, capFloats)];
        int n = RimeNative.debugLines(p(), buf, buf.length);
        return java.util.Arrays.copyOf(buf, n);
    }

    @Override
    public void close() {
        if (ptr != 0) {
            if (ownsHandle) RimeNative.destroyWorld(ptr);
            ptr = 0;
        }
    }
}
