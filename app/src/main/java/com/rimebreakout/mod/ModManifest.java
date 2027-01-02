package com.rimebreakout.mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 模组清单解析器：支持 mod.txt（KV）与 mod.json（JSON）两种格式。
 *
 * 顶层字段：id / name / name_en / version / author / description / description_en / priority
 * v2 元数据：api_version / engine_version / game_version / requires / conflicts / load_after /
 *           category / tags / assets
 * 两个块：
 *   declare { ... }  静态挂载点：hud--文本、status--文本、settings.toggle#key { ... }、scene.xxx
 *   hooks   { ... }  默认属性（可选）
 *
 * KV 键可以带引号也可以不带；注释用 # 或 //；字符串用双引号；支持数字/布尔/数组/嵌套块。
 */
public final class ModManifest {
    public static final int FORMAT = 2;
    public static final int API_VERSION = 3;
    public static final String CURRENT_ENGINE = "1.1.0";
    public static final String CURRENT_GAME = "6.7";
    private static final String[] PERMISSIONS = {"events", "scene", "physics", "state", "settings", "hud", "store"};

    public String id = "";
    public String name = "";
    public String nameEn = "";
    public String version = "";
    public String author = "";
    public String description = "";
    public String descriptionEn = "";
    public int priority = 0;
    public int apiVersion = 1;
    public String engineVersion = "";
    public String gameVersion = "";
    public String category = "";
    public String homepage = "";
    public String license = "";
    public final List<String> permissions = new ArrayList<>();
    public final List<String> requires = new ArrayList<>();
    public final List<String> conflicts = new ArrayList<>();
    public final List<String> loadAfter = new ArrayList<>();
    public final List<String> tags = new ArrayList<>();
    public final List<String> assets = new ArrayList<>();
    public final List<Decl> declarations = new ArrayList<>();
    public final List<Decl> hooks = new ArrayList<>();

    public static final class Decl {
        public String hook;
        public String name;
        public String body;
        public final Map<String, Object> nodes = new LinkedHashMap<>();
    }

    public static final class ParseError extends Exception {
        public ParseError(String msg) {
            super(msg);
        }
    }

    public String displayName(int lang) {
        if (lang == 1) return nameEn.isEmpty() ? name : nameEn;
        return name.isEmpty() ? id : name;
    }

    public String displayDescription(int lang) {
        if (lang == 1) return descriptionEn.isEmpty() ? description : descriptionEn;
        return description;
    }

    public String summary(int lang) {
        return displayName(lang) + " v" + version + (author.isEmpty() ? "" : " · " + author);
    }

    public static ModManifest parse(String text) throws ParseError {
        if (text == null || text.trim().isEmpty()) throw new ParseError("empty manifest");
        String trimmed = text.trim();
        if (trimmed.startsWith("{")) return parseJson(trimmed);
        Map<String, Object> root = new Kv(text).parseRoot();
        ModManifest m = new ModManifest();
        m.id = str(root.get("id"), "");
        m.name = str(root.get("name"), "");
        m.nameEn = str(root.get("name_en"), "");
        m.version = str(root.get("version"), "0");
        m.author = str(root.get("author"), "");
        m.description = str(root.get("description"), "");
        m.descriptionEn = str(root.get("description_en"), "");
        m.priority = (int) num(root.get("priority"), 0);
        m.apiVersion = (int) num(root.get("api_version"), 1);
        m.engineVersion = str(root.get("engine_version"), "");
        m.gameVersion = str(root.get("game_version"), "");
        m.category = str(root.get("category"), "");
        m.homepage = str(root.get("homepage"), "");
        m.license = str(root.get("license"), "");
        m.permissions.addAll(strList(root.get("permissions")));
        m.requires.addAll(strList(root.get("requires")));
        m.conflicts.addAll(strList(root.get("conflicts")));
        m.loadAfter.addAll(strList(root.get("load_after")));
        m.tags.addAll(strList(root.get("tags")));
        m.assets.addAll(strList(root.get("assets")));
        validate(m);
        Object d = root.get("declare");
        if (d instanceof Map) addDecls((Map<?, ?>) d, m.declarations);
        Object h = root.get("hooks");
        if (h instanceof Map) addHooks((Map<?, ?>) h, m.hooks);
        return m;
    }

