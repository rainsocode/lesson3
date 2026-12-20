package lessons.lesson3;

import static android.content.Context.NOTIFICATION_SERVICE;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.ForegroundInfo;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.os.Build;
import android.util.Log;

public class LearnWorker extends Worker {

    private final Context m_context;
    private NotificationManager notificationManager;
    private final String trainfilepath;
    private final String modelfilepath;
    private final String TAG = "LearnWorker";

    public LearnWorker(
            @NonNull Context context,
            @NonNull WorkerParameters parameters) {
        super(context, parameters);
        notificationManager = (NotificationManager)
                context.getSystemService(NOTIFICATION_SERVICE);
        trainfilepath = context.getExternalFilesDir(null).getAbsolutePath() + "/zinniatrain.txt";
        modelfilepath = context.getExternalFilesDir(null).getAbsolutePath() + "/zinniamodel";
        m_context = context;
    }

    @NonNull
    @Override
    public Result doWork() {
        // Mark the Worker as important
        String progress = "Starting..";
        setForegroundAsync(createForegroundInfo(progress));

        Zinnia zinnia = new Zinnia();
        long trainer = zinnia.zinniaTrainerNew();

        Zinnia.ProgressCallback callback = (current, total) -> {
            if (isStopped()) {
                return false; // Stop training
            }
            String progress_text = "Learning " + current + "/" + total;
            setForegroundAsync(createForegroundInfo(progress_text));
            return true; // Continue training
        };

        zinnia.zinniaTrainerSetProgressFunc(trainer, callback);

        boolean success = zinnia.zinniaTrain(trainer, trainfilepath, modelfilepath);

        zinnia.zinniaTrainerDestroy(trainer);

        if (success) {
            // broadcast
            Intent intent = new Intent("lessons.lesson3.RELOAD_MODEL");
            intent.setPackage(m_context.getPackageName());
            m_context.sendBroadcast(intent);
            return Result.success();
        } else {
             Log.d(TAG, "Training was cancelled.");
            return Result.failure();
        }
    }

    @NonNull
    private ForegroundInfo createForegroundInfo(@NonNull String progress) {
        // Build a notification using bytesRead and contentLength

        Context context = getApplicationContext();
        String notificationId = "notificationid";
        String title = "learning";
        String cancel = "cancel learning";
        // This PendingIntent can be used to cancel the worker
        PendingIntent intent = WorkManager.getInstance(context)
                .createCancelPendingIntent(getId());

        // create channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(notificationId, "LearnChannel", NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("learn channel for foreground service notification");

            notificationManager = context.getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(context, notificationId)
                .setContentTitle(title)
                .setTicker(title)
                .setContentText(progress) // Show progress
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setOngoing(true)
                // Add the cancel action to the notification which can
                // be used to cancel the worker
                .addAction(android.R.drawable.ic_delete, cancel, intent)
                .build();

        int NOTIFICATION_ID = 3;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            return new ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC);
        } else {
            return new ForegroundInfo(NOTIFICATION_ID, notification);
        }
    }
}
