package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.Bank;
import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.data.repository.AccountRepository;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.BankRepository;
import com.example.finalprojectbankapp.data.repository.TransactionRepository;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class InterbankViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final AccountRepository accountRepository = new AccountRepository();
    private final BankRepository bankRepository = new BankRepository();
    private final TransactionRepository transactionRepository =
            new TransactionRepository();

    private final MutableLiveData<Resource<List<Account>>> accountsResult =
            new MutableLiveData<Resource<List<Account>>>();

    private final MutableLiveData<Resource<List<Bank>>> banksResult =
            new MutableLiveData<Resource<List<Bank>>>();

    private final MutableLiveData<Resource<Long>> feeResult =
            new MutableLiveData<Resource<Long>>();

    private final MutableLiveData<Resource<TransactionReceipt>> commitResult =
            new MutableLiveData<Resource<TransactionReceipt>>();

    private ListenerRegistration accountsListener;

    private String pendingTxRef;
    private String pendingFromAccountNumber;
    private String pendingBankCode;
    private String pendingBankName;
    private String pendingToAccountNumber;
    private String pendingToAccountName;
    private String pendingDescription;

    private long pendingAmount;
    private long pendingFee;

    private boolean isCommitting;
    private boolean receiptShown;

    public LiveData<Resource<List<Account>>> getAccountsResult() {
        return accountsResult;
    }

    public LiveData<Resource<List<Bank>>> getBanksResult() {
        return banksResult;
    }

    public LiveData<Resource<Long>> getFeeResult() {
        return feeResult;
    }

    public LiveData<Resource<TransactionReceipt>> getCommitResult() {
        return commitResult;
    }

    public String getPendingToAccountNumber() {
        return pendingToAccountNumber;
    }

    public String getPendingToAccountName() {
        return pendingToAccountName;
    }

    public String getPendingBankName() {
        return pendingBankName;
    }

    public boolean isReceiptShown() {
        return receiptShown;
    }

    public void markReceiptShown() {
        receiptShown = true;
    }

    public void startObservingAccounts() {
        if (accountsListener != null) {
            return;
        }

        String uid = authRepository.getCurrentUserId();

        if (uid == null) {
            accountsResult.setValue(Resource.<List<Account>>error(
                    "Phiên đăng nhập đã hết hạn"
            ));
            return;
        }

        accountsResult.setValue(Resource.<List<Account>>loading());

        accountsListener = accountRepository.observeAccounts(
                uid,
                new AccountRepository.AccountListCallback() {
                    @Override
                    public void onData(List<Account> accounts) {
                        List<Account> checkingAccounts =
                                new ArrayList<Account>();

                        for (int i = 0; i < accounts.size(); i++) {
                            Account account = accounts.get(i);

                            if (Account.TYPE_CHECKING.equals(account.getType())
                                    && Account.STATUS_ACTIVE.equals(account.getStatus())) {
                                checkingAccounts.add(account);
                            }
                        }

                        accountsResult.setValue(
                                Resource.success(checkingAccounts)
                        );
                    }

                    @Override
                    public void onError(String message) {
                        accountsResult.setValue(
                                Resource.<List<Account>>error(message)
                        );
                    }
                }
        );
    }

    public void loadBanks() {
        banksResult.setValue(Resource.<List<Bank>>loading());

        bankRepository.getBanks(
                new BankRepository.BankListCallback() {
                    @Override
                    public void onSuccess(List<Bank> banks) {
                        if (banks.isEmpty()) {
                            banksResult.setValue(
                                    Resource.<List<Bank>>error(
                                            "Chưa có ngân hàng nào trong hệ thống"
                                    )
                            );
                            return;
                        }

                        banksResult.setValue(Resource.success(banks));
                    }

                    @Override
                    public void onError(String message) {
                        banksResult.setValue(
                                Resource.<List<Bank>>error(message)
                        );
                    }
                }
        );
    }

    public void loadFee() {
        feeResult.setValue(Resource.<Long>loading());

        transactionRepository.getInterbankFee(
                new TransactionRepository.InterbankFeeCallback() {
                    @Override
                    public void onSuccess(long fee) {
                        feeResult.setValue(Resource.success(Long.valueOf(fee)));
                    }

                    @Override
                    public void onError(String message) {
                        feeResult.setValue(Resource.<Long>error(message));
                    }
                }
        );
    }

    public String validateInput(
            Account fromAccount,
            Bank bank,
            String toAccountNumber,
            String toAccountName,
            String amountText,
            Long fee
    ) {
        if (fromAccount == null) {
            return "Vui lòng chọn tài khoản nguồn";
        }

        if (bank == null) {
            return "Vui lòng chọn ngân hàng nhận";
        }

        if (toAccountNumber == null
                || !toAccountNumber.matches("[0-9]{6,20}")) {
            return "Số tài khoản nhận phải có từ 6 đến 20 chữ số";
        }

        if (toAccountName == null || toAccountName.trim().isEmpty()) {
            return "Vui lòng nhập tên người nhận";
        }

        long amount = MoneyFormatter.parseAmount(amountText);

        if (amount == MoneyFormatter.INVALID_AMOUNT || amount <= 0L) {
            return "Số tiền không hợp lệ";
        }

        if (fee == null || fee.longValue() < 0L) {
            return "Chưa tải được phí chuyển khoản";
        }

        if (amount > Long.MAX_VALUE - fee.longValue()) {
            return "Số tiền giao dịch vượt giới hạn";
        }

        long balance = 0L;

        if (fromAccount.getBalance() != null) {
            balance = fromAccount.getBalance().longValue();
        }

        if (amount + fee.longValue() > balance) {
            return "Số dư không đủ để thanh toán cả phí chuyển khoản";
        }

        return null;
    }

    public String prepare(
            String fromAccountNumber,
            Bank bank,
            String toAccountNumber,
            String toAccountName,
            long amount,
            long fee,
            String description
    ) {
        pendingTxRef = UUID.randomUUID().toString();

        pendingFromAccountNumber = fromAccountNumber;
        pendingBankCode = bank.getBankCode();
        pendingBankName = bank.getName();
        pendingToAccountNumber = toAccountNumber;
        pendingToAccountName = toAccountName;
        pendingAmount = amount;
        pendingFee = fee;
        pendingDescription = description;

        receiptShown = false;

        return pendingTxRef;
    }

    public void commitAfterOtp(String verifiedTxRef) {
        if (isCommitting) {
            return;
        }

        if (pendingTxRef == null || !pendingTxRef.equals(verifiedTxRef)) {
            commitResult.setValue(
                    Resource.<TransactionReceipt>error(
                            "Không có giao dịch đang chờ xác thực"
                    )
            );
            return;
        }

        String uid = authRepository.getCurrentUserId();

        if (uid == null) {
            commitResult.setValue(
                    Resource.<TransactionReceipt>error(
                            "Phiên đăng nhập đã hết hạn"
                    )
            );
            return;
        }

        final String fromAccount = pendingFromAccountNumber;
        final String bankCode = pendingBankCode;
        final String bankName = pendingBankName;
        final String toAccount = pendingToAccountNumber;
        final String toName = pendingToAccountName;
        final long amount = pendingAmount;
        final long fee = pendingFee;
        final String description = pendingDescription;

        pendingTxRef = null;
        isCommitting = true;

        commitResult.setValue(Resource.<TransactionReceipt>loading());

        transactionRepository.transferInterbank(
                uid,
                fromAccount,
                bankCode,
                bankName,
                toAccount,
                toName,
                amount,
                fee,
                description,
                new TransactionRepository.TransactionCallback() {
                    @Override
                    public void onSuccess(String referenceCode, long balanceAfter) {
                        isCommitting = false;

                        TransactionReceipt receipt = new TransactionReceipt(
                                referenceCode,
                                TransactionRecord.TYPE_INTERBANK_OUT,
                                fromAccount,
                                amount,
                                balanceAfter,
                                description
                        );

                        commitResult.setValue(Resource.success(receipt));
                    }

                    @Override
                    public void onError(String message) {
                        isCommitting = false;

                        commitResult.setValue(
                                Resource.<TransactionReceipt>error(message)
                        );
                    }
                }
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