    public static ModManifest parseJson(String text) throws ParseError {
        Map<String, Object> root = MiniJson.obj(text);
        if (root == null) throw new ParseError("invalid JSON manifest");
        ModManifest m = new ModManifest();
        m.id = str(root.get("id"), "");
        m.name = str(root.get("name"), m.id);
        m.nameEn = str(root.get("name_en"), m.name);
        m.version = str(root.get("version"), "0");
        m.author = str(root.get("author"), "");
        m.description = str(root.get("description"), "");
        m.descriptionEn = str(root.get("description_en"), "");
        m.priority = (int) num(root.get("priority"), 0);
        m.apiVersion = (int) num(first(root, "api_version", "apiVersion"), 1);
        m.engineVersion = str(first(root, "engine_version", "engineVersion"), "");
        m.gameVersion = str(first(root, "game_version", "gameVersion"), "");
        m.category = str(root.get("category"), "");
        m.homepage = str(root.get("homepage"), "");
        m.license = str(root.get("license"), "");
        m.permissions.addAll(strList(root.get("permissions")));
        m.requires.addAll(strList(first(root, "requires", "dependencies")));
        m.conflicts.addAll(strList(root.get("conflicts")));
        m.loadAfter.addAll(strList(first(root, "load_after", "loadAfter")));
        m.tags.addAll(strList(root.get("tags")));
        m.assets.addAll(strList(root.get("assets")));
        validate(m);
        Object d = first(root, "declare", "declarations");
        if (d instanceof Map) addDecls((Map<?, ?>) d, m.declarations);
        Object h = root.get("hooks");
        if (h instanceof Map) addHooks((Map<?, ?>) h, m.hooks);
        return m;
    }

    private static Object first(Map<String, Object> m, String a, String b) {
        Object v = m.get(a);
        return v != null ? v : m.get(b);
    }

    private static void validate(ModManifest m) throws ParseError {
        if (m.id.isEmpty()) throw new ParseError("missing mod id");
        if (!m.id.matches("[a-z0-9_]+") || m.id.length() > 32) throw new ParseError("invalid mod id '" + m.id + "' (use a-z, 0-9, _)");
        if (m.name.isEmpty()) m.name = m.id;
        if (m.nameEn.isEmpty()) m.nameEn = m.name;
        if (m.apiVersion < 1 || m.apiVersion > API_VERSION) {
            throw new ParseError("unsupported api_version " + m.apiVersion + " (supported 1.." + API_VERSION + ")");
        }
        for (String perm : m.permissions) {
            boolean ok = false;
            for (String allowed : PERMISSIONS) if (allowed.equals(perm)) { ok = true; break; }
            if (!ok) throw new ParseError("unknown permission '" + perm + "'");
        }
        if (!m.homepage.isEmpty() && !(m.homepage.startsWith("https://") || m.homepage.startsWith("http://"))) {
            throw new ParseError("invalid homepage URL");
        }
        for (String s : m.requires) if (!s.matches("[a-z0-9_]+")) throw new ParseError("invalid dependency '" + s + "'");
        for (String s : m.conflicts) if (!s.matches("[a-z0-9_]+")) throw new ParseError("invalid conflict '" + s + "'");
        if (m.conflicts.contains(m.id)) throw new ParseError("mod cannot conflict with itself");
    }

