package com.example.finalprojectbankapp.ui.officer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.CustomerListItem;
import com.example.finalprojectbankapp.data.repository.CustomerRepository;
import com.example.finalprojectbankapp.util.Resource;

import java.util.List;

public class CustomerListViewModel extends ViewModel {

    private final CustomerRepository customerRepository =
            new CustomerRepository();

    private final MutableLiveData<Resource<List<CustomerListItem>>> customersResult =
            new MutableLiveData<Resource<List<CustomerListItem>>>();

    public LiveData<Resource<List<CustomerListItem>>> getCustomersResult() {
        return customersResult;
    }

    public void loadCustomers() {
        customersResult.setValue(Resource.<List<CustomerListItem>>loading());

        customerRepository.getAllCustomers(
                new CustomerRepository.CustomerManagementCallback() {
                    @Override
                    public void onSuccess(List<CustomerListItem> customers) {
                        customersResult.setValue(Resource.success(customers));
                    }

                    @Override
                    public void onError(String message) {
                        customersResult.setValue(
                                Resource.<List<CustomerListItem>>error(message)
                        );
                    }
                }
        );
    }
}