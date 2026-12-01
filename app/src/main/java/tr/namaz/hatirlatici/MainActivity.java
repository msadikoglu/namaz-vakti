package tr.namaz.hatirlatici;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.provider.OpenableColumns;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {

    private static final int REQ_NOTIF = 1, REQ_LOCATION = 2, REQ_AUDIO = 3;
    private static final int GREEN = 0xFF1B5E20, GREEN_LIGHT = 0xFFE8F5E9, GREY = 0xFF616161;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView headerPlace, headerDate, headerNext, nextInfo, ezanLabel, permText;
    private final TextView[] timeViews = new TextView[6];
    private final LinearLayout[] rows = new LinearLayout[6];
    private Spinner citySpinner;
    private Button btnNotif, btnExact, btnBattery;

    private final Runnable ticker = new Runnable() {
        @Override public void run() { refreshTimes(); handler.postDelayed(this, 30_000); }
    };

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Notifier.createChannels(this);
        setTitle("Namaz Vakti Hatırlatıcı");
        setContentView(buildUi());

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
        }
        Scheduler.scheduleFromNow(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        Scheduler.scheduleFromNow(this);
        refreshAll();
        handler.post(ticker);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    // ------------------------------------------------------------------ arayüz

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    private LinearLayout card(LinearLayout parent, String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(12), dp(16), dp(12));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.WHITE);
        bg.setCornerRadius(dp(12));
        bg.setStroke(dp(1), 0xFFE0E0E0);
        c.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, dp(12), 0, 0);
        parent.addView(c, lp);
        if (title != null) {
            TextView t = text(title, 17, GREEN, true);
            t.setPadding(0, 0, 0, dp(6));
            c.addView(t);
        }
        return c;
    }

    private Button button(LinearLayout parent, String label, View.OnClickListener l) {
        Button btn = new Button(this);
        btn.setText(label);
        btn.setAllCaps(false);
        btn.setOnClickListener(l);
        parent.addView(btn, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return btn;
    }

    private CheckBox check(LinearLayout parent, String label, boolean value, String key) {
        CheckBox cb = new CheckBox(this);
        cb.setText(label);
        cb.setTextSize(15);
        cb.setChecked(value);
        cb.setOnCheckedChangeListener((v, isChecked) -> {
            Prefs.setBool(this, key, isChecked);
            Scheduler.scheduleFromNow(this);
            refreshAll();
        });
        parent.addView(cb);
        return cb;
    }

    private View buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF5F5F5);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(8), dp(14), dp(24));
        scroll.addView(root);

        // Başlık kartı
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable hbg = new GradientDrawable();
        hbg.setColor(GREEN);
        hbg.setCornerRadius(dp(14));
        header.setBackground(hbg);
        headerPlace = text("", 22, Color.WHITE, true);
        headerDate = text("", 14, 0xFFC8E6C9, false);
        headerNext = text("", 16, Color.WHITE, false);
        headerNext.setPadding(0, dp(8), 0, 0);
        header.addView(headerPlace);
        header.addView(headerDate);
        header.addView(headerNext);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        hlp.setMargins(0, dp(8), 0, 0);
        root.addView(header, hlp);

        // Bugünün vakitleri
        LinearLayout times = card(root, "Bugünün vakitleri");
        for (int i = 0; i < 6; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setPadding(dp(10), dp(8), dp(10), dp(8));
            TextView name = text(PrayerCalc.NAMES[i], 17, Color.BLACK, false);
            TextView time = text("--:--", 17, Color.BLACK, true);
            time.setGravity(Gravity.END);
            row.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
            row.addView(time, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            times.addView(row);
            rows[i] = row;
            timeViews[i] = time;
        }
        nextInfo = text("", 13, GREY, false);
        nextInfo.setPadding(0, dp(8), 0, 0);
        times.addView(nextInfo);

        // Konum
        LinearLayout loc = card(root, "Konum");
        citySpinner = new Spinner(this);
        String[] items = new String[Cities.NAMES.length + 1];
        items[0] = "— İl seç —";
        System.arraycopy(Cities.NAMES, 0, items, 1, Cities.NAMES.length);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, items);
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        citySpinner.setAdapter(ad);
        int idx = Cities.indexOf(Prefs.place(this));
        citySpinner.setSelection(idx >= 0 ? idx + 1 : 0, false);
        citySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                if (pos == 0) return;
                int i = pos - 1;
                if (Cities.NAMES[i].equals(Prefs.place(MainActivity.this))) return;
                Prefs.setLocation(MainActivity.this, Cities.NAMES[i], Cities.COORDS[i][0], Cities.COORDS[i][1]);
                Scheduler.scheduleFromNow(MainActivity.this);
                refreshAll();
            }
            @Override public void onNothingSelected(AdapterView<?> p) {}
        });
        loc.addView(citySpinner);
        button(loc, "📍 Konumumu kullan (GPS)", v -> useMyLocation());

        // Hatırlatmalar
        LinearLayout rem = card(root, "Hatırlatmalar");
        check(rem, "Vakit girince bildir", Prefs.notifyStart(this), "start");
        check(rem, "Vakit çıkmadan 30 dk önce bildir", Prefs.warn30(this), "w30");
        check(rem, "Vakit çıkmadan 15 dk önce bildir", Prefs.warn15(this), "w15");
        check(rem, "Sabah vaktinde bildirim sesi yerine ezan oku (isteğe bağlı)", Prefs.fajrEzan(this), "ezan");
        TextView hint = text("Tüm hatırlatmalar telefonun standart bildirim sesiyle gelir.\nVaktin çıkışı: Sabah → Güneş doğuşu, Öğle → İkindi, İkindi → Akşam, "
                + "Akşam → Yatsı, Yatsı → ertesi gün İmsak.", 13, GREY, false);
        hint.setPadding(0, dp(6), 0, 0);
        rem.addView(hint);

        // Ezan sesi
        LinearLayout ez = card(root, "Sabah ezanı sesi (sadece ezan seçeneği açıksa)");
        ezanLabel = text("", 14, Color.BLACK, false);
        ezanLabel.setPadding(0, 0, 0, dp(6));
        ez.addView(ezanLabel);
        button(ez, "🎵 Telefondan ezan ses dosyası seç", v -> pickAudio());
        button(ez, "Varsayılan alarm sesine dön", v -> {
            Prefs.setEzan(this, null, null);
            refreshAll();
        });
        LinearLayout testRow = new LinearLayout(this);
        testRow.setOrientation(LinearLayout.HORIZONTAL);
        Button test = new Button(this);
        test.setText("▶ Dene");
        test.setAllCaps(false);
        test.setOnClickListener(v -> {
            Intent s = new Intent(this, EzanService.class).putExtra("title", "Ezan denemesi")
                    .putExtra("text", "Sabah vaktinde böyle çalacak");
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(s); else startService(s);
        });
        Button stop = new Button(this);
        stop.setText("■ Durdur");
        stop.setAllCaps(false);
        stop.setOnClickListener(v -> startService(new Intent(this, EzanService.class).setAction(EzanService.ACTION_STOP)));
        testRow.addView(test, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        testRow.addView(stop, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        ez.addView(testRow);
        TextView ezHint = text("Ezan, alarm ses seviyesinde çalar (sessiz moddayken de). "
                + "Bildirimdeki \"Ezanı durdur\" ile susturabilirsin.", 13, GREY, false);
        ez.addView(ezHint);

        // İzinler
        LinearLayout perm = card(root, "İzinler ve güvenilirlik");
        permText = text("", 14, Color.BLACK, false);
        perm.addView(permText);
        btnNotif = button(perm, "Bildirim iznini ver", v -> {
            if (Build.VERSION.SDK_INT >= 33) {
                requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIF);
            }
        });
        btnExact = button(perm, "Tam zamanlı alarm iznini ver", v -> {
            if (Build.VERSION.SDK_INT >= 31) {
                startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + getPackageName())));
            }
        });
        btnBattery = button(perm, "Pil optimizasyonundan muaf tut", v -> {
            try {
                startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName())));
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
            }
        });

        button(perm, "🔔 Hatırlatmaları test et", v -> {
            Notifier.show(this, 91, "Bildirim testi", "Bu bildirimi görüyorsan bildirim izni tamam. "
                    + "1 dakika sonra ikinci bir test hatırlatması gelecek; uygulamayı kapatıp bekleyebilirsin.");
            Scheduler.scheduleTest(this);
            Toast.makeText(this, "1 dakika sonra test hatırlatması gelecek", Toast.LENGTH_LONG).show();
        });

        TextView foot = text("Vakitler Diyanet İşleri Başkanlığı yöntemiyle telefonda hesaplanır "
                + "(internet gerekmez). Diyanet takvimiyle ±1 dk fark olabilir.", 12, GREY, false);
        foot.setPadding(dp(4), dp(14), dp(4), 0);
        root.addView(foot);
        return scroll;
    }

    // ------------------------------------------------------------------ yenileme

    private void refreshAll() {
        refreshTimes();
        nextInfo.setText(Prefs.nextInfo(this) + "\n" + Prefs.lastFired(this));
        String name = Prefs.ezanName(this);
        ezanLabel.setText(name == null ? "Seçili ses: telefonun varsayılan alarm sesi" : "Seçili ses: " + name);
        refreshPermissions();
    }

    private void refreshTimes() {
        double lat = Prefs.lat(this), lng = Prefs.lng(this);
        Calendar today = Calendar.getInstance();
        long[] t = PrayerCalc.computeFor(today, lat, lng);
        Calendar tomorrow = (Calendar) today.clone();
        tomorrow.add(Calendar.DAY_OF_MONTH, 1);
        long[] tt = PrayerCalc.computeFor(tomorrow, lat, lng);
        long now = System.currentTimeMillis();

        headerPlace.setText(Prefs.place(this));
        headerDate.setText(new SimpleDateFormat("d MMMM yyyy, EEEE", new Locale("tr")).format(new Date()));

        // Şu anki vakit (Güneş–Öğle arası namaz vakti değildir)
        int current = -1;
        if (now >= t[PrayerCalc.IMSAK] && now < t[PrayerCalc.GUNES]) current = PrayerCalc.IMSAK;
        else if (now >= t[PrayerCalc.OGLE] && now < t[PrayerCalc.IKINDI]) current = PrayerCalc.OGLE;
        else if (now >= t[PrayerCalc.IKINDI] && now < t[PrayerCalc.AKSAM]) current = PrayerCalc.IKINDI;
        else if (now >= t[PrayerCalc.AKSAM] && now < t[PrayerCalc.YATSI]) current = PrayerCalc.AKSAM;
        else if (now >= t[PrayerCalc.YATSI] || now < t[PrayerCalc.IMSAK]) current = PrayerCalc.YATSI;

        for (int i = 0; i < 6; i++) {
            timeViews[i].setText(Scheduler.hm(t[i]));
            if (i == current) {
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(GREEN_LIGHT);
                bg.setCornerRadius(dp(8));
                rows[i].setBackground(bg);
            } else {
                rows[i].setBackground(null);
            }
        }

        // Sıradaki vakit ve kalan süre
        int nextIdx = -1;
        long nextTime = 0;
        for (int i = 0; i < 6; i++) {
            if (t[i] > now) { nextIdx = i; nextTime = t[i]; break; }
        }
        if (nextIdx < 0) { nextIdx = PrayerCalc.IMSAK; nextTime = tt[PrayerCalc.IMSAK]; }
        long mins = (nextTime - now + 59_999) / 60_000;
        String left = mins >= 60 ? (mins / 60) + " sa " + (mins % 60) + " dk" : mins + " dk";
        headerNext.setText(PrayerCalc.NAMES[nextIdx] + " vaktine " + left + " (" + Scheduler.hm(nextTime) + ")");
    }

    private void refreshPermissions() {
        boolean notif = Build.VERSION.SDK_INT < 33
                || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        boolean exact = Build.VERSION.SDK_INT < 31
                || ((AlarmManager) getSystemService(ALARM_SERVICE)).canScheduleExactAlarms();
        PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
        boolean battery = pm.isIgnoringBatteryOptimizations(getPackageName());

        permText.setText((notif ? "✅" : "❌") + " Bildirim izni\n"
                + (exact ? "✅" : "❌") + " Tam zamanlı alarm\n"
                + (battery ? "✅" : "⚠️") + " Pil optimizasyonu muafiyeti"
                + (battery ? "" : "\n   (Xiaomi, Samsung, Huawei vb. telefonlarda hatırlatmaların "
                + "kaçmaması için önerilir)"));
        btnNotif.setVisibility(notif ? View.GONE : View.VISIBLE);
        btnExact.setVisibility(exact ? View.GONE : View.VISIBLE);
        btnBattery.setVisibility(battery ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------ konum

    private void useMyLocation() {
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION}, REQ_LOCATION);
            return;
        }
        LocationManager lm = (LocationManager) getSystemService(LOCATION_SERVICE);
        Location best = null;
        try {
            for (String p : lm.getProviders(true)) {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || l.getTime() > best.getTime())) best = l;
            }
        } catch (SecurityException ignored) {}

        if (best != null && System.currentTimeMillis() - best.getTime() < 6 * 3600_000L) {
            applyLocation(best);
            return;
        }

        String provider = lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) ? LocationManager.NETWORK_PROVIDER
                : lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ? LocationManager.GPS_PROVIDER : null;
        if (provider == null) {
            if (best != null) { applyLocation(best); return; }
            Toast.makeText(this, "Konum servisi kapalı. Lütfen açın veya listeden il seçin.", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "Konum alınıyor…", Toast.LENGTH_SHORT).show();
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                lm.getCurrentLocation(provider, null, getMainExecutor(), l -> {
                    if (l != null) applyLocation(l);
                    else Toast.makeText(this, "Konum alınamadı, listeden il seçin.", Toast.LENGTH_LONG).show();
                });
            } else {
                requestSingle(lm, provider);
            }
        } catch (SecurityException ignored) {}
    }

    @SuppressWarnings({"deprecation", "MissingPermission"})
    private void requestSingle(LocationManager lm, String provider) {
        lm.requestSingleUpdate(provider, new LocationListener() {
            @Override public void onLocationChanged(Location l) { applyLocation(l); }
            @Override public void onStatusChanged(String p, int s, Bundle e) {}
            @Override public void onProviderEnabled(String p) {}
            @Override public void onProviderDisabled(String p) {}
        }, Looper.getMainLooper());
    }

    private void applyLocation(Location l) {
        double lat = l.getLatitude(), lng = l.getLongitude();
        // En yakın ili bul (sadece isim göstermek için)
        int nearest = 0;
        double bestD = Double.MAX_VALUE;
        for (int i = 0; i < Cities.COORDS.length; i++) {
            double dLat = Cities.COORDS[i][0] - lat, dLng = (Cities.COORDS[i][1] - lng) * Math.cos(Math.toRadians(lat));
            double d = dLat * dLat + dLng * dLng;
            if (d < bestD) { bestD = d; nearest = i; }
        }
        String name = Math.sqrt(bestD) < 1.0 ? "Konumum (" + Cities.NAMES[nearest] + " yakını)"
                : String.format(Locale.US, "Konumum (%.2f, %.2f)", lat, lng);
        Prefs.setLocation(this, name, lat, lng);
        citySpinner.setSelection(0, false);
        Scheduler.scheduleFromNow(this);
        refreshAll();
        Toast.makeText(this, "Konum güncellendi", Toast.LENGTH_SHORT).show();
    }

    // ------------------------------------------------------------------ ezan dosyası

    @SuppressWarnings("deprecation")
    private void pickAudio() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("audio/*");
        startActivityForResult(i, REQ_AUDIO);
    }

    @Override
    @SuppressWarnings("deprecation")
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != REQ_AUDIO || res != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException ignored) {}
        String name = "ses dosyası";
        try (Cursor c = getContentResolver().query(uri, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (c != null && c.moveToFirst()) name = c.getString(0);
        } catch (Exception ignored) {}
        Prefs.setEzan(this, uri.toString(), name);
        refreshAll();
    }

    @Override
    public void onRequestPermissionsResult(int req, String[] perms, int[] results) {
        super.onRequestPermissionsResult(req, perms, results);
        if (req == REQ_LOCATION && results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            useMyLocation();
        }
        refreshAll();
    }
}
