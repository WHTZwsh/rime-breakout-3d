package com.rimebreakout.mod;

import com.rime.physics.RimeWorld;
import com.rimebreakout.GameCore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 模组脚本 API：game / scene / mod 对象与属性桥接。 */
final class ScriptApi {
    private ScriptApi() {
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
            case "patternId": return (double) g.patternId;
            case "sensitivity": return (double) g.sensitivity;
            case "language": return (double) g.language;
            case "paddleMaxSpeed": return (double) g.paddleMaxSpeed();
            case "hudLeft": return g.hudLeft == null ? "" : g.hudLeft;
            case "progress": return (double) g.progress();
            case "ballSpeed": {
                float[] v = g.world().getVelocity(g.ballId());
                return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
            }
            case "ballVx": return (double) g.world().getVelocity(g.ballId())[0];
            case "ballVy": return (double) g.world().getVelocity(g.ballId())[1];
            case "ballVz": return (double) g.world().getVelocity(g.ballId())[2];
            case "engineVersion": return RimeWorld.version();
            case "abiVersion": return (double) RimeWorld.abiVersion();
            case "bodyCount": return (double) g.world().bodyCount();
            case "contactCount": return (double) g.world().contactCount();
            case "eventCount": return (double) g.world().eventCount();
            case "hingeCount": return (double) g.world().hingeJointCount();
            case "sliderCount": return (double) g.world().sliderJointCount();
            case "jointCount": return (double) g.world().jointCount();
            case "springCount": return (double) g.world().springCount();
            case "rigidCount": return (double) g.world().rigidJointCount();
            case "memoryUsage": return (double) g.world().memoryUsage();
            case "lastStepDtClamped": return g.world().lastStepDtClamped() ? 1.0 : 0.0;
            default: return 0.0;
        }
    }

    private static List<Double> nums(double... v) {
        List<Double> out = new ArrayList<Double>(v.length);
        for (double d : v) out.add(d);
        return out;
    }

    private static List<Double> fromFloats(float[] a) {
        List<Double> out = new ArrayList<Double>(a.length);
        for (float f : a) out.add((double) f);
        return out;
    }

    private static int argInt(Object[] a, int i, int def) {
        return i < a.length ? (int) Script.asNum(a[i]) : def;
    }

    private static float argF(Object[] a, int i, float def) {
        return i < a.length ? (float) Script.asNum(a[i]) : def;
    }

    /** 引擎 1.0 接口：形状族 / 关节 / 查询 / 快照 / 并行 / 重定位 / 力场，全部通过模组 game.* 暴露。 */
    private static Object engineCall(GameCore g, String f, Object[] a) {
        RimeWorld w = g.world();
        switch (f) {
            case "addBox":
                if (a.length < 7) return 0.0;
                return (double) w.addBox(argF(a, 0, 0.5f), argF(a, 1, 0.5f), argF(a, 2, 0.5f), argF(a, 3, 1f),
                        argF(a, 4, 0f), argF(a, 5, 0f), argF(a, 6, 0f), argInt(a, 7, RimeWorld.DYNAMIC));
            case "addSphere":
                if (a.length < 5) return 0.0;
                return (double) w.addSphere(argF(a, 0, 0.25f), argF(a, 1, 1f), argF(a, 2, 0f), argF(a, 3, 0f),
                        argF(a, 4, 0f), argInt(a, 5, RimeWorld.DYNAMIC));
            case "addCylinder":
                if (a.length < 6) return 0.0;
                return (double) w.addCylinder(argF(a, 0, 0.3f), argF(a, 1, 0.4f), argF(a, 2, 1f),
                        argF(a, 3, 0f), argF(a, 4, 0f), argF(a, 5, 0f), argInt(a, 6, RimeWorld.DYNAMIC));
            case "addCapsule":
                if (a.length < 6) return 0.0;
                return (double) w.addCapsule(argF(a, 0, 0.25f), argF(a, 1, 0.35f), argF(a, 2, 1f),
                        argF(a, 3, 0f), argF(a, 4, 0f), argF(a, 5, 0f), argInt(a, 6, RimeWorld.DYNAMIC));
            case "addHullBox": {
                if (a.length < 7) return 0.0;
                float hx = argF(a, 0, 0.3f), hy = argF(a, 1, 0.3f), hz = argF(a, 2, 0.3f);
                float[] pts = new float[24];
                int k = 0;
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        for (int sz = -1; sz <= 1; sz += 2) {
                            pts[k++] = sx * hx; pts[k++] = sy * hy; pts[k++] = sz * hz;
                        }
                    }
                }
                int hid = w.addHullAsset(pts);
                if (hid == 0) return 0.0;
                return (double) w.addHull(hid, argF(a, 3, 1f), argF(a, 4, 0f), argF(a, 5, 0f), argF(a, 6, 0f),
                        argInt(a, 7, RimeWorld.DYNAMIC));
            }
            case "removeBody":
                return (a.length >= 1 && w.removeBody(argInt(a, 0, 0))) ? 1.0 : 0.0;
            case "bodyPosition": {
                if (a.length < 1) return nums();
                float[] p = w.getPosition(argInt(a, 0, 0));
                return nums(p[0], p[1], p[2]);
            }
            case "bodyVelocity": {
                if (a.length < 1) return nums();
                float[] v = w.getVelocity(argInt(a, 0, 0));
                return nums(v[0], v[1], v[2]);
            }
            case "bodyRotation": {
                if (a.length < 1) return nums();
                float[] q = w.getRotation(argInt(a, 0, 0));
                return nums(q[0], q[1], q[2], q[3]);
            }
            case "setBodyPosition":
                if (a.length >= 4) w.setPosition(argInt(a, 0, 0), argF(a, 1, 0f), argF(a, 2, 0f), argF(a, 3, 0f));
                return 0.0;
            case "setBodyVelocity":
                if (a.length >= 4) w.setVelocity(argInt(a, 0, 0), argF(a, 1, 0f), argF(a, 2, 0f), argF(a, 3, 0f));
                return 0.0;
            case "setBodyAngularVelocity":
                if (a.length >= 4) w.setAngularVelocity(argInt(a, 0, 0), argF(a, 1, 0f), argF(a, 2, 0f), argF(a, 3, 0f));
                return 0.0;
            case "applyImpulse":
                if (a.length >= 7) {
                    w.applyImpulse(argInt(a, 0, 0), argF(a, 1, 0f), argF(a, 2, 0f), argF(a, 3, 0f),
                            argF(a, 4, 0f), argF(a, 5, 0f), argF(a, 6, 0f));
                }
                return 0.0;
            case "applyForce":
                if (a.length >= 7) {
                    w.applyForce(argInt(a, 0, 0), argF(a, 1, 0f), argF(a, 2, 0f), argF(a, 3, 0f),
                            argF(a, 4, 0f), argF(a, 5, 0f), argF(a, 6, 0f));
                }
                return 0.0;
            case "raycast": {
                if (a.length < 7) return nums(0);
                float[] out = new float[8];
                boolean hit = w.raycast(argF(a, 0, 0f), argF(a, 1, 0f), argF(a, 2, 0f),
                        argF(a, 3, 0f), argF(a, 4, 0f), argF(a, 5, -1f), argF(a, 6, 30f), out);
                return nums(hit ? 1 : 0, out[0], out[1], out[2], out[3], out[4], out[5], out[6], out[7]);
            }
            case "raycastAll": {
                if (a.length < 7) return nums(0);
                int cap = Math.max(1, Math.min(64, argInt(a, 7, 8)));
                float[] h = w.raycastAll(argF(a, 0, 0f), argF(a, 1, 0f), argF(a, 2, 0f),
                        argF(a, 3, 0f), argF(a, 4, 0f), argF(a, 5, -1f), argF(a, 6, 30f), cap);
                List<Double> out = new ArrayList<Double>(1 + h.length);
                out.add((double) (h.length / 8));
                for (float v : h) out.add((double) v);
                return out;
            }
            case "pointQuery": {
                if (a.length < 3) return nums(0);
                float[] out = new float[8];
                boolean hit = w.pointQuery(argF(a, 0, 0f), argF(a, 1, 0f), argF(a, 2, 0f), out);
                return nums(hit ? 1 : 0, out[0], out[1], out[2], out[3], out[4], out[5], out[6], out[7]);
            }
            case "overlapSphere": {
                if (a.length < 4) return nums(0);
                int cap = Math.max(1, Math.min(64, argInt(a, 4, 16)));
                int[] ids = w.overlapSphere(argF(a, 0, 0f), argF(a, 1, 0f), argF(a, 2, 0f), argF(a, 3, 1f), cap);
                List<Double> out = new ArrayList<Double>(1 + ids.length);
                out.add((double) ids.length);
                for (int id : ids) out.add((double) id);
                return out;
            }
            case "overlapAabb": {
                if (a.length < 6) return nums(0);
                int cap = Math.max(1, Math.min(64, argInt(a, 6, 16)));
                int[] ids = w.overlapAabb(argF(a, 0, 0f), argF(a, 1, 0f), argF(a, 2, 0f),
                        argF(a, 3, 1f), argF(a, 4, 1f), argF(a, 5, 1f), cap);
                List<Double> out = new ArrayList<Double>(1 + ids.length);
                out.add((double) ids.length);
                for (int id : ids) out.add((double) id);
                return out;
            }
            case "addFixed":
                if (a.length < 8) return 0.0;
                return (double) w.addFixedJoint(argInt(a, 0, 0), argInt(a, 1, 0),
                        argF(a, 2, 0f), argF(a, 3, 0f), argF(a, 4, 0f),
                        argF(a, 5, 0f), argF(a, 6, 0f), argF(a, 7, 0f));
            case "addBallSocket":
                if (a.length < 8) return 0.0;
                return (double) w.addBallSocketJoint(argInt(a, 0, 0), argInt(a, 1, 0),
                        argF(a, 2, 0f), argF(a, 3, 0f), argF(a, 4, 0f),
                        argF(a, 5, 0f), argF(a, 6, 0f), argF(a, 7, 0f));
            case "removeRigid":
                return (a.length >= 1 && w.removeRigidJoint(argInt(a, 0, 0))) ? 1.0 : 0.0;
            case "addSpring":
                if (a.length < 5) return 0.0;
                return (double) w.addSpringJoint(argInt(a, 0, 0), argInt(a, 1, 0),
                        argF(a, 2, 1f), argF(a, 3, 20f), argF(a, 4, 1f));
            case "removeSpring":
                return (a.length >= 1 && w.removeSpringJoint(argInt(a, 0, 0))) ? 1.0 : 0.0;
            case "addHinge":
                if (a.length < 11) return 0.0;
                return (double) w.addHingeJoint(argInt(a, 0, 0), argInt(a, 1, 0),
                        argF(a, 2, 0f), argF(a, 3, 0f), argF(a, 4, 0f),
                        argF(a, 5, 0f), argF(a, 6, 0f), argF(a, 7, 0f),
                        argF(a, 8, 0f), argF(a, 9, 1f), argF(a, 10, 0f));
            case "configureHinge":
                if (a.length < 7) return 0.0;
                return w.configureHinge(argInt(a, 0, 0), Script.asNum(a[1]) != 0.0, argF(a, 2, 0f), argF(a, 3, 0f),
                        Script.asNum(a[4]) != 0.0, argF(a, 5, 0f), argF(a, 6, 0f)) ? 1.0 : 0.0;
            case "removeHinge":
                return (a.length >= 1 && w.removeHingeJoint(argInt(a, 0, 0))) ? 1.0 : 0.0;
            case "addSlider":
                if (a.length < 11) return 0.0;
                return (double) w.addSliderJoint(argInt(a, 0, 0), argInt(a, 1, 0),
                        argF(a, 2, 0f), argF(a, 3, 0f), argF(a, 4, 0f),
                        argF(a, 5, 0f), argF(a, 6, 0f), argF(a, 7, 0f),
                        argF(a, 8, 0f), argF(a, 9, 1f), argF(a, 10, 0f));
            case "configureSlider":
                if (a.length < 7) return 0.0;
                return w.configureSlider(argInt(a, 0, 0), Script.asNum(a[1]) != 0.0, argF(a, 2, 0f), argF(a, 3, 0f),
                        Script.asNum(a[4]) != 0.0, argF(a, 5, 0f), argF(a, 6, 0f)) ? 1.0 : 0.0;
            case "removeSlider":
                return (a.length >= 1 && w.removeSliderJoint(argInt(a, 0, 0))) ? 1.0 : 0.0;
            case "setCcd":
                if (a.length >= 2) w.setCcdEnabled(argInt(a, 0, 0), Script.asNum(a[1]) != 0.0);
                return 0.0;
            case "setSensor":
                if (a.length >= 2) w.setSensor(argInt(a, 0, 0), Script.asNum(a[1]) != 0.0);
                return 0.0;
            case "setFilter":
                if (a.length >= 3) w.setFilter(argInt(a, 0, 0), argInt(a, 1, 1), argInt(a, 2, 0xFFFF));
                return 0.0;
            case "setMaterial":
                return (a.length >= 2 && w.setMaterial(argInt(a, 0, 0), argInt(a, 1, 0))) ? 1.0 : 0.0;
            case "setFriction":
                if (a.length >= 2) w.setFriction(argInt(a, 0, 0), argF(a, 1, 0.5f));
                return 0.0;
            case "setRestitution":
                if (a.length >= 2) w.setRestitution(argInt(a, 0, 0), argF(a, 1, 0.2f));
                return 0.0;
            case "setLinearDamping":
                if (a.length >= 2) w.setLinearDamping(argInt(a, 0, 0), argF(a, 1, 0f));
                return 0.0;
            case "setAngularDamping":
                if (a.length >= 2) w.setAngularDamping(argInt(a, 0, 0), argF(a, 1, 0f));
                return 0.0;
            case "setGravityScale":
                if (a.length >= 2) w.setGravityScale(argInt(a, 0, 0), argF(a, 1, 1f));
                return 0.0;
            case "setCharge":
                if (a.length >= 2) w.setCharge(argInt(a, 0, 0), argF(a, 1, 0f));
                return 0.0;
            case "setParallel":
                if (a.length >= 1) w.setParallel(Script.asNum(a[0]) != 0.0, argInt(a, 1, 0));
                return 0.0;
            case "rebase":
                if (a.length >= 3) g.rebaseWorld(argF(a, 0, 0f), argF(a, 1, 0f), argF(a, 2, 0f));
                return 0.0;
            case "setFieldCutoff":
                if (a.length >= 1) w.setFieldCutoff(argF(a, 0, 0f));
                return 0.0;
            case "setWind":
                if (a.length >= 3) w.setWind(argF(a, 0, 0f), argF(a, 1, 0f), argF(a, 2, 0f));
                return 0.0;
            case "setAirDensity":
                if (a.length >= 1) w.setAirDensity(argF(a, 0, 1.225f));
                return 0.0;
            case "setMagnusEnabled":
                if (a.length >= 1) w.setMagnusEnabled(Script.asNum(a[0]) != 0.0);
                return (a.length >= 1) ? 1.0 : 0.0;
            case "setMotionOptimization":
                if (a.length >= 1) w.setMotionOptimizationEnabled(Script.asNum(a[0]) != 0.0);
                return 0.0;
            case "setFixedSubsteps":
                if (a.length >= 1) w.setFixedSubsteps(argInt(a, 0, 1));
                return 0.0;
            case "debugLines": {
                int cap = Math.max(6, Math.min(4096, argInt(a, 0, 256)));
                cap -= cap % 6;
                return fromFloats(w.debugLines(cap));
            }
            case "checkpoint":
                g.saveCheckpoint();
                return 1.0;
            case "rewind":
                return g.rewind() ? 1.0 : 0.0;
            default:
                return null;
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
            case "ballSpeed": {
                float[] v = g.world().getVelocity(g.ballId());
                return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
            }
            case "setBallSpeed": {
                if (a.length < 1) return 0.0;
                float[] v = g.world().getVelocity(g.ballId());
                double cur = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
                double target = Math.max(0.0, Script.asNum(a[0]));
                if (cur > 1e-5) {
                    double k = target / cur;
                    g.world().setVelocity(g.ballId(), (float) (v[0] * k), (float) (v[1] * k), (float) (v[2] * k));
                } else {
                    g.world().setVelocity(g.ballId(), 0f, (float) target, 0f);
                }
                return target;
            }
            case "scaleBallSpeed": {
                if (a.length < 1) return 0.0;
                float[] v = g.world().getVelocity(g.ballId());
                double k = Math.max(0.0, Script.asNum(a[0]));
                g.world().setVelocity(g.ballId(), (float) (v[0] * k), (float) (v[1] * k), (float) (v[2] * k));
                return k;
            }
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
            case "setSensitivity":
                if (a.length >= 1) g.setSensitivity((float) Script.asNum(a[0]));
                return (double) g.sensitivity;
            case "setGravity":
                if (a.length >= 3) g.world().setGravity((float) Script.asNum(a[0]), (float) Script.asNum(a[1]), (float) Script.asNum(a[2]));
                return 0.0;
            case "gravity": {
                float[] v = g.world().getGravity();
                return new double[]{v[0], v[1], v[2]};
            }
            case "brick":
                if (a.length >= 1) return brick(g, (int) Script.asNum(a[0]));
                return 0.0;
            case "setBrick":
                return setBrick(g, a);
            case "setBrickColor": {
                if (a.length < 4) return 0.0;
                int i = (int) Script.asNum(a[0]);
                if (i < 0 || i >= g.bricks.size()) return 0.0;
                GameCore.Brick b = g.bricks.get(i);
                b.r = (float) clamp01(Script.asNum(a[1]));
                b.g = (float) clamp01(Script.asNum(a[2]));
                b.b = (float) clamp01(Script.asNum(a[3]));
                g.markBrickDirty();
                return 1.0;
            }
            case "setBrickHp": {
                if (a.length < 2) return 0.0;
                int i = (int) Script.asNum(a[0]);
                if (i < 0 || i >= g.bricks.size()) return 0.0;
                GameCore.Brick b = g.bricks.get(i);
                b.hp = Math.max(1, (int) Script.asNum(a[1]));
                b.maxHp = Math.max(b.maxHp, b.hp);
                g.markBrickDirty();
                return 1.0;
            }
            case "aliveBricks": {
                int n = 0;
                for (GameCore.Brick b : g.bricks) if (b.alive) n++;
                return (double) n;
            }
            case "spawn":
                if (a.length >= 7) return (double) spawn(r, a);
                return -1.0;
            case "clearParticles":
                clearParticles(r);
                return 0.0;
            case "restart":
                g.loadLevel(1);
                return 0.0;
            case "loadLevel":
                if (a.length >= 1) g.loadLevel(Math.max(1, (int) Script.asNum(a[0])));
                return 0.0;
            case "nextLevel":
                g.loadLevel(Math.max(1, g.level + 1));
                return 0.0;
            case "isPlaying": return g.state == GameCore.STATE_PLAYING ? 1.0 : 0.0;
            case "isReady": return g.state == GameCore.STATE_READY ? 1.0 : 0.0;
            case "isGameOver": return g.state == GameCore.STATE_GAME_OVER ? 1.0 : 0.0;
            case "isLevelClear": return g.state == GameCore.STATE_LEVEL_CLEAR ? 1.0 : 0.0;
            default: {
                Object er = engineCall(g, f, a);
                return er != null ? er : 0.0;
            }
        }
    }

    private static double clamp01(double v) {
        return v < 0.0 ? 0.0 : (v > 1.0 ? 1.0 : v);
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
        if (a.length >= 8) {
            b.r = (float) clamp01(Script.asNum(a[5]));
            b.g = (float) clamp01(Script.asNum(a[6]));
            b.b = (float) clamp01(Script.asNum(a[7]));
        }
        g.markBrickDirty();
        return 1.0;
    }

    /** 在模组的场景缓冲中生成粒子（随后由 packScene 输出到渲染器）。 */
    static int spawn(Script.GameRef r, Object[] a) {
        Scene sc = r.s;
        if (sc == null || a.length < 7) return -1;
        return sc.addParticle((float) Script.asNum(a[0]), (float) Script.asNum(a[1]), (float) Script.asNum(a[2]),
                (float) Script.asNum(a[3]), (float) clamp01(Script.asNum(a[4])),
                (float) clamp01(Script.asNum(a[5])), (float) clamp01(Script.asNum(a[6])));
    }

    static void clearParticles(Script.GameRef r) {
        Scene sc = r.s;
        if (sc != null) sc.data[9] = 0f;
    }

    static Object sceneGet(Script.SceneRef r, String f) {
        Scene s = r.s;
        if (s == null) return 0.0;
        switch (f) {
            case "ballX": return (double) s.data[0];
            case "ballY": return (double) s.data[1];
            case "ballZ": return (double) s.data[2];
            case "ballQw": return (double) s.data[3];
            case "ballQx": return (double) s.data[4];
            case "ballQy": return (double) s.data[5];
            case "ballQz": return (double) s.data[6];
            case "paddleX": return (double) s.data[7];
            case "brickCount": return (double) s.data[8];
            case "particleCount": return (double) s.data[9];
            case "surfaceCount": return (double) s.data[Scene.SURFACES_COUNT];
            case "glow": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_GLOW];
            case "specular": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_SPECULAR];
            case "paddleHalfX": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_PADDLE_HALF_X];
            case "ballRadius": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BALL_RADIUS];
            case "ballShape": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BALL_SHAPE];
            case "ballR": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BALL_R];
            case "ballG": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BALL_G];
            case "ballB": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BALL_B];
            case "bgTopR": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP];
            case "bgTopG": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 1];
            case "bgTopB": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 2];
            case "bgBottomR": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM];
            case "bgBottomG": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 1];
            case "bgBottomB": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 2];
            case "vignette": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_VIGNETTE];
            case "glowTintR": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT];
            case "glowTintG": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT + 1];
            case "glowTintB": return (double) s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT + 2];
            case "tick": return r.tick;
            default: return 0.0;
        }
    }

    static Object setScene(Script.SceneRef r, String f, Object v) {
        Scene s = r.s;
        if (s == null) return 0.0;
        double d = Script.asNum(v);
        switch (f) {
            case "glow": s.data[Scene.TAIL_POS + Scene.TAIL_GLOW] = (float) d; break;
            case "specular": s.data[Scene.TAIL_POS + Scene.TAIL_SPECULAR] = (float) d; break;
            case "paddleHalfX": s.data[Scene.TAIL_POS + Scene.TAIL_PADDLE_HALF_X] = (float) d; break;
            case "ballRadius": s.data[Scene.TAIL_POS + Scene.TAIL_BALL_RADIUS] = (float) d; break;
            case "ballShape": s.data[Scene.TAIL_POS + Scene.TAIL_BALL_SHAPE] = (float) d; break;
            case "ballR": s.data[Scene.TAIL_POS + Scene.TAIL_BALL_R] = (float) d; break;
            case "ballG": s.data[Scene.TAIL_POS + Scene.TAIL_BALL_G] = (float) d; break;
            case "ballB": s.data[Scene.TAIL_POS + Scene.TAIL_BALL_B] = (float) d; break;
            case "bgTopR": s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP] = (float) d; break;
            case "bgTopG": s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 1] = (float) d; break;
            case "bgTopB": s.data[Scene.TAIL_POS + Scene.TAIL_BG_TOP + 2] = (float) d; break;
            case "bgBottomR": s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM] = (float) d; break;
            case "bgBottomG": s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 1] = (float) d; break;
            case "bgBottomB": s.data[Scene.TAIL_POS + Scene.TAIL_BG_BOTTOM + 2] = (float) d; break;
            case "vignette": s.data[Scene.TAIL_POS + Scene.TAIL_VIGNETTE] = (float) d; break;
            case "glowTintR": s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT] = (float) d; break;
            case "glowTintG": s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT + 1] = (float) d; break;
            case "glowTintB": s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT + 2] = (float) d; break;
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
                if (a.length >= 15) {
                    return (double) s.addSurface((int) Script.asNum(a[0]),
                            (float) Script.asNum(a[1]), (float) Script.asNum(a[2]), (float) Script.asNum(a[3]),
                            (float) Script.asNum(a[4]), (float) Script.asNum(a[5]), (float) Script.asNum(a[6]),
                            (float) Script.asNum(a[7]), (float) Script.asNum(a[8]), (float) Script.asNum(a[9]),
                            (float) Script.asNum(a[10]), (float) Script.asNum(a[11]), (float) Script.asNum(a[12]),
                            (float) Script.asNum(a[13]), (float) Script.asNum(a[14]));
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
            case "surfaceCount": return (double) s.data[Scene.SURFACES_COUNT];
            case "clearSurfaces":
                s.begin(null, 0, 0);
                return 0.0;
            case "setBall":
                if (a.length >= 3) s.setBall((float) Script.asNum(a[0]), (float) Script.asNum(a[1]), (float) Script.asNum(a[2]),
                        a.length > 3 ? (float) Script.asNum(a[3]) : s.data[3],
                        a.length > 4 ? (float) Script.asNum(a[4]) : s.data[4],
                        a.length > 5 ? (float) Script.asNum(a[5]) : s.data[5],
                        a.length > 6 ? (float) Script.asNum(a[6]) : s.data[6]);
                return 0.0;
            case "setPaddleX":
                if (a.length >= 1) s.setPaddleX((float) Script.asNum(a[0]));
                return 0.0;
            case "addBrick":
                if (a.length >= 7) return (double) s.addBrick((float) Script.asNum(a[0]), (float) Script.asNum(a[1]),
                        (float) Script.asNum(a[2]), (float) Script.asNum(a[3]),
                        (float) clamp01(Script.asNum(a[4])), (float) clamp01(Script.asNum(a[5])), (float) clamp01(Script.asNum(a[6])));
                return -1.0;
            case "brick": {
                if (a.length >= 1) {
                    int i = (int) Script.asNum(a[0]);
                    if (i >= 0 && i < (int) s.data[8]) {
                        Object[] v = Scene.readBrick(s.data, i);
                        Map<String, Object> m = new LinkedHashMap<>();
                        String[] keys = {"x", "y", "z", "hp", "r", "g", "b"};
                        for (int k = 0; k < keys.length; k++) m.put(keys[k], (double) (Float) v[k]);
                        return m;
                    }
                }
                return 0.0;
            }
            case "setBrick":
                if (a.length >= 2) {
                    int i = (int) Script.asNum(a[0]);
                    if (i >= 0 && i < (int) s.data[8]) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        String[] keys = {"x", "y", "z", "hp", "r", "g", "b"};
                        for (int k = 0; k < keys.length && k + 1 < a.length; k++) m.put(keys[k], a[k + 1]);
                        Scene.writeBrick(s.data, i, m);
                        return 1.0;
                    }
                }
                return 0.0;
            case "clearBricks":
                s.data[8] = 0f;
                return 0.0;
            case "addParticle":
                if (a.length >= 7) return (double) s.addParticle((float) Script.asNum(a[0]), (float) Script.asNum(a[1]),
                        (float) Script.asNum(a[2]), (float) Script.asNum(a[3]),
                        (float) clamp01(Script.asNum(a[4])), (float) clamp01(Script.asNum(a[5])), (float) clamp01(Script.asNum(a[6])));
                return -1.0;
            case "particle": {
                if (a.length >= 1) {
                    int i = (int) Script.asNum(a[0]);
                    if (i >= 0 && i < (int) s.data[9]) {
                        Object[] v = Scene.readParticle(s.data, i);
                        Map<String, Object> m = new LinkedHashMap<>();
                        String[] keys = {"x", "y", "z", "size", "r", "g", "b"};
                        for (int k = 0; k < keys.length; k++) m.put(keys[k], (double) (Float) v[k]);
                        return m;
                    }
                }
                return 0.0;
            }
            case "setParticle":
                if (a.length >= 2) {
                    int i = (int) Script.asNum(a[0]);
                    if (i >= 0 && i < (int) s.data[9]) {
                        Map<String, Object> m = new LinkedHashMap<>();
                        String[] keys = {"x", "y", "z", "size", "r", "g", "b"};
                        for (int k = 0; k < keys.length && k + 1 < a.length; k++) m.put(keys[k], a[k + 1]);
                        Scene.writeParticle(s.data, i, m);
                        return 1.0;
                    }
                }
                return 0.0;
            case "clearParticles":
                s.data[9] = 0f;
                return 0.0;
            case "setGlowTint":
                if (a.length >= 3) {
                    s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT] = (float) Script.asNum(a[0]);
                    s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT + 1] = (float) Script.asNum(a[1]);
                    s.data[Scene.TAIL_POS + Scene.TAIL_GLOW_TINT + 2] = (float) Script.asNum(a[2]);
                }
                return 0.0;
            case "reset":
                s.begin(null, 0, 0);
                return 0.0;
            default:
                return 0.0;
        }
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
                case "sensitivity": g.setSensitivity((float) Script.asNum(v)); break;
                case "paddleX": gameCall(r, "setPaddle", new Object[]{v}); break;
                default: break;
            }
        } else if (base instanceof Script.SceneRef) {
            setScene((Script.SceneRef) base, f, v);
        }
    }
}
