package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;

public class AuthRepository {

    private final FirebaseAuth firebaseAuth = FirebaseAuth.getInstance();

    public interface LoginCallback {
        void onSuccess();

        void onError(String message);
    }

    public void signIn(String email, String password, final LoginCallback callback) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult authResult) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateAuthError(exception));
                    }
                });
    }

    public String getCurrentUserId() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            return null;
        }
        return currentUser.getUid();
    }

    public void signOut() {
        firebaseAuth.signOut();
    }

    private String translateAuthError(Exception exception) {
        if (exception instanceof FirebaseAuthInvalidUserException) {
            return "Tài khoản không tồn tại";
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return "Email hoặc mật khẩu không đúng";
        }
        if (exception instanceof FirebaseNetworkException) {
            return "Mất kết nối mạng, vui lòng thử lại";
        }
        return "Đăng nhập thất bại: " + exception.getMessage();
    }
}