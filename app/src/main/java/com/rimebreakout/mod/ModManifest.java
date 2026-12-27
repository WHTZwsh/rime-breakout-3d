package com.rimebreakout.mod;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 模组清单 mod.txt（KV 文本格式）解析器。
 *
 * 顶层字段：id / name / name_en / version / author / description / description_en / priority
 * 两个块：
 *   declare { ... }  静态挂载点：hud--文本、status--文本、settings.toggle#key { ... }、scene.xxx
 *   hooks   { ... }  默认属性（可选）
 *
 * 键可以带引号也可以不带；注释用 # 或 //；字符串用双引号；支持数字/布尔/数组/嵌套块。
 */
public final class ModManifest {
    public static final int FORMAT = 1;

    public String id = "";
    public String name = "";
    public String nameEn = "";
    public String version = "";
    public String author = "";
    public String description = "";
    public String descriptionEn = "";
    public int priority = 0;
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
        if (m.id.isEmpty()) throw new ParseError("missing mod id");
        if (!m.id.matches("[a-z0-9_]+") || m.id.length() > 32) throw new ParseError("invalid mod id '" + m.id + "' (use a-z, 0-9, _)");
        if (m.name.isEmpty()) m.name = m.id;
        if (m.nameEn.isEmpty()) m.nameEn = m.name;
        Object d = root.get("declare");
        if (d instanceof Map) addDecls((Map<?, ?>) d, m.declarations);
        Object h = root.get("hooks");
        if (h instanceof Map) addHooks((Map<?, ?>) h, m.hooks);
        return m;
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

        private Object value() throws ParseError {
            if (i >= s.length()) throw err("missing value");
            char c = s.charAt(i);
            if (c == '{') return block();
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
