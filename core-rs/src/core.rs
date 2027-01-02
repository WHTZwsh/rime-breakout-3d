use rime::{BodyKind, Quat, Vec3, World};
use crate::hooks::{HookBridge, HookCtx};
use crate::level_gen;
use crate::rng::JavaRng;
use crate::types::*;

pub struct GameCore {
    pub world: Box<World>,
    pub state: i32,
    pub score: i32,
    pub lives: i32,
    pub level: i32,
    pub pattern_id: i32,
    pub paddle_x: f32,
    pub ball_pos: [f32; 3],
    pub ball_rot: [f32; 4],
    pub ball_radius: f32,
    pub sensitivity: f32,
    pub language: i32,
    pub hud_left: String,
    pub time: f64,
    pub ball_lost_count: i32,
    pub bricks: Vec<Brick>,
    pub score_popups: Vec<ScorePopup>,
    pub remaining: i32,
    pub total_bricks: i32,
    pub num: [f32; 3],
    pub hook_mask: u64,
    pub hooks_active: bool,

    paddle_id: u32,
    ball_id: u32,
    state_timer: f32,
    launch_count: i32,
    paddle_sign: i32,
    target_speed: f32,
    popup_seq: i32,
    rng: JavaRng,
    last_hook_name: &'static str,
    stagnation_time: f32,
    last_ball_pos: [f32; 3],
    rescue_count: i32,
}

impl GameCore {
    pub fn new() -> Self {
        let mut w = Box::new(World::new());
        w.gravity = Vec3::new(0.0, -9.81, 0.0);
        let mut s = Self {
            world: w,
            state: STATE_READY,
            score: 0,
            lives: 3,
            level: 1,
            pattern_id: 0,
            paddle_x: 0.0,
            ball_pos: [0.0, BALL_RADIUS, PADDLE_Z - 0.55],
            ball_rot: [1.0, 0.0, 0.0, 0.0],
            ball_radius: BALL_RADIUS,
            sensitivity: SENS_DEFAULT,
            language: 1,
            hud_left: String::new(),
            time: 0.0,
            ball_lost_count: 0,
            bricks: Vec::with_capacity(64),
            score_popups: Vec::with_capacity(64),
            remaining: 0,
            total_bricks: 0,
            num: [f32::NAN; 3],
            hook_mask: 0,
            hooks_active: false,
            paddle_id: 0,
            ball_id: 0,
            state_timer: 0.0,
            launch_count: 0,
            paddle_sign: 1,
            target_speed: 8.0,
            popup_seq: 0,
            rng: JavaRng::new(20261225),
            last_hook_name: "",
            stagnation_time: 0.0,
            last_ball_pos: [0.0, BALL_RADIUS, PADDLE_Z - 0.55],
            rescue_count: 0,
        };
        s.load_level(1, &mut crate::hooks::NullHooks);
        s
    }

    pub fn world_ptr(&self) -> *mut World {
        &*self.world as *const World as *mut World
    }

    pub fn ball_id(&self) -> u32 { self.ball_id }
    pub fn paddle_id(&self) -> u32 { self.paddle_id }
    pub fn rescue_count(&self) -> i32 { self.rescue_count }

    pub fn set_sensitivity(&mut self, v: f32) {
        if !v.is_finite() { return; }
        self.sensitivity = clampf(v, SENS_MIN, SENS_MAX);
    }

    pub fn set_language(&mut self, v: i32) {
        self.language = if v == 1 { 1 } else { 0 };
    }

    /** 运行时切换球体物理半径（0.16–0.42）；同步更新质量、转动惯量与碰撞形状，保留当前进度。 */
    pub fn set_ball_radius(&mut self, r: f32) {
        if !r.is_finite() { return; }
        let r = clampf(r, BALL_RADIUS_MIN, BALL_RADIUS_MAX);
        if (r - self.ball_radius).abs() < 5e-4 { return; }
        self.ball_radius = r;
        if let Some(i) = self.world.body_index(self.ball_id) {
            let shape = rime::Shape::Sphere { radius: r };
            let mass = (1000.0f32 * shape.volume()).max(1e-4);
            let inertia = shape.inertia_diag(mass);
            let b = &mut self.world.bodies[i];
            b.shape = shape;
            b.mass = mass;
            b.inv_mass = 1.0 / mass;
            b.inv_inertia_local = Vec3::new(
                1.0 / inertia.x.max(1e-12),
                1.0 / inertia.y.max(1e-12),
                1.0 / inertia.z.max(1e-12),
            );
            b.update_inertia();
            if b.pos.y < r { b.pos.y = r; }
            b.sleeping = false;
            b.sleep_time = 0.0;
            b.update_aabb();
        }
        if self.state == STATE_READY {
            self.hold_ball();
        } else {
            self.sync_ball();
        }
    }

