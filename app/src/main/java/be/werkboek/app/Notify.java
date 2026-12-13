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
    static final String CH_ALARM = "wekker", CH_REMIND = "herinnering", CH_TIMER = "timer";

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

        nm.createNotificationChannel(a);
        nm.createNotificationChannel(r);
        nm.createNotificationChannel(t);
    }

    static void show(Context c, String type, String title) {
        createChannels(c);
        String body = "";
        try {
            String raw = c.getSharedPreferences(Scheduler.PREFS, Context.MODE_PRIVATE).getString("schedule", null);
            if (raw != null) {
                JSONObject o = new JSONObject(raw);
                String idea = o.optString("idea", "");
                int les = o.optInt("les", 0);
                body = (les > 0 ? "Les " + les : "") + (idea.isEmpty() ? "" : ": " + idea);
            }
        } catch (Exception ignored) { }

        String ch = "timer".equals(type) ? CH_TIMER : "hourly".equals(type) ? CH_REMIND : CH_ALARM;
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
                .setCategory(CH_ALARM.equals(ch) ? Notification.CATEGORY_ALARM : Notification.CATEGORY_REMINDER);
        int id = "timer".equals(type) ? 3 : "hourly".equals(type) ? 2 : (int) (System.currentTimeMillis() % 100000) + 10;
        try {
            c.getSystemService(NotificationManager.class).notify(id, b.build());
        } catch (SecurityException ignored) { }
    }
}
