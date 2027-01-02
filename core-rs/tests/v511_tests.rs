use rime_game::hooks::NullHooks;
use rime_game::session::{
    Session, FLOATS, TAIL_POS, TAIL_BALL_B, TAIL_BALL_G, TAIL_BALL_R, TAIL_BALL_RADIUS, TAIL_BALL_SHAPE,
};
use rime_game::types::{
    BALL_COLOR_DEFAULT, BALL_RADIUS, BALL_RADIUS_MAX, BALL_RADIUS_MIN, STATE_PLAYING,
};

fn ball_radius_of(core: &rime_game::GameCore) -> f32 {
    let i = core.world.body_index(core.ball_id()).unwrap();
    match core.world.bodies[i].shape {
        rime::Shape::Sphere { radius } => radius,
        _ => panic!("ball must be a sphere"),
    }
}

#[test]
fn ball_radius_change_updates_physics_and_holds_position() {
    let mut c = rime_game::GameCore::new();
    assert!((c.ball_radius - BALL_RADIUS).abs() < 1e-6);
    assert!((ball_radius_of(&c) - BALL_RADIUS).abs() < 1e-6);
    let mass0 = {
        let i = c.world.body_index(c.ball_id()).unwrap();
        c.world.bodies[i].mass
    };

    c.set_ball_radius(0.42);
    assert!((c.ball_radius - 0.42).abs() < 1e-6);
    assert!((ball_radius_of(&c) - 0.42).abs() < 1e-6);
    let (pos_y, mass1) = {
        let i = c.world.body_index(c.ball_id()).unwrap();
        (c.world.bodies[i].pos.y, c.world.bodies[i].mass)
    };
    assert!((pos_y - 0.42).abs() < 1e-4, "held ball should rest on floor, got {}", pos_y);
    assert!(mass1 > mass0, "larger ball should have larger mass");

    // 越界值须被夹紧
    c.set_ball_radius(9.0);
    assert!((c.ball_radius - BALL_RADIUS_MAX).abs() < 1e-6);
    c.set_ball_radius(0.01);
    assert!((c.ball_radius - BALL_RADIUS_MIN).abs() < 1e-6);
    c.set_ball_radius(f32::NAN);
    assert!((c.ball_radius - BALL_RADIUS_MIN).abs() < 1e-6);

    // 游玩中改半径：保持当前状态与进度，球心不得低于新半径
    c.load_level(1, &mut NullHooks);
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    assert_eq!(c.state, STATE_PLAYING);
    let bricks_before = c.remaining;
    c.set_ball_radius(0.35);
    assert_eq!(c.state, STATE_PLAYING, "changing radius must not reset the round");
    assert_eq!(c.remaining, bricks_before);
    assert!((c.ball_radius - 0.35).abs() < 1e-6);
    assert!(c.ball_pos[1] >= 0.35 - 1e-4, "ball center should be lifted above floor");
}

#[test]
fn ball_appearance_propagates_to_scene_tail() {
    let mut s = Session::new();
    let mut buf = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf);
    assert!((buf[TAIL_POS + TAIL_BALL_RADIUS] - BALL_RADIUS).abs() < 1e-5);
    assert!(buf[TAIL_POS + TAIL_BALL_SHAPE].abs() < 1e-6);
    assert!((buf[TAIL_POS + TAIL_BALL_R] - BALL_COLOR_DEFAULT[0]).abs() < 1e-5);
    assert!((buf[TAIL_POS + TAIL_BALL_G] - BALL_COLOR_DEFAULT[1]).abs() < 1e-5);
    assert!((buf[TAIL_POS + TAIL_BALL_B] - BALL_COLOR_DEFAULT[2]).abs() < 1e-5);

    s.set_ball_radius(0.36);
    s.set_ball_shape(2);
    s.set_ball_color(0.95, 0.20, 0.35);
    s.pack_scene(&mut buf);
    assert!((buf[TAIL_POS + TAIL_BALL_RADIUS] - 0.36).abs() < 1e-5);
    assert!((buf[TAIL_POS + TAIL_BALL_SHAPE] - 2.0).abs() < 1e-5);
    assert!((buf[TAIL_POS + TAIL_BALL_R] - 0.95).abs() < 1e-5);
    assert!((buf[TAIL_POS + TAIL_BALL_G] - 0.20).abs() < 1e-5);
    assert!((buf[TAIL_POS + TAIL_BALL_B] - 0.35).abs() < 1e-5);

    // 形状编号越界夹紧，纯黑颜色回退默认
    s.set_ball_shape(99);
    s.set_ball_shape(-3);
    assert_eq!(s.ball_shape, 0);
    s.set_ball_shape(3);
    assert_eq!(s.ball_shape, 3);
    s.set_ball_shape(9);
    assert_eq!(s.ball_shape, 9);
    s.set_ball_shape(10);
    assert_eq!(s.ball_shape, 9);
    s.set_ball_color(0.0, 0.0, 0.0);
    assert!((s.ball_color[0] - BALL_COLOR_DEFAULT[0]).abs() < 1e-6);
    s.set_ball_color(2.0, -1.0, 0.5);
    assert!((s.ball_color[0] - 1.0).abs() < 1e-6);
    assert!((s.ball_color[1] - 0.0).abs() < 1e-6);
    assert!((s.ball_color[2] - 0.5).abs() < 1e-6);
}
