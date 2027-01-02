#[derive(Clone, Copy, Debug)]
pub struct Brick {
    pub x: f32,
    pub y: f32,
    pub z: f32,
    pub r: f32,
    pub g: f32,
    pub b: f32,
    pub hp: i32,
    pub max_hp: i32,
    pub body_id: u32,
    pub alive: bool,
    pub col: i32,
    pub row: i32,
}

impl Brick {
    pub fn new(
        x: f32, y: f32, z: f32, hp: i32, max_hp: i32, body_id: u32, col: i32, row: i32,
        r: f32, g: f32, b: f32,
    ) -> Self {
        Self { x, y, z, r, g, b, hp, max_hp, body_id, alive: true, col, row }
    }
}

#[derive(Clone, Copy, Debug)]
pub struct ScorePopup {
    pub id: i32,
    pub x: f32,
    pub y: f32,
    pub z: f32,
    pub amount: i32,
    pub crit: bool,
    pub age: f32,
    pub life: f32,
}

pub const STATE_READY: i32 = 0;
pub const STATE_PLAYING: i32 = 1;
pub const STATE_LEVEL_CLEAR: i32 = 2;
pub const STATE_GAME_OVER: i32 = 3;

pub const TABLE_HALF_X: f32 = 4.0;
pub const BRICK_HALF_X: f32 = 0.38;
pub const BRICK_HALF_Y: f32 = 0.42;
pub const BRICK_HALF_Z: f32 = 0.28;
pub const BALL_RADIUS: f32 = 0.26;
pub const BALL_RADIUS_MIN: f32 = 0.16;
pub const BALL_RADIUS_MAX: f32 = 0.42;
pub const BALL_SHAPES: i32 = 10;
pub const BALL_SHAPE_SPHERE: i32 = 0;
pub const BALL_SHAPE_CUBE: i32 = 1;
pub const BALL_SHAPE_OCTAHEDRON: i32 = 2;
pub const BALL_SHAPE_TORUS: i32 = 3;
pub const BALL_SHAPE_CYLINDER: i32 = 4;
pub const BALL_SHAPE_CONE: i32 = 5;
pub const BALL_SHAPE_CAPSULE: i32 = 6;
pub const BALL_SHAPE_STAR: i32 = 7;
pub const BALL_SHAPE_ICOSAHEDRON: i32 = 8;
pub const BALL_SHAPE_DIAMOND: i32 = 9;
pub const BALL_COLOR_DEFAULT: [f32; 3] = [220.0 / 255.0, 242.0 / 255.0, 1.0];
pub const PADDLE_HALF_X: f32 = 0.95;
pub const PADDLE_HALF_X_MIN: f32 = 0.55;
pub const PADDLE_HALF_X_MAX: f32 = 1.55;
pub const PADDLE_HALF_Y: f32 = 0.26;
pub const PADDLE_HALF_Z: f32 = 0.2;
pub const PADDLE_Z: f32 = -0.9;
pub const PADDLE_LIMIT: f32 = 2.9;
pub const PADDLE_EDGE_MARGIN: f32 = 0.15;
pub const GLOW_MIN: f32 = 0.0;
pub const GLOW_MAX: f32 = 2.0;
pub const GLOW_DEFAULT: f32 = 1.0;
pub const SPEC_MIN: f32 = 0.0;
pub const SPEC_MAX: f32 = 2.0;
pub const SPEC_DEFAULT: f32 = 1.0;
pub const SENS_MIN: f32 = 0.5;
pub const SENS_MAX: f32 = 4.0;
pub const SENS_DEFAULT: f32 = 1.0;
pub const TOUCH_WORLD_HALF: f32 = 4.35;
pub const PADDLE_COLOR_DEFAULT: [f32; 3] = [0.30, 0.90, 1.00];

pub fn clampf(v: f32, lo: f32, hi: f32) -> f32 {
    if !v.is_finite() || v < lo { lo } else if v > hi { hi } else { v }
}

pub fn paddle_limit_for(half_x: f32) -> f32 {
    let hx = clampf(half_x, PADDLE_HALF_X_MIN, PADDLE_HALF_X_MAX);
    (TABLE_HALF_X - hx - PADDLE_EDGE_MARGIN).max(0.5)
}
