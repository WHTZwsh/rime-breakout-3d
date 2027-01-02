#include <jni.h>
#include <stdint.h>
#include <string.h>

/* Rust 侧导出的纯 C ABI 函数 */
extern void* rg_core_new(void);
extern void rg_core_free(void* p);
extern void* rg_core_world(void* p);
extern void rg_core_set_hooks(void* p, uint64_t mask, int32_t active);
extern void rg_core_load_level(void* p, int32_t lv, void* env, void* jcore);
extern void rg_core_update(void* p, float dt, float tx, int32_t action, void* env, void* jcore);
extern void rg_core_set_sens(void* p, float v);
extern void rg_core_set_lang(void* p, int32_t v);
extern void rg_core_get_state(void* p, float* f_out, int32_t* i_out, double* d_out);
extern int32_t rg_core_get_bricks(void* p, float* out, int32_t cap_bricks);
extern int32_t rg_core_get_popups(void* p, float* out, int32_t cap_popups);
extern int32_t rg_core_hud_text(void* p, void* env, void* jcore, uint16_t* out, int32_t cap);
extern int32_t rg_core_hud_left(void* p, uint16_t* out, int32_t cap);
extern int32_t rg_core_status_text(void* p, void* env, void* jcore, uint16_t* out, int32_t cap);

extern void rg_core_hit_brick(void* p, int32_t body_id, int32_t hp, int32_t max_hp, int32_t mult, void* env, void* jcore);

extern void rg_core_push_fields(void* p, float paddle_x, float sens, int32_t lang, int32_t state, int32_t level, int32_t score, int32_t lives);
extern void rg_core_checkpoint_save(void* p);
extern void rg_core_rebase(void* p, float x, float y, float z);
extern int32_t rg_core_checkpoint_restore(void* p);
extern void rg_session_set_parallel(void* p, int32_t v);
extern void rg_session_set_ball_ccd(void* p, int32_t v);
extern void rg_session_set_mesh_floor(void* p, int32_t v);
extern void rg_session_set_debug_draw(void* p, int32_t v);
extern void rg_session_set_aim_guide(void* p, int32_t v);
extern void rg_session_set_frame_interp(void* p, int32_t v);
extern void rg_session_append_overlays(void* p, float* out, int32_t len);
extern int32_t rg_session_debug_lines(void* p, float* out, int32_t cap);
extern void* rg_session_new(void);
extern void rg_session_free(void* p);
extern void* rg_session_core(void* p);
extern void rg_session_tick(void* p, float dt, void* env, void* jcore);
extern void rg_session_on_touch(void* p, float x, int32_t w, int32_t down);
extern void rg_session_set_paused(void* p, int32_t v);
extern void rg_session_set_paddle_trail(void* p, int32_t v);
extern void rg_session_set_lighting(void* p, int32_t v);
extern void rg_session_set_glow(void* p, float v);
extern void rg_session_set_specular(void* p, float v);
extern void rg_session_set_paddle_half_x(void* p, float v);
extern void rg_session_set_lang(void* p, int32_t v);
extern void rg_session_set_sens(void* p, float v);
extern void rg_session_set_paddle_color(void* p, float r, float g, float b);
extern void rg_session_set_ball_radius(void* p, float r);
extern void rg_session_set_ball_shape(void* p, int32_t shape);
extern void rg_session_set_ball_color(void* p, float r, float g, float b);
extern void rg_session_invalidate_hud(void* p);
extern int32_t rg_session_consume_hud_dirty(void* p);
extern void rg_session_get_hud(void* p, uint16_t* hud, int32_t c1, uint16_t* status, int32_t c2, uint16_t* side, int32_t c3);
extern void rg_session_pack_scene(void* p, float* out, int32_t len);
extern void rg_session_append_trail(void* p, float* out, int32_t len);
extern int32_t rg_session_particles(void* p, float* out, int32_t cap);

