package tr.namaz.hatirlatici;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** Bildirim kanalları ve bildirim gösterimi. */
public final class Notifier {
    private Notifier() {}

    public static final String CH_REMIND = "hatirlatma";
    public static final String CH_EZAN = "ezan";

    public static void createChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = c.getSystemService(NotificationManager.class);

        NotificationChannel remind = new NotificationChannel(CH_REMIND, "Vakit hatırlatmaları",
                NotificationManager.IMPORTANCE_HIGH);
        remind.setDescription("Vakit girişi ve vakit çıkmadan 30/15 dk önce");
        remind.enableVibration(true);
        nm.createNotificationChannel(remind);

        NotificationChannel ezan = new NotificationChannel(CH_EZAN, "Sabah ezanı",
                NotificationManager.IMPORTANCE_HIGH);
        ezan.setDescription("Sabah ezanı çalarken gösterilen bildirim (ses uygulamadan çalınır)");
        ezan.setSound(null, null);
        nm.createNotificationChannel(ezan);
    }

    static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return PendingIntent.getActivity(c, 1, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @SuppressWarnings("deprecation")
    static Notification.Builder builder(Context c, String channel) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, channel)
                : new Notification.Builder(c).setPriority(Notification.PRIORITY_HIGH)
                    .setDefaults(Notification.DEFAULT_ALL);
        return b.setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentIntent(openApp(c))
                .setCategory(Notification.CATEGORY_REMINDER)
                .setVisibility(Notification.VISIBILITY_PUBLIC);
    }

    public static void show(Context c, int id, String title, String text) {
        createChannels(c);
        Notification n = builder(c, CH_REMIND)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .build();
        try {
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(id, n);
        } catch (SecurityException ignored) {
            // Bildirim izni verilmemiş
        }
    }
}
