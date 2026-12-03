package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;

import com.example.finalprojectbankapp.data.model.CreateCustomerRequest;
import com.example.finalprojectbankapp.data.model.User;
import com.google.android.gms.tasks.OnCompleteListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class CustomerRepository {

    private static final String COLLECTION_USERS = "users";
    private static final String FIELD_NATIONAL_ID = "nationalId";
    private static final String FIELD_PHONE = "phone";
    private static final String SECONDARY_APP_NAME = "customerCreator";

    private final FirebaseFirestore firebaseFirestore = FirebaseFirestore.getInstance();

    public interface CreateCustomerCallback {
        void onSuccess(String newCustomerUid);

        void onError(String message);
    }

    public interface CustomerListCallback {
        void onSuccess(List<User> customers);

        void onError(String message);
    }

    // Chuỗi các bước: kiểm tra trùng CCCD -> kiểm tra trùng SĐT
    // -> tạo tài khoản Auth (bằng FirebaseApp phụ) -> ghi hồ sơ users/{uid}.
    public void createCustomer(final CreateCustomerRequest request, final String officerUid,
                               final CreateCustomerCallback callback) {
        checkNationalIdNotUsed(request, officerUid, callback);
    }

    // Lấy danh sách khách đang hoạt động, sắp xếp theo tên (sắp ở máy để khỏi cần composite index).
    public void getActiveCustomers(final CustomerListCallback callback) {
        firebaseFirestore.collection(COLLECTION_USERS)
                .whereEqualTo("role", User.ROLE_CUSTOMER)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        List<User> customers = new ArrayList<User>();
                        for (DocumentSnapshot documentSnapshot : querySnapshot.getDocuments()) {
                            User user = documentSnapshot.toObject(User.class);
                            if (user == null) {
                                continue;
                            }
                            user.setUid(documentSnapshot.getId());
                            if (user.isActive()) {
                                customers.add(user);
                            }
                        }

                        Collections.sort(customers, new Comparator<User>() {
                            @Override
                            public int compare(User first, User second) {
                                return getSortName(first).compareToIgnoreCase(getSortName(second));
                            }
                        });
                        callback.onSuccess(customers);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateFirestoreError(exception));
                    }
                });
    }

    private String getSortName(User user) {
        if (user.getFullName() != null) {
            return user.getFullName();
        }
        if (user.getEmail() != null) {
            return user.getEmail();
        }
        return "";
    }

    private void checkNationalIdNotUsed(final CreateCustomerRequest request,
                                        final String officerUid,
                                        final CreateCustomerCallback callback) {
        firebaseFirestore.collection(COLLECTION_USERS)
                .whereEqualTo(FIELD_NATIONAL_ID, request.getNationalId())
                .limit(1)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        if (!querySnapshot.isEmpty()) {
                            callback.onError("CCCD này đã được đăng ký cho khách khác");
                            return;
                        }
                        checkPhoneNotUsed(request, officerUid, callback);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateFirestoreError(exception));
                    }
                });
    }

    private void checkPhoneNotUsed(final CreateCustomerRequest request,
                                   final String officerUid,
                                   final CreateCustomerCallback callback) {
        firebaseFirestore.collection(COLLECTION_USERS)
                .whereEqualTo(FIELD_PHONE, request.getPhone())
                .limit(1)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        if (!querySnapshot.isEmpty()) {
                            callback.onError("Số điện thoại này đã được đăng ký cho khách khác");
                            return;
                        }
                        createAuthAccount(request, officerUid, callback);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateFirestoreError(exception));
                    }
                });
    }

    private void createAuthAccount(final CreateCustomerRequest request,
                                   final String officerUid,
                                   final CreateCustomerCallback callback) {
        final FirebaseAuth secondaryAuth = getSecondaryAuth();

        secondaryAuth.createUserWithEmailAndPassword(
                        request.getEmail(), request.getTemporaryPassword())
                .addOnSuccessListener(new OnSuccessListener<AuthResult>() {
                    @Override
                    public void onSuccess(AuthResult authResult) {
                        FirebaseUser newUser = authResult.getUser();
                        if (newUser == null) {
                            secondaryAuth.signOut();
                            callback.onError("Không tạo được tài khoản đăng nhập");
                            return;
                        }
                        saveCustomerProfile(request, officerUid, newUser, secondaryAuth, callback);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateAuthError(exception));
                    }
                });
    }

    // Ghi hồ sơ bằng Firestore của officer (app chính), vì Security Rules chỉ cho officer tạo user.
    private void saveCustomerProfile(final CreateCustomerRequest request,
                                     final String officerUid,
                                     final FirebaseUser newUser,
                                     final FirebaseAuth secondaryAuth,
                                     final CreateCustomerCallback callback) {
        final String newUid = newUser.getUid();

        Map<String, Object> profile = new HashMap<String, Object>();
        profile.put("uid", newUid);
        profile.put("email", request.getEmail());
        profile.put("role", User.ROLE_CUSTOMER);
        profile.put("status", User.STATUS_ACTIVE);
        profile.put("fullName", request.getFullName());
        profile.put("nationalId", request.getNationalId());
        profile.put("phone", request.getPhone());
        profile.put("contactEmail", request.getEmail());
        profile.put("kycStatus", User.KYC_NONE);
        profile.put("createdBy", officerUid);
        profile.put("createdAt", FieldValue.serverTimestamp());
        profile.put("updatedAt", FieldValue.serverTimestamp());

        if (!request.getAddress().isEmpty()) {
            profile.put("address", request.getAddress());
        }

        Date dateOfBirth = request.getDateOfBirth();
        if (dateOfBirth != null) {
            profile.put("dateOfBirth", new Timestamp(dateOfBirth));
        }

        firebaseFirestore.collection(COLLECTION_USERS)
                .document(newUid)
                .set(profile)
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        secondaryAuth.signOut();
                        callback.onSuccess(newUid);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        rollbackAuthAccount(newUser, secondaryAuth,
                                translateFirestoreError(exception), callback);
                    }
                });
    }

    // Ghi hồ sơ lỗi thì xoá tài khoản Auth vừa tạo để không để lại tài khoản mồ côi.
    private void rollbackAuthAccount(FirebaseUser newUser, final FirebaseAuth secondaryAuth,
                                     final String message,
                                     final CreateCustomerCallback callback) {
        newUser.delete().addOnCompleteListener(new OnCompleteListener<Void>() {
            @Override
            public void onComplete(@NonNull Task<Void> task) {
                secondaryAuth.signOut();
                callback.onError(message);
            }
        });
    }

    // FirebaseApp phụ có Auth riêng: tạo khách ở đây thì officer ở app chính không bị đăng xuất.
    private FirebaseAuth getSecondaryAuth() {
        FirebaseApp secondaryApp;
        try {
            secondaryApp = FirebaseApp.getInstance(SECONDARY_APP_NAME);
        } catch (IllegalStateException exception) {
            FirebaseApp primaryApp = FirebaseApp.getInstance();
            secondaryApp = FirebaseApp.initializeApp(
                    primaryApp.getApplicationContext(),
                    primaryApp.getOptions(),
                    SECONDARY_APP_NAME);
        }
        return FirebaseAuth.getInstance(secondaryApp);
    }

    private String translateAuthError(Exception exception) {
        if (exception instanceof FirebaseAuthUserCollisionException) {
            return "Email này đã được sử dụng";
        }
        if (exception instanceof FirebaseAuthWeakPasswordException) {
            return "Mật khẩu tạm quá yếu (tối thiểu 6 ký tự)";
        }
        if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return "Email không đúng định dạng";
        }
        if (exception instanceof FirebaseNetworkException) {
            return "Mất kết nối mạng, vui lòng thử lại";
        }
        return "Tạo tài khoản thất bại: " + exception.getMessage();
    }

    private String translateFirestoreError(Exception exception) {
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreException = (FirebaseFirestoreException) exception;
            FirebaseFirestoreException.Code errorCode = firestoreException.getCode();

            if (errorCode == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return "Mất kết nối mạng, vui lòng thử lại";
            }
            if (errorCode == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Không có quyền thực hiện thao tác này";
            }
        }
        return "Lỗi dữ liệu: " + exception.getMessage();
    }
}