package com.example.finalprojectbankapp.ui.common;

import android.Manifest;
import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.OtpSession;
import com.example.finalprojectbankapp.data.model.OtpVerifyResult;
import com.example.finalprojectbankapp.util.OtpNotifier;
import com.example.finalprojectbankapp.util.OtpPolicy;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

// Màn OTP dùng chung. Luồng gọi mở màn này bằng ActivityResultLauncher và CHỈ được commit
// giao dịch khi nhận RESULT_OK kèm đúng EXTRA_OTP_TX_REF đã gửi đi.
public class OtpActivity extends AppCompatActivity {

    public static final String EXTRA_OTP_TX_REF = "extra_otp_tx_ref";
    public static final String EXTRA_OTP_SUMMARY = "extra_otp_summary";

    private TextView textViewSummary;
    private TextView textViewCountdown;
    private TextView textViewError;
    private TextInputEditText editTextOtp;
    private ProgressBar progressBarOtp;
    private MaterialButton buttonConfirmOtp;
    private MaterialButton buttonResendOtp;

    private OtpViewModel otpViewModel;
    private ActivityResultLauncher<String> notificationPermissionLauncher;
    private CountDownTimer countDownTimer;

    private String txRef;
    private boolean isCodeUsable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        txRef = getIntent().getStringExtra(EXTRA_OTP_TX_REF);
        if (txRef == null) {
            setResult(RESULT_CANCELED);
            finish();
            return;
        }

        setContentView(R.layout.activity_otp);
        setTitle("Xác thực OTP");

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();

        String summary = getIntent().getStringExtra(EXTRA_OTP_SUMMARY);
        if (summary != null) {
            textViewSummary.setText(summary);
        }

