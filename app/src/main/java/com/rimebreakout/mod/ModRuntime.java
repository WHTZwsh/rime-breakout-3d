package com.rimebreakout.mod;

import com.rimebreakout.GameCore;
import com.rimebreakout.GameSession;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 模组运行时：加载 files/mods 与内置模组、管理开关与设置、执行脚本钩子与场景扩展。
 *
 * 模组目录 files/mods/<id>/ 结构：
 *   mod.txt   清单（KV 格式；declare 为静态挂载点声明，hooks 为动作/场景默认属性）
 *   mod.js    自定脚本语言（见 Script）
 *   state.txt mod.get / mod.set 持久化的运行期数据
 */
public final class ModRuntime {
    public static final String DIR = "mods";
    public static final String MANIFEST = "mod.txt";
    public static final String SCRIPT = "mod.js";
    public static final String STATE = "state.txt";
    public static final int MAX_MODS = 32;
    public static final int MAX_STEPS = 20000;

    public interface ToastSink {
        void onToast(String title, String text);
    }

    public interface ModHost extends Script.Host {
        void toast(String text);

        Object get(String key, Object def);

        Object set(String key, Object value);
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
    private final List<Mod> mods = new ArrayList<>();
    private final Map<String, Mod> byId = new LinkedHashMap<>();
    private final List<SettingItem> settings = new ArrayList<>();
    private GameSession session;
    private GameCore core;
    private final Scene scene = new Scene();
    private double sceneTick;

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

    // ------------------------------------------------------------------ 加载

