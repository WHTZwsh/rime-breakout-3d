#![allow(non_snake_case)]
use std::ffi::c_void;

extern "C" {
    fn rjc_jni_GameCore_nativePushFields(env: *mut c_void, cls: *mut c_void, p: i64, paddleX: f32, sens: f32, lang: i32, state: i32, level: i32, score: i32, lives: i32);
    fn rjc_jni_GameCore_nativeCreate(env: *mut c_void, cls: *mut c_void) -> i64;
    fn rjc_jni_GameCore_nativeDestroy(env: *mut c_void, cls: *mut c_void, p: i64);
    fn rjc_jni_GameCore_nativeWorldPtr(env: *mut c_void, cls: *mut c_void, p: i64) -> i64;
    fn rjc_jni_GameCore_nativeSetHooks(env: *mut c_void, cls: *mut c_void, p: i64, mask: i64, active: u8);
    fn rjc_jni_GameCore_nativeLoadLevel(env: *mut c_void, cls: *mut c_void, p: i64, lv: i32, jcore: *mut c_void);
    fn rjc_jni_GameCore_nativeUpdate(env: *mut c_void, cls: *mut c_void, p: i64, dt: f32, tx: f32, action: u8, jcore: *mut c_void);
    fn rjc_jni_GameCore_nativeSetSensitivity(env: *mut c_void, cls: *mut c_void, p: i64, v: f32);
    fn rjc_jni_GameCore_nativeSetLanguage(env: *mut c_void, cls: *mut c_void, p: i64, v: i32);
    fn rjc_jni_GameCore_nativeGetState(env: *mut c_void, cls: *mut c_void, p: i64, f: *mut c_void, i: *mut c_void, d: *mut c_void);
    fn rjc_jni_GameCore_nativeGetBricks(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void, cap: i32) -> i32;
    fn rjc_jni_GameCore_nativeGetPopups(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void, cap: i32) -> i32;
    fn rjc_jni_GameCore_nativeHudText(env: *mut c_void, cls: *mut c_void, p: i64, jcore: *mut c_void, leftOut: *mut c_void) -> *mut c_void;
    fn rjc_jni_GameCore_nativeStatusText(env: *mut c_void, cls: *mut c_void, p: i64, jcore: *mut c_void) -> *mut c_void;
    fn rjc_jni_GameSession_nativeSessionCore(env: *mut c_void, cls: *mut c_void, p: i64) -> i64;
    fn rjc_jni_GameSession_nativeSessionCreate(env: *mut c_void, cls: *mut c_void) -> i64;
    fn rjc_jni_GameSession_nativeSessionDestroy(env: *mut c_void, cls: *mut c_void, p: i64);
    fn rjc_jni_GameSession_nativeSessionTick(env: *mut c_void, cls: *mut c_void, p: i64, dt: f32, jcore: *mut c_void);
    fn rjc_jni_GameSession_nativeSessionOnTouch(env: *mut c_void, cls: *mut c_void, p: i64, x: f32, w: i32, down: u8);
    fn rjc_jni_GameSession_nativeSessionSetPaused(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetPaddleTrail(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetLighting(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetGlow(env: *mut c_void, cls: *mut c_void, p: i64, v: f32);
    fn rjc_jni_GameSession_nativeSessionSetSpecular(env: *mut c_void, cls: *mut c_void, p: i64, v: f32);
    fn rjc_jni_GameSession_nativeSessionSetPaddleHalfX(env: *mut c_void, cls: *mut c_void, p: i64, v: f32);
    fn rjc_jni_GameSession_nativeSessionSetLanguage(env: *mut c_void, cls: *mut c_void, p: i64, v: i32);
    fn rjc_jni_GameSession_nativeSessionSetSensitivity(env: *mut c_void, cls: *mut c_void, p: i64, v: f32);
    fn rjc_jni_GameSession_nativeSessionSetPaddleColor(env: *mut c_void, cls: *mut c_void, p: i64, r: f32, g: f32, b: f32);
    fn rjc_jni_GameSession_nativeSessionSetBallRadius(env: *mut c_void, cls: *mut c_void, p: i64, r: f32);
    fn rjc_jni_GameSession_nativeSessionSetBallShape(env: *mut c_void, cls: *mut c_void, p: i64, shape: i32);
    fn rjc_jni_GameSession_nativeSessionSetBallColor(env: *mut c_void, cls: *mut c_void, p: i64, r: f32, g: f32, b: f32);
    fn rjc_jni_GameSession_nativeSessionInvalidateHud(env: *mut c_void, cls: *mut c_void, p: i64);
    fn rjc_jni_GameSession_nativeSessionConsumeHudDirty(env: *mut c_void, cls: *mut c_void, p: i64) -> u8;
    fn rjc_jni_GameSession_nativeSessionGetHud(env: *mut c_void, cls: *mut c_void, p: i64, out3: *mut c_void);
    fn rjc_jni_GameSession_nativeSessionPackScene(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void);
    fn rjc_jni_GameSession_nativeSessionAppendTrail(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void);
    fn rjc_jni_GameSession_nativeSessionParticles(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void, cap: i32) -> i32;
    fn rjc_jni_GameCore_nativeRebase(env: *mut c_void, cls: *mut c_void, p: i64, x: f32, y: f32, z: f32);
    fn rjc_jni_GameCore_nativeCheckpointSave(env: *mut c_void, cls: *mut c_void, p: i64);
    fn rjc_jni_GameCore_nativeCheckpointRestore(env: *mut c_void, cls: *mut c_void, p: i64) -> u8;
    fn rjc_jni_GameSession_nativeSessionSetParallel(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetBallCcd(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetMeshFloor(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetDebugDraw(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetAimGuide(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionSetFrameInterp(env: *mut c_void, cls: *mut c_void, p: i64, v: u8);
    fn rjc_jni_GameSession_nativeSessionAppendOverlays(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void);
    fn rjc_jni_GameSession_nativeSessionDebugLines(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void) -> i32;
    fn rjc_jni_GameCore_nativeHitBrick(env: *mut c_void, cls: *mut c_void, p: i64, bodyId: i32, hp: i32, maxHp: i32, mult: i32, jcore: *mut c_void);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeCreate(env: *mut c_void, cls: *mut c_void) -> i64 {
    rjc_jni_GameCore_nativeCreate(env, cls)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeDestroy(env: *mut c_void, cls: *mut c_void, p: i64) {
    rjc_jni_GameCore_nativeDestroy(env, cls, p);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeWorldPtr(env: *mut c_void, cls: *mut c_void, p: i64) -> i64 {
    rjc_jni_GameCore_nativeWorldPtr(env, cls, p)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeSetHooks(env: *mut c_void, cls: *mut c_void, p: i64, mask: i64, active: u8) {
    rjc_jni_GameCore_nativeSetHooks(env, cls, p, mask, active);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeLoadLevel(env: *mut c_void, cls: *mut c_void, p: i64, lv: i32, jcore: *mut c_void) {
    rjc_jni_GameCore_nativeLoadLevel(env, cls, p, lv, jcore);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeUpdate(env: *mut c_void, cls: *mut c_void, p: i64, dt: f32, tx: f32, action: u8, jcore: *mut c_void) {
    rjc_jni_GameCore_nativeUpdate(env, cls, p, dt, tx, action, jcore);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeSetSensitivity(env: *mut c_void, cls: *mut c_void, p: i64, v: f32) {
    rjc_jni_GameCore_nativeSetSensitivity(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeSetLanguage(env: *mut c_void, cls: *mut c_void, p: i64, v: i32) {
    rjc_jni_GameCore_nativeSetLanguage(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeGetState(env: *mut c_void, cls: *mut c_void, p: i64, f: *mut c_void, i: *mut c_void, d: *mut c_void) {
    rjc_jni_GameCore_nativeGetState(env, cls, p, f, i, d);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeGetBricks(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void, cap: i32) -> i32 {
    rjc_jni_GameCore_nativeGetBricks(env, cls, p, out, cap)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeGetPopups(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void, cap: i32) -> i32 {
    rjc_jni_GameCore_nativeGetPopups(env, cls, p, out, cap)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeHudText(env: *mut c_void, cls: *mut c_void, p: i64, jcore: *mut c_void, leftOut: *mut c_void) -> *mut c_void {
    rjc_jni_GameCore_nativeHudText(env, cls, p, jcore, leftOut)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeStatusText(env: *mut c_void, cls: *mut c_void, p: i64, jcore: *mut c_void) -> *mut c_void {
    rjc_jni_GameCore_nativeStatusText(env, cls, p, jcore)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionCore(env: *mut c_void, cls: *mut c_void, p: i64) -> i64 {
    rjc_jni_GameSession_nativeSessionCore(env, cls, p)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionCreate(env: *mut c_void, cls: *mut c_void) -> i64 {
    rjc_jni_GameSession_nativeSessionCreate(env, cls)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionDestroy(env: *mut c_void, cls: *mut c_void, p: i64) {
    rjc_jni_GameSession_nativeSessionDestroy(env, cls, p);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionTick(env: *mut c_void, cls: *mut c_void, p: i64, dt: f32, jcore: *mut c_void) {
    rjc_jni_GameSession_nativeSessionTick(env, cls, p, dt, jcore);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionOnTouch(env: *mut c_void, cls: *mut c_void, p: i64, x: f32, w: i32, down: u8) {
    rjc_jni_GameSession_nativeSessionOnTouch(env, cls, p, x, w, down);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetPaused(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetPaused(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetPaddleTrail(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetPaddleTrail(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetLighting(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetLighting(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetGlow(env: *mut c_void, cls: *mut c_void, p: i64, v: f32) {
    rjc_jni_GameSession_nativeSessionSetGlow(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetSpecular(env: *mut c_void, cls: *mut c_void, p: i64, v: f32) {
    rjc_jni_GameSession_nativeSessionSetSpecular(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetPaddleHalfX(env: *mut c_void, cls: *mut c_void, p: i64, v: f32) {
    rjc_jni_GameSession_nativeSessionSetPaddleHalfX(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetLanguage(env: *mut c_void, cls: *mut c_void, p: i64, v: i32) {
    rjc_jni_GameSession_nativeSessionSetLanguage(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetSensitivity(env: *mut c_void, cls: *mut c_void, p: i64, v: f32) {
    rjc_jni_GameSession_nativeSessionSetSensitivity(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetPaddleColor(env: *mut c_void, cls: *mut c_void, p: i64, r: f32, g: f32, b: f32) {
    rjc_jni_GameSession_nativeSessionSetPaddleColor(env, cls, p, r, g, b);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetBallRadius(env: *mut c_void, cls: *mut c_void, p: i64, r: f32) {
    rjc_jni_GameSession_nativeSessionSetBallRadius(env, cls, p, r);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetBallShape(env: *mut c_void, cls: *mut c_void, p: i64, shape: i32) {
    rjc_jni_GameSession_nativeSessionSetBallShape(env, cls, p, shape);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetBallColor(env: *mut c_void, cls: *mut c_void, p: i64, r: f32, g: f32, b: f32) {
    rjc_jni_GameSession_nativeSessionSetBallColor(env, cls, p, r, g, b);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionInvalidateHud(env: *mut c_void, cls: *mut c_void, p: i64) {
    rjc_jni_GameSession_nativeSessionInvalidateHud(env, cls, p);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionConsumeHudDirty(env: *mut c_void, cls: *mut c_void, p: i64) -> u8 {
    rjc_jni_GameSession_nativeSessionConsumeHudDirty(env, cls, p)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionGetHud(env: *mut c_void, cls: *mut c_void, p: i64, out3: *mut c_void) {
    rjc_jni_GameSession_nativeSessionGetHud(env, cls, p, out3);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionPackScene(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void) {
    rjc_jni_GameSession_nativeSessionPackScene(env, cls, p, out);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionAppendTrail(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void) {
    rjc_jni_GameSession_nativeSessionAppendTrail(env, cls, p, out);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionParticles(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void, cap: i32) -> i32 {
    rjc_jni_GameSession_nativeSessionParticles(env, cls, p, out, cap)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeHitBrick(env: *mut c_void, cls: *mut c_void, p: i64, bodyId: i32, hp: i32, maxHp: i32, mult: i32, jcore: *mut c_void) {
    rjc_jni_GameCore_nativeHitBrick(env, cls, p, bodyId, hp, maxHp, mult, jcore);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativePushFields(env: *mut c_void, cls: *mut c_void, p: i64, paddleX: f32, sens: f32, lang: i32, state: i32, level: i32, score: i32, lives: i32) {
    rjc_jni_GameCore_nativePushFields(env, cls, p, paddleX, sens, lang, state, level, score, lives);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeCheckpointSave(env: *mut c_void, cls: *mut c_void, p: i64) {
    rjc_jni_GameCore_nativeCheckpointSave(env, cls, p);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeCheckpointRestore(env: *mut c_void, cls: *mut c_void, p: i64) -> u8 {
    rjc_jni_GameCore_nativeCheckpointRestore(env, cls, p)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetParallel(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetParallel(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetBallCcd(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetBallCcd(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetMeshFloor(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetMeshFloor(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetDebugDraw(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetDebugDraw(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetAimGuide(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetAimGuide(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionSetFrameInterp(env: *mut c_void, cls: *mut c_void, p: i64, v: u8) {
    rjc_jni_GameSession_nativeSessionSetFrameInterp(env, cls, p, v);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionAppendOverlays(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void) {
    rjc_jni_GameSession_nativeSessionAppendOverlays(env, cls, p, out);
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameSession_nativeSessionDebugLines(env: *mut c_void, cls: *mut c_void, p: i64, out: *mut c_void) -> i32 {
    rjc_jni_GameSession_nativeSessionDebugLines(env, cls, p, out)
}

#[no_mangle]
pub unsafe extern "C" fn Java_com_rimebreakout_GameCore_nativeRebase(env: *mut c_void, cls: *mut c_void, p: i64, x: f32, y: f32, z: f32) {
    rjc_jni_GameCore_nativeRebase(env, cls, p, x, y, z);
}
