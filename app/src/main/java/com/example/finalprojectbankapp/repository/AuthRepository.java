package com.example.finalprojectbankapp.repository;

import androidx.annotation.NonNull;

import com.example.finalprojectbankapp.model.User;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class AuthRepository {
    private final FirebaseAuth firebaseAuth = FirebaseAuth.getInstance();
    private final FirebaseFirestore firebaseFirestore = FirebaseFirestore.getInstance();

    public interface LoginCallback {
        void onSuccess(User user);
        void onError(String message);
    }

    public boolean isLoggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    public void signOut() {
        firebaseAuth.signOut();
    }

    public void signIn(String email, String password, final  LoginCallback callback) {
        firebaseAuth.signInWithEmailAndPassword(email, password).addOnSuccessListener(new OnSuccessListener<AuthResult>() {
            @Override
            public void onSuccess(AuthResult authResult) {
                loadCurentUser(callback);
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception e) {
                callback.onError(transLateAuthError(e));
            }
        });
    }

    public void loadCurentUser(final LoginCallback callback) {
        FirebaseUser firebaseUser = firebaseAuth.getCurrentUser();
        if (firebaseUser == null) {
            callback.onError(("ban chua dang nhap"));
        }

        final String userID = firebaseUser.getUid();

        firebaseFirestore.collection("users").document(userID).get().addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
            @Override
            public void onSuccess(DocumentSnapshot documentSnapshot) {
                User user = documentSnapshot.toObject(User.class);

                if (user == null) {
                    firebaseAuth.signOut();
                    callback.onError("Tài khoản chưa có hồ sơ trên hệ thống");
                    return;
                }
                if ("locked".equals(user.getStatus())) {
                    firebaseAuth.signOut();
                    callback.onError("Tài khoản đã bị khóa");
                    return;
                }

                user.setUid(userID);
                callback.onSuccess(user);
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception e) {
                callback.onError("Không đọc được hồ sơ" + e.getMessage());
            }
        });
    }

    private String transLateAuthError(Exception e) {
        if (e instanceof FirebaseAuthInvalidUserException) {
            return "Tài khoản không tồn tại";
        }
        if (e instanceof FirebaseAuthInvalidCredentialsException) {
            return "Email hoặc mật khẩu không đúng";
        }
        if (e instanceof FirebaseNetworkException) {
            return "Mất kết nối mạng, vui lòng thử lại";
        }
        return "Đăng nhập thất bại: " + e.getMessage();
    }
}



































