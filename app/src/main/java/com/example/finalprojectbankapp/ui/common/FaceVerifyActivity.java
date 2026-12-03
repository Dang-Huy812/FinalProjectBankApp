package com.example.finalprojectbankapp.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.FaceMatchResult;
import com.example.finalprojectbankapp.util.Resource;

// Bước quét mặt chen vào giao dịch giá trị cao. RESULT_OK chỉ khi khuôn mặt khớp.
public class FaceVerifyActivity extends AppCompatActivity {

    public static final int MAX_ATTEMPTS = 3;

    private TextView textViewFaceVerifyStatus;
    private TextView textViewFaceVerifyAttempts;
    private ProgressBar progressBarFaceVerify;
    private Button buttonFaceVerifyRetry;
    private Button buttonFaceVerifyCancel;

    private FaceVerifyViewModel faceVerifyViewModel;
    private ActivityResultLauncher<Intent> captureLauncher;

    private int failedAttempts = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_verify);
        setTitle("Xác thực khuôn mặt");

        textViewFaceVerifyStatus = findViewById(R.id.textViewFaceVerifyStatus);
        textViewFaceVerifyAttempts = findViewById(R.id.textViewFaceVerifyAttempts);
        progressBarFaceVerify = findViewById(R.id.progressBarFaceVerify);
        buttonFaceVerifyRetry = findViewById(R.id.buttonFaceVerifyRetry);
        buttonFaceVerifyCancel = findViewById(R.id.buttonFaceVerifyCancel);

        faceVerifyViewModel = new ViewModelProvider(this)
                .get(FaceVerifyViewModel.class);

        captureLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult activityResult) {
                        handleCaptureResult(activityResult);
                    }
                }
        );

        faceVerifyViewModel.getStoredFaceResult().observe(
                this,
                new Observer<Resource<Boolean>>() {
                    @Override
                    public void onChanged(Resource<Boolean> resource) {
                        showStoredFaceResult(resource);
                    }
                }
        );

        faceVerifyViewModel.getVerifyResult().observe(
                this,
                new Observer<Resource<FaceMatchResult>>() {
                    @Override
                    public void onChanged(Resource<FaceMatchResult> resource) {
                        showVerifyResult(resource);
                    }
                }
        );

        buttonFaceVerifyRetry.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                launchCapture();
            }
        });

        buttonFaceVerifyCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                cancelVerification();
            }
        });

        faceVerifyViewModel.loadStoredFace();
    }

    private void showStoredFaceResult(Resource<Boolean> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            progressBarFaceVerify.setVisibility(View.VISIBLE);
            textViewFaceVerifyStatus.setText("Đang tải dữ liệu khuôn mặt...");
            return;
        }

        progressBarFaceVerify.setVisibility(View.GONE);

        if (resource.getState() == Resource.State.ERROR) {
            textViewFaceVerifyStatus.setText(resource.getMessage());
            buttonFaceVerifyRetry.setVisibility(View.GONE);
            return;
        }

        if (!faceVerifyViewModel.isCaptureAutoStarted()) {
            faceVerifyViewModel.markCaptureAutoStarted();
            launchCapture();
        } else {
            showReadyToScan();
        }
    }

    private void launchCapture() {
        textViewFaceVerifyStatus.setText("Đang mở camera...");
        buttonFaceVerifyRetry.setVisibility(View.GONE);

        Intent captureIntent = new Intent(this, FaceCaptureActivity.class);
        captureLauncher.launch(captureIntent);
    }

    private void showReadyToScan() {
        textViewFaceVerifyStatus.setText("Nhấn nút bên dưới để quét khuôn mặt");
        buttonFaceVerifyRetry.setVisibility(View.VISIBLE);
    }

    private void handleCaptureResult(ActivityResult activityResult) {
        if (activityResult.getResultCode() != RESULT_OK
                || activityResult.getData() == null) {
            showReadyToScan();
            return;
        }

        String imagePath = activityResult.getData().getStringExtra(
                FaceCaptureActivity.EXTRA_IMAGE_PATH
        );

        if (imagePath == null) {
            showReadyToScan();
            return;
        }

        faceVerifyViewModel.verify(imagePath);
    }

    private void showVerifyResult(Resource<FaceMatchResult> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            progressBarFaceVerify.setVisibility(View.VISIBLE);
            textViewFaceVerifyStatus.setText("Đang so khớp khuôn mặt...");
            buttonFaceVerifyRetry.setVisibility(View.GONE);
            return;
        }

        progressBarFaceVerify.setVisibility(View.GONE);
        faceVerifyViewModel.clearVerifyResult();

        if (resource.getState() == Resource.State.ERROR) {
            textViewFaceVerifyStatus.setText(resource.getMessage());
            buttonFaceVerifyRetry.setVisibility(View.VISIBLE);
            return;
        }

        FaceMatchResult matchResult = resource.getData();

        if (matchResult != null && matchResult.isMatched()) {
            setResult(RESULT_OK);
            finish();
            return;
        }

        failedAttempts++;

        if (failedAttempts >= MAX_ATTEMPTS) {
            textViewFaceVerifyStatus.setText(
                    "Khuôn mặt không khớp quá " + MAX_ATTEMPTS
                            + " lần. Giao dịch bị từ chối."
            );
            buttonFaceVerifyRetry.setVisibility(View.GONE);
            buttonFaceVerifyCancel.setText("Đóng");
            buttonFaceVerifyCancel.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    cancelVerification();
                }
            });
            return;
        }

        textViewFaceVerifyStatus.setText("Khuôn mặt không khớp với hồ sơ eKYC");
        textViewFaceVerifyAttempts.setText(
                "Lần thất bại: " + failedAttempts + "/" + MAX_ATTEMPTS
        );
        buttonFaceVerifyRetry.setText("Thử lại");
        buttonFaceVerifyRetry.setVisibility(View.VISIBLE);
    }

    private void cancelVerification() {
        setResult(RESULT_CANCELED);
        finish();
    }

    @Override
    public void onBackPressed() {
        cancelVerification();
    }
}