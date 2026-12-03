package com.example.finalprojectbankapp.ui.common;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.activity.result.ActivityResultCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.util.FaceImageProcessor;
import com.example.finalprojectbankapp.util.FaceQualityChecker;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import androidx.annotation.NonNull;

import java.io.File;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

// Màn chụp mặt dùng chung (Officer đăng ký ở việc 16, khách quét mặt ở việc 17).
// Kết quả trả về: EXTRA_IMAGE_PATH = đường dẫn file JPEG trong cache.
public class FaceCaptureActivity extends AppCompatActivity {

    public static final String EXTRA_IMAGE_PATH = "extra_face_image_path";

    private static final int REQUIRED_STABLE_FRAMES = 5;
    private static final int REQUIRED_OPEN_FRAMES_BEFORE_BLINK = 3;

    private PreviewView previewViewFaceCapture;
    private TextView textViewFaceCaptureHint;
    private Button buttonFaceCaptureCancel;

    private ExecutorService analysisExecutor;
    private FaceDetector faceDetector;
    private final FaceQualityChecker qualityChecker = new FaceQualityChecker();

    private int openFrameCount = 0;
    private boolean livenessPassed = false;
    private boolean captureFinished = false;

    private ActivityResultLauncher<String> permissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_face_capture);

        previewViewFaceCapture = findViewById(R.id.previewViewFaceCapture);
        textViewFaceCaptureHint = findViewById(R.id.textViewFaceCaptureHint);
        buttonFaceCaptureCancel = findViewById(R.id.buttonFaceCaptureCancel);

        buttonFaceCaptureCancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                setResult(RESULT_CANCELED);
                finish();
            }
        });

        analysisExecutor = Executors.newSingleThreadExecutor();

        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .build();
        faceDetector = FaceDetection.getClient(options);

        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                new ActivityResultCallback<Boolean>() {
                    @Override
                    public void onActivityResult(Boolean granted) {
                        if (granted != null && granted.booleanValue()) {
                            startCamera();
                        } else {
                            Toast.makeText(
                                    FaceCaptureActivity.this,
                                    "Cần cấp quyền camera để chụp khuôn mặt",
                                    Toast.LENGTH_LONG
                            ).show();
                            setResult(RESULT_CANCELED);
                            finish();
                        }
                    }
                }
        );

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        final ListenableFuture<ProcessCameraProvider> providerFuture =
                ProcessCameraProvider.getInstance(this);

        providerFuture.addListener(new Runnable() {
            @Override
            public void run() {
                try {
                    ProcessCameraProvider cameraProvider = providerFuture.get();
                    bindCameraUseCases(cameraProvider);
                } catch (ExecutionException exception) {
                    showHint("Không mở được camera");
                } catch (InterruptedException exception) {
                    showHint("Không mở được camera");
                }
            }
        }, ContextCompat.getMainExecutor(this));
    }

    @androidx.annotation.OptIn(markerClass = ExperimentalGetImage.class)
    private void bindCameraUseCases(ProcessCameraProvider cameraProvider) {
        Preview preview = new Preview.Builder().build();
        preview.setSurfaceProvider(previewViewFaceCapture.getSurfaceProvider());

        ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build();

        imageAnalysis.setAnalyzer(analysisExecutor, new ImageAnalysis.Analyzer() {
            @Override
            public void analyze(@NonNull ImageProxy imageProxy) {
                analyzeFrame(imageProxy);
            }
        });

        cameraProvider.unbindAll();
        cameraProvider.bindToLifecycle(
                this,
                CameraSelector.DEFAULT_FRONT_CAMERA,
                preview,
                imageAnalysis
        );
    }

    @androidx.annotation.OptIn(markerClass = ExperimentalGetImage.class)
    private void analyzeFrame(final ImageProxy imageProxy) {
        if (captureFinished || imageProxy.getImage() == null) {
            imageProxy.close();
            return;
        }

        final int rotation = imageProxy.getImageInfo().getRotationDegrees();

        final int frameWidth;
        final int frameHeight;

        if (rotation == 90 || rotation == 270) {
            frameWidth = imageProxy.getHeight();
            frameHeight = imageProxy.getWidth();
        } else {
            frameWidth = imageProxy.getWidth();
            frameHeight = imageProxy.getHeight();
        }

        InputImage inputImage = InputImage.fromMediaImage(
                imageProxy.getImage(), rotation
        );

        faceDetector.process(inputImage)
                .addOnSuccessListener(new OnSuccessListener<List<Face>>() {
                    @Override
                    public void onSuccess(List<Face> faces) {
                        handleFaces(faces, imageProxy, frameWidth, frameHeight, rotation);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        showHint("Không phân tích được khung hình");
                    }
                })
                .addOnCompleteListener(new OnCompleteListener<List<Face>>() {
                    @Override
                    public void onComplete(@NonNull Task<List<Face>> task) {
                        imageProxy.close();
                    }
                });
    }

    private void handleFaces(
            List<Face> faces,
            ImageProxy imageProxy,
            int frameWidth,
            int frameHeight,
            int rotation) {

        if (captureFinished) {
            return;
        }

        FaceQualityChecker.Result result =
                qualityChecker.evaluate(faces, frameWidth, frameHeight);

        if (result == FaceQualityChecker.Result.NO_FACE) {
            resetProgress();
            showHint("Không thấy khuôn mặt. Đưa mặt vào khung hình");
            return;
        }

        if (result == FaceQualityChecker.Result.MULTIPLE_FACES) {
            resetProgress();
            showHint("Chỉ được có một khuôn mặt trong khung hình");
            return;
        }

        if (result == FaceQualityChecker.Result.TOO_SMALL) {
            showHint("Đưa điện thoại lại gần hơn");
            return;
        }

        if (result == FaceQualityChecker.Result.NOT_FRONTAL) {
            showHint("Hãy nhìn thẳng vào camera, giữ đầu thẳng");
            return;
        }

        Face face = faces.get(0);

        if (result == FaceQualityChecker.Result.EYES_CLOSED) {
            boolean blinkDetected = !livenessPassed
                    && openFrameCount >= REQUIRED_OPEN_FRAMES_BEFORE_BLINK
                    && qualityChecker.areEyesClosed(face);

            if (blinkDetected) {
                livenessPassed = true;
                showHint("Đã nhận chớp mắt. Mở mắt nhìn thẳng");
            } else {
                showHint("Hãy mở to mắt");
            }
            return;
        }

        // result == GOOD
        openFrameCount++;

        if (!livenessPassed) {
            if (openFrameCount < REQUIRED_STABLE_FRAMES) {
                showHint("Giữ yên, nhìn thẳng vào camera");
                return;
            }

            if (qualityChecker.isSmiling(face)) {
                livenessPassed = true;
            } else {
                showHint("Hãy cười hoặc chớp mắt");
                return;
            }
        }

        captureFrame(face, imageProxy, rotation);
    }

    @androidx.annotation.OptIn(markerClass = ExperimentalGetImage.class)
    private void captureFrame(Face face, ImageProxy imageProxy, int rotation) {
        Bitmap rawBitmap = imageProxy.toBitmap();
        Bitmap rotatedBitmap = FaceImageProcessor.rotateBitmap(rawBitmap, rotation);
        Bitmap faceBitmap = FaceImageProcessor.cropFace(
                rotatedBitmap, face.getBoundingBox()
        );

        double sharpness = FaceImageProcessor.calculateSharpness(faceBitmap);
        Log.d("FaceCapture", "Do net = " + sharpness);

        if (sharpness < FaceImageProcessor.BLUR_THRESHOLD) {
            showHint("Ảnh bị mờ, hãy giữ chắc điện thoại");
            return;
        }

        Bitmap resizedBitmap = FaceImageProcessor.resizeToMaxSide(faceBitmap);
        byte[] jpegBytes = FaceImageProcessor.compressToJpeg(resizedBitmap);

        try {
            File file = FaceImageProcessor.saveToCache(this, jpegBytes);

            captureFinished = true;

            Intent resultIntent = new Intent();
            resultIntent.putExtra(EXTRA_IMAGE_PATH, file.getAbsolutePath());
            setResult(RESULT_OK, resultIntent);
            finish();
        } catch (java.io.IOException exception) {
            showHint("Không lưu được ảnh, thử lại");
        }
    }

    private void resetProgress() {
        openFrameCount = 0;
        livenessPassed = false;
    }

    private void showHint(final String message) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                textViewFaceCaptureHint.setText(message);
            }
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (faceDetector != null) {
            faceDetector.close();
        }

        if (analysisExecutor != null) {
            analysisExecutor.shutdown();
        }
    }
}