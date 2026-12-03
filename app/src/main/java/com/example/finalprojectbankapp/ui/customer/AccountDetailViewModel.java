package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.repository.AccountRepository;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.firestore.ListenerRegistration;

public class AccountDetailViewModel extends ViewModel {

    private final AccountRepository accountRepository = new AccountRepository();

    private final MutableLiveData<Resource<Account>> accountResult =
            new MutableLiveData<Resource<Account>>();

    private ListenerRegistration accountListener;

    public LiveData<Resource<Account>> getAccountResult() {
        return accountResult;
    }

    public void startObserving(String accountNumber) {
        if (accountListener != null) {
            return;
        }

        accountResult.setValue(Resource.<Account>loading());

        accountListener = accountRepository.observeAccount(accountNumber,
                new AccountRepository.AccountCallback() {
                    @Override
                    public void onData(Account account) {
                        accountResult.setValue(Resource.success(account));
                    }

                    @Override
                    public void onError(String message) {
                        accountResult.setValue(Resource.<Account>error(message));
                    }
                });
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        if (accountListener != null) {
            accountListener.remove();
            accountListener = null;
        }
    }
}