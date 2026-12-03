package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.util.DateTimeUtil;
import com.example.finalprojectbankapp.util.TransactionValidator;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.example.finalprojectbankapp.data.payment.PaymentEffect;

import java.util.ArrayList;
import java.util.List;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

// Lõi giao dịch tiền (việc 21). Mọi thay đổi số dư đều chạy trong runTransaction,
// ĐỌC HẾT TRƯỚC rồi mới GHI.
//
// QUY TẮC BẢO MẬT (việc 23): giao dịch CHỈ được commit sau khi OTP xác thực thành công.
// Vì vậy các hàm công khai ở đây chỉ được gọi từ luồng thanh toán dùng chung (OtpFlow/PaymentFlow),
// tuyệt đối không gọi trực tiếp từ Activity.
public class TransactionRepository {

    private static final String COLLECTION_ACCOUNTS = "accounts";
    private static final String COLLECTION_TRANSACTIONS = "transactions";
    private static final String COLLECTION_CONFIG = "config";
    private static final String DOCUMENT_LIMITS = "limits";
    private static final String BANK_CODE_INTERNAL = "INTERNAL";

    private final FirebaseFirestore firebaseFirestore = FirebaseFirestore.getInstance();
    private final SecureRandom secureRandom = new SecureRandom();

    public interface InterbankFeeCallback {
        void onSuccess(long fee);

        void onError(String message);
    }

    public interface TransactionCallback {
        void onSuccess(String referenceCode, long balanceAfter);

        void onError(String message);
    }

    public interface ReceiverCallback {
        void onFound(Account receiverAccount);

        void onError(String message);
    }

    public interface HistoryCallback {
        void onSuccess(
                List<TransactionRecord> transactions,
                DocumentSnapshot lastDocument,
                boolean hasMore
        );

        void onError(String message);
    }

    // Nạp tiền vào tài khoản checking của chính mình.
    public void deposit(final String ownerUid,
                        final String accountNumber,
                        final long amount,
                        final String description,
                        final TransactionCallback callback) {
        runSingleAccountOperation(ownerUid, accountNumber, amount, description,
                true, callback);
    }

    // Rút tiền từ tài khoản checking của chính mình.
    public void withdraw(final String ownerUid,
                         final String accountNumber,
                         final long amount,
                         final String description,
                         final TransactionCallback callback) {
        runSingleAccountOperation(ownerUid, accountNumber, amount, description,
                false, callback);
    }

    // Tra tài khoản nhận theo số tài khoản (chỉ nhận tài khoản checking đang hoạt động).
    public void findReceiverAccount(final String accountNumber,
                                    final ReceiverCallback callback) {
        firebaseFirestore.collection(COLLECTION_ACCOUNTS)
                .document(accountNumber)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot documentSnapshot) {
                        if (!documentSnapshot.exists()) {
                            callback.onError("Không tìm thấy tài khoản nhận");
                            return;
                        }

                        Account account = documentSnapshot.toObject(Account.class);
                        if (account == null) {
                            callback.onError("Dữ liệu tài khoản nhận không hợp lệ");
                            return;
                        }
                        account.setAccountNumber(documentSnapshot.getId());

                        if (!Account.TYPE_CHECKING.equals(account.getType())) {
                            callback.onError("Chỉ chuyển được tới tài khoản thanh toán");
                            return;
                        }
                        if (!Account.STATUS_ACTIVE.equals(account.getStatus())) {
                            callback.onError("Tài khoản nhận đã đóng");
                            return;
                        }

                        callback.onFound(account);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateError(exception));
                    }
                });
    }

    // Lấy lịch sử giao dịch có phân trang.
