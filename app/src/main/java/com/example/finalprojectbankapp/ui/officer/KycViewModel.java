package com.example.finalprojectbankapp.ui.officer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.FaceTemplate;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.KycRepository;
import com.example.finalprojectbankapp.util.Resource;

import java.util.List;

public class KycViewModel extends ViewModel {

    private final KycRepository kycRepository = new KycRepository();
    private final AuthRepository authRepository = new AuthRepository();

    private final MutableLiveData<Resource<FaceTemplate>> faceResult =
            new MutableLiveData<Resource<FaceTemplate>>();

    private final MutableLiveData<Resource<Boolean>> saveResult =
            new MutableLiveData<Resource<Boolean>>();

    public LiveData<Resource<FaceTemplate>> getFaceResult() {
        return faceResult;
    }

    public LiveData<Resource<Boolean>> getSaveResult() {
        return saveResult;
    }

    public void loadFace(String customerUid) {
        faceResult.setValue(Resource.<FaceTemplate>loading());

        kycRepository.loadFace(
                customerUid,
                new KycRepository.FaceCallback() {
                    @Override
                    public void onSuccess(FaceTemplate faceTemplate) {
                        // faceTemplate có thể là null (chưa đăng ký).
                        faceResult.setValue(Resource.success(faceTemplate));
                    }

                    @Override
                    public void onError(String message) {
                        faceResult.setValue(
                                Resource.<FaceTemplate>error(message)
                        );
                    }
                }
        );
    }

    public void saveFace(String customerUid, String oldKycStatus, String imageBase64, List<Double> embedding) {

        String officerUid = authRepository.getCurrentUserId();

        if (officerUid == null) {
            saveResult.setValue(
                    Resource.<Boolean>error("Phiên đăng nhập đã hết")
            );
            return;
        }

        if (imageBase64 == null || imageBase64.isEmpty()) {
            saveResult.setValue(
                    Resource.<Boolean>error("Chưa có ảnh khuôn mặt để lưu")
            );
            return;
        }

        saveResult.setValue(Resource.<Boolean>loading());

        kycRepository.saveFace(
                customerUid,
                oldKycStatus,
                imageBase64,
                embedding,
                officerUid,
                new KycRepository.SaveFaceCallback() {
                    @Override
                    public void onSuccess() {
                        saveResult.setValue(Resource.success(true));
                    }

                    @Override
                    public void onError(String message) {
                        saveResult.setValue(Resource.<Boolean>error(message));
                    }
                }
        );
    }
}