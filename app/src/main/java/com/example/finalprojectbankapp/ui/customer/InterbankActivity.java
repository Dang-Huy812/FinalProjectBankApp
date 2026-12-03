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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.finalprojectbankapp.R;
import com.example.finalprojectbankapp.data.model.Account;
import com.example.finalprojectbankapp.data.model.Bank;
import com.example.finalprojectbankapp.data.model.TransactionReceipt;
import com.example.finalprojectbankapp.ui.common.OtpActivity;
import com.example.finalprojectbankapp.util.MoneyFormatter;
import com.example.finalprojectbankapp.util.Resource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class InterbankActivity extends AppCompatActivity {

    private Spinner spinnerFromAccount;
    private Spinner spinnerBank;

    private TextInputEditText editTextAccount;
    private TextInputEditText editTextName;
    private TextInputEditText editTextAmount;
    private TextInputEditText editTextDescription;

    private TextView textViewFee;
    private TextView textViewError;

    private ProgressBar progressBar;
    private MaterialButton buttonContinue;

    private InterbankViewModel viewModel;

    private List<Account> accounts = new ArrayList<Account>();
    private List<Bank> banks = new ArrayList<Bank>();

    private Long interbankFee;

    private ActivityResultLauncher<Intent> otpLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_interbank);

        setTitle("Chuyển tiền liên ngân hàng");

        findViews();

        viewModel = new ViewModelProvider(this)
                .get(InterbankViewModel.class);

        registerOtpLauncher();
        observeData();

        viewModel.startObservingAccounts();
        viewModel.loadBanks();
        viewModel.loadFee();

        buttonContinue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                onContinueClicked();
            }
        });
    }

    private void findViews() {
        spinnerFromAccount = findViewById(R.id.spinnerInterbankFromAccount);
        spinnerBank = findViewById(R.id.spinnerInterbankBank);

        editTextAccount = findViewById(R.id.editTextInterbankAccount);
        editTextName = findViewById(R.id.editTextInterbankName);
        editTextAmount = findViewById(R.id.editTextInterbankAmount);
        editTextDescription = findViewById(R.id.editTextInterbankDescription);

        textViewFee = findViewById(R.id.textViewInterbankFee);
        textViewError = findViewById(R.id.textViewInterbankError);

        progressBar = findViewById(R.id.progressBarInterbank);
        buttonContinue = findViewById(R.id.buttonContinueInterbank);
    }

    private void registerOtpLauncher() {
        otpLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                new ActivityResultCallback<ActivityResult>() {
                    @Override
                    public void onActivityResult(ActivityResult result) {
                        handleOtpResult(result);
                    }
                }
        );
    }

    private void observeData() {
        viewModel.getAccountsResult().observe(
                this,
                new Observer<Resource<List<Account>>>() {
                    @Override
                    public void onChanged(Resource<List<Account>> resource) {
                        showAccounts(resource);
                    }
                }
        );

        viewModel.getBanksResult().observe(
                this,
                new Observer<Resource<List<Bank>>>() {
                    @Override
                    public void onChanged(Resource<List<Bank>> resource) {
                        showBanks(resource);
                    }
                }
        );

        viewModel.getFeeResult().observe(
                this,
                new Observer<Resource<Long>>() {
                    @Override
                    public void onChanged(Resource<Long> resource) {
                        showFee(resource);
                    }
                }
        );

        viewModel.getCommitResult().observe(
                this,
                new Observer<Resource<TransactionReceipt>>() {
                    @Override
                    public void onChanged(Resource<TransactionReceipt> resource) {
                        showCommitResult(resource);
                    }
                }
        );
    }

    private void showAccounts(Resource<List<Account>> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        if (resource.getState() != Resource.State.SUCCESS) {
            return;
        }

        accounts = resource.getData();

        List<String> labels = new ArrayList<String>();

        for (int i = 0; i < accounts.size(); i++) {
            Account account = accounts.get(i);

            long balance = 0L;

            if (account.getBalance() != null) {
                balance = account.getBalance().longValue();
            }

            labels.add(
                    account.getAccountNumber()
                            + " - "
                            + MoneyFormatter.formatVnd(balance)
            );
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                labels
        );

        spinnerFromAccount.setAdapter(adapter);

        if (accounts.isEmpty()) {
            showError("Bạn chưa có tài khoản thanh toán đang hoạt động");
        }
    }

    private void showBanks(Resource<List<Bank>> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        if (resource.getState() != Resource.State.SUCCESS) {
            return;
        }

        banks = resource.getData();

        List<String> labels = new ArrayList<String>();

        for (int i = 0; i < banks.size(); i++) {
            Bank bank = banks.get(i);
            labels.add(bank.toString());
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                labels
        );

        spinnerBank.setAdapter(adapter);
    }

    private void showFee(Resource<Long> resource) {
        if (resource == null) {
            return;
        }

        if (resource.getState() == Resource.State.ERROR) {
            textViewFee.setText("Không tải được phí chuyển khoản");
            showError(resource.getMessage());
            return;
        }

        if (resource.getState() == Resource.State.SUCCESS) {
            interbankFee = resource.getData();

            textViewFee.setText(
                    "Phí chuyển khoản: "
                            + MoneyFormatter.formatVnd(interbankFee.longValue())
            );
        }
    }

    private Account getSelectedAccount() {
        int position = spinnerFromAccount.getSelectedItemPosition();

        if (position < 0 || position >= accounts.size()) {
            return null;
        }

        return accounts.get(position);
    }

    private Bank getSelectedBank() {
        int position = spinnerBank.getSelectedItemPosition();

        if (position < 0 || position >= banks.size()) {
            return null;
        }

        return banks.get(position);
    }

    private void onContinueClicked() {
        textViewError.setVisibility(View.GONE);

        Account fromAccount = getSelectedAccount();
        Bank bank = getSelectedBank();

        String accountNumber = getText(editTextAccount);
        String accountName = getText(editTextName);
        String amountText = getText(editTextAmount);
        String description = getText(editTextDescription);

        String error = viewModel.validateInput(
                fromAccount,
                bank,
                accountNumber,
                accountName,
                amountText,
                interbankFee
        );

        if (error != null) {
            showError(error);
            return;
        }

        final long amount = MoneyFormatter.parseAmount(amountText);
        final long fee = interbankFee.longValue();

        showConfirmDialog(
                fromAccount,
                bank,
                accountNumber,
                accountName,
                amount,
                fee,
                description
        );
    }

    private void showConfirmDialog(
            final Account fromAccount,
            final Bank bank,
            final String accountNumber,
            final String accountName,
            final long amount,
            final long fee,
            final String description
    ) {
        StringBuilder message = new StringBuilder();

        message.append("Tài khoản nguồn: ")
                .append(fromAccount.getAccountNumber())
                .append("\n");

        message.append("Ngân hàng nhận: ")
                .append(bank.getName())
                .append("\n");

        message.append("Người nhận: ")
                .append(accountName)
                .append("\n");

        message.append("Số tài khoản nhận: ")
                .append(accountNumber)
                .append("\n");

        message.append("Số tiền: ")
                .append(MoneyFormatter.formatVnd(amount))
                .append("\n");

        message.append("Phí chuyển khoản: ")
                .append(MoneyFormatter.formatVnd(fee))
                .append("\n");

        message.append("Tổng tiền trừ: ")
                .append(MoneyFormatter.formatVnd(amount + fee));

        if (!description.isEmpty()) {
            message.append("\nNội dung: ").append(description);
        }

        new AlertDialog.Builder(this)
                .setTitle("Xác nhận chuyển tiền")
                .setMessage(message.toString())
                .setNegativeButton("Hủy", null)
                .setPositiveButton("Xác nhận", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        startOtp(
                                fromAccount,
                                bank,
                                accountNumber,
                                accountName,
                                amount,
                                fee,
                                description
                        );
                    }
                })
                .show();
    }

    private void startOtp(
            Account fromAccount,
            Bank bank,
            String accountNumber,
            String accountName,
            long amount,
            long fee,
            String description
    ) {
        String txRef = viewModel.prepare(
                fromAccount.getAccountNumber(),
                bank,
                accountNumber,
                accountName,
                amount,
                fee,
                description
        );

        Intent intent = new Intent(this, OtpActivity.class);

        intent.putExtra(OtpActivity.EXTRA_OTP_TX_REF, txRef);

        intent.putExtra(
                OtpActivity.EXTRA_OTP_SUMMARY,
                "Chuyển "
                        + MoneyFormatter.formatVnd(amount)
                        + " tới "
                        + accountName
                        + " - "
                        + bank.getShortName()
        );

        otpLauncher.launch(intent);
    }

    private void handleOtpResult(ActivityResult result) {
        if (result.getResultCode() != RESULT_OK || result.getData() == null) {
            showError("Giao dịch đã bị hủy vì chưa xác thực OTP");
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
            progressBar.setVisibility(View.VISIBLE);
            buttonContinue.setEnabled(false);
            return;
        }

        progressBar.setVisibility(View.GONE);
        buttonContinue.setEnabled(true);

        if (resource.getState() == Resource.State.ERROR) {
            showError(resource.getMessage());
            return;
        }

        TransactionReceipt receipt = resource.getData();

        if (receipt == null || viewModel.isReceiptShown()) {
            return;
        }

        viewModel.markReceiptShown();

        Intent intent = ReceiptActivity.createIntent(
                this,
                "Chuyển tiền liên ngân hàng thành công (mô phỏng)",
                receipt.getReferenceCode(),
                receipt.getAccountNumber(),
                viewModel.getPendingToAccountNumber(),
                viewModel.getPendingToAccountName()
                        + " - " + viewModel.getPendingBankName(),
                receipt.getAmount(),
                interbankFee == null ? 0L : interbankFee.longValue(),
                receipt.getBalanceAfter(),
                receipt.getDescription(),
                System.currentTimeMillis()
        );

        startActivity(intent);
        finish();
    }

    private String getText(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }

        return editText.getText().toString().trim();
    }

    private void showError(String message) {
        textViewError.setText(message);
        textViewError.setVisibility(View.VISIBLE);
    }
}