        otpViewModel = new ViewModelProvider(this).get(OtpViewModel.class);

        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                new ActivityResultCallback<Boolean>() {
                    @Override
                    public void onActivityResult(Boolean isGranted) {
                        // Dù được cấp quyền hay không vẫn phát mã (không có quyền thì hiện hộp thoại).
                        otpViewModel.issueCode(txRef);
                    }
                }
        );

        observeIssueResult();
        observeVerifyResult();

        buttonConfirmOtp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                submitCode();
            }
        });

        buttonResendOtp.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                editTextOtp.setText("");
                textViewError.setVisibility(View.GONE);
                otpViewModel.issueCode(txRef);
            }
        });

        if (!otpViewModel.hasSession()) {
            startFirstIssue();
        } else {
            startCountdown(otpViewModel.getCurrentSession());
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        setResult(RESULT_CANCELED);
        finish();
        return true;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelCountdown();
    }

    private void findViews() {
        textViewSummary = findViewById(R.id.textViewOtpSummary);
        textViewCountdown = findViewById(R.id.textViewOtpCountdown);
        textViewError = findViewById(R.id.textViewOtpError);
        editTextOtp = findViewById(R.id.editTextOtp);
        progressBarOtp = findViewById(R.id.progressBarOtp);
        buttonConfirmOtp = findViewById(R.id.buttonConfirmOtp);
        buttonResendOtp = findViewById(R.id.buttonResendOtp);
    }

    private void startFirstIssue() {
        boolean mustAskPermission = OtpNotifier.needsNotificationPermission()
                && !OtpNotifier.hasNotificationPermission(this);

        if (mustAskPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        } else {
            otpViewModel.issueCode(txRef);
        }
    }

    private void observeIssueResult() {
        otpViewModel.getIssueResult().observe(this, new Observer<Resource<OtpSession>>() {
            @Override
            public void onChanged(Resource<OtpSession> resource) {
                showIssueResult(resource);
            }
        });
    }

    private void observeVerifyResult() {
        otpViewModel.getVerifyResult().observe(this, new Observer<Resource<OtpVerifyResult>>() {
            @Override
            public void onChanged(Resource<OtpVerifyResult> resource) {
                showVerifyResult(resource);
            }
        });
    }

    private void showIssueResult(Resource<OtpSession> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarOtp.setVisibility(View.VISIBLE);
            buttonConfirmOtp.setEnabled(false);
            buttonResendOtp.setEnabled(false);
            return;
        }

        progressBarOtp.setVisibility(View.GONE);

        if (state == Resource.State.ERROR) {
            showError(resource.getMessage());
            buttonResendOtp.setEnabled(true);
            return;
        }

        OtpSession session = resource.getData();
        if (session == null) {
            return;
        }

        String plainCode = otpViewModel.consumePendingCode();
        if (plainCode != null) {
            presentCode(plainCode);
        }

        startCountdown(session);
    }

    // Hiện mã bằng thông báo (giả lập SMS). Nếu không thông báo được thì hiện hộp thoại để vẫn demo được.
    private void presentCode(String plainCode) {
        boolean isPosted = OtpNotifier.showOtp(this, plainCode);
        if (!isPosted) {
            new AlertDialog.Builder(this)
                    .setTitle("Mã OTP (giả lập SMS)")
                    .setMessage("Thông báo bị tắt nên mã được hiển thị tại đây:\n\n" + plainCode)
                    .setPositiveButton("Đã hiểu", null)
                    .show();
        }
    }

    private void showVerifyResult(Resource<OtpVerifyResult> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarOtp.setVisibility(View.VISIBLE);
            buttonConfirmOtp.setEnabled(false);
            return;
        }

        progressBarOtp.setVisibility(View.GONE);

        if (state == Resource.State.ERROR) {
            showError(resource.getMessage());
            buttonConfirmOtp.setEnabled(isCodeUsable);
            return;
        }

        OtpVerifyResult result = resource.getData();
        if (result == null) {
            return;
        }

        OtpPolicy.VerifyOutcome outcome = result.getOutcome();

        if (outcome == OtpPolicy.VerifyOutcome.ACCEPTED) {
            finishWithSuccess();
            return;
        }

        if (outcome == OtpPolicy.VerifyOutcome.WRONG_CODE) {
            if (result.getAttemptsLeft() > 0) {
                showError("Mã OTP không đúng. Bạn còn " + result.getAttemptsLeft() + " lần thử.");
                buttonConfirmOtp.setEnabled(isCodeUsable);
            } else {
                markCodeUnusable("Bạn đã nhập sai quá "
                        + OtpPolicy.MAXIMUM_ATTEMPTS + " lần. Mã đã bị huỷ, hãy gửi lại mã mới.");
            }
            return;
        }

        if (outcome == OtpPolicy.VerifyOutcome.EXPIRED) {
            markCodeUnusable("Mã OTP đã hết hạn. Hãy gửi lại mã mới.");
            return;
        }

        if (outcome == OtpPolicy.VerifyOutcome.TOO_MANY_ATTEMPTS) {
            markCodeUnusable("Mã đã bị huỷ do nhập sai quá nhiều lần. Hãy gửi lại mã mới.");
            return;
        }

        markCodeUnusable("Mã OTP đã được sử dụng. Hãy gửi lại mã mới.");
    }

    private void submitCode() {
        String enteredCode = "";
        if (editTextOtp.getText() != null) {
            enteredCode = editTextOtp.getText().toString().trim();
        }

        if (!OtpPolicy.isFormatValid(enteredCode)) {
            showError("Vui lòng nhập đủ " + OtpPolicy.CODE_LENGTH + " chữ số");
            return;
        }

        textViewError.setVisibility(View.GONE);
        otpViewModel.verifyCode(enteredCode);
    }

    private void finishWithSuccess() {
        cancelCountdown();
        Intent resultIntent = new Intent();
        resultIntent.putExtra(EXTRA_OTP_TX_REF, txRef);
        setResult(RESULT_OK, resultIntent);
        finish();
    }

    // ----- Đếm ngược -----

    private void startCountdown(OtpSession session) {
        cancelCountdown();

        isCodeUsable = true;
        buttonConfirmOtp.setEnabled(true);

        final long expiresAtMillis = session.getExpiresAtMillis();
        final long issuedAtMillis = session.getIssuedAtMillis();
        long remainingMillis = expiresAtMillis - System.currentTimeMillis();

        if (remainingMillis <= 0L) {
            markCodeUnusable("Mã OTP đã hết hạn. Hãy gửi lại mã mới.");
            return;
        }

        countDownTimer = new CountDownTimer(remainingMillis, 1000L) {
            @Override
            public void onTick(long millisUntilFinished) {
                long secondsLeft = (millisUntilFinished + 999L) / 1000L;
                textViewCountdown.setText("Mã hết hạn sau " + secondsLeft + " giây");
                updateResendButton(issuedAtMillis);
            }

            @Override
            public void onFinish() {
                markCodeUnusable("Mã OTP đã hết hạn. Hãy gửi lại mã mới.");
            }
        };
        countDownTimer.start();
        updateResendButton(issuedAtMillis);
    }

    private void updateResendButton(long issuedAtMillis) {
        long waitSeconds = OtpPolicy.resendWaitSeconds(issuedAtMillis, System.currentTimeMillis());
        if (waitSeconds > 0L) {
            buttonResendOtp.setEnabled(false);
            buttonResendOtp.setText("Gửi lại mã (" + waitSeconds + "s)");
        } else {
            buttonResendOtp.setEnabled(true);
            buttonResendOtp.setText("Gửi lại mã");
        }
    }

    // Mã không dùng được nữa (hết hạn/bị huỷ): khoá nút xác nhận và cho gửi lại mã ngay.
    private void markCodeUnusable(String message) {
        cancelCountdown();
        isCodeUsable = false;
        buttonConfirmOtp.setEnabled(false);
        buttonResendOtp.setEnabled(true);
        buttonResendOtp.setText("Gửi lại mã");
        textViewCountdown.setText("Mã không còn hiệu lực");
        showError(message);
    }

    private void cancelCountdown() {
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
    }

    private void showError(String message) {
        textViewError.setText(message);
        textViewError.setVisibility(View.VISIBLE);
    }
}
