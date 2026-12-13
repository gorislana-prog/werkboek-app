package be.werkboek.app;

import android.app.Activity;
import android.content.Intent;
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

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Toont de officiële lespagina van lessen.acim.org in de app, met bronvermelding. */
public class ReaderActivity extends Activity {
    static final String HOST = "lessen.acim.org";
    static final String TITLE_JS = "(function(){var m=document.querySelector('meta[property=\"og:title\"]');var t=m&&m.content;"
            + "if(!t||/^\\s*les\\s*\\d+\\s*$/i.test(t)){var h=document.querySelector('h2');t=h&&h.innerText;}return (t||'').trim();})()";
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
                        TITLE_JS,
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
            TitleFetcher.save(this, les, TitleFetcher.cleanTitle(new JSONArray("[" + jsValue + "]").getString(0)));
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
