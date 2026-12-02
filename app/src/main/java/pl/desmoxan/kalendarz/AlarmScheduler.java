package pl.desmoxan.kalendarz;

import android.app.AlarmManager;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Ustawia w systemie jeden alarm - na najblizsza zaplanowana tabletke. */
public final class AlarmScheduler {

    public static final String ACTION_FIRE = "pl.desmoxan.kalendarz.FIRE";
    public static final String ACTION_TEST = "pl.desmoxan.kalendarz.TEST";

    private AlarmScheduler() {
    }

    public static void reschedule(Context c) {
        reschedule(c, System.currentTimeMillis());
    }

    public static void reschedule(Context c, long after) {
        Plan plan = new Plan(c);
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION_FIRE);
        Plan.Next n = plan.findNext(after);
        if (n == null) {
            PendingIntent old = PendingIntent.getBroadcast(c, 0, i,
                    PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
            if (old != null) {
                am.cancel(old);
                old.cancel();
            }
            return;
        }
        i.putExtra("day", n.day).putExtra("id", n.id).putExtra("at", n.at);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        setExact(c, am, n.at, pi);
    }

    /** Alarm testowy za kilka sekund. */
    public static void scheduleTest(Context c, long inMillis) {
        AlarmManager am = c.getSystemService(AlarmManager.class);
        if (am == null) return;
        Intent i = new Intent(c, AlarmReceiver.class).setAction(ACTION_TEST);
        PendingIntent pi = PendingIntent.getBroadcast(c, 5, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        setExact(c, am, System.currentTimeMillis() + inMillis, pi);
    }

    private static void setExact(Context c, AlarmManager am, long at, PendingIntent pi) {
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            return;
        }
        PendingIntent show = PendingIntent.getActivity(c, 1, new Intent(c, MainActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        am.setAlarmClock(new AlarmManager.AlarmClockInfo(at, show), pi);
    }

    /** Wspolne zakonczenie akcji: wycisz alarm, usun powiadomienie, ustaw kolejny alarm. */
    public static void afterAction(Context c) {
        c.stopService(new Intent(c, AlarmService.class));
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm != null) nm.cancel(Notifs.ID);
        reschedule(c);
    }
}
