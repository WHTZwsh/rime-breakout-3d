use rime::Shape;
use rime_game::core::GameCore;
use rime_game::hooks::NullHooks;
use rime_game::session::{
    Session, FLOATS, MAX_SURFACES, SURFACES_COUNT, SURFACES_OFF, SURF_STRIDE, TAIL_POS, TAIL_BALL_SHAPE,
};
use rime_game::types::*;

fn body_shape(c: &GameCore) -> Shape {
    let i = c.world.body_index(c.ball_id()).expect("ball body");
    c.world.bodies[i].shape
}

fn expected_kind(shape: i32) -> &'static str {
    match shape {
        0 => "sphere",
        1 => "box",
        2 => "hull",
        3 => "compound",
        4 => "cylinder",
        5 => "hull",
        6 => "capsule",
        7 => "hull",
        8 => "hull",
        9 => "hull",
        _ => "sphere",
    }
}

#[test]
fn every_ball_shape_builds_its_real_physics_shape() {
    let mut c = GameCore::new();
    assert!(matches!(body_shape(&c), Shape::Sphere { .. }));
    for s in 0..BALL_SHAPES {
        c.set_ball_shape(s);
        assert_eq!(c.ball_shape, s);
        let sh = body_shape(&c);
        let got = match sh {
            Shape::Sphere { .. } => "sphere",
            Shape::Box { .. } => "box",
            Shape::ConvexHull { .. } => "hull",
            Shape::Compound { .. } => "compound",
            Shape::Cylinder { .. } => "cylinder",
            Shape::Capsule { .. } => "capsule",
            Shape::TriangleMesh { .. } => "mesh",
        };
        assert_eq!(got, expected_kind(s), "shape {} maps to {}", s, got);
        let i = c.world.body_index(c.ball_id()).unwrap();
        let b = &c.world.bodies[i];
        assert!(b.mass.is_finite() && b.mass > 0.0, "shape {} mass {}", s, b.mass);
        assert!(b.inv_mass.is_finite() && b.inv_mass > 0.0);
        assert!(b.inv_inertia_local.x.is_finite() && b.inv_inertia_local.x > 0.0);
        // 持球高度应不小于形状半高，避免与地面重叠
        assert!(c.ball_half_y > 0.0 && c.ball_half_y <= 0.42 + 1e-4);
        assert!((c.ball_pos[1] - c.ball_half_y).abs() < 1e-3, "shape {} hold y {} half {}", s, c.ball_pos[1], c.ball_half_y);
        // 越界夹紧
        c.set_ball_shape(99);
        assert_eq!(c.ball_shape, BALL_SHAPES - 1);
        c.set_ball_shape(-5);
        assert_eq!(c.ball_shape, 0);
    }
}

#[test]
fn all_ball_shapes_play_without_nan_or_stalling() {
    let me = GameCore::new();
    let _ = me;
    for s in 0..BALL_SHAPES {
        let mut c = GameCore::new();
        c.set_language(1);
        c.set_ball_shape(s);
        c.load_level(1, &mut NullHooks);
        c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
        assert_eq!(c.state, STATE_PLAYING, "shape {} launch", s);
        let mut scored = false;
        for _ in 0..(60 * 45) {
            let target = c.ball_pos[0].clamp(-2.8, 2.8);
            c.update(1.0 / 60.0, target, false, &mut NullHooks);
            assert!(c.ball_pos[0].is_finite() && c.ball_pos[1].is_finite() && c.ball_pos[2].is_finite(),
                "shape {} non finite ball", s);
            assert!(c.ball_pos[2] <= 1.5 && c.ball_pos[2] >= -12.5, "shape {} ball escaped z={}", s, c.ball_pos[2]);
            if c.score > 0 { scored = true; }
            if c.level > 1 { break; }
        }
        assert!(scored || c.level > 1, "shape {} never hit a brick in 45s (score {}, remaining {})", s, c.score, c.remaining);
    }
}

#[test]
fn mesh_floor_and_box_floor_are_swappable_mid_round() {
    let mut c = GameCore::new();
    assert!(!c.mesh_floor, "box floor is the default to preserve classic gameplay");
    assert_eq!(c.world.assets.meshes.len(), 0);
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    for _ in 0..30 { c.update(1.0 / 60.0, 0.0, false, &mut NullHooks); }
    let remaining = c.remaining;
    let score = c.score;
    let bodies_before_swap = c.world.body_count();
    c.set_mesh_floor(true);
    assert!(c.mesh_floor);
    assert!(c.world.assets.meshes.len() >= 1, "mesh floor asset must exist");
    assert_eq!(c.world.body_count(), bodies_before_swap, "floor swap keeps body count");
    assert_eq!(c.remaining, remaining);
    assert_eq!(c.score, score);
    for _ in 0..60 {
        c.update(1.0 / 60.0, c.ball_pos[0].clamp(-2.8, 2.8), false, &mut NullHooks);
        assert!(c.ball_pos.iter().all(|v| v.is_finite()));
    }
    let bodies_before_swap2 = c.world.body_count();
    c.set_mesh_floor(false);
    assert!(!c.mesh_floor);
    assert_eq!(c.world.body_count(), bodies_before_swap2);
}

