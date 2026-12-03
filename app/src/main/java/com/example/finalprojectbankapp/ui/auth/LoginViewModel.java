package com.example.finalprojectbankapp.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.UserRepository;
import com.example.finalprojectbankapp.util.Resource;

public class LoginViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final UserRepository userRepository = new UserRepository();

    private final MutableLiveData<Resource<User>> loginResult = new MutableLiveData<Resource<User>>();

    public LiveData<Resource<User>> getLoginResult() {
        return loginResult;
    }

    public void login(String email, String password) {
        loginResult.setValue(Resource.<User>loading());

        authRepository.signIn(email, password, new AuthRepository.LoginCallback() {
            @Override
            public void onSuccess() {
                loadUserProfile();
            }

            @Override
            public void onError(String message) {
                loginResult.setValue(Resource.<User>error(message));
            }
        });
    }

    private void loadUserProfile() {
        String currentUserId = authRepository.getCurrentUserId();
        if (currentUserId == null) {
            loginResult.setValue(Resource.<User>error("Không xác định được tài khoản đăng nhập"));
            return;
        }

        userRepository.getUserById(currentUserId, new UserRepository.UserCallback() {
            @Override
            public void onSuccess(User user) {
                checkUserAllowed(user);
            }

            @Override
            public void onError(String message) {
                authRepository.signOut();
                loginResult.setValue(Resource.<User>error(message));
            }
        });
    }

    private void checkUserAllowed(User user) {
        if (user.isLocked()) {
            authRepository.signOut();
            loginResult.setValue(Resource.<User>error("Tài khoản đã bị khoá, vui lòng liên hệ ngân hàng"));
            return;
        }

        if (!user.isOfficer() && !user.isCustomer()) {
            authRepository.signOut();
            loginResult.setValue(Resource.<User>error("Tài khoản chưa được phân quyền"));
            return;
        }

        loginResult.setValue(Resource.success(user));
    }
}