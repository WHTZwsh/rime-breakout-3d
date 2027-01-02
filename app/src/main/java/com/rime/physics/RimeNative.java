package com.rime.physics;

final class RimeNative {
    static {
        System.loadLibrary("rime_jni");
    }

    private RimeNative() {
    }

    static native String version();

    static native long createWorld();

    static native void destroyWorld(long world);

    static native void setGravity(long world, float x, float y, float z);

    static native void getGravity(long world, float[] out);

    static native void setSolver(long world, int velocityIterations, int positionIterations);

    static native void setSleepEnabled(long world, boolean enabled);

    static native boolean isSleepEnabled(long world);

    static native void setWarmStartEnabled(long world, boolean enabled);

    static native boolean isWarmStartEnabled(long world);

    static native void setNewtonianGravityEnabled(long world, boolean enabled);

    static native boolean isNewtonianGravityEnabled(long world);

    static native void setElectromagneticEnabled(long world, boolean enabled);

    static native boolean isElectromagneticEnabled(long world);

    static native void setMagneticField(long world, float x, float y, float z);

    static native void getMagneticField(long world, float[] out);

    static native void setFluid(long world, float density, float level);

    static native float getFluidDensity(long world);

    static native float getFluidLevel(long world);

    static native void setAirDensity(long world, float density);

    static native float getAirDensity(long world);

    static native void step(long world, float dt);

    static native int addSphere(long world, float radius, float density, float x, float y, float z, int kind);

    static native int addBox(long world, float hx, float hy, float hz, float density, float x, float y, float z, float qw, float qx, float qy, float qz, int kind);

    static native boolean removeBody(long world, int id);

    static native boolean bodyExists(long world, int id);

    static native int bodyCount(long world);

    static native long memoryUsage(long world);

    static native int eventCount(long world);

    static native boolean getEvent(long world, int index, int[] ids, float[] data);

    static native int contactCount(long world);

    static native boolean getContact(long world, int index, int[] ids, float[] data);

    static native void setPosition(long world, int id, float x, float y, float z);

    static native void getPosition(long world, int id, float[] out);

    static native void setRotation(long world, int id, float qw, float qx, float qy, float qz);

    static native void getRotation(long world, int id, float[] out);

    static native void setVelocity(long world, int id, float vx, float vy, float vz);

    static native void getVelocity(long world, int id, float[] out);

    static native void setAngularVelocity(long world, int id, float wx, float wy, float wz);

    static native void getAngularVelocity(long world, int id, float[] out);

    static native void setFriction(long world, int id, float value);

    static native float getFriction(long world, int id);

    static native void setRestitution(long world, int id, float value);

    static native float getRestitution(long world, int id);

    static native void setLinearDamping(long world, int id, float value);

    static native void setAngularDamping(long world, int id, float value);

    static native void setGravityScale(long world, int id, float value);

    static native void setCharge(long world, int id, float charge);

    static native float getCharge(long world, int id);

    static native void setDrag(long world, int id, float coefficient, float area);

    static native float getDragCoefficient(long world, int id);

    static native float getDragArea(long world, int id);

    static native void applyImpulse(long world, int id, float ix, float iy, float iz, float px, float py, float pz);

    static native void applyForce(long world, int id, float fx, float fy, float fz, float px, float py, float pz);

    static native void setUserData(long world, int id, long value);

    static native long getUserData(long world, int id);

    static native float getMass(long world, int id);

    static native boolean isSleeping(long world, int id);

    static native void wake(long world, int id);

    static native void setStaticFriction(long world, int id, float value);

    static native float getStaticFriction(long world, int id);

    static native void setRollingFriction(long world, int id, float value);

    static native float getRollingFriction(long world, int id);

    static native void setCcdEnabled(long world, int id, boolean enabled);

    static native boolean getCcdEnabled(long world, int id);

    static native void setSensor(long world, int id, boolean sensor);

    static native boolean isSensor(long world, int id);

    static native void setFilter(long world, int id, int group, int mask);

    static native int getFilterGroup(long world, int id);

    static native int getFilterMask(long world, int id);

    static native void getAabb(long world, int id, float[] out6);

