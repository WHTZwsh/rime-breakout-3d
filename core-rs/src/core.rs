use rime::{BodyKind, Quat, Shape, Vec3, World};
use crate::hooks::{HookBridge, HookCtx};
use crate::level_gen;
use crate::rng::JavaRng;
use crate::types::*;

/// 球的物理形状最大半高（沿局部 Y），用于持球 / 救援时的安全离地高度。
fn shape_half_y(s: &Shape) -> f32 {
    match *s {
        Shape::Sphere { radius } => radius.abs(),
        Shape::Box { half } => half.y.abs(),
        Shape::Capsule { radius, half_height } => radius.abs() + half_height.abs(),
        Shape::Cylinder { half_height, .. } => half_height.abs(),
        Shape::ConvexHull { half, .. } | Shape::Compound { half, .. } | Shape::TriangleMesh { half, .. } => half.y.abs(),
    }
}

fn hull_from_points(world: &mut World, pts: &[Vec3]) -> Shape {
    let (mut hx, mut hy, mut hz) = (0.0f32, 0.0f32, 0.0f32);
    for p in pts {
        hx = hx.max(p.x.abs());
        hy = hy.max(p.y.abs());
        hz = hz.max(p.z.abs());
    }
    let id = world.add_hull_asset(pts);
    Shape::ConvexHull { id, half: Vec3::new(hx, hy, hz) }
}

/// 按渲染网格的同一几何尺寸构造球的真实物理形状（1.0 引擎完整形状族）：
/// 0 球 / 1 立方体（Box）/ 2 八面体（凸包）/ 3 圆环（复合球环）/ 4 圆柱 / 5 圆锥（凸包）/
/// 6 胶囊 / 7 星形（凸包）/ 8 二十面体（凸包）/ 9 钻石（凸包）。
/// 渲染网格外接半径 0.5，绘制时按 2r 缩放，因此网格坐标 × 2r 即物理尺寸。
pub fn make_ball_shape(world: &mut World, kind: i32, r: f32) -> Shape {
    let r = clampf(r, BALL_RADIUS_MIN, BALL_RADIUS_MAX);
    match kind {
        1 => Shape::Box { half: Vec3::splat(r) },
        2 => {
            let pts = [
                Vec3::new(r, 0.0, 0.0), Vec3::new(-r, 0.0, 0.0),
                Vec3::new(0.0, r, 0.0), Vec3::new(0.0, -r, 0.0),
                Vec3::new(0.0, 0.0, r), Vec3::new(0.0, 0.0, -r),
            ];
            hull_from_points(world, &pts)
        }
        3 => {
            // 圆环：主半径 0.30 / 管半径 0.20（×2r → 0.6r / 0.4r），用 12 个球体组成复合环
            let mut parts: Vec<(Shape, Vec3, Quat)> = Vec::with_capacity(12);
            for i in 0..12 {
                let a = i as f32 / 12.0 * std::f32::consts::TAU;
                parts.push((
                    Shape::Sphere { radius: 0.4 * r },
                    Vec3::new(0.6 * r * a.cos(), 0.0, 0.6 * r * a.sin()),
                    Quat::IDENTITY,
                ));
            }
            let id = world.add_compound_asset(&parts);
            Shape::Compound { id, half: Vec3::new(r, 0.4 * r, r) }
        }
        4 => Shape::Cylinder { radius: 0.7 * r, half_height: 0.71 * r },
        5 => {
            // 圆锥：底半径 0.40 / 顶点 y=+0.5 / 底面 y=-0.30（×2r）
            let mut pts = vec![Vec3::new(0.0, r, 0.0)];
            for i in 0..8 {
                let a = i as f32 / 8.0 * std::f32::consts::TAU;
                pts.push(Vec3::new(0.8 * r * a.cos(), -0.6 * r, 0.8 * r * a.sin()));
            }
            hull_from_points(world, &pts)
        }
        6 => Shape::Capsule { radius: 0.64 * r, half_height: 0.36 * r },
        7 => {
            // 星形八面体：基座 ±0.30（×2r = ±0.6r），8 个面外法向尖刺长 0.5（×2r = r）
            let base = [
                Vec3::new(0.6 * r, 0.0, 0.0), Vec3::new(-0.6 * r, 0.0, 0.0),
                Vec3::new(0.0, 0.6 * r, 0.0), Vec3::new(0.0, -0.6 * r, 0.0),
                Vec3::new(0.0, 0.0, 0.6 * r), Vec3::new(0.0, 0.0, -0.6 * r),
            ];
            let faces: [[usize; 3]; 8] = [
                [0, 2, 4], [2, 1, 4], [1, 3, 4], [3, 0, 4],
                [2, 0, 5], [1, 2, 5], [3, 1, 5], [0, 3, 5],
            ];
            let mut pts: Vec<Vec3> = base.to_vec();
            for f in faces {
                let sum = base[f[0]] + base[f[1]] + base[f[2]];
                let len = sum.len();
                if len > 1e-6 {
                    pts.push(sum * (r / len));
                }
            }
            hull_from_points(world, &pts)
        }
        8 => {
            let phi = (1.0f32 + 5.0f32.sqrt()) * 0.5;
            let s = 0.5 / (1.0 + phi * phi).sqrt();
            let k = 2.0 * r * s;
            let raw = [
                (-1.0f32, phi, 0.0f32), (1.0, phi, 0.0), (-1.0, -phi, 0.0), (1.0, -phi, 0.0),
                (0.0, -1.0, phi), (0.0, 1.0, phi), (0.0, -1.0, -phi), (0.0, 1.0, -phi),
                (phi, 0.0, -1.0), (phi, 0.0, 1.0), (-phi, 0.0, -1.0), (-phi, 0.0, 1.0),
            ];
            let pts: Vec<Vec3> = raw.iter().map(|(x, y, z)| Vec3::new(x * k, y * k, z * k)).collect();
            hull_from_points(world, &pts)
        }
        9 => {
            // 钻石（双锥）：腰环半径 0.38（×2r = 0.76r）、顶点 y=±0.5（×2r = ±r）
            let mut pts = vec![Vec3::new(0.0, r, 0.0), Vec3::new(0.0, -r, 0.0)];
            for i in 0..8 {
                let a = i as f32 / 8.0 * std::f32::consts::TAU;
                pts.push(Vec3::new(0.76 * r * a.cos(), 0.0, 0.76 * r * a.sin()));
            }
            hull_from_points(world, &pts)
        }
        _ => Shape::Sphere { radius: r },
    }
}

