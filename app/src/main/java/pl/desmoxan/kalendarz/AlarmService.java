package pl.desmoxan.kalendarz;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;

/** Dzwoni i wibruje jak budzik, dopoki uzytkownik nie wybierze opcji (max 10 minut). */
public class AlarmService extends Service {

    private static final long MAX_RING_MS = 10 * 60 * 1000L;

    private MediaPlayer player;
    private Ringtone ringtone;
    private Vibrator vibrator;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private int day = -1;
    private int id = -1;

    private final Runnable timeout = () -> {
        // po 10 minutach: cisza, ale przypomnienie zostaje w powiadomieniach
        stopSound();
        if (Build.VERSION.SDK_INT >= 33) {
            stopForeground(STOP_FOREGROUND_DETACH);
        } else {
            stopForeground(false);
        }
        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null && day >= 0) nm.notify(Notifs.ID, Notifs.build(this, day, id, false));
        stopSelf();
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notifs.ensureChannel(this);
        day = intent == null ? -1 : intent.getIntExtra("day", -1);
        id = intent == null ? -1 : intent.getIntExtra("id", -1);
        Notification n = Notifs.build(this, day, id, true);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(Notifs.ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(Notifs.ID, n);
        }
        stopSound();
        startSound();
        handler.removeCallbacks(timeout);
        handler.postDelayed(timeout, MAX_RING_MS);
        return START_NOT_STICKY;
    }

    private void startSound() {
        AudioAttributes attrs = new AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build();
        Uri uri = Settings.System.DEFAULT_ALARM_ALERT_URI;
        try {
            player = new MediaPlayer();
            player.setAudioAttributes(attrs);
            player.setDataSource(this, uri);
            player.setLooping(true);
            player.prepare();
            player.start();
        } catch (Exception e) {
            releasePlayer();
            try {
                Uri fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
                ringtone = RingtoneManager.getRingtone(this, fallback);
                if (ringtone != null) {
                    ringtone.setAudioAttributes(attrs);
                    if (Build.VERSION.SDK_INT >= 28) ringtone.setLooping(true);
                    ringtone.play();
                }
            } catch (Exception ignored) {
            }
        }
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);
        if (vibrator != null && vibrator.hasVibrator()) {
            vibrator.vibrate(VibrationEffect.createWaveform(new long[]{0, 700, 700}, 0));
        }
    }

    private void releasePlayer() {
        if (player != null) {
            try {
                player.stop();
            } catch (Exception ignored) {
            }
            player.release();
            player = null;
        }
    }

    private void stopSound() {
        releasePlayer();
        if (ringtone != null) {
            ringtone.stop();
            ringtone = null;
        }
        if (vibrator != null) {
            vibrator.cancel();
            vibrator = null;
        }
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(timeout);
        stopSound();
        super.onDestroy();
    }
}
