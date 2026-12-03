package com.example.finalprojectbankapp.data.repository;

import android.net.Uri;

import androidx.annotation.NonNull;

import com.example.finalprojectbankapp.data.model.User;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.EmailAuthProvider;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;
import com.google.firebase.storage.UploadTask;

import java.util.HashMap;
import java.util.Map;

public class ProfileRepository {

    private static final String COLLECTION_USERS = "users";

    private final FirebaseFirestore firebaseFirestore =
            FirebaseFirestore.getInstance();

    private final FirebaseAuth firebaseAuth =
            FirebaseAuth.getInstance();

    private final FirebaseStorage firebaseStorage =
            FirebaseStorage.getInstance();

    public interface ProfileCallback {
        void onSuccess(User user);

        void onError(String message);
    }

    public interface ActionCallback {
        void onSuccess();

        void onError(String message);
    }

    public void getProfile(String uid, final ProfileCallback callback) {
        firebaseFirestore.collection(COLLECTION_USERS)
                .document(uid)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        if (!documentSnapshot.exists()) {
                            callback.onError("Không tìm thấy hồ sơ cá nhân");
                            return;
                        }

                        User user = documentSnapshot.toObject(User.class);

                        if (user == null
                                || !User.ROLE_CUSTOMER.equals(user.getRole())) {
                            callback.onError("Thông tin tài khoản không hợp lệ");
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

    public void updateProfile(
            final String uid,
            final String phone,
            final String address,
            final ActionCallback callback) {

        firebaseFirestore.collection(COLLECTION_USERS)
                .whereEqualTo("phone", phone)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        for (DocumentSnapshot documentSnapshot
                                : querySnapshot.getDocuments()) {
                            if (!uid.equals(documentSnapshot.getId())) {
                                callback.onError(
                                        "Số điện thoại đã được tài khoản khác sử dụng"
                                );
                                return;
                            }
                        }

                        Map<String, Object> updates =
                                new HashMap<String, Object>();

                        updates.put("phone", phone);
                        updates.put("address", address);
                        updates.put("updatedAt", FieldValue.serverTimestamp());

                        firebaseFirestore.collection(COLLECTION_USERS)
                                .document(uid)
                                .update(updates)
                                .addOnSuccessListener(new OnSuccessListener<Void>() {
                                    @Override
                                    public void onSuccess(Void unused) {
                                        callback.onSuccess();
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception exception) {
                                        callback.onError(
                                                translateFirestoreError(exception)
                                        );
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateFirestoreError(exception));
                    }
                });
    }

    public void uploadAvatar(
            final String uid,
            Uri imageUri,
            final ActionCallback callback) {

        final StorageReference avatarReference = firebaseStorage
                .getReference()
                .child("users")
                .child(uid)
                .child("avatar")
                .child("profile.jpg");

        avatarReference.putFile(imageUri)
                .addOnSuccessListener(new OnSuccessListener<UploadTask.TaskSnapshot>() {
                    @Override
                    public void onSuccess(UploadTask.TaskSnapshot taskSnapshot) {
                        avatarReference.getDownloadUrl()
                                .addOnSuccessListener(new OnSuccessListener<Uri>() {
                                    @Override
                                    public void onSuccess(Uri downloadUri) {
                                        Map<String, Object> updates =
                                                new HashMap<String, Object>();

                                        updates.put("avatarUrl", downloadUri.toString());
                                        updates.put(
                                                "updatedAt",
                                                FieldValue.serverTimestamp()
                                        );

                                        firebaseFirestore.collection(COLLECTION_USERS)
                                                .document(uid)
                                                .update(updates)
                                                .addOnSuccessListener(
                                                        new OnSuccessListener<Void>() {
                                                            @Override
                                                            public void onSuccess(Void unused) {
                                                                callback.onSuccess();
                                                            }
                                                        }
                                                )
                                                .addOnFailureListener(
                                                        new OnFailureListener() {
                                                            @Override
                                                            public void onFailure(
                                                                    @NonNull Exception exception) {
                                                                callback.onError(
                                                                        translateFirestoreError(
                                                                                exception
                                                                        )
                                                                );
                                                            }
                                                        }
                                                );
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception exception) {
                                        callback.onError(
                                                "Không lấy được đường dẫn ảnh đại diện"
                                        );
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(
                                "Tải ảnh đại diện thất bại: " + exception.getMessage()
                        );
                    }
                });
    }

    public void changePassword(
            String currentPassword,
            final String newPassword,
            final ActionCallback callback) {

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser == null) {
            callback.onError("Phiên đăng nhập đã hết, vui lòng đăng nhập lại");
            return;
        }

        String email = currentUser.getEmail();

        if (email == null || email.trim().isEmpty()) {
            callback.onError("Không tìm thấy email đăng nhập của tài khoản");
            return;
        }

        AuthCredential credential = EmailAuthProvider.getCredential(
                email,
                currentPassword
        );

        currentUser.reauthenticate(credential)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        FirebaseUser authenticatedUser =
                                firebaseAuth.getCurrentUser();

                        if (authenticatedUser == null) {
                            callback.onError(
                                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"
                            );
                            return;
                        }

                        authenticatedUser.updatePassword(newPassword)
                                .addOnSuccessListener(new OnSuccessListener<Void>() {
                                    @Override
                                    public void onSuccess(Void unused) {
                                        callback.onSuccess();
                                    }
                                })
                                .addOnFailureListener(new OnFailureListener() {
                                    @Override
                                    public void onFailure(@NonNull Exception exception) {
                                        callback.onError(
                                                "Đổi mật khẩu thất bại: "
                                                        + exception.getMessage()
                                        );
                                    }
                                });
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(
                                "Mật khẩu hiện tại không chính xác hoặc phiên đăng nhập cần xác thực lại"
                        );
                    }
                });
    }

    private String translateFirestoreError(Exception exception) {
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreException =
                    (FirebaseFirestoreException) exception;

            FirebaseFirestoreException.Code errorCode =
                    firestoreException.getCode();

            if (errorCode == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return "Mất kết nối mạng, vui lòng thử lại";
            }

            if (errorCode == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Không có quyền cập nhật hồ sơ";
            }

            if (errorCode == FirebaseFirestoreException.Code.NOT_FOUND) {
                return "Không tìm thấy hồ sơ cần cập nhật";
            }
        }

        return "Lỗi dữ liệu: " + exception.getMessage();
    }
}
