package com.example.finalprojectbankapp.ui.officer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.User;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.CustomerRepository;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.Timestamp;

import java.util.List;
import java.util.Date;

public class CustomerDetailViewModel extends ViewModel {

    private final CustomerRepository customerRepository =
            new CustomerRepository();

    private final AuthRepository authRepository =
            new AuthRepository();

    private final MutableLiveData<Resource<User>> customerResult =
            new MutableLiveData<Resource<User>>();

    private final MutableLiveData<Resource<List<Account>>> accountsResult =
            new MutableLiveData<Resource<List<Account>>>();

    private final MutableLiveData<Resource<Boolean>> actionResult =
            new MutableLiveData<Resource<Boolean>>();

    public LiveData<Resource<User>> getCustomerResult() {
        return customerResult;
    }

    public LiveData<Resource<List<Account>>> getAccountsResult() {
        return accountsResult;
    }

    public LiveData<Resource<Boolean>> getActionResult() {
        return actionResult;
    }

    public void loadCustomer(String customerUid) {
        customerResult.setValue(Resource.<User>loading());

        customerRepository.getCustomerDetail(
                customerUid,
                new CustomerRepository.CustomerDetailCallback() {
                    @Override
                    public void onSuccess(User customer, List<Account> accounts) {
                        customerResult.setValue(Resource.success(customer));
                        accountsResult.setValue(Resource.success(accounts));
                    }

                    @Override
                    public void onError(String message) {
                        customerResult.setValue(
                                Resource.<User>error(message)
                        );
                        accountsResult.setValue(
                                Resource.<List<Account>>error(message)
                        );
                    }
                }
        );
    }

    public void updateCustomer(
            User customer,
            String fullName,
            String phone,
            String contactEmail,
            String address,
            Date dateOfBirth) {

        String officerUid = authRepository.getCurrentUserId();

        if (officerUid == null) {
            actionResult.setValue(
                    Resource.<Boolean>error("Phiên đăng nhập đã hết")
            );
            return;
        }

        actionResult.setValue(Resource.<Boolean>loading());

        Timestamp dateOfBirthTimestamp = null;

        if (dateOfBirth != null) {
            dateOfBirthTimestamp = new Timestamp(dateOfBirth);
        }

        customerRepository.updateCustomer(
                customer,
                fullName,
                phone,
                contactEmail,
                address,
                dateOfBirthTimestamp,
                officerUid,
                new CustomerRepository.CustomerActionCallback() {
                    @Override
                    public void onSuccess() {
                        actionResult.setValue(Resource.success(true));
                    }

                    @Override
                    public void onError(String message) {
                        actionResult.setValue(
                                Resource.<Boolean>error(message)
                        );
                    }
                }
        );
    }

    public void toggleCustomerStatus(User customer) {
        String officerUid = authRepository.getCurrentUserId();

        if (officerUid == null) {
            actionResult.setValue(
                    Resource.<Boolean>error("Phiên đăng nhập đã hết")
            );
            return;
        }

        actionResult.setValue(Resource.<Boolean>loading());

        customerRepository.updateCustomerStatus(
                customer,
                officerUid,
                new CustomerRepository.CustomerActionCallback() {
                    @Override
                    public void onSuccess() {
                        actionResult.setValue(Resource.success(true));
                    }

                    @Override
                    public void onError(String message) {
                        actionResult.setValue(
                                Resource.<Boolean>error(message)
                        );
                    }
                }
        );
    }
}