/* 供 Rust HookBridge 调用的 C 桥函数：操作 Java GameCore 门面的模组桥方法 */
int32_t rjc_dispatch_hook(
    void* env_p, void* jcore_p, const char* name,
    double a, double b, double c,
    double* scalars, float* num_out, float* brick_out
) {
    JNIEnv* env = (JNIEnv*)env_p;
    jobject jcore = (jobject)jcore_p;
    jclass cls = (*env)->GetObjectClass(env, jcore);
    if (!cls) return 0;
    jmethodID mid = (*env)->GetMethodID(env, cls, "nativeBridgeHook", "(Ljava/lang/String;DDD[D[F[F)Z");
    if (!mid) {
        (*env)->ExceptionClear(env);
        (*env)->DeleteLocalRef(env, cls);
        return 0;
    }
    jstring jname = (*env)->NewStringUTF(env, name);
    jdoubleArray jsc = (*env)->NewDoubleArray(env, 8);
    (*env)->SetDoubleArrayRegion(env, jsc, 0, 8, (const jdouble*)scalars);
    jfloatArray jnum = (*env)->NewFloatArray(env, 3);
    jfloatArray jbrick = (*env)->NewFloatArray(env, 64 * 4);

    jboolean res = (*env)->CallBooleanMethod(env, jcore, mid, jname, (jdouble)a, (jdouble)b, (jdouble)c, jsc, jnum, jbrick);
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionClear(env);
        res = JNI_FALSE;
    }

    (*env)->GetDoubleArrayRegion(env, jsc, 0, 8, (jdouble*)scalars);
    (*env)->GetFloatArrayRegion(env, jnum, 0, 3, (jfloat*)num_out);
    if (scalars[6] > 0.5) {
        (*env)->GetFloatArrayRegion(env, jbrick, 0, 64 * 4, (jfloat*)brick_out);
    }

    (*env)->DeleteLocalRef(env, jname);
    (*env)->DeleteLocalRef(env, jsc);
    (*env)->DeleteLocalRef(env, jnum);
    (*env)->DeleteLocalRef(env, jbrick);
    (*env)->DeleteLocalRef(env, cls);
    return res == JNI_TRUE ? 1 : 0;
}

int32_t rjc_output_string(void* env_p, void* jcore_p, const char* key, uint16_t* out_u16, int32_t cap) {
    JNIEnv* env = (JNIEnv*)env_p;
    jobject jcore = (jobject)jcore_p;
    jclass cls = (*env)->GetObjectClass(env, jcore);
    if (!cls) return -1;
    jmethodID mid = (*env)->GetMethodID(env, cls, "nativeBridgeOutput", "(Ljava/lang/String;)Ljava/lang/String;");
    if (!mid) {
        (*env)->ExceptionClear(env);
        (*env)->DeleteLocalRef(env, cls);
        return -1;
    }
    jstring jkey = (*env)->NewStringUTF(env, key);
    jstring ret = (jstring)(*env)->CallObjectMethod(env, jcore, mid, jkey);
    if ((*env)->ExceptionCheck(env)) {
        (*env)->ExceptionClear(env);
        ret = NULL;
    }
    int32_t len = -1;
    if (ret) {
        len = (int32_t)(*env)->GetStringLength(env, ret);
        if (len > cap - 1) len = cap - 1;
        if (len > 0) (*env)->GetStringRegion(env, ret, 0, len, (jchar*)out_u16);
        (*env)->DeleteLocalRef(env, ret);
    }
    (*env)->DeleteLocalRef(env, jkey);
    (*env)->DeleteLocalRef(env, cls);
    return len;
}

static jstring make_u16_string(JNIEnv* env, uint16_t* buf, int32_t len) {
    if (len < 0) len = 0;
    return (*env)->NewString(env, (const jchar*)buf, (jsize)len);
}

