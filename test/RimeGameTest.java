import com.rimebreakout.GameCore;
import com.rimebreakout.GameSession;
import com.rimebreakout.LevelGenerator;
import com.rimebreakout.UpdateChecker;
import com.rimebreakout.mod.ModManifest;
import com.rimebreakout.mod.ModRuntime;

import java.io.File;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class RimeGameTest {
    private static boolean finite(float v) {
        return !Float.isNaN(v) && !Float.isInfinite(v);
    }

    private static void play(GameCore game, long seed, int maxFrames, boolean track, int targetLevel, boolean expectGameOver) {
        int frames = 0;
        int startLevel = game.level;
        float minY = 10f;
        float maxY = -10f;
        while (frames < maxFrames) {
            float target;
            if (track) {
                target = game.ballPos[0];
            } else {
                target = game.ballPos[0] > 0f ? -3.4f : 3.4f;
            }
            boolean action = game.state == GameCore.STATE_READY;
            game.update(1f / 60f, target, action);
            frames++;
            if (game.state == GameCore.STATE_PLAYING) {
                minY = Math.min(minY, game.ballPos[1]);
                maxY = Math.max(maxY, game.ballPos[1]);
            }
            if (!finite(game.ballPos[0]) || !finite(game.ballPos[1]) || !finite(game.ballPos[2])) {
                throw new AssertionError("ball position NaN/Inf at frame " + frames);
            }
            if (game.state == GameCore.STATE_GAME_OVER) {
                if (!expectGameOver) throw new AssertionError("unexpected game over at frame " + frames + " level=" + game.level + " score=" + game.score);
                System.out.printf("game over reached after %.1fs, score=%d, level=%d, bricksLeft=%d%n", frames / 60f, game.score, game.level, game.remaining);
                return;
            }
            if (!expectGameOver && game.level >= targetLevel) {
                System.out.printf("cleared levels up to %d in %.1fs, score=%d, lives=%d, ballY=[%.3f, %.3f]%n", game.level, frames / 60f, game.score, game.lives, minY, maxY);
                return;
            }
        }
        throw new AssertionError("goal not reached: state=" + game.state + " level=" + game.level + " remaining=" + game.remaining + " score=" + game.score + " ball=" + game.ballPos[0] + "," + game.ballPos[1] + "," + game.ballPos[2]);
    }

    private static void testSettings() {
        GameCore g = new GameCore();
        g.setLanguage(1);
        if (!g.hudText().startsWith("SCORE")) throw new AssertionError("en hud: " + g.hudText());
        if (!g.statusText().contains("TAP TO LAUNCH")) throw new AssertionError("en status: " + g.statusText());
        g.setLanguage(0);
        if (!g.hudText().startsWith("分数")) throw new AssertionError("zh hud: " + g.hudText());
        if (!g.statusText().contains("点击发球")) throw new AssertionError("zh status: " + g.statusText());
        g.setSensitivity(2.0f);
        float tx = g.mapTouch(0.75f);
        if (Math.abs(tx - 2.9f) > 1e-4f) throw new AssertionError("mapTouch high " + tx);
        g.setSensitivity(0.5f);
        tx = g.mapTouch(0.75f);
        if (Math.abs(tx - 1.0875f) > 1e-3f) throw new AssertionError("mapTouch low " + tx);
        g.setSensitivity(5.0f);
        if (Math.abs(g.sensitivity - 2.5f) > 1e-4f) throw new AssertionError("clamp high " + g.sensitivity);
        g.setSensitivity(0.1f);
        if (Math.abs(g.sensitivity - 0.5f) > 1e-4f) throw new AssertionError("clamp low " + g.sensitivity);
        g.setSensitivity(1.0f);
        if (Math.abs(g.paddleMaxSpeed() - 28.0f) > 1e-4f) throw new AssertionError("speed " + g.paddleMaxSpeed());
        float x0 = g.paddleX;
        g.update(1f / 60f, 2.0f, false);
        float step1 = g.paddleX - x0;
        if (Math.abs(step1 - 28f / 60f) > 0.01f) throw new AssertionError("paddle step " + step1);
        for (int i = 0; i < 8; i++) g.update(1f / 60f, 2.0f, false);
        if (Math.abs(g.paddleX - 2.0f) > 0.01f) throw new AssertionError("paddle settle " + g.paddleX);
        g.setSensitivity(2.5f);
        float before = g.paddleX;
        g.update(1f / 60f, -2.9f, false);
        float fast = before - g.paddleX;
        if (Math.abs(fast - 49f / 60f) > 0.02f) throw new AssertionError("fast step " + fast);
        GameCore def = new GameCore();
        if (!def.hudText().startsWith("SCORE")) throw new AssertionError("default language should be English: " + def.hudText());
        System.out.printf("settings OK: default=en, zh/en strings, mapTouch, clamp, paddle 28/49 m/s (steps %.3f / %.3f m)%n", step1, fast);
    }


    private static void testParticleCap() {
        GameSession s = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
        });
        GameCore g = s.core;
        g.setSensitivity(2.5f);
        boolean spawned = false;
        for (int frame = 0; frame < 60 * 600 && g.state != GameCore.STATE_GAME_OVER; frame++) {
            boolean action = g.state == GameCore.STATE_READY;
            g.update(1f / 60f, g.ballPos[0], action);
            s.tick(1f / 60f);
            if (s.particles.size() > GameSession.MAX_PARTICLES) {
                throw new AssertionError("particle list unbounded: " + s.particles.size());
            }
            if (s.particles.size() > 0) spawned = true;
        }
        if (!spawned) throw new AssertionError("no particles spawned during play");
        if (g.state != GameCore.STATE_GAME_OVER) throw new AssertionError("did not reach game over");
        float[] scene = new float[GameSession.SCENE_FLOATS];
        s.packScene(scene);
        int np = (int) scene[9];
        if (np != s.particles.size()) throw new AssertionError("packed " + np + " vs list " + s.particles.size());
        if (np > GameSession.MAX_PARTICLES) throw new AssertionError("packed over cap: " + np);
        if (np > 0) {
            int lastOff = GameSession.SCENE_PARTICLES_OFF + (np - 1) * 8;
            GameSession.Particle newest = s.particles.get(np - 1);
            if (scene[lastOff] != newest.x || scene[lastOff + 1] != newest.y) throw new AssertionError("packed particle mismatch");
        }
        System.out.println("particle cap OK: max=" + GameSession.MAX_PARTICLES + " packed=" + np);
    }

    private static void testSession() {
        final String[] last = new String[2];
        GameSession s = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
                last[0] = hud;
                last[1] = status;
            }
        });
        s.tick(1f / 60f);
        if (last[0] == null || !last[0].startsWith("SCORE") || !last[1].contains("TAP TO LAUNCH")) {
            throw new AssertionError("hud/status not pushed: " + last[0] + " | " + last[1]);
        }
        if (s.core.state != GameCore.STATE_READY || s.core.bricks.size() < LevelGenerator.MIN_BRICKS
                || s.core.bricks.size() > LevelGenerator.MAX_ROWS * LevelGenerator.COLS) throw new AssertionError("initial state");
        s.onTouch(750f, 1000, true);
        for (int i = 0; i < 6 && s.core.state == GameCore.STATE_READY; i++) {
            s.tick(1f / 60f);
        }
        if (s.core.state != GameCore.STATE_PLAYING) throw new AssertionError("should be playing after launch, state=" + s.core.state);
        for (int i = 0; i < 24; i++) {
            s.tick(1f / 60f);
            if (s.core.state != GameCore.STATE_PLAYING) break;
        }
        float[] scene = new float[GameSession.SCENE_FLOATS];
        s.packScene(scene);
        if (scene[0] != s.core.ballPos[0] || scene[1] != s.core.ballPos[1] || scene[2] != s.core.ballPos[2]) throw new AssertionError("ball scene mismatch");
        if (scene[3] != s.core.ballRot[0] || scene[6] != s.core.ballRot[3]) throw new AssertionError("quat scene mismatch");
        if (Math.abs(scene[7] - s.core.paddleX) > 1e-6f) throw new AssertionError("paddle mismatch");
        if (scene[7] < 1.0f) throw new AssertionError("paddle did not follow touch: " + scene[7]);
        int nb = s.core.bricks.size();
        if ((int) scene[8] != nb) throw new AssertionError("brick count " + scene[8] + " vs " + nb);
        for (int i = 0; i < nb; i++) {
            GameCore.Brick b = s.core.bricks.get(i);
            int o = GameSession.SCENE_BRICKS_OFF + i * GameSession.SCENE_BRICK_STRIDE;
            if (scene[o] != b.x || scene[o + 1] != b.y || scene[o + 2] != b.z || (int) scene[o + 3] != b.hp
                    || scene[o + 4] != b.r || scene[o + 5] != b.g || scene[o + 6] != b.b) throw new AssertionError("brick data mismatch " + i);
        }
        int np = Math.min(s.particles.size(), GameSession.MAX_PARTICLES);
        if ((int) scene[9] != np) throw new AssertionError("particle count " + scene[9] + " vs " + np);
        s.setPaused(true);
        float bx = s.core.ballPos[0];
        for (int i = 0; i < 30; i++) s.tick(1f / 60f);
        if (s.core.ballPos[0] != bx) throw new AssertionError("paused session moved ball");
        s.setPaused(false);
        System.out.printf("session OK: state=%d bricks=%d particles=%d paddle=%.3f sceneFloats=%d%n", s.core.state, nb, np, scene[7], GameSession.SCENE_FLOATS);
    }

    private static long layoutSignature(GameCore g) {
        long sig = 0x9E3779B97F4A7C15L;
        for (GameCore.Brick b : g.bricks) {
            long cell = 1L << (b.row * LevelGenerator.COLS + b.col);
            sig ^= cell * (0x9E3779B1L + b.hp * 131L);
        }
        return sig;
    }

    private static void testBrickLayout() {
        GameCore g = new GameCore();
        Set<Long> signatures = new HashSet<>();
        Set<Integer> archetypes = new HashSet<>();
        Set<Integer> colors = new HashSet<>();
        GameCore again = new GameCore();
        int[] deepLevels = {1, 2, 3, 4, 5, 6, 7, 8, 16, 33, 50, 100, 500, 1000};
        for (int lv = 1; lv <= 32; lv++) {
            g.loadLevel(lv);
            if (g.remaining < LevelGenerator.MIN_BRICKS || g.remaining > LevelGenerator.MAX_ROWS * LevelGenerator.COLS
                    || g.remaining > GameSession.MAX_BRICKS || g.bricks.size() != g.remaining || g.totalBricks != g.remaining) {
                throw new AssertionError("level " + lv + " brick count " + g.remaining);
            }
            boolean[][] present = new boolean[LevelGenerator.MAX_ROWS][LevelGenerator.COLS];
            for (GameCore.Brick b : g.bricks) {
                if (b.row < 0 || b.row >= LevelGenerator.MAX_ROWS || b.col < 0 || b.col >= LevelGenerator.COLS) {
                    throw new AssertionError("grid index out of range " + b.row + "," + b.col);
                }
                if (present[b.row][b.col]) throw new AssertionError("duplicate brick " + b.row + "," + b.col);
                present[b.row][b.col] = true;
                float ex = LevelGenerator.START_X + b.col * LevelGenerator.STEP_X;
                float ez = LevelGenerator.START_Z - b.row * LevelGenerator.STEP_Z;
                if (Math.abs(b.x - ex) > 1e-4f || Math.abs(b.z - ez) > 1e-4f || b.z < -9.5f || b.z > -5.0f) {
                    throw new AssertionError("brick pos off grid: " + b.x + "," + b.z);
                }
                if (!finite(b.r) || !finite(b.g) || !finite(b.b)) throw new AssertionError("bad brick color");
                if (b.r < 0f || b.r > 1f || b.g < 0f || b.g > 1f || b.b < 0f || b.b > 1f) throw new AssertionError("color range");
                if (b.hp < 1 || b.hp > LevelGenerator.MAX_HP || b.maxHp != b.hp) throw new AssertionError("bad hp " + b.hp);
                int key = ((int) (b.r * 255f) << 16) | ((int) (b.g * 255f) << 8) | (int) (b.b * 255f);
                colors.add(key);
            }
            if (lv <= 8) archetypes.add(g.patternId);
            if (lv <= 32) signatures.add(layoutSignature(g));
            // 同一关卡号在不同实例中必须完全一致（确定性生成）
            again.loadLevel(lv);
            if (layoutSignature(again) != layoutSignature(g) || again.patternId != g.patternId) {
                throw new AssertionError("procedural layout not deterministic at lv=" + lv);
            }
        }
        for (int lv : deepLevels) {
            g.loadLevel(lv);
            if (g.remaining < LevelGenerator.MIN_BRICKS || g.patternId < 0 || g.patternId >= LevelGenerator.PATTERN_COUNT) {
                throw new AssertionError("deep endless level failed lv=" + lv + " bricks=" + g.remaining);
            }
        }
        if (archetypes.size() != LevelGenerator.PATTERN_COUNT) {
            throw new AssertionError("expected all 8 archetypes in first 8 levels, got " + archetypes.size());
        }
        if (signatures.size() < 26) throw new AssertionError("procedural layouts too repetitive: " + signatures.size() + "/32");
        if (colors.size() < 30) throw new AssertionError("procedural colors too uniform: " + colors.size());
        g.loadLevel(1);
        g.language = 1;
        if (!g.hudText().contains("∞")) throw new AssertionError("endless HUD marker missing: " + g.hudText());
        g.language = 0;
        if (!g.hudText().contains("∞")) throw new AssertionError("endless ZH HUD marker missing: " + g.hudText());
        g.state = GameCore.STATE_LEVEL_CLEAR;
        g.level = 3;
        String st = g.statusText();
        if (!st.contains("下一关")) throw new AssertionError("next pattern preview missing: " + st);
        System.out.printf("brick layout OK: procedural 8 archetypes, 32-level distinct=%d/32, colors=%d, endless levels 100/500/1000 OK%n",
                signatures.size(), colors.size());
    }

    private static int countTrailSurfaces(float[] scene) {
        int n = (int) scene[com.rimebreakout.mod.Scene.SURFACES_COUNT];
        int cnt = 0;
        for (int i = 0; i < n; i++) {
            int o = com.rimebreakout.mod.Scene.SURFACES_OFF + i * com.rimebreakout.mod.Scene.SURF_STRIDE;
            float alpha = scene[o + 13];
            if (alpha > 0f && alpha < 0.999f) {
                if ((int) scene[o + 3] != com.rimebreakout.mod.Scene.SHAPE_BOX) throw new AssertionError("trail shape not box");
                cnt++;
            }
        }
        return cnt;
    }

    private static void testPaddleTrail() {
        GameSession s = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
        });
        float[] scene = new float[GameSession.SCENE_FLOATS];
        // 静止时：不产生残影
        for (int i = 0; i < 30; i++) {
            s.tick(1f / 60f);
            s.packScene(scene);
        }
        if (countTrailSurfaces(scene) != 0) throw new AssertionError("trail should be empty when paddle stationary");

        // 预置挡板到左侧 -2.8 并停稳清空历史，再单向加速滑向 +2.8
        for (int i = 0; i < 30; i++) {
            float f = (-2.8f / GameCore.TOUCH_WORLD_HALF + 1f) * 0.5f;
            s.onTouch(f * 1000f, 1000, false);
            s.tick(1f / 60f);
        }
        // 先让挡板从 -2.8 单向加速滑向 +2.8：所有残影必须严格落在本体左侧（运动后方）
        int maxSeen = 0;
        float minAlpha = 1f, maxAlpha = 0f;
        for (int i = 0; i < 22; i++) {
            float target = -2.8f + i * 0.3f;
            float f = (target / GameCore.TOUCH_WORLD_HALF + 1f) * 0.5f;
            s.onTouch(f * 1000f, 1000, false);
            s.tick(1f / 60f);
            s.packScene(scene);
            int cnt = countTrailSurfaces(scene);
            maxSeen = Math.max(maxSeen, cnt);
            int sc = (int) scene[com.rimebreakout.mod.Scene.SURFACES_COUNT];
            for (int k = 0; k < sc; k++) {
                int o = com.rimebreakout.mod.Scene.SURFACES_OFF + k * com.rimebreakout.mod.Scene.SURF_STRIDE;
                float gx = scene[o];
                float alpha = scene[o + 13];
                if (!finite(gx) || Math.abs(gx) > GameCore.PADDLE_LIMIT + 0.01f) {
                    throw new AssertionError("trail x invalid: " + gx);
                }
                if (gx > s.core.paddleX + 1e-3f) {
                    throw new AssertionError("trail should lag behind rightward motion: ghost=" + gx + " paddle=" + s.core.paddleX);
                }
                minAlpha = Math.min(minAlpha, alpha);
                maxAlpha = Math.max(maxAlpha, alpha);
            }
        }
        if (maxSeen < 3) throw new AssertionError("expected paddle trail ghosts during fast slide, max=" + maxSeen);

        // 高速往复滑动压力测试：残影数量与坐标始终有界合法
        for (int i = 0; i < 120; i++) {
            float target = ((i / 9) % 2 == 0) ? 2.85f : -2.85f;
            float f = (target / GameCore.TOUCH_WORLD_HALF + 1f) * 0.5f;
            s.onTouch(f * 1000f, 1000, false);
            s.tick(1f / 60f);
            s.packScene(scene);
            int sc = (int) scene[com.rimebreakout.mod.Scene.SURFACES_COUNT];
            if (sc > com.rimebreakout.mod.Scene.MAX_SURFACES) throw new AssertionError("surface overflow");
            for (int k = 0; k < sc; k++) {
                int o = com.rimebreakout.mod.Scene.SURFACES_OFF + k * com.rimebreakout.mod.Scene.SURF_STRIDE;
                if (!finite(scene[o]) || Math.abs(scene[o]) > GameCore.PADDLE_LIMIT + 0.01f) {
                    throw new AssertionError("trail x off board during oscillation: " + scene[o]);
                }
            }
        }

        // 关闭开关后：滑动也不产生残影
        s.setPaddleTrail(false);
        for (int i = 0; i < 30; i++) {
            float target = (i % 2 == 0) ? -2.8f : 2.8f;
            float f = (target / GameCore.TOUCH_WORLD_HALF + 1f) * 0.5f;
            s.onTouch(f * 1000f, 1000, false);
            s.tick(1f / 60f);
            s.packScene(scene);
            if (countTrailSurfaces(scene) != 0) throw new AssertionError("trail still present after disabling");
        }
        s.setPaddleTrail(true);
        System.out.printf("paddle trail OK: maxGhosts=%d alpha=[%.3f, %.3f], toggle off/on OK%n", maxSeen, minAlpha, maxAlpha);
    }

    private static void testUpdateChecker() {
        if (UpdateChecker.compareVersions("1.10", "1.9") != 1) throw new AssertionError("1.10 > 1.9");
        if (UpdateChecker.compareVersions("v2.0", "1.99") != 1) throw new AssertionError("2.0 > 1.99");
        if (UpdateChecker.compareVersions("1.5", "v1.5") != 0) throw new AssertionError("1.5 == v1.5");
        if (UpdateChecker.compareVersions("1.4", "1.5") != -1) throw new AssertionError("1.4 < 1.5");
        int[] p = UpdateChecker.parseVersion("v1.15.2-beta");
        if (p[0] != 1 || p[1] != 15 || p[2] != 2) throw new AssertionError("parseVersion");
        String json = "{\"tag_name\":\"v1.6\",\"html_url\":\"https://github.com/WHTZwsh/rime-breakout-3d/releases/tag/v1.6\",\"assets\":[{\"name\":\"src.zip\",\"browser_download_url\":\"https://x/rime-source.zip\"},{\"name\":\"RimeBreakout3D.apk\",\"browser_download_url\":\"https://x/RimeBreakout3D.apk\"}]}";
        UpdateChecker.Result r = UpdateChecker.parseLatestRelease(json, "1.5");
        if (!r.ok || !r.hasUpdate) throw new AssertionError("expected update");
        if (!"1.6".equals(r.latestVersion)) throw new AssertionError("latest " + r.latestVersion);
        if (r.apkUrl == null || !r.apkUrl.endsWith("RimeBreakout3D.apk")) throw new AssertionError("apk " + r.apkUrl);
        if (r.releaseUrl == null || !r.releaseUrl.contains("/releases/tag/v1.6")) throw new AssertionError("releaseUrl " + r.releaseUrl);
        UpdateChecker.Result same = UpdateChecker.parseLatestRelease(json, "1.6");
        if (!same.ok || same.hasUpdate) throw new AssertionError("same version marked update");
        UpdateChecker.Result bad = UpdateChecker.parseLatestRelease("{\"message\":\"rate limited\"}", "1.5");
        if (bad.ok) throw new AssertionError("malformed json should fail");
        if (!"v3.4".equals(UpdateChecker.parseTagFromUrl("https://github.com/WHTZwsh/rime-breakout-3d/releases/tag/v3.4"))) throw new AssertionError("parseTagFromUrl basic");
        if (!"v3.4".equals(UpdateChecker.parseTagFromUrl("https://github.com/WHTZwsh/rime-breakout-3d/releases/tag/v3.4?foo=1#bar"))) throw new AssertionError("parseTagFromUrl query/fragment");
        if (UpdateChecker.parseTagFromUrl("https://api.github.com/repos/a/b/releases/latest") != null) throw new AssertionError("api url should not yield tag");
        if (!"https://github.com/WHTZwsh/rime-breakout-3d/releases/latest".equals(
                UpdateChecker.webLatestUrl("https://api.github.com/repos/WHTZwsh/rime-breakout-3d/releases/latest", "https://fallback"))) throw new AssertionError("webLatestUrl");
        System.out.println("update checker OK: compareVersions, parseVersion, release parse, apk asset, web fallback parse");
    }

    private static void testSessionExtras() {
        GameSession s = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
        });
        if (!s.lighting) throw new AssertionError("lighting should default to on");
        s.setLighting(false);
        if (s.lighting) throw new AssertionError("lighting toggle failed");
        s.setLighting(true);
        if (!s.lighting) throw new AssertionError("lighting restore failed");
        float[] scene = new float[GameSession.SCENE_FLOATS];
        s.packScene(scene);
        if (scene[com.rimebreakout.mod.Scene.SURFACES_COUNT] != 0f) throw new AssertionError("scene should start with no surfaces");
        int tail = com.rimebreakout.mod.Scene.TAIL_POS;
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_GLOW] - 1f) > 1e-6f) throw new AssertionError("default scene glow");
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_TOP] - 0.008f) > 1e-6f) throw new AssertionError("default bg top");
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_BOTTOM + 2] - 0.10f) > 1e-6f) throw new AssertionError("default bg bottom");
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_VIGNETTE] - 1f) > 1e-6f) throw new AssertionError("default vignette");
        s.setLighting(false);
        s.packScene(scene);
        if (scene[tail + com.rimebreakout.mod.Scene.TAIL_GLOW] != 0f) throw new AssertionError("glow should follow lighting");
        System.out.println("session extras OK: lighting toggle, scene tail defaults=" + GameSession.SCENE_FLOATS);
    }

    private static ModRuntime freshMods(String tag) {
        File dir = new File("/tmp/rime-test-" + tag + "-" + System.nanoTime());
        ModRuntime rt = new ModRuntime(dir);
        rt.loadAll();
        return rt;
    }

    private static void testMods() throws java.io.IOException {
        try {
            ModManifest mf = ModManifest.parse("id = demo_mod\nname = Demo\nversion = 1.2\npriority = 5\n"
                    + "declare {\n  settings.toggle#on { label = On default = true }\n  settings.slider#gain { label = Gain min = 0 max = 4 step = 0.5 default = 2 }\n  settings.choice#pal { label = Palette options = [\"red\", \"blue\"] default = 0 }\n  settings.button#go { label = Go }\n}\n");
            if (!mf.id.equals("demo_mod") || mf.declarations.size() != 4 || mf.priority != 5) throw new AssertionError("manifest parse");
            String key0 = mf.declarations.get(0).hook + "#" + mf.declarations.get(0).name;
            if (!key0.equals("settings.toggle#on")) throw new AssertionError("decl key " + key0);
            if (!mf.declarations.get(2).nodes.containsKey("options")) throw new AssertionError("options node");
            try {
                ModManifest.parse("name = noid\n");
                throw new AssertionError("missing id should fail");
            } catch (ModManifest.ParseError expected) {
            }
        } catch (ModManifest.ParseError e) {
            throw new AssertionError(e);
        }
        ModRuntime rt = freshMods("a");
        if (rt.mods().size() != 2) throw new AssertionError("builtin mods " + rt.mods().size());
        ModRuntime.Mod aurora = rt.byId("aurora_arena");
        ModRuntime.Mod combo = rt.byId("neon_combo");
        if (aurora == null || combo == null || aurora.failed || combo.failed) throw new AssertionError("builtin load failed: " + (aurora == null ? "null" : aurora.error) + " / " + (combo == null ? "null" : combo.error));
        if (rt.settingsFor("aurora_arena").size() != 4) throw new AssertionError("aurora settings");
        if (rt.settingsFor("neon_combo").size() != 5) throw new AssertionError("combo settings " + rt.settingsFor("neon_combo").size());
        if (!"极光青".equals(rt.getSetting("aurora_arena", "aurora_palette"))) throw new AssertionError("default palette");
        rt.setSetting("aurora_arena", "aurora_rings", 99.0);
        if (!Double.valueOf(8.0).equals(rt.getSetting("aurora_arena", "aurora_rings"))) throw new AssertionError("slider clamp " + rt.getSetting("aurora_arena", "aurora_rings"));
        rt.setSetting("aurora_arena", "aurora_rings", 3.33);
        if (!Double.valueOf(3.0).equals(rt.getSetting("aurora_arena", "aurora_rings"))) throw new AssertionError("slider step " + rt.getSetting("aurora_arena", "aurora_rings"));
        rt.setSetting("aurora_arena", "aurora_palette", "no-such");
        if (!"极光青".equals(rt.getSetting("aurora_arena", "aurora_palette"))) throw new AssertionError("choice fallback");

        GameSession s = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
        });
        rt.bind(s);
        s.attachMods(rt);
        float[] scene = new float[GameSession.SCENE_FLOATS];
        s.tick(1f / 60f);
        s.packScene(scene);
        if (scene[com.rimebreakout.mod.Scene.SURFACES_COUNT] != 3f) throw new AssertionError("aurora rings 3 got " + scene[com.rimebreakout.mod.Scene.SURFACES_COUNT]);
        int tail = com.rimebreakout.mod.Scene.TAIL_POS;
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_TOP] - 0.006f) > 1e-4f) throw new AssertionError("aurora bg top " + scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_TOP]);
        rt.setSetting("aurora_arena", "aurora_rings", 5.0);
        rt.setSetting("aurora_arena", "aurora_palette", "暮光紫");
        s.packScene(scene);
        if (scene[com.rimebreakout.mod.Scene.SURFACES_COUNT] != 5f) throw new AssertionError("aurora rings 5");
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_TOP] - 0.05f) > 1e-4f) throw new AssertionError("aurora twilight top " + scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_TOP]);
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_TOP + 2] - 0.12f) > 1e-4f) throw new AssertionError("aurora twilight top B");
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_VIGNETTE] - 0.75f) > 1e-4f) throw new AssertionError("aurora vignette");
        if (scene[com.rimebreakout.mod.Scene.TAIL_POS + com.rimebreakout.mod.Scene.TAIL_GLOW] != 1.0f) throw new AssertionError("aurora glow");
        // 场景表面数据合理性：极光粒子随机出现在场地上空，带淡入淡出透明度
        int so = com.rimebreakout.mod.Scene.SURFACES_OFF;
        for (int i = 0; i < 5; i++) {
            int o = so + i * com.rimebreakout.mod.Scene.SURF_STRIDE;
            float px = scene[o], py = scene[o + 1], pz = scene[o + 2];
            float psize = scene[o + 4], palpha = scene[o + 13];
            if (scene[o + 3] != 1f || Float.isNaN(px) || Float.isNaN(py) || Float.isNaN(pz)) throw new AssertionError("surface " + i + " bad");
            if (psize < 0.08f || psize > 0.25f) throw new AssertionError("aurora size " + psize);
            if (palpha < 0f || palpha > 1f) throw new AssertionError("aurora alpha " + palpha);
            if (Math.abs(px) > 3.8f || py < 1.1f || py > 4.4f || pz < -8.8f || pz > -1.6f) {
                throw new AssertionError("aurora mote out of arena: " + px + "," + py + "," + pz);
            }
        }
        // 粒子在随机位置重新生成：连续采样后至少一个粒子的位置改变且仍在安全范围内
        float[] before = new float[5 * 3];
        for (int i = 0; i < 5; i++) {
            int o = so + i * com.rimebreakout.mod.Scene.SURF_STRIDE;
            before[i * 3] = scene[o];
            before[i * 3 + 1] = scene[o + 1];
            before[i * 3 + 2] = scene[o + 2];
        }
        boolean moved = false;
        for (int f = 0; f < 240; f++) {
            s.packScene(scene);
            for (int i = 0; i < 5; i++) {
                int o = so + i * com.rimebreakout.mod.Scene.SURF_STRIDE;
                float px = scene[o], py = scene[o + 1], pz = scene[o + 2];
                if (Float.isNaN(px) || Math.abs(px) > 3.8f || py < 1.1f || py > 4.4f || pz < -8.8f || pz > -1.6f) {
                    throw new AssertionError("aurora mote out of arena after respawn: " + px + "," + py + "," + pz);
                }
                float a = scene[o + 13];
                if (a < 0f || a > 1f) throw new AssertionError("aurora alpha out of range " + a);
                if (Math.abs(px - before[i * 3]) > 0.05f || Math.abs(pz - before[i * 3 + 2]) > 0.05f) moved = true;
            }
        }
        if (!moved) throw new AssertionError("aurora motes never respawn at random positions");
        rt.setSetting("aurora_arena", "aurora_on", false);
        s.packScene(scene);
        if (scene[com.rimebreakout.mod.Scene.SURFACES_COUNT] != 0f) throw new AssertionError("aurora toggle off");
        if (Math.abs(scene[tail + com.rimebreakout.mod.Scene.TAIL_BG_TOP] - 0.008f) > 1e-4f) throw new AssertionError("bg restore");
        rt.setSetting("aurora_arena", "aurora_on", true);
        rt.setEnabled("aurora_arena", false);
        s.packScene(scene);
        if (scene[com.rimebreakout.mod.Scene.SURFACES_COUNT] != 0f) throw new AssertionError("disable aurora");
        if (rt.isEnabled("aurora_arena")) throw new AssertionError("isEnabled false");
        rt.setEnabled("aurora_arena", true);
        s.packScene(scene);
        if (scene[com.rimebreakout.mod.Scene.SURFACES_COUNT] != 5f) throw new AssertionError("re-enable aurora");

        // 连击模组：5 秒超时 / 掉球清零 / 左侧居中显示
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        float m = s.core.hooks().num[0];
        if (m != 1f) throw new AssertionError("combo first multiplier " + m);
        s.core.update(1f / 60f, 0f, false);
        s.core.hudText();
        if (!s.core.hudLeft.isEmpty()) throw new AssertionError("combo left should be hidden at x1");
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        m = s.core.hooks().num[0];
        if (m != 2f) throw new AssertionError("combo second multiplier " + m);
        String hud = s.core.hudText();
        if (!hud.contains("SCORE") && !hud.contains("分数")) throw new AssertionError("main hud missing: " + hud);
        if (!"COMBO x2".equals(s.core.hudLeft)) throw new AssertionError("combo left expected COMBO x2 got [" + s.core.hudLeft + "]");
        // 5 秒内没有击中砖块 -> 连击结束
        for (int i = 0; i < 330; i++) s.core.update(1f / 60f, 0f, false);
        s.core.hudText();
        if (!s.core.hudLeft.isEmpty()) throw new AssertionError("combo should expire after 5s: " + s.core.hudLeft);
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        if (s.core.hooks().num[0] != 1f) throw new AssertionError("combo multiplier after timeout");
        // 连击到 x3 后掉球 -> 立即清零
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        s.core.update(1f / 60f, 0f, false);
        s.core.hudText();
        if (s.core.hudLeft.isEmpty()) throw new AssertionError("combo left missing before ball lost");
        s.core.ballLostCount++;
        s.core.update(1f / 60f, 0f, false);
        s.core.hudText();
        if (!s.core.hudLeft.isEmpty()) throw new AssertionError("combo should reset on ball lost: " + s.core.hudLeft);
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        if (s.core.hooks().num[0] != 1f) throw new AssertionError("combo multiplier after ball lost");
        // 自定义连击时限生效（设为 2 秒后约 2.5 秒超时）
        rt.setSetting("neon_combo", "combo_window", 2.0);
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        s.core.update(1f / 60f, 0f, false);
        s.core.hudText();
        if (s.core.hudLeft.isEmpty()) throw new AssertionError("combo left missing with custom window");
        for (int i = 0; i < 160; i++) s.core.update(1f / 60f, 0f, false);
        s.core.hudText();
        if (!s.core.hudLeft.isEmpty()) throw new AssertionError("combo window setting not honored");
        rt.setSetting("neon_combo", "combo_window", 5.0);
        // 开关关闭连击
        rt.setSetting("neon_combo", "combo_on", false);
        s.core.hooks().dispatch("brick_hit", 0, 0, 1);
        if (s.core.hooks().num[0] != 1f) throw new AssertionError("combo off multiplier");
        s.core.update(1f / 60f, 0f, false);
        if (!s.core.hudText().isEmpty() && s.core.hudLeft.contains("COMBO")) throw new AssertionError("combo left when disabled");
        rt.setEnabled("neon_combo", false);
        s.core.update(1f / 60f, 0f, false);
        s.core.hudText();
        if (s.core.hudLeft.contains("COMBO")) throw new AssertionError("combo left after mod disable");

        // 外部模组目录加载 + 自定义脚本 + 错误隔离
        File root = new File("/tmp/rime-test-ext-" + System.nanoTime());
        File good = new File(root, "mods/my_mod");
        good.mkdirs();
        try (java.io.FileWriter w = new java.io.FileWriter(new File(good, "mod.txt"))) {
            w.write("id = my_mod\nname = \"My Mod\"\nversion = 0.1\n"
                    + "declare {\n  settings.toggle#boost { label = Boost default = true }\n}\n");
        }
        try (java.io.FileWriter w = new java.io.FileWriter(new File(good, "mod.js"))) {
            w.write("on hud() { if (setting(\"boost\", 1)) { act.text = \"BOOSTED\"; } }\n"
                    + "on launch(speed) { return speed * 1.5; }\n");
        }
        File bad = new File(root, "mods/bad_mod");
        bad.mkdirs();
        try (java.io.FileWriter w = new java.io.FileWriter(new File(bad, "mod.txt"))) {
            w.write("id = bad_mod\nname = Bad\n");
        }
        try (java.io.FileWriter w = new java.io.FileWriter(new File(bad, "mod.js"))) {
            w.write("on hud() { this is not valid");
        }
        ModRuntime rt2 = new ModRuntime(root);
        rt2.loadAll();
        ModRuntime.Mod mm = rt2.byId("my_mod");
        ModRuntime.Mod bb = rt2.byId("bad_mod");
        if (mm == null || mm.failed) throw new AssertionError("ext mod load: " + (mm == null ? "null" : mm.error));
        if (bb == null || !bb.failed) throw new AssertionError("bad mod should fail");
        rt2.setEnabled("aurora_arena", false);
        rt2.setEnabled("neon_combo", false);
        GameSession s2 = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
        });
        rt2.bind(s2);
        s2.attachMods(rt2);
        s2.core.update(1f / 60f, 0f, false);
        if (!s2.core.hudText().equals("BOOSTED")) throw new AssertionError("ext hud: " + s2.core.hudText());
        rt2.setSetting("my_mod", "boost", false);
        s2.core.update(1f / 60f, 0f, false);
        if (s2.core.hudText().equals("BOOSTED")) throw new AssertionError("ext toggle off");
        rt2.setEnabled("my_mod", true);
        s2.core.hooks().dispatch("launch", 8, 1, -7.9);
        if (Math.abs(s2.core.hooks().num[0] - 12f) > 1e-3f) throw new AssertionError("launch return " + s2.core.hooks().num[0]);
        File pdir = new File("/tmp/rime-test-persist-" + System.nanoTime());
        ModRuntime p1 = new ModRuntime(pdir);
        p1.loadAll();
        p1.setSetting("aurora_arena", "aurora_rings", 5.0);
        p1.setSetting("aurora_arena", "aurora_palette", "暮光紫");
        p1.setSetting("neon_combo", "combo_on", false);
        p1.setSetting("neon_combo", "combo_cap", 6.0);
        p1.setEnabled("aurora_arena", false);
        ModRuntime p2 = new ModRuntime(pdir);
        p2.loadAll();
        if (!Double.valueOf(5.0).equals(p2.getSetting("aurora_arena", "aurora_rings"))) throw new AssertionError("persist slider " + p2.getSetting("aurora_arena", "aurora_rings"));
        if (!"暮光紫".equals(p2.getSetting("aurora_arena", "aurora_palette"))) throw new AssertionError("persist choice " + p2.getSetting("aurora_arena", "aurora_palette"));
        if (!Boolean.FALSE.equals(p2.getSetting("neon_combo", "combo_on"))) throw new AssertionError("persist toggle " + p2.getSetting("neon_combo", "combo_on"));
        if (!Double.valueOf(6.0).equals(p2.getSetting("neon_combo", "combo_cap"))) throw new AssertionError("persist combo cap " + p2.getSetting("neon_combo", "combo_cap"));
        if (p2.isEnabled("aurora_arena")) throw new AssertionError("persist mod off");
        System.out.println("mods OK: manifest, builtin aurora=" + rt.settingsFor("aurora_arena").size() + " combo=" + rt.settingsFor("neon_combo").size() + ", external mods OK");
    }

    private static void hitBrickReflect(GameCore core, GameCore.Brick br, int mult) throws Exception {
        java.lang.reflect.Method m = GameCore.class.getDeclaredMethod("hitBrick", GameCore.Brick.class, int.class);
        m.setAccessible(true);
        m.invoke(core, br, mult);
    }

    private static void testScorePopups() throws Exception {
        GameSession s = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
        });
        GameCore core = s.core;
        List<GameSession.PopupView> snaps = new ArrayList<>();
        GameCore.Brick br = core.bricks.get(0);
        br.hp = 3;
        br.maxHp = 3;
        int score0 = core.score;
        hitBrickReflect(core, br, 2);
        if (br.hp != 2) throw new AssertionError("popup hit hp " + br.hp);
        if (core.score - score0 != 20) throw new AssertionError("popup hit score " + (core.score - score0));
        s.snapshotPopups(snaps);
        if (snaps.size() != 1) throw new AssertionError("popup count " + snaps.size());
        GameSession.PopupView v = snaps.get(0);
        if (v.amount != 20 || v.crit || v.age != 0f) throw new AssertionError("popup fields amount=" + v.amount + " crit=" + v.crit);
        if (Math.abs(v.x - br.x) > 0.12f || Math.abs(v.y - (br.y + 0.55f)) > 1e-4f || Math.abs(v.z - br.z) > 1e-4f) {
            throw new AssertionError("popup position " + v.x + "," + v.y + "," + v.z);
        }
        if (v.life <= 0.5f || v.life > 1.5f) throw new AssertionError("popup life " + v.life);
        // 击碎：本次增量 = 10 + 40 * maxHp
        br.hp = 1;
        int before = core.score;
        hitBrickReflect(core, br, 1);
        int expected = 10 + 40 * 3;
        if (core.score - before != expected) throw new AssertionError("popup break score " + (core.score - before));
        if (core.bricks.contains(br)) throw new AssertionError("broken brick still listed");
        s.snapshotPopups(snaps);
        if (snaps.size() != 2) throw new AssertionError("popup count after break " + snaps.size());
        boolean crit = false;
        for (GameSession.PopupView p : snaps) {
            if (p.crit && p.amount == expected) crit = true;
        }
        if (!crit) throw new AssertionError("no crit popup with break bonus");
        // 生命周期结束自动移除
        for (int i = 0; i < 90; i++) s.tick(1f / 60f);
        s.snapshotPopups(snaps);
        if (!snaps.isEmpty()) throw new AssertionError("popups not expired: " + snaps.size());
        // 重开关卡清空跳字
        hitBrickReflect(core, core.bricks.get(0), 1);
        s.snapshotPopups(snaps);
        if (snaps.isEmpty()) throw new AssertionError("popup missing before level reload");
        core.loadLevel(1);
        s.snapshotPopups(snaps);
        if (!snaps.isEmpty()) throw new AssertionError("popups leaked across level load");
        final String[] gotSide = new String[]{""};
        GameSession s3 = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
            @Override
            public void postHud(String hud, String status, String side) {
                gotSide[0] = side;
            }
        });
        ModRuntime cm = freshMods("hudside");
        cm.bind(s3);
        s3.attachMods(cm);
        s3.tick(1f / 60f);
        cm.dispatch("brick_hit", 0, 0, 1, new float[3]);
        cm.dispatch("brick_hit", 0, 0, 1, new float[3]);
        s3.tick(1f / 60f);
        if (!gotSide[0].contains("COMBO x2")) throw new AssertionError("side hud callback got [" + gotSide[0] + "]");
        System.out.println("score popups OK: hit +20, break +130, lifetime, level reset");
    }

    private static byte[] zipOf(String[]... entries) throws java.io.IOException {
        java.io.ByteArrayOutputStream bo = new java.io.ByteArrayOutputStream();
        java.util.zip.ZipOutputStream zo = new java.util.zip.ZipOutputStream(bo);
        for (String[] e : entries) {
            zo.putNextEntry(new java.util.zip.ZipEntry(e[0]));
            zo.write(e[1].getBytes("UTF-8"));
            zo.closeEntry();
        }
        zo.close();
        return bo.toByteArray();
    }

    private static void testImportZip() throws Exception {
        File base = new File("/tmp/rime-test-import-" + System.nanoTime());
        ModRuntime rt = new ModRuntime(base);
        rt.loadAll();
        String mf = "id = zip_mod\nname = \"Zip Mod\"\nname_en = \"Zip Mod EN\"\nversion = 1.0\npriority = 5\n"
                + "declare {\n  settings.toggle#on { label = On default = true }\n  settings.text#tag { label = Tag default = \"hi\" }\n}\n";
        String js = "on hud() { if (!setting(\"on\", 1)) { return; } act.text = \"ZIP \" + setting(\"tag\", \"hi\"); }\n";
        byte[] pack = zipOf(
                new String[]{"zip_mod/mod.txt", mf},
                new String[]{"zip_mod/mod.js", js},
                new String[]{"zip_mod/junk.bin", "ignored"},
                new String[]{"../evil.txt", "evil"},
                new String[]{"__MACOSX/zip_mod/._mod.txt", "junk"});
        ModRuntime.ImportResult r = rt.importZip(pack);
        if (!r.ok || !"zip_mod".equals(r.modId)) throw new AssertionError("import failed: " + r.error);
        if (!"Zip Mod".equals(r.name)) throw new AssertionError("import name " + r.name);
        File dir = new File(new File(base, "mods"), "zip_mod");
        if (!new File(dir, "mod.txt").isFile() || !new File(dir, "mod.js").isFile()) throw new AssertionError("import files missing");
        if (new File(dir, "junk.bin").exists()) throw new AssertionError("junk file copied");
        if (new File(base, "evil.txt").exists() || new File(base, "mods/evil.txt").exists() || new File(base.getParentFile(), "evil.txt").exists()) {
            throw new AssertionError("zip slip wrote outside target");
        }
        if (!mf.equals(ModRuntime.readText(new File(dir, "mod.txt")))) throw new AssertionError("manifest content mismatch");
        rt.loadAll();
        ModRuntime.Mod m = rt.byId("zip_mod");
        if (m == null || m.failed) throw new AssertionError("zip mod load: " + (m == null ? "null" : m.error));
        rt.setEnabled("aurora_arena", false);
        rt.setEnabled("neon_combo", false);
        GameSession s = new GameSession(new GameSession.HudSink() {
            @Override
            public void postHud(String hud, String status) {
            }
        });
        rt.bind(s);
        s.attachMods(rt);
        s.core.update(1f / 60f, 0f, false);
        if (!"ZIP hi".equals(s.core.hudText())) throw new AssertionError("zip hud: " + s.core.hudText());
        rt.setSetting("zip_mod", "tag", "hey");
        s.core.update(1f / 60f, 0f, false);
        if (!"ZIP hey".equals(s.core.hudText())) throw new AssertionError("zip hud after setting: " + s.core.hudText());
        // 根目录布局 + 覆盖更新
        byte[] pack2 = zipOf(
                new String[]{"mod.txt", "id = zip_mod\nname = \"Zip Mod 2\"\nversion = 2.0\n"},
                new String[]{"mod.js", "on hud() { act.text = \"ZIP2\"; }\n"});
        r = rt.importZip(pack2);
        if (!r.ok) throw new AssertionError("re-import failed: " + r.error);
        rt.loadAll();
        m = rt.byId("zip_mod");
        if (m == null || m.failed || !"2.0".equals(m.manifest.version)) throw new AssertionError("zip mod update failed");
        rt.setEnabled("aurora_arena", false);
        rt.setEnabled("neon_combo", false);
        s.attachMods(rt);
        s.core.update(1f / 60f, 0f, false);
        if (!"ZIP2".equals(s.core.hudText())) throw new AssertionError("zip hud after update: " + s.core.hudText());
        // 校验失败用例
        ModRuntime.ImportResult bad = rt.importZip(zipOf(new String[]{"readme.txt", "x"}));
        if (bad.ok || !bad.error.contains("mod.txt")) throw new AssertionError("missing manifest accepted: " + bad.error);
        ModRuntime.ImportResult builtin = rt.importZip(zipOf(new String[]{"mod.txt", "id = aurora_arena\nname = x\n"}));
        if (builtin.ok || !builtin.error.contains("built-in")) throw new AssertionError("builtin overwrite accepted: " + builtin.error);
        ModRuntime.ImportResult syntax = rt.importZip(zipOf(
                new String[]{"mod.txt", "id = syn_mod\nname = syn\n"},
                new String[]{"mod.js", "on hud() { this is bad"}));
        if (syntax.ok || !syntax.error.contains("mod.js")) throw new AssertionError("bad script accepted: " + syntax.error);
        ModRuntime.ImportResult dup = rt.importZip(zipOf(
                new String[]{"a/mod.txt", "id = a\nname = a\n"},
                new String[]{"b/mod.txt", "id = b\nname = b\n"}));
        if (dup.ok || !dup.error.contains("multiple")) throw new AssertionError("multiple manifests accepted: " + dup.error);
        ModRuntime.ImportResult empty = rt.importZip(new byte[0]);
        if (empty.ok) throw new AssertionError("empty package accepted");
        ModRuntime.ImportResult badid = rt.importZip(zipOf(new String[]{"mod.txt", "id = Bad-Id\nname = x\n"}));
        if (badid.ok) throw new AssertionError("invalid id accepted");
        // 失败导入不应破坏已安装模组
        rt.loadAll();
        m = rt.byId("zip_mod");
        if (m == null || m.failed) throw new AssertionError("existing mod damaged by failed import");
        System.out.println("import OK: zip package, overwrite, validation, zip safety");
    }

    public static void main(String[] args) throws Exception {
        testSettings();
        testParticleCap();
        testSession();
        testSessionExtras();
        testMods();
        testScorePopups();
        testImportZip();
        testBrickLayout();
        testPaddleTrail();
        testUpdateChecker();
        System.out.println("rime version " + com.rime.physics.RimeWorld.version());
        GameCore game = new GameCore();
        int initialBricks = game.remaining;
        System.out.printf("level 1: bricks=%d pattern=%s%n", game.remaining, LevelGenerator.patternName(game.patternId, false));
        if (initialBricks < LevelGenerator.MIN_BRICKS) throw new AssertionError("level 1 brick count " + initialBricks);
        play(game, 1, 60 * 600, true, 3, false);

        GameCore loose = new GameCore();
        play(loose, 2, 60 * 300, false, 99, true);
        if (loose.lives != 0) throw new AssertionError("lives should be 0");
        loose.update(1f / 60f, 0f, true);
        if (loose.state != GameCore.STATE_READY || loose.lives != 3 || loose.level != 1 || loose.score != 0 || loose.remaining != initialBricks) {
            throw new AssertionError("restart failed state=" + loose.state + " lives=" + loose.lives + " level=" + loose.level + " score=" + loose.score + " remaining=" + loose.remaining);
        }
        System.out.println("restart OK: state=" + loose.state + " lives=" + loose.lives + " level=" + loose.level + " bricks=" + loose.remaining);
        System.out.println("game core tests OK");
    }
}
