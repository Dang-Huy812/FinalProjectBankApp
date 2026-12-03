package com.example.finalprojectbankapp.ui.officer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.OpenAccountRequest;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.data.repository.AccountRepository;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.CustomerRepository;
import com.example.finalprojectbankapp.util.Resource;

import java.util.List;

public class OpenAccountViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final CustomerRepository customerRepository = new CustomerRepository();
    private final AccountRepository accountRepository = new AccountRepository();

    private final MutableLiveData<Resource<List<User>>> customersResult =
            new MutableLiveData<Resource<List<User>>>();

    // Dữ liệu thành công là số tài khoản vừa mở.
    private final MutableLiveData<Resource<String>> openResult =
            new MutableLiveData<Resource<String>>();

    public LiveData<Resource<List<User>>> getCustomersResult() {
        return customersResult;
    }

    public LiveData<Resource<String>> getOpenResult() {
        return openResult;
    }

    public void loadCustomers() {
        customersResult.setValue(Resource.<List<User>>loading());

        customerRepository.getActiveCustomers(new CustomerRepository.CustomerListCallback() {
            @Override
            public void onSuccess(List<User> customers) {
                customersResult.setValue(Resource.success(customers));
            }

            @Override
            public void onError(String message) {
                customersResult.setValue(Resource.<List<User>>error(message));
            }
        });
    }

    public void openAccount(OpenAccountRequest request) {
        Resource<String> currentResult = openResult.getValue();
        if (currentResult != null && currentResult.getState() == Resource.State.LOADING) {
            return;
        }

        String officerUid = authRepository.getCurrentUserId();
        if (officerUid == null) {
            openResult.setValue(Resource.<String>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        openResult.setValue(Resource.<String>loading());

        accountRepository.openAccount(request, officerUid,
                new AccountRepository.OpenAccountCallback() {
                    @Override
                    public void onSuccess(String accountNumber) {
                        openResult.setValue(Resource.success(accountNumber));
                    }

                    @Override
                    public void onError(String message) {
                        openResult.setValue(Resource.<String>error(message));
                    }
                });
    }
}