    public void loadAll() {
        mods.clear();
        byId.clear();
        settings.clear();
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
                    if (m != null) register(m);
                }
            }
        }
        for (Builtin b : Builtin.all()) {
            if (byId.containsKey(b.id)) continue;
            try {
                ModManifest mf = ModManifest.parse(b.manifest);
                Mod m = new Mod(this, mf.id, "", true, mf);
                compileMod(m, b.script);
                register(m);
            } catch (Exception e) {
                addBroken(b.id, "builtin error: " + e);
            }
        }
        for (Mod m : mods) {
            if (m.placeholder || m.failed) continue;
            Boolean w = whitelisted(m.id);
            if (w != null) m.enabled = w;
            if (m.enabled) runOn(m, "mod_enabled", new double[0]);
        }
        rebuildSettings();
    }

    private void addBroken(String id, String msg) {
        ModManifest mf = new ModManifest();
        mf.id = id;
        mf.name = id;
        mf.nameEn = id;
        mf.version = "?";
        Mod m = new Mod(this, id, "", false, mf);
        m.failed = true;
        m.error = msg;
        register(m);
    }

    private void register(Mod m) {
        if (mods.size() >= MAX_MODS) return;
        mods.add(m);
        byId.put(m.id, m);
    }

    private Mod readDir(File dir) {
        String fallback = sanitize(dir.getName());
        try {
            File mf = new File(dir, MANIFEST);
            if (!mf.isFile()) {
                addBroken(fallback, "missing " + MANIFEST);
                return null;
            }
            ModManifest m = ModManifest.parse(readText(mf));
            Mod mod = new Mod(this, m.id, dir.getPath(), false, m);
            readState(mod, dir);
            File js = new File(dir, SCRIPT);
            String script = js.isFile() ? readText(js) : "";
            compileMod(mod, script);
            return mod;
        } catch (Exception e) {
            addBroken(fallback, e.getMessage() == null ? e.toString() : e.getMessage());
            return null;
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
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> e : p.entrySet()) sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
            writeText(prefsFile(), sb.toString());
        } catch (Exception ignored) {
        }
    }

    private void saveSettingPref(String modId, String key, Object v) {
        Map<String, String> p = readPrefs();
        p.put("set." + modId + "." + key, MiniJson.write(v));
        try {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, String> e : p.entrySet()) sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
            writeText(prefsFile(), sb.toString());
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
        if (out != null) {
            out[0] = Float.NaN;
            out[1] = Float.NaN;
            out[2] = Float.NaN;
        }
        boolean hit = false;
        Object text = null;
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
        return true;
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
        if (session == null) return;
        scene.begin(null, 0, 0);
        scene.packBase(session);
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
        sceneTick += 1.0 / 60.0;
        System.arraycopy(scene.data, 0, out, 0, Math.min(out.length, scene.data.length));
    }

    private Object hostCall(Mod mod, String name, List<Object> args) {
        switch (name) {
            case "get":
            case "state_get": {
                Object v = args.size() > 0 ? mod.state.get(String.valueOf(args.get(0))) : null;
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
            case "toast":
                if (args.size() > 0 && toastSink != null) toastSink.onToast(mod.manifest.displayName(1), String.valueOf(args.get(0)));
                return 0.0;
            case "now":
                return (double) (System.currentTimeMillis() / 1000L);
            default:
                warn(mod, "unknown function '" + name + "'");
                return 0.0;
        }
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

    // ------------------------------------------------------------------ 内置模组

    static final class Builtin {
        final String id;
        final String manifest;
        final String script;

        Builtin(String id, String manifest, String script) {
            this.id = id;
            this.manifest = manifest;
            this.script = script;
        }

        static List<Builtin> all() {
            List<Builtin> l = new ArrayList<>();
            l.add(new Builtin("aurora_arena", AURORA_MANIFEST, AURORA_SCRIPT));
            l.add(new Builtin("neon_combo", COMBO_MANIFEST, COMBO_SCRIPT));
            return l;
        }
    }

    static final String AURORA_MANIFEST = ""
            + "id = aurora_arena\n"
            + "name = 极光竞技场\n"
            + "name_en = \"Aurora Arena\"\n"
            + "version = 1.0\n"
            + "author = \"Rime Team\"\n"
            + "description = \"用极光点亮场地：自定义天空底色、动态环境光与漂浮光环。所有数值都能在模组设置中调整。\"\n"
            + "description_en = \"Light up the arena with an aurora sky, dynamic glow and floating light rings. All values are tunable in the mod settings.\"\n"
            + "priority = 10\n"
            + "declare {\n"
            + "  settings.toggle#aurora_on {\n"
            + "    label = 启用极光\n"
            + "    label_en = \"Enable Aurora\"\n"
            + "    default = true\n"
            + "  }\n"
            + "  settings.slider#aurora_gain {\n"
            + "    label = 环境光强度\n"
            + "    label_en = \"Glow Strength\"\n"
            + "    min = 0.2\n"
            + "    max = 2.0\n"
            + "    step = 0.05\n"
            + "    default = 1.0\n"
            + "  }\n"
            + "  settings.slider#aurora_rings {\n"
            + "    label = 光环数量\n"
            + "    label_en = \"Ring Count\"\n"
            + "    min = 0\n"
            + "    max = 8\n"
            + "    step = 1\n"
            + "    default = 3\n"
            + "  }\n"
            + "  settings.choice#aurora_palette {\n"
            + "    label = 配色\n"
            + "    label_en = \"Palette\"\n"
            + "    options = [\"极光青\", \"暮光紫\"]\n"
            + "    options_en = [\"Aurora Teal\", \"Twilight Violet\"]\n"
            + "    default = 0\n"
            + "  }\n"
            + "}\n";

    static final String AURORA_SCRIPT = ""
            + "# 极光竞技场：极光天空 + 动态光环 + 环境光强度\n"
            + "on scene() {\n"
            + "    if (!setting(\"aurora_on\", 1)) { return; }\n"
            + "    t = tick * 0.6;\n"
            + "    if (setting(\"aurora_palette\", \"\") == \"暮光紫\") {\n"
            + "        scene.bgTopR = 0.05; scene.bgTopG = 0.01; scene.bgTopB = 0.12;\n"
            + "        scene.bgBottomR = 0.16; scene.bgBottomG = 0.04; scene.bgBottomB = 0.24;\n"
            + "    } else {\n"
            + "        scene.bgTopR = 0.006 + sin(t * 0.3) * 0.002; scene.bgTopG = 0.04; scene.bgTopB = 0.08;\n"
            + "        scene.bgBottomR = 0.02; scene.bgBottomG = 0.14 + sin(t * 0.5) * 0.02; scene.bgBottomB = 0.16;\n"
            + "    }\n"
            + "    scene.glow = setting(\"aurora_gain\", 1.0);\n"
            + "    scene.vignette = 0.75;\n"
            + "    n = round(setting(\"aurora_rings\", 3));\n"
            + "    i = 0;\n"
            + "    while (i < n) {\n"
            + "        a = t + i * 6.283185 / max(n, 1);\n"
            + "        r = 4.0 + sin(t * 0.7 + i) * 0.4;\n"
            + "        x = cos(a) * r;\n"
            + "        z = -5.2 + sin(a) * r * 0.6;\n"
            + "        y = 2.4 + sin(t + i * 1.7) * 0.6;\n"
            + "        scene.addSurface(1, x, y, z, 0.14, 0.14, 0.14, 0.2, 0.9, 0.8, 1.6, 0.2, 0.0, 1.0, 0.0);\n"
            + "        i += 1;\n"
            + "    }\n"
            + "}\n";

    static final String COMBO_MANIFEST = ""
            + "id = neon_combo\n"
            + "name = 连击霓虹\n"
            + "name_en = \"Neon Combo\"\n"
            + "version = 1.0\n"
            + "author = \"Rime Team\"\n"
            + "description = \"连续击碎砖块累计连击，得分随倍率上升；可自定义每层倍率、上限与提示文字。\"\n"
            + "description_en = \"Chain brick breaks for a rising score multiplier. Tune the per-hit step, cap and HUD text.\"\n"
            + "priority = 20\n"
            + "declare {\n"
            + "  settings.toggle#combo_on {\n"
            + "    label = 启用连击\n"
            + "    label_en = \"Enable Combo\"\n"
            + "    default = true\n"
            + "  }\n"
            + "  settings.slider#combo_step {\n"
            + "    label = 每层倍率\n"
            + "    label_en = \"Multiplier per hit\"\n"
            + "    min = 0.1\n"
            + "    max = 1.0\n"
            + "    step = 0.05\n"
            + "    default = 0.5\n"
            + "  }\n"
            + "  settings.slider#combo_cap {\n"
            + "    label = 倍率上限\n"
            + "    label_en = \"Multiplier cap\"\n"
            + "    min = 1\n"
            + "    max = 8\n"
            + "    step = 1\n"
            + "    default = 4\n"
            + "  }\n"
            + "  settings.toggle#combo_text {\n"
            + "    label = 显示连击提示\n"
            + "    label_en = \"Show combo text\"\n"
            + "    default = true\n"
            + "  }\n"
            + "}\n";

    static final String COMBO_SCRIPT = ""
            + "on level_ready(lv) { combo = 0; }\n"
            + "on brick_broken(col, row) {\n"
            + "    if (!setting(\"combo_on\", 1)) { return; }\n"
            + "    combo = combo + 1;\n"
            + "}\n"
            + "on brick_hit(col, row) {\n"
            + "    if (!setting(\"combo_on\", 1)) { return 1; }\n"
            + "    m = 1 + min(combo * setting(\"combo_step\", 0.5), setting(\"combo_cap\", 4) - 1);\n"
            + "    return round(m);\n"
            + "}\n"
            + "on hud() {\n"
            + "    if (!setting(\"combo_text\", 1) || combo < 2) { return; }\n"
            + "    act.\"text\" = \"SCORE \" + game.score + \"   COMBO x\" + combo;\n"
            + "}\n";
}
