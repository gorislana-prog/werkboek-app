package be.werkboek.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AlarmReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)
                || "android.intent.action.MY_PACKAGE_REPLACED".equals(action)
                || "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED".equals(action)) {
            Scheduler.scheduleAll(c);
            return;
        }
        if ("be.werkboek.app.DONE".equals(action) || "be.werkboek.app.SNOOZE".equals(action)) {
            android.app.NotificationManager nm = c.getSystemService(android.app.NotificationManager.class);
            if (nm != null) nm.cancel(intent.getIntExtra("notifId", 0));
            if ("be.werkboek.app.SNOOZE".equals(action))
                Scheduler.snooze(c, intent.getStringExtra("label"), intent.getBooleanExtra("sound", true));
            return;
        }
        String type = intent.getStringExtra("type");
        String label = intent.getStringExtra("label");
        Notify.show(c, type == null ? "alarm" : type, label == null ? "Tijd om te oefenen" : label, intent.getBooleanExtra("sound", true));
        if (!"timer".equals(type)) Scheduler.scheduleAll(c);
    }
}
