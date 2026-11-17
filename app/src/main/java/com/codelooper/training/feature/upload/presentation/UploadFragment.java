package com.codelooper.training.feature.upload.presentation;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.codelooper.training.databinding.FragmentUploadBinding;
import com.codelooper.training.feature.upload.FileStorageManager;
import com.codelooper.training.feature.upload.data.model.FileMetadata;
import com.codelooper.training.feature.upload.worker.DownloadWorker;
import com.codelooper.training.feature.upload.worker.UploadWorker;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutionException;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class UploadFragment extends Fragment {

    private FragmentUploadBinding binding;
    
    @Inject
    FileStorageManager fileStorageManager;

    private WorkManager workManager ;
    
    private final String TAG = "UploadFragment";

    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
            registerForActivityResult(
                    new ActivityResultContracts.PickVisualMedia(),
                    uri -> {
                        if (uri != null) {
                            handleSelectedImage(uri);
                        }
                    }
            );


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentUploadBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }


    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        workManager = WorkManager.getInstance(requireContext());

        bindState(
                binding
        );

    }

    private void bindState(
            FragmentUploadBinding binding
    ) {
        binding.start.setOnClickListener(v -> {
            if (!isRunning()) {
                Toast.makeText(
                        requireContext(),
                        "Upload Started",
                        Toast.LENGTH_SHORT
                ).show();
                startUpload();
            } else {
                Toast.makeText(
                        requireContext(),
                        "Upload Already Running",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        binding.cancel.setOnClickListener(v -> {
            if (isRunning()) {
                Toast.makeText(
                        requireContext(),
                        "Upload Cancelled",
                        Toast.LENGTH_SHORT
                ).show();
                cancelUpload();
            } else {
                Toast.makeText(
                        requireContext(),
                        "Upload Not Running",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });

        binding.pick.setOnClickListener(v-> {
            photoPicker.launch(new PickVisualMediaRequest.Builder()
                            .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                    .build()
            );
        });
    }

    private void startUpload() {

        Data data = new Data.Builder()
                .build();

        OneTimeWorkRequest worker = new OneTimeWorkRequest.Builder(DownloadWorker.class)
                .setInputData(data)
                .addTag(DownloadWorker.TAG)
                .build();

        workManager.enqueueUniqueWork(
                DownloadWorker.TAG,
                androidx.work.ExistingWorkPolicy.REPLACE,
                worker);

        startListening();
    }

    private void cancelUpload() {

        Data data = new Data.Builder()
                .putBoolean("is_Cancel", true)
                .build();

        OneTimeWorkRequest worker = new OneTimeWorkRequest.Builder(UploadWorker.class)
                .setInputData(data)
                .addTag(UploadWorker.TAG)
                .build();

        workManager.enqueueUniqueWork(
                UploadWorker.TAG,
                androidx.work.ExistingWorkPolicy.REPLACE,
                worker
        );
        stopListening();
    }

    private boolean isRunning() {
        try {
            List<WorkInfo> workInfo = workManager.getWorkInfosForUniqueWork(UploadWorker.TAG).get();
            System.out.println(TAG+"Upload State: isRunning " + workInfo.isEmpty());
            if (workInfo == null || workInfo.isEmpty()) return false;
            System.out.println(TAG+"Upload State: isRunning " + workInfo.get(0).getState());
            return workInfo.stream().anyMatch(
                    work -> work.getState() == WorkInfo.State.RUNNING || work.getState() == WorkInfo.State.ENQUEUED
            );
        } catch (ExecutionException | InterruptedException e) {
            return false;
        }
    }

    private boolean isCompleted() {
        try {
            List<WorkInfo> workInfo = workManager.getWorkInfosForUniqueWork(UploadWorker.TAG).get();
            if (workInfo == null || workInfo.isEmpty()) return false;
            return workInfo.stream().anyMatch(
                    work -> work.getState() == WorkInfo.State.SUCCEEDED
            );
        } catch (ExecutionException | InterruptedException e) {
            return false;
        }
    }

    private Observer<List<WorkInfo>> uploadObserver;

    private void startListening() {
        LiveData<List<WorkInfo>> work = WorkManager
                .getInstance(requireContext())
                .getWorkInfosByTagLiveData(UploadWorker.TAG);

        uploadObserver = workInfos -> {

            if (workInfos == null || workInfos.isEmpty()) return;

            WorkInfo workInfo = workInfos.get(0);

            System.out.println(TAG+"Upload State: " + workInfo.getState());

            if (workInfo.getState().isFinished()) {
                stopListening();
            }
        };
        work.observe(getViewLifecycleOwner(), uploadObserver);
    }

    private void stopListening() {
        if (uploadObserver != null) {
            workManager.getWorkInfosByTagLiveData(UploadWorker.TAG).removeObserver(uploadObserver);
            uploadObserver = null;
        }
    }

    private void handleSelectedImage(Uri uri) {

        try {

            FileMetadata metadata =
                    fileStorageManager.copyUriToTempFile(uri);

            System.out.println(TAG+"Original Name: " + metadata.getOriginalFileName());
            System.out.println(TAG+"Stored Name: " + metadata.getStoredFileName());
            System.out.println(TAG+"Extension: " + metadata.getExtension());
            System.out.println(TAG+"Mime Type: " + metadata.getMimeType());
            System.out.println(TAG+"File Path: " + metadata.getAbsolutePath());
            System.out.println(TAG+"File Size: " + metadata.getSize());

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        workManager.getWorkInfosByTagLiveData(UploadWorker.TAG).removeObserver(uploadObserver);
    }
}



