package com.murse2000.musicmatemirror;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;

/**
 * 화면 캡처 동안 유지되는 전경 서비스.
 * Android 14 이상에서는 이 서비스가 전경 상태가 된 뒤에 MediaProjection을 만들어야 한다.
 */
public final class MirrorProjectionService extends Service {
    private static final String CHANNEL_ID = "musicmate_mirror";
    private static final int NOTIFICATION_ID = 12657;
    private static final String ACTION_STOP = "com.murse2000.musicmatemirror.MIRROR_STOP";

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || ACTION_STOP.equals(intent.getAction())) {
            MirrorState.get().stopAll(this);
            stopSelf();
            return START_NOT_STICKY;
        }
        try {
            NotificationManager manager =
                    (NotificationManager) getSystemService(NotificationManager.class);
            manager.createNotificationChannel(new NotificationChannel(
                    CHANNEL_ID, getString(R.string.mirror_service_name), NotificationManager.IMPORTANCE_LOW));
            Intent stopIntent = new Intent(this, MirrorProjectionService.class).setAction(ACTION_STOP);
            PendingIntent stopPending = PendingIntent.getService(
                    this, 0, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification notification = new Notification.Builder(this, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_mirror)
                    .setContentTitle(getString(R.string.mirror_notification_title))
                    .setContentText(getString(R.string.mirror_notification_text))
                    .setOngoing(true)
                    .addAction(new Notification.Action.Builder(
                            android.graphics.drawable.Icon.createWithResource(this, R.drawable.ic_mirror),
                            getString(R.string.mirror_stop), stopPending).build())
                    .build();
            startForeground(NOTIFICATION_ID, notification,
                    android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);

            Intent data;
            if (Build.VERSION.SDK_INT >= 33) {
                data = intent.getParcelableExtra("data", Intent.class);
            } else {
                data = intent.getParcelableExtra("data");
            }
            if (data == null) throw new IllegalStateException("No capture data");
            MediaProjectionManager projectionManager =
                    (MediaProjectionManager) getSystemService(MediaProjectionManager.class);
            MediaProjection projection = projectionManager.getMediaProjection(
                    intent.getIntExtra("code", 0), data);
            if (projection == null) throw new IllegalStateException("No media projection");
            MirrorState.get().onProjectionGranted(projection);
            return START_NOT_STICKY;
        } catch (RuntimeException e) {
            MirrorState.get().onProjectionFailed();
            stopSelf();
            return START_NOT_STICKY;
        }
    }

    @Override
    public void onDestroy() {
        MirrorState.get().onProjectionServiceDestroyed();
        super.onDestroy();
    }
}