// Có thể lọc theo tài khoản, loại giao dịch và khoảng thời gian.
    public void getHistory(
            final String ownerUid,
            final String accountNumber,
            final String transactionType,
            final Timestamp startDate,
            final Timestamp endDate,
            final DocumentSnapshot lastDocument,
            final int pageSize,
            final HistoryCallback callback
    ) {
        if (ownerUid == null || ownerUid.trim().isEmpty()) {
            callback.onError("Không xác định được người dùng");
            return;
        }

        if (pageSize <= 0) {
            callback.onError("Số lượng giao dịch mỗi trang không hợp lệ");
            return;
        }

        if (startDate != null && endDate != null
                && !startDate.toDate().before(endDate.toDate())) {
            callback.onError("Khoảng thời gian lọc không hợp lệ");
            return;
        }

        Query query = firebaseFirestore
                .collection(COLLECTION_TRANSACTIONS)
                .whereEqualTo("ownerUid", ownerUid);

        if (accountNumber != null && !accountNumber.trim().isEmpty()) {
            query = query.whereEqualTo("accountNumber", accountNumber);
        }

        if (transactionType != null && !transactionType.trim().isEmpty()) {
            query = query.whereEqualTo("type", transactionType);
        }

        if (startDate != null) {
            query = query.whereGreaterThanOrEqualTo("createdAt", startDate);
        }

        if (endDate != null) {
            query = query.whereLessThan("createdAt", endDate);
        }

        query = query.orderBy(
                "createdAt",
                Query.Direction.DESCENDING
        );

        if (lastDocument != null) {
            query = query.startAfter(lastDocument);
        }

        query = query.limit(pageSize + 1);

        query.get()
                .addOnSuccessListener(new com.google.android.gms.tasks.OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        List<DocumentSnapshot> documents =
                                querySnapshot.getDocuments();

                        boolean hasMore = documents.size() > pageSize;

                        int resultSize = Math.min(
                                documents.size(),
                                pageSize
                        );

                        List<TransactionRecord> transactions =
                                new ArrayList<TransactionRecord>();

                        DocumentSnapshot newLastDocument = null;

                        for (int index = 0; index < resultSize; index++) {
                            DocumentSnapshot document = documents.get(index);

                            TransactionRecord transaction =
                                    document.toObject(TransactionRecord.class);

                            if (transaction != null) {
                                transaction.setTransactionId(document.getId());
                                transactions.add(transaction);
                            }

                            newLastDocument = document;
                        }

                        callback.onSuccess(
                                transactions,
                                newLastDocument,
                                hasMore
                        );
                    }
                })
                .addOnFailureListener(
                        new com.google.android.gms.tasks.OnFailureListener() {
                            @Override
                            public void onFailure(@NonNull Exception exception) {
                                callback.onError(
                                        "Không thể tải lịch sử giao dịch: "
                                                + exception.getMessage()
                                );
                            }
                        }
                );
    }
    // Chuyển tiền giữa hai tài khoản checking cùng ngân hàng.
    // Trừ người gửi và cộng người nhận trong CÙNG một transaction, ghi 2 bản ghi lịch sử.
    public void transferInternal(final String senderUid,
                                 final String fromAccountNumber,
                                 final String toAccountNumber,
                                 final long amount,
                                 final String description,
                                 final TransactionCallback callback) {
        String preCheckError = TransactionValidator.validateAmount(amount);
        if (preCheckError == null) {
            preCheckError = TransactionValidator.validateDifferentAccounts(
                    fromAccountNumber, toAccountNumber);
        }
        if (preCheckError != null) {
            callback.onError(preCheckError);
            return;
        }

        final DocumentReference fromReference = firebaseFirestore
                .collection(COLLECTION_ACCOUNTS).document(fromAccountNumber);
        final DocumentReference toReference = firebaseFirestore
                .collection(COLLECTION_ACCOUNTS).document(toAccountNumber);
        final DocumentReference limitsReference = firebaseFirestore
                .collection(COLLECTION_CONFIG).document(DOCUMENT_LIMITS);

        final DocumentReference debitRecordReference = firebaseFirestore
                .collection(COLLECTION_TRANSACTIONS).document();
        final DocumentReference creditRecordReference = firebaseFirestore
                .collection(COLLECTION_TRANSACTIONS).document();

        final String referenceCode = generateReferenceCode();
        final String transferId = debitRecordReference.getId();

        firebaseFirestore.runTransaction(new Transaction.Function<Long>() {
            @Nullable
            @Override
            public Long apply(@NonNull Transaction transaction)
                    throws FirebaseFirestoreException {
                // 1. ĐỌC hết trước.
                DocumentSnapshot fromSnapshot = transaction.get(fromReference);
                DocumentSnapshot toSnapshot = transaction.get(toReference);
                DocumentSnapshot limitsSnapshot = transaction.get(limitsReference);

                // 2. KIỂM TRA.
                requireActiveCheckingAccount(fromSnapshot, "Tài khoản nguồn");
                requireOwner(fromSnapshot, senderUid);
                requireActiveCheckingAccount(toSnapshot, "Tài khoản nhận");

                long fromBalance = readLong(fromSnapshot, "balance");
                long toBalance = readLong(toSnapshot, "balance");
                String todayKey = DateTimeUtil.getTodayKey();
                long spentToday = TransactionValidator.resolveSpentToday(
                        fromSnapshot.getString("dailySpentDate"),
                        fromSnapshot.getLong("dailySpentAmount"),
                        todayKey);

                String debitError = TransactionValidator.validateDebit(
                        fromBalance, amount, 0L,
                        readSingleLimit(limitsSnapshot),
                        readDailyLimit(limitsSnapshot),
                        spentToday);
                if (debitError != null) {
                    throw rejection(debitError);
                }
                if (toBalance > Long.MAX_VALUE - amount) {
                    throw rejection("Tài khoản nhận không thể nhận thêm số tiền này");
                }

                long fromBalanceAfter = fromBalance - amount;
                long toBalanceAfter = toBalance + amount;

                // 3. GHI.
                Map<String, Object> fromUpdates = new HashMap<String, Object>();
                fromUpdates.put("balance", Long.valueOf(fromBalanceAfter));
                fromUpdates.put("dailySpentDate", todayKey);
                fromUpdates.put("dailySpentAmount", Long.valueOf(spentToday + amount));
                transaction.update(fromReference, fromUpdates);

                Map<String, Object> toUpdates = new HashMap<String, Object>();
                toUpdates.put("balance", Long.valueOf(toBalanceAfter));
                transaction.update(toReference, toUpdates);

                Map<String, Object> debitData = buildRecordData(
                        referenceCode, senderUid, fromAccountNumber,
                        TransactionRecord.TYPE_TRANSFER_OUT,
                        TransactionRecord.DIRECTION_DEBIT,
                        amount, fromBalanceAfter, description,
                        toAccountNumber, transferId);
                String receiverName = toSnapshot.getString("ownerName");
                if (receiverName != null) {
                    debitData.put("counterpartyName", receiverName);
                }
                transaction.set(debitRecordReference, debitData);

                Map<String, Object> creditData = buildRecordData(
                        referenceCode, toSnapshot.getString("ownerUid"), toAccountNumber,
                        TransactionRecord.TYPE_TRANSFER_IN,
                        TransactionRecord.DIRECTION_CREDIT,
                        amount, toBalanceAfter, description,
                        fromAccountNumber, transferId);
                String senderName = fromSnapshot.getString("ownerName");
                if (senderName != null) {
                    creditData.put("counterpartyName", senderName);
                }
                transaction.set(creditRecordReference, creditData);

                return Long.valueOf(fromBalanceAfter);
            }
        }).addOnSuccessListener(new OnSuccessListener<Long>() {
            @Override
            public void onSuccess(Long balanceAfter) {
                callback.onSuccess(referenceCode, balanceAfter.longValue());
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception exception) {
                callback.onError(translateError(exception));
            }
        });
    }

    // Nạp hoặc rút trên một tài khoản duy nhất.
    private void runSingleAccountOperation(final String ownerUid,
                                           final String accountNumber,
                                           final long amount,
                                           final String description,
                                           final boolean isDeposit,
                                           final TransactionCallback callback) {
        String preCheckError = TransactionValidator.validateAmount(amount);
        if (preCheckError != null) {
            callback.onError(preCheckError);
            return;
        }

        final DocumentReference accountReference = firebaseFirestore
                .collection(COLLECTION_ACCOUNTS).document(accountNumber);
        final DocumentReference limitsReference = firebaseFirestore
                .collection(COLLECTION_CONFIG).document(DOCUMENT_LIMITS);
        final DocumentReference recordReference = firebaseFirestore
                .collection(COLLECTION_TRANSACTIONS).document();

        final String referenceCode = generateReferenceCode();

        firebaseFirestore.runTransaction(new Transaction.Function<Long>() {
            @Nullable
            @Override
            public Long apply(@NonNull Transaction transaction)
                    throws FirebaseFirestoreException {
                // 1. ĐỌC hết trước.
                DocumentSnapshot accountSnapshot = transaction.get(accountReference);
                DocumentSnapshot limitsSnapshot = transaction.get(limitsReference);

                // 2. KIỂM TRA.
                requireActiveCheckingAccount(accountSnapshot, "Tài khoản");
                requireOwner(accountSnapshot, ownerUid);

                long balance = readLong(accountSnapshot, "balance");
                String todayKey = DateTimeUtil.getTodayKey();
                long spentToday = TransactionValidator.resolveSpentToday(
                        accountSnapshot.getString("dailySpentDate"),
                        accountSnapshot.getLong("dailySpentAmount"),
                        todayKey);

                Map<String, Object> updates = new HashMap<String, Object>();
                long balanceAfter;
                String type;
                String direction;

                if (isDeposit) {
                    if (balance > Long.MAX_VALUE - amount) {
                        throw rejection("Số dư tài khoản vượt giới hạn cho phép");
                    }
                    balanceAfter = balance + amount;
                    type = TransactionRecord.TYPE_DEPOSIT;
                    direction = TransactionRecord.DIRECTION_CREDIT;
                } else {
                    String debitError = TransactionValidator.validateDebit(
                            balance, amount, 0L,
                            readSingleLimit(limitsSnapshot),
                            readDailyLimit(limitsSnapshot),
                            spentToday);
                    if (debitError != null) {
                        throw rejection(debitError);
                    }
                    balanceAfter = balance - amount;
                    type = TransactionRecord.TYPE_WITHDRAW;
                    direction = TransactionRecord.DIRECTION_DEBIT;
                    updates.put("dailySpentDate", todayKey);
                    updates.put("dailySpentAmount", Long.valueOf(spentToday + amount));
                }

                // 3. GHI.
                updates.put("balance", Long.valueOf(balanceAfter));
                transaction.update(accountReference, updates);

                transaction.set(recordReference, buildRecordData(
                        referenceCode, ownerUid, accountNumber,
                        type, direction, amount, balanceAfter, description,
                        null, null));

                return Long.valueOf(balanceAfter);
            }
        }).addOnSuccessListener(new OnSuccessListener<Long>() {
            @Override
            public void onSuccess(Long balanceAfter) {
                callback.onSuccess(referenceCode, balanceAfter.longValue());
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception exception) {
                callback.onError(translateError(exception));
            }
        });
    }

    // Thanh toán tiện ích: trừ tiền tài khoản checking, ghi giao dịch loại payment
    // và chạy PaymentEffect của tiện ích, tất cả trong MỘT runTransaction.
    // Chỉ được gọi từ PaymentFlow, sau khi OTP (và quét mặt nếu cần) đã đạt.
    public void pay(final String ownerUid,
                    final PaymentRequest request,
                    final PaymentEffect effect,
                    final TransactionCallback callback) {
        final long amount = request.getAmount();
        final String accountNumber = request.getFromAccountNumber();

        String preCheckError = TransactionValidator.validateAmount(amount);
        if (preCheckError != null) {
            callback.onError(preCheckError);
            return;
        }

        final DocumentReference accountReference = firebaseFirestore
                .collection(COLLECTION_ACCOUNTS).document(accountNumber);
        final DocumentReference limitsReference = firebaseFirestore
                .collection(COLLECTION_CONFIG).document(DOCUMENT_LIMITS);
        final DocumentReference recordReference = firebaseFirestore
                .collection(COLLECTION_TRANSACTIONS).document();

        final String referenceCode = generateReferenceCode();

        firebaseFirestore.runTransaction(new Transaction.Function<Long>() {
            @Nullable
            @Override
            public Long apply(@NonNull Transaction transaction)
                    throws FirebaseFirestoreException {
                // 1. ĐỌC hết trước (kể cả phần đọc của tiện ích).
                DocumentSnapshot accountSnapshot = transaction.get(accountReference);
                DocumentSnapshot limitsSnapshot = transaction.get(limitsReference);
                effect.readAndValidate(transaction, request);

                // 2. KIỂM TRA.
                requireActiveCheckingAccount(accountSnapshot, "Tài khoản nguồn");
                requireOwner(accountSnapshot, ownerUid);

                long balance = readLong(accountSnapshot, "balance");
                String todayKey = DateTimeUtil.getTodayKey();
                long spentToday = TransactionValidator.resolveSpentToday(
                        accountSnapshot.getString("dailySpentDate"),
                        accountSnapshot.getLong("dailySpentAmount"),
                        todayKey);

                String debitError = TransactionValidator.validateDebit(
                        balance, amount, 0L,
                        readSingleLimit(limitsSnapshot),
                        readDailyLimit(limitsSnapshot),
                        spentToday);
                if (debitError != null) {
                    throw rejection(debitError);
                }

                long balanceAfter = balance - amount;

                // 3. GHI.
                Map<String, Object> updates = new HashMap<String, Object>();
                updates.put("balance", Long.valueOf(balanceAfter));
                updates.put("dailySpentDate", todayKey);
                updates.put("dailySpentAmount", Long.valueOf(spentToday + amount));
                transaction.update(accountReference, updates);

                Map<String, Object> recordData = buildRecordData(
                        referenceCode, ownerUid, accountNumber,
                        TransactionRecord.TYPE_PAYMENT,
                        TransactionRecord.DIRECTION_DEBIT,
                        amount, balanceAfter, request.getDescription(),
                        null, null);

                if (request.getCategory() != null) {
                    recordData.put("category", request.getCategory());
                }
                if (request.getRelatedId() != null) {
                    recordData.put("relatedId", request.getRelatedId());
                }
                if (request.getPayeeName() != null) {
                    recordData.put("counterpartyName", request.getPayeeName());
                }

                transaction.set(recordReference, recordData);

                effect.write(transaction, request, ownerUid, recordReference.getId());

                return Long.valueOf(balanceAfter);
            }
        }).addOnSuccessListener(new OnSuccessListener<Long>() {
            @Override
            public void onSuccess(Long balanceAfter) {
                callback.onSuccess(referenceCode, balanceAfter.longValue());
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception exception) {
                callback.onError(translateError(exception));
            }
        });
    }

    private Map<String, Object> buildRecordData(String referenceCode,
                                                String ownerUid,
                                                String accountNumber,
                                                String type,
                                                String direction,
                                                long amount,
                                                long balanceAfter,
                                                String description,
                                                String counterpartyAccountNumber,
                                                String transferId) {
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("referenceCode", referenceCode);
        data.put("ownerUid", ownerUid);
        data.put("accountNumber", accountNumber);
        data.put("type", type);
        data.put("direction", direction);
        data.put("amount", Long.valueOf(amount));
        data.put("fee", Long.valueOf(0L));
        data.put("balanceAfter", Long.valueOf(balanceAfter));
        data.put("status", TransactionRecord.STATUS_SUCCESS);
        data.put("createdAt", FieldValue.serverTimestamp());

        if (description != null && !description.trim().isEmpty()) {
            data.put("description", description.trim());
        }
        if (counterpartyAccountNumber != null) {
            data.put("counterpartyAccountNumber", counterpartyAccountNumber);
            data.put("counterpartyBankCode", BANK_CODE_INTERNAL);
        }
        if (transferId != null) {
            data.put("transferId", transferId);
        }
        return data;
    }

    private void requireActiveCheckingAccount(DocumentSnapshot snapshot, String label)
            throws FirebaseFirestoreException {
        if (!snapshot.exists()) {
            throw rejection(label + " không tồn tại");
        }
        if (!Account.TYPE_CHECKING.equals(snapshot.getString("type"))) {
            throw rejection(label + " phải là tài khoản thanh toán (checking)");
        }
        if (!Account.STATUS_ACTIVE.equals(snapshot.getString("status"))) {
            throw rejection(label + " đã bị đóng hoặc không hoạt động");
        }
    }

    private void requireOwner(DocumentSnapshot snapshot, String expectedOwnerUid)
            throws FirebaseFirestoreException {
        String actualOwnerUid = snapshot.getString("ownerUid");
        if (expectedOwnerUid == null || !expectedOwnerUid.equals(actualOwnerUid)) {
            throw rejection("Bạn không có quyền thao tác trên tài khoản này");
        }
    }

    private long readLong(DocumentSnapshot snapshot, String fieldName) {
        Long value = snapshot.getLong(fieldName);
        if (value == null) {
            return 0L;
        }
        return value.longValue();
    }

    private long readSingleLimit(DocumentSnapshot limitsSnapshot) {
        if (limitsSnapshot.exists() && limitsSnapshot.getLong("singleTransactionLimit") != null) {
            return limitsSnapshot.getLong("singleTransactionLimit").longValue();
        }
        return TransactionValidator.DEFAULT_SINGLE_TRANSACTION_LIMIT;
    }

    private long readDailyLimit(DocumentSnapshot limitsSnapshot) {
        if (limitsSnapshot.exists() && limitsSnapshot.getLong("dailyLimit") != null) {
            return limitsSnapshot.getLong("dailyLimit").longValue();
        }
        return TransactionValidator.DEFAULT_DAILY_LIMIT;
    }

    // Lỗi nghiệp vụ: ném ra để runTransaction huỷ, thông báo được chuyển nguyên cho người dùng.
    private FirebaseFirestoreException rejection(String message) {
        return new FirebaseFirestoreException(message,
                FirebaseFirestoreException.Code.FAILED_PRECONDITION);
    }

    // Mã giao dịch hiển thị trên biên lai: TX + yyyyMMddHHmmss + 4 chữ số ngẫu nhiên.
    private String generateReferenceCode() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss", Locale.US);
        dateFormat.setTimeZone(TimeZone.getTimeZone(DateTimeUtil.TIME_ZONE_ID));
        String timePart = dateFormat.format(new Date());
        int randomPart = secureRandom.nextInt(10000);
        return "TX" + timePart + String.format(Locale.US, "%04d", randomPart);
    }

    private String translateError(Exception exception) {
        if (exception instanceof FirebaseNetworkException) {
            return "Mất kết nối mạng, giao dịch chưa được thực hiện";
        }
        if (exception instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException firestoreException = (FirebaseFirestoreException) exception;
            FirebaseFirestoreException.Code errorCode = firestoreException.getCode();

            if (errorCode == FirebaseFirestoreException.Code.UNAVAILABLE) {
                return "Mất kết nối mạng, giao dịch chưa được thực hiện";
            }
            if (errorCode == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                return "Không có quyền thực hiện giao dịch này";
            }
            if (errorCode == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                return exception.getMessage();
            }
        }
        return "Giao dịch thất bại: " + exception.getMessage();
    }

    public void getInterbankFee(final InterbankFeeCallback callback) {
        firebaseFirestore.collection(COLLECTION_CONFIG)
                .document(DOCUMENT_LIMITS)
                .get()
                .addOnSuccessListener(new OnSuccessListener<DocumentSnapshot>() {
                    @Override
                    public void onSuccess(DocumentSnapshot snapshot) {
                        if (!snapshot.exists()) {
                            callback.onError("Chưa cấu hình phí chuyển liên ngân hàng");
                            return;
                        }

                        Long fee = snapshot.getLong("interbankFee");

                        if (fee == null || fee.longValue() < 0L) {
                            callback.onError("Phí chuyển liên ngân hàng chưa hợp lệ");
                            return;
                        }

                        callback.onSuccess(fee.longValue());
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(
                                "Không thể lấy phí chuyển khoản: "
                                        + exception.getMessage()
                        );
                    }
                });
    }

    public void transferInterbank(
            final String senderUid,
            final String fromAccountNumber,
            final String toBankCode,
            final String toBankName,
            final String toAccountNumber,
            final String toAccountName,
            final long amount,
            final long fee,
            final String description,
            final TransactionCallback callback
    ) {
        String validationError = TransactionValidator.validateAmount(amount);

        if (validationError != null) {
            callback.onError(validationError);
            return;
        }

        if (senderUid == null || senderUid.trim().isEmpty()) {
            callback.onError("Không xác định được người gửi");
            return;
        }

        if (toBankCode == null || toBankCode.trim().isEmpty()
                || toAccountNumber == null || toAccountNumber.trim().isEmpty()
                || toAccountName == null || toAccountName.trim().isEmpty()) {
            callback.onError("Thông tin ngân hàng nhận không hợp lệ");
            return;
        }

        if (fee < 0L || amount > Long.MAX_VALUE - fee) {
            callback.onError("Số tiền giao dịch không hợp lệ");
            return;
        }

        final long totalAmount = amount + fee;

        final DocumentReference fromReference = firebaseFirestore
                .collection(COLLECTION_ACCOUNTS)
                .document(fromAccountNumber);

        final DocumentReference limitsReference = firebaseFirestore
                .collection(COLLECTION_CONFIG)
                .document(DOCUMENT_LIMITS);

        final DocumentReference transactionReference = firebaseFirestore
                .collection(COLLECTION_TRANSACTIONS)
                .document();

        final DocumentReference interbankReference = firebaseFirestore
                .collection("interbank_transfers")
                .document();

        final String referenceCode = generateReferenceCode();

        firebaseFirestore.runTransaction(new Transaction.Function<Long>() {
            @Nullable
            @Override
            public Long apply(@NonNull Transaction transaction)
                    throws FirebaseFirestoreException {

                // 1. ĐỌC DỮ LIỆU
                DocumentSnapshot accountSnapshot = transaction.get(fromReference);
                DocumentSnapshot limitsSnapshot = transaction.get(limitsReference);

                // 2. KIỂM TRA TÀI KHOẢN
                requireActiveCheckingAccount(accountSnapshot, "Tài khoản nguồn");
                requireOwner(accountSnapshot, senderUid);

                Long configuredFee = limitsSnapshot.getLong("interbankFee");

                if (configuredFee == null || configuredFee.longValue() != fee) {
                    throw rejection(
                            "Phí chuyển khoản đã thay đổi. Vui lòng kiểm tra lại"
                    );
                }

                long balance = readLong(accountSnapshot, "balance");

                String todayKey = DateTimeUtil.getTodayKey();

                long spentToday = TransactionValidator.resolveSpentToday(
                        accountSnapshot.getString("dailySpentDate"),
                        accountSnapshot.getLong("dailySpentAmount"),
                        todayKey
                );

                String debitError = TransactionValidator.validateDebit(
                        balance,
                        amount,
                        fee,
                        readSingleLimit(limitsSnapshot),
                        readDailyLimit(limitsSnapshot),
                        spentToday
                );

                if (debitError != null) {
                    throw rejection(debitError);
                }

                long balanceAfter = balance - totalAmount;

                // 3. CẬP NHẬT SỐ DƯ
                Map<String, Object> accountUpdates =
                        new HashMap<String, Object>();

                accountUpdates.put("balance", Long.valueOf(balanceAfter));
                accountUpdates.put("dailySpentDate", todayKey);
                accountUpdates.put(
                        "dailySpentAmount",
                        Long.valueOf(spentToday + totalAmount)
                );

                transaction.update(fromReference, accountUpdates);

                // 4. GHI LỊCH SỬ GIAO DỊCH
                Map<String, Object> transactionData = buildRecordData(
                        referenceCode,
                        senderUid,
                        fromAccountNumber,
                        TransactionRecord.TYPE_INTERBANK_OUT,
                        TransactionRecord.DIRECTION_DEBIT,
                        amount,
                        balanceAfter,
                        description,
                        toAccountNumber,
                        interbankReference.getId()
                );

                transactionData.put("fee", Long.valueOf(fee));
                transactionData.put("counterpartyName", toAccountName);
                transactionData.put("counterpartyBankCode", toBankCode);

                transaction.set(transactionReference, transactionData);

                // 5. GHI BẢN GHI CHUYỂN TIỀN LIÊN NGÂN HÀNG
                Map<String, Object> interbankData =
                        new HashMap<String, Object>();

                interbankData.put("ownerUid", senderUid);
                interbankData.put("fromAccountNumber", fromAccountNumber);
                interbankData.put("toBankCode", toBankCode);
                interbankData.put("toAccountNumber", toAccountNumber);
                interbankData.put("toAccountName", toAccountName);
                interbankData.put("amount", Long.valueOf(amount));
                interbankData.put("fee", Long.valueOf(fee));
                interbankData.put("status", "completed");
                interbankData.put("transactionId", transactionReference.getId());
                interbankData.put("createdAt", FieldValue.serverTimestamp());

                if (description != null && !description.trim().isEmpty()) {
                    interbankData.put("description", description.trim());
                }

                transaction.set(interbankReference, interbankData);

                return Long.valueOf(balanceAfter);
            }
        }).addOnSuccessListener(new OnSuccessListener<Long>() {
            @Override
            public void onSuccess(Long balanceAfter) {
                callback.onSuccess(
                        referenceCode,
                        balanceAfter.longValue()
                );
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception exception) {
                callback.onError(translateError(exception));
            }
        });
    }
}
