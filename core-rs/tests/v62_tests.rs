use rime::Vec3;
use rime_game::core::GameCore;
use rime_game::hooks::NullHooks;
use rime_game::types::*;

fn step_dist(a: [f32; 3], b: [f32; 3]) -> f32 {
    let dx = a[0] - b[0];
    let dy = a[1] - b[1];
    let dz = a[2] - b[2];
    (dx * dx + dy * dy + dz * dz).sqrt()
}

#[test]
fn ball_height_is_locked_and_rolls_physically() {
    for &dt in &[1.0f32 / 60.0, 1.0f32 / 120.0] {
        for shape in 0..BALL_SHAPES {
            let mut c = GameCore::new();
            c.set_ball_shape(shape);
            c.load_level(2, &mut NullHooks);
            let hold_y = c.ball_half_y;
            let start_rot = c.ball_rot;
            c.update(dt, 0.0, true, &mut NullHooks);
            assert!((c.ball_pos[1] - hold_y).abs() < 1e-4, "shape {} hold y", shape);
            let mut prev = c.ball_pos;
            let mut moved_rotation = false;
            for f in 0..900 {
                let t = c.ball_pos[0].clamp(-2.8, 2.8);
                let action = c.state == STATE_READY;
                c.update(dt, t, action, &mut NullHooks);
                if c.state == STATE_PLAYING {
                    assert!((c.ball_pos[1] - hold_y).abs() < 1e-4,
                        "shape {} dt {:.4} f{} height drifted: {} vs {}", shape, dt, f, c.ball_pos[1], hold_y);
                    let q = c.ball_rot;
                    let qlen = (q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]).sqrt();
                    assert!((qlen - 1.0).abs() < 1e-4, "shape {} f{} quaternion not unit: {}", shape, f, qlen);
                    if (q[0] - start_rot[0]).abs() > 0.02 || q[1].abs() > 0.02 || q[2].abs() > 0.02 || q[3].abs() > 0.02 {
                        moved_rotation = true;
                    }
                    if let Some(i) = c.world.body_index(c.ball_id()) {
                        let b = &c.world.bodies[i];
                        assert!(b.vel.y.abs() < 1e-6, "shape {} f{} vertical velocity {}", shape, f, b.vel.y);
                    }
                    assert!(step_dist(prev, c.ball_pos) < 0.45, "shape {} dt {:.4} f{} teleported", shape, dt, f);
                }
                prev = c.ball_pos;
            }
            assert!(moved_rotation, "shape {} should rotate physically while rolling", shape);
        }
    }
}

#[test]
fn ball_roll_rate_matches_translation() {
    let mut c = GameCore::new();
    c.load_level(3, &mut NullHooks);
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    let mut prev_rot = c.ball_rot;
    let mut prev_pos = c.ball_pos;
    let r = c.ball_radius;
    let mut checked = 0;
    for _ in 0..8 {
        c.update(1.0 / 60.0, 0.0, false, &mut NullHooks);
        if c.state != STATE_PLAYING { break; }
        let dot = (prev_rot[0] * c.ball_rot[0] + prev_rot[1] * c.ball_rot[1]
            + prev_rot[2] * c.ball_rot[2] + prev_rot[3] * c.ball_rot[3]).abs().min(1.0);
        let angle = 2.0 * dot.acos();
        let dx = c.ball_pos[0] - prev_pos[0];
        let dz = c.ball_pos[2] - prev_pos[2];
        let moved = (dx * dx + dz * dz).sqrt();
        if moved > 0.05 {
            let expected = moved / r;
            let err = (angle - expected).abs() / expected;
            assert!(err < 0.15, "roll angle {} vs distance/r {} (err {})", angle, expected, err);
            checked += 1;
        }
        prev_rot = c.ball_rot;
        prev_pos = c.ball_pos;
    }
    assert!(checked >= 4, "should verify several straight rolling frames");
}

#[test]
fn ball_side_hit_bounces_without_teleporting() {
    let mut c = GameCore::new();
    c.load_level(1, &mut NullHooks);
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    c.bricks[0].hp = 9;
    let (bx, bz) = (c.bricks[0].x, c.bricks[0].z);
    let by = c.ball_half_y;
    let start_x = bx - BRICK_HALF_X - c.ball_radius - 0.05;
    {
        let i = c.world.body_index(c.ball_id()).unwrap();
        let b = &mut c.world.bodies[i];
        b.set_position(Vec3::new(start_x, by, bz));
        b.set_velocity(Vec3::new(8.0, 0.0, -3.0));
        b.set_angular_velocity(Vec3::ZERO);
    }
    c.ball_pos = [start_x, by, bz];
    c.ball_rot = [1.0, 0.0, 0.0, 0.0];
    let mut prev = c.ball_pos;
    let mut bounced = false;
    let mut max_step = 0.0f32;
    for _ in 0..90 {
        c.update(1.0 / 60.0, 0.0, false, &mut NullHooks);
        let d = step_dist(prev, c.ball_pos);
        if d > max_step { max_step = d; }
        assert!(d < 0.35, "side hit teleported: step {} from {:?} to {:?}", d, prev, c.ball_pos);
        assert!((c.ball_pos[1] - by).abs() < 1e-4);
        let i = c.world.body_index(c.ball_id()).unwrap();
        if c.world.bodies[i].vel.x < -0.5 {
            bounced = true;
            break;
        }
        prev = c.ball_pos;
    }
    assert!(bounced, "ball should reflect off brick side face (max_step {})", max_step);
}

#[test]
fn simulation_pace_matches_between_60_and_120_fps() {
    let run = |dt: f32, ticks: usize| {
        let mut c = GameCore::new();
        c.load_level(1, &mut NullHooks);
        c.update(dt, 0.0, true, &mut NullHooks);
        for _ in 0..ticks {
            let t = c.ball_pos[0].clamp(-2.8, 2.8);
            c.update(dt, t, false, &mut NullHooks);
        }
        (c.ball_pos, c.score, c.lives, c.level)
    };
    let a = run(1.0 / 60.0, 90);
    let b = run(1.0 / 120.0, 180);
    assert!(a.0.iter().all(|v| v.is_finite()) && b.0.iter().all(|v| v.is_finite()));
    let drift = step_dist(a.0, b.0);
    assert!(drift < 0.6, "60fps vs 120fps trajectory drift too large: {} ({:?} vs {:?})", drift, a, b);
    assert!(a.1 > 0 && b.1 > 0, "both rates should score: {} / {}", a.1, b.1);
}

#[test]
fn deterministic_replay_at_120_fps() {
    let run = || {
        let mut c = GameCore::new();
        for i in 0..600 {
            let tx = ((i as f32 * 0.03).sin()) * 2.8;
            c.update(1.0 / 120.0, tx, i == 10, &mut NullHooks);
        }
        (c.score, c.lives, c.level, c.ball_pos)
    };
    assert_eq!(run(), run());
}
