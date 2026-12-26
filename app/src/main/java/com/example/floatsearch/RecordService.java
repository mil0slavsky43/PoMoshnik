package com.example.floatsearch;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ServiceInfo;
import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.MediaRecorder;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.util.DisplayMetrics;
import android.view.WindowManager;
import android.widget.Toast;

public class RecordService extends Service {
    static boolean running;
    static boolean paused;

    private MediaProjection projection;
    private VirtualDisplay display;
    private MediaRecorder recorder;
    private ParcelFileDescriptor file;
    private Uri uri;
    private boolean started;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int id) {
        if (intent == null || "stop".equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }
        if ("pause".equals(intent.getAction())) {
            if (running) {
                if (paused) recorder.resume();
                else recorder.pause();
                paused = !paused;
            }
            return START_NOT_STICKY;
        }
        if (running) return START_NOT_STICKY;
        boolean mic = intent.getBooleanExtra("mic", false);

        getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel(
                "record", "Запись экрана", NotificationManager.IMPORTANCE_LOW));
        PendingIntent stop = PendingIntent.getService(this, 0,
                new Intent(this, RecordService.class).setAction("stop"),
                PendingIntent.FLAG_IMMUTABLE);
        Notification notification = new Notification.Builder(this, "record")
                .setContentTitle("Идёт запись. Нажмите, чтобы остановить")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .setContentIntent(stop)
                .build();
        int type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION;
        if (mic && android.os.Build.VERSION.SDK_INT >= 30) {
            type |= ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE;
        }

        try {
            startForeground(2, notification, type);
            projection = getSystemService(MediaProjectionManager.class).getMediaProjection(
                    intent.getIntExtra("code", 0), intent.getParcelableExtra("data"));
            projection.registerCallback(new MediaProjection.Callback() {
                @Override
                public void onStop() { stopSelf(); }
            }, new Handler(Looper.getMainLooper()));

            DisplayMetrics metrics = new DisplayMetrics();
            getSystemService(WindowManager.class).getDefaultDisplay().getRealMetrics(metrics);
            SharedPreferences prefs = getSharedPreferences("app", MODE_PRIVATE);
            float scale = Math.min(1f, (float) prefs.getInt("rec_res", 1080)
                    / Math.min(metrics.widthPixels, metrics.heightPixels));
            int width = (int) (metrics.widthPixels * scale) / 16 * 16;
            int height = (int) (metrics.heightPixels * scale) / 16 * 16;

            ContentValues values = new ContentValues();
            values.put(MediaStore.Video.Media.DISPLAY_NAME, "record_" + System.currentTimeMillis() + ".mp4");
            values.put(MediaStore.Video.Media.MIME_TYPE, "video/mp4");
            values.put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/FloatSearch");
            uri = getContentResolver().insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values);
            file = getContentResolver().openFileDescriptor(uri, "rw");

            recorder = new MediaRecorder();
            if (mic) recorder.setAudioSource(MediaRecorder.AudioSource.MIC);
            recorder.setVideoSource(MediaRecorder.VideoSource.SURFACE);
            recorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4);
            recorder.setVideoEncoder(MediaRecorder.VideoEncoder.H264);
            if (mic) recorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC);
            recorder.setVideoSize(width, height);
            recorder.setVideoFrameRate(prefs.getInt("rec_fps", 30));
            recorder.setVideoEncodingBitRate(prefs.getInt("rec_mbps", 8) * 1_000_000);
            recorder.setOutputFile(file.getFileDescriptor());
            recorder.prepare();

            display = projection.createVirtualDisplay("record", width, height, metrics.densityDpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, recorder.getSurface(), null, null);
            recorder.start();
            started = true;
            running = true;
        } catch (Exception e) {
            Toast.makeText(this, "Не удалось начать запись: " + e.getMessage(), Toast.LENGTH_LONG).show();
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        running = false;
        paused = false;
        boolean saved = false;
        if (recorder != null) {
            if (started) {
                try {
                    recorder.stop();
                    saved = true;
                } catch (RuntimeException ignored) { }
            }
            recorder.release();
        }
        if (display != null) display.release();
        if (projection != null) projection.stop();
        try {
            if (file != null) file.close();
        } catch (java.io.IOException ignored) { }
        if (saved) {
            Toast.makeText(this, "Видео сохранено в Movies/FloatSearch", Toast.LENGTH_LONG).show();
        } else if (uri != null) {
            getContentResolver().delete(uri, null, null);
        }
        super.onDestroy();
    }
}
