package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.Bill;
import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.example.finalprojectbankapp.data.model.Provider;
import com.example.finalprojectbankapp.data.repository.AccountRepository;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.BillRepository;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

public class BillPaymentViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final AccountRepository accountRepository = new AccountRepository();
    private final BillRepository billRepository = new BillRepository();

    private final MutableLiveData<Resource<List<Account>>> checkingAccountsResult =
            new MutableLiveData<Resource<List<Account>>>();

    private final MutableLiveData<Resource<List<Provider>>> providersResult =
            new MutableLiveData<Resource<List<Provider>>>();

    private final MutableLiveData<Resource<Bill>> billResult =
            new MutableLiveData<Resource<Bill>>();

    private ListenerRegistration accountsListener;

    public LiveData<Resource<List<Account>>> getCheckingAccountsResult() {
        return checkingAccountsResult;
    }

    public LiveData<Resource<List<Provider>>> getProvidersResult() {
        return providersResult;
    }

    public LiveData<Resource<Bill>> getBillResult() {
        return billResult;
    }

    // Nghe realtime các tài khoản checking đang hoạt động của khách.
    public void startObserving() {
        if (accountsListener != null) {
            return;
        }

        String ownerUid = authRepository.getCurrentUserId();

        if (ownerUid == null) {
            checkingAccountsResult.setValue(Resource.<List<Account>>error(
                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        checkingAccountsResult.setValue(Resource.<List<Account>>loading());

        accountsListener = accountRepository.observeAccounts(ownerUid,
                new AccountRepository.AccountListCallback() {
                    @Override
                    public void onData(List<Account> accounts) {
                        List<Account> checkingAccounts = new ArrayList<Account>();

                        for (int index = 0; index < accounts.size(); index++) {
                            Account account = accounts.get(index);
                            boolean isChecking =
                                    Account.TYPE_CHECKING.equals(account.getType());
                            boolean isActive =
                                    Account.STATUS_ACTIVE.equals(account.getStatus());

                            if (isChecking && isActive) {
                                checkingAccounts.add(account);
                            }
                        }

                        checkingAccountsResult.setValue(
                                Resource.success(checkingAccounts));
                    }

                    @Override
                    public void onError(String message) {
                        checkingAccountsResult.setValue(
                                Resource.<List<Account>>error(message));
                    }
                });
    }

    public void loadProviders(String type) {
        providersResult.setValue(Resource.<List<Provider>>loading());

        billRepository.loadProviders(type, new BillRepository.ProviderListCallback() {
            @Override
            public void onSuccess(List<Provider> providers) {
                providersResult.setValue(Resource.success(providers));
            }

            @Override
            public void onError(String message) {
                providersResult.setValue(Resource.<List<Provider>>error(message));
            }
        });
    }

    public void findBill(String providerId, String customerCode) {
        billResult.setValue(Resource.<Bill>loading());

        billRepository.findUnpaidBill(providerId, customerCode,
                new BillRepository.BillCallback() {
                    @Override
                    public void onSuccess(Bill bill) {
                        // bill có thể là null (không có hoá đơn chưa trả).
                        billResult.setValue(Resource.success(bill));
                    }

                    @Override
                    public void onError(String message) {
                        billResult.setValue(Resource.<Bill>error(message));
                    }
                });
    }

    // Trả về thông báo lỗi, hoặc null nếu hợp lệ.
    public String validatePayment(Account fromAccount, Bill bill) {
        if (fromAccount == null) {
            return "Chưa chọn tài khoản nguồn";
        }

        if (bill == null || bill.getAmount() == null) {
            return "Chưa có hoá đơn để thanh toán";
        }

        long balance = 0L;

        if (fromAccount.getBalance() != null) {
            balance = fromAccount.getBalance().longValue();
        }

        if (balance < bill.getAmount().longValue()) {
            return "Số dư không đủ để thanh toán hoá đơn";
        }

        return null;
    }

    public PaymentRequest buildRequest(Account fromAccount, Bill bill, Provider provider) {
        String category = bill.getType();
        String typeName = PaymentRequest.CATEGORY_ELECTRICITY.equals(category)
                ? "điện" : "nước";

        String description = "Thanh toán hoá đơn " + typeName
                + " kỳ " + bill.getPeriod()
                + " - " + bill.getCustomerCode();

        String summary = "Thanh toán hoá đơn " + typeName + " " + provider.getName()
                + " kỳ " + bill.getPeriod() + ": "
                + MoneyFormatter.formatVnd(bill.getAmount().longValue());

        return new PaymentRequest(
                fromAccount.getAccountNumber(),
                bill.getAmount().longValue(),
                description,
                category,
                bill.getBillId(),
                provider.getName(),
                summary,
                "Thanh toán hoá đơn thành công"
        );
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