package com.example.finalprojectbankapp.ui.customer;

import android.net.Uri;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.ProfileRepository;
import com.example.finalprojectbankapp.util.Resource;

public class ProfileViewModel extends ViewModel {
    private final AuthRepository authRepository = new AuthRepository();
    private final ProfileRepository profileRepository = new ProfileRepository();
    private final MutableLiveData<Resource<User>> profileResult = new MutableLiveData<Resource<User>>();
    private final MutableLiveData<Resource<Boolean>> actionResult = new MutableLiveData<Resource<Boolean>>();
    private final MutableLiveData<Resource<Boolean>> passwordResult = new MutableLiveData<Resource<Boolean>>();

    public LiveData<Resource<User>> getProfileResult() { return profileResult; }
    public LiveData<Resource<Boolean>> getActionResult() { return actionResult; }
    public LiveData<Resource<Boolean>> getPasswordResult() { return passwordResult; }

    public void loadProfile() {
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            profileResult.setValue(Resource.<User>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }
        profileResult.setValue(Resource.<User>loading());
        profileRepository.getProfile(uid, new ProfileRepository.ProfileCallback() {
            @Override
            public void onSuccess(User user) { profileResult.setValue(Resource.success(user)); }
            @Override
            public void onError(String message) { profileResult.setValue(Resource.<User>error(message)); }
        });
    }

    public void updateProfile(String phone, String address) {
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            actionResult.setValue(Resource.<Boolean>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }
        actionResult.setValue(Resource.<Boolean>loading());
        profileRepository.updateProfile(uid, phone, address, new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() { actionResult.setValue(Resource.success(true)); }
            @Override
            public void onError(String message) { actionResult.setValue(Resource.<Boolean>error(message)); }
        });
    }

    public void uploadAvatar(Uri imageUri) {
        String uid = authRepository.getCurrentUserId();
        if (uid == null) {
            actionResult.setValue(Resource.<Boolean>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }
        actionResult.setValue(Resource.<Boolean>loading());
        profileRepository.uploadAvatar(uid, imageUri, new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() { actionResult.setValue(Resource.success(true)); }
            @Override
            public void onError(String message) { actionResult.setValue(Resource.<Boolean>error(message)); }
        });
    }

    public void changePassword(String currentPassword, String newPassword) {
        passwordResult.setValue(Resource.<Boolean>loading());
        profileRepository.changePassword(currentPassword, newPassword, new ProfileRepository.ActionCallback() {
            @Override
            public void onSuccess() { passwordResult.setValue(Resource.success(true)); }
            @Override
            public void onError(String message) { passwordResult.setValue(Resource.<Boolean>error(message)); }
        });
    }
}
