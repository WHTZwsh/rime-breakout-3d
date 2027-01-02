use rime::{Shape, Vec3};
use rime_game::hooks::NullHooks;
use rime_game::session::{Session, FLOATS, SURFACES_COUNT, SURFACES_OFF, TAIL_GLOW, TAIL_PADDLE_HALF_X, TAIL_POS};
use rime_game::types::*;

fn scene(s: &Session) -> Vec<f32> {
    let mut buf = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf);
    buf
}

fn paddle_body_half_x(s: &Session) -> f32 {
    let i = s.core.world.body_index(s.core.paddle_id()).expect("paddle body");
    match s.core.world.bodies[i].shape {
        Shape::Box { half } => half.x,
        _ => panic!("paddle body should be a box"),
    }
}

#[test]
fn paddle_length_updates_body_limit_and_scene() {
    let mut s = Session::new();
    assert!((s.core.paddle_half_x - PADDLE_HALF_X).abs() < 1e-6);
    assert!((paddle_body_half_x(&s) - PADDLE_HALF_X).abs() < 1e-6);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_PADDLE_HALF_X] - PADDLE_HALF_X).abs() < 1e-5);
    assert!((s.core.map_touch(0.0) + PADDLE_LIMIT).abs() < 1e-5);
    assert!((s.core.map_touch(1.0) - PADDLE_LIMIT).abs() < 1e-5);

    s.set_paddle_half_x(1.55);
    assert!((s.core.paddle_half_x - 1.55).abs() < 1e-5);
    assert!((paddle_body_half_x(&s) - 1.55).abs() < 1e-5);
    assert!((s.core.map_touch(1.0) - 2.3).abs() < 1e-5, "wider paddle narrows travel range");
    assert!((s.core.map_touch(0.0) + 2.3).abs() < 1e-5);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_PADDLE_HALF_X] - 1.55).abs() < 1e-5);

    s.set_paddle_half_x(0.1);
    assert!((s.core.paddle_half_x - PADDLE_HALF_X_MIN).abs() < 1e-5);
    assert!((paddle_body_half_x(&s) - PADDLE_HALF_X_MIN).abs() < 1e-5);
    assert!((s.core.map_touch(1.0) - (TABLE_HALF_X - PADDLE_HALF_X_MIN - PADDLE_EDGE_MARGIN)).abs() < 1e-5);

    s.set_paddle_half_x(9.0);
    assert!((s.core.paddle_half_x - PADDLE_HALF_X_MAX).abs() < 1e-5);
    let before = s.core.paddle_half_x;
    s.set_paddle_half_x(f32::NAN);
    assert_eq!(s.core.paddle_half_x, before);

    let mut s2 = Session::new();
    for _ in 0..12 { s2.tick(1.0 / 60.0, &mut NullHooks); }
    s2.on_touch(1000.0, 1000, false);
    for _ in 0..12 { s2.tick(1.0 / 60.0, &mut NullHooks); }
    let far = s2.core.paddle_x;
    assert!(far > 1.5, "paddle moved to {}", far);
    s2.set_paddle_half_x(PADDLE_HALF_X_MAX);
    let lim = paddle_limit_for(PADDLE_HALF_X_MAX);
    assert!(s2.core.paddle_x <= lim + 1e-5, "paddle x {} should clamp to {}", s2.core.paddle_x, lim);
    let i = s2.core.world.body_index(s2.core.paddle_id()).unwrap();
    assert!((s2.core.world.bodies[i].pos.x - s2.core.paddle_x).abs() < 1e-4);
}

