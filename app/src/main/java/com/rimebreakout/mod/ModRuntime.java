package com.rimebreakout.mod;

import com.rimebreakout.GameCore;
import com.rimebreakout.GameSession;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 模组运行时：加载 files/mods 下的模组，管理依赖拓扑、开关、设置、资源与脚本钩子。
 *
 * 模组目录 files/mods/<id>/ 结构：
 *   mod.txt 或 mod.json  清单（KV / JSON；declare 为静态挂载点，hooks 为默认属性）
 *   mod.js               自定脚本语言（见 Script）
 *   assets/*             只读文本资源（由 mod.asset(name) 访问）
 *   state.txt            mod.get / mod.set 持久化的运行期数据
 *
 * 加载流程：扫描目录 → 清单解析与 API/版本校验 → 依赖拓扑排序（检测循环与缺失依赖）→
 * 冲突检测 → 编译脚本与声明 → 恢复开关与设置 → 派发 mod_enabled。支持 reload() 热重载与
 * uninstall(id) 卸载；诊断记录由 loadReport() 查询。
 */
public final class ModRuntime {
    public static final String DIR = "mods";
    public static final String MANIFEST = "mod.txt";
    public static final String MANIFEST_JSON = "mod.json";
    public static final String SCRIPT = "mod.js";
    public static final String STATE = "state.txt";
    public static final String ASSETS = "assets";
    public static final int MAX_MODS = 32;
    public static final int MAX_STEPS = 20000;
    public static final int API_VERSION = ModManifest.API_VERSION;
    public static final int MAX_ASSET_FILES = 16;
    public static final int MAX_ASSET_BYTES = 64 * 1024;

    public interface ToastSink {
        void onToast(String title, String text);
    }

    public interface ModHost extends Script.Host {
        void toast(String text);

        Object get(String key, Object def);

        Object set(String key, Object value);
    }

    /** 单个模组的加载诊断记录。 */
    public static final class LoadRecord {
        public final String id;
        public final String stage;
        public final long elapsedMs;
        public final String error;
        public final String warnings;

        LoadRecord(String id, String stage, long elapsedMs, String error, String warnings) {
            this.id = id;
            this.stage = stage;
            this.elapsedMs = elapsedMs;
            this.error = error;
            this.warnings = warnings;
        }
    }

    public static final class SettingItem {
        public final String key;
        public final String type;
        public final String label;
        public final String labelEn;
        public final String description;
        public final String descriptionEn;
        public final double min;
        public final double max;
        public final double step;
        public final double def;
        public final Object defObj;
        public final List<String> options;
        public final List<String> optionLabels;
        public final List<String> optionLabelsEn;
        public final List<String> optionValues;
        public final String group;
        public final String modId;

        SettingItem(String key, String type, Map<String, Object> p, String modId) {
            this.key = key;
            this.type = type;
            this.modId = modId;
            this.label = str(p.get("label"), key);
            this.labelEn = str(p.get("label_en"), label);
            this.description = str(p.get("description"), "");
            this.descriptionEn = str(p.get("description_en"), description);
            this.min = dbl(p.get("min"), 0.0);
            this.max = dbl(p.get("max"), 1.0);
            this.step = dbl(p.get("step"), 0.05);
            Object sv = p.get("value");
            if (sv == null) sv = p.get("default");
            this.defObj = sv;
            this.def = dbl(sv, 0.0);
            this.optionLabels = list(p.get("options"));
            List<String> en = list(p.get("options_en"));
            if (en.isEmpty()) en = new ArrayList<>(this.optionLabels);
            this.optionLabelsEn = en;
            List<String> ov = list(p.get("option_values"));
            if (ov.isEmpty()) ov = new ArrayList<>(this.optionLabels);
            this.optionValues = ov;
            this.options = this.optionLabels;
            this.group = str(p.get("group"), "");
        }
    }

    public static final class Mod {
        public final String id;
        public final String dir;
        public final boolean builtin;
        public final ModManifest manifest;
        public final List<String> declared = new ArrayList<>();
        public final Script script;
        public final Map<String, String> assets = new LinkedHashMap<>();
        public String manifestFile = "";
        public String loadStage = "created";
        public long loadMs;
        public boolean folded = true;
        final ModHost host;
        public boolean enabled = true;
        public boolean placeholder;
        public boolean failed;
        public String error = "";
        public final StringBuilder warnings = new StringBuilder();
        long lastWarn;
        public final Map<String, Object> state = new LinkedHashMap<>();
        public final Map<String, Object> settings = new LinkedHashMap<>();
        public final Map<String, SettingItem> settingItems = new LinkedHashMap<>();

        Mod(ModRuntime rt, String id, String dir, boolean builtin, ModManifest m) {
            this.id = id;
            this.dir = dir;
            this.builtin = builtin;
            this.manifest = m;
            final Mod self = this;
            final ModRuntime owner = rt;
            this.host = new ModHost() {
                @Override
                public Object call(String name, List<Object> args) {
                    return owner.hostCall(self, name, args);
                }

                @Override
                public void toast(String text) {
                    ToastSink s = toastSink;
                    if (s != null) s.onToast(self.manifest.displayName(1), String.valueOf(text));
                }

                @Override
                public Object get(String key, Object def) {
                    Object v = self.state.get(key);
                    return v == null ? def : v;
                }

                @Override
                public Object set(String key, Object value) {
                    self.state.put(key, value);
                    owner.saveState(self);
                    return value;
                }
            };
            this.script = new Script(host, MAX_STEPS);
            this.script.setSettingsInput(settings);
        }
    }

    private static ToastSink toastSink;

    public static void setToastSink(ToastSink sink) {
        toastSink = sink;
    }

    private final File dataDir;

