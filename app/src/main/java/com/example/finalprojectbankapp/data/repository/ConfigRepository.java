package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class ConfigRepository {

    public static final long DEFAULT_FACE_THRESHOLD = 10000000L;

    private static final String COLLECTION_CONFIG = "config";
    private static final String DOCUMENT_LIMITS = "limits";
    private static final String FIELD_FACE_THRESHOLD = "faceThreshold";

    private final FirebaseFirestore firebaseFirestore =
            FirebaseFirestore.getInstance();

    public interface LongCallback {
        void onSuccess(long value);

        void onError(String message);
    }

    // Chưa có tài liệu hoặc field thì dùng mặc định 10.000.000.
    // Lỗi mạng thì báo lỗi (không bỏ qua bước quét mặt).
    public void getFaceThreshold(final LongCallback callback) {
        firebaseFirestore.collection(COLLECTION_CONFIG)
                .document(DOCUMENT_LIMITS)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot snapshot) {
                        if (snapshot != null && snapshot.exists()
                                && snapshot.getLong(FIELD_FACE_THRESHOLD) != null) {
                            callback.onSuccess(
                                    snapshot.getLong(FIELD_FACE_THRESHOLD).longValue()
                            );
                        } else {
                            callback.onSuccess(DEFAULT_FACE_THRESHOLD);
                        }
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(
                                "Không đọc được cấu hình hạn mức: "
                                        + exception.getMessage()
                        );
                    }
                });
    }
}