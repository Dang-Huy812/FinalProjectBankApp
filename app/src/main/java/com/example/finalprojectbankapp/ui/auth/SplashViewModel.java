package com.example.finalprojectbankapp.ui.auth;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.UserRepository;
import com.example.finalprojectbankapp.util.Resource;
import com.example.finalprojectbankapp.util.UserAccessChecker;

public class SplashViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final UserRepository userRepository = new UserRepository();

    private final MutableLiveData<Resource<User>> currentUserResult = new MutableLiveData<Resource<User>>();

    public LiveData<Resource<User>> getCurrentUserResult() {
        return currentUserResult;
    }

    public boolean hasSignedInUser() {
        return authRepository.getCurrentUserId() != null;
    }

    public void loadCurrentUser() {
        String currentUserId = authRepository.getCurrentUserId();
        if (currentUserId == null) {
            currentUserResult.setValue(Resource.<User>error("Chưa đăng nhập"));
            return;
        }

        currentUserResult.setValue(Resource.<User>loading());

        userRepository.getUserById(currentUserId, new UserRepository.UserCallback() {
            @Override
            public void onSuccess(User user) {
                String deniedMessage = UserAccessChecker.getDeniedMessage(user);

                if (deniedMessage != null) {
                    authRepository.signOut();
                    currentUserResult.setValue(Resource.<User>error(deniedMessage));
                    return;
                }

                currentUserResult.setValue(Resource.success(user));
            }

            @Override
            public void onError(String message) {
                currentUserResult.setValue(Resource.<User>error(message));
            }
        });
    }
}