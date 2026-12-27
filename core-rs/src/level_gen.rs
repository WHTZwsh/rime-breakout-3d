use rime::{BodyKind, Quat, Vec3, World};
use crate::rng::JavaRng;
use crate::types::{Brick, BRICK_HALF_X, BRICK_HALF_Y, BRICK_HALF_Z};

pub const COLS: usize = 9;
pub const MIN_ROWS: i32 = 3;
pub const MAX_ROWS: i32 = 6;
pub const MIN_BRICKS: usize = 22;
pub const MAX_HP: i32 = 4;
pub const START_X: f32 = -3.6;
pub const STEP_X: f32 = 0.9;
pub const START_Z: f32 = -5.5;
pub const STEP_Z: f32 = 0.76;

pub const PATTERN_CLASSIC: i32 = 0;
pub const PATTERN_CHECKER: i32 = 1;
pub const PATTERN_PRISM: i32 = 2;
pub const PATTERN_FORTRESS: i32 = 3;
pub const PATTERN_WAVE: i32 = 4;
pub const PATTERN_RING: i32 = 5;
pub const PATTERN_CHEVRON: i32 = 6;
pub const PATTERN_NEBULA: i32 = 7;
pub const PATTERN_COUNT: i32 = 8;

const BASE_SEED: i64 = 0x5EED_2026_1227_u64 as i64;

const NAMES_ZH: [&str; 8] = ["经典阵列", "棋盘星阵", "菱形棱镜", "对称要塞", "正弦光波", "环形回廊", "箭雨斜列", "星云簇团"];
const NAMES_EN: [&str; 8] = ["CLASSIC GRID", "CHECKERFIELD", "PRISM", "FORTRESS", "SINE WAVE", "HALO RING", "CHEVRON", "NEBULA"];

pub fn seed_for_level(lv: i32) -> i64 {
    let mut x = (BASE_SEED as u64) ^ ((lv as i64).wrapping_mul(0x9E3779B97F4A7C15_u64 as i64) as u64);
    x ^= x >> 33;
    x = x.wrapping_mul(0xFF51AFD7ED558CCD_u64);
    x ^= x >> 33;
    x as i64
}

pub fn archetype_for_level(lv: i32) -> i32 {
    let idx = (if lv > 1 { lv } else { 1 }) as i64 - 1;
    let block = (idx / PATTERN_COUNT as i64) as i64;
    let pos = (idx % PATTERN_COUNT as i64) as usize;
    let mut perm = [0i32, 1, 2, 3, 4, 5, 6, 7];
    let mut r = JavaRng::new((0x2545F4914F6CDD1D_u64 ^ (block as u64).wrapping_mul(0x9E3779B97F4A7C15_u64)) as i64);
    for i in (1..PATTERN_COUNT as usize).rev() {
        let j = r.next_int((i + 1) as i32) as usize;
        perm.swap(i, j);
    }
    perm[pos]
}

pub fn pattern_name(archetype: i32, english: bool) -> &'static str {
    let a = ((archetype % PATTERN_COUNT) + PATTERN_COUNT) % PATTERN_COUNT;
    if english { NAMES_EN[a as usize] } else { NAMES_ZH[a as usize] }
}

