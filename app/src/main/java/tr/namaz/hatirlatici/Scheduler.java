package tr.namaz.hatirlatici;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Hatırlatma olaylarını üretir ve sıradaki olay için tam zamanlı alarm kurar.
 * Her alarm çaldığında bir sonraki kurulur (zincir).
 */
public final class Scheduler {
    private Scheduler() {}

    public static final int TYPE_START = 0, TYPE_WARN30 = 1, TYPE_WARN15 = 2;

    /** Beş vakit: Sabah, Öğle, İkindi, Akşam, Yatsı */
    public static final String[] PRAYERS = {"Sabah", "Öğle", "İkindi", "Akşam", "Yatsı"};
    /** Her namazın girdiği vakit (PrayerCalc indeksi) */
    private static final int[] START_IDX = {PrayerCalc.IMSAK, PrayerCalc.OGLE, PrayerCalc.IKINDI, PrayerCalc.AKSAM, PrayerCalc.YATSI};
    /** Her namazın çıktığı vakit; Yatsı ertesi günün İmsak'ında çıkar */
    private static final int[] END_IDX = {PrayerCalc.GUNES, PrayerCalc.IKINDI, PrayerCalc.AKSAM, PrayerCalc.YATSI, PrayerCalc.IMSAK};
    private static final String[] END_LABEL = {"Güneş doğuşu", "İkindi", "Akşam", "Yatsı", "İmsak"};

    public static final class Event {
        public long time;
        public int type;
        public int prayer;
        public String title;
        public String text;
    }

    static String hm(long t) {
        return new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date(t));
    }

    /** Dünden yarına kadar tüm olayları (ayarlara göre süzülmüş) üretir. */
    public static List<Event> buildEvents(Context c) {
        double lat = Prefs.lat(c), lng = Prefs.lng(c);
        boolean start = Prefs.notifyStart(c), w30 = Prefs.warn30(c), w15 = Prefs.warn15(c), ezan = Prefs.fajrEzan(c);

        List<Event> list = new ArrayList<>();
        for (int offset = -1; offset <= 1; offset++) {
            Calendar day = Calendar.getInstance();
            day.add(Calendar.DAY_OF_MONTH, offset);
            long[] t = PrayerCalc.computeFor(day, lat, lng);
            Calendar next = (Calendar) day.clone();
            next.add(Calendar.DAY_OF_MONTH, 1);
            long[] tNext = PrayerCalc.computeFor(next, lat, lng);

            for (int p = 0; p < 5; p++) {
                long begin = t[START_IDX[p]];
                long end = (p == 4) ? tNext[PrayerCalc.IMSAK] : t[END_IDX[p]];
                String endStr = hm(end);

                if (start || (p == 0 && ezan)) {
                    Event e = new Event();
                    e.time = begin; e.type = TYPE_START; e.prayer = p;
                    e.title = PRAYERS[p] + " namazı vakti girdi";
                    e.text = PRAYERS[p] + " " + hm(begin) + " · Vaktin çıkışı: " + endStr + " (" + END_LABEL[p] + ")";
                    list.add(e);
                }
                if (w30) list.add(warn(p, end, 30, endStr));
                if (w15) list.add(warn(p, end, 15, endStr));
            }
        }
        return list;
    }

    private static Event warn(int p, long end, int minutes, String endStr) {
        Event e = new Event();
        e.time = end - minutes * 60000L;
        e.type = minutes == 30 ? TYPE_WARN30 : TYPE_WARN15;
        e.prayer = p;
        e.title = PRAYERS[p] + " namazının çıkmasına " + minutes + " dk kaldı";
        e.text = "Vakit " + endStr + "'de çıkıyor (" + END_LABEL[p] + "). Kılmadıysan şimdi kıl.";
        return e;
    }

    /** afterMillis'ten sonraki ilk olay (yoksa null). */
    public static Event nextEvent(Context c, long afterMillis) {
        Event best = null;
        for (Event e : buildEvents(c)) {
            if (e.time > afterMillis && (best == null || e.time < best.time
                    || (e.time == best.time && e.type < best.type))) {
                best = e;
            }
        }
        return best;
    }

    /**
     * Alarmı "çalar saat" önceliğiyle kurar (Doze ve üretici pil tasarrufu bu tür alarmları en son durdurur).
     * Tam zamanlı alarm izni yoksa yaklaşık alarma düşer. Dönüş: tam zamanlı kurulduysa true.
     */
    static boolean setAlarm(Context c, long time, PendingIntent pi) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        boolean exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms();
        try {
            if (exact) {
                PendingIntent show = PendingIntent.getActivity(c, 3, new Intent(c, MainActivity.class),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                am.setAlarmClock(new AlarmManager.AlarmClockInfo(time, show), pi);
                return true;
            }
        } catch (SecurityException ignored) {
            // izin bu arada geri alınmış olabilir
        }
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time, pi);
        return false;
    }

    /** 1 dakika sonrası için test hatırlatması kurar (gerçek hatırlatmalarla aynı yoldan geçer). */
    public static void scheduleTest(Context c) {
        long t = System.currentTimeMillis() + 60_000L;
        Intent i = new Intent(c, AlarmReceiver.class).setAction(AlarmReceiver.ACTION_TEST)
                .putExtra("time", t);
        PendingIntent pi = PendingIntent.getBroadcast(c, 7, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        setAlarm(c, t, pi);
    }

    public static void scheduleFromNow(Context c) {
        scheduleNext(c, System.currentTimeMillis());
    }

    public static void scheduleNext(Context c, long afterMillis) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(c, AlarmReceiver.class).setAction(AlarmReceiver.ACTION_FIRE);
        Event e = nextEvent(c, afterMillis);
        if (e == null) {
            am.cancel(PendingIntent.getBroadcast(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
            Prefs.setNextInfo(c, "Tüm hatırlatmalar kapalı");
            return;
        }
        i.putExtra("time", e.time).putExtra("type", e.type).putExtra("prayer", e.prayer)
                .putExtra("title", e.title).putExtra("text", e.text);
        PendingIntent pi = PendingIntent.getBroadcast(c, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        boolean exact = setAlarm(c, e.time, pi);

        String day = new SimpleDateFormat("d MMM", new Locale("tr")).format(new Date(e.time));
        Prefs.setNextInfo(c, "Sonraki hatırlatma: " + day + " " + hm(e.time) + " — " + e.title
                + (exact ? "" : "\n(Tam zamanlı alarm izni yok, birkaç dk gecikebilir)"));
    }
}
