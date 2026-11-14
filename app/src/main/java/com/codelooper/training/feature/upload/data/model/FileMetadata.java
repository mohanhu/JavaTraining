package com.codelooper.training.feature.upload.data.model;

import java.io.File;

public class FileMetadata {

    private final String originalFileName;
    private final String storedFileName;
    private final String extension;
    private final String mimeType;
    private final String absolutePath;
    private final long size;
    private final File file;

    public FileMetadata(
            String originalFileName,
            String storedFileName,
            String extension,
            String mimeType,
            String absolutePath,
            long size,
            File file
    ) {
        this.originalFileName = originalFileName;
        this.storedFileName = storedFileName;
        this.extension = extension;
        this.mimeType = mimeType;
        this.absolutePath = absolutePath;
        this.size = size;
        this.file = file;
    }

    public String getOriginalFileName() {
        return originalFileName;
    }

    public String getStoredFileName() {
        return storedFileName;
    }

    public String getExtension() {
        return extension;
    }

    public String getMimeType() {
        return mimeType;
    }

    public String getAbsolutePath() {
        return absolutePath;
    }

    public long getSize() {
        return size;
    }

    public File getFile() {
        return file;
    }
}