pub fn build(world: &mut World, lv: i32, out: &mut Vec<Brick>) -> usize {
    let mut rng = JavaRng::new(seed_for_level(lv));
    let archetype = archetype_for_level(lv);
    let mut rows: i32 = match archetype {
        PATTERN_CLASSIC => 3 + if lv <= 1 { 0 } else { rng.next_int(2) },
        PATTERN_CHECKER | PATTERN_CHEVRON => 4 + rng.next_int(2),
        _ => 4 + rng.next_int(3),
    };
    rows = rows.min(MAX_ROWS).max(MIN_ROWS);
    let ru = rows as usize;
    let mut mask = vec![[false; COLS]; ru];

    match archetype {
        PATTERN_CLASSIC => fill_classic(&mut mask, ru, &mut rng),
        PATTERN_CHECKER => fill_checker(&mut mask, ru, &mut rng),
        PATTERN_PRISM => fill_prism(&mut mask, ru, &mut rng),
        PATTERN_FORTRESS => fill_fortress(&mut mask, ru, &mut rng),
        PATTERN_WAVE => fill_wave(&mut mask, ru, &mut rng),
        PATTERN_RING => fill_ring(&mut mask, ru, &mut rng),
        PATTERN_CHEVRON => fill_chevron(&mut mask, ru, &mut rng),
        _ => fill_nebula(&mut mask, ru, &mut rng),
    }
    enforce_min_count(&mut mask, ru, &mut rng);

    let max_hp_cap = if lv <= 2 { 2 } else if lv <= 7 { 3 } else { MAX_HP };
    let tough = ((lv - 1) as f32 / 14.0).min(1.0);
    let base_hue = rng.next_float();
    let hue_spread = 0.14 + rng.next_float() * 0.18;
    let mut count = 0usize;
    for r in 0..ru {
        let depth = if ru <= 1 { 0.0 } else { r as f32 / (ru - 1) as f32 };
        for c in 0..COLS {
            if !mask[r][c] { continue; }
            let mut hp = 1i32;
            let roll = rng.next_float();
            let p2 = 0.14 + 0.34 * depth + 0.26 * tough;
            if roll < p2 { hp = 2; }
            if max_hp_cap >= 3 && lv >= 3 && rng.next_float() < (0.04 + 0.22 * depth) * tough + if lv >= 4 { 0.05 } else { 0.0 } {
                hp = 3;
            }
            if max_hp_cap >= 4 && lv >= 10 && hp == 3 && rng.next_float() < 0.16 * tough {
                hp = 4;
            }
            if hp > max_hp_cap { hp = max_hp_cap; }

            let bx = START_X + c as f32 * STEP_X;
            let bz = START_Z - r as f32 * STEP_Z;
            let hue = base_hue + (depth - 0.5) * hue_spread * 2.0 + (c as f32 - 4.0) * 0.012 + (rng.next_float() - 0.5) * 0.05;
            let sat = 0.66 + rng.next_float() * 0.26;
            let val = 0.90 + rng.next_float() * 0.10;
            let (cr, cg, cb) = hsv_to_rgb(hue, sat, val);
            let id = world.add_box(
                Vec3::new(BRICK_HALF_X, BRICK_HALF_Y, BRICK_HALF_Z),
                400.0,
                Vec3::new(bx, BRICK_HALF_Y, bz),
                Quat::IDENTITY,
                BodyKind::Static,
            );
            if let Some(idx) = world.body_index(id) {
                world.bodies[idx].friction = 0.15;
                world.bodies[idx].restitution = 1.0;
            }
            out.push(Brick::new(bx, BRICK_HALF_Y, bz, hp, hp, id, c as i32, r as i32, cr, cg, cb));
            count += 1;
        }
    }
    count
}

fn enforce_min_count(mask: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let mut n = 0usize;
    for r in 0..rows {
        for c in 0..COLS {
            if mask[r][c] { n += 1; }
        }
    }
    let target = (rows * COLS).min(MIN_BRICKS);
    let mut cand: Vec<i32> = Vec::new();
    for r in 0..rows {
        for c in 0..COLS {
            if !mask[r][c] { cand.push((r * COLS + c) as i32); }
        }
    }
    for i in (1..cand.len()).rev() {
        let j = rng.next_int((i + 1) as i32) as usize;
        cand.swap(i, j);
    }
    let mut k = 0usize;
    while n < target && k < cand.len() {
        let idx = cand[k] as usize;
        k += 1;
        mask[idx / COLS][idx % COLS] = true;
        n += 1;
    }
}

fn fill_classic(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let skip_left_back = rng.next_boolean();
    for r in 0..rows {
        let edge_row = (r == rows - 1) || (r == rows - 2 && rng.next_boolean());
        let holes = if r == 0 { 1 + rng.next_int(2) } else { 1 + if rng.next_float() < 0.45 { 1 } else { 0 } };
        for c in 0..COLS {
            let mut corner = (r == rows - 1 && (c == 0 || c == COLS - 1))
                || (edge_row && r == rows - 2 && (c == 0 || c == COLS - 1));
            if edge_row && ((skip_left_back && c == 0) || (!skip_left_back && c == COLS - 1)) && r == rows - 2 {
                corner = false;
            }
            if !corner { m[r][c] = true; }
        }
        for _ in 0..holes {
            let c = rng.next_int(COLS as i32) as usize;
            if m[r][c] { m[r][c] = false; }
        }
    }
}

fn fill_checker(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let phase = rng.next_int(2);
    for r in 0..rows {
        for c in 0..COLS {
            if (r as i32 + c as i32 + phase) % 2 == 0 { m[r][c] = true; }
            else if rng.next_float() < 0.40 { m[r][c] = true; }
        }
    }
}

fn fill_prism(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let center_r = (rows - 1) as f32 * 0.5;
    let radius = 3.3 + rng.next_float() * 1.3;
    let inner_hollow = rng.next_boolean();
    for r in 0..rows {
        for c in 0..COLS {
            let d = (c as f32 - 4.0).abs() * 1.15 + (r as f32 - center_r).abs() * 2.05;
            if d <= radius {
                if inner_hollow && d < 1.1 && radius > 4.0 { continue; }
                m[r][c] = true;
            }
        }
    }
}

