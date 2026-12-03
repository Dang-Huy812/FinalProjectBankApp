package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.OpenAccountRequest;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.util.DateTimeUtil;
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

import java.security.SecureRandom;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class AccountRepository {

    private static final String COLLECTION_ACCOUNTS = "accounts";
    private static final String COLLECTION_USERS = "users";
    private static final int ACCOUNT_NUMBER_LENGTH = 10;
    private static final int MAXIMUM_ACCOUNT_NUMBER_ATTEMPTS = 10;
    private static final int BIWEEKLY_DAYS = 14;

    private final FirebaseFirestore firebaseFirestore = FirebaseFirestore.getInstance();
    private final SecureRandom secureRandom = new SecureRandom();

    public interface OpenAccountCallback {
        void onSuccess(String accountNumber);

        void onError(String message);
    }

    public void openAccount(OpenAccountRequest request, String officerUid,
                            OpenAccountCallback callback) {
        String type = request.getType();
        boolean isKnownType = Account.TYPE_CHECKING.equals(type)
                || Account.TYPE_SAVING.equals(type)
                || Account.TYPE_MORTGAGE.equals(type);
        if (!isKnownType) {
            callback.onError("Loại tài khoản không hợp lệ");
            return;
        }

        tryOpenAccount(request, officerUid, 1, callback);
    }

    // Mỗi lần thử sinh một số tài khoản mới. Nếu số đã tồn tại thì thử lại với số khác.
    private void tryOpenAccount(final OpenAccountRequest request, final String officerUid,
                                final int attemptNumber, final OpenAccountCallback callback) {
        if (attemptNumber > MAXIMUM_ACCOUNT_NUMBER_ATTEMPTS) {
            callback.onError("Không sinh được số tài khoản duy nhất, vui lòng thử lại");
            return;
        }

        final String accountNumber = generateAccountNumber();
        final DocumentReference accountReference = firebaseFirestore
                .collection(COLLECTION_ACCOUNTS).document(accountNumber);
        final DocumentReference ownerReference = firebaseFirestore
                .collection(COLLECTION_USERS).document(request.getOwnerUid());

        firebaseFirestore.runTransaction(new Transaction.Function<String>() {
            @Nullable
            @Override
            public String apply(@NonNull Transaction transaction)
                    throws FirebaseFirestoreException {
                // Đọc hết trước, ghi sau.
                DocumentSnapshot ownerSnapshot = transaction.get(ownerReference);
                DocumentSnapshot accountSnapshot = transaction.get(accountReference);

                if (!ownerSnapshot.exists()) {
                    throw new FirebaseFirestoreException("Không tìm thấy khách hàng",
                            FirebaseFirestoreException.Code.NOT_FOUND);
                }
                if (!User.ROLE_CUSTOMER.equals(ownerSnapshot.getString("role"))) {
                    throw new FirebaseFirestoreException("Chỉ được mở tài khoản cho khách hàng",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }
                if (!User.STATUS_ACTIVE.equals(ownerSnapshot.getString("status"))) {
                    throw new FirebaseFirestoreException("Khách hàng đang bị khoá",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }
                if (accountSnapshot.exists()) {
                    throw new FirebaseFirestoreException("Số tài khoản đã tồn tại",
                            FirebaseFirestoreException.Code.ALREADY_EXISTS);
                }

                Map<String, Object> accountData =
                        buildAccountData(accountNumber, request, officerUid);
                transaction.set(accountReference, accountData);
                return accountNumber;
            }
        }).addOnSuccessListener(new OnSuccessListener<String>() {
            @Override
            public void onSuccess(String createdAccountNumber) {
                callback.onSuccess(createdAccountNumber);
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception exception) {
                if (isAccountNumberTaken(exception)) {
                    tryOpenAccount(request, officerUid, attemptNumber + 1, callback);
                    return;
                }
                callback.onError(translateError(exception));
            }
        });
    }

    private Map<String, Object> buildAccountData(String accountNumber,
                                                 OpenAccountRequest request,
                                                 String officerUid) {
        Date startDate = new Date();
        String type = request.getType();

        Map<String, Object> data = new HashMap<String, Object>();
        data.put("accountNumber", accountNumber);
        data.put("ownerUid", request.getOwnerUid());
        data.put("type", type);
        data.put("status", Account.STATUS_ACTIVE);
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("createdBy", officerUid);

        if (Account.TYPE_CHECKING.equals(type)) {
            data.put("balance", request.getAmount());
            data.put("dailySpentDate", DateTimeUtil.toDayKey(startDate));
            data.put("dailySpentAmount", 0L);
        } else if (Account.TYPE_SAVING.equals(type)) {
            data.put("balance", request.getAmount());
            data.put("termMonths", request.getTermMonths());
            data.put("startDate", new Timestamp(startDate));
            if (request.getTermMonths() > 0) {
                Date maturityDate = DateTimeUtil.addMonths(startDate,
                        (int) request.getTermMonths());
                data.put("maturityDate", new Timestamp(maturityDate));
            }
        } else {
            data.put("loanAmount", request.getAmount());
            data.put("outstandingBalance", request.getAmount());
            data.put("annualInterestRate", request.getAnnualInterestRate());
            data.put("termMonths", request.getTermMonths());
            data.put("paymentFrequency", request.getPaymentFrequency());

            Date nextDueDate;
            if (Account.FREQUENCY_BIWEEKLY.equals(request.getPaymentFrequency())) {
                nextDueDate = DateTimeUtil.addDays(startDate, BIWEEKLY_DAYS);
            } else {
                nextDueDate = DateTimeUtil.addMonths(startDate, 1);
            }
            data.put("nextDueDate", new Timestamp(nextDueDate));
        }

        return data;
    }

    // Sinh chuỗi 10 chữ số ngẫu nhiên (có thể bắt đầu bằng số 0).
    private String generateAccountNumber() {
        StringBuilder stringBuilder = new StringBuilder();
        for (int index = 0; index < ACCOUNT_NUMBER_LENGTH; index++) {
            stringBuilder.append(secureRandom.nextInt(10));
        }
        return stringBuilder.toString();
    }

    private boolean isAccountNumberTaken(Exception exception) {
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreException = (FirebaseFirestoreException) exception;
            return firestoreException.getCode() == FirebaseFirestoreException.Code.ALREADY_EXISTS;
        }
        return false;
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
                return "Không có quyền thực hiện thao tác này";
            }
            if (errorCode == FirebaseFirestoreException.Code.NOT_FOUND
                    || errorCode == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                return exception.getMessage();
            }
        }
        return "Mở tài khoản thất bại: " + exception.getMessage();
    }
}