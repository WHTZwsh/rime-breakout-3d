use rime_game::hooks::NullHooks;
use rime_game::session::{Session, FLOATS, MAX_PARTICLES, MAX_SURFACES, SURFACES_COUNT};
use rime_game::types::{STATE_GAME_OVER, STATE_READY};

#[test]
fn long_session_stays_finite_and_bounded() {
    let mut s = Session::new();
    let mut buf = vec![0.0f32; FLOATS];
    let mut pbuf = vec![0.0f32; MAX_PARTICLES * 12];
    let mut launched = false;
    let dt = 1.0 / 60.0;

    for frame in 0..60 * 60 * 10 {
        let target = s.core.ball_pos[0].clamp(-2.7, 2.7);
        s.on_touch(target * 9.0, 18, !launched);
        s.tick(dt, &mut NullHooks);
        launched = true;
        if s.core.state == STATE_READY || s.core.state == STATE_GAME_OVER {
            s.on_touch(target * 9.0, 18, true);
            s.tick(dt, &mut NullHooks);
        }
        s.pack_scene(&mut buf);
        s.append_trail(&mut buf);
        let np = s.particles.len().min(MAX_PARTICLES);
        unsafe {
            rime_game::ffi::rg_session_particles(
                &mut s as *mut Session,
                pbuf.as_mut_ptr(),
                MAX_PARTICLES as i32,
            );
        }
        assert_eq!(buf[SURFACES_COUNT] as usize <= MAX_SURFACES, true);
        assert_eq!(np <= MAX_PARTICLES, true);
        for (i, v) in buf.iter().enumerate() {
            assert!(v.is_finite(), "scene float {} non-finite at frame {}", i, frame);
        }
        for (i, v) in pbuf[..np * 12].iter().enumerate() {
            assert!(v.is_finite(), "particle float {} non-finite at frame {}", i, frame);
        }
    }
}

#[test]
fn ffi_rejects_non_positive_cap_and_short_buffers() {
    let mut s = Session::new();
    let mut buf = vec![0.0f32; FLOATS];
    unsafe {
        assert_eq!(rime_game::ffi::rg_session_particles(&mut s, buf.as_mut_ptr(), 0), 0);
        assert_eq!(rime_game::ffi::rg_session_particles(&mut s, buf.as_mut_ptr(), -1), 0);
        assert_eq!(rime_game::ffi::rg_core_get_bricks(rime_game::ffi::rg_session_core(&mut s), buf.as_mut_ptr(), -1), 0);
        assert_eq!(rime_game::ffi::rg_core_get_popups(rime_game::ffi::rg_session_core(&mut s), buf.as_mut_ptr(), -1), 0);
        // 过短缓冲区应直接返回而不越界写入
        rime_game::ffi::rg_session_pack_scene(&mut s, buf.as_mut_ptr(), 8);
        rime_game::ffi::rg_session_append_trail(&mut s, buf.as_mut_ptr(), 8);
        assert!(buf.iter().all(|v| *v == 0.0));
    }
}