    /** 模组数据根目录（files/rime），mods 子目录为已安装模组。 */
    public File rootDir() {
        return dataDir;
    }
    private final List<Mod> mods = new ArrayList<>();
    private final Map<String, Mod> byId = new LinkedHashMap<>();
    private final List<SettingItem> settings = new ArrayList<>();
    private final List<LoadRecord> loadReport = new ArrayList<>();
    private final Map<String, Boolean> foldedState = new LinkedHashMap<>();
    private GameSession session;
    private GameCore core;
    private final Scene scene = new Scene();
    private double sceneTick;
    private long lastLoadMs;
    private static final int MAX_EVENT_QUEUE = 64;
    private static final int MAX_EVENTS_PER_FRAME = 16;
    private static final String[] RESERVED_EVENTS = {
        "tick", "update", "pre_physics", "paddle", "launch", "launch_pos",
        "brick_hit", "brick_broken", "ball", "ball_lost", "hud", "status",
        "restart", "load_level", "level_start", "level_ready", "scene"
    };
    private static final class ModEvent {
        final String from;
        final String target;
        final String hook;
        final double a;
        final double b;
        final double c;

        ModEvent(String from, String target, String hook, double a, double b, double c) {
            this.from = from;
            this.target = target;
            this.hook = hook;
            this.a = a;
            this.b = b;
            this.c = c;
        }
    }
    private final ArrayDeque<ModEvent> eventQueue = new ArrayDeque<>();
    private boolean dispatchingEvents;

    public ModRuntime(File dataDir) {
        this.dataDir = dataDir;
    }

    public void bind(GameSession s) {
        this.session = s;
        this.core = s.core;
    }

    public List<Mod> mods() {
        List<Mod> out = new ArrayList<>(mods);
        Collections.sort(out, new Comparator<Mod>() {
            @Override
            public int compare(Mod a, Mod b) {
                if (a.manifest.priority != b.manifest.priority) return a.manifest.priority < b.manifest.priority ? -1 : 1;
                return a.id.compareTo(b.id);
            }
        });
        return out;
    }

    public Mod byId(String id) {
        return byId.get(id);
    }

    public List<SettingItem> settingsFor(String modId) {
        List<SettingItem> out = new ArrayList<>();
        for (SettingItem it : settings) if (it.modId.equals(modId)) out.add(it);
        return out;
    }

    public boolean active() {
        for (Mod m : mods) if (m.enabled && !m.placeholder && !m.failed) return true;
        return false;
    }

