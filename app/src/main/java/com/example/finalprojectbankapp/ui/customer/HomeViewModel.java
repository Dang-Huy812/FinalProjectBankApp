package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.repository.AccountRepository;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

public class HomeViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final AccountRepository accountRepository = new AccountRepository();

    private final MutableLiveData<Resource<List<Account>>> accountsResult =
            new MutableLiveData<Resource<List<Account>>>();

    private ListenerRegistration accountsListener;

    public LiveData<Resource<List<Account>>> getAccountsResult() {
        return accountsResult;
    }

    // Bắt đầu nghe realtime. Gọi nhiều lần cũng chỉ đăng ký một listener.
    public void startObserving() {
        if (accountsListener != null) {
            return;
        }

        String ownerUid = authRepository.getCurrentUserId();
        if (ownerUid == null) {
            accountsResult.setValue(Resource.<List<Account>>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        accountsResult.setValue(Resource.<List<Account>>loading());

        accountsListener = accountRepository.observeAccounts(ownerUid,
                new AccountRepository.AccountListCallback() {
                    @Override
                    public void onData(List<Account> accounts) {
                        accountsResult.setValue(Resource.success(accounts));
                    }

                    @Override
                    public void onError(String message) {
                        accountsResult.setValue(Resource.<List<Account>>error(message));
                    }
                });
    }

    // Tổng tài sản = tổng số dư checking + saving đang hoạt động (mortgage không tính).
    public static long calculateTotalAssets(List<Account> accounts) {
        long total = 0L;
        for (int index = 0; index < accounts.size(); index++) {
            Account account = accounts.get(index);
            if (!Account.STATUS_ACTIVE.equals(account.getStatus())) {
                continue;
            }
            boolean isAssetAccount = Account.TYPE_CHECKING.equals(account.getType())
                    || Account.TYPE_SAVING.equals(account.getType());
            if (isAssetAccount && account.getBalance() != null) {
                total = total + account.getBalance().longValue();
            }
        }
        return total;
    }

    // Tổng dư nợ các khoản vay thế chấp đang hoạt động.
    public static long calculateTotalDebt(List<Account> accounts) {
        long total = 0L;
        for (int index = 0; index < accounts.size(); index++) {
            Account account = accounts.get(index);
            if (!Account.STATUS_ACTIVE.equals(account.getStatus())) {
                continue;
            }
            if (Account.TYPE_MORTGAGE.equals(account.getType())
                    && account.getOutstandingBalance() != null) {
                total = total + account.getOutstandingBalance().longValue();
            }
        }
        return total;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (accountsListener != null) {
            accountsListener.remove();
            accountsListener = null;
        }
    }
}