    /** 语义版本比较；非数字段落按字典序处理。 */
    public static int compareVersion(String a, String b) {
        String[] x = String.valueOf(a == null ? "" : a).replaceAll("[^0-9A-Za-z.]+", "").split("\\.");
        String[] y = String.valueOf(b == null ? "" : b).replaceAll("[^0-9A-Za-z.]+", "").split("\\.");
        int n = Math.max(x.length, y.length);
        for (int i = 0; i < n; i++) {
            String p = i < x.length ? x[i] : "0";
            String q = i < y.length ? y[i] : "0";
            try {
                int ip = Integer.parseInt(p);
                int iq = Integer.parseInt(q);
                if (ip != iq) return ip < iq ? -1 : 1;
            } catch (NumberFormatException e) {
                int c = p.compareToIgnoreCase(q);
                if (c != 0) return c < 0 ? -1 : 1;
            }
        }
        return 0;
    }

    /** 检查实际版本是否满足约束（>= / > / <= / < / = / ^，缺省为 >=）。 */
    public static boolean satisfies(String actual, String constraint) {
        if (constraint == null || constraint.trim().isEmpty()) return true;
        String c = constraint.trim().toLowerCase(Locale.US);
        String op = ">=";
        if (c.startsWith(">=")) op = ">=";
        else if (c.startsWith("<=")) op = "<=";
        else if (c.startsWith("!=")) op = "!=";
        else if (c.startsWith("==")) op = "=";
        else if (c.startsWith("^")) op = "^";
        else if (c.startsWith(">")) op = ">";
        else if (c.startsWith("<")) op = "<";
        else if (c.startsWith("=")) op = "=";
        String target = c.replaceFirst("^(>=|<=|!=|==|\\^|>|<|=)", "").trim();
        int cmp = compareVersion(actual, target);
        switch (op) {
            case ">=": return cmp >= 0;
            case ">": return cmp > 0;
            case "<=": return cmp <= 0;
            case "<": return cmp < 0;
            case "!=": return cmp != 0;
            case "^": return cmp >= 0 && compareVersion(actual.split("\\.")[0], target.split("\\.")[0]) == 0;
            default: return cmp == 0;
        }
    }