    pub fn paddle_max_speed(&self) -> f32 {
        14.0 + 14.0 * self.sensitivity
    }

    pub fn map_touch(&self, fraction: f32) -> f32 {
        clampf((fraction * 2.0 - 1.0) * TOUCH_WORLD_HALF * self.sensitivity, -PADDLE_LIMIT, PADDLE_LIMIT)
    }

    pub fn progress(&self) -> f32 {
        if self.total_bricks == 0 { 0.0 } else { 1.0 - self.remaining as f32 / self.total_bricks as f32 }
    }

    fn body_mut(&mut self, handle: u32) -> Option<&mut rime::Body> {
        match self.world.body_index(handle) {
            Some(i) => Some(&mut self.world.bodies[i]),
            None => None,
        }
    }

    fn dispatch_hook(&mut self, hooks: &mut dyn HookBridge, name: &'static str, a: f64, b: f64, c: f64) -> bool {
        self.last_hook_name = name;
        if !hooks.active() || !hooks.has_hook(name) {
            self.num = [f32::NAN; 3];
            return false;
        }
        let mut num = [f32::NAN; 3];
        let mut score = self.score;
        let mut lives = self.lives;
        let mut level = self.level;
        let mut state = self.state;
        let mut px = self.paddle_x;
        let mut deferred_load: Option<i32> = None;
        let res = {
            let mut ctx = HookCtx {
                num: &mut num, score: &mut score, lives: &mut lives, level: &mut level,
                state: &mut state, paddle_x: &mut px, bricks: &mut self.bricks,
                deferred_load: &mut deferred_load,
            };
            hooks.dispatch(name, a, b, c, &mut ctx)
        };
        self.num = num;
        self.score = score;
        self.lives = lives;
        self.level = level;
        self.state = state;
        self.paddle_x = px;
        if let Some(lv) = deferred_load {
            self.load_level(lv.max(1), hooks);
        }
        res
    }

    fn text_of(&mut self, hooks: &mut dyn HookBridge, key: &str) -> Option<String> {
        let _ = self.last_hook_name;
        hooks.output(key)
    }

    pub fn load_level(&mut self, lv: i32, hooks: &mut dyn HookBridge) {
        self.level = lv;
        self.dispatch_hook(hooks, "load_level", lv as f64, 0.0, 0.0);
        if self.dispatch_hook(hooks, "level_start", self.level as f64, 0.0, 0.0) {
            let forced = self.num[0] as i32;
            if forced >= 1 { self.level = forced; }
        }
        let real_lv = self.level;
        self.bricks.clear();
        self.score_popups.clear();
        self.launch_count = 0;
        self.state = STATE_READY;
        self.paddle_x = 0.0;

        let mut w = Box::new(World::new());
        w.gravity = Vec3::new(0.0, -9.81, 0.0);
        w.velocity_iterations = 10;
        w.position_iterations = 4;

        let floor = w.add_box(Vec3::new(4.6, 0.5, 9.2), 1000.0, Vec3::new(0.0, -0.5, -5.5), Quat::IDENTITY, BodyKind::Static);
        if let Some(i) = w.body_index(floor) {
            w.bodies[i].friction = 0.01;
            w.bodies[i].restitution = 0.0;
        }

        let wall_l = w.add_box(Vec3::new(0.25, 1.6, 7.0), 1000.0, Vec3::new(-4.25, 1.6, -4.9), Quat::IDENTITY, BodyKind::Static);
        let wall_r = w.add_box(Vec3::new(0.25, 1.6, 7.0), 1000.0, Vec3::new(4.25, 1.6, -4.9), Quat::IDENTITY, BodyKind::Static);
        let wall_b = w.add_box(Vec3::new(4.5, 1.8, 0.25), 1000.0, Vec3::new(0.0, 1.8, -11.15), Quat::IDENTITY, BodyKind::Static);
        for id in [wall_l, wall_r, wall_b] {
            if let Some(i) = w.body_index(id) {
                w.bodies[i].friction = 0.1;
                w.bodies[i].restitution = 1.0;
            }
        }

        let paddle = w.add_box(
            Vec3::new(PADDLE_HALF_X, PADDLE_HALF_Y, PADDLE_HALF_Z),
            1000.0, Vec3::new(0.0, PADDLE_HALF_Y, PADDLE_Z), Quat::IDENTITY, BodyKind::Kinematic,
        );
        if let Some(i) = w.body_index(paddle) {
            w.bodies[i].restitution = 1.0;
            w.bodies[i].friction = 0.7;
        }

        let ball = w.add_sphere(self.ball_radius, 1000.0, Vec3::new(0.0, self.ball_radius, PADDLE_Z - 0.55), BodyKind::Dynamic);
        if let Some(i) = w.body_index(ball) {
            w.bodies[i].restitution = 0.05;
            w.bodies[i].friction = 0.03;
            w.bodies[i].linear_damping = 0.0;
            w.bodies[i].angular_damping = 0.005;
        }

        self.world = w;
        self.paddle_id = paddle;
        self.ball_id = ball;
        self.level = real_lv;
        self.pattern_id = level_gen::archetype_for_level(real_lv);
        let n = level_gen::build(&mut self.world, real_lv, &mut self.bricks);
        self.remaining = n as i32;
        self.total_bricks = n as i32;
        self.dispatch_hook(hooks, "level_ready", real_lv as f64, 0.0, 0.0);
        self.sync_ball();
        self.stagnation_time = 0.0;
        self.last_ball_pos = self.ball_pos;
    }

