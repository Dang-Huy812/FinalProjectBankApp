package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.finalprojectbankapp.data.model.OtpSession;
import com.example.finalprojectbankapp.data.model.OtpVerifyResult;
import com.example.finalprojectbankapp.util.OtpHasher;
import com.example.finalprojectbankapp.util.OtpPolicy;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

// Phát hành và kiểm tra OTP (việc 22). Firestore chỉ lưu BẢN BĂM (SHA-256 + salt) trong
// collection otp_codes. Mã thật chỉ được trả về một lần cho nơi gọi để hiển thị bằng thông báo.
//
// Hạn chế đã biết (ghi vào báo cáo): không có máy chủ nên việc kiểm tra OTP chạy ở phía app.
public class OtpRepository {

    private static final String COLLECTION_OTP_CODES = "otp_codes";

    private final FirebaseFirestore firebaseFirestore = FirebaseFirestore.getInstance();

    public interface IssueCallback {
        void onIssued(OtpSession session, String plainCode);

        void onError(String message);
    }

    public interface VerifyCallback {
        void onResult(OtpVerifyResult result);

        void onError(String message);
    }

    // Phát hành mã mới cho một giao dịch đang chờ (txRef). Nếu là gửi lại thì truyền otpId cũ
    // để vô hiệu hoá mã trước đó trong cùng một lần ghi.
    public void issue(final String ownerUid,
                      final String txRef,
                      @Nullable final String previousOtpId,
                      final IssueCallback callback) {
        final String plainCode = OtpPolicy.generateCode();
        final String salt = OtpHasher.generateSalt();
        final String codeHash = OtpHasher.hash(salt, plainCode);

        final long issuedAtMillis = System.currentTimeMillis();
        final long expiresAtMillis = issuedAtMillis + OtpPolicy.EXPIRY_MILLIS;

        final DocumentReference newReference = firebaseFirestore
                .collection(COLLECTION_OTP_CODES).document();

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("ownerUid", ownerUid);
        data.put("txRef", txRef);
        data.put("codeHash", codeHash);
        data.put("salt", salt);
        data.put("attempts", Long.valueOf(0L));
        data.put("used", Boolean.FALSE);
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("lastSentAt", new Timestamp(new Date(issuedAtMillis)));
        data.put("expiresAt", new Timestamp(new Date(expiresAtMillis)));

        WriteBatch writeBatch = firebaseFirestore.batch();
        writeBatch.set(newReference, data);

        if (previousOtpId != null) {
            DocumentReference previousReference = firebaseFirestore
                    .collection(COLLECTION_OTP_CODES).document(previousOtpId);
            Map<String, Object> invalidate = new HashMap<String, Object>();
            invalidate.put("used", Boolean.TRUE);
            writeBatch.update(previousReference, invalidate);
        }

        writeBatch.commit()
                .addOnSuccessListener(new OnSuccessListener<Void>() {
                    @Override
                    public void onSuccess(Void unused) {
                        OtpSession session = new OtpSession(
                                newReference.getId(), issuedAtMillis, expiresAtMillis);
                        callback.onIssued(session, plainCode);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateError(exception));
                    }
                });
    }

    // Kiểm tra mã người dùng nhập. Việc đếm số lần sai và đánh dấu "đã dùng" nằm trong cùng
    // một transaction nên không thể thử nhiều lần song song để vượt giới hạn.
    // Lưu ý: kết quả sai/hết hạn được TRẢ VỀ (không ném lỗi) để việc tăng số lần sai được ghi lại.
    public void verify(final String ownerUid,
                       final String otpId,
                       final String enteredCode,
                       final VerifyCallback callback) {
        if (!OtpPolicy.isFormatValid(enteredCode)) {
            callback.onError("Mã OTP gồm đúng " + OtpPolicy.CODE_LENGTH + " chữ số");
            return;
        }

        final DocumentReference otpReference = firebaseFirestore
                .collection(COLLECTION_OTP_CODES).document(otpId);

        firebaseFirestore.runTransaction(new Transaction.Function<OtpVerifyResult>() {
            @Nullable
            @Override
            public OtpVerifyResult apply(@NonNull Transaction transaction)
                    throws FirebaseFirestoreException {
                DocumentSnapshot snapshot = transaction.get(otpReference);

                if (!snapshot.exists()) {
                    throw new FirebaseFirestoreException("Không tìm thấy mã OTP",
                            FirebaseFirestoreException.Code.NOT_FOUND);
                }
                if (!ownerUid.equals(snapshot.getString("ownerUid"))) {
                    throw new FirebaseFirestoreException("Mã OTP không thuộc về bạn",
                            FirebaseFirestoreException.Code.PERMISSION_DENIED);
                }

                long attemptsBefore = readLong(snapshot, "attempts");
                boolean alreadyUsed = Boolean.TRUE.equals(snapshot.getBoolean("used"));
                Timestamp expiresAt = snapshot.getTimestamp("expiresAt");
                long expiresAtMillis = 0L;
                if (expiresAt != null) {
                    expiresAtMillis = expiresAt.toDate().getTime();
                }

                boolean codeMatches = OtpHasher.matches(
                        snapshot.getString("salt"),
                        enteredCode,
                        snapshot.getString("codeHash"));

                OtpPolicy.VerifyOutcome outcome = OtpPolicy.evaluate(
                        codeMatches, alreadyUsed, expiresAtMillis,
                        System.currentTimeMillis(), attemptsBefore);

                int attemptsLeft = 0;
                Map<String, Object> updates = new HashMap<String, Object>();

                if (outcome == OtpPolicy.VerifyOutcome.ACCEPTED) {
                    updates.put("used", Boolean.TRUE);
                } else if (outcome == OtpPolicy.VerifyOutcome.WRONG_CODE) {
                    attemptsLeft = OtpPolicy.attemptsLeftAfterWrongCode(attemptsBefore);
                    updates.put("attempts", Long.valueOf(attemptsBefore + 1L));
                    if (attemptsLeft == 0) {
                        // Sai đủ số lần: huỷ mã.
                        updates.put("used", Boolean.TRUE);
                    }
                }

                if (!updates.isEmpty()) {
                    transaction.update(otpReference, updates);
                }
                return new OtpVerifyResult(outcome, attemptsLeft);
            }
        }).addOnSuccessListener(new OnSuccessListener<OtpVerifyResult>() {
            @Override
            public void onSuccess(OtpVerifyResult result) {
                callback.onResult(result);
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception exception) {
                callback.onError(translateError(exception));
            }
        });
    }

    private long readLong(DocumentSnapshot snapshot, String fieldName) {
        Long value = snapshot.getLong(fieldName);
        if (value == null) {
            return 0L;
        }
        return value.longValue();
    }

    private String translateError(Exception exception) {
        if (exception instanceof FirebaseNetworkException) {
            return "Mất kết nối mạng, vui lòng thử lại";
        }
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreException = (FirebaseFirestoreException) exception;
            FirebaseFirestoreException.Code errorCode = firestoreException.getCode();

            if (errorCode == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return "Mất kết nối mạng, vui lòng thử lại";
            }
            if (errorCode == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Không có quyền thực hiện thao tác OTP này";
            }
            if (errorCode == FirebaseFirestoreException.Code.NOT_FOUND) {
                return exception.getMessage();
            }
        }
        return "Xác thực OTP thất bại: " + exception.getMessage();
    }
}
