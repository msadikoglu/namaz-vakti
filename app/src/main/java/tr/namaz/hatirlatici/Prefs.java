package tr.namaz.hatirlatici;

import android.content.Context;
import android.content.SharedPreferences;

/** Kullanıcı ayarları. */
public final class Prefs {
    private Prefs() {}

    private static SharedPreferences sp(Context c) {
        return c.getSharedPreferences("ayarlar", Context.MODE_PRIVATE);
    }

    // Konum (varsayılan: İstanbul)
    public static double lat(Context c) { return Double.parseDouble(sp(c).getString("lat", "41.010")); }
    public static double lng(Context c) { return Double.parseDouble(sp(c).getString("lng", "28.976")); }
    public static String place(Context c) { return sp(c).getString("place", "İstanbul"); }

    public static void setLocation(Context c, String place, double lat, double lng) {
        sp(c).edit().putString("place", place)
                .putString("lat", String.valueOf(lat))
                .putString("lng", String.valueOf(lng)).apply();
    }

    // Hatırlatma seçenekleri
    public static boolean notifyStart(Context c) { return sp(c).getBoolean("start", true); }
    public static boolean warn30(Context c) { return sp(c).getBoolean("w30", true); }
    public static boolean warn15(Context c) { return sp(c).getBoolean("w15", true); }
    public static boolean fajrEzan(Context c) { return sp(c).getBoolean("ezan", false); }

    public static void setBool(Context c, String key, boolean v) { sp(c).edit().putBoolean(key, v).apply(); }

    // Ezan ses dosyası (null = telefonun varsayılan alarm sesi)
    public static String ezanUri(Context c) { return sp(c).getString("ezanUri", null); }
    public static String ezanName(Context c) { return sp(c).getString("ezanName", null); }

    public static void setEzan(Context c, String uri, String name) {
        sp(c).edit().putString("ezanUri", uri).putString("ezanName", name).apply();
    }

    // Arayüzde gösterilecek "sonraki hatırlatma" bilgisi
    public static String nextInfo(Context c) { return sp(c).getString("next", ""); }
    public static void setNextInfo(Context c, String s) { sp(c).edit().putString("next", s).apply(); }

    // Son çalışan hatırlatma (sorun tespiti için)
    public static String lastFired(Context c) { return sp(c).getString("last", "Son çalışan: henüz yok"); }
    public static void setLastFired(Context c, String s) { sp(c).edit().putString("last", s).apply(); }
}
