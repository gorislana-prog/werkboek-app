package be.werkboek.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Toont de officiële lespagina van lessen.acim.org in de app, met bronvermelding. */
public class ReaderActivity extends Activity {
    static final String HOST = "lessen.acim.org";
    private WebView web;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.parseColor("#2E2560"));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.parseColor("#2E2560"));
        int pad = dp(10);
        bar.setPadding(pad, pad / 2, pad / 2, pad / 2);

        TextView src = new TextView(this);
        src.setText("Bron: lessen.acim.org · © Foundation for Inner Peace");
        src.setTextColor(Color.parseColor("#F4F0FF"));
        src.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        bar.addView(src, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        Button close = new Button(this);
        close.setText("Terug naar de app");
        close.setAllCaps(false);
        close.setOnClickListener(v -> finish());
        bar.addView(close);
        root.addView(bar);

        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (HOST.equals(u.getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                final int les = lessonOf(url);
                if (les < 1) return;
                view.evaluateJavascript(
                        "(function(){var h=document.querySelector('h1');var t=(h&&h.innerText)||document.title||'';return t.trim();})()",
                        value -> saveTitle(les, value));
            }
        });
        root.addView(web, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(root);

        String url = getIntent().getStringExtra("url");
        web.loadUrl(url != null ? url : "https://" + HOST + "/nl/chapters/wb-intro");
    }

    static int lessonOf(String url) {
        Matcher m = Pattern.compile("/chapters/lesson-(\\d+)").matcher(url == null ? "" : url);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }

    private void saveTitle(int les, String jsValue) {
        try {
            String t = new JSONArray("[" + jsValue + "]").getString(0);
            int bar = t.indexOf(" | ");
            if (bar > 0) t = t.substring(0, bar);
            t = t.replaceFirst("^(Les|Lesson)\\s*\\d+\\s*[:.\\-–]?\\s*", "").trim();
            if (t.isEmpty() || t.length() > 400) return;
            SharedPreferences p = getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE);
            JSONObject o = new JSONObject(p.getString("titles", "{}"));
            o.put(String.valueOf(les), t);
            p.edit().putString("titles", o.toString()).apply();
        } catch (Exception ignored) { }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }
}
