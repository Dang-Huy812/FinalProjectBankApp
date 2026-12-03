package com.example.finalprojectbankapp.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.finalprojectbankapp.data.model.InterestRate;
import com.example.finalprojectbankapp.data.model.InterestRateHistory;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.Transaction;
import com.google.firebase.firestore.WriteBatch;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InterestRateRepository {

    private static final String COLLECTION_INTEREST_RATES = "interest_rates";
    private static final String COLLECTION_HISTORY = "history";
    private static final int HISTORY_LIMIT = 10;

    private final FirebaseFirestore firebaseFirestore = FirebaseFirestore.getInstance();

    public interface RatesCallback {
        void onSuccess(Map<Long, InterestRate> rates);

        void onError(String message);
    }

    public interface HistoryCallback {
        void onSuccess(List<InterestRateHistory> historyList);

        void onError(String message);
    }

    public interface RateCallback {
        void onData(InterestRate interestRate);

        void onError(String message);
    }

    public interface SimpleCallback {
        void onSuccess();

        void onError(String message);
    }

    // Đọc toàn bộ lãi suất hiện hành, khoá của Map là số tháng của kỳ hạn.
    public void loadRates(final RatesCallback callback) {
        firebaseFirestore.collection(COLLECTION_INTEREST_RATES)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        Map<Long, InterestRate> rates = new HashMap<Long, InterestRate>();
                        for (DocumentSnapshot documentSnapshot : querySnapshot.getDocuments()) {
                            InterestRate rate = documentSnapshot.toObject(InterestRate.class);
                            if (rate == null || rate.getTermMonths() == null) {
                                continue;
                            }
                            rates.put(rate.getTermMonths(), rate);
                        }
                        callback.onSuccess(rates);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateError(exception));
                    }
                });
    }

    // Đọc tối đa 10 lần đổi gần nhất của một kỳ hạn (mới nhất trước).
    public void loadHistory(long termMonths, final HistoryCallback callback) {
        firebaseFirestore.collection(COLLECTION_INTEREST_RATES)
                .document(InterestRate.buildDocumentId(termMonths))
                .collection(COLLECTION_HISTORY)
                .orderBy("changedAt", Query.Direction.DESCENDING)
                .limit(HISTORY_LIMIT)
                .get()
                .addOnSuccessListener(new OnSuccessListener<QuerySnapshot>() {
                    @Override
                    public void onSuccess(QuerySnapshot querySnapshot) {
                        List<InterestRateHistory> historyList =
                                new ArrayList<InterestRateHistory>();
                        for (DocumentSnapshot documentSnapshot : querySnapshot.getDocuments()) {
                            InterestRateHistory history =
                                    documentSnapshot.toObject(InterestRateHistory.class);
                            if (history != null) {
                                historyList.add(history);
                            }
                        }
                        callback.onSuccess(historyList);
                    }
                })
                .addOnFailureListener(new OnFailureListener() {
                    @Override
                    public void onFailure(@NonNull Exception exception) {
                        callback.onError(translateError(exception));
                    }
                });
    }
    // Theo dõi lãi suất của một kỳ hạn.
