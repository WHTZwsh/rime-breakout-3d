package com.rimebreakout;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class UpdateChecker {
    public interface Callback {
        void onResult(Result result);
    }

    public static final class Result {
        public final boolean ok;
        public final boolean hasUpdate;
        public final String currentVersion;
        public final String latestVersion;
        public final String tagName;
        public final String releaseUrl;
        public final String apkUrl;
        public final String error;

        Result(boolean ok, boolean hasUpdate, String currentVersion, String latestVersion, String tagName, String releaseUrl, String apkUrl, String error) {
            this.ok = ok;
            this.hasUpdate = hasUpdate;
            this.currentVersion = currentVersion;
            this.latestVersion = latestVersion;
            this.tagName = tagName;
            this.releaseUrl = releaseUrl;
            this.apkUrl = apkUrl;
            this.error = error;
        }
    }

    private static final Pattern TAG = Pattern.compile("\"tag_name\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern URL = Pattern.compile("\"browser_download_url\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern HTML = Pattern.compile("\"html_url\"\\s*:\\s*\"([^\"]+)\"");

    private UpdateChecker() {
    }

    public static int[] parseVersion(String version) {
        int[] out = new int[3];
        if (version == null) {
            return out;
        }
        String s = version.trim();
        int i = 0;
        while (i < s.length() && !Character.isDigit(s.charAt(i))) {
            i++;
        }
        int index = 0;
        int value = 0;
        boolean digits = false;
        for (; i < s.length() && index < 3; i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') {
                if (value < 1000000) value = value * 10 + (c - '0');
                digits = true;
            } else if (digits) {
                out[index++] = value;
                value = 0;
                digits = false;
                if (c != '.') {
                    break;
                }
            }
        }
        if (digits && index < 3) {
            out[index] = value;
        }
        return out;
    }

    public static int compareVersions(String a, String b) {
        int[] va = parseVersion(a);
        int[] vb = parseVersion(b);
        for (int i = 0; i < 3; i++) {
            if (va[i] > vb[i]) {
                return 1;
            }
            if (va[i] < vb[i]) {
                return -1;
            }
        }
        return 0;
    }

    private static String group(Pattern pattern, String text) {
        if (text == null) {
            return null;
        }
        Matcher m = pattern.matcher(text);
        if (!m.find()) {
            return null;
        }
        return m.group(1).replace("\\/", "/");
    }

    public static Result parseLatestRelease(String json, String currentVersion) {
        String tag = group(TAG, json);
        if (tag == null) {
            return new Result(false, false, currentVersion, "", "", "", "", "missing tag_name");
        }
        String latest = tag;
        if (latest.startsWith("v") || latest.startsWith("V")) {
            latest = latest.substring(1);
        }
        String releaseUrl = group(HTML, json);
        String apkUrl = null;
        if (json != null) {
            Matcher m = URL.matcher(json);
            while (m.find()) {
                String candidate = m.group(1).replace("\\/", "/");
                if (candidate.toLowerCase().endsWith(".apk")) {
                    apkUrl = candidate;
                    break;
                }
            }
        }
        boolean hasUpdate = compareVersions(latest, currentVersion) > 0;
        return new Result(true, hasUpdate, currentVersion, latest, tag, releaseUrl, apkUrl, "");
    }

    private static String readAll(InputStream in) throws Exception {
        if (in == null) {
            return "";
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        try {
            int n;
            while ((n = in.read(buf)) > 0) {
                bos.write(buf, 0, n);
            }
        } finally {
            try {
                in.close();
            } catch (Exception ignored) {
            }
        }
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    /** 从 GitHub release 页面 URL（.../releases/tag/v3.4）中提取 tag 名。 */
    public static String parseTagFromUrl(String url) {
        if (url == null) return null;
        String key = "/releases/tag/";
        int idx = url.indexOf(key);
        if (idx < 0) return null;
        int start = idx + key.length();
        int end = start;
        while (end < url.length()) {
            char c = url.charAt(end);
            if (c == '?' || c == '#' || c == '/') break;
            end++;
        }
        if (end <= start) return null;
        return url.substring(start, end);
    }

    /** 由 GitHub API 地址推导不占 API 限额的网页 latest 地址。 */
    public static String webLatestUrl(String apiUrl, String fallbackWebUrl) {
        if (apiUrl != null) {
            int p = apiUrl.indexOf("/repos/");
            if (p >= 0 && apiUrl.startsWith("https://api.github.com")) {
                String rest = apiUrl.substring(p + "/repos/".length());
                int slash1 = rest.indexOf('/');
                int slash2 = slash1 >= 0 ? rest.indexOf('/', slash1 + 1) : -1;
                if (slash1 > 0 && slash2 > slash1 + 1) {
                    String owner = rest.substring(0, slash1);
                    String repo = rest.substring(slash1 + 1, slash2);
                    return "https://github.com/" + owner + "/" + repo + "/releases/latest";
                }
            }
        }
        return fallbackWebUrl;
    }

    private static HttpURLConnection openConn(String urlStr, boolean followRedirects) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setInstanceFollowRedirects(followRedirects);
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(6000);
        conn.setRequestMethod("GET");
        conn.setRequestProperty("User-Agent", "RimeBreakout3D-Android");
        return conn;
    }

    /** API 限流（403/429）或不可用时，通过网页 releases/latest 的 302 跳转地址解析最新 tag。 */
    private static Result checkViaWeb(String webLatestUrl, String currentVersion) {
        HttpURLConnection c1 = null;
        HttpURLConnection c2 = null;
        try {
            c1 = openConn(webLatestUrl, false);
            int code1 = c1.getResponseCode();
            String finalUrl = null;
            if (code1 == 301 || code1 == 302 || code1 == 303 || code1 == 307 || code1 == 308) {
                String loc = c1.getHeaderField("Location");
                if (loc != null && !loc.isEmpty()) {
                    String target = new URL(new URL(webLatestUrl), loc).toString();
                    c1.disconnect();
                    c1 = null;
                    c2 = openConn(target, true);
                    int code2 = c2.getResponseCode();
                    if (code2 == 200) finalUrl = c2.getURL().toString();
                }
            } else if (code1 == 200) {
                finalUrl = c1.getURL().toString();
            }
            String tag = parseTagFromUrl(finalUrl);
            if (tag == null) {
                return new Result(false, false, currentVersion, "", "", "", "", "web fallback failed: code=" + code1);
            }
            String latest = (tag.startsWith("v") || tag.startsWith("V")) ? tag.substring(1) : tag;
            String releaseUrl = finalUrl.split("#")[0];
            String apkUrl = null;
            int tagIdx = releaseUrl.indexOf("/releases/tag/");
            if (tagIdx > 0) {
                apkUrl = releaseUrl.substring(0, tagIdx) + "/releases/download/" + tag + "/RimeBreakout3D.apk";
            }
            boolean hasUpdate = compareVersions(latest, currentVersion) > 0;
            return new Result(true, hasUpdate, currentVersion, latest, tag, releaseUrl, apkUrl, "");
        } catch (Exception e) {
            return new Result(false, false, currentVersion, "", "", "", "", e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            if (c1 != null) c1.disconnect();
            if (c2 != null) c2.disconnect();
        }
    }

    public static Result check(String apiUrl, String currentVersion) {
        HttpURLConnection conn = null;
        Result primary = null;
        try {
            URL url = new URL(apiUrl);
            conn = (HttpURLConnection) url.openConnection();
            conn.setConnectTimeout(6000);
            conn.setReadTimeout(6000);
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "RimeBreakout3D-Android");
            int code = conn.getResponseCode();
            InputStream in = code >= 200 && code < 300 ? conn.getInputStream() : conn.getErrorStream();
            String body = readAll(in);
            if (code == 200) {
                primary = parseLatestRelease(body, currentVersion);
            } else {
                primary = new Result(false, false, currentVersion, "", "", "", "", "HTTP " + code);
            }
        } catch (Exception e) {
            primary = new Result(false, false, currentVersion, "", "", "", "", e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
        if (primary.ok) return primary;
        // GitHub API 未认证限额（每出口 IP 60 次/小时）触发 403 或网络失败时自动回退网页解析
        String webUrl = webLatestUrl(apiUrl, "https://github.com/WHTZwsh/rime-breakout-3d/releases/latest");
        Result web = checkViaWeb(webUrl, currentVersion);
        return web.ok ? web : primary;
    }

    public static void checkAsync(final String apiUrl, final String currentVersion, final Callback callback) {
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                final Result result = check(apiUrl, currentVersion);
                if (callback != null) {
                    callback.onResult(result);
                }
            }
        });
        thread.setDaemon(true);
        thread.start();
    }
}
