use crate::core::GameCore;
use rime::Vec3;
use crate::hooks::HookBridge;
use crate::rng::JavaRng;
use crate::types::*;

pub const MAX_BRICKS: usize = 64;
pub const MAX_PARTICLES: usize = 256;
pub const SCENE_BRICKS_OFF: usize = 16;
pub const SCENE_BRICK_STRIDE: usize = 7;
pub const SCENE_PARTICLES_OFF: usize = 16 + MAX_BRICKS * SCENE_BRICK_STRIDE; // 464
pub const SCENE_PARTICLE_STRIDE: usize = 8;
pub const BASE_FLOATS: usize = SCENE_PARTICLES_OFF + MAX_PARTICLES * SCENE_PARTICLE_STRIDE; // 2512
pub const MAX_SURFACES: usize = 96;
pub const SURF_STRIDE: usize = 16;
pub const SURFACES_COUNT: usize = BASE_FLOATS; // 2512
pub const SURFACES_OFF: usize = BASE_FLOATS + 16; // 2528
pub const TAIL_POS: usize = SURFACES_OFF + MAX_SURFACES * SURF_STRIDE; // 4064
pub const FLOATS: usize = TAIL_POS + 20; // 4084

pub const TAIL_GLOW: usize = 0;
pub const TAIL_BG_TOP: usize = 3;
pub const TAIL_BG_BOTTOM: usize = 6;
pub const TAIL_VIGNETTE: usize = 9;
pub const TAIL_GLOW_TINT: usize = 12;
pub const TAIL_BALL_RADIUS: usize = 1;
pub const TAIL_BALL_SHAPE: usize = 2;
pub const TAIL_BALL_R: usize = 10;
pub const TAIL_BALL_G: usize = 11;
pub const TAIL_BALL_B: usize = 15;
pub const TAIL_PADDLE_HALF_X: usize = 16;
pub const TAIL_SPECULAR: usize = 17;
pub const SCENE_PADDLE_R: usize = 10;
pub const SCENE_PADDLE_G: usize = 11;
pub const SCENE_PADDLE_B: usize = 12;

pub const SHAPE_BOX: f32 = 0.0;

const TRAIL_HISTORY: usize = 48;
const TRAIL_AGES: [f32; 10] = [
    0.016, 0.030, 0.045, 0.061, 0.078,
    0.096, 0.115, 0.135, 0.156, 0.178,
];
const TRAIL_SLICE_HALF: f32 = 0.010;

#[derive(Clone, Copy, Debug, Default)]
pub struct Particle {
    pub x: f32, pub y: f32, pub z: f32,
    pub vx: f32, pub vy: f32, pub vz: f32,
    pub size: f32, pub life: f32, pub max_life: f32,
    pub r: f32, pub g: f32, pub b: f32,
}

pub struct Session {
    pub core: GameCore,
    pub particles: Vec<Particle>,
    pub lighting: bool,
    pub glow: f32,
    pub specular: f32,
    pub paddle_trail: bool,
    pub paddle_color: [f32; 3],
    pub ball_shape: i32,
    pub ball_color: [f32; 3],
    pub paused: bool,
    pub debug_draw: bool,
    pub aim_guide: bool,
    pub touch_target: f32,
    pub launch_queued: bool,
    pub frame_interp: bool,

    particle_pool: Vec<Particle>,
    prev_bricks: Vec<(u32, [f32; 7])>,
    cur_bricks: Vec<(u32, [f32; 7])>,
    rng: JavaRng,
    trail_times: [f32; TRAIL_HISTORY],
    trail_xs: [f32; TRAIL_HISTORY],
    trail_head: usize,
    trail_size: usize,
    trail_level: i32,
    last_hud: String,
    last_status: String,
    last_side: String,
    pub hud_dirty: bool,
    interp_acc: f32,
    interp_alpha: f32,
    interp_prev_ball: [f32; 3],
    interp_curr_ball: [f32; 3],
    interp_prev_rot: [f32; 4],
    interp_curr_rot: [f32; 4],
    interp_prev_paddle: f32,
    interp_curr_paddle: f32,
}

