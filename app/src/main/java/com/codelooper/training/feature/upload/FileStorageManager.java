package com.codelooper.training.feature.upload;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;

import com.codelooper.training.feature.upload.data.model.FileMetadata;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class FileStorageManager {

    private Context context;

    @Inject
    FileStorageManager(
            @ApplicationContext Context context
    ) {
        this.context = context;
    }

    ;

    public FileMetadata copyUriToTempFile(Uri uri) throws IOException {

        String originalName = getFileName(uri);

        String mimeType = getMimeType(uri);

        String extension = getExtension(
                originalName,
                mimeType
        );


        File file = new File(context.getCacheDir(), "Training");
        if (!file.exists() ) {
            if (!file.mkdirs()){
                throw new IOException(
                        "Unable to create upload directory"
                );
            }
        }

        String storedName =
                "upload_" + UUID.randomUUID();

        File tempFile = File.createTempFile(
                storedName,
                extension,
                file
        );

        // Copy URI content into local file
        try {
            InputStream inputStream = context.getContentResolver().openInputStream(uri);
            OutputStream outputStream = new FileOutputStream(tempFile);

            if (inputStream == null) {
                throw new IOException(
                        "Unable to open selected image"
                );
            }

            byte[] buffer = new byte[8192];

            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {

                outputStream.write(buffer, 0, bytesRead);
            }

            outputStream.flush();
            inputStream.close();
            outputStream.close();
        } catch (Exception e) {
            throw e;
        }

        return new FileMetadata(
                originalName,
                storedName,
                extension,
                mimeType,
                tempFile.getAbsolutePath(),
                tempFile.length(),
                tempFile
        );
    }

    private String getExtension(String originalName, String mimeType) {
        int dotIndex = originalName.lastIndexOf(".");
        if (dotIndex != -1 && dotIndex < originalName.length() - 1) {
            return originalName.substring(dotIndex + 1).toLowerCase();
        }

        String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType);
        return ext != null ? ext : "bin";
    }

    private String getMimeType(Uri uri) {
        ContentResolver cursor = context.getContentResolver();
        String mimeType = cursor.getType(uri);
        return mimeType != null
                ? mimeType
                : "application/octet-stream";
    }

    private String getFileName(Uri uri) {
        String fileName = null;

        try {
            Cursor cursor = context.getContentResolver().query(
                    uri,
                    null,
                    null,
                    null,
                    null
            );
            if (cursor != null && cursor.moveToNext()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index != -1) {
                    fileName = cursor.getString(index);
                }
            }
            assert cursor != null;
            cursor.close();
        } catch (Exception e) {

        }

        if (fileName == null || fileName.trim().isEmpty()) {
            fileName = "selected_image";
        }

        return fileName;
    }

}