/* ---------------- GameCore JNI ---------------- */

 jlong rjc_jni_GameCore_nativeCreate(JNIEnv* env, jclass cls) {
    (void)env; (void)cls;
    return (jlong)(intptr_t)rg_core_new();
}

 void rjc_jni_GameCore_nativeDestroy(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    rg_core_free((void*)(intptr_t)p);
}

 jlong rjc_jni_GameCore_nativeWorldPtr(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    return (jlong)(intptr_t)rg_core_world((void*)(intptr_t)p);
}

 void rjc_jni_GameCore_nativeSetHooks(JNIEnv* env, jclass cls, jlong p, jlong mask, jboolean active) {
    (void)env; (void)cls;
    rg_core_set_hooks((void*)(intptr_t)p, (uint64_t)mask, active == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameCore_nativeLoadLevel(JNIEnv* env, jclass cls, jlong p, jint lv, jobject jcore) {
    (void)cls;
    rg_core_load_level((void*)(intptr_t)p, (int32_t)lv, (void*)env, (void*)jcore);
}

 void rjc_jni_GameCore_nativeUpdate(JNIEnv* env, jclass cls, jlong p, jfloat dt, jfloat tx, jboolean action, jobject jcore) {
    (void)cls;
    rg_core_update((void*)(intptr_t)p, (float)dt, (float)tx, action == JNI_TRUE ? 1 : 0, (void*)env, (void*)jcore);
}

 void rjc_jni_GameCore_nativeSetSensitivity(JNIEnv* env, jclass cls, jlong p, jfloat v) {
    (void)env; (void)cls;
    rg_core_set_sens((void*)(intptr_t)p, (float)v);
}

 void rjc_jni_GameCore_nativeSetLanguage(JNIEnv* env, jclass cls, jlong p, jint v) {
    (void)env; (void)cls;
    rg_core_set_lang((void*)(intptr_t)p, (int32_t)v);
}

 void rjc_jni_GameCore_nativeGetState(JNIEnv* env, jclass cls, jlong p, jfloatArray f, jintArray i, jdoubleArray d) {
    (void)cls;
    jfloat* fp = (*env)->GetFloatArrayElements(env, f, NULL);
    jint* ip = (*env)->GetIntArrayElements(env, i, NULL);
    jdouble* dp = (*env)->GetDoubleArrayElements(env, d, NULL);
    if (fp && ip && dp) {
        rg_core_get_state((void*)(intptr_t)p, (float*)fp, (int32_t*)ip, (double*)dp);
    }
    if (fp) (*env)->ReleaseFloatArrayElements(env, f, fp, 0);
    if (ip) (*env)->ReleaseIntArrayElements(env, i, ip, 0);
    if (dp) (*env)->ReleaseDoubleArrayElements(env, d, dp, 0);
}

 jint rjc_jni_GameCore_nativeGetBricks(JNIEnv* env, jclass cls, jlong p, jfloatArray out, jint cap) {
    (void)cls;
    jfloat* op = (*env)->GetFloatArrayElements(env, out, NULL);
    jint n = 0;
    if (op) {
        n = (jint)rg_core_get_bricks((void*)(intptr_t)p, (float*)op, (int32_t)cap);
        (*env)->ReleaseFloatArrayElements(env, out, op, 0);
    }
    return n;
}

 jint rjc_jni_GameCore_nativeGetPopups(JNIEnv* env, jclass cls, jlong p, jfloatArray out, jint cap) {
    (void)cls;
    jfloat* op = (*env)->GetFloatArrayElements(env, out, NULL);
    jint n = 0;
    if (op) {
        n = (jint)rg_core_get_popups((void*)(intptr_t)p, (float*)op, (int32_t)cap);
        (*env)->ReleaseFloatArrayElements(env, out, op, 0);
    }
    return n;
}

 jstring rjc_jni_GameCore_nativeHudText(JNIEnv* env, jclass cls, jlong p, jobject jcore, jobjectArray leftOut) {
    (void)cls;
    uint16_t buf[1024];
    uint16_t lbuf[512];
    int32_t len = rg_core_hud_text((void*)(intptr_t)p, (void*)env, (void*)jcore, buf, 1024);
    int32_t llen = rg_core_hud_left((void*)(intptr_t)p, lbuf, 512);
    jstring lstr = make_u16_string(env, lbuf, llen);
    (*env)->SetObjectArrayElement(env, leftOut, 0, lstr);
    (*env)->DeleteLocalRef(env, lstr);
    return make_u16_string(env, buf, len);
}

 jstring rjc_jni_GameCore_nativeStatusText(JNIEnv* env, jclass cls, jlong p, jobject jcore) {
    (void)cls;
    uint16_t buf[1024];
    int32_t len = rg_core_status_text((void*)(intptr_t)p, (void*)env, (void*)jcore, buf, 1024);
    return make_u16_string(env, buf, len);
}

 void rjc_jni_GameCore_nativeRebase(JNIEnv* env, jclass cls, jlong p, jfloat x, jfloat y, jfloat z) {
    (void)env; (void)cls;
    rg_core_rebase((void*)(intptr_t)p, (float)x, (float)y, (float)z);
}

 void rjc_jni_GameCore_nativeCheckpointSave(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    rg_core_checkpoint_save((void*)(intptr_t)p);
}

 jboolean rjc_jni_GameCore_nativeCheckpointRestore(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    return (jboolean)(rg_core_checkpoint_restore((void*)(intptr_t)p) != 0);
}

/* ---------------- GameSession JNI ---------------- */

 jlong rjc_jni_GameSession_nativeSessionCore(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    return (jlong)(intptr_t)rg_session_core((void*)(intptr_t)p);
}

 jlong rjc_jni_GameSession_nativeSessionCreate(JNIEnv* env, jclass cls) {
    (void)env; (void)cls;
    return (jlong)(intptr_t)rg_session_new();
}

 void rjc_jni_GameSession_nativeSessionDestroy(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    rg_session_free((void*)(intptr_t)p);
}

 void rjc_jni_GameSession_nativeSessionTick(JNIEnv* env, jclass cls, jlong p, jfloat dt, jobject jcore) {
    (void)cls;
    rg_session_tick((void*)(intptr_t)p, (float)dt, (void*)env, (void*)jcore);
}

 void rjc_jni_GameSession_nativeSessionOnTouch(JNIEnv* env, jclass cls, jlong p, jfloat x, jint w, jboolean down) {
    (void)env; (void)cls;
    rg_session_on_touch((void*)(intptr_t)p, (float)x, (int32_t)w, down == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetPaused(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_paused((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetPaddleTrail(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_paddle_trail((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetLighting(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_lighting((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetGlow(JNIEnv* env, jclass cls, jlong p, jfloat v) {
    (void)env; (void)cls;
    rg_session_set_glow((void*)(intptr_t)p, (float)v);
}

 void rjc_jni_GameSession_nativeSessionSetSpecular(JNIEnv* env, jclass cls, jlong p, jfloat v) {
    (void)env; (void)cls;
    rg_session_set_specular((void*)(intptr_t)p, (float)v);
}

 void rjc_jni_GameSession_nativeSessionSetPaddleHalfX(JNIEnv* env, jclass cls, jlong p, jfloat v) {
    (void)env; (void)cls;
    rg_session_set_paddle_half_x((void*)(intptr_t)p, (float)v);
}

 void rjc_jni_GameSession_nativeSessionSetLanguage(JNIEnv* env, jclass cls, jlong p, jint v) {
    (void)env; (void)cls;
    rg_session_set_lang((void*)(intptr_t)p, (int32_t)v);
}

 void rjc_jni_GameSession_nativeSessionSetSensitivity(JNIEnv* env, jclass cls, jlong p, jfloat v) {
    (void)env; (void)cls;
    rg_session_set_sens((void*)(intptr_t)p, (float)v);
}

 void rjc_jni_GameSession_nativeSessionSetPaddleColor(JNIEnv* env, jclass cls, jlong p, jfloat r, jfloat g, jfloat b) {
    (void)env; (void)cls;
    rg_session_set_paddle_color((void*)(intptr_t)p, (float)r, (float)g, (float)b);
}

 void rjc_jni_GameSession_nativeSessionSetBallRadius(JNIEnv* env, jclass cls, jlong p, jfloat r) {
    (void)env; (void)cls;
    rg_session_set_ball_radius((void*)(intptr_t)p, (float)r);
}

 void rjc_jni_GameSession_nativeSessionSetBallShape(JNIEnv* env, jclass cls, jlong p, jint shape) {
    (void)env; (void)cls;
    rg_session_set_ball_shape((void*)(intptr_t)p, (int32_t)shape);
}

 void rjc_jni_GameSession_nativeSessionSetBallColor(JNIEnv* env, jclass cls, jlong p, jfloat r, jfloat g, jfloat b) {
    (void)env; (void)cls;
    rg_session_set_ball_color((void*)(intptr_t)p, (float)r, (float)g, (float)b);
}

 void rjc_jni_GameSession_nativeSessionInvalidateHud(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    rg_session_invalidate_hud((void*)(intptr_t)p);
}

 jboolean rjc_jni_GameSession_nativeSessionConsumeHudDirty(JNIEnv* env, jclass cls, jlong p) {
    (void)env; (void)cls;
    return rg_session_consume_hud_dirty((void*)(intptr_t)p) ? JNI_TRUE : JNI_FALSE;
}

 void rjc_jni_GameSession_nativeSessionGetHud(JNIEnv* env, jclass cls, jlong p, jobjectArray out3) {
    (void)cls;
    uint16_t b0[1024], b1[1024], b2[1024];
    rg_session_get_hud((void*)(intptr_t)p, b0, 1024, b1, 1024, b2, 1024);
    /* 通过 strlen-like 计算 UTF-16 长度（字符串无内嵌 NUL） */
    int32_t l0 = 0, l1 = 0, l2 = 0;
    while (l0 < 1024 && b0[l0]) l0++;
    while (l1 < 1024 && b1[l1]) l1++;
    while (l2 < 1024 && b2[l2]) l2++;
    jstring s0 = make_u16_string(env, b0, l0);
    jstring s1 = make_u16_string(env, b1, l1);
    jstring s2 = make_u16_string(env, b2, l2);
    (*env)->SetObjectArrayElement(env, out3, 0, s0);
    (*env)->SetObjectArrayElement(env, out3, 1, s1);
    (*env)->SetObjectArrayElement(env, out3, 2, s2);
    (*env)->DeleteLocalRef(env, s0);
    (*env)->DeleteLocalRef(env, s1);
    (*env)->DeleteLocalRef(env, s2);
}

 void rjc_jni_GameSession_nativeSessionPackScene(JNIEnv* env, jclass cls, jlong p, jfloatArray out) {
    (void)cls;
    jint len = (*env)->GetArrayLength(env, out);
    jfloat* op = (*env)->GetFloatArrayElements(env, out, NULL);
    if (op) {
        rg_session_pack_scene((void*)(intptr_t)p, (float*)op, (int32_t)len);
        (*env)->ReleaseFloatArrayElements(env, out, op, 0);
    }
}

 void rjc_jni_GameSession_nativeSessionAppendTrail(JNIEnv* env, jclass cls, jlong p, jfloatArray out) {
    (void)cls;
    jint len = (*env)->GetArrayLength(env, out);
    jfloat* op = (*env)->GetFloatArrayElements(env, out, NULL);
    if (op) {
        rg_session_append_trail((void*)(intptr_t)p, (float*)op, (int32_t)len);
        (*env)->ReleaseFloatArrayElements(env, out, op, 0);
    }
}

 jint rjc_jni_GameSession_nativeSessionParticles(JNIEnv* env, jclass cls, jlong p, jfloatArray out, jint cap) {
    (void)cls;
    jfloat* op = (*env)->GetFloatArrayElements(env, out, NULL);
    jint n = 0;
    if (op) {
        n = (jint)rg_session_particles((void*)(intptr_t)p, (float*)op, (int32_t)cap);
        (*env)->ReleaseFloatArrayElements(env, out, op, 0);
    }
    return n;
}

void rjc_jni_GameCore_nativeHitBrick(JNIEnv* env, jclass cls, jlong p, jint bodyId, jint hp, jint maxHp, jint mult, jobject jcore) {
    (void)cls;
    rg_core_hit_brick((void*)(intptr_t)p, (int32_t)bodyId, (int32_t)hp, (int32_t)maxHp, (int32_t)mult, (void*)env, (void*)jcore);
}

 void rjc_jni_GameSession_nativeSessionSetParallel(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_parallel((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetBallCcd(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_ball_ccd((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetMeshFloor(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_mesh_floor((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetDebugDraw(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_debug_draw((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetAimGuide(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_aim_guide((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionSetFrameInterp(JNIEnv* env, jclass cls, jlong p, jboolean v) {
    (void)env; (void)cls;
    rg_session_set_frame_interp((void*)(intptr_t)p, v == JNI_TRUE ? 1 : 0);
}

 void rjc_jni_GameSession_nativeSessionAppendOverlays(JNIEnv* env, jclass cls, jlong p, jfloatArray out) {
    (void)cls;
    jfloat* op = (*env)->GetFloatArrayElements(env, out, NULL);
    jint len = (*env)->GetArrayLength(env, out);
    if (op) {
        rg_session_append_overlays((void*)(intptr_t)p, (float*)op, (int32_t)len);
        (*env)->ReleaseFloatArrayElements(env, out, op, 0);
    }
}

 jint rjc_jni_GameSession_nativeSessionDebugLines(JNIEnv* env, jclass cls, jlong p, jfloatArray out) {
    (void)cls;
    jfloat* op = (*env)->GetFloatArrayElements(env, out, NULL);
    jint cap = (*env)->GetArrayLength(env, out);
    jint n = 0;
    if (op) {
        n = (jint)rg_session_debug_lines((void*)(intptr_t)p, (float*)op, (int32_t)cap);
        (*env)->ReleaseFloatArrayElements(env, out, op, 0);
    }
    return n;
}

void rjc_jni_GameCore_nativePushFields(JNIEnv* env, jclass cls, jlong p, jfloat paddleX, jfloat sens, jint lang, jint state, jint level, jint score, jint lives) {
    (void)env; (void)cls;
    rg_core_push_fields((void*)(intptr_t)p, (float)paddleX, (float)sens, (int32_t)lang, (int32_t)state, (int32_t)level, (int32_t)score, (int32_t)lives);
}
