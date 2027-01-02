use rime_game::hooks::NullHooks;
use rime_game::session::{Session, FLOATS, SURFACES_COUNT, SURFACES_OFF, SURF_STRIDE, SCENE_PADDLE_R, SCENE_PADDLE_G, SCENE_PADDLE_B};
use rime_game::types::{PADDLE_LIMIT, SENS_MAX, STATE_PLAYING};

#[test]
fn stagnant_ball_in_corner_is_rescued_without_losing_life() {
    let mut s = Session::new();
    let dt = 1.0 / 60.0;
    s.on_touch(9.0, 18, true);
    s.tick(dt, &mut NullHooks);
    assert_eq!(s.core.state, STATE_PLAYING);
    let lives = s.core.lives;
    let before = s.core.rescue_count();

    // 模拟球被右墙角与挡板夹住：位置贴近右墙、速度近乎归零
    {
        let i = s.core.world.body_index(s.core.ball_id()).unwrap();
        let b = &mut s.core.world.bodies[i];
        b.pos.x = 3.70;
        b.pos.y = 0.26;
        b.pos.z = -1.05;
        b.vel = rime::Vec3::new(0.0, 0.0, 0.0);
    }
    let mut rescued = false;
    for _ in 0..40 {
        s.tick(dt, &mut NullHooks);
        if s.core.rescue_count() > before {
            let i = s.core.world.body_index(s.core.ball_id()).unwrap();
            let v = s.core.world.bodies[i].vel;
            let sp = (v.x * v.x + v.z * v.z).sqrt();
            assert!(sp > 6.0, "rescued ball should recover playable speed, got {}", sp);
            assert!(v.z < -1.0, "rescued ball should head towards bricks");
            assert!((s.core.ball_pos[0] - 3.70).abs() < 0.01 && (s.core.ball_pos[2] + 1.05).abs() < 0.01,
                "rescue must not teleport the ball");
            rescued = true;
            break;
        }
    }
    assert!(rescued, "stagnant ball should be rescued");
    assert_eq!(s.core.lives, lives, "rescue must not cost a life");
    for _ in 0..20 {
        s.tick(dt, &mut NullHooks);
    }
    let i = s.core.world.body_index(s.core.ball_id()).unwrap();
    let v = s.core.world.bodies[i].vel;
    assert!((v.x * v.x + v.z * v.z).sqrt() > 4.0, "ball should keep moving after rescue");
    assert!(s.core.ball_pos[0].abs() < 3.5, "ball should move away from wall corner after rescue");
}

#[test]
fn sensitivity_up_to_4x_is_clamped_and_scales_paddle() {
    let mut s = Session::new();
    s.core.set_sensitivity(9.0);
    assert!((s.core.sensitivity - SENS_MAX).abs() < 1e-5);
    assert!((SENS_MAX - 4.0).abs() < 1e-5);
    assert!((s.core.map_touch(1.0) - PADDLE_LIMIT).abs() < 1e-5);
    assert!((s.core.map_touch(0.0) + PADDLE_LIMIT).abs() < 1e-5);
    assert!(s.core.paddle_max_speed() >= 65.0);
    s.core.set_sensitivity(f32::NAN);
    assert!((s.core.sensitivity - SENS_MAX).abs() < 1e-5, "NaN sensitivity must be ignored");
}

#[test]
fn paddle_color_propagates_to_scene_and_trail() {
    let mut s = Session::new();
    let mut buf = vec![0.0f32; FLOATS];
    s.set_paddle_color(0.95, 0.20, 0.45);
    s.pack_scene(&mut buf);
    assert!((buf[SCENE_PADDLE_R] - 0.95).abs() < 1e-4);
    assert!((buf[SCENE_PADDLE_G] - 0.20).abs() < 1e-4);
    assert!((buf[SCENE_PADDLE_B] - 0.45).abs() < 1e-4);

    // 快速移动挡板产生残影，检查残影继承挡板颜色、按速度拉伸并逐片衰减
    s.touch_target = 2.6;
    let mut max_count = 0usize;
    let mut checked = 0usize;
    for _ in 0..30 {
        s.tick(1.0 / 60.0, &mut NullHooks);
        s.pack_scene(&mut buf);
        s.append_trail(&mut buf);
        let count = buf[SURFACES_COUNT] as usize;
        if count > max_count { max_count = count; }
        let mut prev_alpha = 0.0f32;
        for i in 0..count {
            let o = SURFACES_OFF + i * SURF_STRIDE;
            let r = buf[o + 7];
            let g = buf[o + 8];
            let b = buf[o + 9];
            let alpha = buf[o + 13];
            assert!(r > 0.6 && g < 0.4 && b > 0.3, "trail should follow paddle color: {} {} {}", r, g, b);
            assert!(buf[o + 4] >= 1.9, "trail slice should be stretched by motion, got {}", buf[o + 4]);
            assert!(alpha > 0.0 && alpha < 0.5, "trail alpha should be soft, got {}", alpha);
                assert!(alpha + 1e-4 >= prev_alpha, "trail alpha should brighten from far to near");
            prev_alpha = alpha;
            checked += 1;
        }
    }
    assert!(max_count >= 2, "moving paddle should generate multiple trail slices, got {}", max_count);
    assert!(checked >= 6, "should inspect multiple trail slices over motion");
}
