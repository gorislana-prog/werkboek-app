package be.werkboek.app;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.WindowManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Notify.createChannels(this);
        getWindow().setStatusBarColor(Color.parseColor("#2E2560"));

        web = new WebView(this);
        WebSettings ws = web.getSettings();
        ws.setJavaScriptEnabled(true);
        ws.setDomStorageEnabled(true);
        ws.setMediaPlaybackRequiresUserGesture(false);
        ws.setAllowFileAccess(true);
        ws.setSupportMultipleWindows(false);
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                String sc = u.getScheme();
                if (ReaderActivity.HOST.equals(u.getHost())) {
                    Intent r = new Intent(MainActivity.this, ReaderActivity.class);
                    r.putExtra("url", u.toString());
                    startActivity(r);
                    return true;
                }
                if ("http".equals(sc) || "https".equals(sc)) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception ignored) { }
                    return true;
                }
                return false;
            }
        });
        web.addJavascriptInterface(new Bridge(this), "Android");
        setContentView(web);
        if (savedInstanceState != null) web.restoreState(savedInstanceState);
        else web.loadUrl("file:///android_asset/index.html");

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 1);
        }
        Scheduler.scheduleAll(this);
        askFullScreen();
    }

    private void askFullScreen() {
        if (Build.VERSION.SDK_INT < 34) return;
        android.app.NotificationManager nm = getSystemService(android.app.NotificationManager.class);
        if (nm == null || nm.canUseFullScreenIntent()) return;
        android.content.SharedPreferences p = getSharedPreferences(Scheduler.PREFS, MODE_PRIVATE);
        if (p.getBoolean("askedFullScreen", false)) return;
        p.edit().putBoolean("askedFullScreen", true).apply();
        android.widget.Toast.makeText(this, "Sta meldingen op volledig scherm toe, zodat wekkers op je scherm verschijnen.", android.widget.Toast.LENGTH_LONG).show();
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                    Uri.parse("package:" + getPackageName())));
        } catch (Exception ignored) { }
    }

    @Override
    protected void onResume() {
        super.onResume();
        pushTitles();
    }

    void pushTitles() {
        runOnUiThread(() -> {
            String t = getSharedPreferences(Scheduler.PREFS, MODE_PRIVATE).getString("titles", "{}");
            web.evaluateJavascript("window.onTitles&&window.onTitles(" + t + ")", null);
        });
    }

    void ensureTitles(int les) {
        TitleFetcher.ensure(this, les, this::pushTitles, this::fetchViaWebView);
        TitleFetcher.ensure(this, les + 1, this::pushTitles, this::fetchViaWebView);
    }

    /** Tweede manier: de lespagina onzichtbaar laden in een echte browserweergave en de titel uitlezen. */
    void fetchViaWebView(final int les) {
        runOnUiThread(() -> {
            if (TitleFetcher.has(this, les)) { pushTitles(); return; }
            final WebView hidden = new WebView(this);
            hidden.getSettings().setJavaScriptEnabled(true);
            hidden.getSettings().setDomStorageEnabled(true);
            final boolean[] done = {false};
            hidden.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    if (done[0]) return;
                    view.evaluateJavascript(ReaderActivity.TITLE_JS, value -> {
                        try {
                            String t = TitleFetcher.cleanTitle(new org.json.JSONArray("[" + value + "]").getString(0));
                            if (!t.isEmpty()) {
                                done[0] = true;
                                TitleFetcher.save(MainActivity.this, les, t);
                                TitleFetcher.status(MainActivity.this, "ok");
                                pushTitles();
                                hidden.destroy();
                            } else {
                                TitleFetcher.status(MainActivity.this, "Titel niet gevonden op de pagina");
                            }
                        } catch (Exception e) {
                            TitleFetcher.status(MainActivity.this, "Fout bij uitlezen: " + e.getMessage());
                        }
                    });
                }
            });
            hidden.loadUrl("https://" + ReaderActivity.HOST + "/nl/chapters/lesson-" + les);
        });
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    void keepAwake(final boolean on) {
        runOnUiThread(() -> {
            if (on) getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        });
    }
}
