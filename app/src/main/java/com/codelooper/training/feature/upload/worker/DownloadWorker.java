package com.codelooper.training.feature.upload.worker;

import android.Manifest;
import android.app.DownloadManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.hilt.work.HiltWorker;
import androidx.work.CoroutineWorker;
import androidx.work.WorkerParameters;

import com.codelooper.training.R;
import com.codelooper.training.main.MainActivity;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

import dagger.assisted.Assisted;
import dagger.assisted.AssistedInject;
import kotlin.coroutines.Continuation;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

@HiltWorker
public class DownloadWorker extends CoroutineWorker {

    public static final String TAG = "DownloadWorker";
    NotificationManager notificationManager = (NotificationManager) getApplicationContext().getSystemService(Context.NOTIFICATION_SERVICE);

    @AssistedInject
    public DownloadWorker(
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
            showNotification("Downloading...");

            try {
                downloadMedia2();
            } catch (Exception e) {
                showNotification("Download Failed!");
                return Result.failure();
            }

            return Result.success();

        } else {
            Thread.currentThread().interrupt();
            notificationManager.cancel(1);
            return Result.failure();
        }
    }

    private void downloadMedia2() {

        String url = "https://mamp.one/wp-content/uploads/2024/09/image-resources2.jpg";
        DownloadManager.Request request = new DownloadManager.Request(Uri.parse(url));
        request.setTitle("Downloading...");
        request.setDescription("File download in progress");
        request.setDestinationInExternalPublicDir(
                Environment.DIRECTORY_DOWNLOADS,
                Uri.parse(url).getLastPathSegment()
        );
        request.setAllowedOverMetered(true);
        request.setAllowedOverRoaming(true);
        request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);

        DownloadManager manager =
                (DownloadManager) getApplicationContext().getSystemService(Context.DOWNLOAD_SERVICE);

        long downloadId = manager.enqueue(request);
        monitor(downloadId);
    }

    private void monitor(long downloadId) {
        DownloadManager manager =
                (DownloadManager) getApplicationContext().getSystemService(Context.DOWNLOAD_SERVICE);
        Handler handler = new Handler(Looper.getMainLooper());

        Runnable runnable = new Runnable() {
            @Override
            public void run() {
                DownloadManager.Query query = new DownloadManager.Query();
                query.setFilterById(downloadId);
                Cursor cursor = manager.query(query);

                if (cursor != null && cursor.moveToFirst()) {
                    long downloaded = cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                    DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR
                            )
                    );
                    long total = cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                    DownloadManager.COLUMN_TOTAL_SIZE_BYTES
                            )
                    );

                    int status = cursor.getInt(
                            cursor.getColumnIndexOrThrow(
                                    DownloadManager.COLUMN_STATUS
                            )
                    );
                    if (total > 0) {

                        int progress = (int) ((downloaded * 100) / total);

                        String message = String.format(
                                Locale.getDefault(),
                                "%.2f MB / %.2f MB (%d%%)",
                                downloaded / (1024.0 * 1024.0),
                                total / (1024.0 * 1024.0),
                                progress
                        );

                        showNotification(message);
                    }
                    cursor.close();

                    if (status == DownloadManager.STATUS_PAUSED || status == DownloadManager.STATUS_PENDING || status == DownloadManager.STATUS_RUNNING) {
                        handler.postDelayed(this, 500);
                    } else if (status == DownloadManager.STATUS_SUCCESSFUL) {

                        showNotification("Download completed");
                    } else if (status == DownloadManager.STATUS_FAILED) {

                        showNotification("Download failed");
                    }
                }
            }
        };

        handler.post(runnable);
    }

    private void downloadMedia1() {
        downloadMedia(
                "https://mamp.one/wp-content/uploads/2024/09/image-resources2.jpg",
                new ProgressCallback() {
                    @Override
                    public void onProgress(int progress) {
                        showNotification("Downloading " + progress + "%");
                    }

                    @Override
                    public void onComplete(File file) {
                        showNotification("File Downloaded");
                        System.out.println(TAG + "Download doWork" + file.exists() + file.getAbsolutePath());
                    }

                    @Override
                    public void onError(Exception e) {
                        showNotification("File Download Failed !");
                    }
                }
        );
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
        builder.setContentTitle("Download Worker");
        builder.setContentText(message);
        builder.setContentIntent(pendingIntent);
        builder.setPriority(NotificationCompat.PRIORITY_HIGH);
        builder.setSmallIcon(R.drawable.ic_launcher_foreground);
        builder.setOngoing(true);
        builder.setVibrate(new long[]{0, 0, 0, 0});
        builder.setAutoCancel(true);
        builder.setSilent(true);
        builder.setDefaults(0);
        notificationManager.notify(1, builder.build());
    }


    private void downloadMedia(
            String mediaUrl,
            ProgressCallback progressCallback
    ) {


        OkHttpClient okHttpClient = new OkHttpClient();

        Request request = new Request.Builder()
                .url(mediaUrl)
                .build();

        System.out.println(TAG + "Download Caller");
        okHttpClient.newCall(request)
                .enqueue(
                        new Callback() {
                            @Override
                            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                                System.out.println(TAG + "Download Failed" + e);
                                progressCallback.onError(e);
                            }

                            @Override
                            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                                if (!response.isSuccessful()) {
                                    progressCallback.onError(
                                            new IOException("Download failed: " + response.code())
                                    );
                                    return;
                                }


                                ResponseBody body = response.body();

                                if (body == null) {
                                    progressCallback.onError(
                                            new IOException("Empty response")
                                    );
                                    return;
                                }

                                long totalBytes = body.contentLength();
                                long downloadedBytes = 0;

                                try {

                                    Uri mediaUri = createTempUri();
                                    if (mediaUri == null) {
                                        throw new IOException(
                                                "Failed to open createTempUri"
                                        );
                                    }

                                    InputStream inputStream = body.byteStream();
                                    OutputStream outputStream = getApplicationContext()
                                            .getContentResolver()
                                            .openOutputStream(mediaUri);

                                    if (outputStream == null) {
                                        throw new IOException(
                                                "Failed to open output stream"
                                        );
                                    }

                                    byte[] buffer = new byte[8 * 1024];
                                    int read;

                                    while ((read = inputStream.read(buffer)) != -1) {
                                        outputStream.write(buffer);

                                        downloadedBytes += read;
                                        if (totalBytes > 0) {

                                            int progress = (int)
                                                    ((downloadedBytes * 100) / totalBytes);

                                            progressCallback.onProgress(progress);
                                        }
                                    }


                                    outputStream.flush();
                                    outputStream.close();

                                    // Make the image visible to Gallery
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {

                                        ContentValues values = new ContentValues();

                                        values.put(
                                                MediaStore.Images.Media.IS_PENDING,
                                                0
                                        );

                                        getApplicationContext()
                                                .getContentResolver()
                                                .update(
                                                        mediaUri,
                                                        values,
                                                        null,
                                                        null
                                                );
                                    }

                                    progressCallback.onComplete(new File(mediaUrl));
                                } catch (Exception e) {
                                    progressCallback.onError(e);
                                    throw new RuntimeException(e);
                                }

                            }
                        }
                );

    }

    private Uri createTempUri() {
        ContentValues values = new ContentValues();

        values.put(
                MediaStore.Images.Media.DISPLAY_NAME,
                "image-resources2.jpg"
        );

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES
                            + "/MyApp"
            );
            values.put(
                    MediaStore.Images.Media.IS_PENDING,
                    1
            );
        }

        return getApplicationContext()
                .getContentResolver()
                .insert(
                        MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                        values
                );
    }

}