#[test]
fn checkpoint_restore_is_bitwise_exact_for_new_shapes() {
    for s in [0, 3, 4, 5, 7, 8] {
        let mut c = GameCore::new();
        c.set_ball_shape(s);
        c.load_level(1, &mut NullHooks);
        c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
        for _ in 0..60 { c.update(1.0 / 60.0, c.ball_pos[0].clamp(-2.8, 2.8), false, &mut NullHooks); }
        assert!(c.save_checkpoint_now_for_test());
        // 前进 45 帧后回退
        let mut after_ref = Vec::new();
        for _ in 0..45 {
            c.update(1.0 / 60.0, c.ball_pos[0].clamp(-2.8, 2.8), false, &mut NullHooks);
            after_ref.push((c.ball_pos, c.score, c.remaining, c.world.bodies[c.world.body_index(c.ball_id()).unwrap()].vel));
        }
        assert!(c.restore_checkpoint(), "restore shape {} failed", s);
        assert_eq!(c.ball_shape, s, "checkpoint keeps shape");
        for k in 0..45 {
            c.update(1.0 / 60.0, c.ball_pos[0].clamp(-2.8, 2.8), false, &mut NullHooks);
            let (bp, sc, rem, vel) = after_ref[k];
            assert_eq!(c.ball_pos, bp, "shape {} frame {} pos diverged", s, k);
            assert_eq!(c.score, sc);
            assert_eq!(c.remaining, rem);
            let v = c.world.bodies[c.world.body_index(c.ball_id()).unwrap()].vel;
            assert_eq!(v.x.to_bits(), vel.x.to_bits());
            assert_eq!(v.y.to_bits(), vel.y.to_bits());
            assert_eq!(v.z.to_bits(), vel.z.to_bits());
        }
    }
}

#[test]
fn ccd_and_parallel_toggles_keep_simulation_finite() {
    let mut c = GameCore::new();
    c.set_parallel(true);
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    for _ in 0..180 {
        c.update(1.0 / 60.0, c.ball_pos[0].clamp(-2.8, 2.8), false, &mut NullHooks);
        assert!(c.ball_pos.iter().all(|v| v.is_finite()));
    }
    c.set_parallel(false);
    c.set_ball_ccd(false);
    c.set_ball_ccd(true);
    // 切换形状后 CCD 仅在球体上生效
    c.set_ball_shape(BALL_SHAPE_CYLINDER);
    let i = c.world.body_index(c.ball_id()).unwrap();
    assert!(!c.world.bodies[i].ccd_enabled);
    c.set_ball_shape(BALL_SHAPE_SPHERE);
    let i = c.world.body_index(c.ball_id()).unwrap();
    assert!(c.world.bodies[i].ccd_enabled);
}

#[test]
fn aim_guide_overlay_uses_raycast_and_produces_surface_dots() {
    let mut s = Session::new();
    let mut buf = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf);
    s.append_trail(&mut buf);
    s.append_overlays(&mut buf);
    let n_ready = buf[SURFACES_COUNT] as usize;
    assert!(n_ready >= 4 && n_ready <= MAX_SURFACES, "aim dots {}", n_ready);
    for i in 0..n_ready {
        let o = SURFACES_OFF + i * SURF_STRIDE;
        assert_eq!(buf[o + 3] as i32, 1, "aim guide uses sphere surface");
        for k in 0..16 { assert!(buf[o + k].is_finite()); }
    }
    // 关闭辅助线后不再输出
    s.set_aim_guide(false);
    let mut buf2 = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf2);
    s.append_trail(&mut buf2);
    s.append_overlays(&mut buf2);
    assert_eq!(buf2[SURFACES_COUNT], 0.0);
    // 发球后不再显示瞄准线
    s.set_aim_guide(true);
    s.on_touch(9.0, 18, true);
    s.tick(1.0 / 60.0, &mut NullHooks);
    s.pack_scene(&mut buf);
    s.append_trail(&mut buf);
    let before = buf[SURFACES_COUNT];
    s.append_overlays(&mut buf);
    assert_eq!(buf[SURFACES_COUNT], before, "aim guide only shows in READY");
}

#[test]
fn debug_lines_output_is_valid_and_scene_tail_shape_propagates() {
    let mut s = Session::new();
    s.set_ball_shape(BALL_SHAPE_CYLINDER);
    let mut buf = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf);
    assert!((buf[TAIL_POS + TAIL_BALL_SHAPE] - 4.0).abs() < 1e-5);
    let mut lines = vec![0.0f32; 16384];
    let n = s.debug_lines(&mut lines);
    assert!(n >= 6 * 6, "expected wireframe segments, got {}", n);
    assert_eq!(n % 6, 0);
    for v in &lines[..n] { assert!(v.is_finite()); }
    // 缓冲区过小时截断为整数条线段，不越界
    let mut small = vec![0.0f32; 5];
    let n2 = s.debug_lines(&mut small);
    assert!(n2 <= 5);
}
