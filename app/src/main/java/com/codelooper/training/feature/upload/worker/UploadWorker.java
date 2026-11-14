package com.codelooper.training.feature.upload.worker;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.hilt.work.HiltWorker;
import androidx.work.CoroutineWorker;
import androidx.work.WorkerParameters;

import com.codelooper.training.R;
import com.codelooper.training.main.MainActivity;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import kotlin.coroutines.Continuation;

@HiltWorker
public class UploadWorker extends CoroutineWorker {

    public static final String TAG = "UploadWorker";
    NotificationManager notificationManager = (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);

    @AssistedInject
    public UploadWorker(
            @Assisted Context context,
            @Assisted WorkerParameters params
    ) {
        super(context, params);
    }

    @Nullable
    @Override
    public Object doWork(@NonNull Continuation<? super Result> continuation) {

        boolean isCompressed = getInputData().getBoolean("is_Cancel", false);

        if (!isCompressed) {
            showNotification("Uploading...");

            try {
                Thread.sleep(2000);

                int progress = 0;
                int total = 100;

                while (progress<total) {

                    if (isStopped()) {
                        Thread.currentThread().interrupt();
                        notificationManager.cancel(1);
                        return Result.failure();
                    }

                    progress += 10;
                    Thread.sleep(1000);
                    showNotification("Uploading... " + progress + "%");
                }

                showNotification("Upload Complete");

                return Result.success();

            } catch (InterruptedException e) {

                Thread.currentThread().interrupt();
                notificationManager.cancel(1);
                return Result.success();
            }
        }
        else {
            Thread.currentThread().interrupt();
            notificationManager.cancel(1);
            return Result.failure();
        }
    }

    private void showNotification(String message) {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (getApplicationContext().checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return;
            }
        }

        NotificationChannel channel = new NotificationChannel(
                "channel_id",
                "channel_name",
                NotificationManager.IMPORTANCE_DEFAULT
        );
        channel.enableVibration(false);
        channel.setSound(null, null);
        notificationManager.createNotificationChannel(channel);


        Intent intent = new Intent(
                getApplicationContext(),
                MainActivity.class
        );
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra("notification", true);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                getApplicationContext(),
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE
        );


        NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), "channel_id");
        builder.setContentTitle("Upload Worker");
        builder.setContentText(message);
        builder.setContentIntent(pendingIntent);
        builder.setPriority(NotificationCompat.PRIORITY_HIGH);
        builder.setSmallIcon(R.drawable.ic_launcher_foreground);
        builder.setOngoing(true);
        builder.setVibrate(new long[]{0, 0, 0, 0});
        builder.setAutoCancel(false);
        builder.setSilent(true);
        builder.setDefaults(0);
        notificationManager.notify(1, builder.build());
    }
}
