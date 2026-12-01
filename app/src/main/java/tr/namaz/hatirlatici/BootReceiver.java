package tr.namaz.hatirlatici;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Telefon yeniden başladığında, saat/dilim değiştiğinde veya uygulama güncellendiğinde alarmı yeniden kurar. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent i) {
        Scheduler.scheduleFromNow(c);
    }
}