    pub fn update(&mut self, mut dt: f32, target_x: f32, action: bool, hooks: &mut dyn HookBridge) {
        if !(dt > 0.0) { dt = 1.0 / 60.0; }
        if dt > 0.05 { dt = 0.05; }
        self.time += dt as f64;
        self.dispatch_hook(hooks, "tick", dt as f64, 0.0, 0.0);
        if self.dispatch_hook(hooks, "update", dt as f64, target_x as f64, if action { 1.0 } else { 0.0 }) {
            self.sync_ball();
            return;
        }
        if self.state == STATE_GAME_OVER {
            if action && self.dispatch_hook(hooks, "restart", 0.0, 0.0, 0.0) {
                let req = self.num;
                self.score = if req[0].is_nan() { 0 } else { (req[0] as i32).max(0) };
                self.lives = if req[1].is_nan() { 3 } else { (req[1] as i32).max(1) };
                let start_lv = if req[2].is_nan() { 1 } else { (req[2] as i32).max(1) };
                self.load_level(start_lv, hooks);
                return;
            }
            if action {
                self.score = 0;
                self.lives = 3;
                self.load_level(1, hooks);
                return;
            }
            self.move_paddle_and_step(dt, target_x, hooks);
            self.sync_ball();
            return;
        }
        if self.state == STATE_LEVEL_CLEAR {
            self.state_timer -= dt;
            self.move_paddle_and_step(dt, target_x, hooks);
            self.sync_ball();
            if self.state_timer <= 0.0 {
                let next = self.level + 1;
                self.load_level(next, hooks);
            }
            return;
        }
        let launch = action && self.state == STATE_READY;
        self.dispatch_hook(hooks, "pre_physics", dt as f64, target_x as f64, if launch { 1.0 } else { 0.0 });
        self.move_paddle_and_step(dt, target_x, hooks);
        self.sync_ball();
        if self.state == STATE_READY {
            self.hold_ball();
            if launch { self.launch_ball(hooks); }
        } else if self.state == STATE_PLAYING {
            self.process_events(hooks);
            if self.state == STATE_PLAYING {
                self.regulate_ball(hooks);
                self.check_bounds(hooks);
                if self.state == STATE_PLAYING {
                    self.check_stagnation(dt);
                }
            }
        }
    }

