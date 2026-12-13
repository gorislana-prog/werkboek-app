package be.werkboek.app;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.webkit.JavascriptInterface;
import android.widget.Toast;

public class Bridge {
    private final MainActivity act;

    Bridge(MainActivity act) { this.act = act; }

    @JavascriptInterface
    public void setSchedule(String json) {
        act.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE)
                .edit().putString("schedule", json).apply();
        Scheduler.scheduleAll(act);
        try { act.ensureTitles(new org.json.JSONObject(json).optInt("les", 0)); } catch (Exception ignored) { }
    }

    @JavascriptInterface
    public String getTitles() {
        return act.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE).getString("titles", "{}");
    }

    @JavascriptInterface
    public String titleStatus() {
        return act.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE).getString("titleStatus", "");
    }

    @JavascriptInterface
    public void startTimer(int seconds) { Scheduler.setTimer(act, seconds); }

    @JavascriptInterface
    public void cancelTimer() { Scheduler.cancelTimer(act); }

    @JavascriptInterface
    public void keepAwake(boolean on) { act.keepAwake(on); }

    @JavascriptInterface
    public void copy(final String text) {
        act.runOnUiThread(() -> {
            ClipboardManager cm = (ClipboardManager) act.getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("Werkboek reservekopie", text));
            Toast.makeText(act, "Reservekopie gekopieerd", Toast.LENGTH_SHORT).show();
        });
    }
}