impl Session {
    pub fn new() -> Self {
        let core = GameCore::new();
        let bp = core.ball_pos;
        let br = core.ball_rot;
        let px = core.paddle_x;
        Self {
            core,
            particles: Vec::with_capacity(256),
            lighting: true,
            glow: GLOW_DEFAULT,
            specular: SPEC_DEFAULT,
            paddle_trail: true,
            paddle_color: PADDLE_COLOR_DEFAULT,
            ball_shape: 0,
            ball_color: BALL_COLOR_DEFAULT,
            paused: false,
            debug_draw: false,
            aim_guide: true,
            touch_target: 0.0,
            launch_queued: false,
            frame_interp: false,
            particle_pool: Vec::with_capacity(256),
            prev_bricks: Vec::with_capacity(MAX_BRICKS),
            cur_bricks: Vec::with_capacity(MAX_BRICKS),
            rng: JavaRng::new(1337),
            trail_times: [0.0; TRAIL_HISTORY],
            trail_xs: [0.0; TRAIL_HISTORY],
            trail_head: 0,
            trail_size: 0,
            trail_level: -1,
            last_hud: String::new(),
            last_status: String::new(),
            last_side: String::new(),
            hud_dirty: false,
            interp_acc: 0.0,
            interp_alpha: 1.0,
            interp_prev_ball: bp,
            interp_curr_ball: bp,
            interp_prev_rot: br,
            interp_curr_rot: br,
            interp_prev_paddle: px,
            interp_curr_paddle: px,
        }
    }

    pub fn hud_cache_hud(&self) -> &str { &self.last_hud }
    pub fn hud_cache_status(&self) -> &str { &self.last_status }
    pub fn hud_cache_side(&self) -> &str { &self.last_side }

    pub fn invalidate_hud_cache(&mut self) {
        self.last_hud.clear();
        self.last_status.clear();
        self.last_side.clear();
        self.hud_dirty = true;
    }

    pub fn on_touch(&mut self, x: f32, width: i32, down: bool) {
        let f = if width > 0 { x / width as f32 } else { 0.5 };
        self.touch_target = self.core.map_touch(f);
        if down { self.launch_queued = true; }
    }

    pub fn set_paused(&mut self, v: bool) {
        self.paused = v;
        if v { self.launch_queued = false; }
    }

    pub fn set_paddle_trail(&mut self, v: bool) {
        self.paddle_trail = v;
        if !v { self.clear_trail_history(); }
    }

    pub fn set_glow(&mut self, v: f32) {
        if !v.is_finite() { return; }
        self.glow = clampf(v, GLOW_MIN, GLOW_MAX);
    }

    pub fn set_specular(&mut self, v: f32) {
        if !v.is_finite() { return; }
        self.specular = clampf(v, SPEC_MIN, SPEC_MAX);
    }

    pub fn set_paddle_half_x(&mut self, half_x: f32) {
        self.core.set_paddle_half_x(half_x);
    }

    pub fn set_paddle_color(&mut self, r: f32, g: f32, b: f32) {
        let (r, g, b) = (clampf(r, 0.0, 1.0), clampf(g, 0.0, 1.0), clampf(b, 0.0, 1.0));
        if r + g + b < 0.02 {
            self.paddle_color = PADDLE_COLOR_DEFAULT;
        } else {
            self.paddle_color = [r, g, b];
        }
        self.clear_trail_history();
    }

    pub fn set_ball_radius(&mut self, r: f32) {
        self.core.set_ball_radius(r);
    }

    pub fn set_ball_shape(&mut self, shape: i32) {
        self.ball_shape = shape.clamp(0, BALL_SHAPES - 1);
        self.core.set_ball_shape(self.ball_shape);
    }

    pub fn set_parallel(&mut self, enabled: bool) {
        self.core.set_parallel(enabled);
    }

    pub fn set_ball_ccd(&mut self, enabled: bool) {
        self.core.set_ball_ccd(enabled);
    }

    pub fn set_mesh_floor(&mut self, enabled: bool) {
        self.core.set_mesh_floor(enabled);
    }

    pub fn set_debug_draw(&mut self, enabled: bool) {
        self.debug_draw = enabled;
    }

    pub fn set_aim_guide(&mut self, enabled: bool) {
        self.aim_guide = enabled;
    }

    pub fn set_frame_interp(&mut self, enabled: bool) {
        if self.frame_interp == enabled { return; }
        self.frame_interp = enabled;
        self.interp_acc = 0.0;
        self.interp_alpha = 1.0;
        self.interp_prev_ball = self.core.ball_pos;
        self.interp_curr_ball = self.core.ball_pos;
        self.interp_prev_rot = self.core.ball_rot;
        self.interp_curr_rot = self.core.ball_rot;
        self.interp_prev_paddle = self.core.paddle_x;
        self.interp_curr_paddle = self.core.paddle_x;
    }