    #[allow(unused_assignments)]
    fn move_paddle_and_step(&mut self, dt: f32, target_x: f32, hooks: &mut dyn HookBridge) {
        let mut target = clampf(target_x, -PADDLE_LIMIT, PADDLE_LIMIT);
        let mut vx = clampf((target - self.paddle_x) / dt, -self.paddle_max_speed(), self.paddle_max_speed());
        self.num[0] = target;
        self.num[1] = vx;
        self.num[2] = self.paddle_x;
        if self.dispatch_hook(hooks, "paddle", dt as f64, target as f64, vx as f64) {
            let req = self.num;
            if !req[0].is_nan() { target = clampf(target + req[0], -PADDLE_LIMIT, PADDLE_LIMIT); }
            if !req[1].is_nan() { vx = req[1]; }
        }
        if let Some(b) = self.body_mut(self.paddle_id) {
            b.set_velocity(Vec3::new(vx, 0.0, 0.0));
        }
        self.world.step(dt);
        if let Some(idx) = self.world.body_index(self.paddle_id) {
            self.paddle_x = self.world.bodies[idx].pos.x;
        }
        if self.paddle_x < -PADDLE_LIMIT || self.paddle_x > PADDLE_LIMIT {
            self.paddle_x = clampf(self.paddle_x, -PADDLE_LIMIT, PADDLE_LIMIT);
            let px = self.paddle_x;
            let pid = self.paddle_id;
            if let Some(b) = self.body_mut(pid) {
                b.set_position(Vec3::new(px, PADDLE_HALF_Y, PADDLE_Z));
                b.set_velocity(Vec3::ZERO);
            }
        }
    }

    fn hold_ball(&mut self) {
        let (px, bid, br) = (self.paddle_x, self.ball_id, self.ball_radius);
        if let Some(b) = self.body_mut(bid) {
            b.set_position(Vec3::new(px, br, PADDLE_Z - 0.5));
            b.set_velocity(Vec3::ZERO);
            b.set_angular_velocity(Vec3::ZERO);
        }
        self.sync_ball();
    }

    fn sync_ball(&mut self) {
        if let Some(idx) = self.world.body_index(self.ball_id) {
            let b = &self.world.bodies[idx];
            self.ball_pos = [b.pos.x, b.pos.y, b.pos.z];
            self.ball_rot = [b.rot.w, b.rot.x, b.rot.y, b.rot.z];
        }
    }

    #[allow(unused_assignments)]
    fn launch_ball(&mut self, hooks: &mut dyn HookBridge) {
        let mut speed = (8.0 + 0.65 * (self.level - 1) as f32).min(13.0);
        self.target_speed = speed;
        self.paddle_sign = -self.paddle_sign;
        let mut vx = self.paddle_sign as f32 * (1.0 + self.rng.next_float() * 1.6);
        let mut vz = -((speed * speed - vx * vx).max(1.0)).sqrt();
        if self.dispatch_hook(hooks, "launch", speed as f64, vx as f64, vz as f64) {
            let req = self.num;
            let ns = if req[0].is_nan() { speed } else { req[0].max(0.5) };
            let ov_v = !req[1].is_nan();
            let ov_z = !req[2].is_nan();
            if ov_v { vx = req[1]; }
            if ov_z { vz = req[2]; }
            if !ov_v && !ov_z && (ns - speed).abs() > 0.0 {
                let cm = (vx * vx + vz * vz).sqrt();
                if cm > 1e-4 {
                    vx = vx * ns / cm;
                    vz = vz * ns / cm;
                }
            }
            speed = ns;
            self.target_speed = ns;
        }
        if self.dispatch_hook(hooks, "launch_pos", 0.0, 0.0, 0.0) {
            let req = self.num;
            if !req[0].is_nan() && !req[1].is_nan() && !req[2].is_nan() {
                if let Some(b) = self.body_mut(self.ball_id) {
                    b.set_position(Vec3::new(req[0], req[1], req[2]));
                }
            }
        } else {
            let (px, bid, br) = (self.paddle_x, self.ball_id, self.ball_radius);
            if let Some(b) = self.body_mut(bid) {
                b.set_position(Vec3::new(px, br, PADDLE_Z - 0.5));
            }
        }
        let br = self.ball_radius;
        if let Some(b) = self.body_mut(self.ball_id) {
            b.set_velocity(Vec3::new(vx, 0.0, vz));
            b.set_angular_velocity(Vec3::new(-vz / br, 0.0, vx / br));
        }
        self.launch_count += 1;
        self.state = STATE_PLAYING;
        self.sync_ball();
        self.stagnation_time = 0.0;
        self.last_ball_pos = self.ball_pos;
    }

    fn process_events(&mut self, hooks: &mut dyn HookBridge) {
        let n = self.world.event_count();
        for i in 0..n {
            let c = match self.world.event(i) { Some(c) => c, None => continue };
            let other = if c.body_a == self.ball_id { c.body_b } else if c.body_b == self.ball_id { c.body_a } else { 0 };
            if other == 0 { continue; }
            let idx_opt = self.bricks.iter().position(|b| b.alive && b.body_id == other);
            if idx_opt.is_none() { continue; }
            let idx = idx_opt.unwrap();
            let mut mult = 1i32;
            let (col, row, hp) = (self.bricks[idx].col, self.bricks[idx].row, self.bricks[idx].hp);
            if self.dispatch_hook(hooks, "brick_hit", col as f64, row as f64, hp as f64) {
                mult = (self.num[0] as f32).round() as i32;
                if mult < 1 { mult = 1; }
            }
            self.hit_brick(idx, mult, hooks);
            if self.state != STATE_PLAYING { break; }
        }
    }