    private static List<String> strList(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List) {
            for (Object v : (List<?>) o) {
                if (v == null) continue;
                String s = String.valueOf(v).trim();
                if (!s.isEmpty() && !out.contains(s)) out.add(s);
            }
        } else if (o != null) {
            String s = String.valueOf(o).trim();
            if (!s.isEmpty()) {
                for (String part : s.split("[,;]")) {
                    String t = part.trim();
                    if (!t.isEmpty() && !out.contains(t)) out.add(t);
                }
            }
        }
        return out;
    }

    private static void addHooks(Map<?, ?> src, List<Decl> out) {
        for (Map.Entry<?, ?> e : src.entrySet()) {
            if (!(e.getValue() instanceof Map)) continue;
            Decl c = new Decl();
            c.hook = String.valueOf(e.getKey());
            @SuppressWarnings("unchecked")
            Map<String, Object> nodes = (Map<String, Object>) e.getValue();
            c.nodes.putAll(nodes);
            out.add(c);
        }
    }

    private static void addDecls(Map<?, ?> src, List<Decl> out) {
        for (Map.Entry<?, ?> e : src.entrySet()) {
            if (!(e.getValue() instanceof Map)) continue;
            Decl c = new Decl();
            String key = String.valueOf(e.getKey());
            String hook = key;
            String body = null;
            int dash = hook.indexOf("--");
            if (dash >= 0) {
                body = hook.substring(dash + 2);
                hook = hook.substring(0, dash);
            }
            int hash = hook.indexOf('#');
            if (hash >= 0) {
                c.name = hook.substring(hash + 1);
                hook = hook.substring(0, hash);
            }
            c.hook = hook;
            c.body = body == null || body.isEmpty() ? null : body;
            @SuppressWarnings("unchecked")
            Map<String, Object> nodes = (Map<String, Object>) e.getValue();
            c.nodes.putAll(nodes);
            out.add(c);
        }
    }

    static String str(Object o, String def) {
        return o == null ? def : String.valueOf(o);
    }

    static double num(Object o, double def) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o instanceof CharSequence) {
            try {
                return Double.parseDouble(o.toString());
            } catch (Exception e) {
                return def;
            }
        }
        return def;
    }

    static final class Kv {
        private final String s;
        private int i;

        Kv(String s) {
            this.s = s;
        }

        private ParseError err(String m) {
            int line = 1;
            for (int k = 0; k < i && k < s.length(); k++) if (s.charAt(k) == '\n') line++;
            return new ParseError("line " + line + ": " + m);
        }

        private void ws() {
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                    i++;
                } else if (c == '#') {
                    while (i < s.length() && s.charAt(i) != '\n') i++;
                } else if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '/') {
                    while (i < s.length() && s.charAt(i) != '\n') i++;
                } else {
                    break;
                }
            }
        }

        private String key() throws ParseError {
            if (i >= s.length()) throw err("expected key");
            if (s.charAt(i) == '"') {
                i++;
                StringBuilder sb = new StringBuilder();
                while (i < s.length() && s.charAt(i) != '"') {
                    char c = s.charAt(i++);
                    if (c == '\\' && i < s.length()) {
                        char e = s.charAt(i++);
                        if (e == 'n') sb.append('\n');
                        else if (e == 't') sb.append('\t');
                        else sb.append(e);
                    } else sb.append(c);
                }
                if (i >= s.length()) throw err("unterminated key");
                i++;
                return sb.toString();
            }
            int start = i;
            StringBuilder sb = new StringBuilder();
            while (i < s.length()) {
                char c = s.charAt(i);
                if (c != ' ' && c != '\t' && c != '\r' && c != '\n' && c != '=' && c != ',' && c != '{' && c != '}') {
                    sb.append(c);
                    i++;
                } else {
                    break;
                }
            }
            if (i == start) throw err("expected key");
            return sb.toString();
        }

        Map<String, Object> parseRoot() throws ParseError {
            Map<String, Object> out = new LinkedHashMap<>();
            while (true) {
                ws();
                if (i >= s.length()) return out;
                char c = s.charAt(i);
                if (c == '{' || c == '}' || c == ',') {
                    i++;
                    continue;
                }
                String k = key();
                ws();
                if (i < s.length() && s.charAt(i) == '{' && (k.equals("declare") || k.equals("hooks"))) {
                    out.put(k, block());
                    continue;
                }
                if (i >= s.length() || s.charAt(i) != '=') throw err("expected '=' after '" + k + "'");
                i++;
                ws();
                out.put(k, value());
            }
        }

        Map<String, Object> block() throws ParseError {
            if (i >= s.length() || s.charAt(i) != '{') throw err("expected '{'");
            i++;
            Map<String, Object> out = new LinkedHashMap<>();
            while (true) {
                ws();
                if (i >= s.length()) throw err("unterminated block");
                char c = s.charAt(i);
                if (c == '}') {
                    i++;
                    return out;
                }
                if (c == ',') {
                    i++;
                    continue;
                }
                String k = key();
                ws();
                if (i >= s.length()) throw err("unterminated block");
                char n = s.charAt(i);
                if (n == ',') {
                    i++;
                    continue;
                }
                if (n == '=') {
                    i++;
                    ws();
                    out.put(k, value());
                } else if (n == '{') {
                    out.put(k, block());
                } else if (n == '.') {
                    i++;
                    ws();
                    if (i >= s.length() || s.charAt(i) != '{') throw err("expected '{' after '" + k + ".'");
                    i++;
                    out.put(k, props());
                } else {
                    throw err("expected '{' or '=' after '" + k + "' in block");
                }
            }
        }

        private Map<String, Object> props() throws ParseError {
            Map<String, Object> out = new LinkedHashMap<>();
            while (true) {
                ws();
                if (i >= s.length()) throw err("unterminated block");
                char c = s.charAt(i);
                if (c == '}') {
                    i++;
                    return out;
                }
                if (c == ',') {
                    i++;
                    continue;
                }
                String k = key();
                ws();
                if (i >= s.length()) throw err("unterminated block");
                if (s.charAt(i) == '=') {
                    i++;
                    ws();
                    out.put(k, value());
                } else if (s.charAt(i) == '{') {
                    out.put(k, block());
                } else {
                    throw err("expected '=' after '" + k + "'");
                }
            }
        }

        /** 兼容 requires = { a, b } 这类逗号分隔的裸值集合；成功时推进游标并返回列表。 */
        private List<Object> tryBareList(int start) {
            int p = start + 1;
            List<Object> out = new ArrayList<>();
            while (p < s.length()) {
                while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++;
                if (p >= s.length()) return null;
                char c = s.charAt(p);
                if (c == '}') {
                    i = p + 1;
                    return out;
                }
                if (c == ',' || c == '=' || c == '{' || c == ':' || c == '.') return null;
                if (c == '"') {
                    try {
                        p++;
                        StringBuilder sb = new StringBuilder();
                        boolean closed = false;
                        while (p < s.length()) {
                            char d = s.charAt(p++);
                            if (d == '"') { closed = true; break; }
                            if (d == '\\' && p < s.length()) sb.append(s.charAt(p++));
                            else sb.append(d);
                        }
                        if (!closed) return null;
                        out.add(sb.toString());
                    } catch (Exception e) {
                        return null;
                    }
                } else {
                    int st = p;
                    while (p < s.length() && " \t\r\n,}".indexOf(s.charAt(p)) < 0) p++;
                    String w = s.substring(st, p);
                    while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++;
                    if (p >= s.length()) return null;
                    char stop = s.charAt(p);
                    if (stop != ',' && stop != '}') return null;
                    out.add(w);
                }
                while (p < s.length() && Character.isWhitespace(s.charAt(p))) p++;
                if (p >= s.length()) return null;
                char sep = s.charAt(p++);
                if (sep == '}') { i = p; return out; }
                if (sep != ',') return null;
            }
            return null;
        }

        private Object value() throws ParseError {
            if (i >= s.length()) throw err("missing value");
            char c = s.charAt(i);
            if (c == '{') {
                List<Object> bare = tryBareList(i);
                if (bare != null) return bare;
                return block();
            }
            if (c == '[') return array();
            if (c == '"') return string();
            int start = i;
            while (i < s.length()) {
                char d = s.charAt(i);
                if (d == ' ' || d == '\t' || d == '\r' || d == '\n' || d == ',' || d == '}' || d == ']') break;
                i++;
            }
            String w = s.substring(start, i);
            if (w.isEmpty()) throw err("missing value");
            if (w.equals("true")) return Boolean.TRUE;
            if (w.equals("false")) return Boolean.FALSE;
            if (w.equals("null")) return null;
            try {
                return Double.parseDouble(w);
            } catch (NumberFormatException e) {
                return w;
            }
        }

        private String string() throws ParseError {
            i++;
            StringBuilder sb = new StringBuilder();
            while (i < s.length() && s.charAt(i) != '"') {
                char c = s.charAt(i++);
                if (c == '\\' && i < s.length()) {
                    char e = s.charAt(i++);
                    if (e == 'n') sb.append('\n');
                    else if (e == 't') sb.append('\t');
                    else sb.append(e);
                } else sb.append(c);
            }
            if (i >= s.length()) throw err("unterminated string");
            i++;
            return sb.toString();
        }

        private List<Object> array() throws ParseError {
            i++;
            List<Object> out = new ArrayList<>();
            while (true) {
                ws();
                if (i >= s.length()) throw err("unterminated array");
                char c = s.charAt(i);
                if (c == ']') {
                    i++;
                    return out;
                }
                if (c == ',') {
                    i++;
                    continue;
                }
                out.add(value());
            }
        }
    }
}
