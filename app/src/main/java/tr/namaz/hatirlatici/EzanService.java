package tr.namaz.hatirlatici;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

/**
 * Sabah ezanını çalar. Kullanıcının seçtiği ses dosyası alarm ses seviyesinde bir kez çalınır;
 * dosya seçilmemişse veya açılamazsa telefonun alarm sesi 1 dakika çalar.
 */
public class EzanService extends Service implements MediaPlayer.OnCompletionListener, MediaPlayer.OnErrorListener {
    public static final String ACTION_STOP = "tr.namaz.hatirlatici.STOP_EZAN";
    private static final int NOTIF_ID = 99;
    private static final long MAX_EZAN_MS = 8 * 60 * 1000L;
    private static final long DEFAULT_SOUND_MS = 60 * 1000L;

    private MediaPlayer player;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean usingFallback;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopAll();
            return START_NOT_STICKY;
        }
        String title = intent != null && intent.getStringExtra("title") != null
                ? intent.getStringExtra("title") : "Sabah ezanı";
        String text = intent != null && intent.getStringExtra("text") != null
                ? intent.getStringExtra("text") : "Ezan çalıyor";

        Notifier.createChannels(this);
        Intent stop = new Intent(this, EzanService.class).setAction(ACTION_STOP);
        PendingIntent stopPi = PendingIntent.getService(this, 2, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification n = Notifier.builder(this, Notifier.CH_EZAN)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setOngoing(true)
                .setCategory(Notification.CATEGORY_ALARM)
                .addAction(new Notification.Action.Builder(null, "Ezanı durdur", stopPi).build())
                .setDeleteIntent(stopPi)
                .build();

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIF_ID, n);
        }

        usingFallback = false;
        play(Prefs.ezanUri(this));
        return START_NOT_STICKY;
    }

    private void play(String uriStr) {
        releasePlayer();
        handler.removeCallbacksAndMessages(null);

        Uri uri;
        boolean useDefault = uriStr == null;
        if (useDefault) {
            uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
        } else {
            uri = Uri.parse(uriStr);
        }
        handler.postDelayed(this::stopAll, useDefault ? DEFAULT_SOUND_MS : MAX_EZAN_MS);

        try {
            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            player.setDataSource(this, uri);
            player.setLooping(useDefault);
            player.setOnCompletionListener(this);
            player.setOnErrorListener(this);
            player.setOnPreparedListener(MediaPlayer::start);
            player.prepareAsync();
        } catch (Exception e) {
            fallbackOrStop();
        }
    }

    private void fallbackOrStop() {
        if (!usingFallback && Prefs.ezanUri(this) != null) {
            usingFallback = true;
            play(null);
        } else {
            stopAll();
        }
    }

    @Override
    public void onCompletion(MediaPlayer mp) { stopAll(); }

    @Override
    public boolean onError(MediaPlayer mp, int what, int extra) {
        fallbackOrStop();
        return true;
    }

    private void releasePlayer() {
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            player.release();
            player = null;
        }
    }

    @SuppressWarnings("deprecation")
    private void stopAll() {
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        if (Build.VERSION.SDK_INT >= 24) stopForeground(STOP_FOREGROUND_REMOVE);
        else stopForeground(true);
        stopSelf();
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        releasePlayer();
        super.onDestroy();
    }
}
