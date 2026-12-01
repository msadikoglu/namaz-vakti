package tr.namaz.hatirlatici;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * Namaz vakti hesaplama (Diyanet İşleri Başkanlığı yöntemi):
 * İmsak 18°, Yatsı 17°, İkindi asr-ı evvel (gölge 1x),
 * temkinler: Güneş -7 dk, Öğle +5 dk, İkindi +4 dk, Akşam +7 dk.
 * İnternet gerektirmez; tamamen cihazda hesaplanır.
 */
public final class PrayerCalc {

    public static final int IMSAK = 0, GUNES = 1, OGLE = 2, IKINDI = 3, AKSAM = 4, YATSI = 5;
    public static final String[] NAMES = {"İmsak", "Güneş", "Öğle", "İkindi", "Akşam", "Yatsı"};

    private static final double FAJR_ANGLE = 18.0;
    private static final double ISHA_ANGLE = 17.0;
    private static final double RISE_SET_ANGLE = 0.833;
    /** Diyanet temkin süreleri (dakika): İmsak, Güneş, Öğle, İkindi, Akşam, Yatsı */
    private static final int[] TEMKIN = {0, -7, 5, 4, 7, 0};

    private PrayerCalc() {}

    /**
     * Verilen yerel tarih için altı vakti epoch milisaniye olarak döndürür
     * (dakikaya yuvarlanmış). month: 1-12.
     */
    public static long[] compute(int year, int month, int day, double lat, double lng) {
        double jd = julian(year, month, day) - lng / (15.0 * 24.0);

        double[] t = {5, 6, 12, 13, 18, 18};
        for (int iter = 0; iter < 3; iter++) {
            double[] p = new double[6];
            p[IMSAK] = sunAngleTime(jd, lat, FAJR_ANGLE, t[IMSAK], true);
            p[GUNES] = sunAngleTime(jd, lat, RISE_SET_ANGLE, t[GUNES], true);
            p[OGLE] = midDay(jd, t[OGLE]);
            p[IKINDI] = asrTime(jd, lat, 1.0, t[IKINDI]);
            p[AKSAM] = sunAngleTime(jd, lat, RISE_SET_ANGLE, t[AKSAM], false);
            p[YATSI] = sunAngleTime(jd, lat, ISHA_ANGLE, t[YATSI], false);
            t = p;
        }

        Calendar c = Calendar.getInstance(TimeZone.getTimeZone("UTC"));
        c.clear();
        c.set(year, month - 1, day, 0, 0, 0);
        long utcMidnight = c.getTimeInMillis();

        long[] out = new long[6];
        for (int i = 0; i < 6; i++) {
            double utcHours = t[i] - lng / 15.0;
            long ms = utcMidnight + Math.round(utcHours * 3600000.0) + TEMKIN[i] * 60000L;
            out[i] = Math.round(ms / 60000.0) * 60000L;
        }
        return out;
    }

    /** Cihazın yerel takvimindeki bir gün için vakitler. */
    public static long[] computeFor(Calendar localDay, double lat, double lng) {
        return compute(localDay.get(Calendar.YEAR), localDay.get(Calendar.MONTH) + 1,
                localDay.get(Calendar.DAY_OF_MONTH), lat, lng);
    }

    // ---- astronomi ----

    private static double julian(int y, int m, int d) {
        if (m <= 2) { y -= 1; m += 12; }
        double a = Math.floor(y / 100.0);
        double b = 2 - a + Math.floor(a / 4.0);
        return Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + d + b - 1524.5;
    }

    /** [0] = deklinasyon (derece), [1] = zaman denklemi (saat) */
    private static double[] sunPosition(double jd) {
        double dd = jd - 2451545.0;
        double g = fixAngle(357.529 + 0.98560028 * dd);
        double q = fixAngle(280.459 + 0.98564736 * dd);
        double l = fixAngle(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g));
        double e = 23.439 - 0.00000036 * dd;
        double ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0;
        double eqt = q / 15.0 - fixHour(ra);
        double decl = darcsin(dsin(e) * dsin(l));
        return new double[]{decl, eqt};
    }

    private static double midDay(double jd, double t) {
        double eqt = sunPosition(jd + t / 24.0)[1];
        return fixHour(12 - eqt);
    }

    private static double sunAngleTime(double jd, double lat, double angle, double t, boolean ccw) {
        double decl = sunPosition(jd + t / 24.0)[0];
        double noon = midDay(jd, t);
        double cos = (-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat));
        cos = Math.max(-1, Math.min(1, cos));
        double tt = darccos(cos) / 15.0;
        return noon + (ccw ? -tt : tt);
    }

    private static double asrTime(double jd, double lat, double factor, double t) {
        double decl = sunPosition(jd + t / 24.0)[0];
        double angle = -darccot(factor + dtan(Math.abs(lat - decl)));
        return sunAngleTime(jd, lat, angle, t, false);
    }

    private static double dsin(double d) { return Math.sin(Math.toRadians(d)); }
    private static double dcos(double d) { return Math.cos(Math.toRadians(d)); }
    private static double dtan(double d) { return Math.tan(Math.toRadians(d)); }
    private static double darcsin(double x) { return Math.toDegrees(Math.asin(x)); }
    private static double darccos(double x) { return Math.toDegrees(Math.acos(x)); }
    private static double darctan2(double y, double x) { return Math.toDegrees(Math.atan2(y, x)); }
    private static double darccot(double x) { return Math.toDegrees(Math.atan(1.0 / x)); }
    private static double fixAngle(double a) { a = a - 360.0 * Math.floor(a / 360.0); return a < 0 ? a + 360 : a; }
    private static double fixHour(double a) { a = a - 24.0 * Math.floor(a / 24.0); return a < 0 ? a + 24 : a; }
}