fn ball_hits_paddle_with_half_x(half_x: f32) -> bool {
    let mut s = Session::new();
    s.set_paddle_half_x(half_x);
    for _ in 0..20 {
        s.on_touch(10000.0, 10000, false);
        s.tick(1.0 / 60.0, &mut NullHooks);
    }
    let target_x = 1.5;
    let f = ((target_x / TOUCH_WORLD_HALF + 1.0) * 0.5) * 10000.0;
    for _ in 0..20 {
        s.on_touch(f, 10000, false);
        s.tick(1.0 / 60.0, &mut NullHooks);
    }
    assert!((s.core.paddle_x - target_x).abs() < 0.05, "paddle at {}", s.core.paddle_x);
    s.on_touch(f, 10000, true);
    s.tick(1.0 / 60.0, &mut NullHooks);
    assert_eq!(s.core.state, STATE_PLAYING);
    let bid = s.core.ball_id();
    let bx = 2.85;
    {
        let i = s.core.world.body_index(bid).unwrap();
        let b = &mut s.core.world.bodies[i];
        b.set_position(Vec3::new(bx, s.core.ball_half_y, -1.5));
        b.set_velocity(Vec3::new(0.0, 0.0, 8.0));
        b.set_angular_velocity(Vec3::ZERO);
    }
    let lives0 = s.core.lives;
    for _ in 0..30 {
        s.tick(1.0 / 60.0, &mut NullHooks);
        let i = s.core.world.body_index(bid).unwrap();
        let v = s.core.world.bodies[i].vel;
        if v.z < -0.5 {
            return true;
        }
        if s.core.lives < lives0 {
            return false;
        }
    }
    false
}

#[test]
fn longer_paddle_blocks_wider_ball() {
    assert!(!ball_hits_paddle_with_half_x(PADDLE_HALF_X), "default paddle should miss a ball at x=2.8");
    assert!(ball_hits_paddle_with_half_x(1.55), "max length paddle should bounce a ball at x=2.8");
}

#[test]
fn glow_scales_scene_tail_and_respects_lighting() {
    let mut s = Session::new();
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_GLOW] - GLOW_DEFAULT).abs() < 1e-5);

    s.set_glow(1.6);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_GLOW] - 1.6).abs() < 1e-5);

    s.lighting = false;
    let buf = scene(&s);
    assert_eq!(buf[TAIL_POS + TAIL_GLOW], 0.0);

    s.lighting = true;
    s.set_glow(0.0);
    let buf = scene(&s);
    assert_eq!(buf[TAIL_POS + TAIL_GLOW], 0.0);
    s.set_glow(9.0);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_GLOW] - GLOW_MAX).abs() < 1e-5);
    s.set_glow(-3.0);
    let buf = scene(&s);
    assert_eq!(buf[TAIL_POS + TAIL_GLOW], 0.0);
    s.set_glow(f32::NAN);
    let buf = scene(&s);
    assert_eq!(buf[TAIL_POS + TAIL_GLOW], 0.0);
    s.set_glow(1.25);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_GLOW] - 1.25).abs() < 1e-5);
}

#[test]
fn paddle_length_survives_level_reload_and_trail() {
    let mut s = Session::new();
    s.set_paddle_half_x(1.3);
    s.core.load_level(2, &mut NullHooks);
    assert!((s.core.paddle_half_x - 1.3).abs() < 1e-5);
    assert!((paddle_body_half_x(&s) - 1.3).abs() < 1e-5);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_PADDLE_HALF_X] - 1.3).abs() < 1e-5);

    let mut max_surf = 0usize;
    let mut out = vec![0.0f32; FLOATS];
    for i in 0..30 {
        let target = -2.2 + i as f32 * 0.2;
        let f = ((target / TOUCH_WORLD_HALF + 1.0) * 0.5) * 1000.0;
        s.on_touch(f, 1000, false);
        s.tick(1.0 / 60.0, &mut NullHooks);
        s.pack_scene(&mut out);
        s.append_trail(&mut out);
        max_surf = max_surf.max(out[SURFACES_COUNT] as usize);
        for k in 0..out[SURFACES_COUNT] as usize {
            let o = SURFACES_OFF + k * 16;
            assert!(out[o + 4] >= 2.0 * 1.3 - 1e-4, "trail width {} should cover paddle length", out[o + 4]);
            assert!(out[o + 4] <= 2.0 * 1.3 + 1.2);
        }
    }
    assert!(max_surf >= 3, "trail should still render with longer paddle, got {}", max_surf);
}
