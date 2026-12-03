package com.example.finalprojectbankapp.ui.common;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.finalprojectbankapp.data.model.OtpSession;
import com.example.finalprojectbankapp.data.model.OtpVerifyResult;
import com.example.finalprojectbankapp.data.repository.AuthRepository;
import com.example.finalprojectbankapp.data.repository.OtpRepository;
import com.example.finalprojectbankapp.util.Resource;

public class OtpViewModel extends ViewModel {

    private final AuthRepository authRepository = new AuthRepository();
    private final OtpRepository otpRepository = new OtpRepository();

    private final MutableLiveData<Resource<OtpSession>> issueResult =
            new MutableLiveData<Resource<OtpSession>>();
    private final MutableLiveData<Resource<OtpVerifyResult>> verifyResult =
            new MutableLiveData<Resource<OtpVerifyResult>>();

    private OtpSession currentSession;

    // Mã thật chỉ giữ để hiển thị thông báo đúng một lần (tránh hiện lại khi xoay màn hình).
    private String pendingPlainCode;

    private boolean isIssuing;
    private boolean isVerifying;

    public LiveData<Resource<OtpSession>> getIssueResult() {
        return issueResult;
    }

    public LiveData<Resource<OtpVerifyResult>> getVerifyResult() {
        return verifyResult;
    }

    public OtpSession getCurrentSession() {
        return currentSession;
    }

    public boolean hasSession() {
        return currentSession != null;
    }

    // Lấy mã cần hiển thị. Trả về null nếu đã hiển thị rồi.
    public String consumePendingCode() {
        String code = pendingPlainCode;
        pendingPlainCode = null;
        return code;
    }

    // Phát hành mã mới. Nếu đã có mã trước đó thì mã cũ bị vô hiệu hoá (gửi lại).
    public void issueCode(String txRef) {
        if (isIssuing) {
            return;
        }

        String ownerUid = authRepository.getCurrentUserId();
        if (ownerUid == null) {
            issueResult.setValue(Resource.<OtpSession>error(
                    "Phiên đăng nhập đã hết, vui lòng đăng nhập lại"));
            return;
        }

        String previousOtpId = null;
        if (currentSession != null) {
            previousOtpId = currentSession.getOtpId();
        }

        isIssuing = true;
        issueResult.setValue(Resource.<OtpSession>loading());

        otpRepository.issue(ownerUid, txRef, previousOtpId, new OtpRepository.IssueCallback() {
            @Override
            public void onIssued(OtpSession session, String plainCode) {
                isIssuing = false;
                currentSession = session;
                pendingPlainCode = plainCode;
                issueResult.setValue(Resource.success(session));
            }

            @Override
            public void onError(String message) {
                isIssuing = false;
                issueResult.setValue(Resource.<OtpSession>error(message));
            }
        });
    }

    public void verifyCode(String enteredCode) {
        if (isVerifying) {
            return;
        }

        String ownerUid = authRepository.getCurrentUserId();
        if (ownerUid == null || currentSession == null) {
            verifyResult.setValue(Resource.<OtpVerifyResult>error(
                    "Chưa có mã OTP hợp lệ, vui lòng gửi lại mã"));
            return;
        }

        isVerifying = true;
        verifyResult.setValue(Resource.<OtpVerifyResult>loading());

        otpRepository.verify(ownerUid, currentSession.getOtpId(), enteredCode,
                new OtpRepository.VerifyCallback() {
                    @Override
                    public void onResult(OtpVerifyResult result) {
                        isVerifying = false;
                        verifyResult.setValue(Resource.success(result));
                    }

                    @Override
                    public void onError(String message) {
                        isVerifying = false;
                        verifyResult.setValue(Resource.<OtpVerifyResult>error(message));
                    }
                });
    }
}
