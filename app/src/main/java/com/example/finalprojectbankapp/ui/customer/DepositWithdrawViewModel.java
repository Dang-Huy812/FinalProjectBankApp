package com.example.finalprojectbankapp.ui.customer;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.TransactionRepository;
import com.example.finalprojectbankapp.util.Resource;

import java.util.UUID;

// Giữ giao dịch đang chờ OTP. Giao dịch CHỈ được thực hiện qua commitAfterOtp(), và hàm này
// chỉ chạy khi mã tham chiếu OTP trả về trùng với mã đã gửi đi: không có đường tắt nào khác.
public class DepositWithdrawViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final TransactionRepository transactionRepository = new TransactionRepository();

    private final MutableLiveData<Resource<TransactionReceipt>> commitResult =
            new MutableLiveData<Resource<TransactionReceipt>>();

    private String pendingTxRef;
    private String pendingAccountNumber;
    private boolean pendingIsDeposit;
    private long pendingAmount;
    private String pendingDescription;

    private boolean isCommitting;

    public LiveData<Resource<TransactionReceipt>> getCommitResult() {
        return commitResult;
    }

    // Ghi nhớ giao dịch và trả về mã tham chiếu để gửi sang màn OTP.
    public String prepare(String accountNumber,
                          boolean isDeposit,
                          long amount,
                          String description) {
        pendingTxRef = UUID.randomUUID().toString();
        pendingAccountNumber = accountNumber;
        pendingIsDeposit = isDeposit;
        pendingAmount = amount;
        pendingDescription = description;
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

        String ownerUid = authRepository.getCurrentUserId();
        if (ownerUid == null) {
            commitResult.setValue(Resource.<TransactionReceipt>error(
                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        final String accountNumber = pendingAccountNumber;
        final long amount = pendingAmount;
        final String description = pendingDescription;
        final boolean isDeposit = pendingIsDeposit;

        // Mỗi mã OTP chỉ được dùng cho một lần commit.
        pendingTxRef = null;
        isCommitting = true;
        commitResult.setValue(Resource.<TransactionReceipt>loading());

        TransactionRepository.TransactionCallback callback =
                new TransactionRepository.TransactionCallback() {
                    @Override
                    public void onSuccess(String referenceCode, long balanceAfter) {
                        isCommitting = false;
                        String type = TransactionRecord.TYPE_WITHDRAW;
                        if (isDeposit) {
                            type = TransactionRecord.TYPE_DEPOSIT;
                        }
                        TransactionReceipt receipt = new TransactionReceipt(
                                referenceCode, type, accountNumber,
                                amount, balanceAfter, description);
                        commitResult.setValue(Resource.success(receipt));
                    }

                    @Override
                    public void onError(String message) {
                        isCommitting = false;
                        commitResult.setValue(Resource.<TransactionReceipt>error(message));
                    }
                };

        if (isDeposit) {
            transactionRepository.deposit(ownerUid, accountNumber, amount, description, callback);
        } else {
            transactionRepository.withdraw(ownerUid, accountNumber, amount, description, callback);
        }
    }
}
