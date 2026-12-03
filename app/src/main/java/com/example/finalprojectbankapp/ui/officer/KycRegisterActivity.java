package com.example.finalprojectbankapp.ui.officer;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Base64;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.FaceTemplate;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.ui.common.FaceCaptureActivity;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.FaceImageProcessor;
import com.example.finalprojectbankapp.util.Resource;
import com.example.finalprojectbankapp.util.FaceEmbedder;

import java.util.ArrayList;
import java.util.List;
import java.io.File;
import java.io.IOException;

public class KycRegisterActivity extends AppCompatActivity {

    public static final String EXTRA_CUSTOMER_UID = "customer_uid";
    public static final String EXTRA_CUSTOMER_NAME = "customer_name";
    public static final String EXTRA_KYC_STATUS = "customer_kyc_status";

    private TextView textViewKycCustomerName;
    private TextView textViewKycStatus;
    private TextView textViewKycImageCaption;
    private TextView textViewKycError;
    private TextView textViewKycSuccess;
    private ImageView imageViewKycFace;
    private Button buttonKycCapture;
    private Button buttonKycSave;
    private ProgressBar progressBarKyc;

    private KycViewModel kycViewModel;

    private String customerUid;
    private String customerName;
    private String oldKycStatus;

    // Ảnh vừa chụp, đang chờ Officer bấm Lưu.
    private String pendingImageBase64;
    private List<Double> pendingEmbedding;

    private ActivityResultLauncher<Intent> captureLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        String userRole = getIntent().getStringExtra(
                ScreenNavigator.EXTRA_USER_ROLE
        );

        if (!User.ROLE_OFFICER.equals(userRole)) {
            finish();
            return;
        }

        customerUid = getIntent().getStringExtra(EXTRA_CUSTOMER_UID);
        customerName = getIntent().getStringExtra(EXTRA_CUSTOMER_NAME);
        oldKycStatus = getIntent().getStringExtra(EXTRA_KYC_STATUS);

