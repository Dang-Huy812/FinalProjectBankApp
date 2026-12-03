package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;

import com.example.finalprojectbankapp.data.model.FaceTemplate;
import com.example.finalprojectbankapp.data.model.User;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KycRepository {

    private static final String COLLECTION_USERS = "users";
    private static final String COLLECTION_KYC = "kyc";
    private static final String DOCUMENT_FACE = "face";
    private static final String COLLECTION_AUDIT_LOGS = "audit_logs";

    private final FirebaseFirestore firebaseFirestore =
            FirebaseFirestore.getInstance();

    public interface FaceCallback {
        // faceTemplate là null nếu khách chưa đăng ký khuôn mặt.
        void onSuccess(FaceTemplate faceTemplate);

        void onError(String message);
    }

    public interface SaveFaceCallback {
        void onSuccess();

        void onError(String message);
    }

    private DocumentReference getFaceReference(String customerUid) {
        return firebaseFirestore
                .collection(COLLECTION_USERS)
                .document(customerUid)
                .collection(COLLECTION_KYC)
                .document(DOCUMENT_FACE);
    }

    public void loadFace(String customerUid, final FaceCallback callback) {
        getFaceReference(customerUid).get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot snapshot) {
                        if (snapshot == null || !snapshot.exists()) {
                            callback.onSuccess(null);
                            return;
                        }

                        FaceTemplate faceTemplate =
                                snapshot.toObject(FaceTemplate.class);
                        callback.onSuccess(faceTemplate);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateError(exception));
                    }
                });
    }

    // Ghi 3 thứ trong cùng một batch: ảnh mặt, kycStatus của khách, audit log.
    public void saveFace(
            final String customerUid,
            String oldKycStatus,
            String imageBase64,
            List<Double> embedding,
            String officerUid,
            final SaveFaceCallback callback) {

        Map<String, Object> faceData = new HashMap<String, Object>();
        faceData.put("imageBase64", imageBase64);
        if (embedding != null && embedding.size() == 192) {
            faceData.put("embedding", embedding);
            faceData.put("embeddingModel",
                    FaceTemplate.EMBEDDING_MODEL_MOBILEFACENET);
        } else {
            faceData.put("embedding", new ArrayList<Double>());
            faceData.put("embeddingModel", FaceTemplate.EMBEDDING_MODEL_PENDING);
        }
        faceData.put("capturedBy", officerUid);
        faceData.put("capturedAt", FieldValue.serverTimestamp());

        Map<String, Object> userUpdates = new HashMap<String, Object>();
        userUpdates.put("kycStatus", User.KYC_VERIFIED);
        userUpdates.put("kycBy", officerUid);
        userUpdates.put("kycAt", FieldValue.serverTimestamp());
        userUpdates.put("updatedAt", FieldValue.serverTimestamp());

        Map<String, Object> change = new HashMap<String, Object>();
        change.put("field", "kycStatus");
        change.put("oldValue", oldKycStatus);
        change.put("newValue", User.KYC_VERIFIED);

        List<Map<String, Object>> changes = new ArrayList<Map<String, Object>>();
        changes.add(change);

        Map<String, Object> auditLog = new HashMap<String, Object>();
        auditLog.put("actorUid", officerUid);
        auditLog.put("actorRole", User.ROLE_OFFICER);
        auditLog.put("action", "REGISTER_FACE");
        auditLog.put("targetType", "user");
        auditLog.put("targetId", customerUid);
        auditLog.put("changes", changes);
        auditLog.put("createdAt", FieldValue.serverTimestamp());

        WriteBatch batch = firebaseFirestore.batch();

        batch.set(getFaceReference(customerUid), faceData);

        batch.update(
                firebaseFirestore.collection(COLLECTION_USERS)
                        .document(customerUid),
                userUpdates
        );

        batch.set(
                firebaseFirestore.collection(COLLECTION_AUDIT_LOGS).document(),
                auditLog
        );

        batch.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        callback.onSuccess();
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateError(exception));
                    }
                });
    }

    private String translateError(Exception exception) {
        if (exception instanceof FirebaseNetworkException) {
            return "Không có kết nối mạng";
        }

        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreException =
                    (FirebaseFirestoreException) exception;

            if (firestoreException.getCode()
                    == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Bạn không có quyền thực hiện thao tác này";
            }

            if (firestoreException.getCode()
                    == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return "Không thể kết nối tới máy chủ";
            }
        }

        return "Có lỗi xảy ra: " + exception.getMessage();
    }
}