    static native boolean raycast(long world, float ox, float oy, float oz,
            float dx, float dy, float dz, float maxT, float[] out8);

    static native boolean pointQuery(long world, float x, float y, float z, float[] out8);

    static native int addDistanceJoint(long world, int a, int b,
            float lax, float lay, float laz, float lbx, float lby, float lbz,
            float length, float compliance, float damping);

    static native boolean removeDistanceJoint(long world, int handle);

    static native int jointCount(long world);

    static native boolean getJointInfo(long world, int index, int[] ids, float[] data);

    /* 0.7.0: realism fields, materials, spring joints */
    static native void setWind(long world, float x, float y, float z);
    static native void getWind(long world, float[] out3);
    static native void setAirViscosity(long world, float v);
    static native float getAirViscosity(long world);
    static native void setMagnusEnabled(long world, boolean enabled);
    static native boolean isMagnusEnabled(long world);
    static native void setMagnusCoefficient(long world, float v);
    static native float getMagnusCoefficient(long world);
    static native void setAtmosphereEnabled(long world, boolean enabled);
    static native boolean isAtmosphereEnabled(long world);
    static native void setFluidViscosity(long world, float v);
    static native float getFluidViscosity(long world);
    static native void setFluidFlow(long world, float x, float y, float z);
    static native void getFluidFlow(long world, float[] out3);
    static native void setAddedMassEnabled(long world, boolean enabled);
    static native boolean isAddedMassEnabled(long world);
    static native void setFrameOmega(long world, float x, float y, float z);
    static native void getFrameOmega(long world, float[] out3);
    static native void setFrameOrigin(long world, float x, float y, float z);
    static native void getFrameOrigin(long world, float[] out3);
    static native void setFixedSubsteps(long world, int n);
    static native int getFixedSubsteps(long world);
    static native boolean setMaterial(long world, int id, int preset);
    static native int getMaterial(long world, int id);
    static native void setRestitutionThreshold(long world, int id, float v);
    static native float getRestitutionThreshold(long world, int id);
    static native void setRestitutionDecay(long world, int id, float v);
    static native float getRestitutionDecay(long world, int id);
    static native void setStribeckVelocity(long world, int id, float v);
    static native float getStribeckVelocity(long world, int id);
    static native void setMagnusFactor(long world, int id, float v);
    static native float getMagnusFactor(long world, int id);
    static native int addSpringJoint(long world, int a, int b,
            float lax, float lay, float laz, float lbx, float lby, float lbz,
            float length, float stiffness, float damping, float hardening, float breakDistance);
    static native boolean removeSpringJoint(long world, int handle);
    static native int springCount(long world);
    static native boolean getSpringInfo(long world, int index, int[] ids, float[] data);

    /* 0.8.0: motion optimization, 5 physical laws and thermal state */
    static native void setMotionOptimizationEnabled(long world, boolean enabled);
    static native boolean isMotionOptimizationEnabled(long world);
    static native void setMaxSpeed(long world, float speed);
    static native float getMaxSpeed(long world);
    static native void setGyroscopicEnabled(long world, boolean enabled);
    static native boolean isGyroscopicEnabled(long world);
    static native void setBernoulliEnabled(long world, boolean enabled);
    static native boolean isBernoulliEnabled(long world);
    static native void setFlowGradient(long world, float x, float y, float z);
    static native void getFlowGradient(long world, float[] out3);
    static native void setGasTemperature(long world, float kelvin);
    static native float getGasTemperature(long world);
    static native void setThermalEnabled(long world, boolean enabled);
    static native boolean isThermalEnabled(long world);
    static native void setAmbientTemperature(long world, float kelvin);
    static native float getAmbientTemperature(long world);
    static native void setRadiationEnabled(long world, boolean enabled);
    static native boolean isRadiationEnabled(long world);
    static native void setTemperature(long world, int id, float kelvin);
    static native float getTemperature(long world, int id);
    static native void setHeatCapacity(long world, int id, float capacity);
    static native float getHeatCapacity(long world, int id);
    static native void setHeatTransfer(long world, int id, float coeff);
    static native float getHeatTransfer(long world, int id);
    static native void setEmissivity(long world, int id, float eps);
    static native float getEmissivity(long world, int id);
    static native float getKineticEnergy(long world, int id);

