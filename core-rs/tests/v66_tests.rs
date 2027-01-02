use rime_game::session::{Session, FLOATS, TAIL_POS, TAIL_SPECULAR};
use rime_game::types::*;

fn scene(s: &Session) -> Vec<f32> {
    let mut buf = vec![0.0f32; FLOATS];
    s.pack_scene(&mut buf);
    buf
}

#[test]
fn specular_clamps_and_packs_scene_tail() {
    let mut s = Session::new();
    assert!((s.specular - SPEC_DEFAULT).abs() < 1e-6);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_SPECULAR] - SPEC_DEFAULT).abs() < 1e-5);

    s.set_specular(1.7);
    assert!((s.specular - 1.7).abs() < 1e-5);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_SPECULAR] - 1.7).abs() < 1e-5);

    s.set_specular(-3.0);
    assert_eq!(s.specular, SPEC_MIN);
    s.set_specular(9.0);
    assert_eq!(s.specular, SPEC_MAX);
    s.set_specular(f32::NAN);
    assert_eq!(s.specular, SPEC_MAX);

    s.set_specular(0.5);
    let buf = scene(&s);
    assert!((buf[TAIL_POS + TAIL_SPECULAR] - 0.5).abs() < 1e-5);
}