    pub fn hit_brick(&mut self, idx: usize, mult: i32, hooks: &mut dyn HookBridge) {
        self.bricks[idx].hp -= 1;
        let mut gained = 10 * mult;
        let broken = self.bricks[idx].hp <= 0;
        let (col, row, max_hp, bx, by, bz) = {
            let br = &self.bricks[idx];
            (br.col, br.row, br.max_hp, br.x, br.y, br.z)
        };
        if broken {
            self.bricks[idx].alive = false;
            self.world.remove_body(self.bricks[idx].body_id);
            self.bricks.remove(idx);
            self.remaining -= 1;
            gained += 40 * max_hp * mult;
        }
        self.score += gained;
        self.add_score_popup(bx, by + 0.55, bz, gained, broken);
        if broken {
            self.dispatch_hook(hooks, "brick_broken", col as f64, row as f64, max_hp as f64);
            if self.remaining <= 0 {
                self.state = STATE_LEVEL_CLEAR;
                self.state_timer = 1.4;
            }
        }
    }

    fn add_score_popup(&mut self, x: f32, y: f32, z: f32, amount: i32, crit: bool) {
        self.popup_seq += 1;
        let seq = self.popup_seq;
        self.score_popups.push(ScorePopup {
            id: seq,
            x: x + ((seq % 5) - 2) as f32 * 0.045,
            y, z, amount, crit, age: 0.0,
            life: if crit { 1.05 } else { 0.9 },
        });
    }

    fn regulate_ball(&mut self, hooks: &mut dyn HookBridge) {
        let (mut vx, mut vy, mut vz) = match self.world.body_index(self.ball_id) {
            Some(i) => {
                let v = self.world.bodies[i].vel;
                (v.x, v.y, v.z)
            }
            None => return,
        };
        let cur = (vx * vx + vy * vy + vz * vz).sqrt();
        let s = self.target_speed;
        // 球被墙角/挡板夹住或速度归零时不再直接放弃，主动恢复到可继续游玩的轨道
        if !cur.is_finite() || cur < 0.25 * s {
            self.rescue_ball();
            return;
        }
        if self.dispatch_hook(hooks, "ball", vx as f64, vy as f64, vz as f64) {
            let req = self.num;
            if !req[0].is_nan() && !req[1].is_nan() && !req[2].is_nan() {
                if let Some(b) = self.body_mut(self.ball_id) {
                    b.set_velocity(Vec3::new(req[0], req[1], req[2]));
                }
            }
            return;
        }
        let k = s / cur;
        vx *= k; vy *= k; vz *= k;
        let min_vz = 0.32 * s;
        let min_vx = 0.16 * s;
        if vz.abs() < min_vz {
            let sgn = if vz.abs() > 0.02 * s { if vz >= 0.0 { 1.0 } else { -1.0 } }
                      else if self.ball_pos[2] > -5.2 { -1.0 } else { 1.0 };
            vz = sgn * min_vz;
        }
        if vx.abs() < min_vx {
            let sgn = if vx.abs() > 0.02 * s { if vx >= 0.0 { 1.0 } else { -1.0 } }
                      else if self.ball_pos[0] > 0.0 { -1.0 } else { 1.0 };
            vx = sgn * min_vx;
        }
        let mut max_vy2 = s * s - vx * vx - vz * vz;
        if max_vy2 < 0.0 { max_vy2 = 0.0; }
        if vy * vy > max_vy2 {
            let max_vy = max_vy2.sqrt();
            vy = if vy >= 0.0 { max_vy } else { -max_vy };
        }
        if let Some(b) = self.body_mut(self.ball_id) {
            b.set_velocity(Vec3::new(vx, vy, vz));
        }
    }

