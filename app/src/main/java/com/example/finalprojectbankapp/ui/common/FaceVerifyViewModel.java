package com.example.finalprojectbankapp.ui.common;

import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.finalprojectbankapp.data.model.FaceMatchResult;
import com.example.finalprojectbankapp.data.model.FaceTemplate;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.KycRepository;
import com.example.finalprojectbankapp.util.FaceEmbedder;
import com.example.finalprojectbankapp.util.FaceMatcher;
import com.example.finalprojectbankapp.util.Resource;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FaceVerifyViewModel extends AndroidViewModel {

    private final KycRepository kycRepository = new KycRepository();
    private final AuthRepository authRepository = new AuthRepository();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private final MutableLiveData<Resource<Boolean>> storedFaceResult =
            new MutableLiveData<Resource<Boolean>>();

    private final MutableLiveData<Resource<FaceMatchResult>> verifyResult =
            new MutableLiveData<Resource<FaceMatchResult>>();

    private float[] storedEmbedding;
    private boolean captureAutoStarted;

    public FaceVerifyViewModel(@NonNull Application application) {
        super(application);
    }

    public LiveData<Resource<Boolean>> getStoredFaceResult() {
        return storedFaceResult;
    }

    public LiveData<Resource<FaceMatchResult>> getVerifyResult() {
        return verifyResult;
    }

    public boolean isCaptureAutoStarted() {
        return captureAutoStarted;
    }

    public void markCaptureAutoStarted() {
        captureAutoStarted = true;
    }

    // Sau khi màn hình xử lý xong kết quả, xoá đi để xoay màn hình không xử lý lại.
    public void clearVerifyResult() {
        verifyResult.setValue(null);
    }

    public void loadStoredFace() {
        if (storedEmbedding != null) {
            storedFaceResult.setValue(Resource.success(Boolean.TRUE));
            return;
        }

        String uid = authRepository.getCurrentUserId();

        if (uid == null) {
            storedFaceResult.setValue(Resource.<Boolean>error(
                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        storedFaceResult.setValue(Resource.<Boolean>loading());

        kycRepository.loadFace(uid, new KycRepository.FaceCallback() {
            @Override
            public void onSuccess(FaceTemplate faceTemplate) {
                if (faceTemplate == null || faceTemplate.getImageBase64() == null) {
                    storedFaceResult.setValue(Resource.<Boolean>error(
                            "Bạn chưa đăng ký eKYC. Vui lòng gặp nhân viên ngân hàng."));
                    return;
                }

                prepareStoredEmbedding(faceTemplate);
            }

            @Override
            public void onError(String message) {
                storedFaceResult.setValue(Resource.<Boolean>error(message));
            }
        });
    }

    private void prepareStoredEmbedding(final FaceTemplate faceTemplate) {
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    float[] vector = readSavedVector(faceTemplate);

                    // Khách đăng ký từ trước khi có model: tính vector từ ảnh đã lưu.
                    if (vector == null) {
                        byte[] imageBytes = Base64.decode(
                                faceTemplate.getImageBase64(), Base64.DEFAULT
                        );
                        Bitmap bitmap = BitmapFactory.decodeByteArray(
                                imageBytes, 0, imageBytes.length
                        );

                        if (bitmap == null) {
                            storedFaceResult.postValue(Resource.<Boolean>error(
                                    "Ảnh khuôn mặt đã đăng ký không hợp lệ"));
                            return;
                        }

                        vector = computeEmbedding(bitmap);
                    }

                    storedEmbedding = vector;
                    storedFaceResult.postValue(Resource.success(Boolean.TRUE));
                } catch (Exception exception) {
                    Log.e("FaceVerify", "Loi xu ly khuon mat da luu", exception);
                    storedFaceResult.postValue(Resource.<Boolean>error(
                            "Không xử lý được dữ liệu khuôn mặt đã đăng ký"));
                }
            }
        });
    }

    // Trả về null nếu vector đã lưu không dùng được.
    private float[] readSavedVector(FaceTemplate faceTemplate) {
        List<Double> savedEmbedding = faceTemplate.getEmbedding();

        boolean usable = savedEmbedding != null
                && savedEmbedding.size() == FaceEmbedder.EMBEDDING_SIZE
                && FaceTemplate.EMBEDDING_MODEL_MOBILEFACENET.equals(
                faceTemplate.getEmbeddingModel());

        if (!usable) {
            return null;
        }

        float[] vector = new float[savedEmbedding.size()];

        for (int index = 0; index < vector.length; index++) {
            vector[index] = savedEmbedding.get(index).floatValue();
        }

        return vector;
    }

    private float[] computeEmbedding(Bitmap bitmap) throws IOException {
        FaceEmbedder embedder = new FaceEmbedder(getApplication());

        try {
            return embedder.embed(bitmap);
        } finally {
            embedder.close();
        }
    }

    public void verify(final String capturedImagePath) {
        if (storedEmbedding == null) {
            verifyResult.setValue(Resource.<FaceMatchResult>error(
                    "Chưa tải được dữ liệu khuôn mặt đã đăng ký"));
            return;
        }

        verifyResult.setValue(Resource.<FaceMatchResult>loading());

        executor.execute(new Runnable() {
            @Override
            public void run() {
                File imageFile = new File(capturedImagePath);

                try {
                    byte[] jpegBytes = com.example.finalprojectbankapp.util
                            .FaceImageProcessor.readFile(imageFile);

                    Bitmap bitmap = BitmapFactory.decodeByteArray(
                            jpegBytes, 0, jpegBytes.length
                    );

                    if (bitmap == null) {
                        verifyResult.postValue(Resource.<FaceMatchResult>error(
                                "Ảnh vừa chụp không hợp lệ"));
                        return;
                    }

                    float[] capturedVector = computeEmbedding(bitmap);
                    double similarity =
                            FaceMatcher.cosineSimilarity(storedEmbedding, capturedVector);
                    boolean matched = FaceMatcher.isMatch(similarity);

                    Log.d("FaceMatch", "similarity=" + similarity
                            + " threshold=" + FaceMatcher.MATCH_THRESHOLD
                            + " matched=" + matched);

                    verifyResult.postValue(Resource.success(
                            new FaceMatchResult(similarity, matched)));
                } catch (Exception exception) {
                    Log.e("FaceVerify", "Loi so khop khuon mat", exception);
                    verifyResult.postValue(Resource.<FaceMatchResult>error(
                            "Không so khớp được khuôn mặt, vui lòng thử lại"));
                } finally {
                    // Xoá ảnh tạm trong cache sau khi dùng.
                    if (imageFile.exists()) {
                        imageFile.delete();
                    }
                }
            }
        });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        executor.shutdown();
    }
}