package com.codelooper.training.feature.upload.presentation;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.fragment.app.Fragment;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.work.Data;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.codelooper.training.databinding.FragmentUploadBinding;
import com.codelooper.training.feature.upload.worker.UploadWorker;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.concurrent.ExecutionException;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class UploadFragment extends Fragment {


    private FragmentUploadBinding binding;

    private WorkManager workManager ;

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
    }

    private void startUpload() {

        Data data = new Data.Builder()
                .build();

        OneTimeWorkRequest worker = new OneTimeWorkRequest.Builder(UploadWorker.class)
                .setInputData(data)
                .addTag(UploadWorker.TAG)
                .build();

        workManager.enqueueUniqueWork(
                UploadWorker.TAG,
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
            System.out.println("Upload State: isRunning " + workInfo.isEmpty());
            if (workInfo == null || workInfo.isEmpty()) return false;
            System.out.println("Upload State: isRunning " + workInfo.get(0).getState());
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

            System.out.println("Upload State: " + workInfo.getState());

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

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        workManager.getWorkInfosByTagLiveData(UploadWorker.TAG).removeObserver(uploadObserver);
    }
}