    pub fn debug_lines(&self, out: &mut [f32]) -> usize {
        self.core.debug_lines(out)
    }

    /// 叠加层：瞄准辅助线（引擎 raycast 计算至多 3 次反弹的轨迹点，以发光球面输出）。
    pub fn append_overlays(&mut self, out: &mut [f32]) {
        if out.len() < FLOATS { return; }
        if self.aim_guide && self.core.state == STATE_READY {
            self.append_aim_dots(out);
        }
    }

    fn append_aim_dots(&mut self, out: &mut [f32]) {
        let mut surf_count = (out[SURFACES_COUNT] as i32).max(0) as usize;
        surf_count = surf_count.min(MAX_SURFACES);
        if surf_count >= MAX_SURFACES { return; }
        let bp = self.core.ball_pos;
        if !(bp[0].is_finite() && bp[1].is_finite() && bp[2].is_finite()) { return; }
        let bias = (-self.core.paddle_x * 0.22).clamp(-1.4, 1.4);
        let mut dir = Vec3::new(bias, 0.0, -1.0).normalized();
        let mut origin = Vec3::new(bp[0], bp[1], bp[2]);
        let mut skip = self.core.ball_radius + 0.08;
        let mut dots = 0usize;
        let max_dots = 14usize;
        'bounce: for _ in 0..3 {
            let hit = self.core.world.raycast(origin + dir * skip, dir, 30.0);
            let dist = match &hit { Some(h) => h.t + skip, None => skip + 8.0 };
            let mut s = skip + 0.05;
            while s < dist && dots < max_dots {
                if surf_count >= MAX_SURFACES { break 'bounce; }
                let p = origin + dir * s;
                if !(p.x.is_finite() && p.y.is_finite() && p.z.is_finite()) { break 'bounce; }
                let o = SURFACES_OFF + surf_count * SURF_STRIDE;
                let fade = 1.0 - 0.55 * (dots as f32 / max_dots as f32);
                out[o] = p.x;
                out[o + 1] = p.y;
                out[o + 2] = p.z;
                out[o + 3] = 1.0;
                out[o + 4] = 0.05;
                out[o + 5] = 0.05;
                out[o + 6] = 0.05;
                out[o + 7] = 0.35;
                out[o + 8] = 0.92;
                out[o + 9] = 1.0;
                out[o + 10] = 1.5;
                out[o + 11] = 0.2;
                out[o + 12] = 0.0;
                out[o + 13] = 0.78 * fade;
                out[o + 14] = 0.0;
                out[o + 15] = 0.0;
                surf_count += 1;
                dots += 1;
                s += 0.42;
            }
            match hit {
                Some(h) => {
                    let n = h.normal;
                    if !(n.x.is_finite() && n.y.is_finite() && n.z.is_finite()) { break; }
                    origin = h.point;
                    skip = 0.02;
                    let d2 = dir - n * (2.0 * dir.dot(n));
                    if d2.len() <= 1e-4 { break; }
                    dir = d2.normalized();
                    if dir.dot(n) > 0.0 { dir = dir * -1.0; }
                }
                None => break,
            }
        }
        out[SURFACES_COUNT] = surf_count as f32;
    }

    pub fn set_ball_color(&mut self, r: f32, g: f32, b: f32) {
        let (r, g, b) = (clampf(r, 0.0, 1.0), clampf(g, 0.0, 1.0), clampf(b, 0.0, 1.0));
        if r + g + b < 0.02 {
            self.ball_color = BALL_COLOR_DEFAULT;
        } else {
            self.ball_color = [r, g, b];
        }
    }

    fn clear_trail_history(&mut self) {
        self.trail_head = 0;
        self.trail_size = 0;
    }

    fn sync_trail_level(&mut self) {
        if self.trail_level != self.core.level {
            self.trail_level = self.core.level;
            self.clear_trail_history();
        }
    }

    fn push_trail_sample(&mut self, t: f64, x: f32) {
        self.trail_times[self.trail_head] = t as f32;
        self.trail_xs[self.trail_head] = x;
        self.trail_head = (self.trail_head + 1) % TRAIL_HISTORY;
        if self.trail_size < TRAIL_HISTORY { self.trail_size += 1; }
    }

    fn trail_x_at(&self, t: f32, oldest_idx: usize, oldest_time: f32, newest_x: f32) -> f32 {
        if t <= oldest_time { return f32::NAN; }
        let mut prev = oldest_idx;
        for k in 1..self.trail_size {
            let cur = (oldest_idx + k) % TRAIL_HISTORY;
            if self.trail_times[cur] >= t {
                let t0 = self.trail_times[prev];
                let t1 = self.trail_times[cur];
                if t1 - t0 > 0.06 { return self.trail_xs[prev]; }
                let f = if t1 > t0 + 1e-6 { ((t - t0) / (t1 - t0)).max(0.0).min(1.0) } else { 1.0 };
                return self.trail_xs[prev] + (self.trail_xs[cur] - self.trail_xs[prev]) * f;
            }
            prev = cur;
        }
        newest_x
    }

    pub fn tick(&mut self, dt: f32, hooks: &mut dyn HookBridge) {
        if !self.paused {
            if self.frame_interp {
                self.tick_interpolated(dt, hooks);
            } else {
                let target = self.touch_target;
                let action = self.launch_queued;
                self.launch_queued = false;
                self.core.update(dt, target, action, hooks);
                if self.paddle_trail {
                    self.sync_trail_level();
                    let (t, px) = (self.core.time, self.core.paddle_x);
                    self.push_trail_sample(t, px);
                } else {
                    self.clear_trail_history();
                }
                self.update_effects(dt);
            }
        } else {
            self.launch_queued = false;
        }
        self.update_hud(hooks);
    }

    fn tick_interpolated(&mut self, dt: f32, hooks: &mut dyn HookBridge) {
        const STEP: f32 = 1.0 / 60.0;
        let d = if !(dt > 0.0) { STEP } else if dt > 0.05 { 0.05 } else { dt };
        self.interp_acc += d;
        let mut steps = 0;
        while self.interp_acc >= STEP && steps < 4 {
            self.interp_prev_ball = self.core.ball_pos;
            self.interp_prev_rot = self.core.ball_rot;
            self.interp_prev_paddle = self.core.paddle_x;
            let action = self.launch_queued;
            self.launch_queued = false;
            self.core.update(STEP, self.touch_target, action, hooks);
            self.interp_curr_ball = self.core.ball_pos;
            self.interp_curr_rot = self.core.ball_rot;
            self.interp_curr_paddle = self.core.paddle_x;
            let jump = {
                let dx = self.interp_curr_ball[0] - self.interp_prev_ball[0];
                let dy = self.interp_curr_ball[1] - self.interp_prev_ball[1];
                let dz = self.interp_curr_ball[2] - self.interp_prev_ball[2];
                dx * dx + dy * dy + dz * dz > 4.0
            };
            if jump {
                self.interp_prev_ball = self.interp_curr_ball;
                self.interp_prev_rot = self.interp_curr_rot;
                self.interp_prev_paddle = self.interp_curr_paddle;
            }
            self.interp_acc -= STEP;
            steps += 1;
        }
        if self.interp_acc > STEP { self.interp_acc = STEP; }
        self.interp_alpha = (self.interp_acc / STEP).clamp(0.0, 1.0);
        if self.paddle_trail {
            self.sync_trail_level();
            let (t, px) = (self.core.time, self.core.paddle_x);
            if steps > 0 || self.trail_size == 0 {
                self.push_trail_sample(t, px);
            }
        } else {
            self.clear_trail_history();
        }
        self.update_effects(d);
    }

    fn interp_state(&self) -> ([f32; 3], [f32; 4], f32) {
        let c = &self.core;
        if !self.frame_interp {
            return (c.ball_pos, c.ball_rot, c.paddle_x);
        }
        let a = self.interp_alpha;
        let bp = [
            self.interp_prev_ball[0] + (self.interp_curr_ball[0] - self.interp_prev_ball[0]) * a,
            self.interp_prev_ball[1] + (self.interp_curr_ball[1] - self.interp_prev_ball[1]) * a,
            self.interp_prev_ball[2] + (self.interp_curr_ball[2] - self.interp_prev_ball[2]) * a,
        ];
        let br = slerp_quat(self.interp_prev_rot, self.interp_curr_rot, a);
        let px = self.interp_prev_paddle + (self.interp_curr_paddle - self.interp_prev_paddle) * a;
        (bp, br, px)
    }

    fn spawn_burst(&mut self, x: f32, y: f32, z: f32, r: f32, g: f32, b: f32, count: i32) {
        for _ in 0..count {
            let mut p = self.particle_pool.pop().unwrap_or_default();
            p.x = x + (self.rng.next_float() - 0.5) * 0.5;
            p.y = y + (self.rng.next_float() - 0.5) * 0.6;
            p.z = z + (self.rng.next_float() - 0.5) * 0.4;
            let a = self.rng.next_double() * std::f64::consts::PI * 2.0;
            let sp = 1.8 + self.rng.next_float() * 3.8;
            p.vx = (a.cos() as f32) * sp;
            p.vz = (a.sin() as f32) * sp * 0.8;
            p.vy = 1.2 + self.rng.next_float() * 4.2;
            p.size = 0.07 + self.rng.next_float() * 0.10;
            p.max_life = 0.45 + self.rng.next_float() * 0.45;
            p.life = p.max_life;
            let k = 1.0 + self.rng.next_float() * 0.5;
            p.r = (r * k + 0.08).min(1.0);
            p.g = (g * k + 0.08).min(1.0);
            p.b = (b * k + 0.08).min(1.0);
            if self.particles.len() < MAX_PARTICLES {
                self.particles.push(p);
            } else {
                self.particle_pool.push(self.particles.remove(0));
                self.particles.push(p);
            }
        }
    }

    fn update_effects(&mut self, dt: f32) {
        self.cur_bricks.clear();
        if self.core.state == STATE_GAME_OVER {
            self.prev_bricks.clear();
        } else {
            for b in self.core.bricks.iter().take(MAX_BRICKS) {
                self.cur_bricks.push((b.body_id, [b.x, b.y, b.z, b.hp as f32, b.r, b.g, b.b]));
            }
            for pi in 0..self.prev_bricks.len() {
                let (id, prev) = self.prev_bricks[pi];
                let found_idx = self.cur_bricks.iter().position(|(cid, _)| *cid == id);
                match found_idx {
                    None => self.spawn_burst(prev[0], prev[1], prev[2], prev[4], prev[5], prev[6], 18),
                    Some(ci) => {
                        let now = self.cur_bricks[ci].1;
                        if (now[3] as i32) < (prev[3] as i32) {
                            self.spawn_burst(now[0], now[1], now[2], now[4], now[5], now[6], 5);
                        }
                    }
                }
            }
            std::mem::swap(&mut self.prev_bricks, &mut self.cur_bricks);
        }
        let mut i = 0;
        while i < self.particles.len() {
            let mut remove = false;
            {
                let p = &mut self.particles[i];
                p.life -= dt;
                if p.life <= 0.0 {
                    remove = true;
                } else {
                    p.vy -= 13.0 * dt;
                    p.x += p.vx * dt;
                    p.y += p.vy * dt;
                    p.z += p.vz * dt;
                    if p.y < 0.04 {
                        p.y = 0.04;
                        p.vy = -p.vy * 0.35;
                        p.vx *= 0.72;
                        p.vz *= 0.72;
                    }
                }
            }
            if remove {
                let p = self.particles.remove(i);
                self.particle_pool.push(p);
            } else {
                i += 1;
            }
        }
        self.core.score_popups.retain_mut(|sp| {
            sp.age += dt;
            sp.age < sp.life
        });
    }

    fn update_hud(&mut self, hooks: &mut dyn HookBridge) {
        let hud = self.core.hud_text(hooks);
        let side = self.core.hud_left.clone();
        let status = self.core.status_text(hooks);
        if hud != self.last_hud || status != self.last_status || side != self.last_side {
            self.last_hud = hud;
            self.last_status = status;
            self.last_side = side;
            self.hud_dirty = true;
        }
    }

    pub fn pack_scene(&self, out: &mut [f32]) {
        let c = &self.core;
        let (ball, rot, px) = self.interp_state();
        out[0] = ball[0];
        out[1] = ball[1];
        out[2] = ball[2];
        out[3] = rot[0];
        out[4] = rot[1];
        out[5] = rot[2];
        out[6] = rot[3];
        out[7] = px;
        out[SCENE_PADDLE_R] = self.paddle_color[0];
        out[SCENE_PADDLE_G] = self.paddle_color[1];
        out[SCENE_PADDLE_B] = self.paddle_color[2];
        let nb = c.bricks.len().min(MAX_BRICKS);
        out[8] = nb as f32;
        for i in 0..nb {
            let b = &c.bricks[i];
            let o = SCENE_BRICKS_OFF + i * SCENE_BRICK_STRIDE;
            out[o] = b.x; out[o + 1] = b.y; out[o + 2] = b.z;
            out[o + 3] = b.hp as f32; out[o + 4] = b.r; out[o + 5] = b.g; out[o + 6] = b.b;
        }
        let np = self.particles.len().min(MAX_PARTICLES);
        out[9] = np as f32;
        for i in 0..np {
            let p = &self.particles[i];
            let o = SCENE_PARTICLES_OFF + i * SCENE_PARTICLE_STRIDE;
            out[o] = p.x; out[o + 1] = p.y; out[o + 2] = p.z;
            out[o + 3] = p.size * (0.35 + 0.65 * (p.life / p.max_life));
            out[o + 4] = p.r; out[o + 5] = p.g; out[o + 6] = p.b;
            out[o + 7] = 0.0;
        }
        out[SURFACES_COUNT] = 0.0;
        for i in 0..20 { out[TAIL_POS + i] = 0.0; }
        out[TAIL_POS + TAIL_GLOW] = if self.lighting { self.glow } else { 0.0 };
        out[TAIL_POS + TAIL_BG_TOP] = 0.008;
        out[TAIL_POS + TAIL_BG_TOP + 1] = 0.018;
        out[TAIL_POS + TAIL_BG_TOP + 2] = 0.05;
        out[TAIL_POS + TAIL_BG_BOTTOM] = 0.055;
        out[TAIL_POS + TAIL_BG_BOTTOM + 1] = 0.018;
        out[TAIL_POS + TAIL_BG_BOTTOM + 2] = 0.10;
        out[TAIL_POS + TAIL_VIGNETTE] = 1.0;
        out[TAIL_POS + TAIL_GLOW_TINT] = 0.04;
        out[TAIL_POS + TAIL_GLOW_TINT + 1] = 0.13;
        out[TAIL_POS + TAIL_GLOW_TINT + 2] = 0.26;
        out[TAIL_POS + TAIL_BALL_RADIUS] = c.ball_radius;
        out[TAIL_POS + TAIL_BALL_SHAPE] = self.ball_shape as f32;
        out[TAIL_POS + TAIL_BALL_R] = self.ball_color[0];
        out[TAIL_POS + TAIL_BALL_G] = self.ball_color[1];
        out[TAIL_POS + TAIL_BALL_B] = self.ball_color[2];
        out[TAIL_POS + TAIL_PADDLE_HALF_X] = self.core.paddle_half_x;
        out[TAIL_POS + TAIL_SPECULAR] = self.specular;
    }

    pub fn append_trail(&mut self, out: &mut [f32]) {
        let mut surf_count = (out[SURFACES_COUNT] as i32).max(0) as usize;
        surf_count = surf_count.min(MAX_SURFACES);
        if !self.paddle_trail {
            out[SURFACES_COUNT] = surf_count as f32;
            return;
        }
        let now = self.core.time as f32;
        let cur_x = self.core.paddle_x;
        self.sync_trail_level();
        let last_idx = (self.trail_head + TRAIL_HISTORY - 1) % TRAIL_HISTORY;
        if self.trail_size == 0 || now - self.trail_times[last_idx] > 1e-4 {
            self.push_trail_sample(self.core.time, cur_x);
        }
        if self.trail_size < 3 || surf_count >= MAX_SURFACES {
            out[SURFACES_COUNT] = surf_count as f32;
            return;
        }
        let oldest_idx = (self.trail_head + TRAIL_HISTORY - self.trail_size) % TRAIL_HISTORY;
        let oldest_time = self.trail_times[oldest_idx];
        if now - oldest_time < 0.03 {
            out[SURFACES_COUNT] = surf_count as f32;
            return;
        }
        let col = self.paddle_color;
        let mut ref_x = self.trail_x_at(now - 0.05, oldest_idx, oldest_time, cur_x);
        let mut dt_span = 0.05f32;
        if ref_x.is_nan() && now - oldest_time > 0.006 {
            ref_x = self.trail_xs[oldest_idx];
            dt_span = now - oldest_time;
        }
        let speed = if ref_x.is_nan() { 0.0 } else { (cur_x - ref_x).abs() / dt_span };
        let intensity = ((speed - 0.7) / 7.5).max(0.0).min(1.0);
        if intensity <= 0.0 {
            out[SURFACES_COUNT] = surf_count as f32;
            return;
        }
        let last = TRAIL_AGES.len() - 1;
        // 由远及近绘制：每个时间片按该窗口内挡板扫过的距离拉伸，形成连续运动模糊而非离散小方块
        for i in (0..TRAIL_AGES.len()).rev() {
            if surf_count >= MAX_SURFACES { break; }
            let age = TRAIL_AGES[i];
            let t = now - age;
            let gx0 = self.trail_x_at(t - TRAIL_SLICE_HALF, oldest_idx, oldest_time, cur_x);
            let gx1 = self.trail_x_at(t + TRAIL_SLICE_HALF, oldest_idx, oldest_time, cur_x);
            if gx0.is_nan() || gx1.is_nan() { continue; }
            let gx = (gx0 + gx1) * 0.5;
            let sweep = (gx1 - gx0).abs();
            if (gx - cur_x).abs() < 0.03 + 0.004 * i as f32 { continue; }
            let age_norm = i as f32 / last as f32;
            let fade = (1.0 - age_norm) * (1.0 - age_norm);
            let alpha = (0.30 * fade * intensity).max(0.004).min(0.48);
            let mix = 0.22 * age_norm;
            let r = col[0] * (1.0 - mix) + 0.02 * mix;
            let g = col[1] * (1.0 - mix) + 0.05 * mix;
            let b = col[2] * (1.0 - mix) + 0.10 * mix;
            let o = SURFACES_OFF + surf_count * SURF_STRIDE;
            out[o] = gx;
            out[o + 1] = PADDLE_HALF_Y * (1.0 - 0.03 * age_norm);
            out[o + 2] = PADDLE_Z;
            out[o + 3] = SHAPE_BOX;
            out[o + 4] = self.core.paddle_half_x * 2.0 + sweep;
            out[o + 5] = PADDLE_HALF_Y * 2.0 * (1.0 - 0.05 * age_norm);
            out[o + 6] = PADDLE_HALF_Z * 2.0 * (1.0 - 0.12 * age_norm);
            out[o + 7] = r;
            out[o + 8] = g;
            out[o + 9] = b;
            out[o + 10] = 0.95 * (1.0 - 0.65 * age_norm);
            out[o + 11] = 0.22 * (1.0 - 0.40 * age_norm);
            out[o + 12] = 0.85 * (1.0 - 0.50 * age_norm);
            out[o + 13] = alpha;
            out[o + 14] = 0.0;
            out[o + 15] = 0.0;
            surf_count += 1;
        }
        out[SURFACES_COUNT] = surf_count as f32;
    }
}


fn slerp_quat(a: [f32; 4], b: [f32; 4], t: f32) -> [f32; 4] {
    let mut dot = a[0] * b[0] + a[1] * b[1] + a[2] * b[2] + a[3] * b[3];
    let mut bq = b;
    if dot < 0.0 {
        dot = -dot;
        bq = [-b[0], -b[1], -b[2], -b[3]];
    }
    if dot > 0.9995 {
        let mut r = [
            a[0] + (bq[0] - a[0]) * t,
            a[1] + (bq[1] - a[1]) * t,
            a[2] + (bq[2] - a[2]) * t,
            a[3] + (bq[3] - a[3]) * t,
        ];
        let l = (r[0] * r[0] + r[1] * r[1] + r[2] * r[2] + r[3] * r[3]).sqrt();
        if l > 1e-9 {
            r[0] /= l; r[1] /= l; r[2] /= l; r[3] /= l;
        } else {
            r = [1.0, 0.0, 0.0, 0.0];
        }
        return r;
    }
    let theta = dot.clamp(-1.0, 1.0).acos();
    let sin_t = theta.sin();
    let wa = ((1.0 - t) * theta).sin() / sin_t;
    let wb = (t * theta).sin() / sin_t;
    [
        a[0] * wa + bq[0] * wb,
        a[1] * wa + bq[1] * wb,
        a[2] * wa + bq[2] * wb,
        a[3] * wa + bq[3] * wb,
    ]
}
