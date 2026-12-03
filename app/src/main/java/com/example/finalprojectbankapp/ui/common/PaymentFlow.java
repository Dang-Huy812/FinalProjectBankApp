package com.example.finalprojectbankapp.ui.common;

import android.content.Intent;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.data.model.PaymentRequest;
import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.ui.customer.ReceiptActivity;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;

// Luồng thanh toán dùng chung cho mọi tiện ích:
// chọn nguồn tiền (do màn hình tiện ích) -> [quét mặt] -> OTP -> runTransaction -> biên lai.
// PHẢI được tạo trong onCreate của Activity (vì đăng ký ActivityResultLauncher).
public class PaymentFlow {

    public interface Listener {
        // true: đang xử lý (hiện vòng quay, khoá nút); false: xong.
        void onBusyChanged(boolean isBusy);

        void onError(String message);
    }

    private final AppCompatActivity activity;
    private final Listener listener;
    private final PaymentFlowViewModel viewModel;

    private final ActivityResultLauncher<Intent> faceLauncher;
    private final ActivityResultLauncher<Intent> otpLauncher;

    private boolean isWaitingForFaceCheck;

    public PaymentFlow(AppCompatActivity activity, Listener listener) {
        this.activity = activity;
        this.listener = listener;
        this.viewModel = new ViewModelProvider(activity).get(PaymentFlowViewModel.class);

        this.faceLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        handleFaceResult(result);
                    }
                }
        );

        this.otpLauncher = activity.registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        handleOtpResult(result);
                    }
                }
        );

        viewModel.getFaceRequirementResult().observe(
                activity,
                new Observer<Resource<Boolean>>() {
                    @Override
                    public void onChanged(Resource<Boolean> resource) {
                        showFaceRequirementResult(resource);
                    }
                }
        );

        viewModel.getCommitResult().observe(
                activity,
                new Observer<Resource<TransactionReceipt>>() {
                    @Override
                    public void onChanged(Resource<TransactionReceipt> resource) {
                        showCommitResult(resource);
                    }
                }
        );
    }

    // Điểm vào duy nhất của mọi tiện ích.
    public void start(PaymentRequest request) {
        isWaitingForFaceCheck = true;
        viewModel.beginPayment(request);
    }

    private void showFaceRequirementResult(Resource<Boolean> resource) {
        if (resource == null || !isWaitingForFaceCheck) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            listener.onBusyChanged(true);
            return;
        }

        listener.onBusyChanged(false);
        isWaitingForFaceCheck = false;

        if (resource.getState() == Resource.State.ERROR) {
            listener.onError(resource.getMessage());
            return;
        }

        Boolean faceRequired = resource.getData();

        if (faceRequired != null && faceRequired.booleanValue()) {
            Intent faceIntent = new Intent(activity, FaceVerifyActivity.class);
            faceLauncher.launch(faceIntent);
        } else {
            startOtp();
        }
    }

    private void handleFaceResult(ActivityResult result) {
        if (result.getResultCode() != AppCompatActivity.RESULT_OK) {
            listener.onError("Giao dịch đã bị huỷ vì chưa xác thực khuôn mặt");
            return;
        }

        viewModel.markFaceVerified();
        startOtp();
    }

    private void startOtp() {
        PaymentRequest request = viewModel.getPendingRequest();

        if (request == null) {
            listener.onError("Không có giao dịch nào đang chờ xác thực");
            return;
        }

        String txRef = viewModel.prepareOtp();

        Intent otpIntent = new Intent(activity, OtpActivity.class);
        otpIntent.putExtra(OtpActivity.EXTRA_OTP_TX_REF, txRef);
        otpIntent.putExtra(OtpActivity.EXTRA_OTP_SUMMARY, request.getSummary());
        otpLauncher.launch(otpIntent);
    }

    // Chỉ khi OTP đúng (RESULT_OK) mới được commit giao dịch.
    private void handleOtpResult(ActivityResult result) {
        if (result.getResultCode() != AppCompatActivity.RESULT_OK
                || result.getData() == null) {
            listener.onError("Giao dịch đã bị huỷ vì chưa xác thực OTP");
            return;
        }

        String verifiedTxRef = result.getData().getStringExtra(
                OtpActivity.EXTRA_OTP_TX_REF
        );
        viewModel.commitAfterOtp(verifiedTxRef);
    }

    private void showCommitResult(Resource<TransactionReceipt> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.LOADING) {
            listener.onBusyChanged(true);
            return;
        }

        listener.onBusyChanged(false);

        if (resource.getState() == Resource.State.ERROR) {
            listener.onError(resource.getMessage());
            return;
        }

        TransactionReceipt receipt = resource.getData();
        PaymentRequest request = viewModel.getPendingRequest();

        if (receipt == null || request == null || viewModel.isReceiptShown()) {
            return;
        }

        viewModel.markReceiptShown();

        Intent receiptIntent = ReceiptActivity.createIntent(
                activity,
                request.getReceiptTitle(),
                receipt.getReferenceCode(),
                receipt.getAccountNumber(),
                null,
                request.getPayeeName(),
                receipt.getAmount(),
                0L,
                receipt.getBalanceAfter(),
                receipt.getDescription(),
                System.currentTimeMillis()
        );

        activity.startActivity(receiptIntent);
        activity.finish();
    }
}