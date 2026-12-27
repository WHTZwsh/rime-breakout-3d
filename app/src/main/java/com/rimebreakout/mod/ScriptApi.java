package com.rimebreakout.mod;

import com.rimebreakout.GameCore;
import com.rimebreakout.GameSession;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class ScriptApi {
    private ScriptApi() {
    }

    interface HostEx extends Script.Host {
        void toast(String text);
    }

    static Object gameGet(Script.GameRef r, String f) {
        GameCore g = r.g;
        if (g == null) return 0.0;
        switch (f) {
            case "score": return (double) g.score;
            case "lives": return (double) g.lives;
            case "level": return (double) g.level;
            case "state": return (double) g.state;
            case "paddleX": return (double) g.paddleX;
            case "remaining": return (double) g.remaining;
            case "total": return (double) g.totalBricks;
            case "ballX": return (double) g.ballPos[0];
            case "ballY": return (double) g.ballPos[1];
            case "ballZ": return (double) g.ballPos[2];
            case "bricks": return (double) g.bricks.size();
            case "time": return g.time;
            case "ballLost": return (double) g.ballLostCount;
            default: return 0.0;
        }
    }

    static Object gameCall(Script.GameRef r, String f, Object[] a) {
        GameCore g = r.g;
        if (g == null) return 0.0;
        switch (f) {
            case "velocity": {
                float[] v = g.world().getVelocity(g.ballId());
                return new double[]{v[0], v[1], v[2]};
            }
            case "setVelocity":
                if (a.length >= 3) g.world().setVelocity(g.ballId(), (float) Script.asNum(a[0]), (float) Script.asNum(a[1]), (float) Script.asNum(a[2]));
                return 0.0;
            case "setBall":
                if (a.length >= 3) g.world().setPosition(g.ballId(), (float) Script.asNum(a[0]), (float) Script.asNum(a[1]), (float) Script.asNum(a[2]));
                return 0.0;
            case "addScore":
                if (a.length >= 1) g.score = Math.max(0, g.score + (int) Script.asNum(a[0]));
                return (double) g.score;
            case "setScore":
                if (a.length >= 1) g.score = Math.max(0, (int) Script.asNum(a[0]));
                return (double) g.score;
            case "addLives":
                if (a.length >= 1) g.lives = Math.max(0, g.lives + (int) Script.asNum(a[0]));
                return (double) g.lives;
            case "setLives":
                if (a.length >= 1) g.lives = Math.max(0, (int) Script.asNum(a[0]));
                return (double) g.lives;
            case "setState":
                if (a.length >= 1) g.state = (int) Script.asNum(a[0]);
                return (double) g.state;
            case "setPaddle": {
                if (a.length >= 1) {
                    float x = Math.max(-GameCore.PADDLE_LIMIT, Math.min(GameCore.PADDLE_LIMIT, (float) Script.asNum(a[0])));
                    g.paddleX = x;
                    g.world().setPosition(g.paddleId(), x, GameCore.PADDLE_HALF_Y, GameCore.PADDLE_Z);
                }
                return (double) g.paddleX;
            }
            case "brick":
                if (a.length >= 1) return brick(g, (int) Script.asNum(a[0]));
                return 0.0;
            case "setBrick":
                return setBrick(g, a);
            case "spawn":
                if (a.length >= 6) return (double) spawn(g, a);
                return -1.0;
            case "clearParticles":
                clearParticles(g);
                return 0.0;
            case "restart":
                g.loadLevel(1);
                return 0.0;
            case "loadLevel":
                if (a.length >= 1) g.loadLevel(Math.max(1, (int) Script.asNum(a[0])));
                return 0.0;
            default:
                return 0.0;
        }
    }

    static Map<String, Object> brick(GameCore g, int i) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (i < 0 || i >= g.bricks.size()) return m;
        GameCore.Brick b = g.bricks.get(i);
        m.put("x", (double) b.x);
        m.put("y", (double) b.y);
        m.put("z", (double) b.z);
        m.put("hp", (double) b.hp);
        m.put("maxHp", (double) b.maxHp);
        m.put("r", (double) b.r);
        m.put("g", (double) b.g);
        m.put("b", (double) b.b);
        m.put("alive", b.alive ? 1.0 : 0.0);
        return m;
    }

    static Object setBrick(GameCore g, Object[] a) {
        if (a.length < 1) return 0.0;
        int i = (int) Script.asNum(a[0]);
        if (i < 0 || i >= g.bricks.size()) return 0.0;
        GameCore.Brick b = g.bricks.get(i);
        if (a.length >= 2) b.x = (float) Script.asNum(a[1]);
        if (a.length >= 3) b.y = (float) Script.asNum(a[2]);
        if (a.length >= 4) b.z = (float) Script.asNum(a[3]);
        if (a.length >= 5) b.hp = Math.max(1, (int) Script.asNum(a[4]));
        g.markBrickDirty();
        return 1.0;
    }

    static int spawn(GameCore g, Object[] a) {
        return -1;
    }

    static void clearParticles(GameCore g) {
    }

    static Object sceneGet(Script.SceneRef r, String f) {
        Scene s = r.s;
        if (s == null) return 0.0;
        switch (f) {
            case "ballX": return (double) s.data[0];
            case "ballY": return (double) s.data[1];
            case "ballZ": return (double) s.data[2];
            case "paddleX": return (double) s.data[7];
            case "brickCount": return (double) s.data[8];
            case "particleCount": return (double) s.data[9];
            case "surfaceCount": return (double) s.data[Scene.SURFACES_COUNT];
            case "glow": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_GLOW];
            case "bgTopR": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP];
            case "bgTopG": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 1];
            case "bgTopB": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 2];
            case "bgBottomR": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM];
            case "bgBottomG": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 1];
            case "bgBottomB": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 2];
            case "vignette": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_VIGNETTE];
            default: return 0.0;
        }
    }

    static Object setScene(Script.SceneRef r, String f, Object v) {
        Scene s = r.s;
        if (s == null) return 0.0;
        double d = Script.asNum(v);
        switch (f) {
            case "glow": s.data[Scene.TAIL_POS + Scene.TAIL_GLOW] = (float) d; break;
            case "bgTopR": s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP] = (float) d; break;
            case "bgTopG": s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 1] = (float) d; break;
            case "bgTopB": s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 2] = (float) d; break;
            case "bgBottomR": s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM] = (float) d; break;
            case "bgBottomG": s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 1] = (float) d; break;
            case "bgBottomB": s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 2] = (float) d; break;
            case "vignette": s.data[Scene.TAIL_POS + Scene.TAIL_VIGNETTE] = (float) d; break;
            case "ballX": s.data[0] = (float) d; break;
            case "ballY": s.data[1] = (float) d; break;
            case "ballZ": s.data[2] = (float) d; break;
            case "paddleX": s.data[7] = (float) d; break;
            default: return 0.0;
        }
        return v;
    }

    static Object sceneCall(Script.SceneRef r, String f, Object[] a) {
        Scene s = r.s;
        if (s == null) return 0.0;
        switch (f) {
            case "addSurface":
                if (a.length >= 13) {
                    return (double) s.addSurface((int) Script.asNum(a[0]), (float) Script.asNum(a[1]), (float) Script.asNum(a[2]), (float) Script.asNum(a[3]), (float) Script.asNum(a[4]), (float) Script.asNum(a[5]), (float) Script.asNum(a[6]), (float) Script.asNum(a[7]), (float) Script.asNum(a[8]), (float) Script.asNum(a[9]), (float) Script.asNum(a[10]), (float) Script.asNum(a[11]), (float) Script.asNum(a[12]), (float) Script.asNum(a[13]), 0f);
                }
                return -1.0;
            case "setSurface":
                if (a.length >= 2) {
                    int i = (int) Script.asNum(a[0]);
                    if (i >= 0 && i < (int) s.data[Scene.SURFACES_COUNT]) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        String[] keys = {"x", "y", "z", "sx", "sy", "sz", "r", "g", "b", "emissive", "spec", "rim", "alpha"};
                        for (int k = 0; k < keys.length && k + 1 < a.length; k++) m.put(keys[k], a[k + 1]);
                        Scene.writeSurface(s.data, i, m);
                        return 1.0;
                    }
                }
                return 0.0;
            case "surface": {
                if (a.length >= 1) {
                    int i = (int) Script.asNum(a[0]);
                    if (i >= 0 && i < Scene.MAX_SURFACES) {
                        Object[] v = Scene.readSurface(s.data, i);
                        Map<String, Object> m = new LinkedHashMap<>();
                        String[] keys = {"x", "y", "z", "shape", "sx", "sy", "sz", "r", "g", "b", "emissive", "spec", "rim", "alpha", "pattern"};
                        for (int k = 0; k < keys.length; k++) m.put(keys[k], (double) (Float) v[k]);
                        return m;
                    }
                }
                return 0.0;
            }
            case "clearSurfaces":
                s.begin(null, 0, 0);
                return 0.0;
            default:
                return 0.0;
        }
    }

    static Object modCall(Script.Host host, String f, Object[] a) {
        if (host instanceof HostEx) {
            HostEx h = (HostEx) host;
            switch (f) {
                case "toast":
                    if (a.length >= 1) h.toast(Script.asStr(a[0]));
                    return 1.0;
                case "get":
                    if (a.length >= 1 && h instanceof ModRuntime.ModHost) return ((ModRuntime.ModHost) h).get(Script.asStr(a[0]), a.length > 1 ? a[1] : 0.0);
                    return 0.0;
                case "set":
                    if (a.length >= 2 && h instanceof ModRuntime.ModHost) return ((ModRuntime.ModHost) h).set(Script.asStr(a[0]), a[1]);
                    return 0.0;
                case "log":
                    return 0.0;
                default:
                    return 0.0;
            }
        }
        return 0.0;
    }

    static Object getProp(Object base, String f, GameCore game) {
        if (base instanceof Script.GameRef) {
            Script.GameRef g = (Script.GameRef) base;
            if (g.g == null) g = new Script.GameRef(game);
            return gameGet(g, f);
        }
        if (base instanceof Script.SceneRef) return sceneGet((Script.SceneRef) base, f);
        return 0.0;
    }

    static void setProp(Object base, String f, Object v, GameCore game) {
        if (base instanceof Script.GameRef) {
            Script.GameRef r = (Script.GameRef) base;
            GameCore g = r.g != null ? r.g : game;
            if (g == null) return;
            switch (f) {
                case "score": g.score = Math.max(0, (int) Script.asNum(v)); break;
                case "lives": g.lives = Math.max(0, (int) Script.asNum(v)); break;
                case "level": g.loadLevel(Math.max(1, (int) Script.asNum(v))); break;
                case "state": g.state = (int) Script.asNum(v); break;
                case "paddleX": gameCall(r, "setPaddle", new Object[]{v}); break;
                default: break;
            }
        } else if (base instanceof Script.SceneRef) {
            setScene((Script.SceneRef) base, f, v);
        }
    }

    static void post(GameSession s) {
    }
}
