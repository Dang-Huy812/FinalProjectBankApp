package com.example.finalprojectbankapp.ui.officer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.CreateCustomerRequest;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.CustomerRepository;
import com.example.finalprojectbankapp.util.Resource;

public class CreateCustomerViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final CustomerRepository customerRepository = new CustomerRepository();

    // Dữ liệu thành công là uid của khách vừa tạo.
    private final MutableLiveData<Resource<String>> createResult =
            new MutableLiveData<Resource<String>>();

    public LiveData<Resource<String>> getCreateResult() {
        return createResult;
    }

    public void createCustomer(CreateCustomerRequest request) {
        Resource<String> currentResult = createResult.getValue();
        if (currentResult != null && currentResult.getState() == Resource.State.LOADING) {
            return;
        }

        String officerUid = authRepository.getCurrentUserId();
        if (officerUid == null) {
            createResult.setValue(Resource.<String>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        createResult.setValue(Resource.<String>loading());

        customerRepository.createCustomer(request, officerUid,
                new CustomerRepository.CreateCustomerCallback() {
                    @Override
                    public void onSuccess(String newCustomerUid) {
                        createResult.setValue(Resource.success(newCustomerUid));
                    }

                    @Override
                    public void onError(String message) {
                        createResult.setValue(Resource.<String>error(message));
                    }
                });
    }
}