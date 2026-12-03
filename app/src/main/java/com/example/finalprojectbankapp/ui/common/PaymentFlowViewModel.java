package com.example.finalprojectbankapp.ui.common;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.FaceTemplate;
import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.data.model.TransactionRecord;
import com.example.finalprojectbankapp.data.payment.PaymentEffectFactory;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.ConfigRepository;
import com.example.finalprojectbankapp.data.repository.KycRepository;
import com.example.finalprojectbankapp.data.repository.TransactionRepository;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;

import java.util.UUID;

// Giữ trạng thái một lần thanh toán: kiểm tra quét mặt -> OTP -> commit.
// Tiền CHỈ được trừ trong commitAfterOtp(), và hàm này từ chối nếu thiếu bước quét mặt (giao dịch lớn)
// hoặc mã tham chiếu OTP không khớp.
public class PaymentFlowViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final ConfigRepository configRepository = new ConfigRepository();
    private final KycRepository kycRepository = new KycRepository();
    private final TransactionRepository transactionRepository = new TransactionRepository();

    private final MutableLiveData<Resource<Boolean>> faceRequirementResult =
            new MutableLiveData<Resource<Boolean>>();

    private final MutableLiveData<Resource<TransactionReceipt>> commitResult =
            new MutableLiveData<Resource<TransactionReceipt>>();

    private PaymentRequest pendingRequest;
    private String pendingTxRef;
    private boolean faceRequired;
    private boolean faceVerified;
    private boolean isCommitting;
    private boolean isReceiptShown;

    public LiveData<Resource<Boolean>> getFaceRequirementResult() {
        return faceRequirementResult;
    }

    public LiveData<Resource<TransactionReceipt>> getCommitResult() {
        return commitResult;
    }

    public PaymentRequest getPendingRequest() {
        return pendingRequest;
    }

    public boolean isReceiptShown() {
        return isReceiptShown;
    }

    public void markReceiptShown() {
        isReceiptShown = true;
    }

    public void markFaceVerified() {
        faceVerified = true;
    }

    // Bước 1: ghi nhớ yêu cầu và kiểm tra có cần quét mặt không (dữ liệu trả về: true = cần).
    public void beginPayment(final PaymentRequest request) {
        pendingRequest = request;
        pendingTxRef = null;
        faceRequired = false;
        faceVerified = false;
        isReceiptShown = false;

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
                if (request.getAmount() < threshold) {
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

    // Bước 2: tạo mã tham chiếu gửi sang màn OTP.
    public String prepareOtp() {
        pendingTxRef = UUID.randomUUID().toString();
        return pendingTxRef;
    }

    // Bước 3: chỉ chạy khi OTP đúng. Mỗi mã OTP chỉ dùng cho một lần commit.
    public void commitAfterOtp(String verifiedTxRef) {
        if (isCommitting) {
            return;
        }

        if (pendingRequest == null || pendingTxRef == null
                || !pendingTxRef.equals(verifiedTxRef)) {
            commitResult.setValue(Resource.<TransactionReceipt>error(
                    "Không có giao dịch nào đang chờ xác thực"));
            return;
        }

        if (faceRequired && !faceVerified) {
            commitResult.setValue(Resource.<TransactionReceipt>error(
                    "Giao dịch giá trị cao chưa được xác thực khuôn mặt"));
            return;
        }

        String ownerUid = authRepository.getCurrentUserId();

        if (ownerUid == null) {
            commitResult.setValue(Resource.<TransactionReceipt>error(
                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        final PaymentRequest request = pendingRequest;

        pendingTxRef = null;
        faceRequired = false;
        faceVerified = false;
        isCommitting = true;
        commitResult.setValue(Resource.<TransactionReceipt>loading());

        transactionRepository.pay(
                ownerUid,
                request,
                PaymentEffectFactory.create(request),
                new TransactionRepository.TransactionCallback() {
                    @Override
                    public void onSuccess(String referenceCode, long balanceAfter) {
                        isCommitting = false;

                        TransactionReceipt receipt = new TransactionReceipt(
                                referenceCode,
                                TransactionRecord.TYPE_PAYMENT,
                                request.getFromAccountNumber(),
                                request.getAmount(),
                                balanceAfter,
                                request.getDescription());

                        commitResult.setValue(Resource.success(receipt));
                    }

                    @Override
                    public void onError(String message) {
                        isCommitting = false;
                        commitResult.setValue(
                                Resource.<TransactionReceipt>error(message));
                    }
                }
        );
    }
}