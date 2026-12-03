package com.example.finalprojectbankapp.ui.officer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.InterestRate;
import com.example.finalprojectbankapp.data.model.InterestRateHistory;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.InterestRateRepository;
import com.example.finalprojectbankapp.util.Resource;

import java.util.List;
import java.util.Map;

public class InterestRateViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final InterestRateRepository interestRateRepository = new InterestRateRepository();

    private final MutableLiveData<Resource<Map<Long, InterestRate>>> ratesResult =
            new MutableLiveData<Resource<Map<Long, InterestRate>>>();
    private final MutableLiveData<Resource<List<InterestRateHistory>>> historyResult =
            new MutableLiveData<Resource<List<InterestRateHistory>>>();
    // Dữ liệu thành công là câu thông báo hiển thị cho officer.
    private final MutableLiveData<Resource<String>> saveResult =
            new MutableLiveData<Resource<String>>();

    private long selectedTermMonths = 0L;

    public LiveData<Resource<Map<Long, InterestRate>>> getRatesResult() {
        return ratesResult;
    }

    public LiveData<Resource<List<InterestRateHistory>>> getHistoryResult() {
        return historyResult;
    }

    public LiveData<Resource<String>> getSaveResult() {
        return saveResult;
    }

    public void loadRates() {
        ratesResult.setValue(Resource.<Map<Long, InterestRate>>loading());

        interestRateRepository.loadRates(new InterestRateRepository.RatesCallback() {
            @Override
            public void onSuccess(Map<Long, InterestRate> rates) {
                ratesResult.setValue(Resource.success(rates));
            }

            @Override
            public void onError(String message) {
                ratesResult.setValue(Resource.<Map<Long, InterestRate>>error(message));
            }
        });
    }

    public void loadHistory(long termMonths) {
        selectedTermMonths = termMonths;
        historyResult.setValue(Resource.<List<InterestRateHistory>>loading());

        interestRateRepository.loadHistory(termMonths,
                new InterestRateRepository.HistoryCallback() {
                    @Override
                    public void onSuccess(List<InterestRateHistory> historyList) {
                        historyResult.setValue(Resource.success(historyList));
                    }

                    @Override
                    public void onError(String message) {
                        historyResult.setValue(
                                Resource.<List<InterestRateHistory>>error(message));
                    }
                });
    }

    public void saveRate(final long termMonths, final double newRate) {
        if (isSaving()) {
            return;
        }

        String officerUid = authRepository.getCurrentUserId();
        if (officerUid == null) {
            saveResult.setValue(Resource.<String>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        saveResult.setValue(Resource.<String>loading());

        interestRateRepository.updateRate(termMonths, newRate, officerUid,
                new InterestRateRepository.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        saveResult.setValue(Resource.success("Đã đổi lãi suất "
                                + InterestRate.getTermLabel(termMonths)
                                + " thành " + newRate + " %/năm"));
                        loadRates();
                        loadHistory(termMonths);
                    }

                    @Override
                    public void onError(String message) {
                        saveResult.setValue(Resource.<String>error(message));
                    }
                });
    }

    public void initializeDefaultRates() {
        if (isSaving()) {
            return;
        }

        Resource<Map<Long, InterestRate>> currentRates = ratesResult.getValue();
        if (currentRates == null || currentRates.getState() != Resource.State.SUCCESS) {
            saveResult.setValue(Resource.<String>error("Chưa tải xong danh sách lãi suất"));
            return;
        }

        String officerUid = authRepository.getCurrentUserId();
        if (officerUid == null) {
            saveResult.setValue(Resource.<String>error("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        saveResult.setValue(Resource.<String>loading());

        interestRateRepository.initializeDefaultRates(currentRates.getData(), officerUid,
                new InterestRateRepository.SimpleCallback() {
                    @Override
                    public void onSuccess() {
                        saveResult.setValue(Resource.success("Đã khởi tạo lãi suất mặc định"));
                        loadRates();
                        loadHistory(selectedTermMonths);
                    }

                    @Override
                    public void onError(String message) {
                        saveResult.setValue(Resource.<String>error(message));
                    }
                });
    }

    private boolean isSaving() {
        Resource<String> currentResult = saveResult.getValue();
        return currentResult != null && currentResult.getState() == Resource.State.LOADING;
    }
}