/// 桌面静态三角网格地面（与旧盒地面等价的顶面矩形；CCW 朝上为正面）。
fn build_floor(world: &mut World, mesh_floor: bool) -> u32 {
    let floor = if mesh_floor {
        let verts: [f32; 18] = [
            -4.6, 0.0, -14.7, 4.6, 0.0, 3.7, 4.6, 0.0, -14.7,
            -4.6, 0.0, -14.7, -4.6, 0.0, 3.7, 4.6, 0.0, 3.7,
        ];
        let idx: [u32; 6] = [0, 1, 2, 3, 4, 5];
        let mid = world.add_mesh_asset(&verts, &idx);
        world.add_mesh(mid, Vec3::ZERO, Quat::IDENTITY, BodyKind::Static)
    } else {
        world.add_box(Vec3::new(4.6, 0.5, 9.2), 1000.0, Vec3::new(0.0, -0.5, -5.5), Quat::IDENTITY, BodyKind::Static)
    };
    if let Some(i) = world.body_index(floor) {
        world.bodies[i].friction = 0.01;
        world.bodies[i].restitution = 0.0;
    }
    floor
}

#[derive(Clone)]
struct Checkpoint {
    world: Vec<u8>,
    bricks: Vec<Brick>,
    score_popups: Vec<ScorePopup>,
    state: i32,
    score: i32,
    lives: i32,
    level: i32,
    pattern_id: i32,
    paddle_x: f32,
    paddle_half_x: f32,
    ball_pos: [f32; 3],
    ball_rot: [f32; 4],
    ball_radius: f32,
    ball_half_y: f32,
    time: f64,
    ball_lost_count: i32,
    remaining: i32,
    total_bricks: i32,
    num: [f32; 3],
    state_timer: f32,
    launch_count: i32,
    paddle_sign: i32,
    target_speed: f32,
    popup_seq: i32,
    rng: JavaRng,
    stagnation_time: f32,
    last_ball_pos: [f32; 3],
    rescue_count: i32,
    paddle_id: u32,
    ball_id: u32,
    floor_id: u32,
}

