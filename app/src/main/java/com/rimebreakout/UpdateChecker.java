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
                value = value * 10 + (c - '0');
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
        int n;
        while ((n = in.read(buf)) > 0) {
            bos.write(buf, 0, n);
        }
        in.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    public static Result check(String apiUrl, String currentVersion) {
        HttpURLConnection conn = null;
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
            if (code != 200) {
                return new Result(false, false, currentVersion, "", "", "", "", "HTTP " + code + (body.isEmpty() ? "" : " " + body));
            }
            return parseLatestRelease(body, currentVersion);
        } catch (Exception e) {
            return new Result(false, false, currentVersion, "", "", "", "", e.getClass().getSimpleName() + ": " + e.getMessage());
        } finally {
            if (conn != null) {
                conn.disconnect();
            }
        }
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
