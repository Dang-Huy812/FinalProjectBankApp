
package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.InterestRate;
import com.example.finalprojectbankapp.data.repository.InterestRateRepository;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.firestore.ListenerRegistration;

public class SavingDetailViewModel extends ViewModel {

    private final InterestRateRepository interestRateRepository =
            new InterestRateRepository();

    private final MutableLiveData<Resource<InterestRate>> rateResult =
            new MutableLiveData<Resource<InterestRate>>();

    private ListenerRegistration rateListener;
    private Long observedTermMonths;

    public LiveData<Resource<InterestRate>> getRateResult() {
        return rateResult;
    }

    public void observeRate(long termMonths) {
        if (rateListener != null
                && observedTermMonths != null
                && observedTermMonths.longValue() == termMonths) {
            return;
        }

        removeRateListener();

        observedTermMonths = Long.valueOf(termMonths);

        rateResult.setValue(
                Resource.<InterestRate>loading()
        );

        rateListener = interestRateRepository.observeRate(
                termMonths,
                new InterestRateRepository.RateCallback() {
                    @Override
                    public void onData(InterestRate interestRate) {
                        rateResult.setValue(
                                Resource.success(interestRate)
                        );
                    }

                    @Override
                    public void onError(String message) {
                        rateResult.setValue(
                                Resource.<InterestRate>error(message)
                        );
                    }
                }
        );
    }

    private void removeRateListener() {
        if (rateListener != null) {
            rateListener.remove();
            rateListener = null;
        }
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        removeRateListener();
    }
}
