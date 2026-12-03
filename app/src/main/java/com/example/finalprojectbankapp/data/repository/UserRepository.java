package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;

import com.example.finalprojectbankapp.data.model.User;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

public class UserRepository {

    private static final String COLLECTION_USERS = "users";

    private final FirebaseFirestore firebaseFirestore = FirebaseFirestore.getInstance();

    public interface UserCallback {
        void onSuccess(User user);

        void onError(String message);
    }

    public void getUserById(String uid, final UserCallback callback) {
        android.util.Log.d("UserRepository", "Đang đọc hồ sơ tại users/" + uid);
        firebaseFirestore.collection(COLLECTION_USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        if (!documentSnapshot.exists()) {
                            callback.onError("Không tìm thấy hồ sơ người dùng");
                            return;
                        }

                        User user = documentSnapshot.toObject(User.class);
                        if (user == null) {
                            callback.onError("Dữ liệu người dùng không hợp lệ");
                            return;
                        }

                        user.setUid(documentSnapshot.getId());
                        callback.onSuccess(user);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateFirestoreError(exception));
                    }
                });
    }

    private String translateFirestoreError(Exception exception) {
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreException = (FirebaseFirestoreException) exception;
            FirebaseFirestoreException.Code errorCode = firestoreException.getCode();

            if (errorCode == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return "Mất kết nối mạng, vui lòng thử lại";
            }
            if (errorCode == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Không có quyền truy cập dữ liệu";
            }
        }
        return "Không đọc được dữ liệu: " + exception.getMessage();
    }
}