    /// 检测球长时间贴墙/贴挡板停滞或被夹住，连续位移显著低于预期时触发救援。
    fn check_stagnation(&mut self, dt: f32) {
        let p = self.ball_pos;
        if !p[0].is_finite() || !p[1].is_finite() || !p[2].is_finite() {
            self.rescue_ball();
            return;
        }
        let dx = p[0] - self.last_ball_pos[0];
        let dy = p[1] - self.last_ball_pos[1];
        let dz = p[2] - self.last_ball_pos[2];
        let moved = (dx * dx + dy * dy + dz * dz).sqrt();
        self.last_ball_pos = p;
        let expected = self.target_speed * dt;
        if moved < expected * 0.22 {
            self.stagnation_time += dt;
        } else {
            self.stagnation_time = (self.stagnation_time - dt * 2.0).max(0.0);
        }
        if self.stagnation_time > 0.32 {
            self.rescue_ball();
        }
    }

    /// 将球从角落/低速夹缝中释放到安全区域并重新朝砖块场发射，不消耗生命。
    fn rescue_ball(&mut self) {
        let s = self.target_speed.max(8.0);
        let x = clampf(self.ball_pos[0] * 0.55, -2.6, 2.6);
        let z = clampf(self.ball_pos[2].min(-1.85), -9.6, -1.85);
        let y = self.ball_radius + 0.02;
        let bias = if x >= 0.0 { -1.0 } else { 1.0 };
        let vx = bias * (0.18 + 0.12 * ((self.rescue_count % 5) as f32 / 4.0)) * s;
        let vz = -((s * s - vx * vx).max(1.0)).sqrt();
        let br = self.ball_radius;
        if let Some(b) = self.body_mut(self.ball_id) {
            b.set_position(Vec3::new(x, y, z));
            b.set_velocity(Vec3::new(vx, 0.0, vz));
            b.set_angular_velocity(Vec3::new(-vz / br, 0.0, vx / br));
        }
        self.stagnation_time = 0.0;
        self.rescue_count += 1;
        self.sync_ball();
    }

    fn check_bounds(&mut self, hooks: &mut dyn HookBridge) {
        let x = self.ball_pos[0];
        let y = self.ball_pos[1];
        let z = self.ball_pos[2];
        let bad = x.is_nan() || y.is_nan() || z.is_nan() || x.is_infinite() || y.is_infinite() || z.is_infinite();
        if bad || z > 0.9 || x.abs() > 5.2 || y < -0.5 {
            self.lives -= 1;
            self.ball_lost_count += 1;
            self.dispatch_hook(hooks, "ball_lost", self.lives as f64, self.state as f64, 0.0);
            if self.lives <= 0 {
                self.state = STATE_GAME_OVER;
            } else {
                self.state = STATE_READY;
                self.hold_ball();
            }
        }
    }

    pub fn hud_text(&mut self, hooks: &mut dyn HookBridge) -> String {
        self.hud_left.clear();
        if self.dispatch_hook(hooks, "hud", 0.0, 0.0, 0.0) {
            if let Some(lt) = self.text_of(hooks, "leftText") { self.hud_left = lt; }
            if let Some(s) = self.text_of(hooks, "text") { return s; }
        }
        let lv = if self.lives > 0 { self.lives } else { 0 };
        if self.language == 1 {
            format!("SCORE {:05}     LEVEL {:02} ∞     LIVES {}", self.score, self.level, lv)
        } else {
            format!("分数 {:05}     关卡 {:02} ∞     生命 {}", self.score, self.level, lv)
        }
    }

    pub fn status_text(&mut self, hooks: &mut dyn HookBridge) -> String {
        if self.dispatch_hook(hooks, "status", self.state as f64, self.level as f64, self.score as f64) {
            if let Some(s) = self.text_of(hooks, "text") { return s; }
        }
        let en = self.language == 1;
        if self.state == STATE_READY {
            return if en { "DRAG TO MOVE  ·  TAP TO LAUNCH".to_string() } else { "拖动移动挡板  ·  点击发球".to_string() };
        }
        if self.state == STATE_LEVEL_CLEAR {
            let next_name = level_gen::pattern_name(level_gen::archetype_for_level(self.level + 1), en);
            return if en {
                format!("LEVEL {} CLEARED  ·  NEXT: {}", self.level, next_name)
            } else {
                format!("第 {} 关通过  ·  下一关：{}", self.level, next_name)
            };
        }
        if self.state == STATE_GAME_OVER {
            return if en {
                format!("GAME OVER  ·  SCORE {}\nTAP TO RESTART", self.score)
            } else {
                format!("游戏结束  ·  得分 {}\n点击重新开始", self.score)
            };
        }
        String::new()
    }
}
