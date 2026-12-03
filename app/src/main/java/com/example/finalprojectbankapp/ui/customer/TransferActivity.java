package com.example.finalprojectbankapp.ui.customer;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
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

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.ui.common.OtpActivity;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.NameMasker;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.example.finalprojectbankapp.ui.common.FaceVerifyActivity;

import java.util.ArrayList;
import java.util.List;

// Chuyển tiền nội bộ: form -> tra người nhận -> xác nhận -> OTP -> commit -> biên lai.
public class TransferActivity extends AppCompatActivity {

    private Spinner spinnerFromAccount;
    private TextInputLayout textInputLayoutToAccount;
    private TextInputLayout textInputLayoutAmount;
    private TextInputEditText editTextToAccount;
    private TextInputEditText editTextAmount;
    private TextInputEditText editTextDescription;
    private TextView textViewError;
    private ProgressBar progressBarTransfer;
    private MaterialButton buttonContinue;

    private TransferViewModel transferViewModel;
    private ActivityResultLauncher<Intent> otpLauncher;
    private ActivityResultLauncher<Intent> faceLauncher;
    private boolean isWaitingForFaceCheck;
    private String pendingReceiverMaskedName;

    private List<Account> checkingAccounts = new ArrayList<Account>();

    // Dữ liệu tại thời điểm bấm "Tiếp tục". Mất khi xoay màn hình (chủ ý, để không hiện lại hộp thoại).
    private boolean isWaitingForReceiver;
    private Account pendingFromAccount;
    private String pendingToAccountNumber;
    private long pendingAmount;
    private String pendingDescription;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transfer);
        setTitle("Chuyển tiền");

        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        findViews();

        transferViewModel = new ViewModelProvider(this).get(TransferViewModel.class);

        otpLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        handleOtpResult(result);
                    }
                }
        );

        faceLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        handleFaceResult(result);
                    }
                }
        );

        observeAccounts();
        observeReceiver();
        observeCommit();
        observeFaceRequirement();
        transferViewModel.startObserving();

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
        spinnerFromAccount = findViewById(R.id.spinnerFromAccount);
        textInputLayoutToAccount = findViewById(R.id.textInputLayoutToAccount);
        textInputLayoutAmount = findViewById(R.id.textInputLayoutTransferAmount);
        editTextToAccount = findViewById(R.id.editTextToAccount);
        editTextAmount = findViewById(R.id.editTextTransferAmount);
        editTextDescription = findViewById(R.id.editTextTransferDescription);
        textViewError = findViewById(R.id.textViewTransferError);
        progressBarTransfer = findViewById(R.id.progressBarTransfer);
        buttonContinue = findViewById(R.id.buttonContinueTransfer);
    }

    private void observeAccounts() {
        transferViewModel.getCheckingAccountsResult().observe(this,
                new Observer<Resource<List<Account>>>() {
                    @Override
                    public void onChanged(Resource<List<Account>> resource) {
                        showAccountsResult(resource);
                    }
                });
    }

    private void observeReceiver() {
        transferViewModel.getReceiverResult().observe(this,
                new Observer<Resource<Account>>() {
                    @Override
                    public void onChanged(Resource<Account> resource) {
                        showReceiverResult(resource);
                    }
                });
    }

    private void observeCommit() {
        transferViewModel.getCommitResult().observe(this,
                new Observer<Resource<TransactionReceipt>>() {
                    @Override
                    public void onChanged(Resource<TransactionReceipt> resource) {
                        showCommitResult(resource);
                    }
                });
    }

    private void showAccountsResult(Resource<List<Account>> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            return;
        }

        if (state == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        // Giữ nguyên tài khoản đang chọn khi số dư cập nhật realtime.
        String selectedAccountNumber = null;
        int selectedPosition = spinnerFromAccount.getSelectedItemPosition();
        if (selectedPosition >= 0 && selectedPosition < checkingAccounts.size()) {
            selectedAccountNumber = checkingAccounts.get(selectedPosition).getAccountNumber();
        }

        checkingAccounts = resource.getData();

        List<String> labels = new ArrayList<String>();
        int positionToSelect = 0;

        for (int index = 0; index < checkingAccounts.size(); index++) {
            Account account = checkingAccounts.get(index);
            long balance = 0L;
            if (account.getBalance() != null) {
                balance = account.getBalance().longValue();
            }

            labels.add(account.getAccountNumber() + " - " + MoneyFormatter.formatVnd(balance));

            if (account.getAccountNumber().equals(selectedAccountNumber)) {
                positionToSelect = index;
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                labels
        );
        spinnerFromAccount.setAdapter(adapter);

        if (!labels.isEmpty()) {
            spinnerFromAccount.setSelection(positionToSelect);
        } else {
            showError("Bạn chưa có tài khoản thanh toán để chuyển tiền");
        }
    }

    private Account getSelectedFromAccount() {
        int selectedPosition = spinnerFromAccount.getSelectedItemPosition();
        if (selectedPosition >= 0 && selectedPosition < checkingAccounts.size()) {
            return checkingAccounts.get(selectedPosition);
        }
        return null;
    }

    private void onContinueClicked() {
        textViewError.setVisibility(View.GONE);
        textInputLayoutToAccount.setError(null);
        textInputLayoutAmount.setError(null);

        Account fromAccount = getSelectedFromAccount();

        String toAccountNumber = "";
        if (editTextToAccount.getText() != null) {
            toAccountNumber = editTextToAccount.getText().toString().trim();
        }

        String amountText = "";
        if (editTextAmount.getText() != null) {
            amountText = editTextAmount.getText().toString();
        }

        String description = "";
        if (editTextDescription.getText() != null) {
            description = editTextDescription.getText().toString().trim();
        }

        String toAccountError = transferViewModel.validateToAccount(fromAccount, toAccountNumber);
        if (toAccountError != null) {
            textInputLayoutToAccount.setError(toAccountError);
            return;
        }

        String amountError = transferViewModel.validateAmount(fromAccount, amountText);
        if (amountError != null) {
            textInputLayoutAmount.setError(amountError);
            return;
        }

        pendingFromAccount = fromAccount;
        pendingToAccountNumber = toAccountNumber;
        pendingAmount = MoneyFormatter.parseAmount(amountText);
        pendingDescription = description;
        isWaitingForReceiver = true;

        transferViewModel.lookupReceiver(toAccountNumber);
    }

    private void showReceiverResult(Resource<Account> resource) {
        if (resource == null || !isWaitingForReceiver) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarTransfer.setVisibility(View.VISIBLE);
            buttonContinue.setEnabled(false);
            return;
        }

        progressBarTransfer.setVisibility(View.GONE);
        buttonContinue.setEnabled(true);
        isWaitingForReceiver = false;

        if (state == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        Account receiverAccount = resource.getData();
        if (receiverAccount == null || pendingFromAccount == null) {
            return;
        }

        showConfirmDialog(NameMasker.mask(receiverAccount.getOwnerName()));
    }

    private void showConfirmDialog(final String receiverMaskedName) {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("Từ tài khoản: ")
                .append(pendingFromAccount.getAccountNumber()).append("\n");
        stringBuilder.append("Người nhận: ").append(receiverMaskedName).append("\n");
        stringBuilder.append("Số tài khoản nhận: ").append(pendingToAccountNumber).append("\n");
        stringBuilder.append("Số tiền: ").append(MoneyFormatter.formatVnd(pendingAmount)).append("\n");
        stringBuilder.append("Phí: ").append(MoneyFormatter.formatVnd(0L));

        if (!pendingDescription.isEmpty()) {
            stringBuilder.append("\nNội dung: ").append(pendingDescription);
        }

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận chuyển tiền")
                .setMessage(stringBuilder.toString())
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Xác nhận", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startSecurityChecks(receiverMaskedName);
                    }
                })
                .show();
    }

    private void observeFaceRequirement() {
        transferViewModel.getFaceRequirementResult().observe(this,
                new Observer<Resource<Boolean>>() {
                    @Override
                    public void onChanged(Resource<Boolean> resource) {
                        showFaceRequirementResult(resource);
                    }
                });
    }

    // Sau khi khách xác nhận: kiểm tra có cần quét mặt không rồi mới sang OTP.
    private void startSecurityChecks(String receiverMaskedName) {
        pendingReceiverMaskedName = receiverMaskedName;
        isWaitingForFaceCheck = true;
        transferViewModel.checkFaceRequirement(pendingAmount);
    }

    private void showFaceRequirementResult(Resource<Boolean> resource) {
        if (resource == null || !isWaitingForFaceCheck) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarTransfer.setVisibility(View.VISIBLE);
            buttonContinue.setEnabled(false);
            return;
        }

        progressBarTransfer.setVisibility(View.GONE);
        buttonContinue.setEnabled(true);
        isWaitingForFaceCheck = false;

        if (state == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        Boolean faceRequired = resource.getData();

        if (faceRequired != null && faceRequired.booleanValue()) {
            Intent faceIntent = new Intent(this, FaceVerifyActivity.class);
            faceLauncher.launch(faceIntent);
        } else {
            startOtp(pendingReceiverMaskedName);
        }
    }

    private void handleFaceResult(ActivityResult result) {
        if (result.getResultCode() != RESULT_OK) {
            showError("Giao dịch đã bị huỷ vì chưa xác thực khuôn mặt");
            return;
        }

        transferViewModel.markFaceVerified();
        startOtp(pendingReceiverMaskedName);
    }

    private void startOtp(String receiverMaskedName) {
        String txRef = transferViewModel.prepare(
                pendingFromAccount.getAccountNumber(),
                pendingToAccountNumber,
                receiverMaskedName,
                pendingAmount,
                pendingDescription
        );

        Intent otpIntent = new Intent(this, OtpActivity.class);
        otpIntent.putExtra(OtpActivity.EXTRA_OTP_TX_REF, txRef);
        otpIntent.putExtra(OtpActivity.EXTRA_OTP_SUMMARY,
                "Chuyển " + MoneyFormatter.formatVnd(pendingAmount)
                        + " tới " + receiverMaskedName
                        + " (" + pendingToAccountNumber + ")");
        otpLauncher.launch(otpIntent);
    }

    // Chỉ khi OTP đúng (RESULT_OK) mới được commit giao dịch.
    private void handleOtpResult(ActivityResult result) {
        if (result.getResultCode() != RESULT_OK || result.getData() == null) {
            showError("Giao dịch đã bị huỷ vì chưa xác thực OTP");
            return;
        }

        String verifiedTxRef = result.getData().getStringExtra(OtpActivity.EXTRA_OTP_TX_REF);
        transferViewModel.commitAfterOtp(verifiedTxRef);
    }

    private void showCommitResult(Resource<TransactionReceipt> resource) {
        if (resource == null) {
            return;
        }

        Resource.State state = resource.getState();

        if (state == Resource.State.LOADING) {
            progressBarTransfer.setVisibility(View.VISIBLE);
            buttonContinue.setEnabled(false);
            textViewError.setVisibility(View.GONE);
            return;
        }

        progressBarTransfer.setVisibility(View.GONE);
        buttonContinue.setEnabled(true);

        if (state == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        TransactionReceipt receipt = resource.getData();
        if (receipt == null || transferViewModel.isReceiptShown()) {
            return;
        }
        transferViewModel.markReceiptShown();

        Intent receiptIntent = ReceiptActivity.createIntent(
                this,
                "Chuyển tiền thành công",
                receipt.getReferenceCode(),
                receipt.getAccountNumber(),
                transferViewModel.getPendingToAccountNumber(),
                transferViewModel.getPendingReceiverMaskedName(),
                receipt.getAmount(),
                0L,
                receipt.getBalanceAfter(),
                receipt.getDescription(),
                System.currentTimeMillis()
        );
        startActivity(receiptIntent);
        finish();
    }

    private void showError(String message) {
        textViewError.setText(message);
        textViewError.setVisibility(View.VISIBLE);
    }
}