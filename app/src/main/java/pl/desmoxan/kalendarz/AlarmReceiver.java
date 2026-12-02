package pl.desmoxan.kalendarz;

import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Odbiera alarm systemowy i uruchamia dzwonienie. */
public class AlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent i) {
        String a = i.getAction();
        if (AlarmScheduler.ACTION_TEST.equals(a)) {
            startRinging(c, -1, -1);
            return;
        }
        if (!AlarmScheduler.ACTION_FIRE.equals(a)) {
            AlarmScheduler.reschedule(c);
            return;
        }
        int day = i.getIntExtra("day", -1);
        int id = i.getIntExtra("id", -1);
        long at = i.getLongExtra("at", 0L);
        Plan plan = new Plan(c);
        if (plan.getStart() != null && day >= 0 && day < Plan.DAYS) {
            Plan.Dose x = plan.getDay(day).byId(id);
            if (x != null && x.s == Plan.PLANNED) startRinging(c, day, id);
        }
        AlarmScheduler.reschedule(c, Math.max(System.currentTimeMillis(), at));
    }

    private static void startRinging(Context c, int day, int id) {
        Intent s = new Intent(c, AlarmService.class).putExtra("day", day).putExtra("id", id);
        try {
            c.startForegroundService(s);
        } catch (Exception e) {
            // awaryjnie: samo powiadomienie
            Notifs.ensureChannel(c);
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm != null) nm.notify(Notifs.ID, Notifs.build(c, day, id, true));
        }
    }
}
