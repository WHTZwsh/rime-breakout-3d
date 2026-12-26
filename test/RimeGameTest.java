import com.rimebreakout.GameCore;
import com.rimebreakout.GameSession;
import com.rimebreakout.UpdateChecker;

import java.util.HashSet;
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
        if (s.core.state != GameCore.STATE_READY || s.core.bricks.size() != 22) throw new AssertionError("initial state");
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

    private static void testBrickLayout() {
        GameCore g = new GameCore();
        if (g.remaining != 22 || g.bricks.size() != 22) throw new AssertionError("level 1 bricks " + g.remaining);
        boolean[][] present = new boolean[3][9];
        Set<Integer> colors = new HashSet<>();
        for (GameCore.Brick b : g.bricks) {
            if (present[b.row][b.col]) throw new AssertionError("duplicate brick " + b.row + "," + b.col);
            present[b.row][b.col] = true;
            if (!finite(b.r) || !finite(b.g) || !finite(b.b)) throw new AssertionError("bad brick color");
            if (b.r < 0f || b.r > 1f || b.g < 0f || b.g > 1f || b.b < 0f || b.b > 1f) throw new AssertionError("color range");
            int key = ((int) (b.r * 255f) << 16) | ((int) (b.g * 255f) << 8) | (int) (b.b * 255f);
            colors.add(key);
        }
        if (colors.size() < 6) throw new AssertionError("random colors too uniform: " + colors.size());
        int holes = 0;
        for (int r = 0; r < 3; r++) {
            int rowHoles = 0;
            for (int c = 0; c < 9; c++) {
                boolean original = !(r == 2 && (c == 0 || c == 8));
                if (original && !present[r][c]) {
                    holes++;
                    rowHoles++;
                }
            }
            if (rowHoles != 1) throw new AssertionError("row " + r + " holes " + rowHoles);
        }
        if (holes != 3) throw new AssertionError("level 1 holes " + holes);
        GameCore again = new GameCore();
        for (int i = 0; i < g.bricks.size(); i++) {
            GameCore.Brick a = g.bricks.get(i);
            GameCore.Brick b = again.bricks.get(i);
            if (a.row != b.row || a.col != b.col || a.x != b.x || a.z != b.z || a.hp != b.hp || a.r != b.r || a.g != b.g || a.b != b.b) {
                throw new AssertionError("layout not deterministic at " + i);
            }
        }
        again.loadLevel(2);
        if (again.remaining != 30) throw new AssertionError("level 2 bricks " + again.remaining);
        again.loadLevel(3);
        if (again.remaining != 36) throw new AssertionError("level 3 bricks " + again.remaining);
        System.out.printf("brick layout OK: level1=%d (holes=3, colors=%d), level2=%d, level3=%d%n", g.remaining, colors.size(), 30, 36);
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
        System.out.println("update checker OK: compareVersions, parseVersion, release parse, apk asset");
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
        if (s.backgroundPixels != null || s.backgroundWidth != 0 || s.backgroundHeight != 0) throw new AssertionError("background should default to empty");
        int v0 = s.backgroundVersion;
        int[] px = new int[]{0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFFFF};
        s.setBackgroundPixels(px, 2, 2);
        if (s.backgroundVersion != v0 + 1 || s.backgroundPixels != px || s.backgroundWidth != 2 || s.backgroundHeight != 2) {
            throw new AssertionError("background set failed");
        }
        s.setBackgroundPixels(new int[3], 2, 2);
        if (s.backgroundPixels != null || s.backgroundWidth != 0 || s.backgroundHeight != 0 || s.backgroundVersion != v0 + 2) {
            throw new AssertionError("short background buffer should reset");
        }
        s.setBackgroundPixels(px, 2, 2);
        s.setBackgroundPixels(null, 0, 0);
        if (s.backgroundPixels != null || s.backgroundWidth != 0 || s.backgroundHeight != 0 || s.backgroundVersion != v0 + 4) {
            throw new AssertionError("background clear failed");
        }
        System.out.println("session extras OK: lighting toggle, background pixels/version=" + s.backgroundVersion);
    }

    public static void main(String[] args) {
        testSettings();
        testParticleCap();
        testSession();
        testSessionExtras();
        testBrickLayout();
        testUpdateChecker();
        System.out.println("rime version " + com.rime.physics.RimeWorld.version());
        GameCore game = new GameCore();
        System.out.printf("level 1: bricks=%d%n", game.remaining);
        if (game.remaining != 22) throw new AssertionError("level 1 brick count " + game.remaining);
        play(game, 1, 60 * 600, true, 3, false);

        GameCore loose = new GameCore();
        play(loose, 2, 60 * 300, false, 99, true);
        if (loose.lives != 0) throw new AssertionError("lives should be 0");
        loose.update(1f / 60f, 0f, true);
        if (loose.state != GameCore.STATE_READY || loose.lives != 3 || loose.level != 1 || loose.score != 0 || loose.remaining != 22) {
            throw new AssertionError("restart failed state=" + loose.state + " lives=" + loose.lives + " level=" + loose.level + " score=" + loose.score + " remaining=" + loose.remaining);
        }
        System.out.println("restart OK: state=" + loose.state + " lives=" + loose.lives + " level=" + loose.level + " bricks=" + loose.remaining);
        System.out.println("game core tests OK");
    }
}
