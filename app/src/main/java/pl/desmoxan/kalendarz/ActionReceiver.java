package pl.desmoxan.kalendarz;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** Przyciski "Wzięta" / "Pomiń" w powiadomieniu. */
public class ActionReceiver extends BroadcastReceiver {

    static final String TAKE = "pl.desmoxan.kalendarz.TAKE";
    static final String SKIP = "pl.desmoxan.kalendarz.SKIP";

    @Override
    public void onReceive(Context c, Intent i) {
        int day = i.getIntExtra("day", -1);
        int id = i.getIntExtra("id", -1);
        Plan plan = new Plan(c);
        if (TAKE.equals(i.getAction())) {
            plan.take(day, id);
            Toast.makeText(c, "Zapisano: tabletka wzięta", Toast.LENGTH_SHORT).show();
        } else if (SKIP.equals(i.getAction())) {
            int m = plan.moveToEnd(day, id);
            if (m >= 0) Toast.makeText(c, "Przesunięto na " + Plan.hm(m), Toast.LENGTH_SHORT).show();
        }
        AlarmScheduler.afterAction(c);
    }
}
