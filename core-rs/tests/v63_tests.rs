use rime_game::hooks::NullHooks;
use rime_game::session::{Session, FLOATS};
use rime_game::types::*;

fn scene_ball(s: &Session) -> [f32; 3] {
    let mut buf = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf);
    [buf[0], buf[1], buf[2]]
}

fn scene_paddle(s: &Session) -> f32 {
    let mut buf = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf);
    buf[7]
}

#[test]
fn frame_interp_renders_between_60hz_steps() {
    let mut s = Session::new();
    s.on_touch(9.0, 18, true);
    s.tick(1.0 / 60.0, &mut NullHooks);
    assert_eq!(s.core.state, STATE_PLAYING);
    s.set_frame_interp(true);
    let dt = 1.0 / 120.0;
    let mut prev_scene = scene_ball(&s);
    let mut distinct_from_core = 0;
    let mut min_step = 10.0f32;
    let mut max_step = 0.0f32;
    for i in 0..120 {
        let frac = if i % 2 == 0 { 14.0f32 } else { 4.0f32 };
        s.on_touch(frac, 18, false);
        s.tick(dt, &mut NullHooks);
        let sc = scene_ball(&s);
        let core = s.core.ball_pos;
        let d_scene = ((sc[0] - prev_scene[0]).powi(2) + (sc[2] - prev_scene[2]).powi(2)).sqrt();
        if d_scene > 0.0 {
            min_step = min_step.min(d_scene);
            max_step = max_step.max(d_scene);
        }
        if (sc[0] - core[0]).abs() > 1e-4 || (sc[2] - core[2]).abs() > 1e-4 {
            distinct_from_core += 1;
        }
        assert!(sc[1].is_finite() && sc[0].is_finite() && sc[2].is_finite());
        assert!((sc[1] - s.core.ball_half_y).abs() < 1e-4);
        prev_scene = sc;
    }
    assert!(distinct_from_core > 20, "interpolated scene should differ from 60Hz core state on sub-steps");
    assert!(max_step < 0.35 && min_step > 0.0, "interpolated motion should be smooth: min {} max {}", min_step, max_step);

    let mut buf = vec![0.0f32; FLOATS];
    s.set_frame_interp(false);
    s.pack_scene(&mut buf);
    assert!((buf[0] - s.core.ball_pos[0]).abs() < 1e-5 && (buf[2] - s.core.ball_pos[2]).abs() < 1e-5);
    assert!((buf[7] - s.core.paddle_x).abs() < 1e-5);
}

#[test]
fn frame_interp_keeps_gameplay_progress_and_paddle_smooth() {
    let mut s = Session::new();
    s.set_frame_interp(true);
    s.on_touch(9.0, 18, true);
    let dt = 1.0 / 120.0;
    let mut prev_paddle = scene_paddle(&s);
    let mut paddle_deltas = 0;
    for i in 0..1200 {
        let target_frac = 0.5 + 0.45 * (i as f32 * 0.05).sin();
        s.on_touch(target_frac * 100.0, 100, false);
        s.tick(dt, &mut NullHooks);
        let p = scene_paddle(&s);
        if (p - prev_paddle).abs() > 1e-4 { paddle_deltas += 1; }
        prev_paddle = p;
        assert!(s.core.ball_pos[0].is_finite() && s.core.ball_pos[2].is_finite());
        if s.core.state == STATE_READY {
            s.on_touch(target_frac * 100.0, 100, true);
        }
    }
    assert!(s.core.score > 0, "gameplay should still score with interpolation on");
    assert!(paddle_deltas > 40, "paddle should move smoothly between steps");
}
