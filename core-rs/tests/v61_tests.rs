use rime::body::BodyKind;
use rime::math::{Quat, Vec3};
use rime::shape::Shape;
use rime::world::World;
use rime_game::core::GameCore;
use rime_game::hooks::NullHooks;
use rime_game::types::{BALL_SHAPES, STATE_PLAYING};

#[test]
fn engine_110_ccd_covers_mesh_hull_and_compound_targets() {
    let idx: [u32; 6] = [0, 1, 2, 3, 4, 5];
    let verts: [f32; 18] = [
        -8.0, 0.0, -8.0, 8.0, 0.0, 8.0, 8.0, 0.0, -8.0,
        -8.0, 0.0, -8.0, -8.0, 0.0, 8.0, 8.0, 0.0, 8.0,
    ];
    let mut discrete = World::new();
    let mut ccd = World::new();
    for w in [&mut discrete, &mut ccd] {
        w.gravity = Vec3::ZERO;
        w.sleep_enabled = false;
        let mid = w.add_mesh_asset(&verts, &idx);
        w.add_mesh(mid, Vec3::ZERO, Quat::IDENTITY, BodyKind::Static);
        let pts = [
            Vec3::new(-0.05, -5.0, -5.0), Vec3::new(0.05, -5.0, -5.0),
            Vec3::new(-0.05, 5.0, -5.0), Vec3::new(0.05, 5.0, -5.0),
            Vec3::new(-0.05, -5.0, 5.0), Vec3::new(0.05, -5.0, 5.0),
            Vec3::new(-0.05, 5.0, 5.0), Vec3::new(0.05, 5.0, 5.0),
        ];
        let hid = w.add_hull_asset(&pts);
        w.add_hull(hid, 1000.0, Vec3::new(4.0, 1.0, 0.0), Quat::IDENTITY, BodyKind::Static);
        let cid = w.add_compound_asset(&[(
            Shape::Box { half: Vec3::new(0.05, 5.0, 5.0) },
            Vec3::ZERO,
            Quat::IDENTITY,
        )]);
        w.add_compound(cid, Vec3::new(0.05, 5.0, 5.0), 1000.0, Vec3::new(-4.0, 1.0, 0.0), Quat::IDENTITY, BodyKind::Static);
    }
    let db = discrete.add_sphere(0.2, 1.0, Vec3::new(0.0, 2.4, 0.0), BodyKind::Dynamic);
    let cb = ccd.add_sphere(0.2, 1.0, Vec3::new(0.0, 2.4, 0.0), BodyKind::Dynamic);
    let di = discrete.body_index(db).unwrap();
    let ci = ccd.body_index(cb).unwrap();
    for (w, i) in [(&mut discrete, di), (&mut ccd, ci)] {
        w.bodies[i].restitution = 1.0;
        w.bodies[i].linear_damping = 0.0;
        w.bodies[i].set_velocity(Vec3::new(0.0, -200.0, 0.0));
    }
    ccd.bodies[ci].ccd_enabled = true;
    for _ in 0..4 {
        discrete.step(1.0 / 60.0);
        ccd.step(1.0 / 60.0);
    }
    assert!(discrete.bodies[di].pos.y < -2.0);
    assert!(ccd.bodies[ci].pos.y > 0.0 && ccd.bodies[ci].vel.y > 0.0);
}

#[test]
fn mesh_floor_with_ccd_keeps_all_ball_shapes_finite() {
    for s in 0..BALL_SHAPES {
        let mut c = GameCore::new();
        c.set_ball_shape(s);
        c.set_mesh_floor(true);
        c.set_ball_ccd(true);
        c.load_level(1, &mut NullHooks);
        c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
        assert_eq!(c.state, STATE_PLAYING, "shape {} launch", s);
        for _ in 0..180 {
            c.update(1.0 / 60.0, c.ball_pos[0].clamp(-2.8, 2.8), false, &mut NullHooks);
            assert!(c.ball_pos.iter().all(|v| v.is_finite()), "shape {} non finite", s);
            assert!(c.ball_pos[2] <= 1.5 && c.ball_pos[2] >= -12.5, "shape {} escaped z={}", s, c.ball_pos[2]);
        }
    }
}
