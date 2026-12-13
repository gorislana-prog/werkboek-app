package be.werkboek.app;

import android.app.Activity;
import android.app.KeyguardManager;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** Schermvullende weergave van een wekker, ook boven het vergrendelscherm. */
public class AlarmActivity extends Activity {

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
            KeyguardManager km = (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
            if (km != null) km.requestDismissKeyguard(this, null);
        } else {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                    | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(Color.parseColor("#2E2560"));

        final String label = getIntent().getStringExtra("label");
        final boolean sound = getIntent().getBooleanExtra("sound", true);
        final int notifId = getIntent().getIntExtra("notifId", 0);

        String les = "", line = "";
        try {
            JSONObject o = new JSONObject(getSharedPreferences(Scheduler.PREFS, MODE_PRIVATE).getString("schedule", "{}"));
            int n = o.optInt("les", 0);
            String idea = o.optString("idea", "");
            if (idea.isEmpty() && n > 0) {
                JSONObject t = new JSONObject(getSharedPreferences(Scheduler.PREFS, MODE_PRIVATE).getString("titles", "{}"));
                idea = t.optString(String.valueOf(n), "");
            }
            if (n > 0) les = "Les " + n;
            line = idea;
        } catch (Exception ignored) { }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER);
        root.setBackgroundColor(Color.parseColor("#2E2560"));
        int p = dp(28);
        root.setPadding(p, p, p, p);

        TextView what = text(label == null || label.isEmpty() ? "Tijd om te oefenen" : label, 30, "#F4F0FF");
        TextView l = text(les, 18, "#FF9F7A");
        TextView idea = text(line, 22, "#F4F0FF");
        idea.setPadding(0, dp(18), 0, dp(28));
        root.addView(l);
        root.addView(what);
        root.addView(idea);

        Button done = button("Gedaan", "#FF9F7A", "#2A1408");
        done.setOnClickListener(v -> { clear(notifId); finish(); });
        Button snooze = button("Over 10 minuten", "#3D3375", "#F4F0FF");
        snooze.setOnClickListener(v -> {
            clear(notifId);
            Scheduler.snooze(this, label, sound);
            finish();
        });
        Button open = button("Open de app", "#3D3375", "#F4F0FF");
        open.setOnClickListener(v -> {
            clear(notifId);
            Intent i = new Intent(this, MainActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
        });
        root.addView(done);
        root.addView(snooze);
        root.addView(open);
        setContentView(root);
    }

    private void clear(int id) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) { if (id != 0) nm.cancel(id); }
    }

    private TextView text(String s, int sp, String color) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(Color.parseColor(color));
        t.setGravity(Gravity.CENTER);
        return t;
    }

    private Button button(String s, String bg, String fg) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        b.setTextColor(Color.parseColor(fg));
        b.setBackgroundColor(Color.parseColor(bg));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(56));
        lp.topMargin = dp(10);
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
}