    /** 是否存在已启用且真正定义了该钩子的模组（用于跳过无意义调用）。 */
    public boolean hasHook(String hook) {
        for (Mod m : mods) {
            if (!m.enabled || m.failed || m.placeholder) continue;
            if (m.script.hasHook(hook)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ 加载

    public void loadAll() {
        long t0 = System.currentTimeMillis();
        mods.clear();
        byId.clear();
        settings.clear();
        loadReport.clear();
        foldedState.clear();
        Map<String, String> prefs = readPrefs();
        for (Map.Entry<String, String> e : prefs.entrySet()) {
            if (e.getKey().startsWith("fold.")) foldedState.put(e.getKey().substring(5), "1".equals(e.getValue()));
        }
        List<Mod> loaded = new ArrayList<>();
        File root = new File(dataDir, DIR);
        if (root.isDirectory()) {
            File[] dirs = root.listFiles();
            if (dirs != null) {
                Arrays.sort(dirs, new Comparator<File>() {
                    @Override
                    public int compare(File a, File b) {
                        return a.getName().compareTo(b.getName());
                    }
                });
                for (File d : dirs) {
                    if (!d.isDirectory()) continue;
                    Mod m = readDir(d);
                    if (m != null) loaded.add(m);
                }
            }
        }
        if (loaded.size() > MAX_MODS) warnLimit(loaded);
        List<Mod> ordered = resolveDependencies(loaded);
        for (Mod m : ordered) register(m);
        for (Mod m : mods) {
            if (m.placeholder || m.failed) continue;
            Boolean w = whitelisted(m.id);
            if (w != null) m.enabled = w;
            m.folded = foldedState.containsKey(m.id) ? foldedState.get(m.id) : true;
            if (m.enabled) runOn(m, "mod_enabled", new double[0]);
        }
        rebuildSettings();
        lastLoadMs = System.currentTimeMillis() - t0;
    }

    /** 热重载：保留开关与设置偏好，重新扫描目录并编译全部模组。 */
    public void reload() {
        loadAll();
        if (session != null) session.onModsChanged();
    }

    /** 卸载模组（删除目录并清理偏好），返回是否成功。 */
    public boolean uninstall(String id) {
        Mod m = byId.get(id);
        if (m == null || m.builtin || m.dir.isEmpty()) return false;
        File dir = new File(m.dir);
        if (!deleteTree(dir)) return false;
        Map<String, String> p = readPrefs();
        boolean changed = false;
        List<String> drop = new ArrayList<>();
        for (String k : p.keySet()) {
            if (k.equals("on." + id) || k.startsWith("fold." + id + ".") || k.equals("fold." + id)
                    || k.startsWith("set." + id + ".")) drop.add(k);
        }
        for (String k : drop) { p.remove(k); changed = true; }
        if (changed) writePrefs(p);
        reload();
        return true;
    }

    public List<LoadRecord> loadReport() {
        return new ArrayList<>(loadReport);
    }

    public long lastLoadMs() {
        return lastLoadMs;
    }

    public boolean isFolded(String id) {
        Boolean v = foldedState.get(id);
        return v == null ? true : v;
    }

    public void setFolded(String id, boolean folded) {
        foldedState.put(id, folded);
        Mod m = byId.get(id);
        if (m != null) m.folded = folded;
        Map<String, String> p = readPrefs();
        p.put("fold." + id, folded ? "1" : "0");
        writePrefs(p);
    }

    public int apiVersion() {
        return API_VERSION;
    }

    private void warnLimit(List<Mod> loaded) {
        for (int i = MAX_MODS; i < loaded.size(); i++) {
            Mod m = loaded.get(i);
            m.failed = true;
            m.loadStage = "limit";
            m.error = "mod count exceeds " + MAX_MODS;
        }
    }

    /** 依赖拓扑排序：先剔除版本/API 不兼容者，再按 requires 与 load_after 拓扑排序，检测循环与冲突。 */
    private List<Mod> resolveDependencies(List<Mod> loaded) {
        Map<String, Mod> all = new LinkedHashMap<>();
        for (Mod m : loaded) all.put(m.id, m);
        // 1. 清单版本与 API 校验
        for (Mod m : loaded) {
            if (m.failed) continue;
            m.loadStage = "compat";
            if (m.manifest.apiVersion < 1 || m.manifest.apiVersion > API_VERSION) {
                fail(m, "unsupported api_version " + m.manifest.apiVersion + " (engine supports 1.." + API_VERSION + ")");
                continue;
            }
            if (!ModManifest.satisfies(ModManifest.CURRENT_ENGINE, m.manifest.engineVersion)) {
                fail(m, "requires engine " + m.manifest.engineVersion + ", current " + ModManifest.CURRENT_ENGINE);
                continue;
            }
            if (!ModManifest.satisfies(ModManifest.CURRENT_GAME, m.manifest.gameVersion)) {
                fail(m, "requires game " + m.manifest.gameVersion + ", current " + ModManifest.CURRENT_GAME);
                continue;
            }
        }
        // 2. 依赖与冲突校验
        for (Mod m : loaded) {
            if (m.failed) continue;
            m.loadStage = "deps";
            for (String dep : m.manifest.requires) {
                Mod other = all.get(dep);
                if (other == null || other.failed) {
                    fail(m, "missing or failed dependency '" + dep + "'");
                    break;
                }
            }
            if (m.failed) continue;
            for (String c : m.manifest.conflicts) {
                if (all.containsKey(c) && !all.get(c).failed) {
                    fail(m, "conflicts with '" + c + "'");
                    break;
                }
            }
        }
        // 3. Kahn 拓扑排序（依赖先加载，同层按 priority + id）
        List<Mod> ready = new ArrayList<>();
        Map<String, Integer> indeg = new LinkedHashMap<>();
        Map<String, List<String>> edges = new LinkedHashMap<>();
        for (Mod m : loaded) {
            if (m.failed) continue;
            int deg = 0;
            for (String dep : m.manifest.requires) {
                if (all.containsKey(dep) && !all.get(dep).failed) { deg++; addEdge(edges, dep, m.id); }
            }
            for (String after : m.manifest.loadAfter) {
                if (all.containsKey(after) && !all.get(after).failed && !m.manifest.requires.contains(after)) {
                    deg++; addEdge(edges, after, m.id);
                }
            }
            indeg.put(m.id, deg);
            if (deg == 0) ready.add(m);
        }
        Comparator<Mod> order = new Comparator<Mod>() {
            @Override
            public int compare(Mod a, Mod b) {
                if (a.manifest.priority != b.manifest.priority) return a.manifest.priority < b.manifest.priority ? -1 : 1;
                return a.id.compareTo(b.id);
            }
        };
        Collections.sort(ready, order);
        List<Mod> result = new ArrayList<>();
        while (!ready.isEmpty()) {
            Mod cur = ready.remove(0);
            result.add(cur);
            List<String> next = edges.get(cur.id);
            if (next != null) {
                for (String nid : next) {
                    Integer d = indeg.get(nid);
                    if (d == null) continue;
                    d = d - 1;
                    indeg.put(nid, d);
                    if (d == 0) {
                        Mod nm = all.get(nid);
                        if (nm != null) {
                            ready.add(nm);
                            Collections.sort(ready, order);
                        }
                    }
                }
            }
        }
        int expected = 0;
        for (Mod m : loaded) if (!m.failed) expected++;
        if (result.size() < expected) {
            for (Mod m : loaded) {
                if (m.failed || result.contains(m)) continue;
                fail(m, "circular dependency detected");
            }
        }
        for (Mod m : result) if (!m.failed) m.loadStage = "ready";
        // 失败模组也保留在列表中，便于设置页显示诊断信息
        for (Mod m : loaded) if (m.failed) result.add(m);
        return result;
    }

    private static void addEdge(Map<String, List<String>> edges, String from, String to) {
        List<String> l = edges.get(from);
        if (l == null) { l = new ArrayList<>(); edges.put(from, l); }
        if (!l.contains(to)) l.add(to);
    }

    private void fail(Mod m, String msg) {
        m.failed = true;
        m.loadStage = "failed";
        m.error = msg;
        warn(m, msg);
    }

    private void addBroken(String id, String msg) {
        ModManifest mf = new ModManifest();
        mf.id = id;
        mf.name = id;
        mf.nameEn = id;
        mf.version = "?";
        Mod m = new Mod(this, id, "", false, mf);
        m.failed = true;
        m.loadStage = "manifest";
        m.error = msg;
        register(m);
    }

    private void register(Mod m) {
        if (mods.size() >= MAX_MODS) return;
        mods.add(m);
        byId.put(m.id, m);
        loadReport.add(new LoadRecord(m.id, m.loadStage, m.loadMs, m.error, m.warnings.toString()));
    }

    private Mod readDir(File dir) {
        long t0 = System.currentTimeMillis();
        String fallback = sanitize(dir.getName());
        try {
            File mf = new File(dir, MANIFEST_JSON);
            String mfName = MANIFEST_JSON;
            if (!mf.isFile()) {
                mf = new File(dir, MANIFEST);
                mfName = MANIFEST;
            }
            if (!mf.isFile()) {
                return broken(fallback, "missing " + MANIFEST + " / " + MANIFEST_JSON, t0);
            }
            ModManifest m = ModManifest.parse(readText(mf));
            Mod mod = new Mod(this, m.id, dir.getPath(), false, m);
            mod.manifestFile = mfName;
            mod.loadStage = "manifest";
            readState(mod, dir);
            readAssets(mod, dir);
            File js = new File(dir, SCRIPT);
            String script = js.isFile() ? readText(js) : "";
            compileMod(mod, script);
            mod.loadStage = mod.failed ? "failed" : "ready";
            mod.loadMs = System.currentTimeMillis() - t0;
            return mod;
        } catch (Exception e) {
            return broken(fallback, e.getMessage() == null ? e.toString() : e.getMessage(), t0);
        }
    }

    private Mod broken(String id, String msg, long t0) {
        ModManifest mf = new ModManifest();
        mf.id = id;
        mf.name = id;
        mf.nameEn = id;
        mf.version = "?";
        Mod m = new Mod(this, id, "", false, mf);
        m.failed = true;
        m.loadStage = "manifest";
        m.error = msg;
        m.loadMs = System.currentTimeMillis() - t0;
        return m;
    }

    private void readAssets(Mod mod, File dir) {
        File assetsDir = new File(dir, ASSETS);
        if (!assetsDir.isDirectory()) return;
        File[] fs = assetsDir.listFiles();
        if (fs == null) return;
        Arrays.sort(fs, new Comparator<File>() {
            @Override
            public int compare(File a, File b) { return a.getName().compareTo(b.getName()); }
        });
        int count = 0;
        for (File f : fs) {
            if (!f.isFile() || count++ >= MAX_ASSET_FILES) continue;
            if (f.length() > MAX_ASSET_BYTES) {
                warn(mod, "asset '" + f.getName() + "' exceeds " + MAX_ASSET_BYTES + " bytes");
                continue;
            }
            try {
                mod.assets.put(f.getName(), readText(f));
            } catch (Exception ignored) {
            }
        }
    }

    private void compileMod(Mod mod, String script) {
        for (ModManifest.Decl d : mod.manifest.declarations) {
            if (d.hook.startsWith("settings.")) continue;
            if (!d.hook.startsWith("hud") && !d.hook.startsWith("status") && !d.hook.startsWith("scene.") && !d.hook.equals("mod")) {
                warn(mod, "declare block '" + d.hook + "' is not a display/scene target; ignored");
                continue;
            }
            Map<String, Object> p = new LinkedHashMap<>(d.nodes);
            Script.Act a = mod.script.makeDeclaredAct(d.hook, d.name == null ? "ok" : d.name, p);
            if (d.body != null) a.silentPut("text", d.body);
            mod.declared.add(d.hook + "#" + (d.name == null ? "" : d.name));
        }
        if (script != null && !script.isEmpty()) {
            List<String> errors = mod.script.compile(script);
            if (!errors.isEmpty()) {
                mod.failed = true;
                mod.error = join(errors, "; ");
            }
        }
    }

    private static String join(List<String> l, String sep) {
        StringBuilder sb = new StringBuilder();
        for (String s : l) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(s);
        }
        return sb.toString();
    }

    private void readState(Mod mod, File dir) {
        try {
            File f = new File(dir, STATE);
            if (!f.isFile()) return;
            for (String line : readText(f).split("\n")) {
                int i = line.indexOf('=');
                if (i <= 0) continue;
                String k = line.substring(0, i).trim();
                String v = line.substring(i + 1).trim();
                try {
                    mod.state.put(k, MiniJson.parse(v));
                } catch (Exception e) {
                    mod.state.put(k, v);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void saveState(Mod mod) {
        if (mod.builtin || mod.dir.isEmpty()) return;
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Object> e : mod.state.entrySet()) {
                sb.append(e.getKey()).append('=').append(MiniJson.write(e.getValue())).append('\n');
            }
            writeText(new File(mod.dir, STATE), sb.toString());
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------------ 开关

    private File prefsFile() {
        return new File(dataDir, "mod_prefs.txt");
    }

    private Boolean whitelisted(String id) {
        String v = readPrefs().get("on." + id);
        if (v == null) return null;
        return "1".equals(v);
    }

    private void setWhitelisted(String id, boolean on) {
        Map<String, String> p = readPrefs();
        p.put("on." + id, on ? "1" : "0");
        writePrefs(p);
    }

    private void saveSettingPref(String modId, String key, Object v) {
        Map<String, String> p = readPrefs();
        p.put("set." + modId + "." + key, MiniJson.write(v));
        writePrefs(p);
    }

    private void writePrefs(Map<String, String> p) {
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> e : p.entrySet()) sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
            File target = prefsFile();
            File tmp = new File(dataDir, ".mod_prefs.tmp");
            writeText(tmp, sb.toString());
            if (target.exists() && !target.delete()) return;
            tmp.renameTo(target);
        } catch (Exception ignored) {
        }
    }

    private Map<String, String> readPrefs() {
        Map<String, String> out = new LinkedHashMap<>();
        File f = prefsFile();
        if (!f.isFile()) return out;
        try {
            for (String line : readText(f).split("\n")) {
                int i = line.indexOf('=');
                if (i > 0) out.put(line.substring(0, i).trim(), line.substring(i + 1).trim());
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public boolean isEnabled(String id) {
        Mod m = byId.get(id);
        return m != null && m.enabled && !m.failed;
    }

    public void setEnabled(String id, boolean on) {
        Mod m = byId.get(id);
        if (m == null || m.failed || m.placeholder) return;
        if (m.enabled == on) return;
        m.enabled = on;
        setWhitelisted(id, on);
        if (on) {
            runOn(m, "mod_enabled", new double[0]);
            runOn(m, "settings_changed", new double[0]);
        } else {
            runOn(m, "mod_disabled", new double[0]);
        }
        if (session != null) session.onModsChanged();
    }

    // ------------------------------------------------------------------ 设置项

    private void rebuildSettings() {
        settings.clear();
        for (Mod m : mods) {
            m.settingItems.clear();
            parseSettings(m);
        }
    }

    private void parseSettings(Mod m) {
        Map<String, String> saved = readPrefs();
        for (ModManifest.Decl d : m.manifest.declarations) {
            if (!d.hook.startsWith("settings.")) continue;
            String key = d.name == null ? "" : d.name;
            if (key.isEmpty()) continue;
            String type = d.hook.substring("settings.".length());
            Map<String, Object> p = new LinkedHashMap<>(d.nodes);
            if (p.get("options_en") == null && p.get("options_en_items") instanceof List) {
                // 兼容 options = { "英文标签" = "值" } 的写法
                p.put("options_en", p.get("options"));
            }
            if (type.equals("checkbox")) type = "toggle";
            if (type.equals("select")) type = "choice";
            if (!(type.equals("toggle") || type.equals("slider") || type.equals("choice") || type.equals("text") || type.equals("label") || type.equals("button"))) {
                warn(m, "unknown setting type 'settings." + type + "'");
                continue;
            }
            if (type.equals("label") || type.equals("button")) {
                String label = str(p.get("label"), key);
                String labelEn = str(p.get("label_en"), label);
                Object cur = p.get("value");
                if (cur != null) m.settings.put(key, cur);
                SettingItem it = new SettingItem(key, type, p, m.id);
                m.settingItems.put(key, it);
                settings.add(it);
                continue;
            }
            SettingItem it = new SettingItem(key, type, p, m.id);
            Object cur = m.settings.containsKey(key) ? m.settings.get(key) : defaultOf(it);
            String sv = saved.get("set." + m.id + "." + key);
            if (sv != null) {
                Object pv = MiniJson.parse(sv);
                if (pv != null) cur = pv;
            }
            m.settings.put(key, normalize(it, cur));
            SettingItem old = m.settingItems.get(key);
            if (old != null) {
                int idx = settings.indexOf(old);
                if (idx >= 0) settings.set(idx, it);
            } else {
                settings.add(it);
            }
            m.settingItems.put(key, it);
        }
    }

    private static Object defaultOf(SettingItem it) {
        if (it.type.equals("toggle")) return boolOf(it.defObj) ? Boolean.TRUE : Boolean.FALSE;
        if (it.type.equals("slider")) return dbl(it.defObj, 0.0);
        if (it.type.equals("choice")) {
            if (it.defObj == null) return it.optionValues.isEmpty() ? "" : it.optionValues.get(0);
            if (it.defObj instanceof Number) {
                int idx = (int) dbl(it.defObj, 0);
                if (idx < 0 || idx >= it.optionValues.size()) idx = 0;
                return it.optionValues.isEmpty() ? "" : it.optionValues.get(idx);
            }
            String s = String.valueOf(it.defObj);
            if (it.optionValues.contains(s)) return s;
            return it.optionValues.isEmpty() ? s : it.optionValues.get(0);
        }
        return it.defObj == null ? "" : String.valueOf(it.defObj);
    }

    static Object normalize(SettingItem it, Object v) {
        if (it.type.equals("toggle")) return boolOf(v) ? Boolean.TRUE : Boolean.FALSE;
        if (it.type.equals("slider")) {
            double d = dbl(v, it.def);
            double lo = Math.min(it.min, it.max);
            double hi = Math.max(it.min, it.max);
            if (d < lo) d = lo;
            if (d > hi) d = hi;
            if (it.step > 0.0) {
                d = lo + Math.round((d - lo) / it.step) * it.step;
                if (d < lo) d = lo;
                if (d > hi) d = hi;
            }
            return d;
        }
        if (it.type.equals("choice")) {
            if (v instanceof Number && !it.optionValues.isEmpty()) {
                int idx = ((Number) v).intValue();
                if (idx < 0 || idx >= it.optionValues.size()) idx = 0;
                return it.optionValues.get(idx);
            }
            String s = str(v, "");
            if (it.optionValues.contains(s)) return s;
            if (!it.optionValues.isEmpty()) return it.optionValues.get(0);
            return s;
        }
        return v == null ? "" : String.valueOf(v);
    }

    public Object getSetting(String modId, String key) {
        Mod m = byId.get(modId);
        if (m == null) return null;
        return m.settings.get(key);
    }

    public void setSetting(String modId, String key, Object value) {
        Mod m = byId.get(modId);
        if (m == null) return;
        SettingItem it = m.settingItems.get(key);
        if (it == null) return;
        if (it.type.equals("button")) {
            if (m.enabled && !m.failed) runOn(m, "settings_" + key, new double[0]);
            if (session != null) session.onModsChanged();
            return;
        }
        if (it.type.equals("label")) return;
        Object v = normalize(it, value);
        Object old = m.settings.get(key);
        if (old != null && old.equals(v)) return;
        m.settings.put(key, v);
        saveSettingPref(m.id, key, v);
        if (m.enabled && !m.failed) {
            m.script.setSettingsInput(m.settings);
            runOn(m, "settings_changed", new double[0]);
            runOn(m, "settings_" + key, new double[0]);
        }
        if (session != null) session.onModsChanged();
    }

    // ------------------------------------------------------------------ 钩子执行

    private final Map<String, Object> lastOut = new LinkedHashMap<>();

    public Object output(String key) {
        return lastOut.get(key);
    }

    public String output(String hook, String key) {
        return output(key) == null ? null : String.valueOf(output(key));
    }

    public boolean dispatch(String hook, double a, double b, double c, float[] out) {
        if (!hasHook(hook)) {
            if (out != null) {
                out[0] = Float.NaN;
                out[1] = Float.NaN;
                out[2] = Float.NaN;
            }
            lastOut.clear();
            return false;
        }
        if (out != null) {
            out[0] = Float.NaN;
            out[1] = Float.NaN;
            out[2] = Float.NaN;
        }
        boolean hit = false;
        Object text = null;
        String leftText = null;
        double[] nums = null;
        for (Mod m : mods) {
            if (!m.enabled || m.failed || m.placeholder) continue;
            try {
                if (m.script.hasHook(hook)) {
                    m.script.setGame(core);
                    boolean ok = m.script.run(hook, new double[]{a, b, c, 0.0});
                    if (!ok) continue;
                    hit = true;
                    Object t = m.script.takeText();
                    if (t != null) text = t;
                    if (hook.equals("hud") || hook.equals("status")) {
                        for (Script.Act act : m.script.actList()) {
                            Object at = act.get("text");
                            if (at != null) text = at;
                            Object lt = act.get("leftText");
                            if (lt != null) leftText = String.valueOf(lt);
                        }
                    }
                    Object n0 = m.script.peekRequest(0);
                    if (out != null && n0 != null) {
                        out[0] = (float) Script.asNum(n0);
                        Object n1 = m.script.peekRequest(1);
                        if (n1 != null) out[1] = (float) Script.asNum(n1);
                        Object n2 = m.script.peekRequest(2);
                        if (n2 != null) out[2] = (float) Script.asNum(n2);
                    }
                }
                // 静态声明：hud/status 的可直接显示文本与默认属性
                if (text == null) {
                    for (ModManifest.Decl d : m.manifest.declarations) {
                        if (d.hook.equals(hook) && d.body != null) text = d.body;
                        else if (d.hook.equals(hook + "#") && d.nodes.get("text") != null) text = d.nodes.get("text");
                    }
                }
            } catch (Script.ModException e) {
                warn(m, e.getMessage());
                m.script.reset();
            } catch (RuntimeException e) {
                warn(m, "runtime error: " + e);
            }
        }
        if (!hit) return false;
        lastOut.clear();
        if (text != null) lastOut.put("text", text);
        if (leftText != null) lastOut.put("leftText", leftText);
        return true;
    }

    private static boolean isEventName(String name) {
        if (name == null || name.isEmpty() || name.length() > 32) return false;
        char c0 = name.charAt(0);
        if (!((c0 >= 'a' && c0 <= 'z') || (c0 >= 'A' && c0 <= 'Z') || c0 == '_')) return false;
        for (int i = 1; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_')) return false;
        }
        for (String r : RESERVED_EVENTS) if (r.equals(name)) return false;
        return true;
    }

    private boolean enqueueEvent(Mod sender, String target, List<Object> args, boolean directed) {
        int base = directed ? 1 : 0;
        String hook = args.size() > base ? String.valueOf(args.get(base)) : "";
        if (!isEventName(hook)) {
            warn(sender, "invalid event name '" + hook + "'");
            return false;
        }
        String to = directed ? (args.isEmpty() ? "" : String.valueOf(args.get(0))) : null;
        if (directed && (to == null || to.isEmpty())) {
            warn(sender, "send requires a target mod id");
            return false;
        }
        if (eventQueue.size() >= MAX_EVENT_QUEUE) {
            warn(sender, "event queue full, dropped '" + hook + "'");
            return false;
        }
        double a = args.size() > base + 1 ? dbl(args.get(base + 1), 0.0) : 0.0;
        double b = args.size() > base + 2 ? dbl(args.get(base + 2), 0.0) : 0.0;
        double c = args.size() > base + 3 ? dbl(args.get(base + 3), 0.0) : 0.0;
        eventQueue.addLast(new ModEvent(sender.id, to, hook, a, b, c));
        return true;
    }

    public void dispatchEvents() {
        if (dispatchingEvents || eventQueue.isEmpty()) return;
        dispatchingEvents = true;
        try {
            int n = 0;
            while (!eventQueue.isEmpty() && n < MAX_EVENTS_PER_FRAME) {
                ModEvent e = eventQueue.pollFirst();
                n++;
                for (Mod m : mods) {
                    if (!m.enabled || m.failed || m.placeholder) continue;
                    if (e.target == null) {
                        if (m.id.equals(e.from)) continue;
                    } else if (!m.id.equals(e.target)) {
                        continue;
                    }
                    if (!m.script.hasHook(e.hook)) continue;
                    try {
                        m.script.setGame(core);
                        m.script.setScene(scene);
                        m.script.setTick(sceneTick);
                        m.script.setSettingsInput(m.settings);
                        m.script.run(e.hook, new double[]{e.a, e.b, e.c, 0.0});
                    } catch (Script.ModException ex) {
                        warn(m, ex.getMessage());
                        m.script.reset();
                    } catch (RuntimeException ex) {
                        warn(m, "runtime error: " + ex);
                    }
                }
            }
        } finally {
            dispatchingEvents = false;
        }
    }

    private void runOn(Mod m, String hook, double[] args) {
        if (!m.enabled || m.failed) return;
        try {
            m.script.setGame(core);
            m.script.setSettingsInput(m.settings);
            m.script.run(hook, args);
        } catch (Script.ModException e) {
            warn(m, e.getMessage());
            m.script.reset();
        } catch (RuntimeException e) {
            warn(m, "runtime error: " + e);
        }
    }

    void warn(Mod m, String msg) {
        long now = System.currentTimeMillis();
        if (m.lastWarn != 0 && now - m.lastWarn < 1500) return;
        m.lastWarn = now;
        if (m.warnings.length() > 0) m.warnings.append(" | ");
        m.warnings.append(msg);
        if (m.warnings.length() > 400) m.warnings.delete(0, m.warnings.length() - 400);
    }

    // ------------------------------------------------------------------ 场景

    public Scene scene() {
        return scene;
    }

    /** 应用所有已启用模组对场景的修改：先写入基础场景数据，再执行 scene 钩子与声明。 */
    public void renderScene(float[] out) {
        scene.begin(null, 0, 0);
        if (session != null) scene.packBase(session);
        for (Mod m : mods) {
            if (!m.enabled || m.failed || m.placeholder) continue;
            try {
                if (m.script.hasHook("scene")) {
                    m.script.setGame(core);
                    m.script.setScene(scene);
                    m.script.setTick(sceneTick);
                    m.script.setSettingsInput(m.settings);
                    m.script.run("scene", new double[]{0, 0, 0, 0});
                }
            } catch (Script.ModException e) {
                warn(m, e.getMessage());
                m.script.reset();
            } catch (RuntimeException e) {
                warn(m, "runtime error: " + e);
            }
        }
        dispatchEvents();
        sceneTick += 1.0 / 60.0;
        System.arraycopy(scene.data, 0, out, 0, Math.min(out.length, scene.data.length));
    }

    private Object hostCall(Mod mod, String name, List<Object> args) {
        String key;
        switch (name) {
            case "get":
            case "state_get": {
                key = args.size() > 0 ? String.valueOf(args.get(0)) : "";
                Object v = mod.state.get(key);
                return v == null ? (args.size() > 1 ? args.get(1) : 0.0) : v;
            }
            case "set":
            case "state_set": {
                if (args.size() >= 2) {
                    mod.state.put(String.valueOf(args.get(0)), args.get(1));
                    saveState(mod);
                    return args.get(1);
                }
                return 0.0;
            }
            case "asset": {
                if (args.isEmpty()) return args.size() > 1 ? args.get(1) : "";
                String a = mod.assets.get(String.valueOf(args.get(0)));
                return a == null ? (args.size() > 1 ? args.get(1) : "") : a;
            }
            case "assets": {
                List<Object> out = new ArrayList<>();
                out.addAll(mod.assets.keySet());
                return out;
            }
            case "setting":
            case "get_setting": {
                Object v = args.size() > 0 ? mod.settings.get(String.valueOf(args.get(0))) : null;
                return v == null ? (args.size() > 1 ? args.get(1) : 0.0) : v;
            }
            case "set_setting": {
                if (args.size() >= 2) {
                    setSetting(mod.id, String.valueOf(args.get(0)), args.get(1));
                    return args.get(1);
                }
                return 0.0;
            }
            case "toast":
                if (args.size() > 0 && toastSink != null) toastSink.onToast(mod.manifest.displayName(1), String.valueOf(args.get(0)));
                return 0.0;
            case "log":
                return 0.0;
            case "warn":
            case "error":
                warn(mod, args.isEmpty() ? "warn" : String.valueOf(args.get(0)));
                return 0.0;
            case "now":
                return (double) (System.currentTimeMillis() / 1000L);
            case "millis":
                return (double) System.currentTimeMillis();
            case "random":
                return Math.random();
            case "random_int": {
                int n = args.isEmpty() ? 0 : (int) dbl(args.get(0), 0);
                return n <= 0 ? 0.0 : (double) (int) (Math.random() * n);
            }
            case "id":
                return mod.id;
            case "name":
                return mod.manifest.displayName(1);
            case "version":
                return mod.manifest.version;
            case "enabled":
                return mod.enabled ? 1.0 : 0.0;
            case "api_version":
                return (double) API_VERSION;
            case "engine_version":
                return com.rime.physics.RimeWorld.version();
            case "game_version":
                return ModManifest.CURRENT_GAME;
            case "has_mod": {
                key = args.size() > 0 ? String.valueOf(args.get(0)) : "";
                return byId.containsKey(key) ? 1.0 : 0.0;
            }
            case "mod_enabled": {
                key = args.size() > 0 ? String.valueOf(args.get(0)) : "";
                return isEnabled(key) ? 1.0 : 0.0;
            }
            case "mod_version": {
                key = args.size() > 0 ? String.valueOf(args.get(0)) : "";
                Mod other = byId.get(key);
                return other == null ? "" : other.manifest.version;
            }
            case "broadcast":
                return enqueueEvent(mod, null, args, false) ? 1.0 : 0.0;
            case "send":
                return enqueueEvent(mod, null, args, true) ? 1.0 : 0.0;
            case "mods": {
                List<Object> out = new ArrayList<>();
                for (Mod m : mods) {
                    if (m.enabled && !m.failed && !m.placeholder) out.add(m.id);
                }
                return out;
            }
            case "reload":
                reload();
                return 1.0;
            default:
                warn(mod, "unknown function '" + name + "'");
                return 0.0;
        }
    }

    // ------------------------------------------------------------------ 导入模组包

    public static final int MAX_PACKAGE_BYTES = 2 * 1024 * 1024;
    public static final int MAX_PACKAGE_FILES = 64;
    public static final int MAX_FILE_BYTES = 256 * 1024;
    public static final int MAX_TOTAL_BYTES = 1024 * 1024;

    public static final class ImportResult {
        public boolean ok;
        public String modId = "";
        public String name = "";
        public int apiVersion = 1;
        public int assetCount = 0;
        public String error = "";
    }

    /**
     * 导入 zip 模组包。包内根目录（或唯一一层子目录）需包含 mod.txt 或 mod.json，
     * 可选 mod.js 与 assets/* 文本资源。危险路径（绝对路径 / ..）、系统垃圾文件会被忽略；
     * 清单、API 版本、脚本语法与资源限制全部校验通过后才原子写入 files/rime/mods/&lt;id&gt;/。
     */
    public ImportResult importZip(byte[] zipBytes) {
        ImportResult res = new ImportResult();
        if (zipBytes == null || zipBytes.length == 0) {
            res.error = "empty package";
            return res;
        }
        if (zipBytes.length > MAX_PACKAGE_BYTES) {
            res.error = "package too large (limit 2 MB)";
            return res;
        }
        Map<String, byte[]> files = new LinkedHashMap<>();
        int totalBytes = 0;
        int entryCount = 0;
        try (ZipInputStream zin = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry en;
            byte[] buf = new byte[4096];
            while ((en = zin.getNextEntry()) != null) {
                if (en.isDirectory()) continue;
                if (++entryCount > MAX_PACKAGE_FILES) {
                    res.error = "too many files in package";
                    return res;
                }
                String raw = en.getName().replace('\\', '/');
                while (raw.startsWith("./")) raw = raw.substring(2);
                if (raw.isEmpty() || raw.startsWith("/") || raw.contains("../") || raw.endsWith("/..") || raw.equals("..") || raw.indexOf('\0') >= 0) {
                    continue;
                }
                if (raw.startsWith("__MACOSX/")) continue;
                String base = raw.substring(raw.lastIndexOf('/') + 1);
                if (base.startsWith("._") || base.isEmpty()) continue;
                boolean isManifest = base.equals(MANIFEST) || base.equals(MANIFEST_JSON);
                boolean isScript = base.equals(SCRIPT);
                boolean isAsset = (raw.startsWith(ASSETS + "/") || raw.contains("/" + ASSETS + "/")) && base.length() <= 64;
                boolean wanted = isManifest || isScript || isAsset;
                ByteArrayOutputStream keep = wanted ? new ByteArrayOutputStream() : null;
                int fileBytes = 0;
                int r;
                while ((r = zin.read(buf)) >= 0) {
                    if (r == 0) continue;
                    fileBytes += r;
                    int limit = isAsset ? MAX_ASSET_BYTES : MAX_FILE_BYTES;
                    if (fileBytes > limit || totalBytes + fileBytes > MAX_TOTAL_BYTES) {
                        res.error = "package file too large";
                        return res;
                    }
                    if (keep != null) keep.write(buf, 0, r);
                }
                if (keep != null) {
                    totalBytes += fileBytes;
                    files.put(raw, keep.toByteArray());
                }
                zin.closeEntry();
            }
        } catch (Exception e) {
            res.error = "invalid zip: " + (e.getMessage() == null ? e.toString() : e.getMessage());
            return res;
        }
        // 选择最浅层且唯一的清单（mod.txt 或 mod.json）
        List<String> cands = new ArrayList<>();
        int bestDepth = Integer.MAX_VALUE;
        for (String p : files.keySet()) {
            String base = p.substring(p.lastIndexOf('/') + 1);
            if (!base.equals(MANIFEST) && !base.equals(MANIFEST_JSON)) continue;
            int depth = p.contains("/") ? p.split("/").length - 1 : 0;
            if (depth < bestDepth) {
                bestDepth = depth;
                cands.clear();
                cands.add(p);
            } else if (depth == bestDepth) {
                cands.add(p);
            }
        }
        if (cands.isEmpty()) {
            res.error = "missing " + MANIFEST + " or " + MANIFEST_JSON + " in package";
            return res;
        }
        if (cands.size() > 1) {
            res.error = "multiple manifests found in package";
            return res;
        }
        String manifestPath = cands.get(0);
        String manifestName = manifestPath.substring(manifestPath.lastIndexOf('/') + 1);
        String prefix = manifestPath.contains("/") ? manifestPath.substring(0, manifestPath.lastIndexOf('/') + 1) : "";
        String mfText = new String(files.get(manifestPath), StandardCharsets.UTF_8);
        ModManifest mf;
        try {
            mf = ModManifest.parse(mfText);
        } catch (ModManifest.ParseError e) {
            res.error = manifestName + ": " + e.getMessage();
            return res;
        }
        if (!ModManifest.satisfies(ModManifest.CURRENT_ENGINE, mf.engineVersion)) {
            res.error = "requires engine " + mf.engineVersion + ", current " + ModManifest.CURRENT_ENGINE;
            return res;
        }
        if (!ModManifest.satisfies(ModManifest.CURRENT_GAME, mf.gameVersion)) {
            res.error = "requires game " + mf.gameVersion + ", current " + ModManifest.CURRENT_GAME;
            return res;
        }
        byte[] scBytes = files.get(prefix + SCRIPT);
        String scText = scBytes == null ? "" : new String(scBytes, StandardCharsets.UTF_8);
        if (!scText.trim().isEmpty()) {
            Script probe = new Script(new Script.Host() {
                @Override
                public Object call(String name, List<Object> args) {
                    return 0.0;
                }
            }, MAX_STEPS);
            List<String> errs = probe.compile(scText);
            if (!errs.isEmpty()) {
                res.error = SCRIPT + ": " + join(errs, "; ");
                return res;
            }
        }
        List<Map.Entry<String, byte[]>> assetEntries = new ArrayList<>();
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            String p = e.getKey();
            if (p.startsWith(ASSETS + "/") || p.contains("/" + ASSETS + "/")) {
                assetEntries.add(e);
            }
        }
        if (assetEntries.size() > MAX_ASSET_FILES) {
            res.error = "too many assets (limit " + MAX_ASSET_FILES + ")";
            return res;
        }
        File modsRoot = new File(dataDir, DIR);
        if (!modsRoot.isDirectory() && !modsRoot.mkdirs()) {
            res.error = "cannot create mods dir";
            return res;
        }
        File tmp = new File(modsRoot, "." + mf.id + ".importing");
        deleteTree(tmp);
        try {
            writeText(new File(tmp, manifestName), mfText);
            if (scBytes != null) writeText(new File(tmp, SCRIPT), scText);
            for (Map.Entry<String, byte[]> e : assetEntries) {
                String rel = e.getKey();
                int ai = rel.indexOf(ASSETS + "/");
                String name = rel.substring(ai + ASSETS.length() + 1);
                if (name.isEmpty() || name.contains("/") || name.contains("..")) continue;
                writeText(new File(new File(tmp, ASSETS), name), new String(e.getValue(), StandardCharsets.UTF_8));
                res.assetCount++;
            }
            File target = new File(modsRoot, mf.id);
            if (target.exists() && !deleteTree(target)) {
                res.error = "cannot replace existing mod";
                deleteTree(tmp);
                return res;
            }
            if (!tmp.renameTo(target)) {
                res.error = "cannot install mod";
                deleteTree(tmp);
                return res;
            }
        } catch (IOException e) {
            deleteTree(tmp);
            res.error = "write failed: " + e.getMessage();
            return res;
        }
        res.ok = true;
        res.modId = mf.id;
        res.name = mf.displayName(0);
        res.apiVersion = mf.apiVersion;
        return res;
    }

    private static boolean deleteTree(File f) {
        if (f == null || !f.exists()) return true;
        if (f.isDirectory()) {
            File[] cs = f.listFiles();
            if (cs != null) {
                for (File c : cs) {
                    if (!deleteTree(c)) return false;
                }
            }
        }
        return f.delete();
    }

    // ------------------------------------------------------------------ 工具

    public static String readText(File f) throws IOException {
        try (InputStream in = new FileInputStream(f)) {
            byte[] b = new byte[(int) f.length()];
            int off = 0;
            while (off < b.length) {
                int r = in.read(b, off, b.length - off);
                if (r < 0) break;
                off += r;
            }
            return new String(b, 0, off, StandardCharsets.UTF_8);
        }
    }

    public static void writeText(File f, String text) throws IOException {
        File p = f.getParentFile();
        if (p != null && !p.isDirectory()) p.mkdirs();
        try (FileOutputStream out = new FileOutputStream(f)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    static String sanitize(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length() && sb.length() < 32; i++) {
            char c = Character.toLowerCase(s.charAt(i));
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_') sb.append(c);
            else sb.append('_');
        }
        return sb.length() == 0 ? "mod" : sb.toString();
    }

    public static String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }

    public static double dbl(Object o, double def) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o instanceof Boolean) return ((Boolean) o) ? 1.0 : 0.0;
        if (o instanceof CharSequence) {
            try {
                return Double.parseDouble(o.toString().trim());
            } catch (Exception e) {
                return def;
            }
        }
        return def;
    }

    public static boolean boolOf(Object o) {
        if (o instanceof Boolean) return (Boolean) o;
        if (o instanceof Number) return ((Number) o).doubleValue() != 0.0;
        if (o instanceof CharSequence) {
            String s = o.toString().trim().toLowerCase(Locale.US);
            return s.equals("true") || s.equals("1") || s.equals("on") || s.equals("yes");
        }
        return false;
    }

    @SuppressWarnings("unchecked")
    static List<String> list(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List) {
            for (Object v : (List<Object>) o) out.add(String.valueOf(v));
        } else if (o != null) {
            out.add(String.valueOf(o));
        }
        return out;
    }

    public static boolean isHookPath(String hook) {
        return !(hook.startsWith("settings.") || hook.startsWith("hud") || hook.startsWith("status") || hook.startsWith("scene.") || hook.equals("mod"));
    }

}
