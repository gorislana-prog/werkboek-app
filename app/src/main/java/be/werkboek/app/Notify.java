package be.werkboek.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;

import org.json.JSONObject;

public class Notify {
    static final String CH_ALARM = "wekker", CH_ALARM_STIL = "wekker_stil", CH_REMIND = "herinnering", CH_REMIND_STIL = "herinnering_stil", CH_TIMER = "timer";

    static void createChannels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        AudioAttributes alarmAttr = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
        AudioAttributes notifAttr = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();

        NotificationChannel a = new NotificationChannel(CH_ALARM, "Wekkers", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("Ochtend- en avondoefening en andere wekkers");
        a.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAttr);
        a.enableVibration(true);
        a.setVibrationPattern(new long[]{0, 600, 300, 600, 300, 600});

        NotificationChannel r = new NotificationChannel(CH_REMIND, "Herinneringen doorheen de dag", NotificationManager.IMPORTANCE_HIGH);
        r.setDescription("Korte herinnering om de gedachte van de les te herhalen");
        r.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION), notifAttr);
        r.enableVibration(true);

        NotificationChannel t = new NotificationChannel(CH_TIMER, "Meditatietimer", NotificationManager.IMPORTANCE_HIGH);
        t.setDescription("Melding als de timer klaar is");
        Uri tone = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        t.setSound(tone, notifAttr);
        t.enableVibration(true);

        NotificationChannel as = new NotificationChannel(CH_ALARM_STIL, "Wekkers zonder geluid", NotificationManager.IMPORTANCE_HIGH);
        as.setDescription("Wekkers die alleen op het scherm verschijnen");
        as.setSound(null, null);
        as.enableVibration(false);

        NotificationChannel rs = new NotificationChannel(CH_REMIND_STIL, "Herinneringen zonder geluid", NotificationManager.IMPORTANCE_HIGH);
        rs.setDescription("Herinneringen die alleen op het scherm verschijnen");
        rs.setSound(null, null);
        rs.enableVibration(false);

        nm.createNotificationChannel(as);
        nm.createNotificationChannel(rs);
        nm.createNotificationChannel(a);
        nm.createNotificationChannel(r);
        nm.createNotificationChannel(t);
    }

    static void show(Context c, String type, String title) { show(c, type, title, true); }

    static void show(Context c, String type, String title, boolean sound) {
        createChannels(c);
        String body = "";
        try {
            String raw = c.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE).getString("schedule", null);
            if (raw != null) {
                JSONObject o = new JSONObject(raw);
                String idea = o.optString("idea", "");
                int les = o.optInt("les", 0);
                if (idea.isEmpty() && les > 0) {
                    JSONObject t = new JSONObject(c.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE).getString("titles", "{}"));
                    idea = t.optString(String.valueOf(les), "");
                }
                body = (les > 0 ? "Les " + les : "") + (idea.isEmpty() ? "" : ": " + idea);
            }
        } catch (Exception ignored) { }

        boolean isAlarm = !"timer".equals(type) && !"hourly".equals(type);
        String ch = "timer".equals(type) ? CH_TIMER
                : "hourly".equals(type) ? (sound ? CH_REMIND : CH_REMIND_STIL)
                : (sound ? CH_ALARM : CH_ALARM_STIL);
        int id = "timer".equals(type) ? 3 : "hourly".equals(type) ? 2 : (int) (System.currentTimeMillis() % 100000) + 10;

        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 1, open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(c, ch)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setCategory(isAlarm ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER);

        if (isAlarm) {
            Intent done = new Intent(c, AlarmReceiver.class);
            done.setAction("be.werkboek.app.DONE");
            done.putExtra("notifId", id);
            Intent later = new Intent(c, AlarmReceiver.class);
            later.setAction("be.werkboek.app.SNOOZE");
            later.putExtra("notifId", id);
            later.putExtra("label", title);
            later.putExtra("sound", sound);
            b.addAction(new Notification.Action.Builder(null, "Gedaan",
                    PendingIntent.getBroadcast(c, id * 2, done, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
            b.addAction(new Notification.Action.Builder(null, "Over 10 min",
                    PendingIntent.getBroadcast(c, id * 2 + 1, later, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
        }

        Notification n = b.build();
        if (isAlarm && sound) n.flags |= Notification.FLAG_INSISTENT;
        try {
            c.getSystemService(NotificationManager.class).notify(id, n);
        } catch (SecurityException ignored) { }
    }
}