fn fill_fortress(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let mut gate_row = vec![false; rows];
    let gate1 = rng.next_int(rows as i32) as usize;
    let gate2 = rng.next_int(rows as i32) as usize;
    gate_row[gate1] = true;
    gate_row[gate2] = true;
    for r in 0..rows {
        for c in 0..=4 {
            let fill = if c == 0 {
                !gate_row[r]
            } else if c == 1 {
                r == 0 || r == rows - 1 || rng.next_float() < 0.35
            } else if c == 2 {
                !gate_row[r] && rng.next_float() < 0.82
            } else if c == 3 {
                r == 1 || r == rows - 2 || rng.next_float() < 0.3
            } else {
                rng.next_float() < 0.75
            };
            m[r][c] = fill;
            m[r][COLS - 1 - c] = fill;
        }
    }
}

fn fill_wave(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let phase = rng.next_float() * std::f32::consts::PI * 2.0;
    let amp = (rows - 1) as f32 * (0.28 + rng.next_float() * 0.12);
    let freq = 0.62 + rng.next_float() * 0.35;
    let center = (rows - 1) as f32 * 0.5;
    let double_band = rng.next_boolean();
    for c in 0..COLS {
        let wave = (c as f32 * freq + phase).sin();
        let mut r0 = (center + amp * wave).round() as i32;
        r0 = r0.max(0).min(rows as i32 - 1);
        m[r0 as usize][c] = true;
        if double_band || rng.next_float() < 0.62 {
            let r1 = r0 + if wave >= 0.0 { 1 } else { -1 };
            if r1 >= 0 && r1 < rows as i32 { m[r1 as usize][c] = true; }
        }
    }
}

fn fill_ring(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let center_r = (rows - 1) as f64 * 0.5;
    let gap_center = rng.next_double() * std::f64::consts::PI * 2.0;
    let gap_half = 0.28 + rng.next_double() * 0.18;
    let core = rng.next_boolean();
    for r in 0..rows {
        for c in 0..COLS {
            let nx = (c as f64 - 4.0) / 4.0;
            let nz = (r as f64 - center_r) / (center_r + 0.4).max(1.4);
            let d = (nx * nx + nz * nz).sqrt();
            let ang = nz.atan2(nx);
            let diff = (ang - gap_center).sin().atan2((ang - gap_center).cos()).abs();
            let in_gap = diff < gap_half && d > 0.45;
            if (d >= 0.54 && d <= 1.08 && !in_gap) || (core && d < 0.32) {
                m[r][c] = true;
            }
        }
    }
}

fn fill_chevron(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let flip = rng.next_int(2);
    let band_step = if rng.next_float() < 0.5 { 2.0f32 } else { 2.5f32 };
    for r in 0..rows {
        for c in 0..COLS {
            let dx = (c as f32 - 4.0).abs();
            let v = if flip == 0 { r as f32 - dx * 0.75 } else { (rows - 1 - r) as f32 - dx * 0.75 };
            let md = ((v % band_step) + band_step) % band_step;
            if md < 1.05 { m[r][c] = true; }
        }
    }
}

fn fill_nebula(m: &mut [[bool; COLS]], rows: usize, rng: &mut JavaRng) {
    let mut cx = [0.0f32; 3];
    let mut cr = [0.0f32; 3];
    let mut rad = [0.0f32; 3];
    cx[0] = 2.2; cr[0] = rng.next_float() * (rows as f32 - 1.0); rad[0] = 1.5 + rng.next_float() * 0.5;
    cx[1] = 5.8; cr[1] = rng.next_float() * (rows as f32 - 1.0); rad[1] = 1.5 + rng.next_float() * 0.5;
    cx[2] = 4.0; cr[2] = (rows as f32 - 1.0) * 0.5; rad[2] = 1.3 + rng.next_float() * 0.6;
    for r in 0..rows {
        for c in 0..COLS {
            let mut inside = false;
            for k in 0..3 {
                let dx = (c as f32 - cx[k]) * 0.62;
                let dz = (r as f32 - cr[k]) * 0.85;
                if dx * dx + dz * dz <= rad[k] * rad[k] {
                    inside = true;
                    break;
                }
            }
            if inside { m[r][c] = true; }
        }
    }
}

fn hsv_to_rgb(h: f32, s: f32, v: f32) -> (f32, f32, f32) {
    let hh = (h - h.floor()) * 6.0;
    let i = hh as i32;
    let f = hh - i as f32;
    let p = v * (1.0 - s);
    let q = v * (1.0 - s * f);
    let t = v * (1.0 - s * (1.0 - f));
    match i % 6 {
        0 => (v, t, p),
        1 => (q, v, p),
        2 => (p, v, t),
        3 => (p, q, v),
        4 => (t, p, v),
        _ => (v, p, q),
    }
}
