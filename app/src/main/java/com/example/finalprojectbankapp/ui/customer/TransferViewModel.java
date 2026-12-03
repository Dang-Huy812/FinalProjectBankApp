package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.data.repository.AccountRepository;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.TransactionRepository;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.firebase.firestore.ListenerRegistration;
import com.example.finalprojectbankapp.data.model.FaceTemplate;
import com.example.finalprojectbankapp.data.repository.ConfigRepository;
import com.example.finalprojectbankapp.data.repository.KycRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Giữ giao dịch chuyển tiền đang chờ OTP. Tiền CHỈ được chuyển qua commitAfterOtp(),
// và hàm này chỉ chạy khi mã tham chiếu OTP trả về trùng với mã đã gửi đi.
public class TransferViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final AccountRepository accountRepository = new AccountRepository();
    private final TransactionRepository transactionRepository = new TransactionRepository();
    private final ConfigRepository configRepository = new ConfigRepository();
    private final KycRepository kycRepository = new KycRepository();

    private final MutableLiveData<Resource<Boolean>> faceRequirementResult =
            new MutableLiveData<Resource<Boolean>>();

    private boolean faceRequired;
    private boolean faceVerified;

    private final MutableLiveData<Resource<List<Account>>> checkingAccountsResult =
            new MutableLiveData<Resource<List<Account>>>();

    private final MutableLiveData<Resource<Account>> receiverResult =
            new MutableLiveData<Resource<Account>>();

    private final MutableLiveData<Resource<TransactionReceipt>> commitResult =
            new MutableLiveData<Resource<TransactionReceipt>>();

    private ListenerRegistration accountsListener;

    private String pendingTxRef;
    private String pendingFromAccountNumber;
    private String pendingToAccountNumber;
    private String pendingReceiverMaskedName;
    private long pendingAmount;
    private String pendingDescription;

    private boolean isCommitting;
    private boolean isReceiptShown;

    public LiveData<Resource<List<Account>>> getCheckingAccountsResult() {
        return checkingAccountsResult;
    }

    public LiveData<Resource<Account>> getReceiverResult() {
        return receiverResult;
    }

    public LiveData<Resource<TransactionReceipt>> getCommitResult() {
        return commitResult;
    }

    public String getPendingToAccountNumber() {
        return pendingToAccountNumber;
    }

    public String getPendingReceiverMaskedName() {
        return pendingReceiverMaskedName;
    }

    public boolean isReceiptShown() {
        return isReceiptShown;
    }

    public void markReceiptShown() {
        isReceiptShown = true;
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
                            boolean isChecking = Account.TYPE_CHECKING.equals(account.getType());
                            boolean isActive = Account.STATUS_ACTIVE.equals(account.getStatus());

                            if (isChecking && isActive) {
                                checkingAccounts.add(account);
                            }
                        }

                        checkingAccountsResult.setValue(Resource.success(checkingAccounts));
                    }

                    @Override
                    public void onError(String message) {
                        checkingAccountsResult.setValue(
                                Resource.<List<Account>>error(message));
                    }
                });
    }

    // Trả về thông báo lỗi, hoặc null nếu dữ liệu nhập hợp lệ.
    public String validateToAccount(Account fromAccount, String toAccountNumber) {
        if (fromAccount == null) {
            return "Chưa chọn tài khoản nguồn";
        }
        if (toAccountNumber == null || !toAccountNumber.matches("[0-9]{10}")) {
            return "Số tài khoản nhận phải gồm đúng 10 chữ số";
        }
        if (toAccountNumber.equals(fromAccount.getAccountNumber())) {
            return "Không thể chuyển cho chính tài khoản nguồn";
        }
        return null;
    }

    public String validateAmount(Account fromAccount, String amountText) {
        long amount = MoneyFormatter.parseAmount(amountText);
        if (amount == MoneyFormatter.INVALID_AMOUNT || amount <= 0L) {
            return "Số tiền không hợp lệ";
        }

        long balance = 0L;
        if (fromAccount != null && fromAccount.getBalance() != null) {
            balance = fromAccount.getBalance().longValue();
        }
        if (amount > balance) {
            return "Số dư không đủ";
        }
        return null;
    }

    public void lookupReceiver(String toAccountNumber) {
        receiverResult.setValue(Resource.<Account>loading());

        transactionRepository.findReceiverAccount(toAccountNumber,
                new TransactionRepository.ReceiverCallback() {
                    @Override
                    public void onFound(Account receiverAccount) {
                        receiverResult.setValue(Resource.success(receiverAccount));
                    }

                    @Override
                    public void onError(String message) {
                        receiverResult.setValue(Resource.<Account>error(message));
                    }
                });
    }

    public LiveData<Resource<Boolean>> getFaceRequirementResult() {
        return faceRequirementResult;
    }

    // Kiểm tra giao dịch có cần quét mặt không. Dữ liệu trả về: true = cần quét mặt.
    public void checkFaceRequirement(final long amount) {
        faceRequired = false;
        faceVerified = false;

        final String uid = authRepository.getCurrentUserId();

        if (uid == null) {
            faceRequirementResult.setValue(Resource.<Boolean>error(
                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        faceRequirementResult.setValue(Resource.<Boolean>loading());

        configRepository.getFaceThreshold(new ConfigRepository.LongCallback() {
            @Override
            public void onSuccess(long threshold) {
                if (amount < threshold) {
                    faceRequired = false;
                    faceRequirementResult.setValue(Resource.success(Boolean.FALSE));
                    return;
                }

                checkCustomerHasFace(uid, threshold);
            }

            @Override
            public void onError(String message) {
                faceRequirementResult.setValue(Resource.<Boolean>error(message));
            }
        });
    }

    private void checkCustomerHasFace(String uid, final long threshold) {
        kycRepository.loadFace(uid, new KycRepository.FaceCallback() {
            @Override
            public void onSuccess(FaceTemplate faceTemplate) {
                if (faceTemplate == null || faceTemplate.getImageBase64() == null) {
                    faceRequirementResult.setValue(Resource.<Boolean>error(
                            "Giao dịch từ " + MoneyFormatter.formatVnd(threshold)
                                    + " cần xác thực khuôn mặt, nhưng bạn chưa đăng ký eKYC."
                                    + " Vui lòng đến quầy gặp nhân viên ngân hàng."));
                    return;
                }

                faceRequired = true;
                faceRequirementResult.setValue(Resource.success(Boolean.TRUE));
            }

            @Override
            public void onError(String message) {
                faceRequirementResult.setValue(Resource.<Boolean>error(message));
            }
        });
    }

    public void markFaceVerified() {
        faceVerified = true;
    }

    // Ghi nhớ giao dịch và trả về mã tham chiếu để gửi sang màn OTP.
    public String prepare(String fromAccountNumber,
                          String toAccountNumber,
                          String receiverMaskedName,
                          long amount,
                          String description) {
        pendingTxRef = UUID.randomUUID().toString();
        pendingFromAccountNumber = fromAccountNumber;
        pendingToAccountNumber = toAccountNumber;
        pendingReceiverMaskedName = receiverMaskedName;
        pendingAmount = amount;
        pendingDescription = description;
        isReceiptShown = false;
        return pendingTxRef;
    }

    // Gọi khi màn OTP trả về RESULT_OK. Từ chối nếu mã tham chiếu không khớp giao dịch đang chờ.
    public void commitAfterOtp(String verifiedTxRef) {
        if (isCommitting) {
            return;
        }
        if (pendingTxRef == null || !pendingTxRef.equals(verifiedTxRef)) {
            commitResult.setValue(Resource.<TransactionReceipt>error(
                    "Không có giao dịch nào đang chờ xác thực"));
            return;
        }

        String senderUid = authRepository.getCurrentUserId();
        if (senderUid == null) {
            commitResult.setValue(Resource.<TransactionReceipt>error(
                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        // Giao dịch giá trị cao bắt buộc đã qua quét mặt, không có đường tắt.
        if (faceRequired && !faceVerified) {
            commitResult.setValue(Resource.<TransactionReceipt>error(
                    "Giao dịch giá trị cao chưa được xác thực khuôn mặt"));
            return;
        }

        final String fromAccountNumber = pendingFromAccountNumber;
        final String toAccountNumber = pendingToAccountNumber;
        final long amount = pendingAmount;
        final String description = pendingDescription;

        // Mỗi mã OTP chỉ được dùng cho một lần commit.
        pendingTxRef = null;
        faceRequired = false;
        faceVerified = false;
        isCommitting = true;
        commitResult.setValue(Resource.<TransactionReceipt>loading());

        transactionRepository.transferInternal(senderUid, fromAccountNumber, toAccountNumber,
                amount, description, new TransactionRepository.TransactionCallback() {
                    @Override
                    public void onSuccess(String referenceCode, long balanceAfter) {
                        isCommitting = false;
                        TransactionReceipt receipt = new TransactionReceipt(
                                referenceCode, TransactionRecord.TYPE_TRANSFER_OUT,
                                fromAccountNumber, amount, balanceAfter, description);
                        commitResult.setValue(Resource.success(receipt));
                    }

                    @Override
                    public void onError(String message) {
                        isCommitting = false;
                        commitResult.setValue(Resource.<TransactionReceipt>error(message));
                    }
                });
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