package com.example.finalprojectbankapp.ui.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import android.content.DialogInterface;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.ui.common.OtpActivity;
import com.example.finalprojectbankapp.ui.common.ScreenNavigator;
import com.example.finalprojectbankapp.util.DateTimeUtil;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.example.finalprojectbankapp.util.TransactionValidator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.Date;

// Nạp / rút tiền cho tài khoản checking: form -> xác nhận -> OTP -> commit -> biên lai.
public class DepositWithdrawActivity extends AppCompatActivity {

    private TextView textViewAccountInfo;
    private TextView textViewError;
    private TextInputLayout textInputLayoutAmount;
    private TextInputEditText editTextAmount;
    private TextInputEditText editTextDescription;
    private ProgressBar progressBarTransaction;
    private MaterialButton buttonContinue;

    private DepositWithdrawViewModel viewModel;
    private ActivityResultLauncher<Intent> otpLauncher;

    private String accountNumber;
    private boolean isDeposit;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        accountNumber = getIntent().getStringExtra(ScreenNavigator.EXTRA_ACCOUNT_NUMBER);
        String mode = getIntent().getStringExtra(ScreenNavigator.EXTRA_TRANSACTION_MODE);

        if (accountNumber == null || mode == null) {
            finish();
            return;
        }

        isDeposit = ScreenNavigator.MODE_DEPOSIT.equals(mode);

        setContentView(R.layout.activity_deposit_withdraw);
        if (isDeposit) {
            setTitle("Nạp tiền");
        } else {
            setTitle("Rút tiền");
        }

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();

        textViewAccountInfo.setText("Tài khoản: " + accountNumber);
        if (isDeposit) {
            buttonContinue.setText("Tiếp tục nạp tiền");
        } else {
            buttonContinue.setText("Tiếp tục rút tiền");
        }

        viewModel = new ViewModelProvider(this).get(DepositWithdrawViewModel.class);

        otpLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        handleOtpResult(result);
                    }
                }
        );

        viewModel.getCommitResult().observe(this, new Observer<Resource<TransactionReceipt>>() {
            @Override
            public void onChanged(Resource<TransactionReceipt> resource) {
                showCommitResult(resource);
            }
        });

        buttonContinue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onContinueClicked();
            }
        });
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }

    private void findViews() {
        textViewAccountInfo = findViewById(R.id.textViewAccountInfo);
        textViewError = findViewById(R.id.textViewTransactionError);
        textInputLayoutAmount = findViewById(R.id.textInputLayoutAmount);
        editTextAmount = findViewById(R.id.editTextAmount);
        editTextDescription = findViewById(R.id.editTextDescription);
        progressBarTransaction = findViewById(R.id.progressBarTransaction);
        buttonContinue = findViewById(R.id.buttonContinueTransaction);
    }

    private void onContinueClicked() {
        textViewError.setVisibility(View.GONE);
        textInputLayoutAmount.setError(null);

        String amountText = "";
        if (editTextAmount.getText() != null) {
            amountText = editTextAmount.getText().toString();
        }

        long amount = MoneyFormatter.parseAmount(amountText);
        if (amount == MoneyFormatter.INVALID_AMOUNT) {
            textInputLayoutAmount.setError("Số tiền không hợp lệ");
            return;
        }

        String amountError = TransactionValidator.validateAmount(amount);
        if (amountError != null) {
            textInputLayoutAmount.setError(amountError);
            return;
        }

        String description = "";
        if (editTextDescription.getText() != null) {
            description = editTextDescription.getText().toString().trim();
        }

        showConfirmDialog(amount, description);
    }

    private void showConfirmDialog(final long amount, final String description) {
        String actionLabel = "Rút tiền";
        if (isDeposit) {
            actionLabel = "Nạp tiền";
        }

        String message = actionLabel + " " + MoneyFormatter.formatVnd(amount)
                + "\nTài khoản: " + accountNumber;
        if (!description.isEmpty()) {
            message = message + "\nNội dung: " + description;
        }

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận giao dịch")
                .setMessage(message)
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Xác nhận", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startOtp(amount, description);
                    }
                })
                .show();
    }

    private void startOtp(long amount, String description) {
        String txRef = viewModel.prepare(accountNumber, isDeposit, amount, description);

        String actionLabel = "Rút tiền";
        if (isDeposit) {
            actionLabel = "Nạp tiền";
        }

        Intent otpIntent = new Intent(this, OtpActivity.class);
        otpIntent.putExtra(OtpActivity.EXTRA_OTP_TX_REF, txRef);
        otpIntent.putExtra(OtpActivity.EXTRA_OTP_SUMMARY,
                actionLabel + " " + MoneyFormatter.formatVnd(amount));
        otpLauncher.launch(otpIntent);
    }

    // Chỉ khi OTP đúng (RESULT_OK) mới được commit giao dịch.
    private void handleOtpResult(ActivityResult result) {
        if (result.getResultCode() != RESULT_OK || result.getData() == null) {
            textViewError.setText("Giao dịch đã bị huỷ vì chưa xác thực OTP");
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        String verifiedTxRef = result.getData().getStringExtra(OtpActivity.EXTRA_OTP_TX_REF);
        viewModel.commitAfterOtp(verifiedTxRef);
    }

    private void showCommitResult(Resource<TransactionReceipt> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarTransaction.setVisibility(View.VISIBLE);
            buttonContinue.setEnabled(false);
            textViewError.setVisibility(View.GONE);
            return;
        }

        progressBarTransaction.setVisibility(View.GONE);
        buttonContinue.setEnabled(true);

        if (state == Resource.State.ERROR) {
            textViewError.setText(resource.getMessage());
            textViewError.setVisibility(View.VISIBLE);
            return;
        }

        TransactionReceipt receipt = resource.getData();
        if (receipt != null) {
            showReceiptDialog(receipt);
        }
    }

    // Biên lai tạm thời bằng hộp thoại. Việc 27 sẽ thay bằng màn biên lai dùng chung.
    private void showReceiptDialog(TransactionReceipt receipt) {
        String title = "Rút tiền thành công";
        if (isDeposit) {
            title = "Nạp tiền thành công";
        }

        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("Mã giao dịch: ").append(receipt.getReferenceCode()).append("\n");
        stringBuilder.append("Thời gian: ")
                .append(DateTimeUtil.formatDateTime(new Date())).append("\n");
        stringBuilder.append("Tài khoản: ").append(receipt.getAccountNumber()).append("\n");
        stringBuilder.append("Số tiền: ").append(MoneyFormatter.formatVnd(receipt.getAmount()))
                .append("\n");
        stringBuilder.append("Số dư sau giao dịch: ")
                .append(MoneyFormatter.formatVnd(receipt.getBalanceAfter()));
        if (receipt.getDescription() != null && !receipt.getDescription().isEmpty()) {
            stringBuilder.append("\nNội dung: ").append(receipt.getDescription());
        }

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(stringBuilder.toString())
                .setCancelable(false)
                .setPositiveButton("Đóng", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        finish();
                    }
                })
                .show();
    }
}