// Khi Officer thay đổi lãi suất, callback sẽ nhận dữ liệu mới.
    public ListenerRegistration observeRate(
            long termMonths,
            final RateCallback callback) {

        return firebaseFirestore.collection(COLLECTION_INTEREST_RATES)
                .document(InterestRate.buildDocumentId(termMonths))
                .addSnapshotListener(new EventListener<DocumentSnapshot>() {
                    @Override
                    public void onEvent(
                            @Nullable DocumentSnapshot documentSnapshot,
                            @Nullable FirebaseFirestoreException error) {

                        if (error != null) {
                            callback.onError(translateError(error));
                            return;
                        }

                        if (documentSnapshot == null
                                || !documentSnapshot.exists()) {
                            callback.onError("Không tìm thấy lãi suất kỳ hạn này");
                            return;
                        }

                        InterestRate interestRate =
                                documentSnapshot.toObject(InterestRate.class);

                        if (interestRate == null
                                || interestRate.getAnnualRate() == null) {
                            callback.onError("Dữ liệu lãi suất không hợp lệ");
                            return;
                        }

                        callback.onData(interestRate);
                    }
                });
    }

    // Đổi lãi suất và ghi lịch sử trong cùng một transaction.
    public void updateRate(long termMonths, final double newRate, final String officerUid,
                           final SimpleCallback callback) {
        final long term = termMonths;
        final DocumentReference rateReference = firebaseFirestore
                .collection(COLLECTION_INTEREST_RATES)
                .document(InterestRate.buildDocumentId(term));
        final DocumentReference historyReference = rateReference
                .collection(COLLECTION_HISTORY)
                .document();

        firebaseFirestore.runTransaction(new Transaction.Function<Void>() {
            @Nullable
            @Override
            public Void apply(@NonNull Transaction transaction)
                    throws FirebaseFirestoreException {
                DocumentSnapshot rateSnapshot = transaction.get(rateReference);

                Double oldRate = null;
                if (rateSnapshot.exists()) {
                    oldRate = rateSnapshot.getDouble("annualRate");
                }

                if (oldRate != null && oldRate.doubleValue() == newRate) {
                    throw new FirebaseFirestoreException(
                            "Lãi suất không thay đổi so với hiện hành",
                            FirebaseFirestoreException.Code.FAILED_PRECONDITION);
                }

                transaction.set(rateReference, buildRateData(term, newRate, officerUid));
                transaction.set(historyReference, buildHistoryData(oldRate, newRate, officerUid));
                return null;
            }
        }).addOnSuccessListener(new OnSuccessListener<Void>() {
            @Override
            public void onSuccess(Void unused) {
                callback.onSuccess();
            }
        }).addOnFailureListener(new OnFailureListener() {
            @Override
            public void onFailure(@NonNull Exception exception) {
                callback.onError(translateError(exception));
            }
        });
    }

    // Tạo các kỳ hạn còn thiếu với lãi suất mặc định, các kỳ hạn đã có được giữ nguyên.
    public void initializeDefaultRates(Map<Long, InterestRate> existingRates,
                                       String officerUid, final SimpleCallback callback) {
        CollectionReference ratesCollection =
                firebaseFirestore.collection(COLLECTION_INTEREST_RATES);
        WriteBatch writeBatch = firebaseFirestore.batch();
        int createdCount = 0;

        for (int index = 0; index < InterestRate.TERM_MONTHS_OPTIONS.length; index++) {
            long termMonths = InterestRate.TERM_MONTHS_OPTIONS[index];
            if (existingRates.containsKey(Long.valueOf(termMonths))) {
                continue;
            }

            double defaultRate = InterestRate.DEFAULT_ANNUAL_RATES[index];
            DocumentReference rateReference =
                    ratesCollection.document(InterestRate.buildDocumentId(termMonths));
            DocumentReference historyReference =
                    rateReference.collection(COLLECTION_HISTORY).document();

            writeBatch.set(rateReference, buildRateData(termMonths, defaultRate, officerUid));
            writeBatch.set(historyReference, buildHistoryData(null, defaultRate, officerUid));
            createdCount++;
        }

        if (createdCount == 0) {
            callback.onError("Đã có đủ lãi suất, không cần khởi tạo");
            return;
        }

        writeBatch.commit()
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

    private Map<String, Object> buildRateData(long termMonths, double annualRate,
                                              String officerUid) {
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("termMonths", termMonths);
        data.put("annualRate", annualRate);
        data.put("updatedBy", officerUid);
        data.put("updatedAt", FieldValue.serverTimestamp());
        return data;
    }

    private Map<String, Object> buildHistoryData(Double oldRate, double newRate,
                                                 String officerUid) {
        Map<String, Object> data = new HashMap<String, Object>();
        data.put("oldRate", oldRate);
        data.put("newRate", newRate);
        data.put("changedBy", officerUid);
        data.put("changedAt", FieldValue.serverTimestamp());
        return data;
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
            if (errorCode == FirebaseFirestoreException.Code.FAILED_PRECONDITION) {
                return exception.getMessage();
            }
        }
        return "Lỗi dữ liệu: " + exception.getMessage();
    }
}