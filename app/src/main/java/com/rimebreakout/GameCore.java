package com.rimebreakout;

import com.rime.physics.RimeWorld;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public final class GameCore {
    public static final int STATE_READY = 0;
    public static final int STATE_PLAYING = 1;
    public static final int STATE_LEVEL_CLEAR = 2;
    public static final int STATE_GAME_OVER = 3;

    public static final float TABLE_HALF_X = 4.0f;
    public static final float BRICK_HALF_X = 0.38f;
    public static final float BRICK_HALF_Y = 0.42f;
    public static final float BRICK_HALF_Z = 0.28f;
    public static final float BALL_RADIUS = 0.26f;
    public static final float PADDLE_HALF_X = 0.95f;
    public static final float PADDLE_HALF_Y = 0.26f;
    public static final float PADDLE_HALF_Z = 0.2f;
    public static final float PADDLE_Z = -0.9f;
    public static final float PADDLE_LIMIT = 2.9f;
    public static final float SENS_MIN = 0.5f;
    public static final float SENS_MAX = 2.5f;
    public static final float SENS_DEFAULT = 1.0f;
    public static final float TOUCH_WORLD_HALF = 4.35f;

    public static final class Brick {
        public float x;
        public float y;
        public float z;
        public final float r;
        public final float g;
        public final float b;
        public int hp;
        public int maxHp;
        public int bodyId;
        public boolean alive = true;
        public final int col;
        public final int row;

        Brick(float x, float y, float z, int hp, int maxHp, int bodyId, int col, int row, float r, float g, float b) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.hp = hp;
            this.maxHp = maxHp;
            this.bodyId = bodyId;
            this.col = col;
            this.row = row;
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }

    /** 砖块命中时产生的积分跳字（世界坐标 + 本次得分增量）。 */
    public static final class ScorePopup {
        public int id;
        public float x;
        public float y;
        public float z;
        public int amount;
        public boolean crit;
        public float age;
        public float life;
    }

    private RimeWorld world;
    public int state = STATE_READY;
    public int score = 0;
    public int lives = 3;
    public int level = 1;
    public float paddleX = 0f;
    public final float[] ballPos = new float[3];
    public final float[] ballRot = new float[4];
    public volatile float sensitivity = SENS_DEFAULT;
    public volatile int language = 1;
    /** 模组通过 act."leftText" 输出的左侧居中提示（如连击），由 hudText() 同步更新。 */
    public String hudLeft = "";
    /** 累计游戏时间（秒，仅非暂停模拟时间），供模组脚本做计时。 */
    public double time = 0.0;
    /** 每次掉球递增，供模组感知球撞到下方屏幕。 */
    public int ballLostCount = 0;
    public final List<Brick> bricks = new ArrayList<>();
    public final List<ScorePopup> scorePopups = new ArrayList<>();
    private int popupSeq = 0;
    public int remaining = 0;
    public int totalBricks = 0;

    private final Map<Integer, Brick> brickByBody = new HashMap<>();
    private final Random rng = new Random(20261225L);
    private int paddleId;
    private int ballId;
    private float stateTimer = 0f;
    private int launchCount = 0;
    private int paddleSign = 1;
    private float targetSpeed = 8.0f;

    private final Hooks h = new Hooks();

    public GameCore() {
        loadLevel(1);
    }

    /** 由 GameSession 在创建时绑定模组运行时；测试中可直接不绑定。 */
    public void attachMods(com.rimebreakout.mod.ModRuntime rt) {
        h.attach(rt);
    }

    public Hooks hooks() {
        return h;
    }

    public void loadLevel(int lv) {
        if (world != null) {
            world.close();
            world = null;
        }
        level = lv;
        h.dispatchVoid("load_level", lv, 0, 0);
        if (h.dispatch("level_start", lv, 0, 0)) {
            int forced = (int) h.num[0];
            if (forced >= 1) level = forced;
        }
        lv = level;
        bricks.clear();
        brickByBody.clear();
        synchronized (scorePopups) {
            scorePopups.clear();
        }
        launchCount = 0;
        state = STATE_READY;
        paddleX = 0f;
        world = new RimeWorld(0f, -9.81f, 0f);
        world.setSolver(10, 4);

        int floor = world.addBox(4.6f, 0.5f, 9.2f, 1000f, 0f, -0.5f, -5.5f, RimeWorld.STATIC);
        world.setFriction(floor, 0.01f);
        world.setRestitution(floor, 0.0f);

        int wallL = world.addBox(0.25f, 1.6f, 7.0f, 1000f, -4.25f, 1.6f, -4.9f, RimeWorld.STATIC);
        int wallR = world.addBox(0.25f, 1.6f, 7.0f, 1000f, 4.25f, 1.6f, -4.9f, RimeWorld.STATIC);
        int wallB = world.addBox(4.5f, 1.8f, 0.25f, 1000f, 0f, 1.8f, -11.15f, RimeWorld.STATIC);
        for (int id : new int[]{wallL, wallR, wallB}) {
            world.setFriction(id, 0.1f);
            world.setRestitution(id, 1.0f);
        }

        paddleId = world.addBox(PADDLE_HALF_X, PADDLE_HALF_Y, PADDLE_HALF_Z, 1000f, 0f, PADDLE_HALF_Y, PADDLE_Z, RimeWorld.KINEMATIC);
        world.setRestitution(paddleId, 1.0f);
        world.setFriction(paddleId, 0.7f);

        ballId = world.addSphere(BALL_RADIUS, 1000f, 0f, BALL_RADIUS, PADDLE_Z - 0.55f, RimeWorld.DYNAMIC);
        world.setRestitution(ballId, 0.05f);
        world.setFriction(ballId, 0.03f);
        world.setLinearDamping(ballId, 0.0f);
        world.setAngularDamping(ballId, 0.005f);

        buildBricks(lv);
        h.dispatchVoid("level_ready", lv, 0, 0);
        syncBall();
    }

    private boolean isSkipped(int lv, int rows, int r, int c, int cols) {
        if (r == rows - 1 && (c == 0 || c == cols - 1)) return true;
        if (lv >= 3 && r == rows - 2 && (c == 0 || c == cols - 1)) return true;
        return false;
    }

    private static void hsvToRgb(float h, float s, float v, float[] out) {
        float hh = (h - (float) Math.floor(h)) * 6f;
        int i = (int) hh;
        float f = hh - i;
        float p = v * (1f - s);
        float q = v * (1f - s * f);
        float t = v * (1f - s * (1f - f));
        switch (i % 6) {
            case 0:
                out[0] = v;
                out[1] = t;
                out[2] = p;
                break;
            case 1:
                out[0] = q;
                out[1] = v;
                out[2] = p;
                break;
            case 2:
                out[0] = p;
                out[1] = v;
                out[2] = t;
                break;
            case 3:
                out[0] = p;
                out[1] = q;
                out[2] = v;
                break;
            case 4:
                out[0] = t;
                out[1] = p;
                out[2] = v;
                break;
            default:
                out[0] = v;
                out[1] = p;
                out[2] = q;
                break;
        }
    }

    private void buildBricks(int lv) {
        int rows = Math.min(3 + (lv - 1), 5);
        int cols = 9;
        float startX = -3.6f;
        float stepX = 0.9f;
        float startZ = -5.6f;
        float stepZ = 0.76f;
        int[] hpByRow = new int[]{1, 2, 1, 2, 3};
        Random levelRng = new Random(0x5EEDL ^ (lv * 0x9E3779B97F4A7C15L));
        int holes = 3 + ((lv - 1) % 3);
        if (holes > rows) holes = rows;
        int[] rowOrder = new int[rows];
        for (int i = 0; i < rows; i++) rowOrder[i] = i;
        for (int i = rows - 1; i > 0; i--) {
            int j = levelRng.nextInt(i + 1);
            int t = rowOrder[i];
            rowOrder[i] = rowOrder[j];
            rowOrder[j] = t;
        }
        boolean[][] hole = new boolean[rows][cols];
        for (int h = 0; h < holes; h++) {
            int r = rowOrder[h];
            int valid = 0;
            for (int c = 0; c < cols; c++) {
                if (!isSkipped(lv, rows, r, c, cols)) valid++;
            }
            if (valid == 0) continue;
            int pick = levelRng.nextInt(valid);
            for (int c = 0; c < cols; c++) {
                if (isSkipped(lv, rows, r, c, cols)) continue;
                if (pick == 0) {
                    hole[r][c] = true;
                    break;
                }
                pick--;
            }
        }
        float[] rgb = new float[3];
        for (int r = 0; r < rows; r++) {
            int hp = hpByRow[Math.min(r, 4)];
            for (int c = 0; c < cols; c++) {
                if (isSkipped(lv, rows, r, c, cols) || hole[r][c]) continue;
                float bx = startX + c * stepX;
                float bz = startZ - r * stepZ;
                hsvToRgb(levelRng.nextFloat(), 0.68f + levelRng.nextFloat() * 0.27f, 0.88f + levelRng.nextFloat() * 0.12f, rgb);
                int id = world.addBox(BRICK_HALF_X, BRICK_HALF_Y, BRICK_HALF_Z, 400f, bx, BRICK_HALF_Y, bz, RimeWorld.STATIC);
                world.setFriction(id, 0.15f);
                world.setRestitution(id, 1.0f);
                Brick b = new Brick(bx, BRICK_HALF_Y, bz, hp, hp, id, c, r, rgb[0], rgb[1], rgb[2]);
                bricks.add(b);
                brickByBody.put(id, b);
            }
        }
        remaining = bricks.size();
        totalBricks = bricks.size();
    }

    private static float clamp(float v, float lo, float hi) {
        return v < lo ? lo : (v > hi ? hi : v);
    }

    public void setSensitivity(float value) {
        sensitivity = clamp(value, SENS_MIN, SENS_MAX);
    }

    public void setLanguage(int value) {
        language = value == 1 ? 1 : 0;
    }

    public float paddleMaxSpeed() {
        return 14f + 14f * sensitivity;
    }

    public float mapTouch(float fraction) {
        float x = (fraction * 2f - 1f) * TOUCH_WORLD_HALF * sensitivity;
        return clamp(x, -PADDLE_LIMIT, PADDLE_LIMIT);
    }

    public void update(float dt, float targetX, boolean action) {
        if (!(dt > 0f)) dt = 1f / 60f;
        if (dt > 0.05f) dt = 0.05f;
        time += dt;
        h.dispatchVoid("tick", dt, 0, 0);
        if (h.dispatch("update", dt, targetX, action ? 1 : 0)) {
            syncBall();
            return;
        }
        if (state == STATE_GAME_OVER) {
            if (action && h.dispatch("restart", 0, 0, 0)) {
                float[] req = h.last3();
                score = Float.isNaN(req[0]) ? 0 : Math.max(0, (int) req[0]);
                lives = Float.isNaN(req[1]) ? 3 : Math.max(1, (int) req[1]);
                int startLv = Float.isNaN(req[2]) ? 1 : Math.max(1, (int) req[2]);
                loadLevel(startLv);
                return;
            }
            if (action) {
                score = 0;
                lives = 3;
                loadLevel(1);
                return;
            }
            movePaddleAndStep(dt, targetX);
            syncBall();
            return;
        }
        if (state == STATE_LEVEL_CLEAR) {
            stateTimer -= dt;
            movePaddleAndStep(dt, targetX);
            syncBall();
            if (stateTimer <= 0f) {
                int next = level + 1;
                loadLevel(next);
            }
            return;
        }
        boolean launch = action && state == STATE_READY;
        h.dispatch("pre_physics", dt, targetX, launch ? 1 : 0);
        movePaddleAndStep(dt, targetX);
        syncBall();
        if (state == STATE_READY) {
            holdBall();
            if (launch) launchBall();
        } else if (state == STATE_PLAYING) {
            processEvents();
            if (state == STATE_PLAYING) {
                regulateBall();
                checkBounds();
            }
        }
    }

    private void movePaddleAndStep(float dt, float targetX) {
        float target = clamp(targetX, -PADDLE_LIMIT, PADDLE_LIMIT);
        float vx = (target - paddleX) / dt;
        float maxSpeed = paddleMaxSpeed();
        vx = clamp(vx, -maxSpeed, maxSpeed);
        h.num[0] = target;
        h.num[1] = vx;
        h.num[2] = paddleX;
        if (h.dispatch("paddle", dt, target, vx)) {
            float[] req = h.last3();
            if (!Float.isNaN(req[0])) target = clamp(target + req[0], -PADDLE_LIMIT, PADDLE_LIMIT);
            if (!Float.isNaN(req[1])) vx = req[1];
        }
        world.setVelocity(paddleId, vx, 0f, 0f);
        world.step(dt);
        float[] pp = world.getPosition(paddleId);
        paddleX = pp[0];
        if (paddleX < -PADDLE_LIMIT || paddleX > PADDLE_LIMIT) {
            paddleX = clamp(paddleX, -PADDLE_LIMIT, PADDLE_LIMIT);
            world.setPosition(paddleId, paddleX, PADDLE_HALF_Y, PADDLE_Z);
            world.setVelocity(paddleId, 0f, 0f, 0f);
        }
    }

    private void holdBall() {
        world.setPosition(ballId, paddleX, BALL_RADIUS, PADDLE_Z - 0.5f);
        world.setVelocity(ballId, 0f, 0f, 0f);
        world.setAngularVelocity(ballId, 0f, 0f, 0f);
        syncBall();
    }

    private void syncBall() {
        float[] p = world.getPosition(ballId);
        float[] q = world.getRotation(ballId);
        ballPos[0] = p[0];
        ballPos[1] = p[1];
        ballPos[2] = p[2];
        ballRot[0] = q[0];
        ballRot[1] = q[1];
        ballRot[2] = q[2];
        ballRot[3] = q[3];
    }

    private void launchBall() {
        float speed = Math.min(8.0f + 0.7f * (level - 1), 12.0f);
        targetSpeed = speed;
        paddleSign = -paddleSign;
        float vx = paddleSign * (1.0f + rng.nextFloat() * 1.6f);
        float vz = -Math.max(1f, (float) Math.sqrt(speed * speed - vx * vx));
        if (h.dispatch("launch", speed, vx, vz)) {
            float[] req = h.last3();
            float ns = Float.isNaN(req[0]) ? speed : Math.max(0.5f, req[0]);
            boolean ovV = !Float.isNaN(req[1]);
            boolean ovZ = !Float.isNaN(req[2]);
            if (ovV) vx = req[1];
            if (ovZ) vz = req[2];
            if (!ovV && !ovZ && ns != speed) {
                float cm = (float) Math.sqrt(vx * vx + vz * vz);
                if (cm > 1e-4f) {
                    vx = vx * ns / cm;
                    vz = vz * ns / cm;
                }
            }
            speed = ns;
            targetSpeed = ns;
        }
        if (h.dispatch("launch_pos", 0, 0, 0)) {
            float[] req = h.last3();
            if (!Float.isNaN(req[0]) && !Float.isNaN(req[1]) && !Float.isNaN(req[2])) {
                world.setPosition(ballId, req[0], req[1], req[2]);
            }
        } else {
            world.setPosition(ballId, paddleX, BALL_RADIUS, PADDLE_Z - 0.5f);
        }
        world.setVelocity(ballId, vx, 0f, vz);
        world.setAngularVelocity(ballId, -vz / BALL_RADIUS, 0f, vx / BALL_RADIUS);
        launchCount++;
        state = STATE_PLAYING;
        syncBall();
    }

    private void processEvents() {
        int n = world.eventCount();
        for (int i = 0; i < n; i++) {
            com.rime.physics.RimeContact c = world.getEvent(i);
            if (c == null) continue;
            int other = 0;
            if (c.bodyA == ballId) other = c.bodyB;
            else if (c.bodyB == ballId) other = c.bodyA;
            if (other == 0) continue;
            Brick br = brickByBody.get(other);
            if (br == null || !br.alive) continue;
            int mult = 1;
            if (h.dispatch("brick_hit", br.col, br.row, br.hp)) {
                mult = Math.max(1, (int) Math.round(h.num[0]));
            }
            hitBrick(br, mult);
            if (state != STATE_PLAYING) break;
        }
    }

    private void hitBrick(Brick br, int mult) {
        br.hp--;
        int gained = 10 * mult;
        boolean broken = br.hp <= 0;
        if (broken) {
            br.alive = false;
            world.removeBody(br.bodyId);
            bricks.remove(br);
            brickByBody.remove(br.bodyId);
            remaining--;
            gained += 40 * br.maxHp * mult;
        }
        score += gained;
        addScorePopup(br.x, br.y + 0.55f, br.z, gained, broken);
        if (broken) {
            h.dispatchVoid("brick_broken", br.col, br.row, br.maxHp);
            if (remaining <= 0) {
                state = STATE_LEVEL_CLEAR;
                stateTimer = 1.4f;
            }
        }
    }

    private void addScorePopup(float x, float y, float z, int amount, boolean crit) {
        ScorePopup p = new ScorePopup();
        p.id = ++popupSeq;
        p.x = x;
        p.y = y;
        p.z = z;
        p.amount = amount;
        p.crit = crit;
        p.life = crit ? 1.05f : 0.9f;
        // 同一砖块连续命中时轻微错开，避免多行文字完全重叠
        p.x += ((popupSeq % 5) - 2) * 0.045f;
        synchronized (scorePopups) {
            scorePopups.add(p);
        }
    }

    private void regulateBall() {
        float[] v = world.getVelocity(ballId);
        float vx = v[0];
        float vy = v[1];
        float vz = v[2];
        float cur = (float) Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (cur < 0.05f) {
            return;
        }
        float s = targetSpeed;
        if (h.dispatch("ball", vx, vy, vz)) {
            float[] req = h.last3();
            if (!Float.isNaN(req[0]) && !Float.isNaN(req[1]) && !Float.isNaN(req[2])) {
                world.setVelocity(ballId, req[0], req[1], req[2]);
            }
            return;
        }
        float k = s / cur;
        vx *= k;
        vy *= k;
        vz *= k;
        float minVz = 0.30f * s;
        float minVx = 0.18f * s;
        if (Math.abs(vz) < minVz) {
            float sgn = Math.abs(vz) > 0.02f * s ? Math.signum(vz) : (ballPos[2] > -5.2f ? -1f : 1f);
            vz = sgn * minVz;
        }
        if (Math.abs(vx) < minVx) {
            float sgn = Math.abs(vx) > 0.02f * s ? Math.signum(vx) : (ballPos[0] > 0f ? -1f : 1f);
            vx = sgn * minVx;
        }
        float maxVy2 = s * s - vx * vx - vz * vz;
        if (maxVy2 < 0f) {
            maxVy2 = 0f;
        }
        if (vy * vy > maxVy2) {
            float maxVy = (float) Math.sqrt(maxVy2);
            vy = (vy >= 0f ? 1f : -1f) * maxVy;
        }
        world.setVelocity(ballId, vx, vy, vz);
    }

    private void checkBounds() {
        float x = ballPos[0];
        float y = ballPos[1];
        float z = ballPos[2];
        boolean bad = Float.isNaN(x) || Float.isNaN(y) || Float.isNaN(z) || Float.isInfinite(x) || Float.isInfinite(y) || Float.isInfinite(z);
        if (bad || z > 0.9f || Math.abs(x) > 5.2f || y < -0.5f) {
            lives--;
            ballLostCount++;
            h.dispatchVoid("ball_lost", lives, state, 0);
            if (lives <= 0) {
                state = STATE_GAME_OVER;
            } else {
                state = STATE_READY;
                holdBall();
            }
        }
    }

    public String hudText() {
        hudLeft = "";
        if (h.dispatch("hud", 0, 0, 0)) {
            String lt = textOf("leftText");
            if (lt != null) hudLeft = lt;
            String s = textOf("text");
            if (s != null) return s;
        }
        if (language == 1) {
            return String.format(Locale.US, "SCORE %05d     LEVEL %02d     LIVES %d", score, level, Math.max(lives, 0));
        }
        return String.format(Locale.US, "分数 %05d     关卡 %02d     生命 %d", score, level, Math.max(lives, 0));
    }

    public String statusText() {
        if (h.dispatch("status", state, level, score)) {
            String s = textOf("text");
            if (s != null) return s;
        }
        boolean en = language == 1;
        if (state == STATE_READY) return en ? "DRAG TO MOVE  ·  TAP TO LAUNCH" : "拖动移动挡板  ·  点击发球";
        if (state == STATE_LEVEL_CLEAR) return en ? String.format(Locale.US, "LEVEL %d CLEARED", level) : String.format(Locale.US, "第 %d 关通过", level);
        if (state == STATE_GAME_OVER) {
            if (en) return String.format(Locale.US, "GAME OVER  ·  SCORE %d\nTAP TO RESTART", score);
            return String.format(Locale.US, "游戏结束  ·  得分 %d\n点击重新开始", score);
        }
        return "";
    }

    private String textOf(String key) {
        com.rimebreakout.mod.ModRuntime rt = h.runtime();
        if (rt == null) return null;
        Object v = rt.output(h.lastName(), key);
        return v == null ? null : String.valueOf(v);
    }

    public float progress() {
        return totalBricks == 0 ? 0f : 1f - (float) remaining / (float) totalBricks;
    }

    public int ballId() {
        return ballId;
    }

    public int paddleId() {
        return paddleId;
    }

    public RimeWorld world() {
        return world;
    }
}
