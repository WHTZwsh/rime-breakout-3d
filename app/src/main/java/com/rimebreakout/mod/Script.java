package com.rimebreakout.mod;

import com.rimebreakout.GameCore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Script {
    public interface Host {
        Object call(String name, List<Object> args) throws ModException;
    }

    public static final class ModException extends Exception {
        public ModException(String m) {
            super(m);
        }
    }

    public static final class Act {
        public String type;
        public String body;
        final Map<String, Object> props = new LinkedHashMap<>();

        Act(String type, String body) {
            this.type = type;
            this.body = body;
        }

        public Object get(String k) {
            return props.get(k);
        }

        public void put(String k, Object v) {
            props.put(k, v);
            Script owner = ownerScript;
            if (owner != null) owner.putRequest(k, v);
        }

        void silentPut(String k, Object v) {
            props.put(k, v);
        }

        Script ownerScript;
        Act on(Script s) {
            this.ownerScript = s;
            return this;
        }
    }

    private static final class Tok {
        final String t;
        final String text;
        final double num;
        final int line;

        Tok(String t, String text, double num, int line) {
            this.t = t;
            this.text = text;
            this.num = num;
            this.line = line;
        }
    }

    private static final class Ex {
        final String k;
        final Ex a;
        final Ex b;
        final Object v;
        String op;

        Ex(String k, Ex a, Ex b, Object v) {
            this.k = k;
            this.a = a;
            this.b = b;
            this.v = v;
        }

        /** 二元运算节点：a=左式，op=运算符，v=右式 */
        static Ex bin(Ex a, String op, Ex b) {
            Ex e = new Ex("bin", a, null, b);
            e.op = op;
            return e;
        }
    }

    static final class BreakEx extends RuntimeException {
    }

    static final class ContinueEx extends RuntimeException {
    }

    static final class ReturnEx extends RuntimeException {
        final Object v;

        ReturnEx(Object v) {
            this.v = v;
        }
    }

    private static final Object KEEP = new Object();

    private final class P {
        final List<Tok> t;
        int pos;

        P(List<Tok> t) {
            this.t = t;
        }

        boolean eof() {
            return pos >= t.size();
        }

        Tok pe() {
            return t.get(pos);
        }

        boolean is(String x) {
            return pos < t.size() && t.get(pos).text.equals(x) && (t.get(pos).t.equals("op") || t.get(pos).t.equals("id"));
        }

        Tok next() throws ModException {
            if (eof()) throw new ModException("unexpected end of script");
            return t.get(pos++);
        }

        List<Object[]> block() throws ModException {
            return Script.this.block(this, false);
        }

        void expect(String x) throws ModException {
            Tok k = next();
            if (!k.t.equals("op") || !k.text.equals(x)) throw err(k.line, "expected '" + x + "' but got '" + k.text + "'");
        }
    }

    private static ModException err(int line, String msg) {
        return new ModException("line " + line + ": " + msg);
    }

    static Object add(Object a, Object b) {
        if (a instanceof String || b instanceof String) return asStr(a) + asStr(b);
        return asNum(a) + asNum(b);
    }

    static double asNum(Object o) {
        if (o instanceof Number) return ((Number) o).doubleValue();
        if (o instanceof Boolean) return ((Boolean) o) ? 1.0 : 0.0;
        if (o instanceof CharSequence) {
            try {
                return Double.parseDouble(o.toString());
            } catch (Exception e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    static String asStr(Object o) {
        if (o == null) return "";
        if (o instanceof Double) {
            double d = (Double) o;
            if (d == Math.rint(d) && Math.abs(d) < 1e15) return Long.toString((long) d);
            return String.valueOf(d);
        }
        return String.valueOf(o);
    }

    private static Object not(Object o) {
        return truthy(o) ? (Object) 0.0 : (Object) 1.0;
    }

    static boolean truthy(Object o) {
        if (o == null) return false;
        if (o instanceof Boolean) return ((Boolean) o).booleanValue();
        if (o instanceof Number) return ((Number) o).doubleValue() != 0.0;
        if (o instanceof CharSequence) return ((CharSequence) o).length() > 0;
        return true;
    }

    public static final class GameRef {
        public final GameCore g;
        public final Scene s;

        GameRef(GameCore g) {
            this(g, null);
        }

        GameRef(GameCore g, Scene s) {
            this.g = g;
            this.s = s;
        }
    }

    public static final class SceneRef {
        public final Scene s;
        double tick;

        SceneRef(Scene s) {
            this.s = s;
        }
    }

    void setTick(double t) {
        tick = t;
    }

    public static final class ModRef {
        final Host h;

        ModRef(Host h) {
            this.h = h;
        }
    }

    public static final class Target {
        final Object base;
        final String field;

        Target(Object base, String field) {
            this.base = base;
            this.field = field;
        }
    }

    private final Host host;
    private final int maxSteps;
    private final Map<String, List<Object[]>> code = new HashMap<>();
    private final Map<String, Integer> codeArity = new HashMap<>();
    private final Map<String, List<String>> fnParams = new HashMap<>();
    private final Map<String, List<String>> hookParams = new HashMap<>();
    private final Map<String, Map<String, Act>> actions = new HashMap<>();
    private final Map<String, List<String>> actionNames = new HashMap<>();
    private final Map<String, Object> vars = new HashMap<>();
    private final Map<String, Object> globals = new HashMap<>();
    private final Map<String, Object> values = new LinkedHashMap<>();
    private double tick;
    private String textOut;
    private Map<String, Object> settings = new HashMap<>();
    private final Map<String, Act> actMap = new LinkedHashMap<>();
    private final Map<String, Act> hookActs = new LinkedHashMap<>();
    private final Map<Act, List<Object[]>> actBodies = new HashMap<>();
    private final Map<String, List<String>> hookList = new HashMap<>();
    private List<Act> actList = new ArrayList<>();
        private Act curAct;
    private GameCore game;
    private Scene scene;
    private String curHook = "";
    private int curArgc;
    private double[] args = new double[0];
    private int steps;
    private int depth;
    private Object last;
    private final Object[] req = new Object[8];
    String error;

    Script(Host host, int maxSteps) {
        this.host = host;
        this.maxSteps = maxSteps;
    }

    void setGame(GameCore g) {
        this.game = g;
    }

    void setScene(Scene s) {
        this.scene = s;
    }

    void setSettingsInput(Map<String, Object> v) {
        this.settings = v;
    }

    List<String> compile(String source) {
        List<String> errors = new ArrayList<>();
        try {
            P p = new P(lex(source));
            while (!p.eof()) {
                if (p.is(";")) {
                    p.pos++;
                    continue;
                }
                Tok k = p.next();
                if (!k.t.equals("id") || !(k.text.equals("on") || k.text.equals("fn"))) throw err(k.line, "unexpected '" + k.text + "', expected 'on' or 'fn'");
                Tok nt = p.next();
                if (!nt.t.equals("id")) throw err(nt.line, "expected a name after " + k.text);
                List<String> params = new ArrayList<>();
                if (p.is("(")) {
                    p.pos++;
                    while (!p.is(")")) {
                        Tok q = p.next();
                        if (q.t.equals("id")) params.add(q.text);
                        else if (!(q.t.equals("op") && q.text.equals(","))) throw err(q.line, "bad parameter list");
                    }
                    p.pos++;
                }
                List<Tok> body = takeBlock(p, nt.line);
                List<Object[]> ops;
                try {
                    ops = new P(body).block();
                } catch (ModException me) {
                    errors.add(nt.text + ": " + me.getMessage());
                    continue;
                }
                if (k.text.equals("fn")) {
                    if (fnParams.containsKey(nt.text)) throw err(k.line, "duplicate function " + nt.text);
                    fnParams.put(nt.text, params);
                    code.put("fn:" + nt.text + ":" + params.size(), ops);
                    codeArity.put("fn:" + nt.text + ":" + params.size(), params.size());
                } else {
                    int argc = params.isEmpty() ? 0 : params.size();
                    if (argc > 3) throw err(k.line, "hook " + nt.text + " takes at most 3 arguments");
                    String key = "on:" + nt.text;
                    if (code.containsKey(key)) throw err(k.line, "duplicate hook " + nt.text);
                    code.put(key, ops);
                    codeArity.put(key, argc);
                    hookParams.put(nt.text, params);
                    List<String> names = new ArrayList<>();
                    for (Object[] op : ops) collectActions(op, "", names, nt.text);
                    if (!names.isEmpty()) {
                        hookList.put(nt.text, names);
                        actions.put(nt.text, new LinkedHashMap<String, Act>());
                    }
                }
            }
        } catch (ModException me) {
            errors.add(me.getMessage());
        }
        return errors;
    }

    @SuppressWarnings("unchecked")
    private void collectActions(Object[] op, String prefix, List<String> out, String hook) {
        String k = (String) op[0];
        if (k.equals("action")) {
            String name = prefix + op[1];
            out.add(name);
            Act act = hookShell(hook, name);
            if (act != null && actBodies.get(act) == null) {
                @SuppressWarnings("unchecked")
                List<Object[]> body = (List<Object[]>) op[2];
                actBodies.put(act, body);
            }
            for (Object[] sub : (List<Object[]>) op[2]) collectActions(sub, name + "/", out, hook);
        } else if (k.equals("if")) {
            for (Object[] sub : (List<Object[]>) op[2]) collectActions(sub, prefix, out, hook);
            if (op[3] != null) for (Object[] sub : (List<Object[]>) op[3]) collectActions(sub, prefix, out, hook);
        } else if (k.equals("block")) {
            for (Object[] sub : (List<Object[]>) op[1]) collectActions(sub, prefix, out, hook);
        }
    }

    private Act hookShell(String hook, String name) {
        Map<String, Act> m = actions.get(hook);
        if (m == null) {
            m = new LinkedHashMap<>();
            actions.put(hook, m);
        }
        Act a = m.get(name);
        if (a == null) {
            a = new Act("text", null).on(this);
            m.put(name, a);
        }
        return a;
    }

    private List<Tok> takeBlock(P p, int line) throws ModException {
        if (!p.is("{")) throw err(line, "expected '{'");
        p.pos++;
        List<Tok> body = new ArrayList<>();
        int level = 1;
        while (!p.eof()) {
            Tok q = p.next();
            if (q.t.equals("op") && q.text.equals("{")) level++;
            if (q.t.equals("op") && q.text.equals("}")) {
                level--;
                if (level == 0) return body;
            }
            body.add(q);
        }
        throw err(line, "unclosed block");
    }

    private List<Tok> lex(String src) throws ModException {
        List<Tok> out = new ArrayList<>();
        int i = 0;
        int n = src.length();
        int line = 1;
        while (i < n) {
            char c = src.charAt(i);
            if (c == '\n') {
                line++;
                i++;
                continue;
            }
            if (c == ' ' || c == '\t' || c == '\r') {
                i++;
                continue;
            }
            if (c == '#') {
                int j = src.indexOf('\n', i);
                i = j < 0 ? n : j;
                continue;
            }
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '/') {
                int j = src.indexOf('\n', i);
                i = j < 0 ? n : j;
                continue;
            }
            if (c == '/' && i + 1 < n && src.charAt(i + 1) == '*') {
                int j = src.indexOf("*/", i + 2);
                int end = j < 0 ? n : j + 2;
                for (int k = i; k < end; k++) if (src.charAt(k) == '\n') line++;
                i = end;
                continue;
            }
            if (c == '"' || c == '\'') {
                char quote = c;
                int sl = line;
                StringBuilder sb = new StringBuilder();
                i++;
                boolean closed = false;
                while (i < n) {
                    char d = src.charAt(i);
                    if (d == '\\' && i + 1 < n) {
                        char e = src.charAt(i + 1);
                        if (e == 'n') sb.append('\n');
                        else if (e == 't') sb.append('\t');
                        else sb.append(e);
                        i += 2;
                        continue;
                    }
                    if (d == quote) {
                        closed = true;
                        i++;
                        break;
                    }
                    if (d == '\n') line++;
                    sb.append(d);
                    i++;
                }
                if (!closed) throw err(sl, "unterminated string");
                out.add(new Tok("str", sb.toString(), 0, sl));
                continue;
            }
            if (Character.isDigit(c)) {
                int j = i;
                while (j < n && (Character.isDigit(src.charAt(j)) || src.charAt(j) == '.')) j++;
                String tx = src.substring(i, j);
                try {
                    out.add(new Tok("num", tx, Double.parseDouble(tx), line));
                } catch (NumberFormatException e) {
                    throw err(line, "bad number " + tx);
                }
                i = j;
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                int j = i + 1;
                while (j < n && (Character.isLetterOrDigit(src.charAt(j)) || src.charAt(j) == '_')) j++;
                out.add(new Tok("id", src.substring(i, j), 0, line));
                i = j;
                continue;
            }
            String two = i + 1 < n ? src.substring(i, i + 2) : "";
            if (two.equals("==") || two.equals("!=") || two.equals("<=") || two.equals(">=") || two.equals("&&") || two.equals("||") || two.equals("+=") || two.equals("-=") || two.equals("*=") || two.equals("/=")) {
                out.add(new Tok("op", two, 0, line));
                i += 2;
                continue;
            }
            if ("+-*/%<>!(){}[]=,;:.".indexOf(c) >= 0) {
                out.add(new Tok("op", String.valueOf(c), 0, line));
                i++;
                continue;
            }
            throw err(line, "unexpected character '" + c + "'");
        }
        return out;
    }

    private List<Object[]> block(P p, boolean settingsMode) throws ModException {
        List<Object[]> ops = new ArrayList<>();
        while (!p.eof() && !p.is("}")) {
            if (p.is(";")) {
                p.pos++;
                continue;
            }
            ops.add(stmt(p, settingsMode));
            while (p.is(";")) p.pos++;
        }
        if (!p.eof()) p.expect("}");
        return ops;
    }

    private List<Object[]> inner(P p, boolean settingsMode) throws ModException {
        return block(p, settingsMode);
    }

    private Object[] stmt(P p, boolean settingsMode) throws ModException {
        while (p.is(";")) p.pos++;
        Tok k = p.pe();
        if (k.t.equals("id")) {
            String w = k.text;
            if (w.equals("let") || w.equals("local") || w.equals("set")) {
                p.pos++;
                Tok nm = p.next();
                if (nm.t.equals("str")) {
                    p.expect("=");
                    return new Object[]{"dot", null, nm.text, parseExpr(p), k.line};
                }
                if (!nm.t.equals("id")) throw err(nm.line, "expected a variable name");
                if (p.is(".") && p.pos + 3 < p.t.size() && p.t.get(p.pos + 1).t.equals("id") && p.t.get(p.pos + 2).text.equals("=")) {
                    p.pos += 2;
                    String field = p.next().text;
                    p.pos++;
                    return new Object[]{"dot", nm.text, field, parseExpr(p), k.line};
                }
                if (p.is("=")) {
                    p.pos++;
                    return new Object[]{w, nm.text, parseExpr(p), k.line};
                }
                if (p.is("+=") || p.is("-=") || p.is("*=") || p.is("/=")) {
                    String op = p.next().text.substring(0, 1);
                    return new Object[]{"aug", nm.text, op, parseExpr(p), k.line};
                }
                throw err(nm.line, "expected '=' after " + nm.text);
            }
            if (w.equals("if")) {
                p.pos++;
                Ex cond = parseExpr(p);
                p.expect("{");
                List<Object[]> a = inner(p, settingsMode);
                List<Object[]> b = null;
                if (p.is("else")) {
                    p.pos++;
                    if (p.is("if")) {
                        b = new ArrayList<>();
                        b.add(stmt(p, settingsMode));
                    } else {
                        p.expect("{");
                        b = inner(p, settingsMode);
                    }
                }
                return new Object[]{"if", cond, a, b, k.line};
            }
            if (w.equals("while")) {
                p.pos++;
                Ex cond = parseExpr(p);
                p.expect("{");
                return new Object[]{"while", cond, inner(p, settingsMode), k.line};
            }
            if (w.equals("return")) {
                p.pos++;
                if (p.eof() || p.is("}") || p.is(";")) return new Object[]{"return", null, k.line};
                return new Object[]{"return", parseExpr(p), k.line};
            }
            if (w.equals("break") || w.equals("continue")) {
                p.pos++;
                return new Object[]{w, k.line};
            }
            if (w.equals("action") && p.pos + 2 < p.t.size() && (p.t.get(p.pos + 1).t.equals("str") || p.t.get(p.pos + 1).t.equals("id")) && p.t.get(p.pos + 2).text.equals("{")) {
                p.pos++;
                String nm = p.next().text;
                p.expect("{");
                return new Object[]{"action", nm, inner(p, settingsMode), k.line};
            }
            if (w.equals("state") && p.pos + 4 < p.t.size() && p.t.get(p.pos + 1).text.equals(".") && p.t.get(p.pos + 2).text.equals("set") && p.t.get(p.pos + 3).text.equals("(")) {
                p.pos += 4;
                Ex keyEx = parseExpr(p);
                p.expect(",");
                Ex valEx = parseExpr(p);
                p.expect(")");
                return new Object[]{"stateset", keyEx, valEx, k.line};
            }
            if (p.pos + 1 < p.t.size() && p.t.get(p.pos + 1).text.equals("=")) {
                p.pos += 2;
                return new Object[]{"set", w, parseExpr(p), k.line};
            }
            if (p.pos + 3 < p.t.size() && p.t.get(p.pos + 1).t.equals("id") && p.t.get(p.pos + 2).t.equals("id") && p.t.get(p.pos + 3).text.equals("(")) {
                p.pos += 2;
                Ex prop = parseExpr(p);
                p.expect(")");
                return new Object[]{"bind", w, prop, p.pos > 0 && p.t.get(p.pos - 1).t.equals("id") && p.t.get(p.pos - 1).text.equals("binder"), k.line};
            }
        }
        if (p.is("{")) {
            p.pos++;
            return new Object[]{"block", inner(p, settingsMode), k.line};
        }
        Ex lhs = parseExpr(p);
        if (p.is("=")) {
            p.pos++;
            return new Object[]{"asgn", lhs, parseExpr(p), k.line};
        }
        if (p.is("+=") || p.is("-=") || p.is("*=") || p.is("/=")) {
            String op = p.next().text.substring(0, 1);
            return new Object[]{"aasgn", lhs, op, parseExpr(p), k.line};
        }
        return new Object[]{"expr", lhs, k.line};
    }

    private void assign(Ex lhs, Object v) throws ModException {
        if (lhs.k.equals("name")) {
            String n = (String) lhs.v;
            vars.put(n, v);
            return;
        }
        if (lhs.k.equals("member")) {
            Object base = eval(lhs.a);
            String field = String.valueOf(lhs.v);
            if (base instanceof Act) {
                Act a = (Act) base;
                if (field.equals("type")) a.type = asStr(v);
                else a.put(field, v);
                return;
            }
            if (base instanceof GameRef || base instanceof SceneRef || base instanceof ModRef || base instanceof Target) {
                if (base instanceof Target) ScriptApi.setProp(((Target) base).base, ((Target) base).field, ScriptApi.getProp(((Target) base).base, ((Target) base).field, game), game);
                ScriptApi.setProp(base, field, v, game);
                return;
            }
            if (base instanceof Map) {
                Map<String, Object> m = (Map<String, Object>) base;
                m.put(field, v);
                return;
            }
            if ("act".equals(asStr(lhs.a.k.equals("name") ? lhs.a.v : ""))) {
                if (curAct != null) {
                    if (field.equals("type")) curAct.type = asStr(v);
                    else curAct.put(field, v);
                }
                return;
            }
        }
        if (lhs.k.equals("idx")) {
            Object base = eval(lhs.a);
            Object key = eval(lhs.b);
            if (base instanceof SceneRef) {
                ScriptApi.sceneCall((SceneRef) base, "setSurface", new Object[]{key, v});
                return;
            }
        }
        throw new ModException("cannot assign to this expression");
    }

    private Object getLhs(Ex lhs) throws ModException {
        if (lhs.k.equals("name")) return vars.containsKey(lhs.v) ? vars.get(lhs.v) : 0.0;
        return eval(lhs);
    }

    private Ex parseExpr(P p) throws ModException {
        return or(p);
    }

    private Ex or(P p) throws ModException {
        Ex l = and(p);
        while (p.is("||")) {
            p.pos++;
            l = new Ex("or", l, null, and(p));
        }
        return l;
    }

    private Ex and(P p) throws ModException {
        Ex l = cmp(p);
        while (p.is("&&")) {
            p.pos++;
            l = new Ex("and", l, null, cmp(p));
        }
        return l;
    }

    private Ex cmp(P p) throws ModException {
        Ex l = add(p);
        while (p.is("==") || p.is("!=") || p.is("<") || p.is(">") || p.is("<=") || p.is(">=")) {
            String op = p.next().text;
            l = Ex.bin(l, op, add(p));
        }
        return l;
    }

    private Ex add(P p) throws ModException {
        Ex l = mul(p);
        while (p.is("+") || p.is("-")) {
            String op = p.next().text;
            l = Ex.bin(l, op, mul(p));
        }
        return l;
    }

    private Ex mul(P p) throws ModException {
        Ex l = unary(p);
        while (p.is("*") || p.is("/") || p.is("%")) {
            String op = p.next().text;
            l = Ex.bin(l, op, unary(p));
        }
        return l;
    }

    private Ex unary(P p) throws ModException {
        if (p.is("-")) {
            p.pos++;
            return new Ex("neg", unary(p), null, null);
        }
        if (p.is("!")) {
            p.pos++;
            return new Ex("not", unary(p), null, null);
        }
        return primary(p);
    }

    private Ex primary(P p) throws ModException {
        Tok k = p.next();
        if (k.t.equals("op") && k.text.equals("(")) {
            Ex e = parseExpr(p);
            p.expect(")");
            return post(p, e);
        }
        if (k.t.equals("op") && k.text.equals("[")) {
            Ex key = null;
            if (!p.is("]")) key = parseExpr(p);
            p.expect("]");
            return post(p, new Ex("index", key, null, null));
        }
        if (k.t.equals("num")) return post(p, new Ex("num", null, null, k.num));
        if (k.t.equals("str")) return post(p, new Ex("str", null, null, k.text));
        if (k.t.equals("id")) {
            if (k.text.equals("true")) return new Ex("num", null, null, 1.0);
            if (k.text.equals("false")) return new Ex("num", null, null, 0.0);
            if (k.text.equals("null")) return new Ex("null", null, null, null);
            return post(p, new Ex("name", null, null, k.text));
        }
        throw err(k.line, "unexpected token '" + k.text + "'");
    }

    private Ex post(P p, Ex base) throws ModException {
        while (true) {
            if (p.is(".") && p.pos + 1 < p.t.size() && (p.t.get(p.pos + 1).t.equals("id") || p.t.get(p.pos + 1).t.equals("str"))) {
                p.pos += 2;
                String f = p.t.get(p.pos - 1).text;
                if (p.is("(")) {
                    List<Ex> a = callArgs(p);
                    base = new Ex("mcall", base, null, new Object[]{f, a});
                } else {
                    base = new Ex("member", base, null, f);
                }
                continue;
            }
            if (p.is("(")) {
                List<Ex> a = callArgs(p);
                base = new Ex("call", base, null, a);
                continue;
            }
            if (p.is("[")) {
                p.pos++;
                Ex idx = parseExpr(p);
                p.expect("]");
                base = new Ex("idx", base, idx, null);
                continue;
            }
            return base;
        }
    }

    private List<Ex> callArgs(P p) throws ModException {
        p.expect("(");
        List<Ex> a = new ArrayList<>();
        if (!p.is(")")) {
            while (true) {
                a.add(parseExpr(p));
                if (p.is(",")) {
                    p.pos++;
                    continue;
                }
                break;
            }
        }
        p.expect(")");
        return a;
    }

    private void tick() throws ModException {
        if (++steps > maxSteps) throw new ModException("step limit exceeded (infinite loop?)");
    }

    boolean hasHook(String hook) {
        return code.containsKey("on:" + hook);
    }

    boolean hasHook(String hook, int argc) {
        return code.containsKey("on:" + hook);
    }

    private void putRequest(String k, Object v) {
        if (k.equals("text")) textOut = asStr(v);
        int slot = requestSlot(k);
        if (slot >= 0) req[slot] = v;
    }

    private static int requestSlot(String k) {
        switch (k) {
            case "value": return 0;
            case "value2": return 1;
            case "value3": return 2;
            case "text": case "enabled": return 3;
            case "text2": case "text_en": return 4;
            case "color": return 5;
            case "glow": return 6;
            case "background": return 7;
            default: return -1;
        }
    }

    Object takeText() {
        Object t = textOut;
        textOut = null;
        return t;
    }

    Object takeRequest(int i) {
        if (i < 0 || i >= req.length) return null;
        Object v = req[i];
        req[i] = null;
        return v;
    }

    void resetRequests() {
        for (int i = 0; i < req.length; i++) req[i] = null;
    }

    Object peekRequest(int i) {
        if (i < 0 || i >= req.length) return null;
        return req[i];
    }

    boolean run(String hook, double[] a) throws ModException {
        return runInternal(hook, a, true);
    }


    boolean runQuiet(String hook, double[] a) {
        try {
            return runInternal(hook, a, false);
        } catch (ModException e) {
            error = e.getMessage();
            return false;
        }
    }

    private boolean runInternal(String hook, double[] a, boolean propagate) throws ModException {
        List<Object[]> ops = code.get("on:" + hook);
        if (ops == null) return false;
        double[] oldA = args;
        String oldHook = curHook;
        int oldArgc = curArgc;
        args = a == null ? new double[0] : a;
        curHook = hook;
        curArgc = codeArity.get("on:" + hook);
        steps = 0;
        List<String> pnames = hookParams.get(hook);
        if (pnames != null) {
            for (int i = 0; i < pnames.size(); i++) {
                vars.put(pnames.get(i), i < args.length ? (Object) args[i] : (Object) 0.0);
            }
        }
        resetRequests();
        boolean ok = false;
        try {
            if (!"settings".equals(hook)) {
                prepareActs(hook);
                if (hook.equals("hud") || hook.equals("status")) curAct = actMap.get(hook);
            }
            runOps(ops);
            ok = true;
        } catch (ReturnEx r) {
            ok = true;
            Object v = r.v;
            if (v instanceof java.util.List) {
                java.util.List<?> lv = (java.util.List<?>) v;
                for (int i = 0; i < lv.size() && i < 3; i++) req[i] = lv.get(i);
            } else if (v != null) {
                req[0] = v;
            }
        } catch (BreakEx b) {
            error = "'break' outside loop";
            if (propagate) throw new ModException(error);
        } catch (ContinueEx c) {
            error = "'continue' outside loop";
            if (propagate) throw new ModException(error);
        } finally {
            args = oldA;
            curHook = oldHook;
            curArgc = oldArgc;
            curAct = null;
        }
        return ok;
    }

    private void prepareActs(String hook) {
        actMap.clear();
        actList.clear();
        Map<String, Act> map = actions.get(hook);
        if (map != null) {
            for (Map.Entry<String, Act> e : map.entrySet()) {
                String name = e.getKey();
                actMap.put(name, e.getValue());
                if (name.indexOf('/') < 0) actList.add(e.getValue());
            }
        }
        if ((hook.equals("hud") || hook.equals("status")) && !actMap.containsKey(hook)) {
            Act a = new Act("text", null).on(this);
            actMap.put(hook, a);
            actList.add(a);
        }
    }

    private static String defaultType(Map<String, Object> props) {
        if (props.containsKey("options")) return "choice";
        if (props.containsKey("min") || props.containsKey("max")) return "slider";
        return "text";
    }

    private void runOps(List<Object[]> ops) throws ModException {
        for (Object[] op : ops) {
            exec(op);
        }
    }

    @SuppressWarnings("unchecked")
    private void exec(Object[] op) throws ModException {
        tick();
        String k = (String) op[0];
        switch (k) {
            case "expr":
                eval((Ex) op[1]);
                break;
            case "let":
                if (!vars.containsKey((String) op[1])) vars.put((String) op[1], eval((Ex) op[2]));
                break;
            case "set":
                vars.put((String) op[1], eval((Ex) op[2]));
                break;
            case "stateset": {
                String sk = asStr(eval((Ex) op[1]));
                Object sv = eval((Ex) op[2]);
                host.call("state_set", java.util.Arrays.asList((Object) sk, sv));
                break;
            }
            case "aug": {
                String n = (String) op[1];
                double cur = asNum(vars.get(n));
                double v = asNum(eval((Ex) op[3]));
                String o = (String) op[2];
                vars.put(n, o.equals("+") ? (Object) (cur + v) : o.equals("-") ? (cur - v) : o.equals("*") ? (cur * v) : (v == 0.0 ? 0.0 : cur / v));
                break;
            }
            case "dot": {
                Act a = op[1] == null ? curAct : findAct((String) op[1]);
                if (a != null) a.put((String) op[2], eval((Ex) op[3]));
                break;
            }
            case "prop":
                if (curAct != null) {
                    String key = (String) op[1];
                    if (key.equals("type")) curAct.type = asStr(eval((Ex) op[2]));
                    else curAct.put(key, eval((Ex) op[2]));
                }
                break;
            case "if": {
                Object cv = eval((Ex) op[1]);
                boolean tv = truthy(cv);
                if (tv) runOps((List<Object[]>) op[2]);
                else if (op[3] != null) runOps((List<Object[]>) op[3]);
                break;
            }
            case "while": {
                int guard = 0;
                while (truthy(eval((Ex) op[1]))) {
                    if (++guard > 100000) throw err((Integer) op[3], "while loop guard exceeded");
                    try {
                        runOps((List<Object[]>) op[2]);
                    } catch (BreakEx b) {
                        break;
                    } catch (ContinueEx c) {
                    }
                }
                break;
            }
            case "block":
                runOps((List<Object[]>) op[1]);
                break;
            case "return":
                throw new ReturnEx(op[1] == null ? null : eval((Ex) op[1]));
            case "break":
                throw new BreakEx();
            case "continue":
                throw new ContinueEx();
            case "action": {
                Object nameObj = op[1];
                String name = nameObj instanceof String ? (String) nameObj : asStr(eval((Ex) nameObj));
                Act act = activate(name, (String) op[2], op.length > 3 && op[2] != null ? null : null);
                if (op.length > 2 && op[2] != null) {
                    Act old = curAct;
                    curAct = act;
                    try {
                        List<Object[]> body = (List<Object[]>) op[2];
                        for (Object[] sub : body) {
                            if ("prop".equals(sub[0])) {
                                String key = (String) sub[1];
                                Object v = eval((Ex) sub[2]);
                                if (key.equals("type")) act.type = asStr(v);
                                else act.put(key, v);
                            } else {
                                exec(sub);
                            }
                        }
                    } finally {
                        curAct = old;
                    }
                }
                break;
            }
            case "asgn":
                assign((Ex) op[1], eval((Ex) op[2]));
                break;
            case "aasgn": {
                Object cur = getLhs((Ex) op[1]);
                Object v = eval((Ex) op[3]);
                String o = (String) op[2];
                Object nv = o.equals("+") ? add(cur, v) : o.equals("-") ? (Object) (asNum(cur) - asNum(v)) : o.equals("*") ? (Object) (asNum(cur) * asNum(v)) : (asNum(v) == 0.0 ? (Object) 0.0 : (Object) (asNum(cur) / asNum(v)));
                assign((Ex) op[1], nv);
                break;
            }
            case "bind": {
                Act a = hookActs.get((String) op[2]);
                if (a != null) detectSetter((String) op[1], (String) op[3], a);
                break;
            }
            default:
                throw new ModException("unknown op " + k);
        }
    }

    private void execStub(Object[] op) {
    }

    private Act findAct(String name) {
        return actMap.get(name);
    }

    private Object eval(Ex e) throws ModException {
        tick();
        switch (e.k) {
            case "num":
                return e.v;
            case "str":
                return e.v;
            case "null":
                return null;
            case "name": {
                String n = (String) e.v;
                if (n.equals("PI")) return 3.141592653589793;
                if (n.equals("tick")) return tick;
                if (n.equals("hook")) return curHook;
                if (n.equals("game")) return new GameRef(game, scene);
                if (n.equals("scene")) { SceneRef r = new SceneRef(scene); r.tick = tick; return r; }
                if (n.equals("mod")) return new ModRef(host);
                if (n.equals("act")) return curAct;
                if (n.equals("settings")) return new SettingsRef();
                if (n.equals("state")) return new StateRef();
                if (vars.containsKey(n)) return vars.get(n);
                if (globals.containsKey(n)) return globals.get(n);
                return 0.0;
            }
            case "neg":
                return -asNum(eval(e.a));
            case "not":
                return not(eval(e.a));
            case "and":
                return truthy(eval(e.a)) && truthy(eval((Ex) e.v)) ? 1.0 : 0.0;
            case "or":
                return truthy(eval(e.a)) || truthy(eval((Ex) e.v)) ? 1.0 : 0.0;
            case "bin":
                return bin(e);
            case "member": {
                Object base = eval(e.a);
                return member(base, (String) e.v);
            }
            case "idx": {
                Object base = eval(e.a);
                Object key = eval(e.b);
                if (base instanceof List) {
                    int i = (int) asNum(key);
                    List<?> l = (List<?>) base;
                    return i >= 0 && i < l.size() ? l.get(i) : 0.0;
                }
                if (base instanceof Map) {
                    Object v = ((Map<?, ?>) base).get(asStr(key));
                    return v == null ? 0.0 : v;
                }
                return 0.0;
            }
            case "act": {
                @SuppressWarnings("unchecked")
                Map<String, Object> m = (Map<String, Object>) e.v;
                Act a = new Act("text", null);
                a.props.putAll(m);
                a.type = m.get("type") == null ? defaultType(m) : asStr(m.get("type"));
                return a;
            }
            case "mcall": {
                Object[] d = (Object[]) e.v;
                String f = (String) d[0];
                @SuppressWarnings("unchecked")
                List<Ex> ae = (List<Ex>) d[1];
                Object base = eval(e.a);
                if (base instanceof SettingsRef) {
                    if (f.equals("get") && !ae.isEmpty()) {
                        Object v = settings.get(asStr(eval(ae.get(0))));
                        if (v != null) return v;
                        return ae.size() > 1 ? eval(ae.get(1)) : 0.0;
                    }
                    return 0.0;
                }
                return callMethod(base, f, ae);
            }
            case "call": {
                Object fnObj = eval(e.a);
                @SuppressWarnings("unchecked")
                List<Ex> ae = (List<Ex>) e.v;
                if (fnObj instanceof String) return callBare((String) fnObj, ae);
                if (e.a.k.equals("name")) return callBare((String) e.a.v, ae);
                return 0.0;
            }
            default:
                throw new ModException("bad expression " + e.k);
        }
    }

    private Object[] vals(List<Ex> ae) throws ModException {
        Object[] out = new Object[ae.size()];
        for (int i = 0; i < out.length; i++) out[i] = eval(ae.get(i));
        return out;
    }

    private Object bareTarget(String name) {
        if (name.equals("act")) return curAct;
        if (name.equals("game")) return new GameRef(game, scene);
        if (name.equals("scene")) { SceneRef r = new SceneRef(scene); r.tick = tick; return r; }
        if (name.equals("mod")) return new ModRef(host);
        if (name.equals("settings")) return new SettingsRef();
        return null;
    }

    private Object member(Object base, String f) throws ModException {
        if (base instanceof GameRef) return ScriptApi.gameGet((GameRef) base, f);
        if (base instanceof SceneRef) {
            if (f.equals("tick")) return ((SceneRef) base).tick;
            return ScriptApi.sceneGet((SceneRef) base, f);
        }
        if (base instanceof ModRef) {
            try {
                Object v = host.call("get", java.util.Arrays.asList((Object) f, (Object) 0.0));
                return v == null ? 0.0 : v;
            } catch (ModException me) {
                throw me;
            }
        }
        if (base instanceof Act) {
            Act a = (Act) base;
            Object v = a.get(f);
            return v == null ? 0.0 : v;
        }
        if (base instanceof Map) {
            Object v = ((Map<?, ?>) base).get(f);
            return v == null ? 0.0 : v;
        }
        return ScriptApi.getProp(base, f, game);
    }

    private String propName(Target t) {
        if (t.base instanceof GameRef) return "game." + t.field;
        if (t.base instanceof SceneRef) return "scene." + t.field;
        if (t.base instanceof ModRef) return "mod." + t.field;
        return null;
    }

    private Object callBare(String name, List<Ex> ae) throws ModException {
        return callBare(name, vals(ae));
    }

    private static List<Object> list(Object[] a) {
        List<Object> l = new ArrayList<>(a.length);
        for (Object o : a) l.add(o);
        return l;
    }

    private double argAt(int i) {
        return i < args.length ? args[i] : 0.0;
    }

    private void setVar(String name, Object v) {
        if (vars.containsKey(name)) vars.put(name, v);
        else globals.put(name, v);
    }

    private Act activate(String name, String body, Object unused) {
        Act a = hookActs.get(name);
        if (a == null) {
            a = new Act("text", body);
            hookActs.put(name, a);
            actMap.put(name, a);
            if (name.indexOf('/') < 0) actList.add(a);
            if (body != null) a.body = body;
        }
        return a;
    }

    private void detectSetter(String var, String prop, Act a) {
        String v = "(?i)(sets?|setter)";
        if (prop.matches(v)) {
            Object[] entries = new Object[0];
            for (Object[] rel : setterRels) {
                String target = rel[0].toString();
                Object vv = vars.get(target);
                if (vv != null) a.put(rel[1].toString(), vv);
            }
            return;
        }
        if (prop.matches("(?i)(toggles?|toggle)")) {
            Object cur = a.get("enabled");
            boolean en = cur == null ? true : truthy(cur);
            a.put("enabled", en ? 0.0 : 1.0);
            return;
        }
        Object val = vars.get(var);
        a.put(prop, val == null ? 0.0 : val);
    }

    private final List<Object[]> setterRels = new ArrayList<>();

    private Object actOrStub(String nm) {
        Act act = actMap.get(nm);
        if (act != null) return act;
        return activate(nm, null, null);
    }

    private Object callMethod2(Object base, String f, List<Ex> ae) throws ModException {
        return callMethod(base, f, ae);
    }

    private Object callMethod(Object base, String f, List<Ex> ae) throws ModException {
        if (base instanceof SettingsRef) {
            if (f.equals("get") && !ae.isEmpty()) {
                String sk = asStr(eval(ae.get(0)));
                Object v = settings.get(sk);
                if (v != null) return v;
                return ae.size() > 1 ? eval(ae.get(1)) : 0.0;
            }
            return 0.0;
        }
        Object[] a = vals(ae);
        if (base instanceof GameRef) {
            GameRef r = (GameRef) base;
            return ScriptApi.gameCall(new GameRef(r.g, r.s != null ? r.s : scene), f, a);
        }
        if (base instanceof SceneRef) return ScriptApi.sceneCall((SceneRef) base, f, a);
        if (base instanceof ModRef) {
            try {
                Object v = host.call(f, list(a));
                return v == null ? 0.0 : v;
            } catch (ModException me) {
                throw me;
            }
        }
        if (base instanceof StateRef) {
            try {
                if (f.equals("get")) return host.call("state_get", list(a));
                if (f.equals("set")) return host.call("state_set", list(a));
            } catch (ModException me) {
                throw me;
            }
            return 0.0;
        }
        if (base instanceof Number) {
            double x = asNum(base);
            switch (f) {
                case "abs": return Math.abs(x);
                case "floor": return Math.floor(x);
                case "ceil": return Math.ceil(x);
                case "round": return (double) Math.round(x);
                case "sqrt": return Math.sqrt(Math.max(0.0, x));
                case "clamp": return Math.max(asNum(a[0]), Math.min(asNum(a[1]), x));
                case "max": return Math.max(x, asNum(a[0]));
                case "min": return Math.min(x, asNum(a[0]));
                default: return 0.0;
            }
        }
        if (base instanceof String) {
            String s = (String) base;
            switch (f) {
                case "len": return (double) s.length();
                case "upper": return s.toUpperCase();
                case "lower": return s.toLowerCase();
                case "substr": { int i = (int) asNum(a[0]); int n = a.length > 1 ? (int) asNum(a[1]) : s.length(); i = Math.max(0, Math.min(i, s.length())); n = Math.max(0, Math.min(n, s.length() - i)); return s.substring(i, i + n); }
                case "contains": return a.length > 0 && s.contains(asStr(a[0])) ? 1.0 : 0.0;
                case "starts": return a.length > 0 && s.startsWith(asStr(a[0])) ? 1.0 : 0.0;
                case "find": return a.length > 0 ? (double) s.indexOf(asStr(a[0])) : -1.0;
                default: return 0.0;
            }
        }
        if (base instanceof Target) {
            Target t = (Target) base;
            if (t.base instanceof Act) {
                Act act = (Act) t.base;
                if (f.equals("set") && a.length >= 1) act.put(t.field, a[0]);
                else if (f.equals("add") && a.length >= 1) act.put(t.field, add(act.get(t.field), a[0]));
                else if (f.equals("mul") && a.length >= 1) act.put(t.field, asNum(act.get(t.field)) * asNum(a[0]));
                else if (f.equals("unbind")) act.put("enabled", 0.0);
                return base;
            }
            if (f.equals("unbind")) {
                String p = propName(t);
                if (p != null) host.call("unbind", new ArrayList<Object>() {{ add(p); }});
                return base;
            }
            if (f.equals("set") && a.length >= 1) ScriptApi.setProp(t.base, t.field, a[0], game);
            else if (f.equals("add") && a.length >= 1) ScriptApi.setProp(t.base, t.field, Script.add(ScriptApi.getProp(t.base, t.field, game), a[0]), game);
            else if (f.equals("mul") && a.length >= 1) ScriptApi.setProp(t.base, t.field, Script.asNum(ScriptApi.getProp(t.base, t.field, game)) * Script.asNum(a[0]), game);
            return base;
        }
        if (base instanceof Act) {
            Act act = (Act) base;
            switch (f) {
                case "get":
                    return act.get(asStr(a.length > 0 ? a[0] : "value"));
                case "set":
                    if (a.length >= 2) act.put(asStr(a[0]), a[1]);
                    else if (a.length == 1) act.put("label", a[0]);
                    else act.put("value", 0.0);
                    return base;
                case "add":
                    if (a.length >= 2) {
                        String key = asStr(a[0]);
                        act.put(key, add(act.get(key), a[1]));
                    } else if (a.length == 1) {
                        Object cur = act.get("value");
                        act.put("value", add(cur, a[0]));
                    } else {
                        act.put("value", add(act.get("value"), 1.0));
                    }
                    return base;
                case "mul":
                    if (a.length >= 2) {
                        String key = asStr(a[0]);
                        act.put(key, asNum(act.get(key)) * asNum(a[1]));
                    } else if (a.length == 1) {
                        act.put("value", asNum(act.get("value")) * asNum(a[0]));
                    }
                    return base;
                case "toggle":
                    act.put("enabled", truthy(act.get("enabled")) ? 0.0 : 1.0);
                    return base;
                case "unbind":
                    act.put("enabled", 0.0);
                    return base;
                default:
                    return base;
            }
        }
        return 0.0;
    }

    private static final class SettingsRef {
    }

    static final class StateRef {
        Object host;
    }

    private Object bin(Ex e) throws ModException {
        String op = e.op;
        Object l = eval(e.a);
        Object r = eval(e.v == null ? null : (Ex) e.v);
        switch (op) {
            case "+":
                if (l instanceof GameRef || l instanceof SceneRef || l instanceof ModRef || l instanceof Act || l instanceof Target) {
                    return new Target(l, asStr(r));
                }
                return add(l, r);
            case "-":
                return asNum(l) - asNum(r);
            case "*":
                return asNum(l) * asNum(r);
            case "/": {
                double b = asNum(r);
                return b == 0.0 ? 0.0 : asNum(l) / b;
            }
            case "%": {
                double b = asNum(r);
                return b == 0.0 ? 0.0 : asNum(l) % b;
            }
            case "==":
                if (l instanceof String || r instanceof String) return asStr(l).equals(asStr(r)) ? 1.0 : 0.0;
                return asNum(l) == asNum(r) ? 1.0 : 0.0;
            case "!=":
                if (l instanceof String || r instanceof String) return asStr(l).equals(asStr(r)) ? 0.0 : 1.0;
                return asNum(l) != asNum(r) ? 1.0 : 0.0;
            case "<":
                return asNum(l) < asNum(r) ? 1.0 : 0.0;
            case ">":
                return asNum(l) > asNum(r) ? 1.0 : 0.0;
            case "<=":
                return asNum(l) <= asNum(r) ? 1.0 : 0.0;
            case ">=":
                return asNum(l) >= asNum(r) ? 1.0 : 0.0;
            default:
                throw new ModException("unknown operator " + op);
        }
    }

    private Object invokeFn(String nm, List<String> params, List<Object[]> ops, Object[] vals) throws ModException {
        if (++depth > 96) throw new ModException("recursion too deep in " + nm);
        Map<String, Object> saved = new HashMap<>();
        for (int i = 0; i < params.size(); i++) {
            String p = params.get(i);
            saved.put(p, vars.containsKey(p) ? vars.get(p) : KEEP);
            vars.put(p, i < vals.length ? vals[i] : 0.0);
        }
        try {
            runOps(ops);
            return 0.0;
        } catch (ReturnEx r) {
            return r.v == null ? 0.0 : r.v;
        } finally {
            for (Map.Entry<String, Object> en : saved.entrySet()) {
                if (en.getValue() == KEEP) vars.remove(en.getKey());
                else vars.put(en.getKey(), en.getValue());
            }
            depth--;
        }
    }

    Map<String, Act> acts() {
        return actMap;
    }

    List<Act> actList() {
        return actList;
    }

    void runSettings() throws ModException {
        double[] oldA = args;
        String oldH = curHook;
        int oldC = curArgc;
        args = new double[0];
        curHook = "settings";
        curArgc = 0;
        steps = 0;
        try {
            List<Object[]> ops = code.get("on:settings");
            if (ops != null) runOps(ops);
        } finally {
            args = oldA;
            curHook = oldH;
            curArgc = oldC;
        }
    }

    Act act(String name) {
        return actMap.get(name);
    }

    boolean runDeclared(String hook, String name, Map<String, Object> props, String body) throws ModException {
        Map<String, Act> m = actions.get(hook);
        Act a = m == null ? null : m.get(name);
        if (a == null) return false;
        List<Object[]> ops = actBodies.get(a);
        if (ops == null) return false;
        Map<String, Object> base = new LinkedHashMap<>();
        if (a.props != null) base.putAll(a.props);
        if (props != null) base.putAll(props);
        a.props.clear();
        a.props.putAll(base);
        if (a.props.get("type") == null) a.type = defaultType(a.props);
        else a.type = asStr(a.props.get("type"));
        if (body != null) a.body = body;
        double[] oldA = args;
        String oldH = curHook;
        int oldC = curArgc;
        args = new double[0];
        curHook = hook;
        curArgc = 0;
        Act old = curAct;
        curAct = a;
        int oldSteps = steps;
        steps = 0;
        try {
            runOps(ops);
            return true;
        } catch (ReturnEx r) {
            return true;
        } catch (BreakEx b) {
            throw new ModException("'break' outside loop");
        } catch (ContinueEx c) {
            throw new ModException("'continue' outside loop");
        } finally {
            curAct = old;
            steps = oldSteps;
            args = oldA;
            curHook = oldH;
            curArgc = oldC;
        }
    }

    Act makeDeclaredAct(String hook, String name, Map<String, Object> props) {
        Map<String, Act> m = actions.get(hook);
        Act a = m == null ? null : m.get(name);
        if (a == null) {
            a = new Act("text", null);
            if (m == null) {
                m = new LinkedHashMap<>();
                actions.put(hook, m);
            }
            m.put(name, a);
        }
        if (props != null) a.props.putAll(props);
        a.type = a.props.get("type") == null ? defaultType(a.props) : asStr(a.props.get("type"));
        return a;
    }

    List<String> actionNames(String hook) {
        Map<String, Act> m = actions.get(hook);
        if (m == null) return new ArrayList<>();
        List<String> out = new ArrayList<>();
        for (String k : m.keySet()) if (k.indexOf('/') < 0) out.add(k);
        return out;
    }

    boolean hasFunction(String name) {
        return fnParams.containsKey(name);
    }

    Object callFn(String name, Object[] a) throws ModException {
        return callBare(name, a);
    }

    private Object callBare(String name, Object[] a) throws ModException {
        if (name.equals("active")) return modActive() ? 1.0 : 0.0;
        if (name.equals("get")) {
            Object v = a.length > 0 ? settings.get(asStr(a[0])) : null;
            if (v != null) return v;
            return a.length > 1 ? a[1] : 0.0;
        }
        switch (name) {
            case "min": return Math.min(asNum(a[0]), asNum(a[1]));
            case "max": return Math.max(asNum(a[0]), asNum(a[1]));
            case "abs": return Math.abs(asNum(a[0]));
            case "floor": return Math.floor(asNum(a[0]));
            case "ceil": return Math.ceil(asNum(a[0]));
            case "round": return (double) Math.round(asNum(a[0]));
            case "sqrt": return Math.sqrt(Math.max(0.0, asNum(a[0])));
            case "sin": return Math.sin(asNum(a[0]));
            case "cos": return Math.cos(asNum(a[0]));
            case "tan": return Math.tan(asNum(a[0]));
            case "atan2": return Math.atan2(asNum(a[0]), asNum(a[1]));
            case "pow": return Math.pow(asNum(a[0]), asNum(a[1]));
            case "sign": return Math.signum(asNum(a[0]));
            case "clamp": return a.length >= 3 ? Math.max(asNum(a[1]), Math.min(asNum(a[2]), asNum(a[0]))) : 0.0;
            case "lerp": return a.length >= 3 ? asNum(a[0]) + (asNum(a[1]) - asNum(a[0])) * asNum(a[2]) : 0.0;
            case "smoothstep": {
                if (a.length < 3) return 0.0;
                double e0 = asNum(a[0]), e1 = asNum(a[1]), x = asNum(a[2]);
                double t = e1 == e0 ? 0.0 : Math.max(0.0, Math.min(1.0, (x - e0) / (e1 - e0)));
                return t * t * (3.0 - 2.0 * t);
            }
            case "exp": return Math.exp(asNum(a[0]));
            case "log": return Math.log(Math.max(1e-12, asNum(a[0])));
            case "log10": return Math.log10(Math.max(1e-12, asNum(a[0])));
            case "asin": return Math.asin(Math.max(-1.0, Math.min(1.0, asNum(a[0]))));
            case "acos": return Math.acos(Math.max(-1.0, Math.min(1.0, asNum(a[0]))));
            case "atan": return Math.atan(asNum(a[0]));
            case "sinh": return Math.sinh(asNum(a[0]));
            case "cosh": return Math.cosh(asNum(a[0]));
            case "tanh": return Math.tanh(asNum(a[0]));
            case "deg": return Math.toDegrees(asNum(a[0]));
            case "rad": return Math.toRadians(asNum(a[0]));
            case "hypot": return a.length >= 2 ? Math.hypot(asNum(a[0]), asNum(a[1])) : 0.0;
            case "dist2": return a.length >= 4 ? Math.hypot(asNum(a[0]) - asNum(a[2]), asNum(a[1]) - asNum(a[3])) : 0.0;
            case "dist3": return a.length >= 6 ? Math.sqrt(Math.pow(asNum(a[0]) - asNum(a[3]), 2) + Math.pow(asNum(a[1]) - asNum(a[4]), 2) + Math.pow(asNum(a[2]) - asNum(a[5]), 2)) : 0.0;
            case "len": return a.length > 0 ? (double) asStr(a[0]).length() : 0.0;
            case "str": return a.length > 0 ? asStr(a[0]) : "";
            case "num": return a.length > 0 ? (Object) asNum(a[0]) : (Object) 0.0;
            case "upper": return a.length > 0 ? asStr(a[0]).toUpperCase() : "";
            case "lower": return a.length > 0 ? asStr(a[0]).toLowerCase() : "";
            case "trim": return a.length > 0 ? asStr(a[0]).trim() : "";
            case "contains": return a.length >= 2 && asStr(a[0]).contains(asStr(a[1])) ? 1.0 : 0.0;
            case "starts": return a.length >= 2 && asStr(a[0]).startsWith(asStr(a[1])) ? 1.0 : 0.0;
            case "ends": return a.length >= 2 && asStr(a[0]).endsWith(asStr(a[1])) ? 1.0 : 0.0;
            case "substr": {
                if (a.length < 1) return "";
                String s = asStr(a[0]);
                int i = a.length > 1 ? (int) asNum(a[1]) : 0;
                int n = a.length > 2 ? (int) asNum(a[2]) : s.length();
                i = Math.max(0, Math.min(i, s.length()));
                n = Math.max(0, Math.min(n, s.length() - i));
                return s.substring(i, i + n);
            }
            case "replace": return a.length >= 3 ? asStr(a[0]).replace(asStr(a[1]), asStr(a[2])) : (a.length > 0 ? asStr(a[0]) : "");
            case "split": {
                if (a.length < 2) return a.length > 0 ? asStr(a[0]) : "";
                String[] p = asStr(a[0]).split(java.util.regex.Pattern.quote(asStr(a[1])), -1);
                List<Object> out = new ArrayList<>();
                for (String q : p) out.add(q);
                return out;
            }
            case "if": return a.length > 0 && truthy(a[0]) ? (a.length > 1 ? a[1] : 0.0) : (a.length > 2 ? a[2] : 0.0);
            case "random": return random01();
            case "random_range": return a.length >= 2 ? (asNum(a[0]) + random01() * (asNum(a[1]) - asNum(a[0]))) : 0.0;
            case "random_int": {
                if (a.length < 1) return 0.0;
                int n = (int) asNum(a[0]);
                return n <= 0 ? 0.0 : (double) (int) (random01() * n);
            }
            case "asset":
                try {
                    Object v = host.call("asset", list(a));
                    return v == null ? "" : v;
                } catch (ModException me) {
                    throw me;
                }
            case "api_version":
                try {
                    Object v = host.call("api_version", list(a));
                    return v == null ? 0.0 : v;
                } catch (ModException me) {
                    throw me;
                }
            case "call": {
                if (a.length == 0) return null;
                String nm = asStr(a[0]);
                List<String> params = fnParams.get(nm);
                if (params == null) throw new ModException("unknown function '" + nm + "'");
                List<Object[]> ops = code.get("fn:" + nm + ":" + params.size());
                if (ops == null) throw new ModException("unknown function '" + nm + "'");
                Object[] fa = new Object[a.length - 1];
                System.arraycopy(a, 1, fa, 0, fa.length);
                return invokeFn(nm, params, ops, fa);
            }
            case "setting":
                if (a.length >= 1) {
                    Object v = settings.get(asStr(a[0]));
                    if (v == null) return a.length > 1 ? a[1] : 0.0;
                    return v;
                }
                return 0.0;
            default:
                break;
        }
        if (fnParams.containsKey(name)) {
            List<String> params = fnParams.get(name);
            List<Object[]> ops = code.get("fn:" + name + ":" + params.size());
            if (ops != null) return invokeFn(name, params, ops, a);
        }
        Object r = host.call(name, list(a));
        return r == null ? 0.0 : r;
    }

    private boolean modActive() {
        try {
            Object r = host.call("active", new ArrayList<Object>());
            return truthy(r);
        } catch (Exception e) {
            return false;
        }
    }

    private final java.util.Random rand = new java.util.Random(0x5EEDL);

    private double random01() {
        return rand.nextDouble();
    }

    void reset() {
        vars.clear();
        globals.clear();
        depth = 0;
        curAct = null;
        curHook = "";
        curArgc = 0;
        hookActs.clear();
        actMap.clear();
        actList.clear();
    }
}
