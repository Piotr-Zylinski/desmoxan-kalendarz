package pl.desmoxan.kalendarz;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Po restarcie telefonu, aktualizacji aplikacji lub zmianie czasu - ustawia alarm ponownie. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        AlarmScheduler.reschedule(c);
    }
}
