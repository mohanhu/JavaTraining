package com.codelooper.training.feature.upload.worker;

import java.io.File;

public interface ProgressCallback {

    void onProgress(int progress);

    void onComplete(File file);

    void onError(Exception e);
}
