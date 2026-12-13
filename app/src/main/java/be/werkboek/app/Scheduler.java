package be.werkboek.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Calendar;

/** Plant de wekkers, de herinneringen doorheen de dag en de timer met AlarmManager. */
public class Scheduler {
    static final String PREFS = "werkboek";
    static final int ALARM_BASE = 1000, MAX_ALARMS = 40, HOURLY = 2000, TIMER = 3000, SNOOZE = 4000;

    static PendingIntent pi(Context c, int code, String type, String label) { return pi(c, code, type, label, true); }

    static PendingIntent pi(Context c, int code, String type, String label, boolean sound) {
        Intent i = new Intent(c, AlarmReceiver.class);
        i.putExtra("type", type);
        i.putExtra("label", label);
        i.putExtra("sound", sound);
        return PendingIntent.getBroadcast(c, code, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static boolean canExact(AlarmManager am) {
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
    }

    static void scheduleAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        for (int k = 0; k < MAX_ALARMS; k++) am.cancel(pi(c, ALARM_BASE + k, "alarm", ""));
        am.cancel(pi(c, HOURLY, "hourly", ""));
        String raw = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("schedule", null);
        if (raw == null) return;
        try {
            JSONObject o = new JSONObject(raw);
            JSONArray alarms = o.optJSONArray("alarms");
            if (alarms != null) {
                for (int k = 0; k < alarms.length() && k < MAX_ALARMS; k++) {
                    JSONObject a = alarms.getJSONObject(k);
                    if (!a.optBoolean("on", true)) continue;
                    int m = toMin(a.optString("time", "07:30"));
                    long when = nextAt(m);
                    String label = a.optString("label", "");
                    if (label.isEmpty()) label = "Tijd om te oefenen";
                    PendingIntent p = pi(c, ALARM_BASE + k, "alarm", label, a.optBoolean("sound", true));
                    if (canExact(am)) {
                        Intent open = new Intent(c, MainActivity.class);
                        PendingIntent show = PendingIntent.getActivity(c, 0, open, PendingIntent.FLAG_IMMUTABLE);
                        am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, show), p);
                    } else {
                        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
                    }
                }
            }
            JSONObject h = o.optJSONObject("hourly");
            if (h != null && h.optBoolean("on", false)) {
                long when = nextHourly(h.optInt("every", 60), toMin(h.optString("from", "08:00")), toMin(h.optString("to", "21:00")));
                PendingIntent p = pi(c, HOURLY, "hourly", "Herhaal de gedachte van vandaag", h.optBoolean("sound", true));
                if (canExact(am)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
            }
        } catch (Exception ignored) { }
    }

    static int toMin(String t) {
        try {
            String[] p = t.split(":");
            return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        } catch (Exception e) { return 480; }
    }

    /** Eerstvolgende keer dat de klok op minuut m van de dag staat, minstens 30 s vanaf nu. */
    static long nextAt(int m) {
        Calendar cal = Calendar.getInstance();
        long now = cal.getTimeInMillis();
        cal.set(Calendar.HOUR_OF_DAY, m / 60);
        cal.set(Calendar.MINUTE, m % 60);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (cal.getTimeInMillis() <= now + 30000) cal.add(Calendar.DAY_OF_YEAR, 1);
        return cal.getTimeInMillis();
    }

    static long nextHourly(int every, int from, int to) {
        if (every <= 0) every = 60;
        Calendar cal = Calendar.getInstance();
        long now = cal.getTimeInMillis();
        int cur = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        int next = (cur / every + 1) * every;
        if (next < from) next = from;
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (next > to || next >= 1440) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
            next = from;
        }
        cal.set(Calendar.HOUR_OF_DAY, next / 60);
        cal.set(Calendar.MINUTE, next % 60);
        if (cal.getTimeInMillis() <= now) cal.add(Calendar.DAY_OF_YEAR, 1);
        return cal.getTimeInMillis();
    }

    static void setTimer(Context c, int seconds) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long when = System.currentTimeMillis() + seconds * 1000L;
        PendingIntent p = pi(c, TIMER, "timer", "De meditatietijd is om");
        if (canExact(am)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
    }

    static void snooze(Context c, String label, boolean sound) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        long when = System.currentTimeMillis() + 10 * 60 * 1000L;
        PendingIntent p = pi(c, SNOOZE, "alarm", label == null ? "Tijd om te oefenen" : label, sound);
        if (canExact(am)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, p);
    }

    static void cancelTimer(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        am.cancel(pi(c, TIMER, "timer", ""));
    }
}
