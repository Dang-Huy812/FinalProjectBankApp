
package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.TransactionRepository;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;

public class HistoryViewModel extends ViewModel {

    private static final int PAGE_SIZE = 10;

    private final AuthRepository authRepository = new AuthRepository();
    private final TransactionRepository transactionRepository =
            new TransactionRepository();

    private final MutableLiveData<Resource<List<TransactionRecord>>> historyResult =
            new MutableLiveData<Resource<List<TransactionRecord>>>();

    private final MutableLiveData<Boolean> hasMoreResult =
            new MutableLiveData<Boolean>();

    private List<TransactionRecord> transactions =
            new ArrayList<TransactionRecord>();

    private DocumentSnapshot lastDocument;

    private String selectedAccountNumber;
    private String selectedTransactionType;

    private Timestamp selectedStartDate;
    private Timestamp selectedEndDate;

    private boolean isLoading;
    private boolean hasMore;

    public LiveData<Resource<List<TransactionRecord>>> getHistoryResult() {
        return historyResult;
    }

    public LiveData<Boolean> getHasMoreResult() {
        return hasMoreResult;
    }

    // Tải trang đầu tiên với các điều kiện lọc hiện tại.
    public void loadFirstPage(
            String accountNumber,
            String transactionType,
            Timestamp startDate,
            Timestamp endDate
    ) {
        selectedAccountNumber = accountNumber;
        selectedTransactionType = transactionType;
        selectedStartDate = startDate;
        selectedEndDate = endDate;

        transactions = new ArrayList<TransactionRecord>();
        lastDocument = null;
        hasMore = false;

        hasMoreResult.setValue(Boolean.FALSE);

        loadHistory(false);
    }

    // Tải trang tiếp theo và nối dữ liệu vào danh sách hiện tại.
    public void loadNextPage() {
        if (isLoading || !hasMore) {
            return;
        }

        loadHistory(true);
    }

    private void loadHistory(final boolean isNextPage) {
        if (isLoading) {
            return;
        }

        String ownerUid = authRepository.getCurrentUserId();

        if (ownerUid == null) {
            historyResult.setValue(
                    Resource.<List<TransactionRecord>>error(
                            "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"
                    )
            );
            return;
        }

        isLoading = true;

        if (!isNextPage) {
            historyResult.setValue(
                    Resource.<List<TransactionRecord>>loading()
            );
        }

        transactionRepository.getHistory(
                ownerUid,
                selectedAccountNumber,
                selectedTransactionType,
                selectedStartDate,
                selectedEndDate,
                lastDocument,
                PAGE_SIZE,
                new TransactionRepository.HistoryCallback() {

                    @Override
                    public void onSuccess(
                            List<TransactionRecord> newTransactions,
                            DocumentSnapshot newLastDocument,
                            boolean newHasMore
                    ) {
                        isLoading = false;

                        if (isNextPage) {
                            transactions.addAll(newTransactions);
                        } else {
                            transactions = new ArrayList<TransactionRecord>(
                                    newTransactions
                            );
                        }

                        lastDocument = newLastDocument;
                        hasMore = newHasMore;

                        hasMoreResult.setValue(
                                Boolean.valueOf(hasMore)
                        );

                        historyResult.setValue(
                                Resource.success(
                                        new ArrayList<TransactionRecord>(
                                                transactions
                                        )
                                )
                        );
                    }

                    @Override
                    public void onError(String message) {
                        isLoading = false;

                        if (!isNextPage) {
                            historyResult.setValue(
                                    Resource.<List<TransactionRecord>>error(
                                            message
                                    )
                            );
                        } else {
                            historyResult.setValue(
                                    Resource.success(
                                            new ArrayList<TransactionRecord>(
                                                    transactions
                                            )
                                    )
                            );
                        }
                    }
                }
        );
    }

    public boolean isLoading() {
        return isLoading;
    }

    public boolean hasMore() {
        return hasMore;
    }
}