pub struct GameCore {
    pub world: Box<World>,
    pub state: i32,
    pub score: i32,
    pub lives: i32,
    pub level: i32,
    pub pattern_id: i32,
    pub paddle_x: f32,
    pub paddle_half_x: f32,
    pub ball_pos: [f32; 3],
    pub ball_rot: [f32; 4],
    pub ball_radius: f32,
    pub ball_shape: i32,
    pub ball_half_y: f32,
    pub parallel_enabled: bool,
    pub ball_ccd: bool,
    pub mesh_floor: bool,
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
    floor_id: u32,
    checkpoint: Option<Checkpoint>,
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
            paddle_half_x: PADDLE_HALF_X,
            ball_pos: [0.0, BALL_RADIUS, PADDLE_Z - 0.55],
            ball_rot: [1.0, 0.0, 0.0, 0.0],
            ball_radius: BALL_RADIUS,
            ball_shape: BALL_SHAPE_SPHERE,
            ball_half_y: BALL_RADIUS,
            parallel_enabled: false,
            ball_ccd: false,
            mesh_floor: false,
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
            floor_id: 0,
            checkpoint: None,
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
        self.rebuild_ball_shape();
        if self.state == STATE_READY {
            self.hold_ball();
        } else {
            self.sync_ball();
        }
    }

    /** 运行时切换球体物理形状（0–9，与渲染形状一一对应）；保留当前进度与速度。 */
    pub fn set_ball_shape(&mut self, shape: i32) {
        let shape = shape.max(0).min(BALL_SHAPES - 1);
        if shape == self.ball_shape { return; }
        self.ball_shape = shape;
        self.rebuild_ball_shape();
        if self.state == STATE_READY {
            self.hold_ball();
        } else {
            self.sync_ball();
        }
    }

    /** 引擎 1.0：按当前 `ball_shape` 与 `ball_radius` 重建球的真实物理形状 / 质量 / 惯量 / AABB。 */
    fn rebuild_ball_shape(&mut self) {
        let shape = make_ball_shape(&mut self.world, self.ball_shape, self.ball_radius);
        let half_y = shape_half_y(&shape);
        let mass = (1000.0f32 * shape.volume()).max(1e-4);
        let inertia = shape.inertia_diag(mass);
        self.ball_half_y = half_y;
        if let Some(i) = self.world.body_index(self.ball_id) {
            let b = &mut self.world.bodies[i];
            b.shape = shape;
            b.mass = mass;
            b.inv_mass = 1.0 / mass;
            b.inv_inertia_local = Vec3::new(
                1.0 / inertia.x.max(1e-12),
                1.0 / inertia.y.max(1e-12),
                1.0 / inertia.z.max(1e-12),
            );
            b.ccd_enabled = self.ball_ccd && matches!(b.shape, Shape::Sphere { .. });
            b.gravity_scale = 0.0;
            b.angular_damping = 0.0;
            b.ang_vel = Vec3::ZERO;
            b.rot = Quat::IDENTITY;
            b.update_inertia();
            b.pos.y = half_y;
            b.vel.y = 0.0;
            b.sleeping = false;
            b.sleep_time = 0.0;
            b.update_aabb();
        }
    }

    pub fn set_paddle_half_x(&mut self, half_x: f32) {
        if !half_x.is_finite() { return; }
        let hx = clampf(half_x, PADDLE_HALF_X_MIN, PADDLE_HALF_X_MAX);
        if (hx - self.paddle_half_x).abs() < 1e-4 { return; }
        self.paddle_half_x = hx;
        if let Some(i) = self.world.body_index(self.paddle_id) {
            let b = &mut self.world.bodies[i];
            b.shape = Shape::Box { half: Vec3::new(hx, PADDLE_HALF_Y, PADDLE_HALF_Z) };
            b.update_inertia();
            b.update_aabb();
        }
        let lim = self.paddle_limit();
        if self.paddle_x < -lim || self.paddle_x > lim {
            self.paddle_x = clampf(self.paddle_x, -lim, lim);
            let px = self.paddle_x;
            let pid = self.paddle_id;
            if let Some(b) = self.body_mut(pid) {
                b.set_position(Vec3::new(px, PADDLE_HALF_Y, PADDLE_Z));
                b.set_velocity(Vec3::ZERO);
            }
            if self.state == STATE_READY { self.hold_ball(); }
        }
    }

    pub fn paddle_limit(&self) -> f32 {
        paddle_limit_for(self.paddle_half_x)
    }

    /// 引擎 1.0：接触岛屿并行求解开关（场景流形 ≥ 512 才触发；与串行逐位一致）。
    pub fn set_parallel(&mut self, enabled: bool) {
        self.parallel_enabled = enabled;
        self.world.parallel_enabled = enabled;
        self.world.parallel_threads = 0;
    }

    /// 引擎 1.1.0：球体 CCD 开关（扫掠源为球体，目标端支持全部形状族）。
    pub fn set_ball_ccd(&mut self, enabled: bool) {
        self.ball_ccd = enabled;
        if let Some(i) = self.world.body_index(self.ball_id) {
            let b = &mut self.world.bodies[i];
            b.ccd_enabled = enabled && matches!(b.shape, Shape::Sphere { .. });
        }
    }

    /// 引擎 1.0：地面在「静态三角网格（BVH）」与「盒体」之间运行时切换，保留关卡进度。
    pub fn set_mesh_floor(&mut self, enabled: bool) {
        if self.mesh_floor == enabled { return; }
        self.mesh_floor = enabled;
        let old = self.floor_id;
        if old != 0 {
            self.world.remove_body(old);
        }
        self.floor_id = build_floor(&mut self.world, enabled);
    }

    /// 引擎 1.0 快照：保存完整检查点（世界快照含形状资产 + 玩法状态）。发球与过关时自动保存。
    pub fn save_checkpoint(&mut self) {
        self.checkpoint = Some(Checkpoint {
            world: self.world.snapshot(),
            bricks: self.bricks.clone(),
            score_popups: self.score_popups.clone(),
            state: self.state,
            score: self.score,
            lives: self.lives,
            level: self.level,
            pattern_id: self.pattern_id,
            paddle_x: self.paddle_x,
            paddle_half_x: self.paddle_half_x,
            ball_pos: self.ball_pos,
            ball_rot: self.ball_rot,
            ball_radius: self.ball_radius,
            ball_half_y: self.ball_half_y,
            time: self.time,
            ball_lost_count: self.ball_lost_count,
            remaining: self.remaining,
            total_bricks: self.total_bricks,
            num: self.num,
            state_timer: self.state_timer,
            launch_count: self.launch_count,
            paddle_sign: self.paddle_sign,
            target_speed: self.target_speed,
            popup_seq: self.popup_seq,
            rng: self.rng,
            stagnation_time: self.stagnation_time,
            last_ball_pos: self.last_ball_pos,
            rescue_count: self.rescue_count,
            paddle_id: self.paddle_id,
            ball_id: self.ball_id,
            floor_id: self.floor_id,
        });
    }

    pub fn save_checkpoint_now_for_test(&mut self) -> bool {
        self.save_checkpoint();
        self.checkpoint.is_some()
    }

    /// 引擎 1.0 快照：恢复最近一次检查点（含球体资产 / 网格 BVH / 复合部件与全部玩法状态）。
    pub fn restore_checkpoint(&mut self) -> bool {
        let cp = match self.checkpoint.take() {
            Some(c) => c,
            None => return false,
        };
        let mut w = World::new();
        if !w.restore(&cp.world) {
            self.checkpoint = Some(cp);
            return false;
        }
        if self.parallel_enabled {
            w.parallel_enabled = true;
            w.parallel_threads = 0;
        }
        *self.world = w;
        self.bricks = cp.bricks.clone();
        self.score_popups = cp.score_popups.clone();
        self.state = cp.state;
        self.score = cp.score;
        self.lives = cp.lives;
        self.level = cp.level;
        self.pattern_id = cp.pattern_id;
        self.paddle_x = cp.paddle_x;
        self.paddle_half_x = cp.paddle_half_x;
        self.ball_pos = cp.ball_pos;
        self.ball_rot = cp.ball_rot;
        self.ball_radius = cp.ball_radius;
        self.ball_half_y = cp.ball_half_y;
        self.time = cp.time;
        self.ball_lost_count = cp.ball_lost_count;
        self.remaining = cp.remaining;
        self.total_bricks = cp.total_bricks;
        self.num = cp.num;
        self.state_timer = cp.state_timer;
        self.launch_count = cp.launch_count;
        self.paddle_sign = cp.paddle_sign;
        self.target_speed = cp.target_speed;
        self.popup_seq = cp.popup_seq;
        self.rng = cp.rng;
        self.stagnation_time = cp.stagnation_time;
        self.last_ball_pos = cp.last_ball_pos;
        self.rescue_count = cp.rescue_count;
        self.paddle_id = cp.paddle_id;
        self.ball_id = cp.ball_id;
        self.floor_id = cp.floor_id;
        self.checkpoint = Some(cp);
        self.sync_ball();
        true
    }

    /// 引擎 1.0 原点重定位：整体平移物理世界与玩法坐标（用于大世界保持精度）。
    pub fn rebase_world(&mut self, origin: Vec3) {
        if !(origin.x.is_finite() && origin.y.is_finite() && origin.z.is_finite()) { return; }
        if origin.x == 0.0 && origin.y == 0.0 && origin.z == 0.0 { return; }
        self.world.rebase(origin);
        let o = origin;
        self.ball_pos[0] -= o.x;
        self.ball_pos[1] -= o.y;
        self.ball_pos[2] -= o.z;
        self.last_ball_pos[0] -= o.x;
        self.last_ball_pos[1] -= o.y;
        self.last_ball_pos[2] -= o.z;
        self.paddle_x -= o.x;
        for b in &mut self.bricks {
            b.x -= o.x;
            b.y -= o.y;
            b.z -= o.z;
        }
        for p in &mut self.score_popups {
            p.x -= o.x;
            p.y -= o.y;
            p.z -= o.z;
        }
        self.sync_ball();
    }

    /// 引擎 1.0 调试线框：返回扁平线段列表（每 6 个 f32 一条），用于渲染层叠加显示。
    pub fn debug_lines(&self, out: &mut [f32]) -> usize {
        let mut v: Vec<f32> = Vec::new();
        self.world.debug_lines(&mut v);
        let n = v.len().min(out.len());
        out[..n].copy_from_slice(&v[..n]);
        n
    }

    pub fn paddle_max_speed(&self) -> f32 {
        14.0 + 14.0 * self.sensitivity
    }

    pub fn map_touch(&self, fraction: f32) -> f32 {
        let lim = self.paddle_limit();
        clampf((fraction * 2.0 - 1.0) * TOUCH_WORLD_HALF * self.sensitivity, -lim, lim)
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

        w.parallel_enabled = self.parallel_enabled;
        w.parallel_threads = 0;
        let floor = build_floor(&mut w, self.mesh_floor);

        // 物理围墙加高（渲染不变）：非球体形状被砖块棱角弹起时也不会越墙飞出场地
        let wall_l = w.add_box(Vec3::new(0.25, 4.0, 7.0), 1000.0, Vec3::new(-4.25, 4.0, -4.9), Quat::IDENTITY, BodyKind::Static);
        let wall_r = w.add_box(Vec3::new(0.25, 4.0, 7.0), 1000.0, Vec3::new(4.25, 4.0, -4.9), Quat::IDENTITY, BodyKind::Static);
        let wall_b = w.add_box(Vec3::new(4.5, 4.0, 0.25), 1000.0, Vec3::new(0.0, 4.0, -11.15), Quat::IDENTITY, BodyKind::Static);
        for id in [wall_l, wall_r, wall_b] {
            if let Some(i) = w.body_index(id) {
                w.bodies[i].friction = 0.1;
                w.bodies[i].restitution = 1.0;
            }
        }

        let paddle = w.add_box(
            Vec3::new(self.paddle_half_x, PADDLE_HALF_Y, PADDLE_HALF_Z),
            1000.0, Vec3::new(0.0, PADDLE_HALF_Y, PADDLE_Z), Quat::IDENTITY, BodyKind::Kinematic,
        );
        if let Some(i) = w.body_index(paddle) {
            w.bodies[i].restitution = 1.0;
            w.bodies[i].friction = 0.7;
        }

        let ball_shape = make_ball_shape(&mut w, self.ball_shape, self.ball_radius);
        let ball_half_y = shape_half_y(&ball_shape);
        let ball = w.add_body(
            ball_shape, 1000.0,
            Vec3::new(0.0, ball_half_y, PADDLE_Z - 0.55), Quat::IDENTITY, BodyKind::Dynamic,
        );
        if let Some(i) = w.body_index(ball) {
            let b = &mut w.bodies[i];
            b.restitution = 0.05;
            b.friction = 0.03;
            b.linear_damping = 0.0;
            b.angular_damping = 0.0;
            b.gravity_scale = 0.0;
            b.rot = Quat::IDENTITY;
            b.ang_vel = Vec3::ZERO;
            b.ccd_enabled = self.ball_ccd && matches!(b.shape, Shape::Sphere { .. });
        }

        self.world = w;
        self.paddle_id = paddle;
        self.ball_id = ball;
        self.floor_id = floor;
        self.ball_half_y = ball_half_y;
        self.level = real_lv;
        self.pattern_id = level_gen::archetype_for_level(real_lv);
        let n = level_gen::build(&mut self.world, real_lv, &mut self.bricks);
        self.remaining = n as i32;
        self.total_bricks = n as i32;
        self.dispatch_hook(hooks, "level_ready", real_lv as f64, 0.0, 0.0);
        self.sync_ball();
        self.stagnation_time = 0.0;
        self.last_ball_pos = self.ball_pos;
        self.save_checkpoint();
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
                self.regulate_ball(dt, hooks);
                self.check_bounds(hooks);
                if self.state == STATE_PLAYING {
                    self.check_stagnation(dt);
                }
            }
        }
    }

    #[allow(unused_assignments)]
    fn move_paddle_and_step(&mut self, dt: f32, target_x: f32, hooks: &mut dyn HookBridge) {
        let lim = self.paddle_limit();
        let mut target = clampf(target_x, -lim, lim);
        let mut vx = clampf((target - self.paddle_x) / dt, -self.paddle_max_speed(), self.paddle_max_speed());
        self.num[0] = target;
        self.num[1] = vx;
        self.num[2] = self.paddle_x;
        if self.dispatch_hook(hooks, "paddle", dt as f64, target as f64, vx as f64) {
            let req = self.num;
            if !req[0].is_nan() { target = clampf(target + req[0], -lim, lim); }
            if !req[1].is_nan() { vx = req[1]; }
        }
        if let Some(b) = self.body_mut(self.paddle_id) {
            b.set_velocity(Vec3::new(vx, 0.0, 0.0));
        }
        self.world.step(dt);
        self.lock_ball_pose(dt);
        if let Some(idx) = self.world.body_index(self.paddle_id) {
            self.paddle_x = self.world.bodies[idx].pos.x;
        }
        if self.paddle_x < -lim || self.paddle_x > lim {
            self.paddle_x = clampf(self.paddle_x, -lim, lim);
            let px = self.paddle_x;
            let pid = self.paddle_id;
            if let Some(b) = self.body_mut(pid) {
                b.set_position(Vec3::new(px, PADDLE_HALF_Y, PADDLE_Z));
                b.set_velocity(Vec3::ZERO);
            }
        }
    }

    fn lock_ball_pose(&mut self, dt: f32) {
        let by = self.ball_half_y;
        let r = self.ball_radius.max(1e-3);
        let mut spin = None;
        if let Some(idx) = self.world.body_index(self.ball_id) {
            let b = &mut self.world.bodies[idx];
            b.pos.y = by;
            b.vel.y = 0.0;
            b.ang_vel = Vec3::ZERO;
            b.rot = Quat::IDENTITY;
            b.force.y = 0.0;
            b.torque = Vec3::ZERO;
            b.gravity_scale = 0.0;
            b.update_inertia();
            b.update_aabb();
            if b.vel.x != 0.0 || b.vel.z != 0.0 {
                spin = Some((b.vel.z / r, -b.vel.x / r));
            }
        }
        if let Some((wx, wz)) = spin {
            self.advance_ball_spin(wx, 0.0, wz, dt);
        }
    }

    fn advance_ball_spin(&mut self, wx: f32, wy: f32, wz: f32, dt: f32) {
        if !(wx.is_finite() && wy.is_finite() && wz.is_finite()) || dt <= 0.0 {
            return;
        }
        if wx * wx + wy * wy + wz * wz < 1e-8 {
            return;
        }
        let q = self.ball_rot;
        let (qw, qx, qy, qz) = (q[0], q[1], q[2], q[3]);
        let h = 0.5 * dt;
        let nw = -wx * qx - wy * qy - wz * qz;
        let nx = wx * qw + wy * qz - wz * qy;
        let ny = wy * qw + wz * qx - wx * qz;
        let nz = wz * qw + wx * qy - wy * qx;
        let mut rw = qw + nw * h;
        let mut rx = qx + nx * h;
        let mut ry = qy + ny * h;
        let mut rz = qz + nz * h;
        let len = (rw * rw + rx * rx + ry * ry + rz * rz).sqrt();
        if len > 1e-9 && len.is_finite() {
            rw /= len; rx /= len; ry /= len; rz /= len;
        } else {
            rw = 1.0; rx = 0.0; ry = 0.0; rz = 0.0;
        }
        self.ball_rot = [rw, rx, ry, rz];
    }

    fn hold_ball(&mut self) {
        let (px, bid, by) = (self.paddle_x, self.ball_id, self.ball_half_y);
        if let Some(b) = self.body_mut(bid) {
            b.set_position(Vec3::new(px, by, PADDLE_Z - 0.5));
            b.set_velocity(Vec3::ZERO);
            b.set_angular_velocity(Vec3::ZERO);
            b.rot = Quat::IDENTITY;
        }
        self.sync_ball();
    }

    fn sync_ball(&mut self) {
        if let Some(idx) = self.world.body_index(self.ball_id) {
            let b = &self.world.bodies[idx];
            self.ball_pos = [b.pos.x, b.pos.y, b.pos.z];
        }
    }

    #[allow(unused_assignments)]
    fn launch_ball(&mut self, hooks: &mut dyn HookBridge) {
        // 引擎 1.0 快照：发球前保存检查点（含球体形状资产 / 网格 BVH），可供回退到本次发球前
        self.save_checkpoint();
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
                let by = self.ball_half_y;
                if let Some(b) = self.body_mut(self.ball_id) {
                    b.set_position(Vec3::new(req[0], by, req[2]));
                }
            }
        } else {
            let (px, bid, by) = (self.paddle_x, self.ball_id, self.ball_half_y);
            if let Some(b) = self.body_mut(bid) {
                b.set_position(Vec3::new(px, by, PADDLE_Z - 0.5));
            }
        }
        if let Some(b) = self.body_mut(self.ball_id) {
            b.set_velocity(Vec3::new(vx, 0.0, vz));
            b.set_angular_velocity(Vec3::ZERO);
            b.rot = Quat::IDENTITY;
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

    fn regulate_ball(&mut self, dt: f32, hooks: &mut dyn HookBridge) {
        let (mut vx, mut vz) = match self.world.body_index(self.ball_id) {
            Some(i) => {
                let v = self.world.bodies[i].vel;
                (v.x, v.z)
            }
            None => return,
        };
        let cur = (vx * vx + vz * vz).sqrt();
        let s = self.target_speed;
        // 球被墙角/挡板夹住或速度归零时不再直接放弃，主动恢复到可继续游玩的轨道
        if !cur.is_finite() || cur < 0.25 * s {
            self.rescue_ball();
            return;
        }
        if self.dispatch_hook(hooks, "ball", vx as f64, 0.0, vz as f64) {
            let req = self.num;
            if !req[0].is_nan() && !req[1].is_nan() && !req[2].is_nan() {
                if let Some(b) = self.body_mut(self.ball_id) {
                    b.set_velocity(Vec3::new(req[0], 0.0, req[2]));
                }
            }
            return;
        }
        let ux = vx / cur;
        let uz = vz / cur;
        let ax = ux.abs();
        let az = uz.abs();
        let theta = ax.atan2(az);
        let lo = 0.16f32.asin();
        let hi = 0.32f32.acos();
        let target = if theta > hi { hi } else if theta < lo { lo } else { theta };
        let mut theta2 = theta;
        if (target - theta).abs() > 1e-6 {
            let rate = if az < 0.06 { 4.2 } else { 2.0 };
            let max_turn = rate * dt.clamp(0.0, 0.05);
            let delta = (target - theta).clamp(-max_turn, max_turn);
            theta2 = theta + delta;
        }
        if (theta2 - theta).abs() > 1e-7 {
            let sx = if ax > 1e-5 {
                if ux >= 0.0 { 1.0 } else { -1.0 }
            } else if self.ball_pos[0] > 0.0 { -1.0 } else { 1.0 };
            let sz = if az > 1e-5 {
                if uz >= 0.0 { 1.0 } else { -1.0 }
            } else if self.ball_pos[2] > -5.2 { -1.0 } else { 1.0 };
            vx = sx * theta2.sin() * s;
            vz = sz * theta2.cos() * s;
        } else {
            let k = s / cur;
            vx *= k;
            vz *= k;
        }
        if let Some(b) = self.body_mut(self.ball_id) {
            b.set_velocity(Vec3::new(vx, 0.0, vz));
            b.set_angular_velocity(Vec3::ZERO);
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
        if moved < expected * 0.16 {
            self.stagnation_time += dt;
        } else {
            self.stagnation_time = (self.stagnation_time - dt * 2.0).max(0.0);
        }
        if self.stagnation_time > 0.55 {
            self.rescue_ball();
        }
    }

    /// 将球从角落/低速夹缝中释放并重新朝砖块场发射，不改变球的位置，不消耗生命。
    fn rescue_ball(&mut self) {
        let s = self.target_speed.max(8.0);
        let x = clampf(self.ball_pos[0], -3.6, 3.6);
        let bias = if x >= 0.0 { -1.0 } else { 1.0 };
        let (cvx, cvz) = match self.world.body_index(self.ball_id) {
            Some(i) => {
                let v = self.world.bodies[i].vel;
                (v.x, v.z)
            }
            None => (0.0, 0.0),
        };
        let cur = (cvx * cvx + cvz * cvz).sqrt();
        let (vx, vz);
        if cur.is_finite() && cur > 0.55 * s {
            let mut rx = cvx / cur;
            let mut rz = cvz / cur;
            if rz * s >= 0.0 { rz = -rz.abs().max(0.32); }
            if rz > -0.32 { rz = -0.32; }
            if rx.abs() < 0.16 {
                rx = bias * 0.2;
            }
            let n = (rx * rx + rz * rz).sqrt().max(1e-4);
            rx /= n;
            rz /= n;
            if rx.abs() < 0.12 { rx = bias * 0.12; }
            let n2 = (rx * rx + rz * rz).sqrt().max(1e-4);
            vx = rx / n2 * s;
            vz = rz / n2 * s;
        } else {
            vx = bias * (0.18 + 0.12 * ((self.rescue_count % 5) as f32 / 4.0)) * s;
            vz = -((s * s - vx * vx).max(1.0)).sqrt();
        }
        let (bx, bz, y) = (self.ball_pos[0], self.ball_pos[2], self.ball_half_y);
        if let Some(b) = self.body_mut(self.ball_id) {
            b.set_position(Vec3::new(bx, y, bz));
            b.set_velocity(Vec3::new(vx, 0.0, vz));
            b.set_angular_velocity(Vec3::ZERO);
            b.rot = Quat::IDENTITY;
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

#[cfg(test)]
mod v67_ball_direction_tests {
    use super::*;
    use crate::hooks::NullHooks;

    fn set_vel(c: &mut GameCore, vx: f32, vz: f32) {
        if let Some(i) = c.world.body_index(c.ball_id()) {
            c.world.bodies[i].vel = Vec3::new(vx, 0.0, vz);
        }
    }

    fn vel(c: &GameCore) -> (f32, f32) {
        let i = c.world.body_index(c.ball_id()).unwrap();
        let v = c.world.bodies[i].vel;
        (v.x, v.z)
    }

    fn angle_between(a: (f32, f32), b: (f32, f32)) -> f32 {
        let na = (a.0 * a.0 + a.1 * a.1).sqrt();
        let nb = (b.0 * b.0 + b.1 * b.1).sqrt();
        let d = ((a.0 * b.0 + a.1 * b.1) / (na * nb)).clamp(-1.0, 1.0);
        d.acos()
    }

    #[test]
    fn regulate_turns_smoothly_without_direction_snap() {
        let mut c = GameCore::new();
        c.target_speed = 9.0;
        let mut hooks = NullHooks;
        set_vel(&mut c, 8.9, -1.0);
        let prev = vel(&c);
        c.regulate_ball(1.0 / 60.0, &mut hooks);
        let first = vel(&c);
        let step = angle_between(prev, first).to_degrees();
        assert!(step <= 2.1, "single frame turn too large: {:.2} deg", step);
        let mut last = first;
        for _ in 0..120 {
            c.regulate_ball(1.0 / 60.0, &mut hooks);
            let now = vel(&c);
            let d = angle_between(last, now).to_degrees();
            assert!(d <= 2.1, "turn jumped {:.2} deg in one frame", d);
            last = now;
        }
        let n = (last.0 * last.0 + last.1 * last.1).sqrt();
        assert!((last.1 / n).abs() >= 0.315, "flat ball was not guided: {}", last.1 / n);

        set_vel(&mut c, 0.5, -8.9);
        let mut last = vel(&c);
        for _ in 0..120 {
            c.regulate_ball(1.0 / 60.0, &mut hooks);
            let now = vel(&c);
            let d = angle_between(last, now).to_degrees();
            assert!(d <= 2.1, "vertical turn jumped {:.2} deg", d);
            last = now;
        }
        let n = (last.0 * last.0 + last.1 * last.1).sqrt();
        assert!((last.0 / n).abs() >= 0.155, "vertical ball was not guided: {}", last.0 / n);
    }

    #[test]
    fn valid_direction_stays_unchanged() {
        let mut c = GameCore::new();
        c.target_speed = 9.0;
        let mut hooks = NullHooks;
        set_vel(&mut c, 5.0, -7.0);
        let prev = vel(&c);
        c.regulate_ball(1.0 / 60.0, &mut hooks);
        let now = vel(&c);
        assert!(angle_between(prev, now).to_degrees() < 0.05);
    }

    #[test]
    fn stagnation_rescue_waits_for_real_stall() {
        let mut c = GameCore::new();
        c.target_speed = 9.0;
        c.ball_pos = [0.0, c.ball_half_y, -5.0];
        c.last_ball_pos = c.ball_pos;
        let before = c.rescue_count;
        let mut t = 0.0f32;
        let mut triggered_at = -1.0f32;
        for _ in 0..60 {
            c.check_stagnation(1.0 / 60.0);
            t += 1.0 / 60.0;
            if c.rescue_count != before && triggered_at < 0.0 {
                triggered_at = t;
            }
        }
        assert!(triggered_at > 0.45, "rescue triggered too early at {:.3}s", triggered_at);
        assert!(triggered_at > 0.0, "rescue never triggered");
    }

    #[test]
    fn rescue_keeps_upward_heading() {
        let mut c = GameCore::new();
        c.target_speed = 9.0;
        c.ball_pos = [2.0, c.ball_half_y, -5.0];
        set_vel(&mut c, 6.0, -6.0);
        let prev = vel(&c);
        c.rescue_ball();
        let now = vel(&c);
        assert!(angle_between(prev, now).to_degrees() < 2.0, "rescue snapped direction");
        assert!(now.0 > 0.0 && now.1 < 0.0);
        assert!(((now.0 * now.0 + now.1 * now.1).sqrt() - 9.0).abs() < 0.05);

        set_vel(&mut c, 0.0, 0.0);
        c.ball_pos = [1.5, c.ball_half_y, -5.0];
        c.rescue_ball();
        let now = vel(&c);
        assert!(now.1 < 0.0 && now.1.abs() / 9.0 >= 0.30, "zero-speed rescue should head up");
    }
}