    // ============ 0.9.0 新增：胶囊体 / 刚性关节 / 扩展查询 / 事件 / 快照 ============

    static native int abiVersion();

    static native int addCapsule(long world, float radius, float halfHeight, float density,
                                 float x, float y, float z, float qw, float qx, float qy, float qz, int kind);

    static native int addFixedJoint(long world, int a, int b,
                                    float lax, float lay, float laz, float lbx, float lby, float lbz);

    static native int addBallSocketJoint(long world, int a, int b,
                                         float lax, float lay, float laz, float lbx, float lby, float lbz);

    static native boolean removeRigidJoint(long world, int handle);

    static native int rigidJointCount(long world);

    /** out5 = {body_a, body_b, kind, position_error, rotation_error} */
    static native boolean rigidJointInfo(long world, int index, float[] out5);

    /** out8cap 个 float，每命中 8 个 {handle,t,px,py,pz,nx,ny,nz}；返回命中数 */
    static native int raycastAll(long world, float ox, float oy, float oz,
                                 float dx, float dy, float dz, float maxT, float[] outHits, int cap);

    static native int overlapSphere(long world, float x, float y, float z, float radius, int[] out, int cap);

    static native int overlapAabb(long world, float minx, float miny, float minz,
                                  float maxx, float maxy, float maxz, int[] out, int cap);

    static native int eventInfoCount(long world);

    /** out10 = {kind, body_a, body_b, nx,ny,nz, px,py,pz, normal_impulse} */
    static native boolean eventInfo(long world, int index, float[] out10);

    static native int snapshotSize(long world);

    static native int snapshot(long world, byte[] buf);

    static native boolean restore(long world, byte[] buf, int len);

    static native void setFieldCutoff(long world, float cutoff);

    static native float getFieldCutoff(long world);

    static native boolean lastStepDtClamped(long world);

    // ============ 1.0.0 新增：完整形状族 / 铰链滑动关节 / 并行 / 调试 / 原点重定位 ============

    static native int addCylinder(long world, float radius, float halfHeight, float density,
                                  float x, float y, float z, float qw, float qx, float qy, float qz, int kind);

    static native int addHullAsset(long world, float[] pointsXyz, int count);

    static native int addHull(long world, int hullId, float density,
                              float x, float y, float z, float qw, float qx, float qy, float qz, int kind);

    static native int addMeshAsset(long world, float[] verticesXyz, int vertexCount, int[] indices, int indexCount);

    static native int addMesh(long world, int meshId,
                              float x, float y, float z, float qw, float qx, float qy, float qz, int kind);

    /** 每部件 11 个 float：[类型, a, b, c, px, py, pz, qw, qx, qy, qz]；类型 0球 1盒 2胶囊 3圆柱 4凸包 */
    static native int addCompoundAsset(long world, float[] parts, int count);

    static native int addCompound(long world, int compId,
                                  float halfx, float halfy, float halfz, float density,
                                  float x, float y, float z, float qw, float qx, float qy, float qz, int kind);

    static native int addHingeJoint(long world, int a, int b,
                                    float lax, float lay, float laz,
                                    float lbx, float lby, float lbz,
                                    float ax, float ay, float az);

    static native boolean configureHinge(long world, int handle, boolean limitEnabled, float minAngle, float maxAngle,
                                         boolean motorEnabled, float motorSpeed, float motorMaxTorque);

    static native boolean removeHingeJoint(long world, int handle);

    static native int hingeJointCount(long world);

    static native int addSliderJoint(long world, int a, int b,
                                     float lax, float lay, float laz,
                                     float lbx, float lby, float lbz,
                                     float ax, float ay, float az);

    static native boolean configureSlider(long world, int handle, boolean limitEnabled, float minPos, float maxPos,
                                          boolean motorEnabled, float motorSpeed, float motorMaxForce);

    static native boolean removeSliderJoint(long world, int handle);

    static native int sliderJointCount(long world);

    static native void setParallel(long world, boolean enabled, int threads);

    static native void rebase(long world, float x, float y, float z);

    static native int debugLines(long world, float[] out, int capFloats);
}
