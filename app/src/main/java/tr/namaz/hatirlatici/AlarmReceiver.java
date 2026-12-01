package tr.namaz.hatirlatici;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Alarm çaldığında bildirimi / sabah ezanını başlatır ve sıradaki alarmı kurar. */
public class AlarmReceiver extends BroadcastReceiver {
    public static final String ACTION_FIRE = "tr.namaz.hatirlatici.FIRE";

    @Override
    public void onReceive(Context c, Intent i) {
        if (!ACTION_FIRE.equals(i.getAction())) return;

        long time = i.getLongExtra("time", 0);
        int type = i.getIntExtra("type", 0);
        int prayer = i.getIntExtra("prayer", 0);
        String title = i.getStringExtra("title");
        String text = i.getStringExtra("text");

        // Telefon kapalıyken kaçırılan eski hatırlatmaları gösterme
        boolean fresh = System.currentTimeMillis() - time < 10 * 60 * 1000L;

        if (fresh && title != null) {
            boolean ezan = type == Scheduler.TYPE_START && prayer == 0 && Prefs.fajrEzan(c);
            if (ezan) {
                Intent s = new Intent(c, EzanService.class).putExtra("title", title).putExtra("text", text);
                try {
                    if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(s);
                    else c.startService(s);
                } catch (Exception e) {
                    // Sistem ön plan servisine izin vermezse en azından bildirim göster
                    Notifier.show(c, 100, title, text);
                }
            } else if (type != Scheduler.TYPE_START || Prefs.notifyStart(c)) {
                Notifier.show(c, 100 + prayer * 10 + type, title, text);
            }
        }

        Scheduler.scheduleNext(c, Math.max(time, 1));
    }
}