        if (customerUid == null || customerUid.trim().isEmpty()) {
            Toast.makeText(this, "Không tìm thấy mã khách hàng",
                    Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        if (oldKycStatus == null) {
            oldKycStatus = User.KYC_NONE;
        }

        setContentView(R.layout.activity_kyc_register);
        setTitle("Đăng ký eKYC");

        ActionBar actionBar = getSupportActionBar();

        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();
        setupCaptureLauncher();
        setupViewModel();
        setupButtons();

        textViewKycCustomerName.setText(customerName == null ? "" : customerName);

        kycViewModel.loadFace(customerUid);
    }

    private void findViews() {
        textViewKycCustomerName = findViewById(R.id.textViewKycCustomerName);
        textViewKycStatus = findViewById(R.id.textViewKycStatus);
        textViewKycImageCaption = findViewById(R.id.textViewKycImageCaption);
        textViewKycError = findViewById(R.id.textViewKycError);
        textViewKycSuccess = findViewById(R.id.textViewKycSuccess);
        imageViewKycFace = findViewById(R.id.imageViewKycFace);
        buttonKycCapture = findViewById(R.id.buttonKycCapture);
        buttonKycSave = findViewById(R.id.buttonKycSave);
        progressBarKyc = findViewById(R.id.progressBarKyc);
    }

    private void setupCaptureLauncher() {
        captureLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult activityResult) {
                        handleCaptureResult(activityResult);
                    }
                }
        );
    }

    private void setupViewModel() {
        kycViewModel = new ViewModelProvider(this).get(KycViewModel.class);

        kycViewModel.getFaceResult().observe(
                this,
                new Observer<Resource<FaceTemplate>>() {
                    @Override
                    public void onChanged(Resource<FaceTemplate> resource) {
                        showFaceResult(resource);
                    }
                }
        );

        kycViewModel.getSaveResult().observe(
                this,
                new Observer<Resource<Boolean>>() {
                    @Override
                    public void onChanged(Resource<Boolean> resource) {
                        showSaveResult(resource);
                    }
                }
        );
    }

    private void setupButtons() {
        buttonKycCapture.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                hideMessages();
                Intent captureIntent = new Intent(
                        KycRegisterActivity.this,
                        FaceCaptureActivity.class
                );
                captureLauncher.launch(captureIntent);
            }
        });

        buttonKycSave.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                hideMessages();
                kycViewModel.saveFace(
                        customerUid,
                        oldKycStatus,
                        pendingImageBase64,
                        pendingEmbedding
                );
            }
        });
    }

    private void handleCaptureResult(ActivityResult activityResult) {
        if (activityResult.getResultCode() != RESULT_OK
                || activityResult.getData() == null) {
            return;
        }

        String imagePath = activityResult.getData().getStringExtra(
                FaceCaptureActivity.EXTRA_IMAGE_PATH
        );

        if (imagePath == null) {
            showError("Không nhận được ảnh khuôn mặt");
            return;
        }

        try {
            File imageFile = new File(imagePath);
            byte[] jpegBytes = FaceImageProcessor.readFile(imageFile);

            Bitmap bitmap = BitmapFactory.decodeByteArray(
                    jpegBytes, 0, jpegBytes.length
            );

            if (bitmap == null) {
                showError("Ảnh khuôn mặt không hợp lệ");
                return;
            }

            pendingImageBase64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP);
                    pendingEmbedding = computeEmbedding(bitmap);

            imageViewKycFace.setImageBitmap(bitmap);
            textViewKycImageCaption.setText(
                    "Ảnh mới chụp (" + (jpegBytes.length / 1024) + " KB), chưa lưu"
            );
            buttonKycSave.setEnabled(true);
        } catch (IOException exception) {
            showError("Không đọc được ảnh: " + exception.getMessage());
        }
    }

    private void showFaceResult(Resource<FaceTemplate> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            progressBarKyc.setVisibility(View.VISIBLE);
            return;
        }

        progressBarKyc.setVisibility(View.GONE);

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        FaceTemplate faceTemplate = resource.getData();

        if (faceTemplate == null || faceTemplate.getImageBase64() == null) {
            textViewKycStatus.setText("Trạng thái eKYC: Chưa đăng ký khuôn mặt");
            return;
        }

        textViewKycStatus.setText("Trạng thái eKYC: Đã đăng ký khuôn mặt");

        // Chỉ hiện ảnh đã lưu khi chưa có ảnh mới chụp đang chờ lưu.
        if (pendingImageBase64 == null) {
            byte[] imageBytes = Base64.decode(
                    faceTemplate.getImageBase64(), Base64.DEFAULT
            );
            Bitmap bitmap = BitmapFactory.decodeByteArray(
                    imageBytes, 0, imageBytes.length
            );
            imageViewKycFace.setImageBitmap(bitmap);
            textViewKycImageCaption.setText("Ảnh đã đăng ký");
        }
    }

    private void showSaveResult(Resource<Boolean> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            progressBarKyc.setVisibility(View.VISIBLE);
            buttonKycSave.setEnabled(false);
            buttonKycCapture.setEnabled(false);
            return;
        }

        progressBarKyc.setVisibility(View.GONE);
        buttonKycCapture.setEnabled(true);

        if (resource.getState() == Resource.State.ERROR) {
            buttonKycSave.setEnabled(pendingImageBase64 != null);
            showError(resource.getMessage());
            return;
        }

        // Lưu thành công.
        pendingImageBase64 = null;
        pendingEmbedding = null;
        oldKycStatus = User.KYC_VERIFIED;
        buttonKycSave.setEnabled(false);

        File cacheFile = new File(getCacheDir(), FaceImageProcessor.CACHE_FILE_NAME);

        if (cacheFile.exists()) {
            cacheFile.delete();
        }

        textViewKycSuccess.setText("Đăng ký eKYC thành công");
        textViewKycSuccess.setVisibility(View.VISIBLE);
        textViewKycError.setVisibility(View.GONE);

        kycViewModel.loadFace(customerUid);
    }

    // Tính vector đặc trưng; nếu lỗi thì trả về danh sách rỗng (lúc quét mặt sẽ tính lại từ ảnh).
    private List<Double> computeEmbedding(Bitmap bitmap) {
        List<Double> embeddingList = new ArrayList<Double>();
        FaceEmbedder embedder = null;

        try {
            embedder = new FaceEmbedder(this);
            float[] vector = embedder.embed(bitmap);

            for (int index = 0; index < vector.length; index++) {
                embeddingList.add(Double.valueOf(vector[index]));
            }
        } catch (Exception exception) {
            embeddingList.clear();
        } finally {
            if (embedder != null) {
                embedder.close();
            }
        }

        return embeddingList;
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void showError(String message) {
        textViewKycError.setText(message);
        textViewKycError.setVisibility(View.VISIBLE);
        textViewKycSuccess.setVisibility(View.GONE);
    }

    private void hideMessages() {
        textViewKycError.setVisibility(View.GONE);
        textViewKycSuccess.setVisibility(View.GONE);
    }
}