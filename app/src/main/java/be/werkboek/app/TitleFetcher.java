package be.werkboek.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.Html;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Haalt op de telefoon de titel van een les op van lessen.acim.org (og:title "Les N: titel"). */
public class TitleFetcher {
    private static final Set<Integer> busy = new HashSet<>();

    static String cleanTitle(String t) {
        if (t == null) return "";
        t = Html.fromHtml(t, Html.FROM_HTML_MODE_LEGACY).toString().trim();
        int bar = t.indexOf(" | ");
        if (bar > 0) t = t.substring(0, bar);
        t = t.replaceFirst("(?i)^(les|lesson)\\s*\\d+\\s*[:.\\-–]?\\s*", "").trim();
        return t;
    }

    static boolean has(Context c, int les) {
        try {
            JSONObject o = new JSONObject(c.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE).getString("titles", "{}"));
            return o.optString(String.valueOf(les), "").length() > 0;
        } catch (Exception e) { return false; }
    }

    static void save(Context c, int les, String t) {
        if (t == null || t.isEmpty() || t.length() > 400) return;
        try {
            SharedPreferences p = c.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE);
            JSONObject o = new JSONObject(p.getString("titles", "{}"));
            o.put(String.valueOf(les), t);
            p.edit().putString("titles", o.toString()).apply();
        } catch (Exception ignored) { }
    }

    static void status(Context c, String st) {
        c.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE).edit().putString("titleStatus", st).apply();
    }

    interface Fallback { void run(int les); }

    static void ensure(final Context c, final int les, final Runnable done) { ensure(c, les, done, null); }

    static void ensure(final Context c, final int les, final Runnable done, final Fallback fb) {
        if (les < 1 || les > 365) return;
        if (has(c, les)) { if (done != null) done.run(); return; }
        synchronized (busy) { if (!busy.add(les)) return; }
        new Thread(() -> {
            try {
                HttpURLConnection con = (HttpURLConnection) new URL("https://" + ReaderActivity.HOST + "/nl/chapters/lesson-" + les).openConnection();
                con.setConnectTimeout(10000);
                con.setReadTimeout(15000);
                con.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0 Mobile Safari/537.36");
                con.setRequestProperty("Accept", "text/html");
                con.setRequestProperty("Accept-Language", "nl");
                int code = con.getResponseCode();
                if (code != 200) throw new Exception("HTTP " + code);
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"))) {
                    String line;
                    while ((line = r.readLine()) != null && sb.length() < 200000) {
                        sb.append(line).append('\n');
                        if (line.contains("</head>")) break;
                    }
                }
                String head = sb.toString();
                Matcher m = Pattern.compile("<meta[^>]*property=[\"']og:title[\"'][^>]*content=[\"']([^\"']*)[\"']", Pattern.CASE_INSENSITIVE).matcher(head);
                String t = m.find() ? m.group(1) : null;
                if (t == null) {
                    m = Pattern.compile("<meta[^>]*content=[\"']([^\"']*)[\"'][^>]*property=[\"']og:title[\"']", Pattern.CASE_INSENSITIVE).matcher(head);
                    if (m.find()) t = m.group(1);
                }
                String clean = cleanTitle(t);
                if (clean.isEmpty()) throw new Exception("geen titel in pagina");
                save(c, les, clean);
                status(c, "ok");
                if (done != null) done.run();
            } catch (Exception e) {
                status(c, "Direct ophalen mislukt (" + e.getMessage() + "), probeer via browser");
                if (fb != null) fb.run(les);
            } finally {
                synchronized (busy) { busy.remove(les); }
            }
        }).start();
    }
}
