use std::ffi::{c_char, c_void, CStr};
use crate::core::GameCore;
use crate::hooks::{HookBridge, HookCtx, NullHooks};
use crate::session::{Session, FLOATS, MAX_BRICKS, MAX_PARTICLES};

pub const HOOK_NAMES: [&str; 16] = [
    "tick", "update", "pre_physics", "paddle", "launch", "launch_pos",
    "brick_hit", "brick_broken", "ball", "ball_lost", "hud", "status",
    "restart", "load_level", "level_start", "level_ready",
];

extern "C" {
    fn rjc_dispatch_hook(
        env: *mut c_void, jcore: *mut c_void, name: *const c_char,
        a: f64, b: f64, c: f64,
        scalars: *mut f64, num_out: *mut f32, brick_out: *mut f32,
    ) -> i32;
    fn rjc_output_string(
        env: *mut c_void, jcore: *mut c_void, key: *const c_char,
        out_u16: *mut u16, cap: i32,
    ) -> i32;
}

struct JniBridge {
    env: *mut c_void,
    jcore: *mut c_void,
    mask: u64,
    active: bool,
}

impl JniBridge {
    fn new(env: *mut c_void, jcore: *mut c_void, mask: u64, active: bool) -> Self {
        Self { env, jcore, mask, active }
    }
}

fn hook_bit(name: &str) -> Option<u32> {
    for (i, &n) in HOOK_NAMES.iter().enumerate() {
        if n == name { return Some(i as u32); }
    }
    None
}

fn to_cstr(name: &str) -> &'static CStr {
    const BYTES: [&[u8]; 16] = [
        b"tick\0", b"update\0", b"pre_physics\0", b"paddle\0", b"launch\0", b"launch_pos\0",
        b"brick_hit\0", b"brick_broken\0", b"ball\0", b"ball_lost\0", b"hud\0", b"status\0",
        b"restart\0", b"load_level\0", b"level_start\0", b"level_ready\0",
    ];
    for (i, &n) in HOOK_NAMES.iter().enumerate() {
        if n == name { return CStr::from_bytes_with_nul(BYTES[i]).unwrap(); }
    }
    CStr::from_bytes_with_nul(b"tick\0").unwrap()
}

impl HookBridge for JniBridge {
    fn active(&self) -> bool { self.active }
    fn has_hook(&self, name: &str) -> bool {
        match hook_bit(name) {
            Some(b) => (self.mask & (1u64 << b)) != 0,
            None => false,
        }
    }

    fn dispatch(&mut self, name: &str, a: f64, b: f64, c: f64, ctx: &mut HookCtx<'_>) -> bool {
        if !self.has_hook(name) { return false; }
        let mut scalars = [*ctx.score as f64, *ctx.lives as f64, *ctx.level as f64, *ctx.state as f64, *ctx.paddle_x as f64, 0.0, 0.0, 0.0];
        let mut num = *ctx.num;
        let mut brick_buf = [0.0f32; 64 * 4];
        let res = unsafe {
            rjc_dispatch_hook(self.env, self.jcore, to_cstr(name).as_ptr(), a, b, c, scalars.as_mut_ptr(), num.as_mut_ptr(), brick_buf.as_mut_ptr())
        };
        *ctx.num = num;
        *ctx.score = scalars[0] as i32;
        *ctx.lives = scalars[1] as i32;
        *ctx.level = scalars[2] as i32;
        *ctx.state = scalars[3] as i32;
        *ctx.paddle_x = scalars[4] as f32;
        if scalars[5] > 0.5 {
            *ctx.deferred_load = Some(scalars[5] as i32);
        }
        if scalars[6] > 0.5 {
            let n = ctx.bricks.len().min(64);
            for i in 0..n {
                let o = i * 4;
                ctx.bricks[i].x = brick_buf[o];
                ctx.bricks[i].y = brick_buf[o + 1];
                ctx.bricks[i].z = brick_buf[o + 2];
                ctx.bricks[i].hp = brick_buf[o + 3] as i32;
            }
        }
        res != 0
    }

    fn output(&mut self, key: &str) -> Option<String> {
        let ckey: &[u8] = if key == "text" { b"text\0" } else if key == "leftText" { b"leftText\0" } else { return None };
        let mut buf = [0u16; 512];
        let n = unsafe { rjc_output_string(self.env, self.jcore, ckey.as_ptr() as *const c_char, buf.as_mut_ptr(), buf.len() as i32) };
        if n < 0 { None } else { String::from_utf16(&buf[..n as usize]).ok() }
    }

}

