use rime_game::core::GameCore;
use rime_game::hooks::NullHooks;
use rime_game::level_gen;
use rime_game::session::{Session, FLOATS, SURFACES_COUNT, SURFACES_OFF};
use rime_game::types::*;

#[test]
fn level1_matches_java_reference() {
    let mut c = GameCore::new();
    assert_eq!(c.level, 1);
    assert_eq!(c.pattern_id, level_gen::PATTERN_WAVE, "第 1 关应为正弦光波，与 Java 版一致");
    assert_eq!(c.remaining, 22, "第 1 关砖块数应与 Java 版 22 一致");
    assert_eq!(c.bricks.len(), 22);
    assert_eq!(c.status_text(&mut NullHooks), "DRAG TO MOVE  ·  TAP TO LAUNCH");
    c.set_language(0);
    assert_eq!(c.status_text(&mut NullHooks), "拖动移动挡板  ·  点击发球");
    c.set_language(1);
    assert_eq!(c.status_text(&mut NullHooks), "DRAG TO MOVE  ·  TAP TO LAUNCH");
}

#[test]
fn launch_play_gameover_and_restart_works() {
    let mut c = GameCore::new();
    c.set_language(0);
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    assert_eq!(c.state, STATE_PLAYING, "点击发球后进入 PLAYING");

    let mut score_seen = false;
    for _ in 0..(60 * 90) {
        let target = c.ball_pos[0].clamp(-2.8, 2.8);
        c.update(1.0 / 60.0, target, false, &mut NullHooks);
        if c.score > 0 { score_seen = true; }
        assert!(c.ball_pos[0].is_finite() && c.ball_pos[2].is_finite());
        if c.level >= 2 { break; }
    }
    assert!(score_seen, "自动接球应能击中砖块得分");
    assert!(c.level >= 2 || c.lives < 3, "应推进关卡或掉球");

    // 强制把球放到界外触发掉球，直到 GAME_OVER
    c.load_level(1, &mut NullHooks);
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    for _ in 0..3 {
        if c.state == STATE_READY {
            c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
        }
        let bid = c.ball_id();
        if let Some(idx) = c.world.body_index(bid) {
            c.world.bodies[idx].pos = rime::Vec3::new(0.0, c.ball_pos[1], 2.0);
        }
        c.update(1.0 / 60.0, 0.0, false, &mut NullHooks);
    }
    assert_eq!(c.state, STATE_GAME_OVER, "球掉光后进入 GAME_OVER");
    c.update(1.0 / 60.0, 0.0, true, &mut NullHooks);
    assert_eq!(c.state, STATE_READY);
    assert_eq!(c.score, 0);
    assert_eq!(c.lives, 3);
}

#[test]
fn deterministic_replay() {
    let run = || {
        let mut c = GameCore::new();
        for i in 0..600 {
            let tx = ((i as f32 * 0.03).sin()) * 2.8;
            c.update(1.0 / 60.0, tx, i == 5, &mut NullHooks);
        }
        (c.score, c.lives, c.level, c.paddle_x, c.ball_pos)
    };
    assert_eq!(run(), run(), "两次相同输入序列必须完全一致");
}

#[test]
fn paddle_trail_gating_and_toggle() {
    let mut s = Session::new();
    let mut out = vec![0.0f32; FLOATS];
    // 静止挡板不应产生残影
    for _ in 0..40 { s.tick(1.0 / 60.0, &mut NullHooks); }
    s.pack_scene(&mut out);
    s.append_trail(&mut out);
    assert_eq!(out[SURFACES_COUNT], 0.0, "静止时无残影");

    // 单向快速滑动应产生残影
    let mut max_surf = 0usize;
    for i in 0..30 {
        let target = -2.8 + i as f32 * 0.25;
        let f = (target / TOUCH_WORLD_HALF + 1.0) * 0.5;
        s.on_touch(f * 1000.0, 1000, false);
        s.tick(1.0 / 60.0, &mut NullHooks);
        s.pack_scene(&mut out);
        s.append_trail(&mut out);
        max_surf = max_surf.max(out[SURFACES_COUNT] as usize);
        for k in 0..out[SURFACES_COUNT] as usize {
            let o = SURFACES_OFF + k * 16;
            assert!(out[o].is_finite());
            assert!((0.0..1.0).contains(&out[o + 13]), "残影 alpha 应在 (0,1): {}", out[o + 13]);
        }
    }
    assert!(max_surf >= 3, "高速滑动应产生多层残影, got {}", max_surf);

    s.set_paddle_trail(false);
    s.pack_scene(&mut out);
    s.append_trail(&mut out);
    assert_eq!(out[SURFACES_COUNT], 0.0, "关闭残影后无残影");
}

#[test]
fn endless_levels_32_distinct_and_valid() {
    let mut seen = std::collections::HashSet::new();
    let mut all_mask = 0u32;
    for lv in 1..=32 {
        let a = level_gen::archetype_for_level(lv);
        all_mask |= 1 << a;
        let mut c = GameCore::new();
        c.load_level(lv, &mut NullHooks);
        assert!(c.remaining >= 15 && c.remaining <= 54, "关卡 {} 砖块数异常 {}", lv, c.remaining);
        let key: Vec<(i32, i32, i32)> = c.bricks.iter().map(|b| (b.col, b.row, b.hp)).collect();
        seen.insert(key);
    }
    assert_eq!(all_mask, 0xFF, "每 8 关覆盖全部 8 种母版");
    assert!(seen.len() >= 24, "前 32 关布局应保持高度多样，实际 {} 种", seen.len());
}
