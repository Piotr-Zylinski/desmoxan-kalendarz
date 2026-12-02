package pl.desmoxan.kalendarz;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;

final class Notifs {

    static final String CHANNEL = "alarm_tabletki";
    static final int ID = 1001;

    private Notifs() {
    }

    static void ensureChannel(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel ch = new NotificationChannel(CHANNEL, "Alarm – tabletki",
                NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Alarm o godzinie przyjęcia tabletki Desmoxan");
        ch.setSound(null, null); // dzwiek gra AlarmService (w petli, jak budzik)
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(ch);
    }

    /**
     * @param ringing true = powiadomienie trwajace z pelnoekranowym alarmem,
     *                false = zwykle przypomnienie (po wyciszeniu alarmu)
     */
    static Notification build(Context c, int day, int id, boolean ringing) {
        String title;
        String text;
        boolean test = day < 0;
        if (test) {
            title = "Test alarmu";
            text = "Alarm działa poprawnie.";
        } else {
            Plan plan = new Plan(c);
            Plan.Day d = plan.getDay(day);
            Plan.Dose x = d.byId(id);
            title = "Czas na tabletkę Desmoxan";
            text = x == null ? "" : "Godz. " + Plan.hm(x.m) + " – tabletka "
                    + Plan.ordinal(d, x) + " z " + Plan.COUNTS[day];
        }

        Intent full = new Intent(c, AlarmActivity.class)
                .putExtra("day", day).putExtra("id", id)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_NO_USER_ACTION);
        PendingIntent fpi = PendingIntent.getActivity(c, 10, full,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(fpi)
                .setOngoing(ringing)
                .setAutoCancel(false);
        if (ringing) b.setFullScreenIntent(fpi, true);

        if (!test) {
            PendingIntent take = PendingIntent.getBroadcast(c, 11,
                    new Intent(c, ActionReceiver.class).setAction(ActionReceiver.TAKE)
                            .putExtra("day", day).putExtra("id", id),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            PendingIntent skip = PendingIntent.getBroadcast(c, 12,
                    new Intent(c, ActionReceiver.class).setAction(ActionReceiver.SKIP)
                            .putExtra("day", day).putExtra("id", id),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            b.addAction(new Notification.Action.Builder((Icon) null, "✓ Wzięta", take).build());
            b.addAction(new Notification.Action.Builder((Icon) null, "Pomiń → na koniec dnia", skip).build());
        }
        return b.build();
    }
}