#[no_mangle]
pub extern "C" fn rg_core_new() -> *mut GameCore {
    Box::into_raw(Box::new(GameCore::new()))
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_free(p: *mut GameCore) {
    if !p.is_null() { drop(Box::from_raw(p)); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_world(p: *mut GameCore) -> *mut rime::World {
    if p.is_null() { return std::ptr::null_mut(); }
    (*p).world_ptr()
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_set_hooks(p: *mut GameCore, mask: u64, active: i32) {
    if p.is_null() { return; }
    (*p).hook_mask = mask;
    (*p).hooks_active = active != 0;
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_load_level(p: *mut GameCore, lv: i32, env: *mut c_void, jcore: *mut c_void) {
    if p.is_null() { return; }
    let (mask, active) = ((*p).hook_mask, (*p).hooks_active);
    let core = &mut *p;
    if !env.is_null() && !jcore.is_null() && active {
        let mut b = JniBridge::new(env, jcore, mask, active);
        core.load_level(lv, &mut b);
    } else {
        core.load_level(lv, &mut NullHooks);
    }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_update(p: *mut GameCore, dt: f32, tx: f32, action: i32, env: *mut c_void, jcore: *mut c_void) {
    if p.is_null() { return; }
    let (mask, active) = ((*p).hook_mask, (*p).hooks_active);
    let core = &mut *p;
    if !env.is_null() && !jcore.is_null() && active {
        let mut b = JniBridge::new(env, jcore, mask, active);
        core.update(dt, tx, action != 0, &mut b);
    } else {
        core.update(dt, tx, action != 0, &mut NullHooks);
    }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_rebase(p: *mut GameCore, x: f32, y: f32, z: f32) {
    if !p.is_null() { (*p).rebase_world(rime::Vec3::new(x, y, z)); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_checkpoint_save(p: *mut GameCore) {
    if !p.is_null() { (*p).save_checkpoint(); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_checkpoint_restore(p: *mut GameCore) -> i32 {
    if p.is_null() { return 0; }
    if (*p).restore_checkpoint() { 1 } else { 0 }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_set_sens(p: *mut GameCore, v: f32) {
    if !p.is_null() { (*p).set_sensitivity(v); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_set_lang(p: *mut GameCore, v: i32) {
    if !p.is_null() { (*p).set_language(v); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_get_state(p: *mut GameCore, f_out: *mut f32, i_out: *mut i32, d_out: *mut f64) {
    if p.is_null() || f_out.is_null() || i_out.is_null() || d_out.is_null() { return; }
    let c = &*p;
    let f = std::slice::from_raw_parts_mut(f_out, 12);
    f[0] = c.ball_pos[0]; f[1] = c.ball_pos[1]; f[2] = c.ball_pos[2];
    f[3] = c.ball_rot[0]; f[4] = c.ball_rot[1]; f[5] = c.ball_rot[2]; f[6] = c.ball_rot[3];
    f[7] = c.paddle_x;
    f[8] = c.pattern_id as f32;
    f[9] = c.paddle_max_speed();
    f[10] = c.sensitivity;
    f[11] = 0.0;
    let ints = std::slice::from_raw_parts_mut(i_out, 10);
    ints[0] = c.state; ints[1] = c.score; ints[2] = c.lives; ints[3] = c.level;
    ints[4] = c.remaining; ints[5] = c.total_bricks; ints[6] = c.ball_lost_count;
    ints[7] = c.ball_id() as i32; ints[8] = c.language; ints[9] = c.paddle_id() as i32;
    *d_out = c.time;
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_get_bricks(p: *mut GameCore, out: *mut f32, cap_bricks: i32) -> i32 {
    if p.is_null() || out.is_null() { return 0; }
    let c = &*p;
    let n = if cap_bricks <= 0 { 0 } else { c.bricks.len().min(cap_bricks as usize) };
    let dst = std::slice::from_raw_parts_mut(out, n * 11);
    for (i, b) in c.bricks.iter().take(n).enumerate() {
        let o = i * 11;
        dst[o] = b.x; dst[o + 1] = b.y; dst[o + 2] = b.z;
        dst[o + 3] = b.r; dst[o + 4] = b.g; dst[o + 5] = b.b;
        dst[o + 6] = b.hp as f32; dst[o + 7] = b.max_hp as f32; dst[o + 8] = b.body_id as f32;
        dst[o + 9] = b.col as f32; dst[o + 10] = b.row as f32;
    }
    n as i32
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_get_popups(p: *mut GameCore, out: *mut f32, cap_popups: i32) -> i32 {
    if p.is_null() || out.is_null() { return 0; }
    let c = &*p;
    let n = if cap_popups <= 0 { 0 } else { c.score_popups.len().min(cap_popups as usize) };
    let dst = std::slice::from_raw_parts_mut(out, n * 8);
    for (i, s) in c.score_popups.iter().take(n).enumerate() {
        let o = i * 8;
        dst[o] = s.id as f32; dst[o + 1] = s.x; dst[o + 2] = s.y; dst[o + 3] = s.z;
        dst[o + 4] = s.amount as f32; dst[o + 5] = if s.crit { 1.0 } else { 0.0 };
        dst[o + 6] = s.age; dst[o + 7] = s.life;
    }
    n as i32
}

unsafe fn write_u16(s: &str, out: *mut u16, cap: i32) -> i32 {
    if out.is_null() || cap <= 0 { return 0; }
    let u: Vec<u16> = s.encode_utf16().take(cap as usize - 1).collect();
    std::ptr::copy_nonoverlapping(u.as_ptr(), out, u.len());
    *out.add(u.len()) = 0;
    u.len() as i32
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_hud_text(p: *mut GameCore, env: *mut c_void, jcore: *mut c_void, out: *mut u16, cap: i32) -> i32 {
    if p.is_null() { return 0; }
    let (mask, active) = ((*p).hook_mask, (*p).hooks_active);
    let core = &mut *p;
    let text = if !env.is_null() && !jcore.is_null() && active {
        let mut b = JniBridge::new(env, jcore, mask, active);
        core.hud_text(&mut b)
    } else {
        core.hud_text(&mut NullHooks)
    };
    write_u16(&text, out, cap)
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_hud_left(p: *mut GameCore, out: *mut u16, cap: i32) -> i32 {
    if p.is_null() { return 0; }
    write_u16(&(*p).hud_left, out, cap)
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_status_text(p: *mut GameCore, env: *mut c_void, jcore: *mut c_void, out: *mut u16, cap: i32) -> i32 {
    if p.is_null() { return 0; }
    let (mask, active) = ((*p).hook_mask, (*p).hooks_active);
    let core = &mut *p;
    let text = if !env.is_null() && !jcore.is_null() && active {
        let mut b = JniBridge::new(env, jcore, mask, active);
        core.status_text(&mut b)
    } else {
        core.status_text(&mut NullHooks)
    };
    write_u16(&text, out, cap)
}

// ---------------- Session 导出 ----------------

#[no_mangle]
pub extern "C" fn rg_session_new() -> *mut Session {
    Box::into_raw(Box::new(Session::new()))
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_free(p: *mut Session) {
    if !p.is_null() { drop(Box::from_raw(p)); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_core(p: *mut Session) -> *mut GameCore {
    if p.is_null() { std::ptr::null_mut() } else { &mut (*p).core as *mut GameCore }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_tick(p: *mut Session, dt: f32, env: *mut c_void, jcore: *mut c_void) {
    if p.is_null() { return; }
    let s = &mut *p;
    let (mask, active) = (s.core.hook_mask, s.core.hooks_active);
    if !env.is_null() && !jcore.is_null() && active {
        let mut b = JniBridge::new(env, jcore, mask, active);
        s.tick(dt, &mut b);
    } else {
        s.tick(dt, &mut NullHooks);
    }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_on_touch(p: *mut Session, x: f32, w: i32, down: i32) {
    if !p.is_null() { (*p).on_touch(x, w, down != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_paused(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_paused(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_paddle_trail(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_paddle_trail(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_lighting(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).lighting = v != 0; }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_glow(p: *mut Session, v: f32) {
    if !p.is_null() { (*p).set_glow(v); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_specular(p: *mut Session, v: f32) {
    if !p.is_null() { (*p).set_specular(v); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_paddle_half_x(p: *mut Session, v: f32) {
    if !p.is_null() { (*p).set_paddle_half_x(v); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_lang(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).core.set_language(v); (*p).invalidate_hud_cache(); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_sens(p: *mut Session, v: f32) {
    if !p.is_null() { (*p).core.set_sensitivity(v); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_parallel(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_parallel(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_ball_ccd(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_ball_ccd(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_mesh_floor(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_mesh_floor(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_debug_draw(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_debug_draw(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_aim_guide(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_aim_guide(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_frame_interp(p: *mut Session, v: i32) {
    if !p.is_null() { (*p).set_frame_interp(v != 0); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_append_overlays(p: *mut Session, out: *mut f32, len: i32) {
    if p.is_null() || out.is_null() || len < FLOATS as i32 { return; }
    let slice = std::slice::from_raw_parts_mut(out, len as usize);
    (*p).append_overlays(slice);
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_debug_lines(p: *mut Session, out: *mut f32, cap: i32) -> i32 {
    if p.is_null() || out.is_null() || cap <= 0 { return 0; }
    let slice = std::slice::from_raw_parts_mut(out, cap as usize);
    (*p).debug_lines(slice) as i32
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_paddle_color(p: *mut Session, r: f32, g: f32, b: f32) {
    if !p.is_null() { (*p).set_paddle_color(r, g, b); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_ball_radius(p: *mut Session, r: f32) {
    if !p.is_null() { (*p).set_ball_radius(r); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_ball_shape(p: *mut Session, shape: i32) {
    if !p.is_null() { (*p).set_ball_shape(shape); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_set_ball_color(p: *mut Session, r: f32, g: f32, b: f32) {
    if !p.is_null() { (*p).set_ball_color(r, g, b); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_invalidate_hud(p: *mut Session) {
    if !p.is_null() { (*p).invalidate_hud_cache(); }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_consume_hud_dirty(p: *mut Session) -> i32 {
    if p.is_null() { return 0; }
    let d = (*p).hud_dirty;
    (*p).hud_dirty = false;
    if d { 1 } else { 0 }
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_get_hud(p: *mut Session, hud: *mut u16, c1: i32, status: *mut u16, c2: i32, side: *mut u16, c3: i32) {
    if p.is_null() { return; }
    let s = &*p;
    write_u16(&s.hud_cache_hud(), hud, c1);
    write_u16(&s.hud_cache_status(), status, c2);
    write_u16(&s.hud_cache_side(), side, c3);
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_pack_scene(p: *mut Session, out: *mut f32, len: i32) {
    if p.is_null() || out.is_null() || len < FLOATS as i32 { return; }
    let slice = std::slice::from_raw_parts_mut(out, len as usize);
    (*p).pack_scene(slice);
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_append_trail(p: *mut Session, out: *mut f32, len: i32) {
    if p.is_null() || out.is_null() || len < FLOATS as i32 { return; }
    let slice = std::slice::from_raw_parts_mut(out, len as usize);
    (*p).append_trail(slice);
}

#[no_mangle]
pub unsafe extern "C" fn rg_session_particles(p: *mut Session, out: *mut f32, cap: i32) -> i32 {
    if p.is_null() || out.is_null() { return 0; }
    let ps = &(*p).particles;
    let n = if cap <= 0 { 0 } else { ps.len().min(cap as usize) };
    let dst = std::slice::from_raw_parts_mut(out, n * 12);
    for (i, pt) in ps.iter().take(n).enumerate() {
        let o = i * 12;
        dst[o] = pt.x; dst[o + 1] = pt.y; dst[o + 2] = pt.z;
        dst[o + 3] = pt.vx; dst[o + 4] = pt.vy; dst[o + 5] = pt.vz;
        dst[o + 6] = pt.size; dst[o + 7] = pt.life; dst[o + 8] = pt.max_life;
        dst[o + 9] = pt.r; dst[o + 10] = pt.g; dst[o + 11] = pt.b;
    }
    n as i32
}

#[allow(dead_code)]
fn _assert_caps() {
    let _ = MAX_BRICKS;
    let _ = MAX_PARTICLES;
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_hit_brick(p: *mut GameCore, body_id: i32, hp: i32, max_hp: i32, mult: i32, env: *mut c_void, jcore: *mut c_void) {
    if p.is_null() { return; }
    let (mask, active) = ((*p).hook_mask, (*p).hooks_active);
    let core = &mut *p;
    let idx = match core.bricks.iter().position(|b| b.body_id == body_id as u32) {
        Some(i) => i,
        None => 0,
    };
    if idx < core.bricks.len() {
        core.bricks[idx].hp = hp;
        core.bricks[idx].max_hp = max_hp;
        if !env.is_null() && !jcore.is_null() && active {
            let mut b = JniBridge::new(env, jcore, mask, active);
            core.hit_brick(idx, mult, &mut b);
        } else {
            core.hit_brick(idx, mult, &mut NullHooks);
        }
    }
}

#[no_mangle]
pub unsafe extern "C" fn rg_core_push_fields(p: *mut GameCore, paddle_x: f32, sens: f32, lang: i32, state: i32, level: i32, score: i32, lives: i32) {
    if p.is_null() { return; }
    let c = &mut *p;
    c.paddle_x = paddle_x;
    c.sensitivity = sens;
    c.set_language(lang);
    c.state = state;
    c.level = level;
    c.score = score;
    c.lives = lives;
}
